package org.jenroth.library.compression;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.compression.ZlibTestData.zlibTestData;
import static org.jenroth.utility.streams.InPlaceTests.testInPlaceMixed;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.OePath;

class ZlibOutputStreamTest {
    /** Holds the blob that a {@link BlobOutputStream} delivers. */
    private static final class BlobHolder {
        Blob blob = new Blob();
    }

    private static class FailOnceOutputStream extends BlobOutputStream {
        private int calls = 0;

        FailOnceOutputStream(BlobHolder holder) {
            super(blob -> holder.blob = blob);
        }

        @Override
        protected void doOverflow(byte[] data, int offset, int size) {
            if (++calls == 1)
                throw new OeException("Cannot write");
            super.doOverflow(data, offset, size);
        }
    }

    private static BlobOutputStream blobStream(BlobHolder holder) {
        return new BlobOutputStream(blob -> holder.blob = blob);
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    void write() {
        // Small and large writes should decompress back into the data written, whatever the buffer size.
        byte[] data = zlibTestData();
        for (int bufferSize : new int[] {0, 100, 1000000}) {
            BlobHolder compressed = new BlobHolder();
            BlobOutputStream target = blobStream(compressed);
            ZlibOutputStream out = new ZlibOutputStream(target, bufferSize);
            int pos = 0;
            for (int size : new int[] {1, 1, 37, 99, 101, 1, 1000, 70000}) {
                out.write(data, pos, size);
                pos += size;
            }
            out.write(data, pos, data.length - pos);
            out.close();
            target.close();

            assertArrayEquals(data, Zlib.uncompress(compressed.blob).toByteArray());
        }
    }

    @Test
    void writeInPlace() {
        // writeInPlace mixed with plain writes should decompress back into the data written, whatever the buffer size.
        byte[] data = zlibTestData();
        for (int bufferSize : new int[] {0, 100}) {
            BlobHolder compressed = new BlobHolder();
            BlobOutputStream target = blobStream(compressed);
            ZlibOutputStream out = new ZlibOutputStream(target, bufferSize);
            testInPlaceMixed(out, data, () -> {
                target.close();
                return Zlib.uncompress(compressed.blob).toByteArray();
            });
        }
    }

    @Test
    void empty() {
        // A stream with nothing written should still make a complete zlib stream.
        BlobHolder compressed = new BlobHolder();
        BlobOutputStream target = blobStream(compressed);
        ZlibOutputStream out = new ZlibOutputStream(target);
        out.close();
        target.close();

        assertEquals(0, Zlib.uncompress(compressed.blob).size());
    }

    @Test
    void flush() {
        // Flushing should make everything written so far decompress from the target once that's flushed too, whatever
        // the buffer size.
        byte[] data = zlibTestData();
        for (int bufferSize : new int[] {0, 1000000}) {
            BlobHolder compressed = new BlobHolder();
            BlobOutputStream target = blobStream(compressed);
            ZlibOutputStream out = new ZlibOutputStream(target, bufferSize);
            out.write(data);
            out.flush();
            out.flush(); // zlib reports a flush with nothing new as Z_BUF_ERROR.
            assertEquals(0, compressed.blob.size()); // BlobOutputStream fills the blob only when flushed.
            target.flush();

            // The zlib stream isn't finished yet, so this takes the function that doesn't throw.
            assertArrayEquals(data, Zlib.uncompressWithErrors(compressed.blob, 0).data().toByteArray());

            out.write("tail");
            out.close();
            target.close();
            byte[] expected = Arrays.copyOf(data, data.length + 4);
            System.arraycopy(ascii("tail"), 0, expected, data.length, 4);
            assertArrayEquals(expected, Zlib.uncompress(compressed.blob).toByteArray());
        }
    }

    @Test
    void flushIntoSmallBuffer() throws IOException {
        // Flushing into a target that only ever has a few bytes of room should finish, and make the data decompress.
        byte[] data = Arrays.copyOf(zlibTestData(), 4000); // Compressible, so deflate holds back output until a flush.
        Path tmpfile = Path.of("tmp_zlib_flush_test.bin");
        try (FileOutputStream target = new FileOutputStream(OePath.of(tmpfile.toString()), 4);
                ZlibOutputStream out = new ZlibOutputStream(target)) {
            out.write(data);
            out.flush();
            target.flush();

            // The zlib stream isn't finished yet, so this takes the function that doesn't throw.
            Blob written = Blob.view(Files.readAllBytes(tmpfile));
            assertArrayEquals(data, Zlib.uncompressWithErrors(written, 0).data().toByteArray());
        } finally {
            Files.deleteIfExists(tmpfile);
        }
    }

    @Test
    void leavesTargetOpen() {
        // Closing should finish the zlib stream and leave the target open.
        BlobHolder holder = new BlobHolder();
        BlobOutputStream target = blobStream(holder);
        target.write("head");
        ZlibOutputStream out = new ZlibOutputStream(target);
        out.write("hello");
        out.close();
        assertTrue(target.isOpen());
        target.write("tail");
        target.close();

        assertEquals("hello", Zlib.uncompress(holder.blob.subBlob(4, holder.blob.size() - 8)).str());
    }

    @Test
    void destructorFinishes() {
        // A stream closed by try-with-resources should finish the zlib stream.
        BlobHolder compressed = new BlobHolder();
        BlobOutputStream target = blobStream(compressed);
        try (ZlibOutputStream out = new ZlibOutputStream(target)) {
            out.write("hello");
        }
        target.close();

        assertEquals("hello", Zlib.uncompress(compressed.blob).str());
    }

    @Test
    void targetThrows() {
        // A write the target fails should make later writes and the close throw, and leave the zlib stream unfinished.
        BlobHolder holder = new BlobHolder();
        FailOnceOutputStream target = new FailOnceOutputStream(holder);
        ZlibOutputStream out = new ZlibOutputStream(target);
        assertThrows(OeException.class, () -> out.write("hello"));
        assertThrows(OeException.class, () -> out.write("world"));
        assertThrows(OeException.class, out::close);
        target.close();

        assertThrows(OeException.class, () -> Zlib.uncompress(holder.blob));
    }

    @Test
    void targetThrowsOnClose() {
        // A close that the target fails should throw, and still close the stream.
        BlobHolder holder = new BlobHolder();
        FailOnceOutputStream target = new FailOnceOutputStream(holder);
        ZlibOutputStream out = new ZlibOutputStream(target, 100); // Buffered, so the close reaches the target first.
        out.write("hello");
        assertThrows(OeException.class, out::close);
        assertFalse(out.isOpen());
    }

    @Test
    void reopenThrowsOnClose() {
        // Opening a stream that's open should close it first, and throw if that close fails.
        FailOnceOutputStream failingTarget = new FailOnceOutputStream(new BlobHolder());
        BlobOutputStream target = blobStream(new BlobHolder());
        ZlibOutputStream out = new ZlibOutputStream(failingTarget, 100); // Buffered, so the close reaches it first.
        out.write("hello");
        assertThrows(OeException.class, () -> out.open(target));
        assertFalse(out.isOpen());
    }

    @Test
    void reopenAfterClose() {
        // A stream reopened after a close should write a new zlib stream into the new target.
        BlobHolder first = new BlobHolder();
        BlobHolder second = new BlobHolder();
        BlobOutputStream firstTarget = blobStream(first);
        BlobOutputStream secondTarget = blobStream(second);
        ZlibOutputStream out = new ZlibOutputStream();
        out.open(firstTarget);
        out.write("first");
        out.close();
        out.open(secondTarget);
        out.write("second");
        out.close();
        firstTarget.close();
        secondTarget.close();

        assertEquals("first", Zlib.uncompress(first.blob).str());
        assertEquals("second", Zlib.uncompress(second.blob).str());
    }
}
