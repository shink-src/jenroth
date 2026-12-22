package org.jenroth.library.image;

import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.zip.Adler32;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.jenroth.library.geometry.Sizei;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

/**
 * PNG decoding and encoding that behaves like the libpng simplified API.
 *
 * <p>Decoding converts to 8-bit RGBA with sRGB gamma. Files with 16-bit samples and no gamma information are treated as
 * linear. Encoding writes the same bytes as libpng does with its default settings.
 */
public final class Png {
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private static final int MAX_SIDE = 1_000_000; // Libpng user limit on width and height.

    private static final int GAMMA_ONE = 100000; // Gamma values are fixed point, scaled by 100000.
    private static final int GAMMA_SRGB = 220000;
    private static final int GAMMA_SRGB_INVERSE = 45455;
    private static final int GAMMA_THRESHOLD = 5000;

    private static final int COLOR_TYPE_GRAY = 0;
    private static final int COLOR_TYPE_RGB = 2;
    private static final int COLOR_TYPE_PALETTE = 3;
    private static final int COLOR_TYPE_GRAY_ALPHA = 4;
    private static final int COLOR_TYPE_RGBA = 6;

    private static final int FILTER_NONE = 1;
    private static final int FILTER_SUB = 2;
    private static final int FILTER_UP = 4;
    private static final int FILTER_AVG = 8;
    private static final int FILTER_PAETH = 16;
    private static final int ALL_FILTERS = FILTER_NONE | FILTER_SUB | FILTER_UP | FILTER_AVG | FILTER_PAETH;

    private static final int IDAT_SIZE = 8192;

    private Png() {}

    public static RgbaImage decode(Blob data) {
        Info info = parse(data);

        if ((long) info.width * info.height * 4 > Integer.MAX_VALUE)
            throw decodeError(data, "memory image too large");

        WritableRaster raster = readRaster(data, info);

        RgbaImage result = RgbaImage.uninitialized(info.width, info.height);
        convert(info, raster, result.pixels());
        return result;
    }

    public static Sizei decodeSize(Blob data) {
        Info info = parse(data);
        return new Sizei(info.width, info.height);
    }

    public static Blob encode(RgbaImage image) {
        int[] pixels = image.pixels();
        byte[] rows = new byte[pixels.length * 4];
        for (int i = 0; i < pixels.length; i++) {
            int c32 = pixels[i];
            rows[4 * i] = (byte) c32;
            rows[4 * i + 1] = (byte) (c32 >>> 8);
            rows[4 * i + 2] = (byte) (c32 >>> 16);
            rows[4 * i + 3] = (byte) (c32 >>> 24);
        }
        return encode(rows, image.width(), image.height(), 4, COLOR_TYPE_RGBA);
    }

    public static Blob encode(GrayscaleImage image) {
        return encode(image.pixels(), image.width(), image.height(), 1, COLOR_TYPE_GRAY);
    }

    public static boolean detect(Blob data) {
        // PNG files start with an 8-byte signature.
        if (data.size() < SIGNATURE.length)
            return false;

        for (int i = 0; i < SIGNATURE.length; i++)
            if (data.get(i) != SIGNATURE[i])
                return false;
        return true;
    }

    /** Header and the chunks that affect decoding. */
    private static final class Info {
        private int width;
        private int height;
        private int bitDepth;
        private int colorType;
        private byte[] ihdr;
        private byte[] palette; // RGB triplets.
        private byte[] transparency;
        private byte[] significantBits;
        private boolean srgb = false;
        private long gamma = 0;
        private final ByteArrayOutputStream imageData = new ByteArrayOutputStream();
    }

    private static OeException decodeError(Blob data, String message) {
        return new OeException("Failed to read PNG image '{}' ({}).", data.displayPath(), message);
    }

