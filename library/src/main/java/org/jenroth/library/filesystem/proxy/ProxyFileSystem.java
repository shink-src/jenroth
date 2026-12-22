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
    private FileSystem _base;

    public ProxyFileSystem() {
        this(null);
    }

    public ProxyFileSystem(FileSystem base) {
        _base = base;
    }

    public FileSystem base() {
        return _base;
    }

    public void setBase(FileSystem base) {
        _base = base;
    }

    @Override
    protected boolean _exists(NormalPathView path) {
        return nonNullBase().exists(path);
    }

    @Override
    protected FileStat _stat(NormalPathView path) {
        return nonNullBase().stat(path);
    }

    @Override
    protected void _ls(NormalPathView path, List<DirectoryEntry> entries) {
        nonNullBase().ls(path, entries);
    }

    @Override
    protected Blob _read(NormalPathView path) {
        return nonNullBase().read(path);
    }

    @Override
    protected void _write(NormalPathView path, Blob data) {
        nonNullBase().write(path, data);
    }

    @Override
    protected InputStream _openForReading(NormalPathView path) {
        return nonNullBase().openForReading(path);
    }

    @Override
    protected OutputStream _openForWriting(NormalPathView path) {
        return nonNullBase().openForWriting(path);
    }

    @Override
    protected boolean _remove(NormalPathView path) {
        return nonNullBase().remove(path);
    }

    @Override
    protected String _displayPath(NormalPathView path) {
        return nonNullBase().displayPath(path);
    }

    private FileSystem nonNullBase() {
        assert _base != null;
        return _base;
    }
}
