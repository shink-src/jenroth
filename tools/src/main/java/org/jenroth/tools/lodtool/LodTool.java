package org.jenroth.tools.lodtool;

import java.util.Comparator;
import java.util.List;

import org.jenroth.library.color.Color;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.ImageFunctions;
import org.jenroth.library.image.Palette;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.Png;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lodformats.LodFont;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.lodformats.LodImage;
import org.jenroth.library.lodformats.LodSprite;
import org.jenroth.library.magic.Magic;
import org.jenroth.library.magic.MagicEnumFunctions;
import org.jenroth.library.magic.MagicFileFormat;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

public final class LodTool {
    private LodTool() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /**
     * @param args                          Command line arguments, without the program name.
     * @return                              Process exit code.
     */
    public static int run(String[] args) {
        try {
            LodToolOptions options = LodToolOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            return switch (options.subcommand) {
                case SUBCOMMAND_LS -> runLs(options);
                case SUBCOMMAND_CAT -> runCat(options);
                case SUBCOMMAND_EXTRACT -> runExtract(options);
                case SUBCOMMAND_CONVERT -> runConvert(options);
                case SUBCOMMAND_MAGIC -> runMagic(options);
            };
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            return 1;
        }
    }

    private static RgbaImage renderFont(LodFont font) {
        int charHeight = font.height();
        int charWidth = 0;
        for (int c = 0; c <= 255; c++)
            charWidth = Math.max(charWidth, font.metrics(c).width());

        RgbaImage image = RgbaImage.solid(new Color(0, 0, 0, 255), charWidth * 16, charHeight * 16);

        for (int c = 0; c <= 255; c++) {
            int x0 = (c % 16) * charWidth;
            int y0 = (c / 16) * charHeight;

            GrayscaleImage glyph = font.image(c);
            for (int y = 0; y < glyph.height(); y++) {
                for (int x = 0; x < glyph.width(); x++) {
                    int gray = glyph.get(x, y);
                    if (gray == 1)
                        gray = 128; // Make the shadow gray.
                    image.set(x0 + x, y0 + y, new Color(gray, gray, gray, 255));
                }
            }
        }

        return image;
    }

    private static boolean isArchive(MagicFileFormat format) {
        return format == MagicFileFormat.MAGIC_LOD || format == MagicFileFormat.MAGIC_VID
                || format == MagicFileFormat.MAGIC_SND;
    }

    private static boolean isCompressed(MagicFileFormat format) {
        return format == MagicFileFormat.MAGIC_LOD_COMPRESSED_DATA_MM6
                || format == MagicFileFormat.MAGIC_LOD_COMPRESSED_DATA_MM7
                || format == MagicFileFormat.MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM6
                || format == MagicFileFormat.MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM8;
    }

    private static Blob readFile(OePath path) {
        Fs.WalkResult walk = Fs.walk(path);

        FileStat stat = Fs.stat(walk.head());
        if (walk.tail().isEmpty()) {
            if (stat.type() != FileType.FILE_REGULAR)
                throw new OeException("'{}' is not a file", path.displayString());
            return Blob.fromFile(walk.head());
        }

        if (stat.type() != FileType.FILE_REGULAR)
            throw new OeException("'{}' doesn't exist", path.displayString());
        return ArchiveReader.createArchiveReader(Blob.fromFile(walk.head())).read(walk.tail().str());
    }

    private static void writeFile(OePath path, Blob data) {
        // `data` can be a mapping of the file at `path`, which opening it for writing truncates.
        byte[] copy = data.toByteArray();
        try (FileOutputStream output = new FileOutputStream(path)) {
            output.write(copy);
        }
    }

