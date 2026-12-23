package org.jenroth.utility.streams;

import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;

import org.jenroth.utility.memory.Blob;

/**
 * Base class for all data output streams.
 * <p>
 * Manages an internal write buffer and implements all write operations on top of it. Subclasses provide the actual I/O
 * by overriding {@link #doOverflow}, {@link #doFlush} and {@link #doClose}.
 */
public abstract class OutputStream implements AutoCloseable {
    private static final byte[] EMPTY = new byte[0];

    private byte[] buffer = EMPTY;
    private int bufferUsed = 0;
    private long bufferBase = 0; // Stream position of the start of the buffer.
    private boolean isOpen = false;
    private String displayPath = "";

    /** Writes straight into a stream's buffer, returns the number of bytes written. */
    @FunctionalInterface
    public interface InPlaceWriter {
        int write(MemorySegment buffer);
    }

    protected OutputStream() {}

    public final void write(byte[] data, int offset, int size) {
        assert isOpen();
        assert offset >= 0 && size >= 0 && offset + size <= data.length;
        if (size == 0)
            return;
        if (size <= remaining()) {
            append(data, offset, size);
            return;
        }
        overflow(data, offset, size);
    }

    public final void write(byte[] data) {
        write(data, 0, data.length);
    }

    /** Writes the UTF-8 bytes of the string. */
    public final void write(String s) {
        write(s.getBytes(StandardCharsets.UTF_8));
    }

    public final void write(Blob blob) {
        write(blob.toByteArray());
    }

    /**
     * Lets the callback write straight into this stream's buffer. One call only gets the free space left in the buffer,
     * which can be small but is never zero.
     *
     * @param callback                      Returns the number of bytes written.
     * @return                              Number of bytes written.
     */
    public final int writeInPlace(InPlaceWriter callback) {
        assert isOpen();
        if (remaining() == 0)
            overflow(EMPTY, 0, 0);

        MemorySegment free = MemorySegment.ofArray(buffer).asSlice(bufferUsed);
        int bytesWritten = callback.write(free);
        assert bytesWritten >= 0 && bytesWritten <= free.byteSize();
        bufferUsed += bytesWritten;
        return bytesWritten;
    }

    public final void flush() {
        assert isOpen();
        long pos = position();
        doFlush();
        bufferBase = pos - bufferUsed;
    }

    /** Does nothing if the stream is already closed. */
    @Override
    public final void close() {
        if (!isOpen())
            return;
        try {
            doClose();
        } finally {
            buffer = EMPTY;
            bufferUsed = 0;
            bufferBase = 0;
            isOpen = false;
            displayPath = "";
        }
    }

    public final boolean isOpen() {
        return isOpen;
    }

    public final long position() {
        return bufferBase + bufferUsed;
    }

    /** Same as {@code position()}, for symmetry with {@link InputStream}. */
    public final long size() {
        return position();
    }

    public final String displayPath() {
        return displayPath;
    }

    /** Adapter for APIs that need a {@link java.io.OutputStream}. Closing the adapter doesn't close this stream. */
    public final java.io.OutputStream asJavaStream() {
        return new java.io.OutputStream() {
            @Override
            public void write(int b) {
                OutputStream.this.write(new byte[] {(byte) b});
            }

            @Override
            public void write(byte[] b, int off, int len) {
                OutputStream.this.write(b, off, len);
            }

            @Override
            public void flush() throws IOException {
                OutputStream.this.flush();
            }
        };
    }

    protected final void open(String displayPath) {
        buffer = EMPTY;
        bufferUsed = 0;
        bufferBase = 0;
        isOpen = true;
        this.displayPath = displayPath;
    }

    /** The buffer, bytes before {@link #bufferUsed} haven't been written out yet. */
    protected final byte[] buffer() {
        return buffer;
    }

    protected final int bufferUsed() {
        return bufferUsed;
    }

    protected final void setBuffer(byte[] buffer, int used) {
        this.buffer = buffer;
        bufferUsed = used;
    }

    protected final int remaining() {
        return buffer.length - bufferUsed;
    }

    /** Copies as much of the data as fits into the buffer, returns the number of bytes copied. */
    protected final int append(byte[] data, int offset, int size) {
        int count = Math.min(size, remaining());
        System.arraycopy(data, offset, buffer, bufferUsed, count);
        bufferUsed += count;
        return count;
    }

    /**
     * Called when a write doesn't fit into the buffer ({@code size > 0}), or when {@code writeInPlace} needs free space
     * in a full buffer ({@code size == 0}). Must consume all the data, and in the latter case leave a buffer with free
     * space.
     */
    protected abstract void doOverflow(byte[] data, int offset, int size);

    /** Flushes buffered data to the underlying target. */
    protected abstract void doFlush();

    /** Flushes the remaining buffered data and releases the resources. */
    protected abstract void doClose();

    private void overflow(byte[] data, int offset, int size) {
        assert size > remaining() || (size == 0 && remaining() == 0);
        long pos = position();
        doOverflow(data, offset, size);
        bufferBase = pos + size - bufferUsed;
        assert size > 0 || remaining() > 0;
    }
}
