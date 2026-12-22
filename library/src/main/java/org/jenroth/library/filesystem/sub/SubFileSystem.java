package org.jenroth.library.filesystem.sub;

import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.NormalPath;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

/** A file system that exposes a folder of another file system as its root. */
public class SubFileSystem extends FileSystem {
    private final FileSystem _base;
    private final NormalPath _basePath;

    public SubFileSystem(OePath basePath, FileSystem base) {
        this(new NormalPath(basePath), base);
    }

    public SubFileSystem(String basePath, FileSystem base) {
        this(new NormalPath(basePath), base);
    }

    private SubFileSystem(NormalPath basePath, FileSystem base) {
        assert base != null;
        assert basePath.isAccessible();
        _base = base;
        _basePath = basePath;
    }

    @Override
    protected boolean _exists(NormalPathView path) {
        return _base.exists(makeBasePath(path));
    }

    @Override
    protected FileStat _stat(NormalPathView path) {
        return _base.stat(makeBasePath(path));
    }

    @Override
    protected void _ls(NormalPathView path, List<DirectoryEntry> entries) {
        // A root always exists, so ls("") has to work even if the base path doesn't, or isn't a directory.
        if (path.isEmpty() && _base.stat(_basePath).type() != FileType.FILE_DIRECTORY)
            return;

        _base.ls(makeBasePath(path), entries);
    }

    @Override
    protected Blob _read(NormalPathView path) {
        return _base.read(makeBasePath(path));
    }

    @Override
    protected void _write(NormalPathView path, Blob data) {
        _base.write(makeBasePath(path), data);
    }

    @Override
    protected InputStream _openForReading(NormalPathView path) {
        return _base.openForReading(makeBasePath(path));
    }

    @Override
    protected OutputStream _openForWriting(NormalPathView path) {
        return _base.openForWriting(makeBasePath(path));
    }

    @Override
    protected boolean _remove(NormalPathView path) {
        return _base.remove(makeBasePath(path));
    }

    @Override
    protected String _displayPath(NormalPathView path) {
        return _base.displayPath(makeBasePath(path));
    }

    private NormalPath makeBasePath(NormalPathView path) {
        return _basePath.resolve(path);
    }
}
