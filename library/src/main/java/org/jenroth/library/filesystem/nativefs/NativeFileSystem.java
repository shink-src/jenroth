package org.jenroth.library.filesystem.nativefs;

import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.FileInputStream;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * View over a directory on a file system.
 * <p>
 * All methods will work as if the root directory of this {@code FileSystem} exists, even if it doesn't exist on the
 * underlying file system.
 * <p>
 * A path can't lead outside of the root directory, but a symlink inside it is followed wherever it points.
 * <p>
 * When it comes to permissions, this filesystem tries its best to provide a simple guarantee that {@code ls} for an
 * existing folder never throws, and is in sync with what {@code stat} / {@code exists} return. This means that some
 * files or folders that are observable through {@code ls} in bash won't be observable through this filesystem.
 */
public class NativeFileSystem extends FileSystem {
    private final OePath root;

    /**
     * @param root                          Directory to view. A relative one resolves against the current directory
     *                                      at construction.
     * @throws OeException                  If {@code root} is empty.
     */
    public NativeFileSystem(OePath root) {
        this.root = Fs.absolute(root);
    }

    public NativeFileSystem(String root) {
        this(OePath.of(root));
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        assert !path.isEmpty();
        return Fs.exists(makeBasePath(path));
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        assert !path.isEmpty();
        return Fs.stat(makeBasePath(path));
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        OePath basePath = makeBasePath(path);

        try {
            entries.addAll(Fs.ls(basePath));
        } catch (OeException e) {
            if (path.isEmpty())
                return; // ls("") always works.

            if (Fs.stat(basePath).type() == FileType.FILE_REGULAR)
                throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_IS_FILE, path);
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);
        }

        // Files with '\\' in filename are not observable through this interface.
        entries.removeIf(entry -> entry.name().indexOf('\\') >= 0);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        assert !path.isEmpty();
        return Blob.fromFile(makeBasePath(path));
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        assert !path.isEmpty();
        OePath basePath = makeBasePath(path);
        Fs.mkdirs(basePath.parent());
        try (FileOutputStream stream = new FileOutputStream(basePath)) {
            stream.write(data);
        }
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        assert !path.isEmpty();
        return new FileInputStream(makeBasePath(path));
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        assert !path.isEmpty();
        OePath basePath = makeBasePath(path);
        Fs.mkdirs(basePath.parent());
        return new FileOutputStream(basePath);
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        assert !path.isEmpty();
        return Fs.remove(makeBasePath(path));
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return makeBasePath(path).displayString();
    }

    private OePath makeBasePath(NormalPathView path) {
        return path.isEmpty() ? root : root.resolve(path.path());
    }
}
