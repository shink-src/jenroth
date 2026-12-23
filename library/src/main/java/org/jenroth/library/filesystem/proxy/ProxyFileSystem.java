package org.jenroth.library.filesystem.proxy;

import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;

/** Base class for creating proxy file systems. */
public class ProxyFileSystem extends FileSystem {
    private FileSystem base;

    public ProxyFileSystem() {
        this(null);
    }

    public ProxyFileSystem(FileSystem base) {
        this.base = base;
    }

    public FileSystem base() {
        return base;
    }

    public void setBase(FileSystem base) {
        this.base = base;
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        return nonNullBase().exists(path);
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        return nonNullBase().stat(path);
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        nonNullBase().ls(path, entries);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        return nonNullBase().read(path);
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        nonNullBase().write(path, data);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        return nonNullBase().openForReading(path);
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        return nonNullBase().openForWriting(path);
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        return nonNullBase().remove(path);
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return nonNullBase().displayPath(path);
    }

    private FileSystem nonNullBase() {
        assert base != null;
        return base;
    }
}
