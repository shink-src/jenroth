package org.jenroth.library.filesystem;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.OutputStream;

/** Base class for read-only file systems. */
public abstract class ReadOnlyFileSystem extends FileSystem {
    @Override
    protected final void _write(NormalPathView path, Blob data) {
        throw reportWriteError(path);
    }

    @Override
    protected final OutputStream _openForWriting(NormalPathView path) {
        throw reportWriteError(path);
    }

    @Override
    protected final boolean _remove(NormalPathView path) {
        if (!_exists(path))
            return false;

        throw FileSystemException.raise(this, FileSystemError.FS_REMOVE_FAILED_PATH_NOT_WRITEABLE, path);
    }

    private FileSystemException reportWriteError(NormalPathView path) {
        return FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);
    }
}
