package org.jenroth.utility;

import java.util.BitSet;

/**
 * Bitset indexed by an enum or an integer range, the port of C++ {@code IndexedBitset<FirstIndex, LastIndex>}.
 *
 * @param <K>                               Index type.
 */
public final class IndexedBitset<K> {
    private final Segment<K> indices;
    private final BitSet bitset;

    public IndexedBitset(Segment<K> indices) {
        assert !indices.isEmpty();
        this.indices = indices;
        bitset = new BitSet(indices.size());
    }

    public Segment<K> indices() {
        return indices;
    }

    public int size() {
        return indices.size();
    }

    public void fill(boolean value) {
        if (value) {
            set();
        } else {
            reset();
        }
    }

    public void set() {
        bitset.set(0, size());
    }

    public void reset() {
        bitset.clear();
    }

    public void reset(K index) {
        set(index, false);
    }

    public void set(K index) {
        set(index, true);
    }

    public void set(K index, boolean value) {
        bitset.set(indices.indexOf(index), value);
    }

    public boolean test(K index) {
        return bitset.get(indices.indexOf(index));
    }

    public IndexedBitset<K> copy() {
        IndexedBitset<K> result = new IndexedBitset<>(indices);
        result.bitset.or(bitset);
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IndexedBitset<?> bitset
                && indices.equals(bitset.indices) && this.bitset.equals(bitset.bitset);
    }

    @Override
    public int hashCode() {
        return bitset.hashCode();
    }
}
