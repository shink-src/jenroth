package org.jenroth.library.snd;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.compression.Zlib;
import org.jenroth.library.logger.BufferLogSink;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;
import org.jenroth.utility.string.Format;

class SndReaderTest {
    private static Blob makeBlob(Consumer<BinaryWriter> content) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            content.accept(new BinaryWriter(stream));
        }
        return result[0];
    }

    private static SndEntry_MM6 entry(String name, long offset, long size, long decompressedSize) {
        SndEntry_MM6 result = new SndEntry_MM6();
        CommonSnapshots.snapshot(name, result.name);
        result.offset = offset;
        result.size = size;
        result.decompressedSize = decompressedSize;
        return result;
    }

    private static Blob makeSndBlob(int entryCount) {
        // SND layout: uint32_t entryCount, then entryCount * SndEntry_MM6, then data.
        int headerSize = 4 + entryCount * SndEntry_MM6.SIZE;
        int dataSize = 100;

        return makeBlob(writer -> {
            writer.u32(entryCount);

            for (int i = 0; i < entryCount; i++) {
                String name = Format.format("sound{}.wav", i);
                entry(name, headerSize + (long) i * dataSize, dataSize, 0 /* Uncompressed. */).write(writer);
            }

            // Append dummy data.
            writer.zeros(entryCount * dataSize);
        });
    }

    @Test
    void ValidSnd() {
        assertTrue(Snd.detect(makeSndBlob(3)));
    }

    @Test
    void EmptyBlob() {
        assertFalse(Snd.detect(new Blob()));
    }

    @Test
    void ZeroEntries() {
        assertFalse(Snd.detect(makeBlob(writer -> writer.u32(0))));
    }

    @Test
    void TruncatedHeader() {
        // Claim 1000 entries but provide only the count.
        assertFalse(Snd.detect(makeBlob(writer -> writer.u32(1000))));
    }

    @Test
    void OffsetInsideHeader() {
        Blob result = makeBlob(writer -> {
            writer.u32(1);
            entry("test.wav", 0, 10, 0).write(writer); // Offset points inside header.
            writer.zeros(100);
        });
        assertFalse(Snd.detect(result));
    }

    @Test
    void GarbageDecompressedSize() {
        int headerSize = 4 + SndEntry_MM6.SIZE;

        Blob result = makeBlob(writer -> {
            writer.u32(1);
            // "kekw" as a little-endian int - obvious garbage.
            entry("test.wav", headerSize, 100, 0x776B656B).write(writer);
            writer.zeros(100);
        });
        assertFalse(Snd.detect(result));
    }

    private static Blob makeSndBlobWithCorruptCompressedEntry(String content) {
        // Compress content, then corrupt the Adler-32 checksum.
        byte[] compressed = Zlib.compress(Blob.fromString(content)).toByteArray();
        compressed[compressed.length - 1] ^= (byte) 0xFF;
        compressed[compressed.length - 2] ^= (byte) 0xFF;

        int headerSize = 4 + SndEntry_MM6.SIZE;
        return makeBlob(writer -> {
            writer.u32(1);
            // Deliberately wrong checksum in payload.
            entry("corrupt.wav", headerSize, compressed.length, content.length()).write(writer);
            writer.bytes(compressed);
        });
    }

    @Test
    @SuppressWarnings("try")
    void CorruptChecksumReturnsFullData() {
        // SND entries with a corrupt zlib checksum should still read in full.
        try (Logger testLogger = new Logger(LogLevel.LOG_TRACE, new BufferLogSink())) {
            String original = "B".repeat(1000);
            Blob snd = makeSndBlobWithCorruptCompressedEntry(original);

            SndReader reader = new SndReader(snd);
            Blob result = reader.read("corrupt.wav");
            assertEquals(original.length(), result.size());
            assertArrayEquals(original.getBytes(StandardCharsets.US_ASCII), result.toByteArray());
        }
    }

    @Test
    void OffsetPastEnd() {
        Blob result = makeBlob(writer -> {
            writer.u32(1);
            entry("test.wav", 4 + SndEntry_MM6.SIZE, 9999 /* Way past end. */, 0).write(writer);
        });
        assertFalse(Snd.detect(result));
    }

    @Test
    void Read() {
        // Compressed entries are unpacked, names are case-insensitive.
        byte[] raw = "raw data".getBytes(StandardCharsets.US_ASCII);
        byte[] unpacked = new byte[500];
        Arrays.fill(unpacked, (byte) 'x');
        byte[] packed = Zlib.compress(Blob.view(unpacked)).toByteArray();

        int headerSize = 4 + 2 * SndEntry_MM6.SIZE;
        Blob snd = makeBlob(writer -> {
            writer.u32(2);
            entry("Raw.wav", headerSize, raw.length, raw.length).write(writer);
            entry("Packed.wav", headerSize + raw.length, packed.length, unpacked.length).write(writer);
            writer.bytes(raw);
            writer.bytes(packed);
        }).withDisplayPath("test.snd");

        try (SndReader reader = new SndReader(snd)) {
            assertEquals("[packed.wav, raw.wav]", reader.ls().toString());
            assertArrayEquals(raw, reader.read("RAW.wav").toByteArray());
            assertArrayEquals(unpacked, reader.read("packed.wav").toByteArray());
            assertEquals("test.snd/Packed.wav", reader.read("Packed.wav").displayPath());
        }
    }
}
