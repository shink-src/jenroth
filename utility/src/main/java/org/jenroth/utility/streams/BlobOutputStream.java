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

    private final ByteArrayOutputStream chunks = new ByteArrayOutputStream();
    private Consumer<Blob> target;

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
        this.target = target;
        chunks.reset();
        open(displayPath);
    }

    public void open(Consumer<Blob> target) {
        open(target, "");
    }

    @Override
    protected void doOverflow(byte[] data, int offset, int size) {
        int head = append(data, offset, size);
        chunks.write(buffer(), 0, bufferUsed());

        int nextSize = Math.max(FIRST_CHUNK_SIZE, Math.min(buffer().length * 2, MAX_CHUNK_SIZE));
        setBuffer(new byte[Math.max(nextSize, size - head)], 0);
        append(data, offset + head, size - head);
    }

    @Override
    protected void doFlush() {
        chunks.write(buffer(), 0, bufferUsed());
        setBuffer(buffer(), 0);
        target.accept(currentBlob());
    }

    @Override
    protected void doClose() {
        chunks.write(buffer(), 0, bufferUsed());
        target.accept(currentBlob());
        target = null;
        chunks.reset();
    }

    private Blob currentBlob() {
        return Blob.view(chunks.toByteArray()).withDisplayPath(displayPath());
    }
}
