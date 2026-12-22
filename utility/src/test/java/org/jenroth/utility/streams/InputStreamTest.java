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
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.OeException;

class InputStreamTest {
    // Hands out the data it was opened with, then throws on any read past it.
    private static class ThrowingInputStream extends InputStream {
        ThrowingInputStream(String data, long reportedSize) {
            open(MemorySegment.ofArray(bytes(data)), reportedSize, "");
        }

        @Override
        protected long _underflow(byte[] data, int offset, long size) {
            throw new OeException("refill failed");
        }
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String str(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static MemoryInputStream memory(String s) {
        return new MemoryInputStream(bytes(s));
    }

    private static void assertThrowsMessage(Runnable runnable, String message) {
        OeException e = assertThrows(OeException.class, runnable::run);
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }

    @Test
    void ReadAll() {
        String largeString = "a".repeat(10000);
        MemoryInputStream input = memory(largeString);

        String resultingString = input.readAllString();
        assertEquals(largeString, resultingString); // There was a bug in readAll resulting in failures on large files.
    }

    @Test
    void ReadAllToString() {
        MemoryInputStream input = memory("hello world");
        byte[] result = input.readAll();
        assertEquals(11, result.length);
        assertEquals("hello world", str(result));
    }

    @Test
    void ReadAllEmpty() {
        MemoryInputStream input = memory("");
        byte[] result = input.readAll();
        assertEquals(0, result.length);
    }

    @Test
    void ReadAllClearsOnThrow() {
        // readAll should throw, whether the refill fails before or after reaching the size.
        for (int reportedSize : new int[] {100, 3}) {
            ThrowingInputStream input = new ThrowingInputStream("hello", reportedSize);
            assertThrows(OeException.class, input::readAll);
        }
    }

    @Test
    void ReadOrFailThrowsOnShortRead() {
        MemoryInputStream input = memory("hi");
        byte[] buf = new byte[10];
        assertThrowsMessage(() -> input.readOrFail(buf, 0, 10), "10");
    }

    @Test
    void ReadOrFailErrorIncludesDisplayPath() {
        MemoryInputStream input = new MemoryInputStream(bytes("hi"), "test_stream.bin");
        byte[] buf = new byte[10];
        assertThrowsMessage(() -> input.readOrFail(buf, 0, 10), "test_stream.bin");
    }

    @Test
    void ReadOrFailSucceeds() {
        MemoryInputStream input = memory("hello");
        byte[] buf = new byte[5];
        assertDoesNotThrow(() -> input.readOrFail(buf, 0, 5));
        assertArrayEquals(bytes("hello"), buf);
    }

    @Test
    void SkipOrFailThrowsOnShortSkip() {
        MemoryInputStream input = memory("hi");
        assertThrowsMessage(() -> input.skipOrFail(10), "10");
    }

    @Test
    void SkipOrFailErrorIncludesDisplayPath() {
        MemoryInputStream input = new MemoryInputStream(bytes("hi"), "test_stream.bin");
        assertThrowsMessage(() -> input.skipOrFail(10), "test_stream.bin");
    }

    @Test
    void SkipOrFailSucceeds() {
        MemoryInputStream input = memory("hello");
        assertDoesNotThrow(() -> input.skipOrFail(5));
        byte[] buf = new byte[1];
        assertEquals(0, input.read(buf, 0, 1)); // Stream exhausted.
    }

    @Test
    void ReadZeroBytes() {
        MemoryInputStream input = memory("hello");
        assertEquals(0, input.read(new byte[0], 0, 0));
        assertEquals("hello", input.readAllString()); // Nothing consumed.
    }

    @Test
    void SkipZeroBytes() {
        MemoryInputStream input = memory("hello");
        assertEquals(0, input.skip(0));
        assertEquals("hello", input.readAllString()); // Nothing consumed.
    }

    @Test
    void CloseIdempotent() {
        MemoryInputStream input = memory("hello");
        input.close();
        assertFalse(input.isOpen());
        assertDoesNotThrow(input::close); // Double close is fine.
        assertFalse(input.isOpen());
    }

    @Test
    void ReopenAfterClose() {
        MemoryInputStream input = memory("hello");
        assertEquals("hello", input.readAllString());
        input.close();

        input.open(bytes("world"));
        assertTrue(input.isOpen());
        assertEquals("world", input.readAllString());
    }

    @Test
    void ReadUntilDelimiterNotFound() {
        MemoryInputStream input = memory("hello");
        byte[] result = input.readUntil((byte) 0);
        assertEquals("hello", str(result));
        assertEquals(5, input.position());
    }

    @Test
    void ReadUntilConsumesDelimiter() {
        MemoryInputStream input = memory("hello\0world");
        String first = str(input.readUntil((byte) 0));
        String second = input.readAllString();
        assertEquals("hello", first);
        assertEquals("world", second);
    }

    @Test
    void ReadUntilEmptyBeforeDelimiter() {
        MemoryInputStream input = memory("\0hello");
        byte[] result = input.readUntil((byte) 0);
        assertEquals("", str(result));
        assertEquals("hello", input.readAllString());
    }

    @Test
    void ReadUntilClearsString() {
        MemoryInputStream input = memory("world\0!");
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        result.writeBytes(bytes("hello "));
        long bytes = input.readUntil((byte) 0, result);
        assertEquals(6, bytes);
        assertEquals("world", result.toString(StandardCharsets.UTF_8));
    }

    @Test
    void ReadUntilNewlineDelimiter() {
        MemoryInputStream input = memory("line1\nline2\nline3");
        assertEquals("line1", str(input.readUntil((byte) '\n')));
        assertEquals("line2", str(input.readUntil((byte) '\n')));
        assertEquals("line3", str(input.readUntil((byte) '\n')));
    }

    @Test
    void ReadUntilEmpty() {
        MemoryInputStream input = memory("");
        byte[] result = input.readUntil((byte) 0);
        assertEquals("", str(result));
    }

    @Test
    void SizeKnownForMemoryStream() {
        MemoryInputStream input = memory("hello");
        assertEquals(5, input.size());
    }

    @Test
    void SizeUnknownByDefault() {
        MemoryInputStream input = memory("");
        assertEquals(0, input.size());
    }

    @Test
    void PositionStartsAtZero() {
        MemoryInputStream input = memory("hello world");
        assertEquals(0, input.position());
    }

    @Test
    void PositionAdvancesOnSkip() {
        MemoryInputStream input = memory("hello world");
        input.skip(3);
        assertEquals(3, input.position());
    }

    @Test
    void PositionAtEnd() {
        MemoryInputStream input = memory("hello");
        assertEquals("hello", input.readAllString());
        assertEquals(5, input.position());
        assertEquals(input.size(), input.position());
    }

    @Test
    void PositionAfterPartialRead() {
        MemoryInputStream input = memory("hello world");
        byte[] buf = new byte[5];
        input.readOrFail(buf, 0, 5);
        assertEquals(5, input.position());
        input.readOrFail(buf, 0, 3);
        assertEquals(8, input.position());
    }

    @Test
    void PositionResetsOnReopen() {
        MemoryInputStream input = memory("hello");
        input.skip(3);
        assertEquals(3, input.position());

        input.open(bytes("world!"));
        assertEquals(0, input.position());
        assertEquals(6, input.size());
    }

    @Test
    void UnsizedReadAll() {
        UnsizedInputStream input = new UnsizedInputStream(bytes("hello world"));
        assertEquals("hello world", input.readAllString());
    }

    @Test
    void UnsizedReadAllLarge() {
        String data = "x".repeat(10000);
        UnsizedInputStream input = new UnsizedInputStream(bytes(data), 128);
        assertEquals(data, input.readAllString());
    }

    @Test
    void UnsizedReadAllEmpty() {
        UnsizedInputStream input = new UnsizedInputStream(bytes(""));
        byte[] result = input.readAll();
        assertEquals(0, result.length);
    }

    @Test
    void UnsizedReadInPlace() {
        // readInPlace should refill an empty buffer, and hand out the whole stream in order when mixed with reads.
        String data = alphabetTestData(1000);
        UnsizedInputStream input = new UnsizedInputStream(bytes(data), 128);
        testInPlaceMixed(input, data);
    }

    @Test
    void ReadInPlace() {
        // readInPlace on a memory stream should hand out all of the remaining data, and nothing at the end of it.
        MemoryInputStream input = memory("hello");
        String[] seen = {null};

        assertEquals(2, consume(input, seen, 2));
        assertEquals("hello", seen[0]);
        assertEquals(3, consume(input, seen, 10));
        assertEquals("llo", seen[0]);
        assertEquals(0, consume(input, seen, 10));
        assertEquals("", seen[0]);
        assertEquals(5, input.position());
    }

    private static long consume(InputStream input, String[] seen, long count) {
        return input.readInPlace(data -> {
            seen[0] = str(data.toArray(ValueLayout.JAVA_BYTE));
            return Math.min(count, data.byteSize());
        });
    }
}
