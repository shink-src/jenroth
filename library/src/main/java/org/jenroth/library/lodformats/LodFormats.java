package org.jenroth.library.lodformats;

import static org.jenroth.library.logger.Logger.MM_WARNING;

import java.util.Arrays;
import java.util.function.Function;

import org.jenroth.library.binary.BinaryReadable;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.color.Color;
import org.jenroth.library.compression.Zlib;
import org.jenroth.library.compression.ZlibError;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Palette;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.streams.InputStream;

/**
 * Codecs for the formats of the entries inside LOD files. The {@code decode} functions throw {@link OeException} if the
 * entry isn't in the expected format or is corrupt.
 */
public final class LodFormats {
    private static final int PALETTE_SIZE = 0x300;
    private static final long MM7_COMPRESSION_VERSION = 91969;
    private static final byte[] MM7_COMPRESSION_SIGNATURE = {'m', 'v', 'i', 'i'};

    private LodFormats() {}

    public static boolean detectCompressedDataMm6(Blob blob) {
        if (blob.size() < LodCompressionHeader_MM6.SIZE)
            return false;

        LodCompressionHeader_MM6 header = LodCompressionHeader_MM6.read(BinaryReader.of(blob));

        return header.dataSize == blob.size() - LodCompressionHeader_MM6.SIZE && header.decompressedSize > 0
                && Zlib.detect(blob.subBlob(LodCompressionHeader_MM6.SIZE));
    }

    public static Blob decodeCompressedDataMm6(Blob blob) {
        if (!detectCompressedDataMm6(blob)) {
            throw new OeException("Cannot decode LOD entry '{}' as LOD compressed data (MM6 format)",
                    blob.displayPath());
        }
        return decodePayloadWith(blob, LodCompressionHeader_MM6::read);
    }

    public static Blob encodeCompressedDataMm6(Blob blob) {
        assert blob.size() > 0; // Detection rejects MM6 compressed data with an unpacked size of 0.
        return encodePayloadWith(blob, new LodCompressionHeader_MM6());
    }

    public static boolean detectCompressedDataMm7(Blob blob) {
        if (blob.size() < LodCompressionHeader_MM7.SIZE)
            return false;

        LodCompressionHeader_MM7 header = LodCompressionHeader_MM7.read(BinaryReader.of(blob));

        return header.version == MM7_COMPRESSION_VERSION
                && Arrays.equals(header.signature, MM7_COMPRESSION_SIGNATURE);
    }

    public static Blob decodeCompressedDataMm7(Blob blob) {
        if (!detectCompressedDataMm7(blob)) {
            throw new OeException("Cannot decode LOD entry '{}' as LOD compressed data (MM7 format)",
                    blob.displayPath());
        }
        return decodePayloadWith(blob, LodCompressionHeader_MM7::read);
    }

    public static Blob encodeCompressedDataMm7(Blob blob) {
        LodCompressionHeader_MM7 header = new LodCompressionHeader_MM7();
        header.version = MM7_COMPRESSION_VERSION;
        header.signature = MM7_COMPRESSION_SIGNATURE.clone();
        return encodePayloadWith(blob, header);
    }

    public static boolean detectCompressedPseudoImageMm6(Blob blob) {
        return detectCompressedPseudoImageWith(blob, LodImageHeader_MM6.SIZE, LodImageHeader_MM6::read);
    }

    public static Blob decodeCompressedPseudoImageMm6(Blob blob) {
        if (!detectCompressedPseudoImageMm6(blob)) {
            throw new OeException("Cannot decode LOD entry '{}' as LOD compressed pseudo image (MM6 format)",
                    blob.displayPath());
        }
        return decodePayloadWith(blob, LodImageHeader_MM6::read);
    }

    public static Blob encodeCompressedPseudoImageMm6(Blob blob) {
        LodImageHeader_MM6 header = new LodImageHeader_MM6();
        header.flags = 256;
        return encodePayloadWith(blob, header);
    }

    public static boolean detectCompressedPseudoImageMm8(Blob blob) {
        return detectCompressedPseudoImageWith(blob, LodImageHeader_MM8.SIZE, LodImageHeader_MM8::read);
    }

