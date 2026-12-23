package org.jenroth.library.filesystem.masking;

import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPath;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.proxy.ProxyFileSystem;
import org.jenroth.library.filesystem.trie.FileSystemTrie;
import org.jenroth.library.filesystem.trie.FileSystemTrieNode;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.OePath;

/**
 * Masking file system allows you to hide individual files or folders of the underlying file system.
 * <p>
 * Masking a folder masks all of its contents, both current and future.
 * <p>
 * Masked entities are reported as non-existent by the masking filesystem, however if you try to overwrite a masked file
 * an exception will be raised. This is a design choice, and in this regard the masking file system doesn't behave like
 * a POSIX file system.
 */
public class MaskingFileSystem extends ProxyFileSystem {
    private final FileSystemTrie<Boolean> masks = new FileSystemTrie<>();

    public MaskingFileSystem(FileSystem base) {
        super(base);
    }

    public void mask(OePath path) {
        mask(new NormalPath(path));
    }

    public void mask(String path) {
        mask(new NormalPath(path));
    }

    public boolean unmask(OePath path) {
        return unmask(new NormalPath(path));
    }

    public boolean unmask(String path) {
        return unmask(new NormalPath(path));
    }

    public void clearMasks() {
        masks.clear();
    }

    private void mask(NormalPath path) {
        assert path.isAccessible();
        masks.insertOrAssign(path, true);
    }

    private boolean unmask(NormalPath path) {
        if (!path.isAccessible())
            return false; // mask asserts that its path is accessible, so this one was never masked.

        FileSystemTrieNode<Boolean> node = masks.find(path);
        if (node == null || !node.hasValue() || !node.value())
            return false; // Can only unmask what was previously masked.
        node.setValue(false);
        return true;
    }

    private boolean isMasked(NormalPathView path) {
        FileSystemTrieNode<Boolean> node = masks.root();

        for (OePath.Segment segment : path.split()) {
            if (node.hasValue() && node.value())
                return true;

            node = node.child(segment.value());
            if (node == null)
                return false;
        }

        return node.hasValue() && node.value();
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        if (isMasked(path))
            return false;
        return super.doExists(path);
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        if (isMasked(path))
            return FileStat.INVALID;
        return super.doStat(path);
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        if (isMasked(path)) {
            if (path.isEmpty()) {
                return; // Pretend root exists even if it was masked.
            } else {
                throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);
            }
        }

        super.doLs(path, entries);

        FileSystemTrieNode<Boolean> node = masks.find(path);
        if (node != null) {
            entries.removeIf(entry -> {
                FileSystemTrieNode<Boolean> child = node.child(entry.name());
                return child != null && child.hasValue() && child.value();
            });
        }
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        if (isMasked(path))
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        return super.doRead(path);
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        if (isMasked(path))
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);
        super.doWrite(path, data);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        if (isMasked(path))
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        return super.doOpenForReading(path);
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        if (isMasked(path))
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);
        return super.doOpenForWriting(path);
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        if (isMasked(path))
            return false;
        return super.doRemove(path);
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        if (isMasked(path))
            return "masked://" + path.displayString();
        return super.doDisplayPath(path);
    }
}
