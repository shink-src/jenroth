package org.jenroth.library.filesystem.sub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class SubFileSystemTest {
    @Test
    void readFile() {
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("dir/file.txt", Blob.fromString("hello"));

        SubFileSystem sub = new SubFileSystem("dir", base);

        assertTrue(sub.exists("file.txt"));
        Blob content = sub.read("file.txt");
        assertEquals("hello", content.str());
    }

    @Test
    void fileNotFound() {
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        SubFileSystem sub = new SubFileSystem("dir", base);

        assertFalse(sub.exists("file.txt"));
    }

    @Test
    void listDirectory() {
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("shaders/a.vert", Blob.fromString("a"));
        base.write("shaders/b.frag", Blob.fromString("b"));

        SubFileSystem sub = new SubFileSystem("shaders", base);

        List<DirectoryEntry> entries = sub.ls("");
        assertEquals(2, entries.size());
    }

    @Test
    void nestedDirectory() {
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("shaders/include/common.vert", Blob.fromString("common"));

        SubFileSystem sub = new SubFileSystem("shaders", base);

        assertTrue(sub.exists("include/common.vert"));
        Blob content = sub.read("include/common.vert");
        assertEquals("common", content.str());
    }

    @Test
    void displayPath() {
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("shaders/test.vert", Blob.fromString("test"));

        SubFileSystem sub = new SubFileSystem("shaders", base);

        String path = sub.displayPath("test.vert");
        assertTrue(path.contains("shaders"), path);
        assertTrue(path.contains("test.vert"), path);
    }

    @Test
    void cannotEscapeWithDotDot() {
        // Files outside the base path can't be reached, because ".." stops at the sub file system's root.
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("secret.txt", Blob.fromString("secret"));
        base.write("shaders/test.vert", Blob.fromString("test"));

        SubFileSystem sub = new SubFileSystem("shaders", base);

        assertFalse(sub.exists("../secret.txt"));
        assertThrows(RuntimeException.class, () -> sub.read("../secret.txt"));
        assertThrows(RuntimeException.class, () -> sub.openForReading("../secret.txt"));
        assertEquals("test", sub.read("../test.vert").str()); // The one in the sub directory.
    }

    @Test
    void rootWhenBasePathDoesntExist() {
        // Root of a FileSystem always exists, even if the base path doesn't exist on the underlying file system.
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        SubFileSystem sub = new SubFileSystem("this_dir_doesnt_exist", base);

        assertTrue(sub.exists(""));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), sub.stat(""));
        assertTrue(sub.ls("").isEmpty());

        // But it's a directory, so we can't read or write it as a file.
        assertThrows(RuntimeException.class, () -> sub.read(""));
        assertThrows(RuntimeException.class, () -> sub.write("", new Blob()));

        // And ls of a non-root path that doesn't exist still throws.
        assertThrows(RuntimeException.class, () -> sub.ls("subdir"));
    }

    @Test
    void rootWhenBasePathIsFile() {
        // Same deal when the base path points to a file.
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("1.txt", Blob.fromString("lol"));

        SubFileSystem sub = new SubFileSystem("1.txt", base);

        assertTrue(sub.exists(""));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), sub.stat(""));
        assertTrue(sub.ls("").isEmpty());

        assertThrows(RuntimeException.class, () -> sub.read(""));
        assertThrows(RuntimeException.class, () -> sub.write("", new Blob()));
    }

    @Test
    void rootWhenBasePathIsEmpty() {
        // An empty base path just means "the whole base file system".
        MemoryFileSystem base = new MemoryFileSystem("memfs");
        base.write("1.txt", Blob.fromString("lol"));

        SubFileSystem sub = new SubFileSystem("", base);

        assertTrue(sub.exists(""));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), sub.stat(""));
        assertEquals(1, sub.ls("").size());
        assertEquals("lol", sub.read("1.txt").str());
    }
}