    private static Info parse(Blob data) {
        if (!detect(data))
            throw decodeError(data, "Not a PNG file");

        byte[] bytes = data.toByteArray();
        Info info = new Info();
        boolean seenData = false;
        CRC32 crc = new CRC32();

        int pos = SIGNATURE.length;
        while (bytes.length - pos >= 8) {
            long length = readUint32(bytes, pos);
            String type = new String(bytes, pos + 4, 4, StandardCharsets.ISO_8859_1);
            int start = pos + 8;
            boolean critical = (bytes[pos + 4] & 0x20) == 0;

            if (info.ihdr == null && !type.equals("IHDR"))
                throw decodeError(data, "Missing IHDR before " + type);
            if (type.equals("IDAT"))
                seenData = true;
            else if (seenData && !type.equals("IEND") && !critical) {
                if (length + 4 > bytes.length - start)
                    break;
                pos = start + (int) length + 4;
                continue; // Ancillary chunks after the image data don't affect decoding.
            }

            if (length + 4 > bytes.length - start) {
                if (type.equals("IDAT")) {
                    info.imageData.write(bytes, start, (int) Math.min(length, bytes.length - start));
                    break;
                }
                if (seenData)
                    break;
                throw decodeError(data, "Read Error");
            }

            int size = (int) length;
            crc.reset();
            crc.update(bytes, pos + 4, size + 4);
            boolean crcOk = (int) crc.getValue() == (int) readUint32(bytes, start + size);
            if (!crcOk && critical)
                throw decodeError(data, type + ": CRC error");

            if (crcOk) {
                switch (type) {
                    case "IHDR" -> readHeader(data, info, Arrays.copyOfRange(bytes, start, start + size));
                    case "PLTE" -> {
                        if (size % 3 != 0 || size > 3 * 256)
                            throw decodeError(data, "Invalid palette");
                        info.palette = Arrays.copyOfRange(bytes, start, start + size);
                    }
                    case "IDAT" -> info.imageData.write(bytes, start, size);
                    case "tRNS" -> info.transparency = Arrays.copyOfRange(bytes, start, start + size);
                    case "sBIT" -> info.significantBits = Arrays.copyOfRange(bytes, start, start + size);
                    case "sRGB" -> info.srgb = size == 1;
                    case "gAMA" -> {
                        if (size == 4)
                            info.gamma = readUint32(bytes, start);
                    }
                    case "IEND" -> {}
                    default -> {
                        if (critical)
                            throw decodeError(data, type + ": unhandled critical chunk");
                    }
                }
            }

            if (type.equals("IEND"))
                break;
            pos = start + size + 4;
        }

        if (info.ihdr == null)
            throw decodeError(data, "Read Error");
        if (!seenData)
            throw decodeError(data, "Read Error");
        if (info.colorType == COLOR_TYPE_PALETTE && info.palette == null)
            throw decodeError(data, "Missing PLTE before IDAT");
        return info;
    }

    private static void readHeader(Blob data, Info info, byte[] ihdr) {
        if (ihdr.length != 13 || info.ihdr != null)
            throw decodeError(data, "Invalid IHDR data");

        long width = readUint32(ihdr, 0);
        long height = readUint32(ihdr, 4);
        int bitDepth = ihdr[8] & 0xFF;
        int colorType = ihdr[9] & 0xFF;
        boolean validDepth = switch (colorType) {
            case COLOR_TYPE_GRAY -> bitDepth == 1 || bitDepth == 2 || bitDepth == 4 || bitDepth == 8 || bitDepth == 16;
            case COLOR_TYPE_PALETTE -> bitDepth == 1 || bitDepth == 2 || bitDepth == 4 || bitDepth == 8;
            case COLOR_TYPE_RGB, COLOR_TYPE_GRAY_ALPHA, COLOR_TYPE_RGBA -> bitDepth == 8 || bitDepth == 16;
            default -> false;
        };
        if (width == 0 || height == 0 || width > MAX_SIDE || height > MAX_SIDE || !validDepth
                || ihdr[10] != 0 || ihdr[11] != 0 || (ihdr[12] & 0xFF) > 1)
            throw decodeError(data, "Invalid IHDR data");

        info.ihdr = ihdr;
        info.width = (int) width;
        info.height = (int) height;
        info.bitDepth = bitDepth;
        info.colorType = colorType;
    }

    private static WritableRaster readRaster(Blob data, Info info) {
        // Only the chunks that define raw samples are passed on, so that ImageIO doesn't apply any conversions.
        ByteArrayOutputStream stripped = new ByteArrayOutputStream();
        stripped.writeBytes(SIGNATURE);
        writeChunk(stripped, "IHDR", info.ihdr, 0, info.ihdr.length);
        if (info.colorType == COLOR_TYPE_PALETTE)
            writeChunk(stripped, "PLTE", info.palette, 0, Math.min(info.palette.length, 3 << info.bitDepth));
        byte[] imageData = info.imageData.toByteArray();
        writeChunk(stripped, "IDAT", imageData, 0, imageData.length);
        writeChunk(stripped, "IEND", imageData, 0, 0);

        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("png");
        ImageReader reader = readers.next();
        try (MemoryCacheImageInputStream in =
                     new MemoryCacheImageInputStream(new ByteArrayInputStream(stripped.toByteArray()))) {
            reader.setInput(in, true, true);
            BufferedImage image = reader.read(0);
            return image.getRaster();
        } catch (IOException | RuntimeException e) {
            throw new OeException(e, "Failed to read PNG image '{}' ({}).", data.displayPath(), e.getMessage());
        } finally {
            reader.dispose();
        }
    }

