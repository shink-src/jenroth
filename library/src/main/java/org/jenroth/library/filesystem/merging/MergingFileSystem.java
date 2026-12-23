package org.jenroth.library.filesystem.merging;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.ReadOnlyFileSystem;
import org.jenroth.library.filesystem.nullfs.NullFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

/**
 * A file system that merges several other file systems. When reading a file, the first one found in the order of the
 * provided file systems is used. When listing a directory, entries from all of them are merged.
 */
public class MergingFileSystem extends ReadOnlyFileSystem {
    private final List<FileSystem> bases;

    public MergingFileSystem(List<? extends FileSystem> bases) {
        this.bases = new ArrayList<>(bases);
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        for (FileSystem base : bases)
            if (base.exists(path))
                return true;
        return false;
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        boolean dirFound = false;
        for (FileSystem base : bases) {
            FileStat stat = base.stat(path);
            if (stat.type() == FileType.FILE_REGULAR)
                return stat; // Return the first file found, if any.
            if (stat.type() == FileType.FILE_DIRECTORY)
                dirFound = true;
        }
        return dirFound ? new FileStat(FileType.FILE_DIRECTORY, 0) : FileStat.INVALID;
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        boolean hasOne = false;
        for (FileSystem base : bases) {
            if (base.stat(path).type() != FileType.FILE_DIRECTORY)
                continue;

            // We will throw here if the folder was deleted between stat() and ls() calls. That's probably OK.
            hasOne = true;

            entries.addAll(base.ls(path));
        }

        if (!hasOne && !path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);

        // No need for a stable sort here b/c no fs-specific data is exposed by the entries.
        List<DirectoryEntry> sorted = entries.stream().sorted().distinct().toList();
        entries.clear();
        entries.addAll(sorted);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        return locateForReading(path).read(path);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        return locateForReading(path).openForReading(path);
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        if (bases.isEmpty())
            return new NullFileSystem().displayPath(path); // Empty merging FS is basically a NullFileSystem.

        // TODO(captainurist): This is not ideal, we might want to know ALL merged paths, e.g. see
        //                     ScriptingSystem::_initPackageTable. But the API that we have here doesn't allow that.
        for (FileSystem base : bases)
            if (base.stat(path).isValid())
                return base.displayPath(path);

        return bases.get(0).displayPath(path);
    }

    private FileSystem locateForReading(NormalPathView path) {
        FileSystem result = locateForReadingOrNull(path);
        if (result == null)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        return result;
    }

    private FileSystem locateForReadingOrNull(NormalPathView path) {
        for (FileSystem base : bases)
            if (base.stat(path).type() == FileType.FILE_REGULAR)
                return base;

        return null;
    }
}
