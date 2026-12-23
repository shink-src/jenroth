package org.jenroth.utility.streams;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.jenroth.utility.streams.InPlaceTests.alphabetTestData;
import static org.jenroth.utility.streams.InPlaceTests.testInPlaceMixed;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.memory.Blob;

class BlobOutputStreamTest {
    private final AtomicReference<Blob> blob = new AtomicReference<>(new Blob());

    @Test
    void destructorFlushesData() {
        try (BlobOutputStream output = new BlobOutputStream(blob::set)) {
            output.write("hello");
            output.write("world");
        }
        assertEquals("helloworld", blob.get().str());
    }

    @Test
    void multipleChunks() {
        BlobOutputStream output = new BlobOutputStream(blob::set);

        StringBuilder expected = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            String chunk = i + " ";
            output.write(chunk);
            expected.append(chunk);
        }

        output.close();
        assertEquals(expected.toString(), blob.get().str());
    }

    @Test
    void closeWithoutWriting() {
        blob.set(Blob.fromString("old"));
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.close();
        assertEquals(0, blob.get().size());
    }

    @Test
    void flushMidStream() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        output.flush();
        assertEquals("hello", blob.get().str());

        output.write(" world");
        output.close();
        assertEquals("hello world", blob.get().str());
    }

    @Test
    void displayPath() {
        BlobOutputStream output = new BlobOutputStream(blob::set, "test.bin");
        output.write("data");
        output.close();
        assertEquals("test.bin", blob.get().displayPath());
    }

    @Test
    void displayPathEmptyStream() {
        BlobOutputStream output = new BlobOutputStream(blob::set, "empty.bin");
        output.close();
        assertEquals("empty.bin", blob.get().displayPath());
    }

    @Test
    void closeIdempotent() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        output.close();
        assertFalse(output.isOpen());
        assertDoesNotThrow(output::close); // Double close is fine.
        assertFalse(output.isOpen());
        assertEquals("hello", blob.get().str());
    }

    @Test
    void reopenAfterClose() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("first");
        output.close();
        assertEquals("first", blob.get().str());

        output.open(blob::set);
        output.write("second");
        output.close();
        assertEquals("second", blob.get().str());
    }

    @Test
    void reopenWhileOpen() {
        // Reopening an open stream should hand the first blob what was written into it.
        AtomicReference<Blob> first = new AtomicReference<>(new Blob());
        AtomicReference<Blob> second = new AtomicReference<>(new Blob());
        BlobOutputStream output = new BlobOutputStream(first::set);
        output.write("first");
        output.open(second::set);
        output.write("second");
        output.close();
        assertEquals("first", first.get().str());
        assertEquals("second", second.get().str());
    }

    @Test
    void reopenWithOwnDisplayPath() {
        // Reopening an open stream with its own display path should keep that path.
        BlobOutputStream output = new BlobOutputStream(blob::set, "first.bin");
        output.open(blob::set, output.displayPath());
        assertEquals("first.bin", output.displayPath());
    }

    @Test
    void largeWrite() {
        BlobOutputStream output = new BlobOutputStream(blob::set);

        String large = "x".repeat(8192);
        output.write(large);
        output.close();
        assertEquals(large, blob.get().str());
    }

    @Test
    void growthCap() {
        // Chunks grow geometrically (1KB, 2KB, ..., 1MB cap). Write ~3MB to hit the cap.
        BlobOutputStream output = new BlobOutputStream(blob::set);

        StringBuilder expected = new StringBuilder();
        char[] chunk = "a".repeat(1024).toCharArray();
        for (int i = 0; i < 3072; i++) {
            chunk[0] = (char) ('a' + (i % 26));
            output.write(new String(chunk));
            expected.append(chunk);
        }
        output.close();
        assertEquals(expected.toString(), blob.get().str());
    }

    @Test
    void writeZero() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        output.write(new byte[0]);
        output.write(" world");
        output.close();
        assertEquals("hello world", blob.get().str());
    }

    @Test
    void positionStartsAtZero() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        assertEquals(0, output.position());
        output.close();
    }

    @Test
    void positionAdvancesOnWrite() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        assertEquals(5, output.position());
        output.write(" world");
        assertEquals(11, output.position());
        output.close();
    }

    @Test
    void positionAfterFlush() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        output.flush();
        assertEquals(5, output.position());
        output.write(" world");
        assertEquals(11, output.position());
        output.close();
    }

    @Test
    void positionAfterLargeWrite() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("x".repeat(8192));
        assertEquals(8192, output.position());
        output.close();
    }

    @Test
    void positionResetsOnReopen() {
        BlobOutputStream output = new BlobOutputStream(blob::set);
        output.write("hello");
        assertEquals(5, output.position());
        output.close();

        output.open(blob::set);
        assertEquals(0, output.position());
        output.close();
    }

    @Test
    void writeInPlace() {
        // writeInPlace mixed with plain writes should write the data unchanged.
        String data = alphabetTestData(10000);
        BlobOutputStream output = new BlobOutputStream(blob::set);
        testInPlaceMixed(output, data, () -> blob.get().str());
    }
}
