package org.jenroth.library.filesystem.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.jenroth.library.filesystem.FileSystemException;
import org.jenroth.library.filesystem.dump.FileSystemDump;
import org.jenroth.library.filesystem.dump.FileSystemDumpEntry;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class MemoryFileSystemTest {
    @Test
    void emptyRoot() {
        // Make sure accessing root works as expected.
        MemoryFileSystem fs = new MemoryFileSystem("");
        assertTrue(fs.ls("").isEmpty());
        assertTrue(fs.exists(""));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat(""));

        assertThrows(RuntimeException.class, () -> fs.read(""));
        assertThrows(RuntimeException.class, () -> fs.write("", new Blob()));
        assertThrows(RuntimeException.class, () -> fs.openForReading(""));
        assertThrows(RuntimeException.class, () -> fs.openForWriting(""));
        assertThrows(RuntimeException.class, () -> fs.remove(""));

        fs.write("a/b.bin", new Blob());
    }

    @Test
    void ls() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a/b", new Blob());
        fs.write("a/c/d", new Blob());

        assertEquals(List.of(
                new FileSystemDumpEntry("", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/b", FileType.FILE_REGULAR),
                new FileSystemDumpEntry("a/c", FileType.FILE_DIRECTORY),
                new FileSystemDumpEntry("a/c/d", FileType.FILE_REGULAR)
        ), FileSystemDump.dumpFileSystem(fs));

        assertThrows(RuntimeException.class, () -> fs.ls("a/b"));
        assertThrows(RuntimeException.class, () -> fs.ls("a/c/d"));
    }

    @Test
    void readWrite() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a", new Blob());
        assertEquals(0, fs.read("a").size());

        assertThrows(RuntimeException.class, () -> fs.write("a/b", new Blob()));

        fs.write("b", Blob.fromString("123"));
        assertEquals("123", fs.read("b").str());
    }

    @Test
    void readDir() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a/b/c", new Blob());
        assertThrows(RuntimeException.class, () -> fs.read("a"));
        assertThrows(RuntimeException.class, () -> fs.read("a/b"));
    }

    @Test
    void existsStat() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a/b/c", Blob.fromString("123"));
        assertTrue(fs.exists("a"));
        assertTrue(fs.exists("a/b"));
        assertTrue(fs.exists("a/b/c"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a/b"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 3), fs.stat("a/b/c"));
    }

    @Test
    void streaming() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        assertThrows(RuntimeException.class, () -> fs.openForReading("a"));

        OutputStream output0 = fs.openForWriting("a");
        assertTrue(fs.exists("a"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a"));
        assertThrows(RuntimeException.class, () -> fs.read("a"));
        assertThrows(RuntimeException.class, () -> fs.write("a", new Blob()));
        assertThrows(RuntimeException.class, () -> fs.openForReading("a"));
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a"));

        output0.write("123");
        output0.close();
        assertTrue(fs.exists("a"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 3), fs.stat("a"));
        assertEquals("123", fs.read("a").str());

        InputStream input0 = fs.openForReading("a");
        InputStream input1 = fs.openForReading("a");
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a"));
        assertThrows(RuntimeException.class, () -> fs.write("a", new Blob()));
        assertEquals("123", fs.read("a").str()); // read() works even when readers are active.

        assertEquals("123", input0.readAllString());
        assertEquals("123", input1.readAllString());
        // Still can't open for writing even when all read streams are at end.
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a"));
        assertThrows(RuntimeException.class, () -> fs.write("a", new Blob()));

        input0.close();
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a")); // One reader still active, can't write.
        assertThrows(RuntimeException.class, () -> fs.write("a", new Blob()));

        input1.close();
        fs.write("a", new Blob());
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a"));
    }

    @Test
    void readBlobBlocksWriting() {
        // A Blob returned by read() keeps the content it had, and doesn't block writing.
        MemoryFileSystem fs = new MemoryFileSystem("");
        fs.write("a", Blob.fromString("123"));

        Blob blob0 = fs.read("a");
        assertEquals("123", blob0.str());
        Blob blob1 = Blob.share(blob0);
        Blob blob2 = blob0.subBlob(0, 1);

        fs.write("a", Blob.fromString("456"));
        assertEquals("456", fs.read("a").str());
        try (OutputStream output = fs.openForWriting("a")) {
            output.write("789");
        }
        assertEquals("789", fs.read("a").str());

        assertEquals("123", blob0.str());
        assertEquals("123", blob1.str());
        assertEquals("1", blob2.str());
    }

    @Test
    void remove() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a", Blob.fromString("123"));
        fs.write("b", Blob.fromString("456"));
        InputStream input = fs.openForReading("a");
        Blob blob = fs.read("b");

        assertTrue(fs.remove("a"));
        assertTrue(fs.remove("b"));
        assertFalse(fs.exists("a"));
        assertFalse(fs.exists("b"));
        assertEquals(0, fs.ls("").size());

        assertEquals("123", input.readAllString()); // Input stream still readable, even though the file was removed.
        input.close();
        assertEquals("456", blob.str()); // Blob from read() still readable, even though the file was removed.
    }

    @Test
    void lifetime() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        fs.write("a", Blob.fromString("123"));
        InputStream input = fs.openForReading("a");
        OutputStream output = fs.openForWriting("b");
        try (OutputStream output2 = fs.openForWriting("c")) {
            fs.clear();
            assertEquals("123", input.readAllString()); // Input stream still readable, even though the FS was cleared.
            input.close();

            // Output stream still writeable & closeable.
            output.write("123");
            output.close();

            // Closing with try-with-resources also works.
            output2.write("456");
        }
    }

    @Test
    void destructorFlushesData() {
        MemoryFileSystem fs = new MemoryFileSystem("");

        try (OutputStream output = fs.openForWriting("a")) {
            output.write("123");
            // No explicit close(), try-with-resources should flush the data.
        }

        assertEquals("123", fs.read("a").str());
    }

    @Test
    void flushUpdatesSize() {
        // Opening an entry for writing should truncate it, a flush should update its size, and closing should give it
        // its content.
        MemoryFileSystem fs = new MemoryFileSystem("");
        fs.write("a", Blob.fromString("abcde"));

        OutputStream output = fs.openForWriting("a");
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a"));
        output.write("123");
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a"));
        output.flush();
        assertEquals(new FileStat(FileType.FILE_REGULAR, 3), fs.stat("a"));

        output.close();
        assertEquals("123", fs.read("a").str());
    }

    @Test
    void overwrite() {
        MemoryFileSystem fs = new MemoryFileSystem("");
        fs.write("a", Blob.fromString("a"));

        OutputStream output = fs.openForWriting("a");
        output.write("A");
        output.close();

        assertEquals("A", fs.read("a").str());
    }

    @Test
    void displayPathInvalidUtf8() {
        // displayPath guarantees a string without unpaired surrogates, and file names can contain them.
        MemoryFileSystem fs = new MemoryFileSystem("mem");

        String display = fs.displayPath("lol\uD800kek");
        assertTrue(display.startsWith("mem://lol"), display);
        assertTrue(display.endsWith("kek"), display);
        assertTrue(display.indexOf('\uFFFD') >= 0, display);
        assertEquals(-1, display.indexOf('\uD800'), display);
    }

    @Test
    void displayPath() {
        MemoryFileSystem fs = new MemoryFileSystem("mem");
        fs.write("a", Blob.fromString("a"));

        assertEquals("mem://a", fs.read("a").displayPath());

        InputStream input = fs.openForReading("a");
        assertEquals("mem://a", input.displayPath());
        input.close();

        OutputStream output = fs.openForWriting("b");
        assertEquals("mem://b", output.displayPath());
        output.close();

        // Also check that writing through a streaming interfaces preserves display path.
        assertEquals("mem://b", fs.read("b").displayPath());
    }

    @Test
    void exceptionMessage() {
        MemoryFileSystem fs = new MemoryFileSystem("mem");

        assertThrowsMessage(() -> fs.read("a"), "mem://a");
        assertThrowsMessage(() -> fs.openForReading("a"), "mem://a");
        assertThrowsMessage(() -> fs.ls("a"), "mem://a");
    }

    private static void assertThrowsMessage(Executable call, String message) {
        FileSystemException e = assertThrows(FileSystemException.class, call);
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }
}
