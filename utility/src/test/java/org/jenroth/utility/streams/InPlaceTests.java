package org.jenroth.utility.streams;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

public final class InPlaceTests {
    public static String alphabetTestData(int size) {
        StringBuilder result = new StringBuilder(size);
        for (int i = 0; i < size; i++)
            result.append((char) ('a' + i % 26));
        return result.toString();
    }

    /** {@link #testInPlaceMixed(InputStream, byte[])} for the UTF-8 bytes of a string. */
    public static void testInPlaceMixed(InputStream input, String data) {
        testInPlaceMixed(input, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Reads the whole stream with {@code readInPlace} mixed with plain reads, and checks that it holds the given data
     * and that {@code readInPlace} had to refill the stream's buffer.
     *
     * @param input                         Stream to read.
     * @param data                          Data the stream should hold, more than fits into its buffer.
     */
    public static void testInPlaceMixed(InputStream input, byte[] data) {
        ByteArrayOutputStream result = new ByteArrayOutputStream();

        int rounds = 0;
        while (consume(input, result, data.length) > 0) { // Takes all that's buffered, so the next call has to refill.
            consume(input, result, 50);
            byte[] c = new byte[1];
            result.write(c, 0, input.read(c, 0, 1));
            rounds++;
        }

        assertArrayEquals(data, result.toByteArray());
        assertEquals(data.length, input.position());
        assertTrue(rounds >= 2); // The data didn't fit into one buffer, so readInPlace had to refill.
    }

    /** {@link #testInPlaceMixed(OutputStream, byte[], Supplier)} for the UTF-8 bytes of a string. */
    public static void testInPlaceMixed(OutputStream output, String data, Supplier<String> readBack) {
        testInPlaceMixed(output, data.getBytes(StandardCharsets.UTF_8),
                () -> readBack.get().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Writes the given data with {@code writeInPlace} mixed with plain writes and closes the stream, then checks what
     * was written and that {@code writeInPlace} had to make room in the stream's buffer.
     *
     * @param output                        Stream to write into.
     * @param data                          Data to write, more than fits into the stream's buffer.
     * @param readBack                      Called after the stream is closed, returns what ended up written.
     */
    public static void testInPlaceMixed(OutputStream output, byte[] data, Supplier<byte[]> readBack) {
        int[] pos = {0};

        int rounds = 0;
        while (pos[0] < data.length) {
            produce(output, data, pos, data.length - pos[0]); // Fills all the free space.
            produce(output, data, pos, 50);
            if (pos[0] < data.length) {
                output.write(data, pos[0], 1);
                pos[0]++;
            }
            rounds++;
        }
        assertEquals(data.length, output.position());
        output.close();

        assertArrayEquals(data, readBack.get());
        assertTrue(rounds >= 2); // The data didn't fit into one buffer, so writeInPlace had to make room.
    }

    private static long consume(InputStream input, ByteArrayOutputStream result, long maxSize) {
        return input.readInPlace(buffer -> {
            long size = Math.min(buffer.byteSize(), maxSize);
            byte[] chunk = buffer.asSlice(0, size).toArray(ValueLayout.JAVA_BYTE);
            result.write(chunk, 0, chunk.length);
            return size;
        });
    }

    private static void produce(OutputStream output, byte[] data, int[] pos, int maxSize) {
        output.writeInPlace(buffer -> {
            int size = (int) Math.min(Math.min(buffer.byteSize(), maxSize), data.length - pos[0]);
            MemorySegment.copy(data, pos[0], buffer, ValueLayout.JAVA_BYTE, 0, size);
            pos[0] += size;
            return size;
        });
    }

    private InPlaceTests() {}
}
