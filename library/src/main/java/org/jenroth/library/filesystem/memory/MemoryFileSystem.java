package org.jenroth.library.filesystem.memory;

import java.util.List;
import java.util.Map;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.trie.FileSystemTrie;
import org.jenroth.library.filesystem.trie.FileSystemTrieNode;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

/**
 * In-memory file system.
 * <p>
 * Works almost like a regular FS, with some minor differences:
 * <ul>
 * <li>Doesn't support empty folders. If a folder becomes empty, it is instantly deleted.
 * <li>Doesn't support concurrent reading and writing. If a file is open for writing, all read calls will fail. If a
 * file is open for reading, all write calls will fail. A {@link Blob} returned by {@code read} keeps the content it
 * had, and doesn't count as an open reader.
 * <li>Is not thread safe, even if you're only reading. Use a locking wrapper if you need thread safety.
 * </ul>
 * Also, like a proper file system, it allows removing files while they are open for reading or writing.
 */
public class MemoryFileSystem extends FileSystem {
    static final class MemoryFileData {
        Blob blob = new Blob();
        long flushedSize = 0; // Size that `stat` reports while the file is open for writing.
        int readerCount = 0;
        int writerCount = 0;
    }

    private final String displayName;
    private final FileSystemTrie<MemoryFileData> trie = new FileSystemTrie<>();

    /**
     * @param displayName                   Shown by {@code displayPath} before {@code ://}.
     */
    public MemoryFileSystem(String displayName) {
        this.displayName = displayName;
    }

    public void clear() {
        trie.clear();
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        assert !path.isEmpty();
        return trie.find(path) != null;
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        assert !path.isEmpty();

        FileSystemTrieNode<MemoryFileData> node = trie.find(path);
        if (node == null)
            return FileStat.INVALID;

        if (node.hasValue()) {
            MemoryFileData data = node.value();
            return new FileStat(FileType.FILE_REGULAR, data.writerCount != 0 ? data.flushedSize : data.blob.size());
        } else {
            return new FileStat(FileType.FILE_DIRECTORY, 0);
        }
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        FileSystemTrieNode<MemoryFileData> node = trie.find(path);
        if (node == null)
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);
        if (node.hasValue())
            throw FileSystemException.raise(this, FileSystemError.FS_LS_FAILED_PATH_IS_FILE, path);

        for (Map.Entry<String, FileSystemTrieNode<MemoryFileData>> child : node.children().entrySet())
            entries.add(new DirectoryEntry(child.getKey(),
                    child.getValue().hasValue() ? FileType.FILE_REGULAR : FileType.FILE_DIRECTORY));
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        MemoryFileData data = nodeForReading(path).value();
        return Blob.share(data.blob).withDisplayPath(displayPath(path));
    }

    @Override
    protected void doWrite(NormalPathView path, Blob data) {
        nodeForWriting(path).value().blob = Blob.share(data).withDisplayPath(displayPath(path));
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        return new MemoryFileSystemInputStream(nodeForReading(path).value());
    }

    @Override
    protected OutputStream doOpenForWriting(NormalPathView path) {
        return new MemoryFileSystemOutputStream(nodeForWriting(path).value(), displayPath(path));
    }

    @Override
    protected boolean doRemove(NormalPathView path) {
        assert !path.isEmpty();

        FileSystemTrieNode<MemoryFileData> node = trie.find(path);
        if (node == null)
            return false;

        return trie.erase(node);
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return displayName + "://" + path.displayString();
    }

    private FileSystemTrieNode<MemoryFileData> nodeForReading(NormalPathView path) {
        assert !path.isEmpty();
        FileSystemTrieNode<MemoryFileData> node = trie.find(path);
        if (node == null)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        if (!node.hasValue())
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_IS_DIR, path);
        if (node.value().writerCount != 0)
            throw FileSystemException.raise(this, FileSystemError.FS_READ_FAILED_PATH_NOT_READABLE, path);
        return node;
    }

    private FileSystemTrieNode<MemoryFileData> nodeForWriting(NormalPathView path) {
        assert !path.isEmpty();

        FileSystemTrie.WalkResult<MemoryFileData> walk = trie.walk(path);
        FileSystemTrieNode<MemoryFileData> node = walk.node();

        if (!walk.tail().isEmpty()) { // File doesn't exist.
            if (node.hasValue())
                throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_FILE_IN_PATH, path);
            return trie.insertOrAssign(node, walk.tail(), new MemoryFileData());
        }

        if (!node.hasValue())
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_IS_DIR, path);

        if (node.value().readerCount != 0 || node.value().writerCount != 0)
            throw FileSystemException.raise(this, FileSystemError.FS_WRITE_FAILED_PATH_NOT_WRITEABLE, path);

        return node;
    }
}
