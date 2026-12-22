package org.jenroth.library.filesystem.lowercase;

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
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

/**
 * Provides a lowercase view over another {@link FileSystem}:
 * <ul>
 * <li>Contains only lowercase-named files.
 * <li>Effectively gives the user a case-insensitive view over a potentially case-sensitive filesystem.
 * <li>Caches the contents of the underlying filesystem. Call {@code refresh} to clear cache.
 * <li>Preserves empty folders that exist on the underlying FS, but also supports file systems that automatically prune
 * empty folders.
 * <li>Conflicts are visible as empty files but are not readable / writeable / removeable (conflict is when both
 * "file.txt" and "FILE.txt" exist).
 * <li>Is not thread-safe. Even read methods update the underlying cache.
 * </ul>
 * Some notes on why it is designed the way it is designed.
 * <p>
 * Previous iteration was a writeable FS that was always up to date with the underlying FS (was checking timestamps for
 * all parents in each call). The code was messy, it was {@code O(N)} on each call, and even after writing an
 * implementation that actually worked, I hated it. Mostly because of the {@code O(N)} - which makes anything that walks
 * a tree {@code O(N^2)}. It is possible to iron this out, but that would require to redo the {@code FileSystem}
 * interface and expose the {@code Directory} abstraction directly. Which is just not worth it.
 * <p>
 * Next iteration was caching the whole file tree in constructor, but this was blowing up spectacularly when constructed
 * for {@code /}. Thus, we're now caching lazily.
 * <p>
 * The important point about the implementation is that there is no amplification of the number of calls into the
 * underlying file system. Each of the methods in {@code LowercaseFileSystem} lists each directory on the path at most
 * once, and only if it's not cached yet, then makes at most one more call for the operation itself.
 */
public class LowercaseFileSystem extends FileSystem {
    private static final class LowercaseFileData {
        FileType type;
        boolean listed = false; // Only for `FILE_DIRECTORY`, means that `ls()` call was cached.
        boolean conflicting = false; // Was there a conflict in the underlying FS? `type` is `FILE_REGULAR` then.
        final String baseName;

        LowercaseFileData(FileType type, String baseName) {
            this.type = type;
            this.baseName = baseName;
        }
    }

    private record Walk(NormalPath basePath, FileSystemTrieNode<LowercaseFileData> node, NormalPathView tail) {}

    private final FileSystem _base;
    private final FileSystemTrie<LowercaseFileData> _trie = new FileSystemTrie<>(); // Leaf nodes are files.

    public LowercaseFileSystem(FileSystem base) {
        assert base != null;
        _base = base;
        refresh();
    }

    public final void refresh() {
        _trie.clear();
        _trie.insertOrAssign(new NormalPathView(), new LowercaseFileData(FileType.FILE_DIRECTORY, ""));
    }

    @Override
    protected boolean _exists(NormalPathView path) {
        return walk(path).tail().isEmpty();
    }

    @Override
    protected FileStat _stat(NormalPathView path) {
        Walk walk = walk(path);
        if (!walk.tail().isEmpty())
            return FileStat.INVALID;
        if (walk.node().value().conflicting)
            return new FileStat(FileType.FILE_REGULAR, 0); // Conflicts are reported as empty files.
        return _base.stat(walk.basePath());
    }

    @Override
    protected void _ls(NormalPathView path, List<DirectoryEntry> entries) {
        Walk walk = walk(path);
        FileSystemTrieNode<LowercaseFileData> node = walk.node();
        if (!walk.tail().isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);
        if (node.value().type != FileType.FILE_DIRECTORY)
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_IS_FILE, path);

        cacheLs(node, walk.basePath());

