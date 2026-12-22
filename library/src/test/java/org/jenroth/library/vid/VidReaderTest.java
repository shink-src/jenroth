package org.jenroth.library.vid;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class VidReaderTest {
    private static Blob makeBlob(Consumer<BinaryWriter> content) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            content.accept(new BinaryWriter(stream));
        }
        return result[0];
    }

    private static VidEntry_MM6 entry(String name, long offset) {
        VidEntry_MM6 result = new VidEntry_MM6();
        CommonSnapshots.snapshot(name, result.name);
        result.offset = offset;
        return result;
    }

    private static Blob makeVidBlob(int entryCount) {
        // VID layout: uint32_t entryCount, then entryCount * VidEntry_MM6, then data.
        // Entry sizes are implied by the distance between consecutive offsets.
        int headerSize = 4 + entryCount * VidEntry_MM6.SIZE;
        int dataSize = 100;

        return makeBlob(writer -> {
            writer.u32(entryCount);

            for (int i = 0; i < entryCount; i++)
                entry("video" + i + ".smk", headerSize + (long) i * dataSize).write(writer);

            // Append dummy data.
            writer.zeros(entryCount * dataSize);
        });
    }

    @Test
    void ValidVid() {
        assertTrue(Vid.detect(makeVidBlob(3)));
    }

    @Test
    void EmptyBlob() {
        assertFalse(Vid.detect(new Blob()));
    }

    @Test
    void ZeroEntries() {
        assertFalse(Vid.detect(makeBlob(writer -> writer.u32(0))));
    }

    @Test
    void TruncatedHeader() {
        // Claim 1000 entries but provide only the count.
        assertFalse(Vid.detect(makeBlob(writer -> writer.u32(1000))));
    }

    @Test
    void OffsetInsideHeader() {
        Blob result = makeBlob(writer -> {
            writer.u32(1);
            entry("test.smk", 0).write(writer); // Points inside header.
            writer.zeros(100);
        });
        assertFalse(Vid.detect(result));
    }

    @Test
    void NonMonotonicOffsets() {
        int headerSize = 4 + 2 * VidEntry_MM6.SIZE;

        Blob result = makeBlob(writer -> {
            writer.u32(2);
            entry("a.smk", headerSize + 100).write(writer);
            entry("b.smk", headerSize).write(writer); // Less than the first one, non-monotonic.
            writer.zeros(200);
        });
        assertFalse(Vid.detect(result));
    }

    @Test
    void Read() {
        // Entries are sized by the distance to the next offset, and names are case-insensitive.
        int headerSize = 4 + 2 * VidEntry_MM6.SIZE;
        Blob vid = makeBlob(writer -> {
            writer.u32(2);
            entry("B.smk", headerSize + 3).write(writer);
            entry("A.smk", headerSize).write(writer);
            writer.bytes("aaabb".getBytes(StandardCharsets.US_ASCII));
        });

        try (VidReader reader = new VidReader(vid)) {
            assertEquals(List.of("a.smk", "b.smk"), reader.ls());
            assertArrayEquals("aaa".getBytes(StandardCharsets.US_ASCII), reader.read("a.SMK").toByteArray());
            assertArrayEquals("bb".getBytes(StandardCharsets.US_ASCII), reader.read("b.smk").toByteArray());
            assertFalse(reader.exists("c.smk"));
        }
    }
}
