package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IndexedBitsetTest {
    private enum Index implements IntEnum {
        A, B, C, D;

        @Override
        public int value() {
            return 1000 + ordinal();
        }
    }

    @Test
    void All() {
        IndexedBitset<Index> a = new IndexedBitset<>(Segment.of(Index.A, Index.D));
        a.set(Index.A, true);
        assertTrue(a.test(Index.A));
        assertFalse(a.test(Index.B));
        a.reset();
        assertFalse(a.test(Index.A));
        a.set();
        assertTrue(a.test(Index.A));
        a.fill(false);
        assertFalse(a.test(Index.A));

        IndexedBitset<Index> b = new IndexedBitset<>(Segment.of(Index.B, Index.B));
        assertThrows(IndexOutOfBoundsException.class, () -> b.test(Index.A));
        assertThrows(IndexOutOfBoundsException.class, () -> b.set(Index.A, true));
        assertThrows(IndexOutOfBoundsException.class, () -> b.test(Index.C));
        assertThrows(IndexOutOfBoundsException.class, () -> b.set(Index.C, true));

        IndexedBitset<Integer> c = new IndexedBitset<>(Segment.of(1, 2));
        assertFalse(c.test(1));
        assertThrows(IndexOutOfBoundsException.class, () -> c.test(0));
    }
}
