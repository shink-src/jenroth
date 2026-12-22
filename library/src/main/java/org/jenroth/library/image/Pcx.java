package org.jenroth.library.image;

import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

public final class Pcx {
    private static final int PCX_VERSION_2_5 = 0;
    private static final int PCX_VERSION_NOT_VALID = 1;
    private static final int PCX_VERSION_3_0 = 5;

    private static final int HEADER_SIZE = 128;

    // A larger scanline means a negative bytes_per_row in the header.
    private static final int MAX_BYTES_PER_SCANLINE = 3 * Short.MAX_VALUE;

    private Pcx() {}

    private record PcxHeader(int manufacturer, int version, int compression, int bpp,
                             int xmin, int ymin, int xmax, int ymax, int nplanes, int bytesPerRow) {
        Sizei size() {
            return new Sizei(xmax - xmin + 1, ymax - ymin + 1);
        }

        int bytesPerScanline() {
            return nplanes * bytesPerRow;
        }
    }

    public static RgbaImage decode(Blob data) {
        PcxHeader header = decodeHeader(data);

        Sizei size = header.size();
        int bytesPerScanline = header.bytesPerScanline();

        RgbaImage result = RgbaImage.uninitialized(size);
        int[] pixels = result.pixels();

        byte[] scanline = new byte[bytesPerScanline];
        BytesReader reader = new BytesReader(data.toByteArray(), HEADER_SIZE);

        for (int y = 0; y < size.h(); y++) {
            if (!decodeRleLine(reader, scanline, header.compression() != 0))
                throw new OeException("PCX image data is corrupted in '{}'", data.displayPath());

            int offset = result.rowOffset(y);
            if (header.nplanes() == 1) {
                for (int x = 0; x < size.w(); x++) {
                    int value = scanline[x] & 0xFF;
                    pixels[offset + x] = new Color(value, value, value).c32();
                }
            } else {
                assert header.nplanes() == 3;
                for (int x = 0; x < size.w(); x++)
                    pixels[offset + x] = new Color(scanline[x], scanline[x + header.bytesPerRow()],
                            scanline[x + (header.bytesPerRow() << 1)]).c32();
            }
        }

        return result;
    }

    public static Sizei decodeSize(Blob data) {
        return decodeHeader(data).size();
    }

