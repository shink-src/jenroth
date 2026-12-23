package org.jenroth.library.filesystem;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

/**
 * File system interface.
 * <p>
 * User-facing methods take a {@code String} or an {@link OePath}, and users are expected to store paths as
 * {@code OePath}s. The {@link NormalPathView} overloads are for file systems that delegate to another one, see
 * {@link NormalPath}.
 * <p>
 * Paths are normalized internally, and then processed by the implementation in a derived class. A backslash is a
 * separator on every platform. Both {@code ".."} and {@code "."} special dirs are supported, and {@code ".."} stops at
 * the root, so {@code "../a"} is {@code "a"}.
 * <p>
 * Unlike a real file system, this interface doesn't have a concept of a "current directory." All methods take paths
 * relative to the root. A path with a root of its own, like {@code "/foo/bar"} or {@code "C:/foo"} on Windows, is
 * refused, and on Windows so is one with a segment starting with a drive, like {@code "a/c:b"}. For such a path
 * {@code exists} returns {@code false}, {@code stat} returns {@code FILE_INVALID}, {@code displayPath} returns the path
 * itself in normal form, and the other methods throw.
 * <p>
 * The root folder is {@code ""}, which {@code "."} and {@code ".."} also name, and always exists. Thus,
 * {@code exists("")} always returns {@code true}, {@code stat("")} always returns {@code FILE_DIRECTORY},
 * {@code ls("")} never throws, and {@code remove("")} always throws.
 *
 * @see ReadOnlyFileSystem
 */
public abstract class FileSystem {
    // TODO(captainurist): I still think most of FSs should inherit from ProxyFS.
    //
    // TODO(captainurist): Masking is for the portable mode. Mask out non-relevant parts from the corresponding FSs.
    //
    // TODO(captainurist): internal functions should NOT throw? Honestly, makes a lot of sense. Just throw in FileSystem
    //                     impl! Is it OK for the underlying functions to throw? I think no. All exceptions should be
    //                     `FileSystemException`s. Then I'll also be able to drop the exists() -> ls() paired calls that
    //                     are inherently race-y.
    //
    // TODO(captainurist): _ls(vector*) should append, not overwrite.

    protected FileSystem() {
    }

    /**
     * @param path                          Path to check.
     * @return                              Whether the given path exists, {@code false} if it can't be checked.
     */
    public final boolean exists(String path) {
        return exists(new NormalPath(path));
    }

    public final boolean exists(OePath path) {
        return exists(new NormalPath(path));
    }

    /**
     * @param path                          Path to a file or a folder to get information for.
     * @return                              Information for a file or directory at {@code path}. The type is
     *                                      {@code FILE_INVALID} if {@code path} doesn't exist, can't be checked, or is
     *                                      neither a file nor a directory.
     */
    public final FileStat stat(String path) {
        return stat(new NormalPath(path));
    }

    public final FileStat stat(OePath path) {
        return stat(new NormalPath(path));
    }

    /**
     * @param path                          Path to an existing directory to list.
     * @return                              List of directory entries.
     * @throws org.jenroth.utility.OeException If {@code path} doesn't exist, or on any other error.
     */
    public final List<DirectoryEntry> ls(String path) {
        return ls(new NormalPath(path));
    }

    public final List<DirectoryEntry> ls(OePath path) {
        return ls(new NormalPath(path));
    }

    /**
     * @param path                          Path to an existing directory to list.
     * @param entries                       Cleared, then filled with the directory entries.
     * @throws org.jenroth.utility.OeException If {@code path} doesn't exist, or on any other error.
     */
    public final void ls(String path, List<DirectoryEntry> entries) {
        ls(new NormalPath(path), entries);
    }

    public final void ls(OePath path, List<DirectoryEntry> entries) {
        ls(new NormalPath(path), entries);
    }

    /**
     * @param path                          Path to an existing file to read or map into memory.
     * @return                              File contents. Implementations are encouraged to use memory mapping.
     * @throws org.jenroth.utility.OeException If {@code path} doesn't exist, or on any other error.
     */
    public final Blob read(String path) {
        return read(new NormalPath(path));
    }

    public final Blob read(OePath path) {
        return read(new NormalPath(path));
    }

    /**
     * @param path                          Path to a file to write. If parent directory doesn't exist, it will be
     *                                      created. If a file with the provided name exists, it will be overwritten.
     * @param data                          File contents to write.
     * @throws org.jenroth.utility.OeException On error, e.g. if the current user doesn't have the necessary
     *                                      permissions.
     */
    public final void write(String path, Blob data) {
        write(new NormalPath(path), data);
    }

    public final void write(OePath path, Blob data) {
        write(new NormalPath(path), data);
    }

