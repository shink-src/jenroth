package org.jenroth.utility.streams;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.utility.streams.InPlaceTests.alphabetTestData;
import static org.jenroth.utility.streams.InPlaceTests.testInPlaceMixed;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

class FileInputStreamTest {
    @TempDir
    Path tempDir;

    private OePath tmp(String name) {
        return OePath.fromNio(tempDir).resolve(name);
    }

    private static void write(OePath path, String data) {
        try (FileOutputStream out = new FileOutputStream(path)) {
            out.write(data);
        }
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String str(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void assertThrowsMessage(Runnable runnable, String message) {
        OeException e = assertThrows(OeException.class, runnable::run);
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }

    @Test
    void Skip() {
        OePath tmpfile = tmp("tmp_test.txt");
        write(tmpfile, "a".repeat(3000));

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(50, in.skip(50));
            assertEquals(2000, in.skip(2000));

            byte[] buf = new byte[1024];
            int bytes = in.read(buf, 0, 1024);
            assertEquals(950, bytes);
            assertEquals("a".repeat(950), str(Arrays.copyOf(buf, 950)));
        }
    }

    @Test
    void ExceptionMessages() {
        String fileName = "afjhrbluxnkskghelxrigjmgdhckeog.txt";

        assertFalse(Fs.exists(OePath.of(fileName)));
        assertThrowsMessage(() -> new FileInputStream(fileName), fileName);
    }

    @Test
    void ReadUntil() {
        OePath tmpfile = tmp("tmp_readuntil_test.txt");
        write(tmpfile, "hello\0world\0!");

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals("hello", str(in.readUntil((byte) 0)));
            assertEquals("world", str(in.readUntil((byte) 0)));
            assertEquals("!", in.readAllString());
        }
    }