    public static Blob encode(RgbaImage image) {
        assert !image.isEmpty();

        int width = image.width();
        int height = image.height();

        // Pcx lines are padded to the next even byte boundary.
        int pitch = width;
        if ((pitch & 1) != 0)
            pitch = pitch + 1;

        // The pcx file can be larger than uncompressed: pcx header and no compression at 24 bits worst case doubles in
        // size.
        byte[] output = new byte[Math.toIntExact(HEADER_SIZE + 3L * pitch * height * 2)];
        writeHeader(output, width, height);
        int outputPos = HEADER_SIZE;

        byte[] lineRgb = new byte[3 * pitch];
        int[] input = image.pixels();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = input[y * width + x];
                lineRgb[x] = (byte) pixel;
                lineRgb[pitch + x] = (byte) (pixel >>> 8);
                lineRgb[2 * pitch + x] = (byte) (pixel >>> 16);
            }
            for (int p = 0; p < 3; p++)
                outputPos = encodeOneLine(output, outputPos, lineRgb, p * pitch, pitch);
        }

        return Blob.copy(output, 0, outputPos);
    }

    public static boolean detect(Blob data) {
        if (data.size() < 4)
            return false;

        // Check for PCX signature:
        // - s[0] should be 0x0A (PCX identifier).
        // - s[1] should be one of the valid version numbers (0x00, 0x02, 0x03, 0x04, 0x05)
        // - s[2] should be 0x01 (indicating RLE encoding)
        // - s[3] should be one of the common bits per pixel values (0x01, 0x02, 0x04, 0x08)
        if (data.get(0) != 0x0A)
            return false;
        byte version = data.get(1);
        if (version != 0x00 && version != 0x02 && version != 0x03 && version != 0x04 && version != 0x05)
            return false;
        if (data.get(2) != 0x01)
            return false;
        byte bpp = data.get(3);
        return bpp == 0x01 || bpp == 0x02 || bpp == 0x04 || bpp == 0x08;
    }

    private static final class BytesReader {
        private final byte[] buffer;
        private int pos;

        BytesReader(byte[] buffer, int pos) {
            this.buffer = buffer;
            this.pos = pos;
        }

        int bytesLeft() {
            return buffer.length - pos;
        }

        int readByte() {
            return bytesLeft() > 0 ? buffer[pos++] & 0xFF : 0;
        }

        void read(byte[] dst, int size) {
            int sizeMin = Math.min(bytesLeft(), size);
            System.arraycopy(buffer, pos, dst, 0, sizeMin);
            pos += sizeMin;
        }
    }

    private static boolean decodeRleLine(BytesReader reader, byte[] dst, boolean compressed) {
        int i = 0;

        if (reader.bytesLeft() < 1)
            return false;

        if (compressed) {
            while (i < dst.length && reader.bytesLeft() > 0) {
                int run = 1;
                int value = reader.readByte();
                if (value >= 0xC0 && reader.bytesLeft() > 0) {
                    run = value & 0x3F;
                    value = reader.readByte();
                }
                while (i < dst.length && run-- > 0)
                    dst[i++] = (byte) value;
            }
        } else {
            reader.read(dst, dst.length);
        }
        return true;
    }

    private static PcxHeader decodeHeader(Blob data) {
        if (data.size() < HEADER_SIZE)
            throw new OeException("PCX image '{}' too small, expected at least {} bytes, got {}", data.displayPath(),
                    HEADER_SIZE, data.size());

        byte[] bytes = new byte[HEADER_SIZE];
        data.get(0, bytes, 0, HEADER_SIZE);
        PcxHeader header = new PcxHeader(bytes[0], bytes[1], bytes[2], bytes[3],
                readInt16(bytes, 4), readInt16(bytes, 6), readInt16(bytes, 8), readInt16(bytes, 10),
                bytes[65], readInt16(bytes, 66));

        // Check that it's PCX and its version.
        if (header.manufacturer() != 0x0a)
            throw new OeException("Invalid PCX starting byte in image '{}', expected {:02x}, got {:02x}",
                    data.displayPath(), 0x0a, header.manufacturer());

        if (header.version() < PCX_VERSION_2_5 || header.version() == PCX_VERSION_NOT_VALID
                || header.version() > PCX_VERSION_3_0)
            throw new OeException("Invalid PCX version '{}' in '{}'", header.version(), data.displayPath());

        Sizei size = header.size();
        int bytesPerScanline = header.bytesPerScanline();

        // Corruption check.
        long uncompressedLimit = size.h() > 0 ? (data.size() - HEADER_SIZE) / size.h() : 0;
        if (Integer.compareUnsigned(bytesPerScanline, (size.w() * header.bpp() * header.nplanes() + 7) / 8) < 0
                || (header.compression() == 0 && Integer.toUnsignedLong(bytesPerScanline) > uncompressedLimit)
                || Integer.compareUnsigned(bytesPerScanline, MAX_BYTES_PER_SCANLINE) > 0)
            throw new OeException("PCX header corrupted in '{}'", data.displayPath());

        if ((header.nplanes() != 3 && header.nplanes() != 1) || header.bpp() != 8)
            throw new OeException(
                    "Unsupported PCX format in '{}', only 8-bit and 24-bit PCX images are supported",
                    data.displayPath());

        return header;
    }

    private static int readInt16(byte[] bytes, int offset) {
        return (short) ((bytes[offset] & 0xFF) | (bytes[offset + 1] << 8));
    }

    private static void writeInt16(byte[] bytes, int offset, int value) {
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >>> 8);
    }

    private static void writeHeader(byte[] header, int width, int height) {
        int pitch = width;
        if ((width & 1) != 0)
            pitch = width + 1;

        header[0] = 10; // Manufacturer.
        header[1] = PCX_VERSION_3_0;
        header[2] = 1; // Compression.
        header[3] = 8; // Bits per pixel.
        writeInt16(header, 8, width - 1); // xmax.
        writeInt16(header, 10, height - 1); // ymax.
        writeInt16(header, 12, 75); // hdpi.
        writeInt16(header, 14, 75); // vdpi.
        header[65] = 3; // Number of planes.
        writeInt16(header, 66, pitch); // Bytes per row.
        writeInt16(header, 68, 1); // Palette info.
    }

    private static int encodeOneLine(byte[] output, int outputPos, byte[] line, int lineStart, int lineSize) {
        int input = lineStart;
        int end = lineStart + lineSize;

        while (input < end) {
            byte value = line[input++];

            int count = 1;
            while (count < 63 && input < end && line[input] == value) {
                input++;
                count++;
            }

            if (count > 1 || (value & 0xC0) != 0)
                output[outputPos++] = (byte) (0xC0 + count);
            output[outputPos++] = value;
        }

        return outputPos;
    }
}