    private static void convert(Info info, WritableRaster raster, int[] out) {
        int depth = info.bitDepth;
        boolean sixteen = depth == 16;

        long fileGamma = info.srgb ? GAMMA_SRGB_INVERSE
                : info.gamma > 0 ? info.gamma
                : sixteen ? GAMMA_ONE : GAMMA_SRGB_INVERSE;
        boolean applyGamma = gammaSignificant((long) Math.floor(fileGamma * 1e-5 * GAMMA_SRGB + 0.5));
        long correction = (long) Math.floor(1e15 / GAMMA_SRGB / fileGamma + 0.5);

        // Maps a sample of the input depth to an 8-bit output color component.
        int[] colorTable;
        int[] alphaTable;
        if (sixteen) {
            alphaTable = new int[65536];
            for (int v = 0; v < 65536; v++)
                alphaTable[v] = scale16(v);
            colorTable = applyGamma ? gammaTable16(info, correction) : alphaTable;
        } else {
            int max = (1 << depth) - 1;
            colorTable = new int[max + 1];
            alphaTable = new int[max + 1];
            for (int v = 0; v <= max; v++) {
                alphaTable[v] = v * 255 / max;
                colorTable[v] = applyGamma ? gammaCorrect8(alphaTable[v], correction) : alphaTable[v];
            }
        }

        int[] palette = null;
        if (info.colorType == COLOR_TYPE_PALETTE)
            palette = expandPalette(info, applyGamma, correction);

        int[] key = transparencyKey(info);
        int width = info.width;
        int bands = raster.getNumBands();
        int[] row = new int[width * bands];

        for (int y = 0; y < info.height; y++) {
            raster.getPixels(0, y, width, 1, row);
            for (int x = 0; x < width; x++) {
                int i = x * bands;
                int color = switch (info.colorType) {
                    case COLOR_TYPE_PALETTE -> palette[row[i] & 0xFF];
                    case COLOR_TYPE_GRAY -> {
                        int v = colorTable[row[i]];
                        int a = key != null && row[i] == key[0] ? 0 : 255;
                        yield rgba(v, v, v, a);
                    }
                    case COLOR_TYPE_GRAY_ALPHA -> {
                        int v = colorTable[row[i]];
                        yield rgba(v, v, v, alphaTable[row[i + 1]]);
                    }
                    case COLOR_TYPE_RGB -> {
                        boolean transparent = key != null
                                && row[i] == key[0] && row[i + 1] == key[1] && row[i + 2] == key[2];
                        yield rgba(colorTable[row[i]], colorTable[row[i + 1]], colorTable[row[i + 2]],
                                transparent ? 0 : 255);
                    }
                    default -> rgba(colorTable[row[i]], colorTable[row[i + 1]], colorTable[row[i + 2]],
                            alphaTable[row[i + 3]]);
                };
                out[y * width + x] = color;
            }
        }
    }

    private static int[] expandPalette(Info info, boolean applyGamma, long correction) {
        int[] result = new int[256];
        int count = Math.min(info.palette.length / 3, 1 << info.bitDepth);
        for (int i = 0; i < 256; i++) {
            int r = 0;
            int g = 0;
            int b = 0;
            if (i < count) {
                r = info.palette[3 * i] & 0xFF;
                g = info.palette[3 * i + 1] & 0xFF;
                b = info.palette[3 * i + 2] & 0xFF;
                if (applyGamma) {
                    r = gammaCorrect8(r, correction);
                    g = gammaCorrect8(g, correction);
                    b = gammaCorrect8(b, correction);
                }
            }
            boolean hasAlpha = info.transparency != null && i < Math.min(info.transparency.length, count);
            result[i] = rgba(r, g, b, hasAlpha ? info.transparency[i] & 0xFF : 255);
        }
        return result;
    }

    private static int[] transparencyKey(Info info) {
        byte[] trns = info.transparency;
        int channels = info.colorType == COLOR_TYPE_GRAY ? 1 : info.colorType == COLOR_TYPE_RGB ? 3 : 0;
        if (channels == 0 || trns == null || trns.length != 2 * channels)
            return null;

        int mask = (1 << info.bitDepth) - 1;
        int[] result = new int[channels];
        for (int i = 0; i < channels; i++)
            result[i] = (((trns[2 * i] & 0xFF) << 8) | (trns[2 * i + 1] & 0xFF)) & mask;
        return result;
    }

