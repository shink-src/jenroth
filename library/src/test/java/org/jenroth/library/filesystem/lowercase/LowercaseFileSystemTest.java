package org.jenroth.library.filesystem.lowercase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.ScopedTestFolder;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.nativefs.NativeFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class LowercaseFileSystemTest {
    private static DirectoryEntry file(String name) {
        return new DirectoryEntry(name, FileType.FILE_REGULAR);
    }

    @Test
    void Empty() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);

        assertTrue(fs.ls("").isEmpty());
        assertTrue(fs.exists(""));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat(""));
    }

    @Test
    void ExistsStatUppercase() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("A.bin", new Blob());

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertFalse(fs.exists("A.bin"));
        assertEquals(FileStat.INVALID, fs.stat("A.bin"));
    }

    @Test
    @SuppressWarnings("try") // The scoped folder only needs to exist while the block runs.
    void KeepEmptyFolders() {
        try (ScopedTestFolder tmp = new ScopedTestFolder("tmp_dir")) {
            NativeFileSystem fs0 = new NativeFileSystem("tmp_dir");
            fs0.write("a/b/c.bin", new Blob());
            fs0.write("a/c/b.bin", new Blob());

            // Check that LowercaseFileSystem keeps empty folders in this case.
            LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
            assertTrue(fs.remove("a/b/c.bin"));
            assertTrue(fs.remove("a/c/b.bin"));
            assertTrue(fs0.exists("a/b"));
            assertTrue(fs0.exists("a/c"));
            assertTrue(fs.exists("a/b"));
            assertTrue(fs.exists("a/c"));

            // Same check, just for a new LowercaseFileSystem for which we didn't call remove.
            LowercaseFileSystem fss = new LowercaseFileSystem(fs0);
            assertTrue(fss.exists("a/b"));
            assertTrue(fss.exists("a/c"));
        }
    }

    @Test
    void DropEmptyFolders() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/b/c.bin", new Blob());
        fs0.write("a/c/b.bin", new Blob());

        // Check that LowercaseFileSystem drops empty folders in this case.
        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.remove("a/b/c.bin"));
        assertTrue(fs.remove("a/c/b.bin"));
        assertFalse(fs0.exists("a/b"));
        assertFalse(fs0.exists("a/c"));
        assertFalse(fs0.exists("a"));
        assertFalse(fs.exists("a/b"));
        assertFalse(fs.exists("a/c"));
        assertFalse(fs.exists("a"));
    }

    @Test
    void Conflict() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("A.bin", new Blob());
        fs0.write("a.bin", new Blob());

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.exists("a.bin"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a.bin"));
        assertEquals(List.of(file("a.bin")), fs.ls(""));

        assertThrows(RuntimeException.class, () -> fs.read("a.bin"));
        assertThrows(RuntimeException.class, () -> fs.write("a.bin", new Blob()));
        assertThrows(RuntimeException.class, () -> fs.openForReading("a.bin"));
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a.bin"));
        assertThrows(RuntimeException.class, () -> fs.remove("a.bin"));

        assertTrue(fs0.exists("A.bin"));
        assertTrue(fs0.exists("a.bin"));
    }

    @Test
    void ConflictFolders() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/1", new Blob());
        fs0.write("A/1", new Blob());

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.exists("a"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a"));
        assertFalse(fs.exists("a/1"));
        assertEquals(FileStat.INVALID, fs.stat("a/1"));
        assertEquals(List.of(file("a")), fs.ls(""));
    }

    @Test
    void Lowercase() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("A.bin", Blob.fromString("123"));
        fs0.write("a/B/C/1.bin", Blob.fromString("321"));
        fs0.write("a/C/C/1.bin", Blob.fromString("111"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertEquals("123", fs.read("a.bin").str());
        assertEquals("321", fs.read("a/b/c/1.bin").str());
        assertEquals("111", fs.read("a/c/c/1.bin").str());
    }

    @Test
    void Shenanigans() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("A/A/A.bin", Blob.fromString("123"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.exists("a/a/a.bin"));

        fs0.clear();
        assertEquals(FileStat.INVALID, fs.stat("a/a/a.bin")); // stat() should call base->stat().
        assertEquals(List.of(file("a.bin")), fs.ls("a/a"));

        // Check that we don't blow up in spectacular ways. Throwing is OK.
        assertThrows(RuntimeException.class, () -> fs.read("a/a/a.bin"));
        assertThrows(RuntimeException.class, () -> fs.openForReading("a/a/a.bin"));
    }

    @Test
    void Write() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("B/B.bin", Blob.fromString("B"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        fs.write("a/a.bin", Blob.fromString("a"));
        fs.write("b/b.bin", Blob.fromString("bbb"));

        assertTrue(fs.exists("a/a.bin"));
        assertTrue(fs.exists("b/b.bin"));
        assertEquals(List.of(file("a.bin")), fs.ls("a"));
        assertEquals(List.of(file("b.bin")), fs.ls("b"));

        assertEquals("a", fs0.read("a/a.bin").str());
        assertEquals("bbb", fs0.read("B/B.bin").str());
    }

    @Test
    void PruneRemove() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/a", new Blob());

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.remove("a/a"));

        assertFalse(fs.exists("a"));
        assertTrue(fs.ls("").isEmpty());
        assertFalse(fs0.exists("a")); // Because memory fs doesn't support empty dirs either.
    }

    @Test
    void WriteUppercase() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);

        assertThrows(RuntimeException.class, () -> fs.write("A", new Blob()));
        assertThrows(RuntimeException.class, () -> fs.openForWriting("A"));
    }

    @Test
    void RemoveRepeatedly() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("A", Blob.fromString("A"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);
        assertTrue(fs.remove("a"));
        assertFalse(fs.remove("a"));
        assertFalse(fs.remove("a"));

        assertFalse(fs.exists("a"));
        assertTrue(fs.ls("").isEmpty());
        assertFalse(fs0.exists("A"));
        assertTrue(fs0.ls("").isEmpty());
    }

    @Test
    void DisplayPath() {
        MemoryFileSystem fs0 = new MemoryFileSystem("ram");
        fs0.write("A/A", Blob.fromString("A"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);

        assertEquals("ram://A/A", fs.read("a/a").displayPath());

        InputStream input = fs.openForReading("a/a");
        assertEquals("ram://A/A", input.displayPath());
        input.close();

        OutputStream output = fs.openForWriting("a/a");
        assertEquals("ram://A/A", output.displayPath());
        output.close();

        assertEquals("ram://A/b/c", fs.displayPath("a/b/c"));
        assertEquals("ram://", fs.displayPath(""));
    }

    @Test
    void RemoveDeep() {
        MemoryFileSystem fs0 = new MemoryFileSystem("ram");
        fs0.write("A/B/0", Blob.fromString("0"));
        fs0.write("A/B/1", Blob.fromString("1"));

        LowercaseFileSystem fs = new LowercaseFileSystem(fs0);

        assertTrue(fs.remove("a/b/0"));
        assertFalse(fs.exists("a/b/0"));
        assertFalse(fs0.exists("A/B/0"));
        assertTrue(fs.exists("a/b/1"));
        assertTrue(fs0.exists("A/B/1"));
        assertEquals(List.of(file("1")), fs.ls("a/b"));
        assertEquals(List.of(file("1")), fs0.ls("A/B"));
    }

    @Test
    void DirectoryRemovedFromBase() {
        // Calls under a directory removed from the base after its parent was listed should treat the directory as
        // empty.
        MemoryFileSystem base = new MemoryFileSystem("ram");
        LowercaseFileSystem fs = new LowercaseFileSystem(base);
        Runnable removeAfterListing = () -> {
            base.write("A/b", Blob.fromString("b"));
            fs.refresh();
            assertEquals(List.of(new DirectoryEntry("a", FileType.FILE_DIRECTORY)), fs.ls(""));
            base.remove("A");
        };

        removeAfterListing.run();
        assertFalse(fs.exists("a/b"));
        removeAfterListing.run();
        assertEquals(FileStat.INVALID, fs.stat("a/b"));
        removeAfterListing.run();
        assertEquals("ram://A/b", fs.displayPath("a/b"));
        removeAfterListing.run();
        FileSystemException e = assertThrows(FileSystemException.class, () -> fs.read("a/b"));
        assertTrue(e.getMessage().contains("'ram://A/b'"), e.getMessage());
        removeAfterListing.run();
        assertTrue(fs.ls("a").isEmpty());
    }
}
