package org.jenroth.utility.streams;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.utility.streams.InPlaceTests.alphabetTestData;
import static org.jenroth.utility.streams.InPlaceTests.testInPlaceMixed;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;
import org.jenroth.utility.system.OePath;

class FileOutputStreamTest {
    @TempDir
    Path tempDir;

    private OePath tmp(String name) {
        return OePath.fromNio(tempDir).resolve(name);
    }

    private static String readAll(OePath path) {
        try (FileInputStream in = new FileInputStream(path)) {
            return in.readAllString();
        }
    }

    private static void assertThrowsMessage(Runnable runnable, String message) {
        OeException e = assertThrows(OeException.class, runnable::run);
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }

    @Test
    void Write() {
        OePath tmpfile = tmp("tmp_test.txt");
        String tmpfilecontent = "1234\n";

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write(tmpfilecontent.getBytes(StandardCharsets.UTF_8));
        out.close();

        try (FileInputStream in = new FileInputStream(tmpfile)) {
            byte[] buf = new byte[1024];
            int bytes = in.read(buf, 0, 1024);
            assertEquals(5, bytes);
            assertEquals(tmpfilecontent, new String(buf, 0, bytes, StandardCharsets.UTF_8));

            bytes = in.read(buf, 0, 1024);
            assertEquals(0, bytes);
        }
    }

    @Test
    void FlushMidStream() {
        OePath tmpfile = tmp("tmp_flush_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write("hello");
        out.flush();

        assertEquals("hello", readAll(tmpfile));

        out.write(" world");
        out.close();

        assertEquals("hello world", readAll(tmpfile));
    }

    @Test
    void LargeWriteBypassesBuffer() {
        // Use a small buffer so that a large write goes through the direct-write path in _overflow.
        OePath tmpfile = tmp("tmp_largewrite_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile, 64);
        String large = "x".repeat(1024);
        out.write(large);
        out.close();

        assertEquals(large, readAll(tmpfile));
    }

    @Test
    void MixedSmallAndLargeWrites() {
        OePath tmpfile = tmp("tmp_mixed_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile, 64);

        StringBuilder expected = new StringBuilder();

        out.write("hello");
        expected.append("hello");

        String large = "y".repeat(256);
        out.write(large);
        expected.append(large);

        out.write(" end");
        expected.append(" end");

        out.close();

        assertEquals(expected.toString(), readAll(tmpfile));
    }

    @Test
    void CloseIdempotent() {
        OePath tmpfile = tmp("tmp_closeidem_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write("hello");
        out.close();
        assertFalse(out.isOpen());
        assertDoesNotThrow(out::close); // Double close is fine.
        assertFalse(out.isOpen());
    }

    @Test
    void ReopenAfterClose() {
        OePath tmpfile = tmp("tmp_reopen_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write("first");
        out.close();

        out.open(tmpfile);
        out.write("second");
        out.close();

        assertEquals("second", readAll(tmpfile)); // File is overwritten, not appended.
    }

    @Test
    void ReopenWhileOpen() {
        // Reopening an open stream should flush the first file, and write the second one with the new buffer size.
        OePath tmpfile1 = tmp("tmp_reopen_open1_test.txt");
        OePath tmpfile2 = tmp("tmp_reopen_open2_test.txt");
        String data = "x".repeat(100);

        FileOutputStream out = new FileOutputStream(tmpfile1, 4);
        out.write("abc"); // Fits into the buffer, so nothing reaches the file before the reopen.
        out.open(tmpfile2, 1024);
        out.write(data);
        out.close();

        assertEquals("abc", readAll(tmpfile1));
        assertEquals(data, readAll(tmpfile2));
    }

    @Test
    void FailedReopen() {
        // A reopen that fails should leave the stream closed.
        FileOutputStream out = new FileOutputStream(tmp("tmp_failed_reopen_test.txt"));
        assertThrowsMessage(() -> out.open(tmp("no_such_dir/tmp_failed_reopen_test.txt")), "no_such_dir");
        assertFalse(out.isOpen());
    }

    @Test
    @EnabledOnOs(OS.LINUX) // Only Linux has /dev/full, which fails every write.
    void FailedClose() {
        // A close that fails should still close the stream.
        FileOutputStream out = new FileOutputStream("/dev/full");
        out.write("abc"); // Fits into the buffer, so the write fails only at the close.
        assertThrows(OeException.class, out::close);
        assertFalse(out.isOpen());
    }

    @Test
    @EnabledOnOs(OS.LINUX)
    void WriteAfterFailedWrite() {
        // After a failed write, writes that reach the file and the close should throw without trying to write again.
        FileOutputStream out = new FileOutputStream(OePath.of("/dev/full"), 64);
        out.write("abc");
        // The OS error string for ENOSPC is locale-dependent, so only check the path and that it's the first failure.
        OeException first = assertThrows(OeException.class, out::flush);
        assertTrue(first.getMessage().contains("/dev/full"), first.getMessage());
        assertFalse(first.getMessage().contains("an earlier write failed"), first.getMessage());
        assertThrowsMessage(() -> out.write("x".repeat(100)), "an earlier write failed");
        assertThrowsMessage(out::close, "an earlier write failed");
        assertFalse(out.isOpen());
    }

    @Test
    void PositionStartsAtZero() {
        FileOutputStream out = new FileOutputStream(tmp("tmp_pos_start_test.txt"));
        assertEquals(0, out.position());
        out.close();
    }

    @Test
    void PositionAdvancesOnWrite() {
        FileOutputStream out = new FileOutputStream(tmp("tmp_pos_write_test.txt"));
        out.write("hello");
        assertEquals(5, out.position());
        out.write(" world");
        assertEquals(11, out.position());
        out.close();
    }

    @Test
    void PositionAfterFlush() {
        FileOutputStream out = new FileOutputStream(tmp("tmp_pos_flush_test.txt"));
        out.write("hello");
        out.flush();
        assertEquals(5, out.position());
        out.write(" world");
        assertEquals(11, out.position());
        out.close();
    }

    @Test
    void PositionAfterLargeWrite() {
        FileOutputStream out = new FileOutputStream(tmp("tmp_pos_large_test.txt"), 64);
        out.write("x".repeat(1024));
        assertEquals(1024, out.position());
        out.close();
    }

    @Test
    void DestructorFlushesBuffer() {
        OePath tmpfile = tmp("tmp_dtor_flush_test.txt");

        try (FileOutputStream out = new FileOutputStream(tmpfile)) {
            out.write("hello");
        }

        assertEquals("hello", readAll(tmpfile));
    }

    @Test
    void PositionResetsOnReopen() {
        OePath tmpfile = tmp("tmp_pos_reopen_test.txt");

        FileOutputStream out = new FileOutputStream(tmpfile);
        out.write("hello");
        assertEquals(5, out.position());
        out.close();

        out.open(tmpfile);
        assertEquals(0, out.position());
        out.close();
    }

    @Test
    void WriteInPlace() {
        // writeInPlace mixed with plain writes should write the data into the file unchanged.
        String data = alphabetTestData(10000);
        OePath tmpfile = tmp("tmp_writeinplace_test.txt");
        FileOutputStream output = new FileOutputStream(tmpfile, 64);
        testInPlaceMixed(output, data, () -> readAll(tmpfile));
    }
}
