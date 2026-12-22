package org.jenroth.utility;

import java.util.BitSet;

/**
 * Bitset indexed by an enum or an integer range, the port of C++ {@code IndexedBitset<FirstIndex, LastIndex>}.
 *
 * @param <K>                               Index type.
 */
public final class IndexedBitset<K> {
    private final Segment<K> _indices;
    private final BitSet _bitset;

    public IndexedBitset(Segment<K> indices) {
        assert !indices.isEmpty();
        _indices = indices;
        _bitset = new BitSet(indices.size());
    }

    public Segment<K> indices() {
        return _indices;
    }

    public int size() {
        return _indices.size();
    }

    public void fill(boolean value) {
        if (value) {
            set();
        } else {
            reset();
        }
    }

    public void set() {
        _bitset.set(0, size());
    }

    public void reset() {
        _bitset.clear();
    }

    public void reset(K index) {
        set(index, false);
    }

    public void set(K index) {
        set(index, true);
    }

    public void set(K index, boolean value) {
        _bitset.set(_indices.indexOf(index), value);
    }

    public boolean test(K index) {
        return _bitset.get(_indices.indexOf(index));
    }

    public IndexedBitset<K> copy() {
        IndexedBitset<K> result = new IndexedBitset<>(_indices);
        result._bitset.or(_bitset);
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IndexedBitset<?> bitset
                && _indices.equals(bitset._indices) && _bitset.equals(bitset._bitset);
    }

    @Override
    public int hashCode() {
        return _bitset.hashCode();
    }
}
