package org.jenroth.library.compression;

import java.nio.ByteBuffer;
import java.util.zip.Deflater;

import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.OutputStream;

/**
 * Output stream that compresses the data written into it, and writes a zlib stream (RFC 1950) into the target stream.
 * The result is the same format that {@link Zlib#compress} produces. zlib's output goes straight into the target's
 * buffer.
 *
 * <p>Without a write buffer, the default, writes go straight from the caller's memory into zlib, without a copy. With
 * one, writes smaller than the buffer are copied into it first, which saves zlib calls when there are many small
 * writes. {@code writeInPlace} needs a buffer to hand out, so on a stream without one it uses a 64K buffer, which then
 * takes plain writes too until one doesn't fit.
 *
 * <p>Flushing this stream does a zlib sync flush, so that everything written so far reaches the target, and can be
 * decompressed from it once the target is flushed too. It doesn't flush the target. Closing this stream finishes the
 * zlib stream, but leaves the target open. After the target fails, this stream is broken: it writes nothing more into
 * the target, and closing it throws and leaves the zlib stream unfinished.
 */
public final class ZlibOutputStream extends OutputStream {
    private static final int ON_DEMAND_BUFFER_SIZE = 64 * 1024;
    private static final int FINISH = 4; // Z_FINISH, Deflater has no constant for it.

    private OutputStream target;
    private Deflater zstream; // Null once broken or closed.
    private byte[] buf;
    private int requestedBufSize = 0; // As passed to open(). When zero, _buf is 64K once writeInPlace needs it.

    public ZlibOutputStream() {}

    public ZlibOutputStream(OutputStream target) {
        open(target, 0);
    }

    /**
     * @param target                        Stream to write the compressed data into. Must stay open while this stream
     *                                      is.
     * @param bufferSize                    Size of the internal write buffer, zero for none. Zero is a good default,
     *                                      since a buffer only pays off with many small writes.
     */
    public ZlibOutputStream(OutputStream target, int bufferSize) {
        open(target, bufferSize);
    }

    public void open(OutputStream target) {
        open(target, 0);
    }

    /**
     * Opens the stream for writing into the given target, closing it first if it's open.
     *
     * @param target                        Stream to write the compressed data into. Must stay open while this stream
     *                                      is.
     * @param bufferSize                    Size of the internal write buffer, zero for none. Zero is a good default,
     *                                      since a buffer only pays off with many small writes.
     * @throws OeException                  If closing the stream that was open fails.
     */
    public void open(OutputStream target, int bufferSize) {
        assert target != null && target.isOpen();
        assert bufferSize >= 0;

        close();

        zstream = new Deflater();
        this.target = target;
        requestedBufSize = bufferSize;
        open(target.displayPath());
    }

    @Override
    protected void doOverflow(byte[] data, int offset, int size) {
        if (size < requestedBufSize || size == 0) {
            // Small write, or making room for writeInPlace: fill the buffer, compress it, and buffer the rest.
            int head = append(data, offset, size);
            deflateToTarget(buffer(), 0, bufferUsed(), Deflater.NO_FLUSH);
            int capacity = requestedBufSize > 0 ? requestedBufSize : ON_DEMAND_BUFFER_SIZE;
            if (buf == null)
                buf = new byte[capacity];
            setBuffer(buf, 0);
            append(data, offset + head, size - head);
        } else {
            // Large write, or no buffer: compress what's buffered, then the data straight from the caller.
            deflateToTarget(buffer(), 0, bufferUsed(), Deflater.NO_FLUSH);
            deflateToTarget(data, offset, size, Deflater.NO_FLUSH);
            setBuffer(new byte[0], 0); // A later small write or writeInPlace brings the buffer back.
        }
    }

    @Override
    protected void doFlush() {
        deflateToTarget(buffer(), 0, bufferUsed(), Deflater.SYNC_FLUSH);
        setBuffer(buffer(), 0);
    }

    @Override
    protected void doClose() {
        try {
            deflateToTarget(buffer(), 0, bufferUsed(), FINISH);
        } finally {
            release();
            buf = null;
            requestedBufSize = 0;
            target = null;
        }
    }

    private void deflateToTarget(byte[] data, int offset, int size, int flushMode) {
        if (zstream == null) {
            throw new OeException("Cannot write into '{}': the zlib stream broke on an earlier error",
                    displayPath());
        }

        if (size == 0 && flushMode == Deflater.NO_FLUSH)
            return;

        boolean success = false;
        try {
            zstream.setInput(data, offset, size);
            if (flushMode == FINISH)
                zstream.finish();
            int flush = flushMode == FINISH ? Deflater.NO_FLUSH : flushMode;

            boolean[] outputFilled = {false};
            do {
                // zlib needs more than six bytes of room to write a sync flush's marker in one call. With less,
                // deflate fills the room, this loop calls it again, and zlib starts another marker, so the loop never
                // ends. writeInPlace makes room only when the target has none, so it can't be asked for more, and a
                // sync flush into that little room goes through a chunk instead.
                boolean[] tooLittleRoom = {false};
                target.writeInPlace(buffer -> {
                    tooLittleRoom[0] = flushMode == Deflater.SYNC_FLUSH && buffer.byteSize() <= 6;
                    if (tooLittleRoom[0])
                        return 0;
                    ByteBuffer output = buffer.asByteBuffer();
                    int written = zstream.deflate(output, flush);
                    outputFilled[0] = !output.hasRemaining();
                    return written;
                });
                if (tooLittleRoom[0]) {
                    byte[] chunk = new byte[64];
                    int written = zstream.deflate(chunk, 0, chunk.length, flush);
                    outputFilled[0] = written == chunk.length;
                    target.write(chunk, 0, written);
                }
            } while (!zstream.needsInput() || (outputFilled[0] && !zstream.finished()));
            success = true;
        } finally {
            if (!success)
                release();
        }
    }

    private void release() {
        if (zstream != null)
            zstream.end();
        zstream = null;
    }
}
