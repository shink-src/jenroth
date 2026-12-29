package org.jenroth.tools.upscale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.jenroth.library.color.Color;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Palette;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.lodformats.LodImage;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.OePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpscaleToolTest {
    @Test
    void handlesUppercaseDataDirAndLodNamesOnLinux(@TempDir Path tempDir) throws Exception {
        Path root = tempDir.resolve("mm7");
        Path dataDir = root.resolve("DATA");
        Files.createDirectories(dataDir);
        Path outDir = tempDir.resolve("out");

        Path bitmapsLod = dataDir.resolve("BITMAPS.LOD");
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "data";

        Palette pal = new Palette();
        pal.colors[0] = new Color(40, 140, 60, 255);
        pal.colors[1] = new Color(80, 180, 90, 255);

        LodImage tex = new LodImage();
        tex.image = GrayscaleImage.uninitialized(16, 16);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++)
                tex.image.set(x, y, (x + y) % 2);
        }
        tex.palette.colors[0] = new Color(40, 140, 60, 255);
        tex.palette.colors[1] = new Color(80, 180, 90, 255);

        try (FileOutputStream stream = new FileOutputStream(OePath.of(bitmapsLod.toString()));
                LodWriter writer = new LodWriter(stream, info)) {
            writer.write("pal001", LodFormats.encodePaletteMm6(pal));
            writer.write("GRASSTILE", LodFormats.encodeImageMm6(tex));
        }
        for (String name : List.of("EVENTS.LOD", "ICONS.LOD", "SPRITES.LOD")) {
            try (FileOutputStream stream = new FileOutputStream(OePath.of(dataDir.resolve(name).toString()));
                    LodWriter writer = new LodWriter(stream, info)) {
                // Empty valid LOD archive.
            }
        }

        int exit = UpscaleTool.run(new String[] {
            "--data-path", root.toString(),
            "--output", outDir.toString(),
            "--no-vulkan",
            "--skip-sprites"
        });
        assertEquals(0, exit);

        Path cacheDir = outDir.resolve("cache").resolve("jscyl").resolve("realesr-animevideov3-x4");
        assertTrue(Files.isDirectory(cacheDir), "Expected cache directory at " + cacheDir);
        try (Stream<Path> files = Files.list(cacheDir)) {
            List<Path> cached = files.filter(p -> p.toString().endsWith(".jsyl")).toList();
            assertEquals(1, cached.size(), "Expected 1 upscaled .jsyl entry");
        }
    }
}
