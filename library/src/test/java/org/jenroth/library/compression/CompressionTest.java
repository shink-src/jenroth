package org.jenroth.library.compression;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class CompressionTest {
    private static byte[] testData() {
        byte[] result = new byte[4000];
        for (int i = 0; i < result.length; i++)
            result[i] = (byte) (i * i % 251);
        return result;
    }

    private static Blob withBrokenChecksum(Blob compressed) {
        byte[] result = compressed.toByteArray();
        result[result.length - 1] ^= (byte) 0xFF; // The last 4 bytes are the adler32.
        return Blob.view(result);
    }

    private static Blob bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++)
            result[i] = (byte) values[i];
        return Blob.view(result);
    }

    @Test
    void Uncompress_NoErrors() {
        // Intact data should unpack in full either way, with no errors reported.
        byte[] original = testData();
        Blob compressed = Zlib.compress(Blob.view(original));

        assertArrayEquals(original, Zlib.uncompress(compressed).toByteArray());
        Zlib.Uncompressed result = Zlib.uncompressWithErrors(compressed, 0);
        assertArrayEquals(original, result.data().toByteArray());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    void Uncompress_BrokenChecksum() {
        // A broken checksum should make uncompress throw, and without throwing, unpack the data in full and report it.
        byte[] original = testData();
        Blob broken = withBrokenChecksum(Zlib.compress(Blob.view(original)));

        assertThrows(OeException.class, () -> Zlib.uncompress(broken));

        Zlib.Uncompressed result = Zlib.uncompressWithErrors(broken, 0);
        assertArrayEquals(original, result.data().toByteArray());
        assertEquals(Flags.of(ZlibError.ZLIB_CHECKSUM_ERROR), result.errors());
    }

    @Test
    void Uncompress_TruncatedStream() {
        // A stream cut short should make uncompress throw, and without throwing, return what unpacks before the cut and
        // report it.
        byte[] original = testData();
        Blob compressed = Zlib.compress(Blob.view(original));
        Blob truncated = compressed.subBlob(0, compressed.size() / 2);

        assertThrows(OeException.class, () -> Zlib.uncompress(truncated));

        Zlib.Uncompressed result = Zlib.uncompressWithErrors(truncated, 0);
        Blob partial = result.data();
        assertEquals(Flags.of(ZlibError.ZLIB_STREAM_ERROR), result.errors());
        assertTrue(partial.size() > 0);
        assertTrue(partial.size() < original.length);
        assertArrayEquals(Arrays.copyOf(original, partial.size()), partial.toByteArray());
    }

    @Test
    void Uncompress_Empty() {
        // An empty blob isn't a zlib stream, so uncompress should throw, and without throwing, unpack it into nothing
        // and report it.
        assertThrows(OeException.class, () -> Zlib.uncompress(new Blob()));

        Zlib.Uncompressed result = Zlib.uncompressWithErrors(new Blob(), 0);
        assertEquals(0, result.data().size());
        assertEquals(Flags.of(ZlibError.ZLIB_STREAM_ERROR), result.errors());
    }

    @Test
    void CompressEmpty() {
        // Compressing an empty blob should finish and round trip.
        Blob compressed = Zlib.compress(new Blob());

        assertTrue(Zlib.detect(compressed));
        assertEquals(0, Zlib.uncompress(compressed).size());
    }

    @Test
    void Detect() {
        // detect accepts the headers zlib writes, and rejects the ones zlib can't decode or that fail their checksum.
        assertTrue(Zlib.detect(Zlib.compress(Blob.fromString("A".repeat(1000)))));
        assertTrue(Zlib.detect(bytes(0x78, 0x01)));
        assertTrue(Zlib.detect(bytes(0x78, 0xDA)));

        assertFalse(Zlib.detect(new Blob()));
        assertFalse(Zlib.detect(bytes(0x78)));
        assertFalse(Zlib.detect(bytes(0x78, 0x9D))); // Header checksum fails.
        assertFalse(Zlib.detect(bytes(0x7F, 0x07))); // Method 15, reserved.
        assertFalse(Zlib.detect(bytes(0x88, 0x1C))); // 64K window.
        assertFalse(Zlib.detect(bytes(0x78, 0x20))); // Preset dictionary.
    }
}
