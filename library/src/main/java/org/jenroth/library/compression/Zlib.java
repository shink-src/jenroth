package org.jenroth.library.compression;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.Adler32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

/** zlib streams (RFC 1950) in memory, the port of the C++ {@code zlib} namespace. */
public final class Zlib {
    private static final int MAX_ARRAY_SIZE = Integer.MAX_VALUE - 8;
    private static final long MAX_EXPANSION = 1032; // Deflate can't expand data more than this many times.

    /**
     * @param data                          Decompressed data, possibly cut short.
     * @param errors                        Errors that were found.
     */
    public record Uncompressed(Blob data, Flags<ZlibError> errors) {}

    /**
     * @param source                        Blob to compress.
     * @return                              Compressed blob.
     */
    public static Blob compress(Blob source) {
        try (Deflater deflater = new Deflater()) {
            deflater.setInput(source.asByteBuffer());
            deflater.finish();

            long size = source.size();
            long bound = size + (size >> 12) + (size >> 14) + (size >> 25) + 13; // Same as compressBound.
            byte[] dest = new byte[(int) Math.min(bound, MAX_ARRAY_SIZE)];
            int written = 0;
            while (!deflater.finished()) {
                if (written == dest.length)
                    dest = Arrays.copyOf(dest, grownSize(dest.length));
                written += deflater.deflate(dest, written, dest.length - written);
            }
            return Blob.view(written == dest.length ? dest : Arrays.copyOf(dest, written));
        }
    }

    public static Blob uncompress(Blob source) {
        return uncompress(source, 0);
    }

    /**
     * @param source                        Blob to decompress.
     * @param sizeHint                      Expected decompressed size. If zero, a default heuristic is used.
     * @return                              Decompressed blob.
     * @throws OeException                  If the zlib header or stream is broken, or the checksum doesn't match the
     *                                      data.
     */
    public static Blob uncompress(Blob source, long sizeHint) {
        Uncompressed result = uncompressWithErrors(source, sizeHint);
        if (result.errors().has(ZlibError.ZLIB_STREAM_ERROR))
            throw new OeException("Cannot decompress '{}': the zlib stream is corrupt", source.displayPath());
        if (result.errors().has(ZlibError.ZLIB_CHECKSUM_ERROR)) {
            throw new OeException("Cannot decompress '{}': the zlib checksum doesn't match the data",
                    source.displayPath());
        }
        return result.data();
    }

    /**
     * Decompresses as much as it can, without throwing. A checksum that doesn't match is ignored, and a broken header
     * or stream gives whatever unpacks before the break, possibly nothing.
     *
     * @param source                        Blob to decompress.
     * @param sizeHint                      Expected decompressed size. If zero, a default heuristic is used.
     * @return                              Decompressed blob, possibly cut short, and the errors that were found.
     */
    public static Uncompressed uncompressWithErrors(Blob source, long sizeHint) {
        assert sizeHint >= 0;

        // The deflate stream is inflated raw, and the header and the checksum are checked here, so that a broken
        // checksum can be told apart from a broken stream.
        Flags<ZlibError> errors = Flags.none();
        if (!detect(source))
            errors = errors.with(ZlibError.ZLIB_STREAM_ERROR);
        int headerSize = Math.min(source.size(), 2);

        long expectedSize = sizeHint != 0 ? sizeHint : 4L * source.size();
        byte[] dest = new byte[Math.clamp(Math.min(expectedSize, MAX_EXPANSION * source.size()), 1, MAX_ARRAY_SIZE)];
        int size = 0;

        ByteBuffer input = source.asByteBuffer();
        input.position(headerSize);
        try (Inflater inflater = new Inflater(true)) { // Raw deflate, with no header or trailer.
            inflater.setInput(input);
            boolean streamEnded = false;
            try {
                while (true) {
                    if (size == dest.length)
                        dest = Arrays.copyOf(dest, grownSize(dest.length));
                    int remaining = inflater.getRemaining();
                    int written = inflater.inflate(dest, size, dest.length - size);
                    size += written;
                    streamEnded = inflater.finished();
                    if (streamEnded || (written == 0 && inflater.getRemaining() == remaining))
                        break; // Without progress the stream is cut short.
                }
            } catch (DataFormatException e) {
                size = (int) inflater.getBytesWritten(); // Includes what the failing call wrote into dest.
            }

            if (!streamEnded) {
                errors = errors.with(ZlibError.ZLIB_STREAM_ERROR);
            } else if (inflater.getRemaining() < 4) {
                errors = errors.with(ZlibError.ZLIB_CHECKSUM_ERROR); // The adler32 is cut short.
            } else {
                // The adler32 of the unpacked data follows the deflate stream, big-endian.
                Adler32 checksum = new Adler32();
                checksum.update(dest, 0, size);
                int stored = source.asByteBuffer().order(ByteOrder.BIG_ENDIAN)
                        .getInt(source.size() - inflater.getRemaining());
                if (stored != (int) checksum.getValue())
                    errors = errors.with(ZlibError.ZLIB_CHECKSUM_ERROR);
            }
        }

        Blob data = size == 0 ? new Blob() : Blob.view(size == dest.length ? dest : Arrays.copyOf(dest, size));
        return new Uncompressed(data.withDisplayPath(source.displayPath()), errors);
    }

    /**
     * Checks for a zlib header (RFC 1950) that zlib can decode at the start of {@code data}. The header has to:
     * <ul>
     * <li>Use deflate, the only compression method zlib defines.
     * <li>Have a window size of at most 32K, the largest RFC 1950 allows.
     * <li>Not ask for a preset dictionary, which isn't stored in the stream and which we never have.
     * <li>Pass its header checksum.
     * </ul>
     *
     * <p>Only the two header bytes are checked, so random data passes about once in 2000 tries, and a caller should
     * have other evidence too.
     *
     * @param data                          Data to check.
     * @return                              Whether {@code data} starts with a zlib header that zlib can decode.
     */
    public static boolean detect(Blob data) {
        if (data.size() < 2)
            return false;

        int cmf = data.get(0) & 0xFF;
        int flg = data.get(1) & 0xFF;
        boolean isDeflate = (cmf & 0x0F) == 8 && (cmf >> 4) <= 7; // Method 8, and a window of at most 32K.
        boolean hasDictionary = (flg & 0x20) != 0;
        return isDeflate && !hasDictionary && (cmf * 256 + flg) % 31 == 0;
    }

    private static int grownSize(int size) {
        return (int) Math.min(2L * size, MAX_ARRAY_SIZE);
    }

    private Zlib() {}
}
