package org.jenroth.library.filesystem.nativefs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.ScopedTestFile;
import org.jenroth.library.filesystem.ScopedTestFolder;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

@SuppressWarnings("try") // Scoped test files only need to exist while the block runs.
class NativeFileSystemTest {
    @Test
    void LsRoot() {
        // Make sure passing empty paths works as intended.
        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs1 = new NativeFileSystem(Fs.cwd());
            List<DirectoryEntry> entries = fs1.ls("");
            assertTrue(entries.stream().anyMatch(entry -> entry.name().equals("1.txt")), entries.toString());

            NativeFileSystem fs2 = new NativeFileSystem("this_dir_doesnt_exist"); // Non-existent dir.
            assertTrue(fs2.ls("").isEmpty());

            NativeFileSystem fs3 = new NativeFileSystem("1.txt"); // Not-a-dir.
            assertTrue(fs3.ls("").isEmpty());
        }
    }

    @Test
    void LsFile() {
        // Make sure ls() throws when called on a file.
        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs = new NativeFileSystem(Fs.cwd());
            FileSystemException e = assertThrows(FileSystemException.class, () -> fs.ls("1.txt"));
            assertTrue(e.getMessage().contains("is not a directory"), e.getMessage());
        }
    }

    @Test
    void LsNonExistent() {
        // Make sure ls() throws when called on a folder that doesn't exist.
        NativeFileSystem fs = new NativeFileSystem(Fs.cwd());
        FileSystemException e = assertThrows(FileSystemException.class, () -> fs.ls("this_dir_doesnt_exist"));
        assertTrue(e.getMessage().contains("doesn't exist"), e.getMessage());
    }

    @Test
    void ExistsRoot() {
        // Make sure exists("") works as intented.
        NativeFileSystem fs1 = new NativeFileSystem(Fs.cwd());
        assertTrue(fs1.exists(""));

        NativeFileSystem fs2 = new NativeFileSystem("this_dir_doesnt_exist");
        assertTrue(fs2.exists(""));

        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs3 = new NativeFileSystem("1.txt");
            assertTrue(fs3.exists(""));
        }
    }

    @Test
    void StatRoot() {
        // Make sure stat("") works as intented.
        NativeFileSystem fs1 = new NativeFileSystem(Fs.cwd());
        assertEquals(FileType.FILE_DIRECTORY, fs1.stat("").type());

        NativeFileSystem fs2 = new NativeFileSystem("this_dir_doesnt_exist"); // Non-existent dir.
        assertEquals(FileType.FILE_DIRECTORY, fs2.stat("").type());

        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs3 = new NativeFileSystem("1.txt"); // Not-a-dir.
            assertEquals(FileType.FILE_DIRECTORY, fs3.stat("").type());
        }
    }

    @Test
    void ReadRootAsFile() {
        // Root is always assumed to be a dir, we can't read it as a file even if it IS a file.
        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs = new NativeFileSystem("1.txt");
            assertThrows(RuntimeException.class, () -> fs.read(""));
        }
    }

    @Test
    void WriteRootAsFile() {
        // Root is always assumed to be a dir, we can't write it as a file if it doesn't exist.
        NativeFileSystem fs = new NativeFileSystem("1.txt");
        assertThrows(RuntimeException.class, () -> fs.write("", new Blob()));
    }

    @Test
    void WriteCreatesDirs() {
        // Writing creates the missing directories, the root included.
        try (ScopedTestFolder dir = new ScopedTestFolder("tmp_dfs_dir")) {
            NativeFileSystem fs = new NativeFileSystem("tmp_dfs_dir/root");

            fs.write("1.txt", Blob.fromString("a"));
            try (OutputStream output = fs.openForWriting("a/b/2.txt")) {
                output.write("bc");
            }
            assertEquals("a", fs.read("1.txt").str());
            assertEquals("bc", fs.read("a/b/2.txt").str());
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void LsHidesBackslashNames() {
        // A backslash is an ordinary character in a POSIX file name, but a separator in a FileSystem path.
        try (ScopedTestFolder dir = new ScopedTestFolder("tmp_dfs_backslash");
             ScopedTestFile tmp = new ScopedTestFile("tmp_dfs_backslash/a\\b.txt", "")) {
            NativeFileSystem fs = new NativeFileSystem("tmp_dfs_backslash");
            assertTrue(fs.ls("").isEmpty());
        }
    }

    @Test
    void DisplayPathSymmetry() {
        try (ScopedTestFile tmp = new ScopedTestFile("1.txt", "")) {
            NativeFileSystem fs = new NativeFileSystem(Fs.cwd());
            Blob blob = fs.read("1.txt");
            try (InputStream stream = fs.openForReading("1.txt")) {
                // On Windows the OS spells the cwd with backslashes, and joins add "/".
                assertEquals(Fs.cwd().resolve("1.txt").normalized(), OePath.of(blob.displayPath()).normalized());
                assertEquals(blob.displayPath(), stream.displayPath());
            }
        }
    }

    @Test
    void DotDotStaysInside() {
        // ".." stops at the root, so "../1.txt" and "../2.txt" are read and written inside "a", not next to it.
        try (ScopedTestFolder tmp = new ScopedTestFolder("tmp_dfs_dotdot");
             ScopedTestFolder tmp2 = new ScopedTestFolder("tmp_dfs_dotdot/a");
             ScopedTestFile tmp3 = new ScopedTestFile("tmp_dfs_dotdot/1.txt", "outer");
             ScopedTestFile tmp4 = new ScopedTestFile("tmp_dfs_dotdot/a/1.txt", "inner")) {
            NativeFileSystem fs = new NativeFileSystem("tmp_dfs_dotdot/a");

            assertEquals("inner", fs.read("../1.txt").str());

            fs.write("../2.txt", Blob.fromString("kek"));
            assertTrue(Fs.exists(OePath.of("tmp_dfs_dotdot/a/2.txt")));
            assertFalse(Fs.exists(OePath.of("tmp_dfs_dotdot/2.txt")));
        }
    }

    @Test
    void DisplayPathOfRoot() {
        // The root displays as the root directory itself, with no trailing separator.
        NativeFileSystem fs = new NativeFileSystem(Fs.cwd());

        assertEquals(fs.displayPath("1.txt"), fs.displayPath("") + "/1.txt");
    }
}
