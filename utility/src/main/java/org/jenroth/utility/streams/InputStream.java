package org.jenroth.utility.streams;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.jenroth.utility.OeException;

/**
 * Base class for all data input streams.
 * <p>
 * Manages an internal buffer window and implements all read operations on top of it. Subclasses either set the window
 * directly (memory backed streams) or override {@link #_underflow}.
 */
public abstract class InputStream implements AutoCloseable {
    private static final MemorySegment EMPTY = MemorySegment.ofArray(new byte[0]);
    private static final int CHUNK_SIZE = 64 * 1024;

    private MemorySegment _buffer = EMPTY;
    private long _bufferPos = 0; // Position in the buffer window.
    private long _bufferBase = 0; // Stream position of the start of the buffer window.
    private long _size = -1;
    private boolean _isOpen = false;
    private String _displayPath = "";

    /** Reads straight from a stream's buffer, returns the number of bytes consumed. */
    @FunctionalInterface
    public interface InPlaceReader {
        long read(MemorySegment data);
    }

    protected InputStream() {}

    /**
     * @param data                          Output array.
     * @param offset                        Offset in the output array.
     * @param size                          Number of bytes to read.
     * @return                              Number of bytes read. Less than {@code size} means end of stream.
     */
    public final int read(byte[] data, int offset, int size) {
        assert isOpen();
        assert offset >= 0 && size >= 0 && offset + size <= data.length;
        if (size == 0)
            return 0;
        if (size <= remaining())
            return (int) drain(data, offset, size);
        return (int) underflowSlow(data, offset, size);
    }

    public final int read(byte[] data) {
        return read(data, 0, data.length);
    }

    public final void readOrFail(byte[] data, int offset, int size) {
        int bytesRead = read(data, offset, size);
        if (bytesRead != size)
            throwReadError(size, bytesRead);
    }

    public final void readOrFail(byte[] data) {
        readOrFail(data, 0, data.length);
    }

    /** Reads {@code size} bytes, or fails with an exception. */
    public final byte[] readBytesOrFail(int size) {
        byte[] result = new byte[size];
        readOrFail(result);
        return result;
    }

    /** Reads everything that's left in the stream. */
    public final byte[] readAll() {
        assert isOpen();

        // The size is only a hint, so read one byte past it to see whether the stream goes on.
        long sizeHint = _size != -1 && _size > position() ? _size - position() : 0;
        byte[] first = new byte[Math.toIntExact(sizeHint + 1)];
        int firstRead = read(first);
        if (firstRead <= sizeHint)
            return Arrays.copyOf(first, firstRead);

        ByteArrayOutputStream result = new ByteArrayOutputStream(firstRead + CHUNK_SIZE);
        result.write(first, 0, firstRead);
        byte[] chunk = new byte[CHUNK_SIZE];
        while (true) {
            int bytesRead = read(chunk);
            result.write(chunk, 0, bytesRead);
            if (bytesRead < chunk.length)
                break;
        }
        return result.toByteArray();
    }

    /** Reads everything that's left in the stream, decoding it as UTF-8. */
    public final String readAllString() {
        return new String(readAll(), StandardCharsets.UTF_8);
    }

    /**
     * @return                              Number of bytes skipped. Less than {@code size} means end of stream.
     */
    public final long skip(long size) {
        assert isOpen();
        assert size >= 0;
        if (size <= remaining()) {
            _bufferPos += size;
            return size;
        }
        return underflowSlow(null, 0, size);
    }

    public final void skipOrFail(long size) {
        long bytesSkipped = skip(size);
        if (bytesSkipped != size)
            throwSkipError(size, bytesSkipped);
    }

    /**
     * Reads data until the delimiter. The delimiter is consumed but not written out.
     *
     * @param delimiter                     Delimiter byte.
     * @param dst                           Output stream, it's reset first.
     * @return                              Number of bytes consumed, including the delimiter if it was found.
     */
    public final long readUntil(byte delimiter, ByteArrayOutputStream dst) {
        assert isOpen();
        dst.reset();

        long bytesRead = 0;
        while (true) {
            if (remaining() == 0) {
                underflowSlow(null, 0, 0);
                if (remaining() == 0)
                    return bytesRead;
            }

            long end = _bufferPos;
            while (end < _buffer.byteSize() && _buffer.get(ValueLayout.JAVA_BYTE, end) != delimiter)
                end++;

            byte[] chunk = _buffer.asSlice(_bufferPos, end - _bufferPos).toArray(ValueLayout.JAVA_BYTE);
            dst.write(chunk, 0, chunk.length);
            bytesRead += chunk.length;
            _bufferPos = end;

            if (end < _buffer.byteSize()) {
                _bufferPos++;
                return bytesRead + 1;
            }
        }
    }

