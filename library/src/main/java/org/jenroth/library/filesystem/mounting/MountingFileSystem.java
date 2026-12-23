package org.jenroth.library.filesystem.mounting;

import java.util.List;
import java.util.Map;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPath;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.trie.FileSystemTrie;
import org.jenroth.library.filesystem.trie.FileSystemTrieNode;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

/**
 * File system that makes it possible to mount other file systems at different points of the file tree.
 * <p>
 * This can be handy if, for example, you need to override one of the folders of some other file system:
 * <pre>{@code
 * SomeFileSystem fs1;
 * MemoryFileSystem fs2;
 *
 * MountingFileSystem fs;
 * fs.mount("", fs1);
 * fs.mount("data/images", fs2); // Now "data/images" is pointing into `fs2`, whatever was there in `fs1` is ignored.
 * }</pre>
 * In the example above, repeated calls to {@code mount} create a hierarchy of virtual directories. These virtual
 * directories override everything with the same name that existed in the underlying file systems.
 * <p>
 * Note that {@code remove} fails on virtual directories. If you want to tweak them, use {@code mount} and
 * {@code unmount}.
 */
public class MountingFileSystem extends FileSystem {
    private record WalkResult(FileSystemTrieNode<FileSystem> node, FileSystem mount, NormalPathView tail) {}

    private record Location(FileSystem mount, NormalPathView tail) {}

    private final String displayName;
    private final FileSystemTrie<FileSystem> trie = new FileSystemTrie<>();

    /**
     * @param displayName                   Shown by {@code displayPath} before {@code ://}.
     */
    public MountingFileSystem(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @param path                          Mount point, must be accessible, see {@link NormalPathView#isAccessible}.
     * @param fileSystem                    File system to mount.
     */
    public void mount(OePath path, FileSystem fileSystem) {
        mount(new NormalPath(path), fileSystem);
    }

    public void mount(String path, FileSystem fileSystem) {
        mount(new NormalPath(path), fileSystem);
    }

    /**
     * @param path                          Mount point to remove.
     * @return                              Whether a file system was mounted at exactly {@code path}.
     */
    public boolean unmount(OePath path) {
        return unmount(new NormalPath(path));
    }

    public boolean unmount(String path) {
        return unmount(new NormalPath(path));
    }

    public void clearMounts() {
        trie.clear();
    }

    private void mount(NormalPath path, FileSystem fileSystem) {
        assert path.isAccessible();
        trie.insertOrAssign(path, fileSystem);
    }

    private boolean unmount(NormalPath path) {
        if (!path.isAccessible())
            return false; // mount asserts that its path is accessible, so nothing was mounted at this one.

        FileSystemTrieNode<FileSystem> node = trie.find(path);
        if (node == null || !node.hasValue())
            return false; // Should be a real mount point, unmount("") is not equivalent to clearMounts().

        return trie.erase(node);
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        assert !path.isEmpty();

        WalkResult walk = walk(path);
        return walk.node() != null || (walk.mount() != null && walk.mount().exists(walk.tail()));
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        assert !path.isEmpty();

        WalkResult walk = walk(path);
        if (walk.node() != null)
            return new FileStat(FileType.FILE_DIRECTORY, 0);
        return walk.mount() != null ? walk.mount().stat(walk.tail()) : FileStat.INVALID;
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        WalkResult walk = walk(path);
        FileSystemTrieNode<FileSystem> node = walk.node();
        FileSystem mount = walk.mount();

        if (node == null && mount == null)
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);

        if (node == null) {
            mount.ls(walk.tail(), entries);
            return;
        }

        if (mount == null) {
            for (String name : node.children().keySet())
                entries.add(new DirectoryEntry(name, FileType.FILE_DIRECTORY));
            return;
        }

        // Need to merge in this case.
        if (mount.stat(walk.tail()).type() == FileType.FILE_DIRECTORY) // Else only the virtual directory is listed.
            mount.ls(walk.tail(), entries);
        entries.sort(null);
        int originalSize = entries.size();
        boolean cleanupNeeded = false;
        for (Map.Entry<String, FileSystemTrieNode<FileSystem>> child : node.children().entrySet()) {
            String name = child.getKey();

            int first = 0;
            while (first < originalSize && !entries.get(first).name().equals(name))
                first++;
            int size = 0;
            while (first + size < originalSize && entries.get(first + size).name().equals(name))
                size++;

            if (size == 0) {
                entries.add(new DirectoryEntry(name, FileType.FILE_DIRECTORY));
            } else if (size == 1) {
                entries.set(first, new DirectoryEntry(name, FileType.FILE_DIRECTORY));
            } else {
                assert size == 2; // Schrodingermaxxed fs, still should not have more than two identical entries.
                entries.set(first, new DirectoryEntry(name, FileType.FILE_DIRECTORY));
                entries.set(first + 1, new DirectoryEntry(name, FileType.FILE_INVALID));
                cleanupNeeded = true;
            }
        }
        if (cleanupNeeded)
            entries.removeIf(entry -> entry.type() == FileType.FILE_INVALID);
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        Location location = walkForReading(path);
        return location.mount().read(location.tail());
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        Location location = walkForWriting(path);
        location.mount().write(location.tail(), data);
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        Location location = walkForReading(path);
        return location.mount().openForReading(location.tail());
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        Location location = walkForWriting(path);
        return location.mount().openForWriting(location.tail());
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        WalkResult walk = walk(path);
        if (walk.node() != null)
            throw FileSystemException.raise(this, FileSystemError.FS_REMOVE_FAILED_PATH_NOT_WRITEABLE, path);
        if (walk.mount() == null)
            return false; // Nothing to remove.
        return walk.mount().remove(walk.tail());
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        // TODO(captainurist): this is not symmetric with that's done in read / openForReading / openForWriting.
        return displayName + "://" + path.displayString();
    }

    private WalkResult walk(NormalPathView path) {
        FileSystemTrieNode<FileSystem> node = trie.root();
        FileSystem mount = node.hasValue() ? node.value() : null;

        OePath.Segment mountSegment = null;
        for (OePath.Segment segment : path.split()) {
            node = node.child(segment.value());
            if (node == null)
                break;
            if (node.hasValue()) {
                mount = node.value();
                mountSegment = segment;
            }
        }

        if (mount != null) {
            return new WalkResult(node, mount, path.tailAfter(mountSegment));
        } else {
            return new WalkResult(node, null, new NormalPathView());
        }
    }

    private Location walkForReading(NormalPathView path) {
        WalkResult walk = walk(path);
        if (walk.node() != null)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_IS_DIR, path);
        if (walk.mount() == null)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        return new Location(walk.mount(), walk.tail());
    }

    private Location walkForWriting(NormalPathView path) {
        WalkResult walk = walk(path);
        if (walk.node() != null)
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_IS_DIR, path);
        if (walk.mount() == null) // No mount point => can't write.
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);
        return new Location(walk.mount(), walk.tail());
    }
}