    private static Blob convertToPng(Blob data, OePath palettesLodPath) {
        MagicFileFormat format = Magic.magic(data);
        switch (format) {
            case MAGIC_PNG:
                return Blob.share(data);
            case MAGIC_PCX:
                return Png.encode(Pcx.decode(data));
            case MAGIC_LOD_IMAGE_MM6:
            case MAGIC_LOD_IMAGE_MM8: {
                LodImage lodImage = LodFormats.decodeImage(data);
                return Png.encode(ImageFunctions.makeRgbaImage(lodImage.image, lodImage.palette));
            }
            case MAGIC_LOD_PALETTE_MM6: {
                Palette palette = LodFormats.decodePalette(data);
                RgbaImage palImage = RgbaImage.uninitialized(256, 1);
                for (int i = 0; i < 256; i++)
                    palImage.set(i, 0, palette.colors[i]);
                return Png.encode(palImage);
            }
            case MAGIC_LOD_SPRITE_MM6: {
                LodSprite lodSprite = LodFormats.decodeSprite(data);
                if (palettesLodPath.isEmpty())
                    return Png.encode(lodSprite.image);

                ArchiveReader paletteReader = ArchiveReader.createArchiveReader(Blob.fromFile(palettesLodPath));
                Palette palette = LodFormats.decodePalette(
                        paletteReader.read(Format.sprintf("pal%03d", lodSprite.paletteId)));
                return Png.encode(ImageFunctions.makeRgbaImage(lodSprite.image, palette));
            }
            case MAGIC_LOD_FONT_MM6:
            case MAGIC_LOD_FONT_MM6_COMPACT:
                return Png.encode(renderFont(LodFormats.decodeFont(data)));
            default:
                throw new OeException("Can't convert {} '{}' to png",
                        MagicEnumFunctions.formatDescription(format), data.displayPath());
        }
    }

    private static int runLs(LodToolOptions options) {
        Fs.WalkResult walk = Fs.walk(options.path);

        if (!walk.tail().isEmpty()) {
            readFile(options.path); // Throws if there is no such entry.
            System.out.println(walk.tail().displayString());
            return 0;
        }

        if (Fs.stat(walk.head()).type() == FileType.FILE_DIRECTORY) {
            Fs.ls(walk.head()).stream()
                    .sorted(Comparator.comparing(DirectoryEntry::name))
                    .forEach(entry -> System.out.println(entry.name()));
            return 0;
        }

        Blob data = Blob.fromFile(walk.head());
        if (!isArchive(Magic.magic(data))) {
            System.out.println(options.path.displayString()); // Same as ls on a file.
            return 0;
        }

        for (String name : ArchiveReader.createArchiveReader(data).ls())
            System.out.println(name);
        return 0;
    }

    private static int runCat(LodToolOptions options) {
        Blob data = readFile(options.path);
        if (!options.raw)
            data = LodFormats.decodeMaybeCompressed(data);

        byte[] bytes = data.toByteArray();
        System.out.write(bytes, 0, bytes.length);
        return System.out.checkError() ? 1 : 0; // checkError() also flushes.
    }

    private static int runExtract(LodToolOptions options) {
        Blob data = readFile(options.path);
        if (!isArchive(Magic.magic(data))) {
            throw new OeException("'{}' is not a LOD, VID or SND archive, use cat to decompress a single file",
                    options.path.displayString());
        }

        ArchiveReader reader = ArchiveReader.createArchiveReader(data);
        List<String> names = reader.ls();
        for (String name : names) {
            if (!OePath.of(name).name().equals(name) || name.equals(".") || name.equals("..")) {
                throw new OeException("Entry '{}' in '{}' is not a valid file name",
                        name, options.path.displayString());
            }
        }

        Fs.mkdirs(options.output);
        for (String name : names) {
            Blob entry = reader.read(name);
            writeFile(options.output.resolve(name), options.raw ? entry : LodFormats.decodeMaybeCompressed(entry));
        }
        return 0;
    }

    private static int runConvert(LodToolOptions options) {
        if (!Ascii.toLower(options.output.extension()).equals(".png")) {
            throw new OeException("Can't convert to '{}', only png output is supported",
                    options.output.displayString());
        }

        Blob data = LodFormats.decodeMaybeCompressed(readFile(options.path));
        writeFile(options.output, convertToPng(data, options.palettesLodPath));
        return 0;
    }

    private static int runMagic(LodToolOptions options) {
        Blob data = readFile(options.path);
        MagicFileFormat format = Magic.magic(data);
        if (!isCompressed(format)) {
            System.out.println(MagicEnumFunctions.formatDescription(format));
            return 0;
        }

        System.out.println(Format.format("{} containing {}", MagicEnumFunctions.formatDescription(format),
                MagicEnumFunctions.formatDescription(Magic.magic(LodFormats.decodeMaybeCompressed(data)))));
        return 0;
    }
}