    public final byte[] readUntil(byte delimiter) {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        readUntil(delimiter, result);
        return result.toByteArray();
    }

    /**
     * Lets the callback read straight from this stream's buffer. One call only sees what's buffered, which can be less
     * than what's left in the stream.
     *
     * @param callback                      Returns the number of bytes consumed. The data is empty only at the end of
     *                                      the stream.
     * @return                              Number of bytes consumed.
     */
    public final long readInPlace(InPlaceReader callback) {
        assert isOpen();
        if (remaining() == 0)
            underflowSlow(null, 0, 0);

        MemorySegment data = _buffer.asSlice(_bufferPos).asReadOnly();
        long bytesConsumed = callback.read(data);
        assert bytesConsumed >= 0 && bytesConsumed <= data.byteSize();
        _bufferPos += bytesConsumed;
        return bytesConsumed;
    }

    /** Does nothing if the stream is already closed. */
    @Override
    public final void close() {
        if (!isOpen())
            return;
        try {
            _close();
        } finally {
            _buffer = EMPTY;
            _bufferPos = 0;
            _bufferBase = 0;
            _size = -1;
            _isOpen = false;
            _displayPath = "";
        }
    }

    public final boolean isOpen() {
        return _isOpen;
    }

    /** Current position in the stream, in bytes from the beginning. */
    public final long position() {
        return _bufferBase + _bufferPos;
    }

    /**
     * Size of the stream when it was opened, or -1 for unsized streams. A file can change after it's opened, so this is
     * only a hint.
     */
    public final long size() {
        return _size;
    }

    /** Path to the file or resource being read, for error reporting. */
    public final String displayPath() {
        return _displayPath;
    }

    /** Adapter for APIs that need a {@link java.io.InputStream}. Closing the adapter doesn't close this stream. */
    public final java.io.InputStream asJavaStream() {
        return new java.io.InputStream() {
            @Override
            public int read() {
                byte[] b = new byte[1];
                return InputStream.this.read(b) == 0 ? -1 : b[0] & 0xFF;
            }

            @Override
            public int read(byte[] b, int off, int len) {
                if (len == 0)
                    return 0;
                int result = InputStream.this.read(b, off, len);
                return result == 0 ? -1 : result;
            }

            @Override
            public long skip(long n) throws IOException {
                return n <= 0 ? 0 : InputStream.this.skip(n);
            }
        };
    }

    protected final void open(MemorySegment buffer, long size, String displayPath) {
        _buffer = buffer;
        _bufferPos = 0;
        _bufferBase = 0;
        _size = size;
        _isOpen = true;
        _displayPath = displayPath;
    }

    /** Replaces the buffer window, the read position is at {@code pos} inside it. */
    protected final void setBuffer(MemorySegment buffer, long pos) {
        _buffer = buffer;
        _bufferPos = pos;
    }

    protected final void resetBuffer() {
        setBuffer(EMPTY, 0);
    }

    /**
     * Fetches more data from the underlying source. The buffer window is empty when this is called.
     * <ul>
     * <li>{@code size == 0}: refills the buffer without consuming any data.
     * <li>{@code data != null}: reads {@code size} bytes into {@code data}.
     * <li>{@code data == null && size > 0}: skips {@code size} bytes.
     * </ul>
     *
     * @param data                          Output array, or null for skip and refill.
     * @param offset                        Offset in the output array.
     * @param size                          Number of bytes to read or skip.
     * @return                              Number of bytes read or skipped.
     */
    protected long _underflow(byte[] data, int offset, long size) {
        return 0;
    }

    /** Releases the resources held by a subclass. */
    protected void _close() {}

    protected final void throwReadError(long requested, long actual) {
        throw new OeException("Failed to read the requested number of bytes from stream '{}', requested {}, got {}",
                _displayPath, requested, actual);
    }

    protected final void throwSkipError(long requested, long actual) {
        throw new OeException("Failed to skip the requested number of bytes in stream '{}', requested {}, got {}",
                _displayPath, requested, actual);
    }

    private long remaining() {
        return _buffer.byteSize() - _bufferPos;
    }

    private long drain(byte[] data, int offset, long size) {
        if (data != null)
            MemorySegment.copy(_buffer, ValueLayout.JAVA_BYTE, _bufferPos, data, offset, (int) size);
        _bufferPos += size;
        return size;
    }

    private long underflowSlow(byte[] data, int offset, long size) {
        assert size > remaining() || (size == 0 && remaining() == 0);

        long pos = position();
        long head = drain(data, offset, remaining());
        long tail = _underflow(data, offset + (int) (data != null ? head : 0), size - head);
        _bufferBase = pos + head + tail - _bufferPos;
        return head + tail;
    }
}