        for (Map.Entry<String, FileSystemTrieNode<LowercaseFileData>> child : node.children().entrySet())
            entries.add(new DirectoryEntry(child.getKey(), child.getValue().value().type));
    }

    @Override
    protected Blob _read(NormalPathView path) {
        return _base.read(locateForReading(path));
    }

    @Override
    protected void _write(NormalPathView path, Blob data) {
        Walk walk = locateForWriting(path);
        _base.write(walk.basePath(), data);
        cacheInsert(walk.node(), walk.tail(), FileType.FILE_REGULAR);
    }

    @Override
    protected InputStream _openForReading(NormalPathView path) {
        return _base.openForReading(locateForReading(path));
    }

    @Override
    protected OutputStream _openForWriting(NormalPathView path) {
        Walk walk = locateForWriting(path);
        OutputStream result = _base.openForWriting(walk.basePath());
        cacheInsert(walk.node(), walk.tail(), FileType.FILE_REGULAR);
        return result;
    }

    @Override
    protected boolean _remove(NormalPathView path) {
        assert !path.isEmpty();

        Walk walk = walk(path);
        FileSystemTrieNode<LowercaseFileData> node = walk.node();
        if (!walk.tail().isEmpty())
            return false;

        if (node.value().conflicting)
            throw FileSystemException.raise(this, FileSystemError.FS_REMOVE_FAILED_PATH_NOT_WRITEABLE, path);

        try {
            // Return value doesn't matter here, from this file system's pov we are deleting an existing entry.
            _base.remove(walk.basePath());
        } catch (RuntimeException | Error e) {
            // Exception should mean that the file/folder wasn't removed. However, if it's a folder then some of the
            // files might have been removed, so we need to invalidate the caches in this case.
            if (node.value().type == FileType.FILE_DIRECTORY)
                invalidateLs(node);
            throw e;
        }

        cacheRemove(node);
        return true;
    }

    @Override
    protected String _displayPath(NormalPathView path) {
        Walk walk = walk(path);
        return _base.displayPath(walk.basePath().resolve(walk.tail()));
    }

    private Walk walk(NormalPathView path) {
        FileSystemTrieNode<LowercaseFileData> node = _trie.root();

        NormalPath basePath = new NormalPath();
        for (OePath.Segment segment : path.split()) {
            if (node.value().type != FileType.FILE_DIRECTORY)
                return new Walk(basePath, node, path.tailAt(segment));

            cacheLs(node, basePath);

            FileSystemTrieNode<LowercaseFileData> child = node.child(segment.value());
            if (child == null)
                return new Walk(basePath, node, path.tailAt(segment));

            node = child;
            basePath = basePath.resolve(NormalPathView.fromNormalSegment(child.value().baseName));
        }

        return new Walk(basePath, node, new NormalPathView());
    }

    private void cacheLs(FileSystemTrieNode<LowercaseFileData> node, NormalPathView basePath) {
        assert node.value().type == FileType.FILE_DIRECTORY;

        if (node.value().listed)
            return;

        List<DirectoryEntry> entries = List.of();
        try {
            entries = _base.ls(basePath);
        } catch (RuntimeException e) {
            // The directory was removed from the base, or replaced with a file, after it got into the cache.
        }

        for (DirectoryEntry entry : entries) {
            String lowerEntryName = Ascii.toLower(entry.name());

            FileSystemTrieNode<LowercaseFileData> existing = node.child(lowerEntryName);
            if (existing != null) {
                existing.value().type = FileType.FILE_REGULAR;
                existing.value().conflicting = true;
                continue;
            }

            _trie.insertOrAssign(node, NormalPathView.fromNormalSegment(lowerEntryName),
                    new LowercaseFileData(entry.type(), entry.name()));
        }

        node.value().listed = true;
    }

    private void invalidateLs(FileSystemTrieNode<LowercaseFileData> node) {
        assert node.value().type == FileType.FILE_DIRECTORY;

        node.value().listed = false;
        _trie.chop(node);
    }

    private void cacheRemove(FileSystemTrieNode<LowercaseFileData> node) {
        FileSystemTrieNode<LowercaseFileData> prev = node;
        FileSystemTrieNode<LowercaseFileData> next = node.parent();

        while (next.children().size() == 1 && next != _trie.root()) {
            prev = next;
            next = next.parent();
        }

        if (prev == node) {
            _trie.erase(node);
        } else {
            // We don't know if the underlying FS keeps empty folders or not, so we just invalidate the caches. We might
            // drop more than we really should, but the alternative approach here is to call `_base.exists`, and we need
            // to construct a base path for that... just not worth it.
            invalidateLs(next);
        }
    }

    private void cacheInsert(FileSystemTrieNode<LowercaseFileData> node, NormalPathView tail, FileType type) {
        if (tail.isEmpty())
            return;

        assert node.value().type == FileType.FILE_DIRECTORY;

        List<OePath.Segment> segments = tail.split();
        String firstSegment = segments.get(0).value();
        assert node.child(firstSegment) == null;

        FileType nodeType = segments.size() == 1 ? type : FileType.FILE_DIRECTORY;
        _trie.insertOrAssign(node, NormalPathView.fromNormalSegment(firstSegment),
                new LowercaseFileData(nodeType, firstSegment));
    }

    private NormalPath locateForReading(NormalPathView path) {
        Walk walk = walk(path);
        if (!walk.tail().isEmpty())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        if (walk.node().value().type == FileType.FILE_DIRECTORY)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_IS_DIR, path);
        if (walk.node().value().conflicting)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_NOT_READABLE, path);
        return walk.basePath();
    }

    /** The returned {@code basePath} is the whole path in the base file system, the tail included. */
    private Walk locateForWriting(NormalPathView path) {
        if (path.str().chars().anyMatch(Ascii::isUpper))
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);

        Walk walk = walk(path);
        boolean tailIsEmpty = walk.tail().isEmpty();
        LowercaseFileData data = walk.node().value();

        if (tailIsEmpty && data.type == FileType.FILE_DIRECTORY)
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_IS_DIR, path);
        if (!tailIsEmpty && data.type == FileType.FILE_REGULAR)
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_FILE_IN_PATH, path);
        if (data.conflicting)
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);

        return new Walk(walk.basePath().resolve(walk.tail()), walk.node(), walk.tail());
    }
}
