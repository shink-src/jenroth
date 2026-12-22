package org.jenroth.library.compression;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.InputStream;

/**
 * Input stream that reads a zlib stream (RFC 1950) from the source stream, and decompresses it. This is the format that
 * {@link Zlib#compress} and {@link ZlibOutputStream} produce.
 *
 * <p>Compressed data is read straight from the source's buffer. Reaching the end of the zlib stream consumes the source
 * exactly up to it, so any data after it stays in the source. Closing this stream leaves the source open.
 *
 * <p>Without a buffer, the default, reads decompress straight into the caller's memory, without a copy. With one, reads
 * smaller than the buffer decompress into it first, which saves zlib calls when there are many small reads.
 * {@code readUntil} and {@code readInPlace} need a buffer to hand out, so on a stream without one they decompress into
 * a 64K buffer, and reads go straight into the caller's memory again once it's drained.
 *
 * <p>Reading throws if the source throws, or if the zlib stream is broken, cut short or fails its checksum. Every read
 * after that throws too. The checksum is checked at the end of the zlib stream, which a read that takes all the data
 * can stop short of. {@code close()} then reads on to the end and checks the checksum. If data is left, {@code close()}
 * stops at it, and throws only if the zlib stream breaks before it. After a read threw, {@code close()} checks nothing.
 */
public final class ZlibInputStream extends InputStream {
    private static final int ON_DEMAND_BUFFER_SIZE = 64 * 1024;

    private InputStream _source;
    private Inflater _zstream; // Null once broken or closed.
    private byte[] _buf;
    private int _requestedBufSize = 0; // As passed to open(). When zero, _buf is 64K once a refill needs it.
    private boolean _streamEnded = false;

    public ZlibInputStream() {}

    public ZlibInputStream(InputStream source) {
        open(source, 0);
    }

    /**
     * @param source                        Stream to read the compressed data from. Must stay open while this stream
     *                                      is.
     * @param bufferSize                    Size of the internal buffer for the decompressed data, zero for none. Zero
     *                                      is a good default, since a buffer only pays off with many small reads.
     */
    public ZlibInputStream(InputStream source, int bufferSize) {
        open(source, bufferSize);
    }

    public void open(InputStream source) {
        open(source, 0);
    }

    /**
     * Opens the stream for reading from the given source, closing it first if it's open.
     *
     * @param source                        Stream to read the compressed data from. Must stay open while this stream
     *                                      is.
     * @param bufferSize                    Size of the internal buffer for the decompressed data, zero for none. Zero
     *                                      is a good default, since a buffer only pays off with many small reads.
     * @throws OeException                  If closing the stream that was open fails.
     */
    public void open(InputStream source, int bufferSize) {
        assert source != null && source.isOpen();
        assert bufferSize >= 0;

        close();

        _zstream = new Inflater();
        _source = source;
        _requestedBufSize = bufferSize;
        open(MemorySegment.ofArray(new byte[0]), -1, source.displayPath());
    }

    @Override
    protected long _underflow(byte[] data, int offset, long size) {
        if (data != null && size >= _requestedBufSize)
            return inflateInto(data, offset, (int) size);

        if (data == null && size > 0) {
            // Skip: inflate into a scratch chunk and drop it.
            byte[] chunk = new byte[16 * 1024];
            long bytesSkipped = 0;
            while (bytesSkipped < size && !_streamEnded)
                bytesSkipped += inflateInto(chunk, 0, (int) Math.min(size - bytesSkipped, chunk.length));
            return bytesSkipped;
        }

        // Small read, or a refill for readUntil or readInPlace, which needs a buffer even on a stream without one.
        int capacity = _requestedBufSize > 0 ? _requestedBufSize : ON_DEMAND_BUFFER_SIZE;
        if (_buf == null)
            _buf = new byte[capacity];
        int bytesBuffered = inflateInto(_buf, 0, capacity);
        int bytesRead = data != null ? (int) Math.min(size, bytesBuffered) : 0;
        if (bytesRead > 0)
            System.arraycopy(_buf, 0, data, offset, bytesRead);
        setBuffer(MemorySegment.ofArray(_buf).asSlice(0, bytesBuffered), bytesRead);
        return bytesRead;
    }

    @Override
    protected void _close() {
        try {
            // Unless decompressed data is left unread in the buffer, this reaches the end and checks the checksum, or
            // stops at the first byte still compressed.
            if (_zstream != null && position() == _zstream.getBytesWritten())
                inflateInto(new byte[1], 0, 1);
        } finally {
            release();
            _source = null;
            _buf = null;
            _requestedBufSize = 0;
            _streamEnded = false;
        }
    }

    private int inflateInto(byte[] data, int offset, int size) {
        if (_zstream == null)
            throw new OeException("Cannot decompress '{}': the zlib stream broke on an earlier error", displayPath());

        int bytesRead = 0;
        boolean success = false;
        try {
            while (bytesRead < size && !_streamEnded)
                bytesRead += inflateOnce(data, offset + bytesRead, size - bytesRead);
            success = true;
        } finally {
            if (!success)
                release();
        }
        return bytesRead;
    }

    private int inflateOnce(byte[] data, int offset, int size) {
        int[] written = {0};
        boolean[] corrupt = {false};
        long consumed = _source.readInPlace(input -> {
            ByteBuffer buffer = input.asSlice(0, Math.min(input.byteSize(), Integer.MAX_VALUE)).asByteBuffer();
            _zstream.setInput(buffer);
            try {
                written[0] = _zstream.inflate(data, offset, size);
            } catch (DataFormatException e) {
                corrupt[0] = true;
            }
            return buffer.limit() - _zstream.getRemaining();
        });

        if (_zstream.finished()) {
            _streamEnded = true;
        } else if (corrupt[0] || _zstream.needsDictionary() || (written[0] == 0 && consumed == 0)) {
            throw new OeException("Cannot decompress '{}': the zlib stream is corrupt", displayPath());
        }
        return written[0];
    }

    private void release() {
        if (_zstream != null)
            _zstream.end();
        _zstream = null;
    }
}
