package org.jenroth.utility.streams;

import java.io.ByteArrayOutputStream;
import java.util.function.Consumer;

import org.jenroth.utility.memory.Blob;

/**
 * Output stream that collects the data into a {@link Blob}. The target receives the blob on {@code flush} and
 * {@code close}.
 */
public class BlobOutputStream extends OutputStream {
    private static final int FIRST_CHUNK_SIZE = 1024;
    private static final int MAX_CHUNK_SIZE = 1024 * 1024;

    private final ByteArrayOutputStream _chunks = new ByteArrayOutputStream();
    private Consumer<Blob> _target;

    public BlobOutputStream() {}

    public BlobOutputStream(Consumer<Blob> target) {
        open(target, "");
    }

    public BlobOutputStream(Consumer<Blob> target, String displayPath) {
        open(target, displayPath);
    }

    /** Re-opens this stream, handing the previous target what was written into it. */
    public void open(Consumer<Blob> target, String displayPath) {
        close();
        _target = target;
        _chunks.reset();
        open(displayPath);
    }

    public void open(Consumer<Blob> target) {
        open(target, "");
    }

    @Override
    protected void _overflow(byte[] data, int offset, int size) {
        int head = append(data, offset, size);
        _chunks.write(buffer(), 0, bufferUsed());

        int nextSize = Math.max(FIRST_CHUNK_SIZE, Math.min(buffer().length * 2, MAX_CHUNK_SIZE));
        setBuffer(new byte[Math.max(nextSize, size - head)], 0);
        append(data, offset + head, size - head);
    }

    @Override
    protected void _flush() {
        _chunks.write(buffer(), 0, bufferUsed());
        setBuffer(buffer(), 0);
        _target.accept(currentBlob());
    }

    @Override
    protected void _close() {
        _chunks.write(buffer(), 0, bufferUsed());
        _target.accept(currentBlob());
        _target = null;
        _chunks.reset();
    }

    private Blob currentBlob() {
        return Blob.view(_chunks.toByteArray()).withDisplayPath(displayPath());
    }
}
