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
    private static final class Int_MM implements BinaryWritable {
        int dummy;
        int value;

        static Int_MM read(BinaryReader reader) {
            Int_MM result = new Int_MM();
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

    private static Int_MM snapshot(int src) {
        Int_MM dst = new Int_MM();
        dst.value = src;
        return dst;
    }

    private static int reconstruct(Int_MM src) {
        return src.value;
    }

    private static final class Offset_MM implements BinaryWritable {
        int value;

        static Offset_MM read(BinaryReader reader) {
            Offset_MM result = new Offset_MM();
            result.value = reader.i32();
            return result;
        }

        @Override
        public void write(BinaryWriter writer) {
            writer.i32(value);
        }
    }

    private static void snapshot(int src, Offset_MM dst, int offset) {
        dst.value = src + offset;
    }

    private static int reconstruct(Offset_MM src, int offset) {
        return src.value - offset;
    }

    private static final List<Integer> ints012 = List.of(0, 1, 2);
    private static final List<Integer> ints345 = List.of(3, 4, 5);
    private static final List<Integer> ints012345 = List.of(0, 1, 2, 3, 4, 5);

    private static List<Int_MM> snapshotAll(List<Integer> src) {
        List<Int_MM> result = new ArrayList<>();
        CommonSnapshots.snapshot(src, result, SnapshotsTest::snapshot);
        return result;
    }

    private static void reconstructAll(List<Int_MM> src, List<Integer> dst) {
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
    void Via() {
        Blob blob = write(writer -> writer.vector(snapshotAll(ints012)));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(BlobSerialization.deserialize(blob, reader -> reader.vector(Int_MM::read)), ref);
        assertEquals(ints012, ref);
    }

    @Test
    void SizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(BlobSerialization.deserialize(blob, reader -> reader.array(3, Int_MM::read)), ref);
        assertEquals(ints012, ref);
    }

    @Test
    void MultiSizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)),
                writer -> writer.elements(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<Integer> ref = new ArrayList<>(List.of(100, 200)); // Also test overwrite.
        reconstructAll(input.array(6, Int_MM::read), ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void AppendSizedVia() {
        Blob blob = write(writer -> writer.elements(snapshotAll(ints012)),
                writer -> writer.elements(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<Int_MM> tmp = new ArrayList<>();
        input.appendArray(tmp, 3, Int_MM::read);
        input.appendArray(tmp, 3, Int_MM::read);
        List<Integer> ref = new ArrayList<>();
        reconstructAll(tmp, ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void AppendVia() {
        Blob blob = write(writer -> writer.vector(snapshotAll(ints012)),
                writer -> writer.vector(snapshotAll(ints345)));
        BinaryReader input = new BinaryReader(new BlobInputStream(blob));
        List<Int_MM> tmp = new ArrayList<>();
        input.appendVector(tmp, Int_MM::read);
        input.appendVector(tmp, Int_MM::read);
        List<Integer> ref = new ArrayList<>();
        reconstructAll(tmp, ref);
        assertEquals(ints012345, ref);
    }

    @Test
    void ArrayVia() {
        List<Integer> ints123 = List.of(1, 2, 3);
        Blob blob = write(writer -> writer.elements(snapshotAll(ints123)));
        Int_MM[] tmp = BlobSerialization.deserialize(blob,
                reader -> reader.array(new Int_MM[3], Int_MM::read));
        List<Integer> ref = new ArrayList<>();
        reconstructAll(Arrays.asList(tmp), ref);
        assertEquals(ints123, ref);
    }

    @Test
    void ViaWithTags() {
        Offset_MM snapshot = new Offset_MM();
        snapshot(10, snapshot, 100);
        Blob blob = write(snapshot);
        assertEquals(10, reconstruct(BlobSerialization.deserialize(blob, Offset_MM::read), 100));
    }

    @Test
    void IndexedBitset() {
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
