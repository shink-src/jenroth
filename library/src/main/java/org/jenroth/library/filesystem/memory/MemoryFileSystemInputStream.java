package org.jenroth.library.filesystem.memory;

import org.jenroth.utility.streams.BlobInputStream;

/** Input stream for reading from a memory file system entry. Manages reader counting for the memory file data. */
final class MemoryFileSystemInputStream extends BlobInputStream {
    private MemoryFileSystem.MemoryFileData _data;

    MemoryFileSystemInputStream(MemoryFileSystem.MemoryFileData data) {
        assert data.writerCount == 0;

        _data = data;
        _data.readerCount++;
        open(_data.blob);
    }

    @Override
    protected void _close() {
        _data.readerCount--;
        _data = null;
        super._close();
    }
}
