package org.jenroth.library.filesystem.merging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.dump.FileSystemDump;
import org.jenroth.library.filesystem.dump.FileSystemDumpEntry;
import org.jenroth.library.filesystem.dump.FileSystemDumpFlag;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class MergingFileSystemTest {
    @Test
    void Empty() {
        MergingFileSystem fs = new MergingFileSystem(List.of());

        assertTrue(fs.exists(""));
        assertFalse(fs.exists("a"));
        assertEquals(List.of(), fs.ls(""));

        assertEquals(new FileStat(FileType.FILE_INVALID, 0), fs.stat("a"));
        assertThrows(RuntimeException.class, () -> fs.read("a"));
        assertThrows(RuntimeException.class, () -> fs.openForReading("a"));
        assertThrows(RuntimeException.class, () -> fs.write("a", Blob.fromString("123")));
    }

    @Test
    void SimpleMerge() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/b", Blob.fromString("B"));

        MemoryFileSystem fs1 = new MemoryFileSystem("");
        fs1.write("a/c/d", Blob.fromString("D"));

        MergingFileSystem fs = new MergingFileSystem(List.of(fs0, fs1));

        assertEquals(List.of(
                new FileSystemDumpEntry("", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/b", FileType.FILE_REGULAR, "B"),
                new FileSystemDumpEntry("a/c", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/c/d", FileType.FILE_REGULAR, "D")
        ), FileSystemDump.dumpFileSystem(fs, Flags.of(FileSystemDumpFlag.FILE_SYSTEM_DUMP_WITH_CONTENTS)));
    }

    @Test
    void ShrodingerMaxxxing() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/b/c", Blob.fromString("C"));

        MemoryFileSystem fs1 = new MemoryFileSystem("");
        fs1.write("a/b", Blob.fromString("B"));

        MemoryFileSystem fs2 = new MemoryFileSystem("");
        fs2.write("a/c/d", Blob.fromString("D"));

        MergingFileSystem fs = new MergingFileSystem(List.of(fs0, fs1, fs2));

        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a/c"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 1), fs.stat("a/b"));
        assertTrue(fs.exists("a/b"));
        assertEquals("B", fs.read("a/b").str());
        try (InputStream input = fs.openForReading("a/b")) {
            assertEquals("B", input.readAllString());
        }

        // Implementation sorts, so it's OK to not re-sort here.
        assertEquals(List.of(
                new DirectoryEntry("b", FileType.FILE_REGULAR),
                new DirectoryEntry("b", FileType.FILE_DIRECTORY),
                new DirectoryEntry("c", FileType.FILE_DIRECTORY)
        ), fs.ls("a"));

        assertEquals(List.of(
                new FileSystemDumpEntry("", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/b", FileType.FILE_REGULAR, "B"),
                new FileSystemDumpEntry("a/b", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/b/c", FileType.FILE_REGULAR, "C"),
                new FileSystemDumpEntry("a/c", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/c/d", FileType.FILE_REGULAR, "D")
        ), FileSystemDump.dumpFileSystem(fs, Flags.of(FileSystemDumpFlag.FILE_SYSTEM_DUMP_WITH_CONTENTS)));
    }

    @Test
    void DisplayPathForExistingDir() {
        MemoryFileSystem fs0 = new MemoryFileSystem("fs0");
        MemoryFileSystem fs1 = new MemoryFileSystem("fs1");
        fs1.write("a/b", Blob.fromString("B"));

        MergingFileSystem fs = new MergingFileSystem(List.of(fs0, fs1));

        assertEquals("fs1://a", fs.displayPath("a"));
        assertEquals("fs1://a/b", fs.displayPath("a/b"));
    }
}
