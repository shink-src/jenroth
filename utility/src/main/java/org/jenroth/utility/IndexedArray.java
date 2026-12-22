package org.jenroth.utility;

import java.util.AbstractList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Array indexed by an enum or an integer range, the port of C++ {@code IndexedArray<T, FirstIndex, LastIndex>}.
 *
 * @param <K>                               Index type.
 * @param <V>                               Element type.
 */
public final class IndexedArray<K, V> implements Iterable<V> {
    private final Segment<K> _indices;
    private final Object[] _data;

    private IndexedArray(Segment<K> indices) {
        assert !indices.isEmpty();
        _indices = indices;
        _data = new Object[indices.size()];
    }

    /**
     * @param indices                       Range of indices.
     * @param fill                          Creates each element, the analog of {@code = {{}}} value initialization.
     * @return                              New array.
     */
    public static <K, V> IndexedArray<K, V> filled(Segment<K> indices, Supplier<? extends V> fill) {
        IndexedArray<K, V> result = new IndexedArray<>(indices);
        for (int i = 0; i < result._data.length; i++)
            result._data[i] = fill.get();
        return result;
    }

    /**
     * @param indices                       Range of indices.
     * @param initializer                   Creates the element for each index.
     * @return                              New array.
     */
    public static <K, V> IndexedArray<K, V> generate(Segment<K> indices, Function<? super K, ? extends V> initializer) {
        IndexedArray<K, V> result = new IndexedArray<>(indices);
        for (int i = 0; i < result._data.length; i++)
            result._data[i] = initializer.apply(indices.get(i));
        return result;
    }

    /**
     * Map-like initialization. Every index must be given exactly once.
     *
     * @param indices                       Range of indices.
     * @return                              Builder for the array.
     */
    public static <K, V> Builder<K, V> builder(Segment<K> indices) {
        return new Builder<>(indices);
    }

    public Segment<K> indices() {
        return _indices;
    }

    public int size() {
        return _data.length;
    }

    @SuppressWarnings("unchecked")
    public V get(K key) {
        return (V) _data[_indices.indexOf(key)];
    }

    public void set(K key, V value) {
        _data[_indices.indexOf(key)] = value;
    }

    public void fill(V value) {
        Arrays.fill(_data, value);
    }

    public V front() {
        return get(_indices.front());
    }

    public V back() {
        return get(_indices.back());
    }

    /** Mutable list view of the elements in index order. */
    public List<V> values() {
        return new AbstractList<>() {
            @Override
            @SuppressWarnings("unchecked")
            public V get(int index) {
                return (V) _data[index];
            }

            @Override
            @SuppressWarnings("unchecked")
            public V set(int index, V element) {
                V result = (V) _data[index];
                _data[index] = element;
                return result;
            }

            @Override
            public int size() {
                return _data.length;
            }
        };
    }

    @Override
    public Iterator<V> iterator() {
        return values().iterator();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IndexedArray<?, ?> array && Arrays.equals(_data, array._data);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(_data);
    }

    @Override
    public String toString() {
        return Arrays.toString(_data);
    }

    public static final class Builder<K, V> {
        private final Segment<K> _indices;
        private final Map<Integer, V> _values = new LinkedHashMap<>();

        private Builder(Segment<K> indices) {
            _indices = indices;
        }

        public Builder<K, V> put(K key, V value) {
            int index = _indices.indexOf(key);
            if (_values.containsKey(index))
                throw new OeException("Duplicate IndexedArray key {}", key);
            _values.put(index, value);
            return this;
        }

        public IndexedArray<K, V> build() {
            if (_values.size() != _indices.size())
                throw new OeException("IndexedArray initializer has {} entries, expected {}",
                        _values.size(), _indices.size());
            IndexedArray<K, V> result = new IndexedArray<>(_indices);
            _values.forEach((index, value) -> result._data[index] = value);
            return result;
        }
    }
}
