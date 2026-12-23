package org.jenroth.library.filesystem.memory;

import org.jenroth.utility.streams.BlobInputStream;

/** Input stream for reading from a memory file system entry. Manages reader counting for the memory file data. */
final class MemoryFileSystemInputStream extends BlobInputStream {
    private MemoryFileSystem.MemoryFileData data;

    MemoryFileSystemInputStream(MemoryFileSystem.MemoryFileData data) {
        assert data.writerCount == 0;

        this.data = data;
        this.data.readerCount++;
        open(this.data.blob);
    }

    @Override
    protected void doClose() {
        data.readerCount--;
        data = null;
        super.doClose();
    }
}
