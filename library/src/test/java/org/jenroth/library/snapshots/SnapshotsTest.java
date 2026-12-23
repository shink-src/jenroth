package org.jenroth.library.snapshots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.utility.IndexedBitset;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;
import org.jenroth.utility.streams.BlobOutputStream;

class SnapshotsTest {
    private static final class IntMm implements BinaryWritable {
        int dummy;
        int value;

        static IntMm read(BinaryReader reader) {
            IntMm result = new IntMm();
            result.dummy = reader.i32();
            result.value = reader.i32();
            return result;
        }

        @Override
        public void write(BinaryWriter writer) {
            writer.i32(dummy);
            writer.i32(value);
        }
    }

    private static IntMm snapshot(int src) {
        IntMm dst = new IntMm();
        dst.value = src;
        return dst;
    }

    private static int reconstruct(IntMm src) {
        return src.value;
    }

    private static final class OffsetMm implements BinaryWritable {
        int value;

        static OffsetMm read(BinaryReader reader) {
            OffsetMm result = new OffsetMm();
            result.value = reader.i32();
            return result;
        }

        @Override
        public void write(BinaryWriter writer) {
            writer.i32(value);
        }
    }

    private static void snapshot(int src, OffsetMm dst, int offset) {
        dst.value = src + offset;
    }

    private static int reconstruct(OffsetMm src, int offset) {
        return src.value - offset;
    }

    private static final List<Integer> ints012 = List.of(0, 1, 2);
    private static final List<Integer> ints345 = List.of(3, 4, 5);
    private static final List<Integer> ints012345 = List.of(0, 1, 2, 3, 4, 5);

    private static List<IntMm> snapshotAll(List<Integer> src) {
        List<IntMm> result = new ArrayList<>();
        CommonSnapshots.snapshot(src, result, SnapshotsTest::snapshot);
        return result;
    }

    private static void reconstructAll(List<IntMm> src, List<Integer> dst) {
        CommonSnapshots.reconstruct(src, dst, SnapshotsTest::reconstruct);
    }

    private static Blob write(BinaryWritable... parts) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream output = new BlobOutputStream(blob -> result[0] = blob)) {
            BinaryWriter writer = new BinaryWriter(output);
            for (BinaryWritable part : parts)
                part.write(writer);
        }
        return result[0];
    }

    @Test
    void via() {
        Blob blob = write(writer -> writer.vector(snapshotAll(ints012)));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(BlobSerialization.deserialize(blob, reader -> reader.vector(IntMm::read)), ref);
        assertEquals(ints012, ref);
    }

    @Test
    void sizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(BlobSerialization.deserialize(blob, reader -> reader.array(3, IntMm::read)), ref);
        assertEquals(ints012, ref);
    }

    @Test
    void multiSizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)),
                writer -> writer.elements(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(input.array(6, IntMm::read), ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void appendSizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)),
                writer -> writer.elements(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<IntMm> tmp = new ArrayList<>();
        input.appendArray(tmp, 3, IntMm::read);
        input.appendArray(tmp, 3, IntMm::read);
        List<Integer> ref = new ArrayList<>();
        reconstructAll(tmp, ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void appendVia() {
        Blob blob = write(writer -> writer.vector(snapshotAll(ints012)),
                writer -> writer.vector(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<IntMm> tmp = new ArrayList<>();
        input.appendVector(tmp, IntMm::read);
        input.appendVector(tmp, IntMm::read);
        List<Integer> ref = new ArrayList<>();
        reconstructAll(tmp, ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void arrayVia() {
        List<Integer> ints123 = List.of(1, 2, 3);
        Blob blob = write(writer -> writer.elements(snapshotAll(ints123)));
        IntMm[] tmp = BlobSerialization.deserialize(blob,
                reader -> reader.array(new IntMm[3], IntMm::read));
        List<Integer> ref = new ArrayList<>();
        reconstructAll(Arrays.asList(tmp), ref);
        assertEquals(ints123, ref);
    }

    @Test
    void viaWithTags() {
        OffsetMm snapshot = new OffsetMm();
        snapshot(10, snapshot, 100);
        Blob blob = write(snapshot);
        assertEquals(10, reconstruct(BlobSerialization.deserialize(blob, OffsetMm::read), 100));
    }

    @Test
    void indexedBitset() {
        byte[] bytes = {(byte) 255, 1, (byte) 128, 0};

        IndexedBitset<Integer> bits = new IndexedBitset<>(Segment.of(1, 32));
        for (int i : new int[] {1, 2, 3, 4, 5, 6, 7, 8, 16, 17})
            bits.set(i);

        byte[] bytes2 = new byte[4];
        IndexedBitset<Integer> bits2 = new IndexedBitset<>(Segment.of(1, 32));

        CommonSnapshots.snapshot(bits, bytes2);
        CommonSnapshots.reconstruct(bytes, bits2);

        assertArrayEquals(bytes, bytes2);
        assertEquals(bits, bits2);
    }
}
