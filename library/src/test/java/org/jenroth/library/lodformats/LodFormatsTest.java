package org.jenroth.library.lodformats;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.jenroth.library.binary.BinaryReadable;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.compression.Zlib;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Palette;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class LodFormatsTest {
    private static final byte[] TEST_DATA = ("x".repeat(1000) + "map data").getBytes(StandardCharsets.US_ASCII);

    private static byte[] testRandomString() {
        // Doesn't compress, so an entry compressed from it is longer than an MM8 image header.
        byte[] result = new byte[1000];
        int state = 1;
        for (int i = 0; i < 1000; i++) {
            state = state * 1103515245 + 12345;
            result[i] = (byte) (state >>> 24);
        }
        return result;
    }

    private static LodImage testImage() {
        LodImage result = new LodImage();
        result.image = GrayscaleImage.solid(0, 4, 2);
        for (int i = 0; i < 8; i++)
            result.image.pixels()[i] = (byte) i;
        result.palette = Palette.grayscale();
        result.zeroIsTransparent = true;
        return result;
    }

    private static Blob filled(int size, int value) {
        byte[] result = new byte[size];
        Arrays.fill(result, (byte) value);
        return Blob.view(result);
    }

    private static LodFont testFont(int leftSpacing, int rightSpacing) {
        return testFont(leftSpacing, rightSpacing, 0);
    }

    private static LodFont testFont(int leftSpacing, int rightSpacing, int trailingBytes) {
        // Glyphs this big make a compact font larger than the smallest possible MM6 font.
        LodFontHeader header = new LodFontHeader('A', 'C', 32);

        LodFontAtlas atlas = new LodFontAtlas();
        int offset = 0;
        for (int c = 'A'; c <= 'C'; c++) {
            atlas.metrics[c] = new LodFontMetrics(leftSpacing, c - 'A' + 30, rightSpacing);
            atlas.offsets[c] = offset;
            offset += header.fontHeight() * atlas.metrics[c].width();
        }

        return new LodFont(header, atlas, filled(offset + trailingBytes, 0xFF));
    }

    private static LodFontHeader_MM6 fontHeaderMm6(int firstChar, int lastChar) {
        LodFontHeader_MM6 result = new LodFontHeader_MM6();
        result.firstChar = firstChar;
        result.lastChar = lastChar;
        result.field_3 = 8;
        result.height = LodFont.MIN_HEIGHT;
        return result;
    }

    private static Blob serializeFontMm6(LodFontHeader_MM6 header, LodFontAtlas_MM6 atlas) {
        return serializeFontMm6(header, atlas, new Blob());
    }

    private static Blob serializeFontMm6(LodFontHeader_MM6 header, LodFontAtlas_MM6 atlas, Blob pixels) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            BinaryWriter writer = new BinaryWriter(stream);
            header.write(writer);
            atlas.write(writer);
            stream.write(pixels);
        }
        return result[0];
    }

    private static void assertDecodesTo(byte[] expected, Blob entry) {
        assertArrayEquals(expected, LodFormats.decodeMaybeCompressed(entry).toByteArray());
    }

    private static <T extends BinaryWritable> void assertStructRoundTrips(int size, BinaryReadable<T> read) {
        byte[] bytes = new byte[size];
        for (int i = 0; i < size; i++)
            bytes[i] = (byte) (i * 7 + 130);

        BinaryReader reader = BinaryReader.of(Blob.view(bytes));
        T value = read.read(reader);
        assertEquals(size, reader.position());
        assertArrayEquals(bytes, BlobSerialization.serialize(value).toByteArray());
    }

    @Test
    void Structs() {
        // Every packed struct should consume its size on read, and write the same bytes back.
        assertStructRoundTrips(LodCompressionHeader_MM6.SIZE, LodCompressionHeader_MM6::read);
        assertStructRoundTrips(LodCompressionHeader_MM7.SIZE, LodCompressionHeader_MM7::read);
        assertStructRoundTrips(LodImageHeader_MM6.SIZE, LodImageHeader_MM6::read);
        assertStructRoundTrips(LodImageHeader_MM8.SIZE, LodImageHeader_MM8::read);
        assertStructRoundTrips(LodSpriteHeader_MM6.SIZE, LodSpriteHeader_MM6::read);
        assertStructRoundTrips(LodSpriteLine_MM6.SIZE, LodSpriteLine_MM6::read);
        assertStructRoundTrips(LodFontHeader_MM6.SIZE, LodFontHeader_MM6::read);
        assertStructRoundTrips(LodFontMetrics_MM6.SIZE, LodFontMetrics_MM6::read);
        assertStructRoundTrips(LodFontAtlas_MM6.SIZE, LodFontAtlas_MM6::read);
        assertStructRoundTrips(LodFontAtlas_MM6Compact.SIZE, LodFontAtlas_MM6Compact::read);
    }

    @Test
    void CompressedDataMm6() {
        // MM6 compressed data, like MM6's maps, should come out of decodeMaybeCompressed decompressed.
        Blob entry = LodFormats.encodeCompressedDataMm6(Blob.view(TEST_DATA));

        assertTrue(LodFormats.detectCompressedDataMm6(entry));
        assertDecodesTo(TEST_DATA, entry);
    }

    @Test
    void CompressedDataMm6_NearMisses() {
        // Data that only looks like MM6 compressed data should come out of decodeMaybeCompressed as is.
        Blob compressed = Zlib.compress(Blob.view(TEST_DATA));
        LodCompressionHeader_MM6 header = new LodCompressionHeader_MM6();

        header.dataSize = compressed.size() + 1;
        header.decompressedSize = TEST_DATA.length;
        Blob wrongDataSize = Blob.concat(BlobSerialization.serialize(header), compressed);
        assertFalse(LodFormats.detectCompressedDataMm6(wrongDataSize));
        assertDecodesTo(wrongDataSize.toByteArray(), wrongDataSize);

        header.dataSize = TEST_DATA.length;
        header.decompressedSize = TEST_DATA.length;
        Blob notZlib = Blob.concat(BlobSerialization.serialize(header), Blob.view(TEST_DATA));
        assertFalse(LodFormats.detectCompressedDataMm6(notZlib));
        assertDecodesTo(notZlib.toByteArray(), notZlib);
    }

    @Test
    void CompressedDataMm7() {
        // MM7 compressed data should round trip through encodeCompressedDataMm7.
        Blob entry = LodFormats.encodeCompressedDataMm7(Blob.view(TEST_DATA));

        assertTrue(LodFormats.detectCompressedDataMm7(entry));
        assertDecodesTo(TEST_DATA, entry);
    }

    @Test
    void CompressedDataMm6AndMm7_BrokenChecksum() {
        // Intact zlib data with a broken adler32 checksum, like English MM6's cd3.blv, should decode all the same.
        Blob mm6 = LodFormats.encodeCompressedDataMm6(Blob.view(TEST_DATA));
        Blob mm7 = LodFormats.encodeCompressedDataMm7(Blob.view(TEST_DATA));

        for (Blob entry : new Blob[] {mm6, mm7}) {
            byte[] broken = entry.toByteArray();
            broken[broken.length - 1] ^= (byte) 0xFF;

            assertDecodesTo(TEST_DATA, Blob.view(broken));
        }
    }

    @Test
    void CompressedDataMm7_Empty() {
        // Empty data should round trip through encodeCompressedDataMm7.
        Blob entry = LodFormats.encodeCompressedDataMm7(new Blob());

        assertTrue(LodFormats.detectCompressedDataMm7(entry));
        assertEquals(0, LodFormats.decodeMaybeCompressed(entry).size());
    }

    @Test
    void CompressedDataMm7_WrongSize() {
        // Compressed data that doesn't unpack into the size its header gives should fail to decode.
        for (int delta : new int[] {-1, 1}) {
            byte[] entry = LodFormats.encodeCompressedDataMm7(Blob.view(TEST_DATA)).toByteArray();
            ByteBuffer.wrap(entry).order(ByteOrder.LITTLE_ENDIAN).putInt(12, TEST_DATA.length + delta);

            assertThrows(OeException.class, () -> LodFormats.decodeMaybeCompressed(Blob.view(entry)));
        }
    }

    @Test
    void CompressedPseudoImageMm6AndMm8() {
        // Pseudo images should decompress with either header, MM8's in EnglishT.lod and EnglishD.lod included, and
        // neither should pass for the other.
        byte[] data = testRandomString();
        Blob mm6 = LodFormats.encodeCompressedPseudoImageMm6(Blob.view(data));
        Blob mm8 = LodFormats.encodeCompressedPseudoImageMm8(Blob.view(data));

        assertTrue(LodFormats.detectCompressedPseudoImageMm6(mm6));
        assertFalse(LodFormats.detectCompressedPseudoImageMm8(mm6));
        assertFalse(LodFormats.detectCompressedPseudoImageMm6(mm8));
        assertTrue(LodFormats.detectCompressedPseudoImageMm8(mm8));
        assertDecodesTo(data, mm6);
        assertDecodesTo(data, mm8);
    }

    @Test
    void CompressedPseudoImageMm6AndMm8_Empty() {
        // Empty pseudo images, like MM6's d4bm.evt, should round trip with either header.
        LodImageHeader_MM6 header = new LodImageHeader_MM6();
        header.flags = 256;
        Blob d4bm = BlobSerialization.serialize(header);
        Blob mm6 = LodFormats.encodeCompressedPseudoImageMm6(new Blob());
        Blob mm8 = LodFormats.encodeCompressedPseudoImageMm8(new Blob());

        assertArrayEquals(d4bm.toByteArray(), mm6.toByteArray());
        assertTrue(LodFormats.detectCompressedPseudoImageMm6(mm6));
        assertFalse(LodFormats.detectCompressedPseudoImageMm8(mm6));
        assertFalse(LodFormats.detectCompressedPseudoImageMm6(mm8));
        assertTrue(LodFormats.detectCompressedPseudoImageMm8(mm8));
        for (Blob entry : new Blob[] {mm6, mm8})
            assertEquals(0, LodFormats.decodeMaybeCompressed(entry).size());
    }

    @Test
    void ImageMm6AndMm8() {
        // Images should decode with either header, MM8's in EnglishD.lod included, and neither should pass for the
        // other.
        Blob mm6 = LodFormats.encodeImageMm6(testImage());
        Blob mm8 = LodFormats.encodeImageMm8(testImage());

        assertTrue(LodFormats.detectImageMm6(mm6));
        assertFalse(LodFormats.detectImageMm8(mm6));
        assertFalse(LodFormats.detectImageMm6(mm8));
        assertTrue(LodFormats.detectImageMm8(mm8));

        for (Blob entry : new Blob[] {mm6, mm8}) {
            assertEquals(new Sizei(4, 2), LodFormats.decodeImageSize(entry));
            assertEquals(testImage(), LodFormats.decodeImage(entry));
        }
    }

    private static LodImageHeader_MM6 encodedHeader(LodImage image) {
        return LodImageHeader_MM6.read(BinaryReader.of(LodFormats.encodeImageMm6(image)));
    }

    @Test
    void ImageMm6_PowerOf2Sides() {
        // Encoded images should fill in the log2 and minus one sizes of every power of 2 side, and set flag 16 only
        // when both sides are powers of 2, like shipped images.
        LodImage image = new LodImage();

        image.image = GrayscaleImage.solid(0, 4, 2);
        LodImageHeader_MM6 header = encodedHeader(image);
        assertEquals(2, header.widthLn2);
        assertEquals(3, header.widthMinus1);
        assertEquals(1, header.heightLn2);
        assertEquals(1, header.heightMinus1);
        assertTrue((header.flags & 16) != 0);

        image.image = GrayscaleImage.solid(0, 5, 4);
        header = encodedHeader(image);
        assertEquals(0, header.widthLn2);
        assertEquals(0, header.widthMinus1);
        assertEquals(2, header.heightLn2);
        assertEquals(3, header.heightMinus1);
        assertFalse((header.flags & 16) != 0);
    }

    @Test
    void PaletteMm6() {
        // A palette should be recognized whatever its header's paletteId holds, like MM8's pal857 that has its own
        // number.
        for (int paletteId : new int[] {0, 857}) {
            byte[] entry = LodFormats.encodePaletteMm6(Palette.grayscale()).toByteArray();
            ByteBuffer.wrap(entry).order(ByteOrder.LITTLE_ENDIAN).putShort(36, (short) paletteId);

            assertTrue(LodFormats.detectPaletteMm6(Blob.view(entry)));
            assertEquals(Palette.grayscale(), LodFormats.decodePalette(Blob.view(entry)));
        }
    }

    @Test
    void FontMm6AndMm6Compact() {
        // Fonts in the MM6 layout and in the MM6 compact layout of calig.fnt should both round trip, and neither layout
        // should pass for the other.
        LodFont mm6Font = testFont(-1, 2);
        LodFont compactFont = testFont(0, 0); // The compact layout doesn't store spacing.
        Blob mm6 = LodFormats.encodeFontMm6(mm6Font);
        Blob compact = LodFormats.encodeFontMm6Compact(compactFont);

        assertTrue(LodFormats.detectFontMm6(mm6));
        assertFalse(LodFormats.detectFontMm6Compact(mm6));
        assertFalse(LodFormats.detectFontMm6(compact));
        assertTrue(LodFormats.detectFontMm6Compact(compact));
        assertEquals(mm6Font, LodFormats.decodeFont(mm6));
        assertEquals(compactFont, LodFormats.decodeFont(compact));
    }

    @Test
    void FontMm6_NegativeSpacing() {
        // Fonts with a glyph spacing below the minimum should not pass as LOD fonts.
        LodFontHeader_MM6 header = fontHeaderMm6('A', 'A');
        for (int spacing : new int[] {LodFont.MIN_GLYPH_SPACING, LodFont.MIN_GLYPH_SPACING - 1}) {
            for (LodFontMetrics_MM6 metrics : new LodFontMetrics_MM6[] {
                    new LodFontMetrics_MM6(spacing, 1, 0), new LodFontMetrics_MM6(0, 1, spacing)}) {
                LodFontAtlas_MM6 atlas = new LodFontAtlas_MM6();
                atlas.metrics['A'] = metrics;
                assertEquals(spacing == LodFont.MIN_GLYPH_SPACING,
                        LodFormats.detectFontMm6(serializeFontMm6(header, atlas)));
            }
        }
    }

    @Test
    void FontMm6_InvalidMetricsPastDetection() {
        // Fonts with invalid metrics in a glyph that detection doesn't look at should fail to decode.
        LodFontHeader_MM6 header = fontHeaderMm6('A', 'Z');
        for (int spacing : new int[] {LodFont.MIN_GLYPH_SPACING, LodFont.MIN_GLYPH_SPACING - 1}) {
            LodFontAtlas_MM6 atlas = new LodFontAtlas_MM6();
            for (int c = 'A'; c <= 'Z'; c++)
                atlas.metrics[c] = new LodFontMetrics_MM6(0, 1, 0); // All glyphs share one image at offset 0.
            atlas.metrics['Z'] = new LodFontMetrics_MM6(spacing, 1, 0);
            Blob entry = serializeFontMm6(header, atlas, filled(header.height, 0));

            assertTrue(LodFormats.detectFontMm6(entry));
            if (spacing == LodFont.MIN_GLYPH_SPACING) {
                assertDoesNotThrow(() -> LodFormats.decodeFont(entry));
            } else {
                assertThrows(OeException.class, () -> LodFormats.decodeFont(entry));
            }
        }
    }

    @Test
    void FontMm6AndMm6Compact_SingleGlyph() {
        // Fonts with a single glyph should round trip in both layouts.
        LodFontAtlas atlas = new LodFontAtlas();
        atlas.metrics['A'] = new LodFontMetrics(0, 5, 0);
        LodFont font = new LodFont(new LodFontHeader('A', 'A', 8), atlas, filled(40, 0xFF));

        Blob mm6 = LodFormats.encodeFontMm6(font);
        Blob compact = LodFormats.encodeFontMm6Compact(font);
        assertTrue(LodFormats.detectFontMm6(mm6));
        assertTrue(LodFormats.detectFontMm6Compact(compact));
        assertEquals(font, LodFormats.decodeFont(mm6));
        assertEquals(font, LodFormats.decodeFont(compact));
    }

    @Test
    void FontMm6AndMm6Compact_TrailingData() {
        // Fonts with data after their glyphs, like Russian MM6 and MM7 fonts with a stray byte, should decode all the
        // same.
        for (int trailingBytes : new int[] {1, 16}) {
            LodFont mm6Font = testFont(-1, 2, trailingBytes);
            LodFont compactFont = testFont(0, 0, trailingBytes);
            Blob mm6 = LodFormats.encodeFontMm6(mm6Font);
            Blob compact = LodFormats.encodeFontMm6Compact(compactFont);

            assertTrue(LodFormats.detectFontMm6(mm6));
            assertFalse(LodFormats.detectFontMm6Compact(mm6));
            assertFalse(LodFormats.detectFontMm6(compact));
            assertTrue(LodFormats.detectFontMm6Compact(compact));
            assertEquals(mm6Font, LodFormats.decodeFont(mm6));
            assertEquals(compactFont, LodFormats.decodeFont(compact));
        }
    }

    @Test
    void SpriteMm6() {
        // Sprite lines are placed at their begin column, lines with begin == end stay transparent, and invalid line
        // bounds fail to decode.
        for (int end : new int[] {3, 5}) {
            byte[] pixels = {1, 2, 3, 4};
            Blob compressed = Zlib.compress(Blob.view(pixels));
            LodSpriteHeader_MM6 header = new LodSpriteHeader_MM6();
            header.dataSize = compressed.size();
            header.width = 4;
            header.height = 2;
            header.paletteId = 7;
            header.decompressedSize = pixels.length;

            Blob[] entry = new Blob[1];
            try (BlobOutputStream stream = new BlobOutputStream(blob -> entry[0] = blob)) {
                BinaryWriter writer = new BinaryWriter(stream);
                header.write(writer);
                new LodSpriteLine_MM6((short) 1, (short) end, 0).write(writer);
                new LodSpriteLine_MM6((short) 2, (short) 2, 0).write(writer);
                stream.write(compressed);
            }

            assertTrue(LodFormats.detectSpriteMm6(entry[0]));
            assertEquals(new Sizei(4, 2), LodFormats.decodeSpriteSize(entry[0]));
            if (end == 3) {
                LodSprite sprite = LodFormats.decodeSprite(entry[0]);
                assertEquals(7, sprite.paletteId);
                assertEquals(GrayscaleImage.copy(new byte[] {0, 1, 2, 0, 0, 0, 0, 0}, 4, 2), sprite.image);
            } else {
                assertThrows(OeException.class, () -> LodFormats.decodeSprite(entry[0]));
            }
        }
    }
}