    public static Blob decodeCompressedPseudoImageMm8(Blob blob) {
        if (!detectCompressedPseudoImageMm8(blob)) {
            throw new OeException("Cannot decode LOD entry '{}' as LOD compressed pseudo image (MM8 format)",
                    blob.displayPath());
        }
        return decodePayloadWith(blob, LodImageHeader_MM8::read);
    }

    public static Blob encodeCompressedPseudoImageMm8(Blob blob) {
        LodImageHeader_MM8 header = new LodImageHeader_MM8();
        header.flags = 256;
        return encodePayloadWith(blob, header);
    }

    public static boolean detectImageMm6(Blob blob) {
        return detectImageWith(blob, LodImageHeader_MM6.SIZE, LodImageHeader_MM6::read);
    }

    public static LodImage decodeImageMm6(Blob blob) {
        if (!detectImageMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD image (MM6 format)", blob.displayPath());
        return decodeImageWith(blob, LodImageHeader_MM6::read);
    }

    public static Sizei decodeImageSizeMm6(Blob blob) {
        if (!detectImageMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD image (MM6 format)", blob.displayPath());
        LodImageHeader_MM6 header = LodImageHeader_MM6.read(BinaryReader.of(blob));
        return new Sizei(header.width, header.height);
    }

    public static Blob encodeImageMm6(LodImage image) {
        return encodeImageWith(image, new LodImageHeader_MM6());
    }

    public static boolean detectImageMm8(Blob blob) {
        return detectImageWith(blob, LodImageHeader_MM8.SIZE, LodImageHeader_MM8::read);
    }

    public static LodImage decodeImageMm8(Blob blob) {
        if (!detectImageMm8(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD image (MM8 format)", blob.displayPath());
        return decodeImageWith(blob, LodImageHeader_MM8::read);
    }

    public static Sizei decodeImageSizeMm8(Blob blob) {
        if (!detectImageMm8(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD image (MM8 format)", blob.displayPath());
        LodImageHeader_MM8 header = LodImageHeader_MM8.read(BinaryReader.of(blob));
        return new Sizei(header.width, header.height);
    }

    public static Blob encodeImageMm8(LodImage image) {
        return encodeImageWith(image, new LodImageHeader_MM8());
    }

    public static boolean detectPaletteMm6(Blob blob) {
        if (blob.size() < LodImageHeader_MM6.SIZE)
            return false;

        LodImageHeader_MM6 header = LodImageHeader_MM6.read(BinaryReader.of(blob));

        return header.size == 0 && header.dataSize == 0 && header.width == 0 && header.height == 0
                && header.widthLn2 == 0 && header.heightLn2 == 0 && header.widthMinus1 == 0
                && header.heightMinus1 == 0 && header.anotherPaletteId == 0 && header.decompressedSize == 0
                && header.flags == 0 && blob.size() == LodImageHeader_MM6.SIZE + PALETTE_SIZE;
    }

    public static Palette decodePaletteMm6(Blob blob) {
        if (!detectPaletteMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD palette (MM6 format)", blob.displayPath());

        BinaryReader reader = BinaryReader.of(blob);
        LodImageHeader_MM6.read(reader);
        return readPalette(reader);
    }

    public static Blob encodePaletteMm6(Palette palette) {
        return concatSerialized(new LodImageHeader_MM6(), writer -> writePalette(palette, writer));
    }

    public static boolean detectSpriteMm6(Blob blob) {
        if (blob.size() < LodSpriteHeader_MM6.SIZE)
            return false;

        LodSpriteHeader_MM6 header = LodSpriteHeader_MM6.read(BinaryReader.of(blob));

        return header.dataSize > 0 && header.width > 0 && header.height > 0
                && header.paletteId > 0 && header.unk_0 == 0 && header.emptyBottomLines <= header.height
                && blob.size() == LodSpriteHeader_MM6.SIZE + (long) header.height * LodSpriteLine_MM6.SIZE
                        + header.dataSize;
    }

    public static LodSprite decodeSpriteMm6(Blob blob) {
        if (!detectSpriteMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD sprite (MM6 format)", blob.displayPath());

        BinaryReader reader = BinaryReader.of(blob);
        LodSpriteHeader_MM6 header = LodSpriteHeader_MM6.read(reader);
        LodSpriteLine_MM6[] lines = reader.array(new LodSpriteLine_MM6[header.height], LodSpriteLine_MM6::read);

        Blob pixels = readAsBlobOrFail(reader.stream(), header.dataSize);
        if (header.decompressedSize != 0)
            pixels = uncompressEntryData(blob, pixels, header.decompressedSize);
        byte[] pixelData = pixels.toByteArray();

        LodSprite result = new LodSprite();
        result.paletteId = header.paletteId;
        result.image = GrayscaleImage.solid(0, header.width, header.height);

        for (int y = 0; y < header.height; y++) {
            LodSpriteLine_MM6 line = lines[y];

            if (line.begin() == line.end())
                continue; // Empty line.

            if (line.begin() < 0 || line.end() < 0 || line.begin() > header.width || line.end() > header.width
                    || line.begin() > line.end() || line.offset() > pixelData.length
                    || line.offset() + line.end() - line.begin() > pixelData.length) {
                throw new OeException("Cannot decode LOD entry '{}': invalid sprite line at y={}",
                        blob.displayPath(), y);
            }

            System.arraycopy(pixelData, (int) line.offset(), result.image.pixels(),
                    result.image.rowOffset(y) + line.begin(), line.end() - line.begin());
        }

        return result;
    }

    public static Sizei decodeSpriteSizeMm6(Blob blob) {
        if (!detectSpriteMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD sprite (MM6 format)", blob.displayPath());
        LodSpriteHeader_MM6 header = LodSpriteHeader_MM6.read(BinaryReader.of(blob));
        return new Sizei(header.width, header.height);
    }

    public static boolean detectFontMm6(Blob blob) {
        return detectFontWith(blob, LodFontAtlas_MM6.SIZE, LodFormats::readAtlasMm6);
    }

    public static LodFont decodeFontMm6(Blob blob) {
        if (!detectFontMm6(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD font (MM6 format)", blob.displayPath());
        return decodeFontWith(blob, LodFormats::readAtlasMm6);
    }

    public static Blob encodeFontMm6(LodFont font) {
        LodFontAtlas_MM6 atlas = new LodFontAtlas_MM6();
        LodFormatSnapshots.snapshot(font.atlas(), atlas);
        return encodeFontWith(font, atlas);
    }

    public static boolean detectFontMm6Compact(Blob blob) {
        return detectFontWith(blob, LodFontAtlas_MM6Compact.SIZE, LodFormats::readAtlasMm6Compact);
    }

    public static LodFont decodeFontMm6Compact(Blob blob) {
        if (!detectFontMm6Compact(blob))
            throw new OeException("Cannot decode LOD entry '{}' as LOD font (MM6 compact format)", blob.displayPath());
        return decodeFontWith(blob, LodFormats::readAtlasMm6Compact);
    }

    public static Blob encodeFontMm6Compact(LodFont font) {
        LodFontAtlas_MM6Compact atlas = new LodFontAtlas_MM6Compact();
        LodFormatSnapshots.snapshot(font.atlas(), atlas);
        return encodeFontWith(font, atlas);
    }

    /**
     * @param blob                          LOD compressed data in any format.
     * @return                              Uncompressed data.
     * @throws OeException                  If the format is not recognized or the data is corrupt.
     */
    public static Blob decodeCompressedData(Blob blob) {
        if (detectCompressedDataMm7(blob))
            return decodeCompressedDataMm7(blob);
        if (detectCompressedDataMm6(blob))
            return decodeCompressedDataMm6(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD compressed data", blob.displayPath());
    }

    /**
     * @param blob                          LOD compressed pseudo image in any format.
     * @return                              Uncompressed data.
     * @throws OeException                  If the format is not recognized or the data is corrupt.
     */
    public static Blob decodeCompressedPseudoImage(Blob blob) {
        if (detectCompressedPseudoImageMm6(blob))
            return decodeCompressedPseudoImageMm6(blob);
        if (detectCompressedPseudoImageMm8(blob))
            return decodeCompressedPseudoImageMm8(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD compressed pseudo image", blob.displayPath());
    }

    /**
     * Decodes LOD compressed data and LOD compressed pseudo images in any format, and returns everything else as is.
     *
     * @param blob                          {@code Blob} from a LOD file.
     * @return                              Uncompressed {@code Blob}.
     * @throws OeException                  If the data is compressed, but can't be decompressed.
     */
    public static Blob decodeMaybeCompressed(Blob blob) {
        if (detectCompressedDataMm7(blob))
            return decodeCompressedDataMm7(blob);
        if (detectCompressedDataMm6(blob))
            return decodeCompressedDataMm6(blob);
        if (detectCompressedPseudoImageMm6(blob))
            return decodeCompressedPseudoImageMm6(blob);
        if (detectCompressedPseudoImageMm8(blob))
            return decodeCompressedPseudoImageMm8(blob);
        return blob; // Not compressed.
    }

    /**
     * @param blob                          LOD image in any format, as read from a LOD file.
     * @return                              Decoded {@code LodImage}.
     * @throws OeException                  If the format is not recognized or the data is corrupt.
     */
    public static LodImage decodeImage(Blob blob) {
        if (detectImageMm6(blob))
            return decodeImageMm6(blob);
        if (detectImageMm8(blob))
            return decodeImageMm8(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD image", blob.displayPath());
    }

    /**
     * Reads the image header and returns the image size without decompressing the pixel data.
     *
     * @param blob                          LOD image in any format, as read from a LOD file.
     * @return                              Image size.
     * @throws OeException                  If the format is not recognized.
     */
    public static Sizei decodeImageSize(Blob blob) {
        if (detectImageMm6(blob))
            return decodeImageSizeMm6(blob);
        if (detectImageMm8(blob))
            return decodeImageSizeMm8(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD image", blob.displayPath());
    }

    /**
     * @param blob                          LOD palette in any format, as read from a LOD file.
     * @return                              Decoded {@code Palette}.
     * @throws OeException                  If the format is not recognized.
     */
    public static Palette decodePalette(Blob blob) {
        if (detectPaletteMm6(blob))
            return decodePaletteMm6(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD palette", blob.displayPath());
    }

    /**
     * @param blob                          LOD sprite in any format, as read from a LOD file.
     * @return                              Decoded {@code LodSprite}.
     * @throws OeException                  If the format is not recognized or the data is corrupt.
     */
    public static LodSprite decodeSprite(Blob blob) {
        if (detectSpriteMm6(blob))
            return decodeSpriteMm6(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD sprite", blob.displayPath());
    }

    /**
     * Reads the sprite header and returns the sprite size without decompressing the pixel data.
     *
     * @param blob                          LOD sprite in any format, as read from a LOD file.
     * @return                              Sprite size.
     * @throws OeException                  If the format is not recognized.
     */
    public static Sizei decodeSpriteSize(Blob blob) {
        if (detectSpriteMm6(blob))
            return decodeSpriteSizeMm6(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD sprite", blob.displayPath());
    }

    /**
     * @param blob                          LOD font in any format, as read from a LOD file and decompressed.
     * @return                              Decoded {@code LodFont}.
     * @throws OeException                  If the format is not recognized or the data is corrupt.
     */
    public static LodFont decodeFont(Blob blob) {
        if (detectFontMm6(blob))
            return decodeFontMm6(blob);
        if (detectFontMm6Compact(blob))
            return decodeFontMm6Compact(blob);
        throw new OeException("Cannot decode LOD entry '{}' as LOD font", blob.displayPath());
    }

    private static Palette readPalette(BinaryReader reader) {
        byte[] rawPalette = reader.stream().readBytesOrFail(PALETTE_SIZE);

        Palette result = new Palette();
        for (int i = 0; i < 256; i++) {
            result.colors[i] = new Color(rawPalette[i * 3] & 0xFF, rawPalette[i * 3 + 1] & 0xFF,
                    rawPalette[i * 3 + 2] & 0xFF);
        }
        return result;
    }

    private static void writePalette(Palette palette, BinaryWriter writer) {
        byte[] rawPalette = new byte[PALETTE_SIZE];
        for (int i = 0; i < 256; i++) {
            rawPalette[i * 3] = (byte) palette.colors[i].r();
            rawPalette[i * 3 + 1] = (byte) palette.colors[i].g();
            rawPalette[i * 3 + 2] = (byte) palette.colors[i].b();
        }
        writer.bytes(rawPalette);
    }

    private static Blob concatSerialized(BinaryWritable header, BinaryWritable tail) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            BinaryWriter writer = new BinaryWriter(stream);
            header.write(writer);
            tail.write(writer);
        }
        return result[0];
    }

    private static Blob readAsBlobOrFail(InputStream stream, long size) {
        // Reading past the end fails, and the cap keeps a garbage size from allocating gigabytes before that.
        return Blob.view(stream.readBytesOrFail((int) Math.min(size, stream.size() - stream.position() + 1)));
    }

    /**
     * Inflates the zlib data of a LOD entry. The unpacked size from the entry's header is the integrity check, and
     * broken zlib data that still unpacks into it is accepted with a warning, since some entries carry a broken adler32
     * checksum over intact data.
     *
     * @param blob                          LOD entry the data comes from, for error messages.
     * @param compressed                    zlib data.
     * @param decompressedSize              Unpacked size, as the entry's header gives it.
     * @return                              Unpacked data.
     * @throws OeException                  If the data doesn't unpack into exactly {@code decompressedSize} bytes.
     */
    private static Blob uncompressEntryData(Blob blob, Blob compressed, long decompressedSize) {
        Zlib.Uncompressed uncompressed = Zlib.uncompressWithErrors(compressed, decompressedSize);
        Blob result = uncompressed.data();
        if (result.size() != decompressedSize) {
            throw new OeException("Cannot decode LOD entry '{}': its data unpacks into {} bytes instead of {}",
                    blob.displayPath(), result.size(), decompressedSize);
        }

        if (uncompressed.errors().has(ZlibError.ZLIB_STREAM_ERROR)) {
            MM_WARNING("LOD entry '{}' is damaged, but still unpacks to the expected size, using it anyway",
                    blob.displayPath());
        } else if (uncompressed.errors().has(ZlibError.ZLIB_CHECKSUM_ERROR)) {
            MM_WARNING("LOD entry '{}' has a checksum that doesn't match its data, using the data anyway",
                    blob.displayPath());
        }
        return result.withDisplayPath(blob.displayPath());
    }

    /**
     * @param blob                          Font entry.
     * @param atlasSize                     Size of the atlas layout of the font.
     * @param readAtlas                     Reader of the atlas layout of the font.
     * @return                              Whether the entry starts with a LOD font header and an atlas in the given
     *                                      layout.
     */
    private static boolean detectFontWith(Blob blob, int atlasSize, Function<BinaryReader, LodFontAtlas> readAtlas) {
        if (blob.size() < LodFontHeader_MM6.SIZE + atlasSize)
            return false;

        BinaryReader reader = BinaryReader.of(blob);
        LodFontHeader_MM6 header = LodFontHeader_MM6.read(reader);
        boolean isValidHeader = header.firstChar <= header.lastChar && header.field_3 == 8 && header.field_4 == 0
                && header.field_5 == 0 && header.height >= LodFont.MIN_HEIGHT && header.height <= LodFont.MAX_HEIGHT
                && header.field_7 == 0 && header.field_8 == 0 && header.paletteCount == 0
                && Arrays.stream(header.palettes).allMatch(palette -> palette == 0);
        if (!isValidHeader)
            return false;

        // Both layouts start with the same header, so only the atlas tells them apart. In every font in MM6, MM7 and
        // MM8, reading the atlas in the wrong layout makes the metrics of all glyphs invalid, so the first 16 are
        // enough. Decoding checks the rest.
        LodFontAtlas atlas = readAtlas.apply(reader);
        for (int c = header.firstChar; c <= header.lastChar && c < header.firstChar + 16; c++)
            if (!LodFont.isValidMetrics(atlas.metrics[c]))
                return false;
        return true;
    }

    /**
     * Reads a LOD font, clearing the metrics and offsets of the characters outside {@code [firstChar, lastChar]} and
     * checking the rest.
     *
     * @param blob                          Font entry.
     * @param readAtlas                     Reader of the atlas layout of the font.
     * @return                              Decoded {@code LodFont}.
     * @throws OeException                  If a glyph's metrics are invalid, or its pixel data is out of bounds.
     */
    private static LodFont decodeFontWith(Blob blob, Function<BinaryReader, LodFontAtlas> readAtlas) {
        BinaryReader reader = BinaryReader.of(blob);
        LodFontHeader header = LodFormatSnapshots.reconstruct(LodFontHeader_MM6.read(reader));
        LodFontAtlas atlas = readAtlas.apply(reader);
        Blob pixels = Blob.view(reader.stream().readAll());

        for (int c = 0; c <= 255; c++) {
            if (c < header.firstChar() || c > header.lastChar()) {
                atlas.metrics[c] = new LodFontMetrics();
                atlas.offsets[c] = 0;
                continue;
            }

            LodFontMetrics metrics = atlas.metrics[c];
            int offset = atlas.offsets[c];
            boolean isValidGlyph = LodFont.isValidMetrics(metrics) && offset >= 0
                    && offset + (long) header.fontHeight() * metrics.width() <= pixels.size();
            if (!isValidGlyph) {
                throw new OeException("Cannot decode LOD entry '{}': invalid glyph for character #{}",
                        blob.displayPath(), c);
            }
        }

        return new LodFont(header, atlas, pixels);
    }

    private static LodFontAtlas readAtlasMm6(BinaryReader reader) {
        LodFontAtlas result = new LodFontAtlas();
        LodFormatSnapshots.reconstruct(LodFontAtlas_MM6.read(reader), result);
        return result;
    }

    private static LodFontAtlas readAtlasMm6Compact(BinaryReader reader) {
        LodFontAtlas result = new LodFontAtlas();
        LodFormatSnapshots.reconstruct(LodFontAtlas_MM6Compact.read(reader), result);
        return result;
    }

    private static Blob encodeFontWith(LodFont font, BinaryWritable atlas) {
        // A default-constructed LodFont has no glyphs, and LOD fonts can't be empty.
        assert font.header().fontHeight() > 0;

        return concatSerialized(LodFormatSnapshots.snapshot(font.header()), writer -> {
            atlas.write(writer);
            writer.bytes(font.pixels().toByteArray());
        });
    }

    private static <H extends LodImageHeader> boolean detectCompressedPseudoImageWith(Blob blob, int headerSize,
                                                                                     BinaryReadable<H> readHeader) {
        if (blob.size() < headerSize)
            return false;

        H header = readHeader.read(BinaryReader.of(blob));

        return header.size == 0 && header.width == 0 && header.height == 0
                && header.widthLn2 == 0 && header.heightLn2 == 0
                && header.paletteId == 0 && header.anotherPaletteId == 0 && (header.flags & 256) != 0
                && blob.size() == headerSize + header.dataSize;
    }

    private static <H extends LodImageHeader> boolean detectImageWith(Blob blob, int headerSize,
                                                                     BinaryReadable<H> readHeader) {
        if (blob.size() < headerSize)
            return false;

        H header = readHeader.read(BinaryReader.of(blob));

        return header.size > 0 && header.dataSize > 0 && header.width > 0 && header.height > 0
                && header.size == (long) header.width * header.height
                && (header.decompressedSize == 0 && header.dataSize >= header.size
                        || header.decompressedSize > 0 && header.decompressedSize >= header.size)
                && blob.size() == headerSize + header.dataSize + PALETTE_SIZE;
    }

    /**
     * Reads the data that follows a header with packed and unpacked sizes, and inflates it unless the unpacked size is
     * 0.
     *
     * @param blob                          LOD entry.
     * @param readHeader                    Reader of the compression or image header.
     * @return                              Unpacked data.
     * @throws OeException                  If the data is cut short or doesn't unpack into the unpacked size.
     */
    private static Blob decodePayloadWith(Blob blob, BinaryReadable<? extends LodPayloadHeader> readHeader) {
        BinaryReader reader = BinaryReader.of(blob);
        LodPayloadHeader header = readHeader.read(reader);

        Blob result;
        if (header.dataSize == blob.size()) {
            // Workaround for a bug in the original LOD writer, where header.dataSize of MM7 compressed data was equal
            // to LOD record size, instead of the size of the data that followed.
            result = Blob.view(reader.stream().readAll());
        } else {
            result = readAsBlobOrFail(reader.stream(), header.dataSize);
        }
        if (header.decompressedSize != 0)
            result = uncompressEntryData(blob, result, header.decompressedSize);
        return result.withDisplayPath(blob.displayPath());
    }

    /**
     * Deflates {@code blob} and puts {@code header} in front of it, with the packed and unpacked sizes filled in.
     *
     * <p>An empty {@code blob} is written as just the header, with both sizes set to 0. Deflating it wouldn't round
     * trip, since decoders treat an unpacked size of 0 as uncompressed data.
     *
     * @param blob                          Data to compress.
     * @param header                        Header to write.
     * @return                              LOD entry.
     */
    private static Blob encodePayloadWith(Blob blob, LodPayloadHeader header) {
        if (blob.size() == 0) {
            header.dataSize = 0;
            header.decompressedSize = 0;
            return BlobSerialization.serialize(header);
        }

        Blob compressed = Zlib.compress(blob);
        header.dataSize = compressed.size();
        header.decompressedSize = blob.size();
        return Blob.concat(BlobSerialization.serialize(header), compressed);
    }

    private static <H extends LodImageHeader> LodImage decodeImageWith(Blob blob, BinaryReadable<H> readHeader) {
        BinaryReader reader = BinaryReader.of(blob);
        H header = readHeader.read(reader);

        Blob pixels = readAsBlobOrFail(reader.stream(), header.dataSize);
        if (header.decompressedSize != 0)
            pixels = uncompressEntryData(blob, pixels, header.decompressedSize);

        // Detection and uncompressEntryData check the sizes.
        assert pixels.size() >= (long) header.width * header.height;

        LodImage result = new LodImage();
        result.palette = readPalette(reader);
        result.zeroIsTransparent = (header.flags & 512) != 0;

        // TODO(captainurist): just store blob in GrayscaleImage, no need to copy here.
        result.image = GrayscaleImage.copy(pixels.toByteArray(), header.width, header.height);
        return result;
    }

    private static Blob encodeImageWith(LodImage image, LodImageHeader header) {
        int width = image.image.width();
        int height = image.image.height();
        // Detection rejects empty images, and the header stores 16-bit sizes.
        assert width > 0 && height > 0 && width <= 0xFFFF && height <= 0xFFFF;
        Blob compressed = Zlib.compress(Blob.view(image.image.pixels()));

        header.size = (long) width * height;
        header.dataSize = compressed.size();
        header.width = width;
        header.height = height;

        // Shipped images fill in the log2 and minus one sizes of every power of 2 side, and set flag 16 when both are.
        boolean isWidthPowerOf2 = Integer.bitCount(width) == 1;
        boolean isHeightPowerOf2 = Integer.bitCount(height) == 1;
        if (isWidthPowerOf2) {
            header.widthLn2 = (short) Integer.numberOfTrailingZeros(width);
            header.widthMinus1 = (short) (width - 1);
        }
        if (isHeightPowerOf2) {
            header.heightLn2 = (short) Integer.numberOfTrailingZeros(height);
            header.heightMinus1 = (short) (height - 1);
        }
        if (isWidthPowerOf2 && isHeightPowerOf2)
            header.flags |= 16;

        header.decompressedSize = (long) width * height;
        if (image.zeroIsTransparent)
            header.flags |= 512;

        return concatSerialized(header, writer -> {
            writer.bytes(compressed.toByteArray());
            writePalette(image.palette, writer);
        });
    }
}
