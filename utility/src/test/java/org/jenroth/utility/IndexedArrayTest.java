package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class IndexedArrayTest {
    private enum ThousandIndex implements IntEnum {
        A(1000), B(1001), C(1002), D(1003);

        private final int value;

        ThousandIndex(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    private enum SparseIndex implements IntEnum {
        AA(-10), XX(0), BB(10);

        private final int value;

        SparseIndex(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    private enum Index implements IntEnum {
        A, B, C, D;

        @Override
        public int value() {
            return ordinal();
        }
    }

    private enum HundredIndex implements IntEnum {
        A, B, C, D;

        @Override
        public int value() {
            return 100 + ordinal();
        }
    }

    @Test
    void size() {
        assertEquals(1, IndexedArray.filled(Segment.of(1, 1), () -> 0).size());
        assertEquals(11, IndexedArray.filled(Segment.of(0, 10), () -> 0).size());
        assertEquals(7, IndexedArray.filled(Segment.of(1, 7), () -> 0).size());
        assertEquals(21, IndexedArray.filled(Segment.of(-10, 10), () -> 0).size());
        assertEquals(4, IndexedArray.filled(Segment.of(ThousandIndex.A, ThousandIndex.D), () -> 0).size());
    }

    @Test
    void nonZeroIndex() {
        // Indices are integers, so the values between the enum constants are elements too.
        IndexedArray<Integer, Integer> a = IndexedArray.filled(
                Segment.of(SparseIndex.AA.value(), SparseIndex.BB.value()), () -> 0);

        assertEquals(0, a.get(SparseIndex.AA.value()));
        assertEquals(0, a.get(SparseIndex.BB.value()));
        assertEquals(0, a.get(SparseIndex.XX.value()));

        a.values().set(0, -1);

        assertEquals(-1, a.get(SparseIndex.AA.value()));
    }

    @Test
    void mapInit() {
        IndexedArray<Index, Integer> a = IndexedArray.<Index, Integer>builder(Segment.of(Index.A, Index.D))
                .put(Index.A, 0)
                .put(Index.D, 1)
                .put(Index.C, 2)
                .put(Index.B, 3)
                .build();

        assertEquals(0, a.get(Index.A));
        assertEquals(3, a.get(Index.B));
        assertEquals(2, a.get(Index.C));
        assertEquals(1, a.get(Index.D));
    }

    @Test
    void indices() {
        IndexedArray<HundredIndex, Integer> a = IndexedArray.filled(
                Segment.of(HundredIndex.B, HundredIndex.D), () -> 0);
        List<HundredIndex> indices = List.of(HundredIndex.B, HundredIndex.C, HundredIndex.D);
        int pos = 0;
        for (HundredIndex i : a.indices())
            assertEquals(indices.get(pos++), i);
        assertEquals(3, pos);
    }

    @Test
    void builderErrors() {
        IndexedArray.Builder<Index, Integer> builder = IndexedArray.builder(Segment.of(Index.A, Index.B));
        builder.put(Index.A, 0);
        assertThrows(OeException.class, () -> builder.put(Index.A, 1));
        assertThrows(OeException.class, builder::build);
        assertThrows(IndexOutOfBoundsException.class, () -> builder.put(Index.C, 1));
    }

    @Test
    void generateAndAccessors() {
        IndexedArray<Integer, Integer> a = IndexedArray.generate(Segment.of(3, 5), i -> i * 10);
        assertEquals(List.of(30, 40, 50), a.values());
        assertEquals(30, a.front());
        assertEquals(50, a.back());
        a.fill(7);
        assertEquals(List.of(7, 7, 7), a.values());
        assertThrows(IndexOutOfBoundsException.class, () -> a.get(6));
    }
}