    private static int rgba(int r, int g, int b, int a) {
        return r | (g << 8) | (b << 16) | (a << 24);
    }

    private static int scale16(int value) {
        return (value * 255 + 32895) >>> 16;
    }

    private static boolean gammaSignificant(long gamma) {
        return gamma < GAMMA_ONE - GAMMA_THRESHOLD || gamma > GAMMA_ONE + GAMMA_THRESHOLD;
    }

    private static int gammaCorrect8(int value, long correction) {
        if (value > 0 && value < 255 && gammaSignificant(correction))
            return (int) Math.floor(255 * StrictMath.pow(value / 255.0, correction * 0.00001) + 0.5);
        return value;
    }

    /**
     * The 16-bit to 8-bit gamma table of libpng. It only looks at the upper bits of each sample, 11 bits by default.
     */
    private static int[] gammaTable16(Info info, long correction) {
        int significant = 0;
        if (info.significantBits != null) {
            boolean color = info.colorType == COLOR_TYPE_RGB || info.colorType == COLOR_TYPE_RGBA;
            for (int i = 0; i < Math.min(color ? 3 : 1, info.significantBits.length); i++)
                significant = Math.max(significant, info.significantBits[i] & 0xFF);
        }
        int shift = significant > 0 && significant < 16 ? 16 - significant : 0;
        shift = Math.min(Math.max(shift, 16 - 11), 8);

        long inverse = (long) Math.floor(1e10 / correction + 0.5);
        int max = (1 << (16 - shift)) - 1;
        int[] reduced = new int[max + 1];
        int last = 0;
        for (int i = 0; i < 255; i++) {
            int out = i * 257;
            int bound = out + 128;
            if (bound < 65535)
                bound = (int) Math.floor(65535 * StrictMath.pow(bound / 65535.0, inverse * 0.00001) + 0.5);
            bound = (int) (((long) bound * max + 32768) / 65535) + 1;
            while (last < bound && last <= max)
                reduced[last++] = scale16(out);
        }
        while (last <= max)
            reduced[last++] = 255;

        int[] result = new int[65536];
        for (int v = 0; v < 65536; v++)
            result[v] = reduced[v >>> shift];
        return result;
    }

    private static Blob encode(byte[] pixels, int width, int height, int bytesPerPixel, int colorType) {
        if (width == 0 || height == 0)
            throw new OeException("Failed to encode PNG image ({})", "Image width or height is zero in IHDR");

        int filters = ALL_FILTERS;
        if (height == 1)
            filters &= ~(FILTER_UP | FILTER_AVG | FILTER_PAETH);
        if (width == 1)
            filters &= ~(FILTER_SUB | FILTER_AVG | FILTER_PAETH);

        byte[] filtered = filter(pixels, width * bytesPerPixel, height, bytesPerPixel, filters);
        byte[] stream = compress(filtered, filters != FILTER_NONE);

        byte[] ihdr = new byte[13];
        writeUint32(ihdr, 0, width);
        writeUint32(ihdr, 4, height);
        ihdr[8] = 8; // Bit depth.
        ihdr[9] = (byte) colorType;

        ByteArrayOutputStream result = new ByteArrayOutputStream();
        result.writeBytes(SIGNATURE);
        writeChunk(result, "IHDR", ihdr, 0, ihdr.length);
        writeChunk(result, "sRGB", new byte[] {0}, 0, 1); // Perceptual rendering intent.
        for (int pos = 0; pos < stream.length; pos += IDAT_SIZE)
            writeChunk(result, "IDAT", stream, pos, Math.min(IDAT_SIZE, stream.length - pos));
        writeChunk(result, "IEND", stream, 0, 0);
        return Blob.view(result.toByteArray());
    }

