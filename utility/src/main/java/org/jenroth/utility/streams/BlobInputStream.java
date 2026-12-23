package org.jenroth.utility.streams;

import org.jenroth.utility.memory.Blob;

/**
 * Input stream that reads from a {@link Blob}. Can also cut sub-blobs that share the memory of the source blob, without
 * copying.
 */
public class BlobInputStream extends InputStream {
    private Blob blob = new Blob();

    public BlobInputStream() {}

    public BlobInputStream(Blob blob) {
        open(blob);
    }

    public void open(Blob blob) {
        this.blob = Blob.share(blob);
        open(this.blob.asSegment(), this.blob.size(), this.blob.displayPath());
    }

    /** Same as {@code read}, but returns the data as a sub-blob of the source blob. */
    public Blob readAsBlob(long size) {
        assert isOpen();
        long bytes = skip(size);
        return blob.subBlob(position() - bytes, bytes);
    }

    /** Same as {@code readOrFail}, but returns the data as a sub-blob of the source blob. */
    public Blob readAsBlobOrFail(long size) {
        assert isOpen();
        if (size > size() - position())
            throwReadError(size, size() - position());
        return readAsBlob(size);
    }

    /** Same as {@code readAll}, but returns the data as a sub-blob of the source blob. */
    public Blob readAllAsBlob() {
        assert isOpen();
        long bytes = skip(size());
        return blob.subBlob(position() - bytes);
    }

    @Override
    protected void doClose() {
        blob = new Blob();
    }
}
