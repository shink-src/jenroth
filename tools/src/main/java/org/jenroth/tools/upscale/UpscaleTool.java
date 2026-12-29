package org.jenroth.tools.upscale;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.graphics.renderer.JscylTextureUpscaler;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.engine.snapshots.TableSerialization;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.lowercase.LowercaseFileSystem;
import org.jenroth.library.filesystem.merging.MergingFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.filesystem.nativefs.NativeFileSystem;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodReader;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.system.OePath;

/**
 * Offline build-time / CLI pre-upscaler for Might and Magic VII textures and paletted sprites
 * using {@code io.github.jscyl}. Populates the exact same content-hashed {@code cache/jscyl/<model>/}
 * disk cache read by the game at runtime so 3D gameplay runs with zero runtime upscaling stalls.
 */
public final class UpscaleTool {
    private UpscaleTool() {}

    public static void main(String[] args) {
        System.exit(run(args));
    }

    public static int run(String[] args) {
        String dataPathArg = null;
        String outputArg = null;
        String modelArg = "";
        boolean useVulkan = true;
        boolean skipSprites = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--data-path" -> {
                    if (i + 1 < args.length)
                        dataPathArg = args[++i];
                }
                case "--output" -> {
                    if (i + 1 < args.length)
                        outputArg = args[++i];
                }
                case "--model" -> {
                    if (i + 1 < args.length)
                        modelArg = args[++i];
                }
                case "--vulkan" -> useVulkan = true;
                case "--no-vulkan" -> useVulkan = false;
                case "--skip-sprites" -> skipSprites = true;
                case "-h", "--help" -> {
                    printHelp();
                    return 0;
                }
                default -> {
                    if (dataPathArg == null && !args[i].startsWith("-"))
                        dataPathArg = args[i];
                }
            }
        }

        if (dataPathArg == null || dataPathArg.isBlank())
            dataPathArg = System.getenv("JENROTH_MM7_PATH");
        if (dataPathArg == null || dataPathArg.isBlank()) {
            System.err.println("UpscaleTool: no MM7 data path provided. Pass --data-path <dir> or set JENROTH_MM7_PATH.");
            return 1;
        }

        Path dataDir = resolveDataDir(Path.of(dataPathArg));
        if (dataDir == null) {
            System.err.println("UpscaleTool: could not find bitmaps.lod under '" + dataPathArg + "'.");
            return 1;
        }

        Path userDir = resolveUserDir(outputArg);
        try {
            Files.createDirectories(userDir);
        } catch (Exception e) {
            System.err.println("UpscaleTool: failed to create output directory '" + userDir + "': " + e.getMessage());
            return 1;
        }

        MergingFileSystem mergedData = new MergingFileSystem(List.of(
                new LowercaseFileSystem(new NativeFileSystem(OePath.of(dataDir.toString()))),
                new EmbeddedFileSystem("data", "data")));
        MountingFileSystem dfs = new MountingFileSystem("dfs");
        dfs.mount("data", mergedData);
        EngineFileSystem.dfs = dfs;
        EngineFileSystem.ufs = new NativeFileSystem(OePath.of(userDir.toString()));

        ResourceManager resources = new ResourceManager();
        resources.open();

        System.out.println("UpscaleTool: reading MM7 data from " + dataDir);
        System.out.println("UpscaleTool: writing jscyl cache to " + userDir.resolve("cache").resolve("jscyl"));

        int upscaled = 0;
        int cached = 0;
        int skipped = 0;

        try (JscylTextureUpscaler upscaler = new JscylTextureUpscaler(useVulkan, modelArg)) {
            if (!upscaler.isAvailable()) {
                System.err.println("UpscaleTool: jscyl upscaler failed to initialize.");
                return 1;
            }
            System.out.println("UpscaleTool: model=" + upscaler.modelTag()
                    + " (" + upscaler.scaleFactor() + "x, vulkan=" + useVulkan + ")");

            // 1. bitmaps.lod
            Path bitmapsLod = findChildIgnoreCase(dataDir, "bitmaps.lod");
            int[] bmpStats = upscaleLod(bitmapsLod, "bitmaps.lod", upscaler,
                    name -> {
                        String low = Ascii.toLower(name);
                        if (low.startsWith("pal") || low.endsWith(".txt") || low.endsWith(".bin"))
                            return null;
                        return resources.undesaturatedBitmap(low);
                    });
            upscaled += bmpStats[0];
            cached += bmpStats[1];
            skipped += bmpStats[2];

            // 2. icons.lod
            Path iconsLod = findChildIgnoreCase(dataDir, "icons.lod");
            int[] iconStats = upscaleLod(iconsLod, "icons.lod", upscaler,
                    name -> {
                        String low = Ascii.toLower(name);
                        if (low.endsWith(".fnt") || low.endsWith(".txt") || low.endsWith(".bin")
                                || low.endsWith(".evt") || low.endsWith(".str")) {
                            return null;
                        }
                        return resources.icon(low);
                    });
            upscaled += iconStats[0];
            cached += iconStats[1];
            skipped += iconStats[2];

            // 3. sprites.lod (paletted sprites via dsft.bin)
            Path eventsLod = findChildIgnoreCase(dataDir, "events.lod");
            Path spritesLod = findChildIgnoreCase(dataDir, "sprites.lod");
            if (!skipSprites && eventsLod != null && spritesLod != null) {
                int[] sprStats = upscalePalettedSprites(resources, upscaler);
                upscaled += sprStats[0];
                cached += sprStats[1];
                skipped += sprStats[2];
            }
        } finally {
            EngineFileSystem.dfs = null;
            EngineFileSystem.ufs = null;
        }

        System.out.printf("UpscaleTool: done — upscaled=%d, alreadyCached=%d, skipped=%d%n",
                upscaled, cached, skipped);
        return 0;
    }

    @FunctionalInterface
    private interface ImageDecodeFn {
        RgbaImage decode(String entryName);
    }

    private static int[] upscaleLod(Path lodPath, String label, JscylTextureUpscaler upscaler,
            ImageDecodeFn decoder) {
        if (lodPath == null || !Files.isRegularFile(lodPath))
            return new int[] {0, 0, 0};

        int upscaled = 0;
        int cached = 0;
        int skipped = 0;
        try (LodReader reader = new LodReader(OePath.of(lodPath.toString()))) {
            List<String> entries = reader.ls();
            int total = entries.size();
            System.out.println("UpscaleTool: scanning " + label + " (" + total + " entries)...");
            for (int i = 0; i < total; i++) {
                String name = entries.get(i);
                RgbaImage img;
                try {
                    img = decoder.decode(name);
                } catch (Throwable ignored) {
                    skipped++;
                    continue;
                }
                if (img == null || img.isEmpty()) {
                    skipped++;
                    continue;
                }
                if (upscaler.isCached(img)) {
                    cached++;
                } else {
                    upscaler.upscale(img);
                    upscaled++;
                    if (upscaled % 25 == 0) {
                        System.out.printf("  %s: %d/%d scanned (upscaled=%d, cached=%d)%n",
                                label, i + 1, total, upscaled, cached);
                    }
                }
            }
        }
        System.out.printf("UpscaleTool: %s complete (upscaled=%d, cached=%d, skipped=%d)%n",
                label, upscaled, cached, skipped);
        return new int[] {upscaled, cached, skipped};
    }

    private static int[] upscalePalettedSprites(ResourceManager resources, JscylTextureUpscaler upscaler) {
        int upscaled = 0;
        int cached = 0;
        int skipped = 0;

        Blob dsft = resources.eventsData("dsft.bin");
        if (dsft == null || dsft.isEmpty())
            return new int[] {0, 0, 0};

        SpriteFrameTable sft = new SpriteFrameTable();
        TableSerialization.deserialize(dsft, sft);

        Set<String> seenPairs = new HashSet<>();
        int totalFrames = sft.pSpriteSFrames.size();
        System.out.println("UpscaleTool: scanning sprites.lod via dsft.bin (" + totalFrames + " frames)...");
        for (int i = 0; i < totalFrames; i++) {
            SpriteFrame frame = sft.pSpriteSFrames.get(i);
            if (frame == null || frame.paletteId <= 0 || "null".equalsIgnoreCase(frame.textureName))
                continue;
            var pal = resources.rawPalette(frame.paletteId);
            if (pal == null || pal.colors == null)
                continue;
            Color[] palette = pal.colors;
            List<String> names = sft.imageNames(i);
            for (String spriteName : names) {
                String key = Ascii.toLower(spriteName) + "#" + frame.paletteId;
                if (!seenPairs.add(key))
                    continue;
                RgbaImage raw;
                try {
                    raw = resources.sprite(spriteName);
                } catch (Throwable ignored) {
                    skipped++;
                    continue;
                }
                if (raw == null || raw.isEmpty()) {
                    skipped++;
                    continue;
                }
                RgbaImage decoded = decodePaletted(raw, palette);
                if (upscaler.isCached(decoded)) {
                    cached++;
                } else {
                    upscaler.upscale(decoded);
                    upscaled++;
                    if (upscaled % 50 == 0) {
                        System.out.printf("  sprites.lod: frame %d/%d (upscaled=%d, cached=%d)%n",
                                i + 1, totalFrames, upscaled, cached);
                    }
                }
            }
        }
        System.out.printf("UpscaleTool: sprites.lod complete (upscaled=%d, cached=%d, skipped=%d)%n",
                upscaled, cached, skipped);
        return new int[] {upscaled, cached, skipped};
    }

    private static RgbaImage decodePaletted(RgbaImage indexed, Color[] palette) {
        int w = indexed.width();
        int h = indexed.height();
        int[] src = indexed.pixels();
        RgbaImage out = RgbaImage.uninitialized(w, h);
        int[] dst = out.pixels();
        for (int i = 0; i < src.length; i++) {
            int p = src[i];
            int a = (p >>> 24) & 0xFF;
            int idx = p & 0xFF;
            if (a == 0 || idx == 0 || idx >= palette.length || palette[idx] == null) {
                dst[i] = 0;
            } else {
                Color c = palette[idx];
                dst[i] = new Color(c.r(), c.g(), c.b(), 255).c32();
            }
        }
        return out;
    }

    private static Path findChildIgnoreCase(Path dir, String targetName) {
        if (dir == null || !Files.isDirectory(dir))
            return null;
        try (Stream<Path> children = Files.list(dir)) {
            return children
                    .filter(p -> p.getFileName() != null
                            && p.getFileName().toString().equalsIgnoreCase(targetName))
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private static Path resolveDataDir(Path input) {
        if (findChildIgnoreCase(input, "bitmaps.lod") != null)
            return input;
        Path sub = findChildIgnoreCase(input, "data");
        if (sub != null && Files.isDirectory(sub) && findChildIgnoreCase(sub, "bitmaps.lod") != null)
            return sub;
        return null;
    }

    private static Path resolveUserDir(String outputArg) {
        if (outputArg != null && !outputArg.isBlank())
            return Path.of(outputArg);
        String userHome = System.getProperty("user.home", ".");
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (os.contains("win"))
            return Path.of(userHome, "Saved Games", "Jenroth");
        if (os.contains("mac"))
            return Path.of(userHome, "Library", "Application Support", "Jenroth");
        return Path.of(userHome, ".jenroth");
    }

    private static void printHelp() {
        System.out.println("Usage: UpscaleTool --data-path <mm7-dir> [--output <user-dir>] [--model <prefix>] [--no-vulkan] [--skip-sprites]");
    }
}
