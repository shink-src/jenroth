package org.jenroth.library.filesystem.embedded;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import org.jenroth.library.filesystem.FileSystemError;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.NormalPath;
import org.jenroth.library.filesystem.NormalPathView;
import org.jenroth.library.filesystem.ReadOnlyFileSystem;
import org.jenroth.library.filesystem.trie.FileSystemTrie;
import org.jenroth.library.filesystem.trie.FileSystemTrieNode;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.MemoryInputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

/**
 * Read-only view over the files under a resource root on the class path, the port of files compiled into the binary
 * with CMakeRC. All files are loaded into memory on construction. Like with CMakeRC, directories exist only if they
 * contain files.
 */
public class EmbeddedFileSystem extends ReadOnlyFileSystem {
    private final FileSystemTrie<byte[]> base = new FileSystemTrie<>(); // Nodes with values are files.
    private final String displayName;

    /**
     * @param resourceRoot                  Folder on the class path to view, e.g. {@code "jenroth"}. Resources are
     *                                      looked up with the class loader of this class.
     * @param displayName                   Shown by {@code displayPath} before {@code ://}.
     */
    public EmbeddedFileSystem(String resourceRoot, String displayName) {
        this(EmbeddedFileSystem.class.getClassLoader(), resourceRoot, displayName);
    }

    /**
     * @param loader                        Class loader to look the resources up with.
     * @param resourceRoot                  Folder on the class path to view. Folders with this name from all class path
     *                                      entries are merged, and the first entry wins for duplicate files.
     * @param displayName                   Shown by {@code displayPath} before {@code ://}.
     * @throws OeException                  If {@code resourceRoot} can't be read.
     */
    public EmbeddedFileSystem(ClassLoader loader, String resourceRoot, String displayName) {
        assert !resourceRoot.isEmpty() && !resourceRoot.endsWith("/");
        this.displayName = displayName;

        try {
            for (URL url : Collections.list(loader.getResources(resourceRoot))) {
                Map<String, byte[]> files = url.getProtocol().equals("jar") ? readJar(url) : readFolder(url);
                for (Map.Entry<String, byte[]> file : files.entrySet()) {
                    NormalPath path = new NormalPath(file.getKey());
                    if (base.find(path) == null)
                        base.insertOrAssign(path, file.getValue());
                }
            }
        } catch (IOException | UncheckedIOException | URISyntaxException | FileSystemNotFoundException e) {
            throw new OeException(e, "Couldn't read resources '{}': {}", resourceRoot, e.getMessage());
        }
    }

    private static Map<String, byte[]> readFolder(URL url) throws IOException, URISyntaxException {
        Path root = Path.of(url.toURI());
        Map<String, byte[]> result = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList())
                result.put(root.relativize(path).toString(), Files.readAllBytes(path));
        }
        return result;
    }

    private static Map<String, byte[]> readJar(URL url) throws IOException {
        URLConnection connection = url.openConnection();
        connection.setUseCaches(false);
        JarURLConnection jarConnection = (JarURLConnection) connection;

        Map<String, byte[]> result = new TreeMap<>();
        try (JarFile jar = jarConnection.getJarFile()) {
            String prefix = jarConnection.getEntryName();
            if (!prefix.endsWith("/"))
                prefix += "/";
            for (JarEntry entry : Collections.list(jar.entries())) {
                if (entry.isDirectory() || !entry.getName().startsWith(prefix))
                    continue;
                try (java.io.InputStream stream = jar.getInputStream(entry)) {
                    result.put(entry.getName().substring(prefix.length()), stream.readAllBytes());
                }
            }
        }
        return result;
    }

    @Override
    protected boolean doExists(NormalPathView path) {
        return base.find(path) != null;
    }

    @Override
    protected FileStat doStat(NormalPathView path) {
        FileSystemTrieNode<byte[]> node = base.find(path);
        if (node == null)
            return FileStat.INVALID;

        if (!node.hasValue())
            return new FileStat(FileType.FILE_DIRECTORY, 0);

        return new FileStat(FileType.FILE_REGULAR, node.value().length);
    }

    @Override
    protected void doLs(NormalPathView path, List<DirectoryEntry> entries) {
        FileSystemTrieNode<byte[]> node = base.find(path);
        if (node == null || node.hasValue())
            throw FileSystemException.raise(this, node != null ? FileSystemError.FS_LS_FAILED_PATH_IS_FILE
                    : FileSystemError.FS_LS_FAILED_PATH_DOESNT_EXIST, path);

        for (Map.Entry<String, FileSystemTrieNode<byte[]>> child : node.children().entrySet())
            entries.add(new DirectoryEntry(child.getKey(),
                    child.getValue().hasValue() ? FileType.FILE_REGULAR : FileType.FILE_DIRECTORY));
    }

    @Override
    protected Blob doRead(NormalPathView path) {
        return Blob.view(fileForReading(path)).withDisplayPath(displayPath(path));
    }

    @Override
    protected InputStream doOpenForReading(NormalPathView path) {
        return new MemoryInputStream(fileForReading(path), displayPath(path));
    }

    @Override
    protected String doDisplayPath(NormalPathView path) {
        return displayName + "://" + path.displayString();
    }

    private byte[] fileForReading(NormalPathView path) {
        FileSystemTrieNode<byte[]> node = base.find(path);
        if (node == null || !node.hasValue())
            throw FileSystemException.raise(this, node != null ? FileSystemError.FS_READ_FAILED_PATH_IS_DIR
                    : FileSystemError.FS_READ_FAILED_PATH_DOESNT_EXIST, path);
        return node.value();
    }
}