    @Test
    void ReadUntilLargeData() {
        OePath tmpfile = tmp("tmp_readuntil_large_test.txt");

        String first = "a".repeat(10000);
        String second = "b".repeat(5000);

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write(first);
        out.write(new byte[] {0});
        out.write(second);
        out.close();

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(first, str(in.readUntil((byte) 0)));
            assertEquals(second, in.readAllString());
        }
    }

    @Test
    void ReadSmallChunks() {
        OePath tmpfile = tmp("tmp_readchunks_test.txt");

        String data = alphabetTestData(20000);

        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            byte[] buf = new byte[100];
            while (true) {
                int bytes = in.read(buf);
                if (bytes == 0)
                    break;
                result.write(buf, 0, bytes);
            }
            assertEquals(data, str(result.toByteArray()));
        }
    }

    @Test
    void ReadAllLargeFile() {
        OePath tmpfile = tmp("tmp_readall_large_test.txt");

        String data = "z".repeat(50000);
        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(data, in.readAllString());
        }
    }

    @Test
    void SkipAndRead() {
        OePath tmpfile = tmp("tmp_skipread_test.txt");

        String data = alphabetTestData(20000);

        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(50, in.skip(50));
            assertEquals(15000, in.skip(15000));

            String remaining = in.readAllString();
            assertEquals(data.substring(15050), remaining);
        }
    }

    @Test
    void LargeSkip() {
        OePath tmpfile = tmp("tmp_largeskip_test.txt");

        String data = alphabetTestData(2000);

        write(tmpfile, data);

        // Use a small buffer, so that skip(200) is larger than it.
        try (FileInputStream in = new FileInputStream(tmpfile, 128)) {
            // Small skip: goes through the buffer.
            assertEquals(50, in.skip(50));
            assertEquals(200, in.skip(200));

            String remaining = in.readAllString();
            assertEquals(data.substring(250), remaining);
        }
    }

    @Test
    void LargeSkipPastEnd() {
        OePath tmpfile = tmp("tmp_largeskip_end_test.txt");

        write(tmpfile, "hello");

        try (FileInputStream in = new FileInputStream(tmpfile, 4)) {
            // Skip more than the file contains.
            assertEquals(5, in.skip(1000));
            assertEquals("", in.readAllString());
        }
    }

    @Test
    void LargeSkipAfterFileGrows() {
        // A large skip should also go over what was written into the file after the stream was opened.
        OePath tmpfile = tmp("tmp_largeskip_grows_test.txt");
        String data = alphabetTestData(100);
        write(tmpfile, data.substring(0, 10));

        try (FileInputStream in = new FileInputStream(tmpfile, 4)) {
            write(tmpfile, data);
            assertEquals(50, in.skip(50));
            assertEquals(20, in.skip(20));
            assertEquals(70, in.position());
            assertEquals(data.substring(70), in.readAllString());
        }
    }

    @Test
    void LargeSkipAfterFileShrinks() {
        // A large skip should stop at the end of a file that was truncated after the stream was opened.
        OePath tmpfile = tmp("tmp_largeskip_shrinks_test.txt");
        String data = alphabetTestData(100);
        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile, 4)) {
            write(tmpfile, data.substring(0, 10));
            assertEquals(10, in.skip(50));
            assertEquals(10, in.position());
            assertEquals("", in.readAllString());
        }
    }

    @Test
    void OpenDirectory() {
        // Opening a directory should fail.
        assertThrows(OeException.class, () -> new FileInputStream(OePath.of(".")));
    }

    @Test
    void DevNull() {
        // The null device should open as an unsized stream that reads as empty.
        try (FileInputStream in = new FileInputStream(OePath.of(OePath.IS_WINDOWS ? "NUL" : "/dev/null"), 64)) {
            assertEquals(-1, in.size());
            assertEquals(0, in.skip(1000));
            assertEquals("", in.readAllString());
            assertEquals(0, in.position());
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void DevZero() {
        // /dev/zero should open as an unsized stream, and a large skip should read through it.
        try (FileInputStream in = new FileInputStream(OePath.of("/dev/zero"), 64)) {
            assertEquals(-1, in.size());
            assertEquals(5000, in.skip(5000));
            assertEquals(5000, in.position());
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void Pipe() throws IOException, InterruptedException {
        // A pipe should open as an unsized stream that reads up to where the writer closed it.
        Path fifo = tempDir.resolve("fifo");
        assertEquals(0, new ProcessBuilder("mkfifo", fifo.toString()).start().waitFor());

        // Opening either end of a FIFO blocks until the other end is opened too.
        Thread writer = new Thread(() -> {
            try {
                Files.write(fifo, bytes("hello"));
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        });
        writer.start();

        try (FileInputStream in = new FileInputStream(OePath.fromNio(fifo))) {
            assertEquals(-1, in.size());
            assertEquals("hello", in.readAllString());
        }
        writer.join();
    }

    @Test
    @EnabledOnOs(OS.LINUX)
    void ProcFile() {
        // /proc/self/status should open as an unsized stream, as it reports a size of 0 whatever it holds.
        try (FileInputStream in = new FileInputStream("/proc/self/status")) {
            assertEquals(-1, in.size());
            assertTrue(in.readAllString().startsWith("Name:"));
        }
    }

    @Test
    void CloseIdempotent() {
        OePath tmpfile = tmp("tmp_closeidem_test.txt");

        write(tmpfile, "hello");

        FileInputStream in = new FileInputStream(tmpfile);
        in.close();
        assertFalse(in.isOpen());
        assertDoesNotThrow(in::close); // Double close is fine.
        assertFalse(in.isOpen());
    }

    @Test
    void ReopenAfterClose() {
        OePath tmpfile1 = tmp("tmp_reopen1_test.txt");
        OePath tmpfile2 = tmp("tmp_reopen2_test.txt");

        write(tmpfile1, "first");
        write(tmpfile2, "second");

        FileInputStream in = new FileInputStream(tmpfile1);
        assertEquals("first", in.readAllString());
        in.close();

        in.open(tmpfile2);
        assertTrue(in.isOpen());
        assertEquals("second", in.readAllString());
        in.close();
    }

    @Test
    void ReopenWhileOpen() {
        // Reopening an open stream with a bigger buffer size should work.
        OePath tmpfile = tmp("tmp_reopen_bigger_buffer_test.txt");
        String data = "x".repeat(100000);
        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile, 4)) {
            in.skipOrFail(1); // Small skip, so that the stream gets a buffer.
            in.open(tmpfile, 1024 * 1024);
            assertEquals(data, in.readAllString());
        }
    }

    @Test
    void FailedReopen() {
        // A reopen that fails should leave the stream closed.
        OePath tmpfile = tmp("tmp_failed_reopen_test.txt");
        write(tmpfile, "x");

        FileInputStream in = new FileInputStream(tmpfile);
        assertThrowsMessage(() -> in.open(tmp("no_such_dir/tmp_failed_reopen_test.txt")), "no_such_dir");
        assertFalse(in.isOpen());
    }

    @Test
    void ReadUntilMultiRefill() {
        OePath tmpfile = tmp("tmp_readuntil_multirefill_test.txt");

        // 500 bytes of 'a', then a '\0' delimiter, then 200 bytes of 'b'.
        // With a 64-byte buffer, readUntil needs ~8 refills to find the delimiter.
        String first = "a".repeat(500);
        String second = "b".repeat(200);

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write(first);
        out.write(new byte[] {0});
        out.write(second);
        out.close();

        try (FileInputStream in = new FileInputStream(tmpfile, 64)) {
            assertEquals(first, str(in.readUntil((byte) 0)));
            assertEquals(second, in.readAllString());
        }
    }

    @Test
    void ReadUntilNotFound() {
        OePath tmpfile = tmp("tmp_readuntil_notfound_test.txt");

        // No delimiter in data, so readUntil should return everything.
        String data = "x".repeat(300);

        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile, 64)) {
            assertEquals(data, str(in.readUntil((byte) 0)));
            assertEquals("", in.readAllString());
        }
    }

    @Test
    void ReadAllEmpty() {
        OePath tmpfile = tmp("tmp_readall_empty_test.txt");

        new FileOutputStream(tmpfile).close(); // Empty file.

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals("", in.readAllString());
        }
    }

    @Test
    void ReadAllAfterFileGrows() {
        // readAll should return what was written into the file after the stream was opened, however short it was then.
        OePath tmpfile = tmp("tmp_readall_grows_test.txt");
        String data = alphabetTestData(5000);

        for (int sizeAtOpen : new int[] {0, 10, 4999}) {
            write(tmpfile, data.substring(0, sizeAtOpen));
            // Small, so that readAll reads straight into its array, not through the buffer.
            try (FileInputStream in = new FileInputStream(tmpfile, 4)) {
                write(tmpfile, data);
                assertEquals(data, in.readAllString());
            }
        }
    }

    @Test
    void ReadAllAfterReadPastSize() {
        // readAll after a read past the size the file had when it was opened should return the rest of the file.
        OePath tmpfile = tmp("tmp_readall_past_size_test.txt");
        String data = alphabetTestData(100);
        write(tmpfile, data.substring(0, 5));

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            write(tmpfile, data);
            byte[] buf = new byte[50];
            assertEquals(50, in.read(buf));
            assertEquals(data.substring(50), in.readAllString());
        }
    }

    @Test
    void ReadAllAfterFileShrinks() {
        // readAll should return only what's left of a file that was truncated after the stream was opened.
        OePath tmpfile = tmp("tmp_readall_shrinks_test.txt");
        String data = alphabetTestData(100);
        write(tmpfile, data);

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            write(tmpfile, data.substring(0, 10));
            byte[] result = in.readAll();
            assertEquals(10, result.length);
            assertArrayEquals(bytes(data.substring(0, 10)), result);
        }
    }

    @Test
    void SizeMatchesFileSize() {
        OePath tmpfile = tmp("tmp_size_test.txt");

        write(tmpfile, "hello world!");

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(12, in.size());
        }
    }

    @Test
    void EmptyFileSize() {
        // An empty file should open with a size of 0.
        OePath tmpfile = tmp("tmp_empty_size_test.txt");
        new FileOutputStream(tmpfile).close();
        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(0, in.size());
        }
    }

    @Test
    void PositionStartsAtZero() {
        OePath tmpfile = tmp("tmp_pos_start_test.txt");

        write(tmpfile, "hello");

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals(0, in.position());
        }
    }

    @Test
    void PositionAdvancesOnRead() {
        OePath tmpfile = tmp("tmp_pos_read_test.txt");

        write(tmpfile, "hello world");

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            byte[] buf = new byte[5];
            in.readOrFail(buf);
            assertEquals(5, in.position());
        }
    }

    @Test
    void PositionAdvancesOnSkip() {
        OePath tmpfile = tmp("tmp_pos_skip_test.txt");

        String data = "x".repeat(2000);
        write(tmpfile, data);

        // Use small buffer to test skips both within and past the buffer.
        try (FileInputStream in = new FileInputStream(tmpfile, 128)) {
            in.skip(50);
            assertEquals(50, in.position());

            in.skip(200);
            assertEquals(250, in.position());

            assertEquals(data.substring(250), in.readAllString());
            assertEquals(in.size(), in.position());
        }
    }

    @Test
    void PositionAfterReadAll() {
        OePath tmpfile = tmp("tmp_pos_readall_test.txt");

        write(tmpfile, "hello");

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            assertEquals("hello", in.readAllString());
            assertEquals(5, in.position());
            assertEquals(in.size(), in.position());
        }
    }

    @Test
    void PositionResetsOnReopen() {
        OePath tmpfile1 = tmp("tmp_pos_reopen1_test.txt");
        OePath tmpfile2 = tmp("tmp_pos_reopen2_test.txt");

        write(tmpfile1, "first");
        write(tmpfile2, "second!");

        FileInputStream in = new FileInputStream(tmpfile1);
        in.skip(3);
        assertEquals(3, in.position());
        in.close();

        in.open(tmpfile2);
        assertEquals(0, in.position());
        assertEquals(7, in.size());
        in.close();
    }

    @Test
    void ReadInPlace() {
        // readInPlace should refill an empty file buffer, and hand out the whole file in order when mixed with reads.
        String data = alphabetTestData(1000);
        OePath tmpfile = tmp("tmp_readinplace_test.txt");
        write(tmpfile, data);

        try (FileInputStream input = new FileInputStream(tmpfile, 64)) {
            testInPlaceMixed(input, data);
        }
    }
}
