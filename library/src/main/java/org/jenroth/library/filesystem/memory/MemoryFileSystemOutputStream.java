package org.jenroth.library.filesystem.memory;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

/**
 * Output stream for writing to a memory file system entry. Delegates writing to {@link BlobOutputStream} and manages
 * writer counting on top.
 * <p>
 * The entry gets its content only when the stream is closed, and {@code flush()} only updates the size that
 * {@code stat} reports for it. {@link MemoryFileSystem} doesn't let anyone read an entry that's open for writing, so
 * the content isn't needed any earlier, and putting it into the entry on every flush would copy everything written so
 * far each time.
 */
final class MemoryFileSystemOutputStream extends BlobOutputStream {
    private MemoryFileSystem.MemoryFileData _data;

    MemoryFileSystemOutputStream(MemoryFileSystem.MemoryFileData data, String displayPath) {
        assert data.readerCount == 0;
        assert data.writerCount == 0;

        _data = data;
        _data.writerCount++;
        _data.blob = new Blob();
        _data.flushedSize = 0;
        open((Blob blob) -> data.blob = blob, displayPath);
    }

    @Override
    protected void _flush() {
        _data.flushedSize = position();
    }

    @Override
    protected void _close() {
        super._close(); // Moves the written data into `_data.blob`.
        _data.writerCount--;
        _data = null;
    }
}
