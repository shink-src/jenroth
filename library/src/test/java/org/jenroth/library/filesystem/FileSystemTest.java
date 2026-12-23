package org.jenroth.library.filesystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.sub.SubFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

class FileSystemTest {
    private static void expectNotAccessible(Executable call, String path) {
        FileSystemException e = assertThrows(FileSystemException.class, call, path);
        assertTrue(e.getMessage().contains("not accessible"), path);
    }

    @Test
    void publicApiNormalizes() {
        // The overloads taking a path normalize it, so the spellings in each loop name one file.
        MemoryFileSystem fs = new MemoryFileSystem("ram");
        fs.write("foo/bar", Blob.fromString("lol"));

        for (String path : List.of("foo/bar", "foo//bar//", "foo\\bar", "./foo/./bar", "foo/../foo/bar", "a/../foo/bar",
                                   "../foo/bar")) {
            assertTrue(fs.exists(path), path);
            assertEquals(new FileStat(FileType.FILE_REGULAR, 3), fs.stat(path), path);
            assertEquals("lol", fs.read(path).str(), path);
            try (InputStream input = fs.openForReading(path)) {
                assertEquals("lol", input.readAllString(), path);
            }
            assertEquals(fs.displayPath("foo/bar"), fs.displayPath(OePath.of(path)), path);
        }

        for (String path : List.of("w/x", "w\\x", "./w/./x", "w/../w/x")) {
            fs.write(path, Blob.fromString(path));
            assertEquals(path, fs.read("w/x").str(), path);
            try (OutputStream output = fs.openForWriting(path)) {
                output.write("kek");
            }
            assertEquals("kek", fs.read("w/x").str(), path);
            assertTrue(fs.remove(path), path);
            assertFalse(fs.exists("w/x"), path);
        }

        List<DirectoryEntry> entries = new ArrayList<>();
        fs.ls("./foo/.", entries);
        assertEquals(List.of(new DirectoryEntry("bar", FileType.FILE_REGULAR)), entries);
        assertEquals(entries, fs.ls("foo/../foo/"));
    }

    @Test
    void inaccessiblePathsAreRefused() {
        // Every method but displayPath refuses a path with a root, or on Windows one with a segment starting with a
        // drive.
        MemoryFileSystem fs = new MemoryFileSystem("ram");
        fs.write("foo", Blob.fromString("lol"));

        List<String> paths = new ArrayList<>(List.of("/", "/foo"));
        if (OePath.IS_WINDOWS)
            paths.addAll(List.of("C:/foo", "a/c:foo"));

        for (String path : paths) {
            assertFalse(fs.exists(path), path);
            assertEquals(FileStat.INVALID, fs.stat(path), path);
            expectNotAccessible(() -> fs.read(path), path);
            expectNotAccessible(() -> fs.write(path, new Blob()), path);
            expectNotAccessible(() -> fs.ls(path), path);
            expectNotAccessible(() -> fs.remove(path), path);
            expectNotAccessible(() -> fs.openForReading(path), path);
            expectNotAccessible(() -> fs.openForWriting(path), path);
            assertEquals(path, fs.displayPath(path));
        }
    }

    @Test
    void errorAboutRootNamesRoot() {
        // An error about the root names it the way displayPath does.
        MemoryFileSystem fs = new MemoryFileSystem("ram");
        SubFileSystem sub = new SubFileSystem("a", fs);

        FileSystemException e = assertThrows(FileSystemException.class, () -> sub.read(""));
        assertTrue(e.getMessage().contains(sub.displayPath("")), e.getMessage());
    }

    @Test
    void displayPathOfInaccessiblePath() {
        // An inaccessible path displays as itself in normal form.
        MemoryFileSystem fs = new MemoryFileSystem("ram");
        SubFileSystem sub = new SubFileSystem("a", fs);

        assertEquals("/x", sub.displayPath("/x"));
        assertEquals("/x", sub.displayPath("/a/../x"));
    }

    @Test
    void errorAboutInaccessiblePathNamesRoot() {
        // An error about an inaccessible path shows the path itself and the file system it isn't accessible in.
        MemoryFileSystem fs = new MemoryFileSystem("ram");
        SubFileSystem sub = new SubFileSystem("a", fs);

        FileSystemException e = assertThrows(FileSystemException.class, () -> sub.read("/x"));
        assertTrue(e.getMessage().contains("'/x'"), e.getMessage());
        assertTrue(e.getMessage().contains("'ram://a'"), e.getMessage());
    }
}
