package org.jenroth.library.filesystem.embedded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class EmbeddedFileSystemTest {
    private static final String TEST_FILE = "Tests/EmbeddedFileSystem_ut.cpp";

    private static EmbeddedFileSystem testrc() {
        return new EmbeddedFileSystem("testrc", "testrc");
    }

    private static void assertThrowsMessage(Executable call, String message) {
        FileSystemException e = assertThrows(FileSystemException.class, call);
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }

    @Test
    void StatExists() {
        EmbeddedFileSystem fs = testrc();

        assertTrue(fs.exists("Tests"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("Tests"));

        assertTrue(fs.exists(TEST_FILE));
        assertEquals(FileType.FILE_REGULAR, fs.stat(TEST_FILE).type());

        assertFalse(fs.exists("DoesntExist"));
        assertEquals(new FileStat(FileType.FILE_INVALID, 0), fs.stat("DoesntExist"));
    }

    @Test
    void Ls() {
        EmbeddedFileSystem fs = testrc();

        assertEquals(List.of(new DirectoryEntry("Tests", FileType.FILE_DIRECTORY)), fs.ls(""));
        assertEquals(List.of(new DirectoryEntry("EmbeddedFileSystem_ut.cpp", FileType.FILE_REGULAR)), fs.ls("Tests"));

        assertThrowsMessage(() -> fs.ls("DoesntExist"), "doesn't exist");
        assertThrowsMessage(() -> fs.ls(TEST_FILE), "is not a directory");
    }

    @Test
    void Read() {
        EmbeddedFileSystem fs = testrc();

        String needle = "123456789012345678901234567890";

        Blob data = fs.read(TEST_FILE);
        assertTrue(data.str().contains(needle));

        try (InputStream input = fs.openForReading(TEST_FILE)) {
            assertTrue(input.readAllString().contains(needle));
        }

        assertThrowsMessage(() -> fs.read("DoesntExist"), "doesn't exist");
        assertThrowsMessage(() -> fs.openForReading("DoesntExist"), "doesn't exist");
        assertThrowsMessage(() -> fs.read("Tests"), "is a directory");
        assertThrowsMessage(() -> fs.openForReading("Tests"), "is a directory");
    }

    @Test
    void DisplayPath() {
        EmbeddedFileSystem fs = testrc();

        Blob data = fs.read(TEST_FILE);
        assertEquals("testrc://" + TEST_FILE, data.displayPath());

        try (InputStream input = fs.openForReading(TEST_FILE)) {
            assertEquals("testrc://" + TEST_FILE, input.displayPath());
        }
    }
}