    /**
     * @param path                          Path to an existing file to open for reading.
     * @return                              Input stream for reading from a file.
     * @throws org.jenroth.utility.OeException If {@code path} doesn't exist, or on any other error.
     */
    public final InputStream openForReading(String path) {
        return openForReading(new NormalPath(path));
    }

    public final InputStream openForReading(OePath path) {
        return openForReading(new NormalPath(path));
    }

    /**
     * @param path                          Path to a file to write. If parent directory doesn't exist, it will be
     *                                      created. If a file with the provided name exists, it will be overwritten.
     * @return                              Output stream for writing into a file.
     * @throws org.jenroth.utility.OeException On error, e.g. if the current user doesn't have the necessary
     *                                      permissions.
     */
    public final OutputStream openForWriting(String path) {
        return openForWriting(new NormalPath(path));
    }

    public final OutputStream openForWriting(OePath path) {
        return openForWriting(new NormalPath(path));
    }

    /**
     * @param path                          Path to a file or a directory to remove. A directory will be removed even
     *                                      if it is not empty. Must not be root.
     * @return                              {@code true} if the file or folder was deleted, {@code false} if it did not
     *                                      exist.
     * @throws org.jenroth.utility.OeException On error, e.g. if the current user doesn't have the necessary
     *                                      permissions.
     */
    public final boolean remove(String path) {
        return remove(new NormalPath(path));
    }

    public final boolean remove(OePath path) {
        return remove(new NormalPath(path));
    }

    /**
     * @param path                          Path to display. It can be missing or inaccessible.
     * @return                              A path string that's suitable to be displayed to the user. E.g. an absolute
     *                                      path on the underlying OS file system. For an inaccessible path, the path
     *                                      itself in normal form, since it doesn't name anything in this file system.
     *                                      Unpaired surrogates are replaced with U+FFFD, so it might not map back to a
     *                                      real path.
     */
    public final String displayPath(String path) {
        return displayPath(new NormalPath(path));
    }

    public final String displayPath(OePath path) {
        return displayPath(new NormalPath(path));
    }

    // The same methods for a path that's already normal. They skip normalizing it.

    public final boolean exists(NormalPathView path) {
        return path.isAccessible() && (path.isEmpty() || doExists(path)); // Root always exists.
    }

    public final FileStat stat(NormalPathView path) {
        if (!path.isAccessible())
            return FileStat.INVALID;
        return path.isEmpty() ? new FileStat(FileType.FILE_DIRECTORY, 0) : doStat(path);
    }

    public final List<DirectoryEntry> ls(NormalPathView path) {
        List<DirectoryEntry> result = new ArrayList<>();
        ls(path, result);
        return result;
    }

    public final void ls(NormalPathView path, List<DirectoryEntry> entries) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_NOT_ACCESSIBLE, path);
        entries.clear();
        doLs(path, entries);
    }

    public final Blob read(NormalPathView path) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_NOT_ACCESSIBLE, path);
        if (path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_IS_DIR, path);
        return doRead(path);
    }

    public final void write(NormalPathView path, Blob data) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_ACCESSIBLE, path);
        if (path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_IS_DIR, path);
        doWrite(path, data);
    }

    public final InputStream openForReading(NormalPathView path) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_NOT_ACCESSIBLE, path);
        if (path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_IS_DIR, path);
        return doOpenForReading(path);
    }

    public final OutputStream openForWriting(NormalPathView path) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_ACCESSIBLE, path);
        if (path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_IS_DIR, path);
        return doOpenForWriting(path);
    }

    public final boolean remove(NormalPathView path) {
        if (!path.isAccessible())
            throw FileSystemException.raise(this, FileSystemError.FS_REMOVE_FAILED_PATH_NOT_ACCESSIBLE, path);
        if (path.isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_REMOVE_FAILED_PATH_NOT_WRITEABLE, path);
        return doRemove(path);
    }

    public final String displayPath(NormalPathView path) {
        return path.isAccessible() ? doDisplayPath(path) : path.displayString();
    }

    // The public methods call these with an accessible path. Only `_ls` and `_displayPath` can get the root.
    // `_ls` gets an empty `entries`, and must succeed for the root even if the backing storage is missing.
    // `_exists`, `_stat` and `_displayPath` must not throw.
    protected abstract boolean doExists(NormalPathView path);
    protected abstract FileStat doStat(NormalPathView path);
    protected abstract void doLs(NormalPathView path, List<DirectoryEntry> entries);
    protected abstract Blob doRead(NormalPathView path);
    protected abstract void doWrite(NormalPathView path, Blob data);
    protected abstract InputStream doOpenForReading(NormalPathView path);
    protected abstract OutputStream doOpenForWriting(NormalPathView path);
    protected abstract boolean doRemove(NormalPathView path);
    protected abstract String doDisplayPath(NormalPathView path);
}
