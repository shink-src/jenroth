package org.jenroth.library.filesystem.nullfs;

import java.util.List;

import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.ReadOnlyFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;

/** Empty read-only filesystem. */
public class NullFileSystem extends ReadOnlyFileSystem {
    @Override
    protected boolean doExists(NormalPathView path) {
        assert !path.isEmpty();
        return false;
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        assert !path.isEmpty();
        return FileStat.INVALID;
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        if (!path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        assert !path.isEmpty();
        throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        assert !path.isEmpty();
        throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return "null://" + path.displayString();
    }
}