    /**
     * Filters every row with the filter that gives the minimum sum of absolute differences, as libpng does.
     */
    private static byte[] filter(byte[] pixels, int rowBytes, int height, int bytesPerPixel, int filters) {
        byte[] result = new byte[Math.multiplyExact(rowBytes + 1, height)];
        byte[] previous = new byte[rowBytes];
        byte[] row = new byte[rowBytes];
        byte[] candidate = new byte[rowBytes];
        byte[] best = new byte[rowBytes];

        for (int y = 0; y < height; y++) {
            System.arraycopy(pixels, y * rowBytes, row, 0, rowBytes);

            int bestType = 0;
            System.arraycopy(row, 0, best, 0, rowBytes);
            long minimum = filters != FILTER_NONE ? sumOfAbsolutes(row) : 0;

            for (int type = 1; type <= 4; type++) {
                if ((filters & (1 << type)) == 0)
                    continue;

                for (int i = 0; i < rowBytes; i++) {
                    int left = i >= bytesPerPixel ? row[i - bytesPerPixel] & 0xFF : 0;
                    int up = previous[i] & 0xFF;
                    int upLeft = i >= bytesPerPixel ? previous[i - bytesPerPixel] & 0xFF : 0;
                    int prediction = switch (type) {
                        case 1 -> left;
                        case 2 -> up;
                        case 3 -> (left + up) / 2;
                        default -> paeth(left, up, upLeft);
                    };
                    candidate[i] = (byte) ((row[i] & 0xFF) - prediction);
                }

                long sum = sumOfAbsolutes(candidate);
                if (sum < minimum) {
                    minimum = sum;
                    bestType = type;
                    byte[] swap = best;
                    best = candidate;
                    candidate = swap;
                }
            }

            result[y * (rowBytes + 1)] = (byte) bestType;
            System.arraycopy(best, 0, result, y * (rowBytes + 1) + 1, rowBytes);

            byte[] swap = previous;
            previous = row;
            row = swap;
        }
        return result;
    }

    private static long sumOfAbsolutes(byte[] row) {
        long sum = 0;
        for (byte b : row)
            sum += Math.abs((int) b);
        return sum;
    }

    private static int paeth(int left, int up, int upLeft) {
        int p = up - upLeft;
        int pc = left - upLeft;
        int pa = Math.abs(p);
        int pb = Math.abs(pc);
        pc = Math.abs(p + pc);
        if (pa <= pb && pa <= pc)
            return left;
        return pb <= pc ? up : upLeft;
    }

    /**
     * Produces the zlib stream libpng produces: default compression level, and a zlib header whose window size is
     * reduced to fit small inputs.
     */
    private static byte[] compress(byte[] data, boolean filtered) {
        ByteArrayOutputStream result = new ByteArrayOutputStream();

        int windowBits = 15;
        if (data.length <= 16384) {
            int halfWindow = 1 << (windowBits - 1);
            while (data.length + 262 <= halfWindow) {
                halfWindow >>= 1;
                windowBits--;
            }
        }
        int cmf = ((windowBits - 8) << 4) | 8;
        int flg = 2 << 6; // Default compression level.
        flg += 31 - (cmf * 256 + flg) % 31;

        if (data.length <= 16384) {
            int cinfo = cmf >> 4;
            int halfWindow = 1 << (cinfo + 7);
            if (data.length <= halfWindow) {
                do {
                    halfWindow >>= 1;
                    cinfo--;
                } while (cinfo > 0 && data.length <= halfWindow);
                cmf = (cmf & 0x0F) | (cinfo << 4);
                flg &= 0xE0;
                flg += 0x1F - ((cmf << 8) + flg) % 0x1F;
            }
        }
        result.write(cmf);
        result.write(flg);

        try (Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true)) {
            if (filtered)
                deflater.setStrategy(Deflater.FILTERED);
            deflater.setInput(data);
            deflater.finish();
            byte[] buffer = new byte[IDAT_SIZE];
            while (!deflater.finished())
                result.write(buffer, 0, deflater.deflate(buffer));
        }

        Adler32 adler = new Adler32();
        adler.update(data);
        byte[] trailer = new byte[4];
        writeUint32(trailer, 0, (int) adler.getValue());
        result.writeBytes(trailer);
        return result.toByteArray();
    }

    private static void writeChunk(ByteArrayOutputStream out, String type, byte[] data, int offset, int length) {
        byte[] header = new byte[8];
        writeUint32(header, 0, length);
        for (int i = 0; i < 4; i++)
            header[4 + i] = (byte) type.charAt(i);

        CRC32 crc = new CRC32();
        crc.update(header, 4, 4);
        crc.update(data, offset, length);
        byte[] trailer = new byte[4];
        writeUint32(trailer, 0, (int) crc.getValue());

        out.writeBytes(header);
        out.write(data, offset, length);
        out.writeBytes(trailer);
    }

    private static long readUint32(byte[] data, int offset) {
        return ((data[offset] & 0xFFL) << 24) | ((data[offset + 1] & 0xFFL) << 16)
                | ((data[offset + 2] & 0xFFL) << 8) | (data[offset + 3] & 0xFFL);
    }

    private static void writeUint32(byte[] data, int offset, int value) {
        data[offset] = (byte) (value >>> 24);
        data[offset + 1] = (byte) (value >>> 16);
        data[offset + 2] = (byte) (value >>> 8);
        data[offset + 3] = (byte) value;
    }
}
