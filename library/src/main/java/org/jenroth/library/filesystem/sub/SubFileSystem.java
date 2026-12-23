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
    private final FileSystem base;
    private final NormalPath basePath;

    public SubFileSystem(OePath basePath, FileSystem base) {
        this(new NormalPath(basePath), base);
    }

    public SubFileSystem(String basePath, FileSystem base) {
        this(new NormalPath(basePath), base);
    }

    private SubFileSystem(NormalPath basePath, FileSystem base) {
        assert base != null;
        assert basePath.isAccessible();
        this.base = base;
        this.basePath = basePath;
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        return base.exists(makeBasePath(path));
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        return base.stat(makeBasePath(path));
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        // A root always exists, so ls("") has to work even if the base path doesn't, or isn't a directory.
        if (path.isEmpty() && base.stat(basePath).type() != FileType.FILE_DIRECTORY)
            return;

        base.ls(makeBasePath(path), entries);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        return base.read(makeBasePath(path));
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        base.write(makeBasePath(path), data);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        return base.openForReading(makeBasePath(path));
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        return base.openForWriting(makeBasePath(path));
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        return base.remove(makeBasePath(path));
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return base.displayPath(makeBasePath(path));
    }

    private NormalPath makeBasePath(NormalPathView path) {
        return basePath.resolve(path);
    }
}
