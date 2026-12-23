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
    private final Segment<K> indices;
    private final Object[] data;

    private IndexedArray(Segment<K> indices) {
        assert !indices.isEmpty();
        this.indices = indices;
        data = new Object[indices.size()];
    }

    /**
     * @param indices                       Range of indices.
     * @param fill                          Creates each element, the analog of {@code = {{}}} value initialization.
     * @return                              New array.
     */
    public static <K, V> IndexedArray<K, V> filled(Segment<K> indices, Supplier<? extends V> fill) {
        IndexedArray<K, V> result = new IndexedArray<>(indices);
        for (int i = 0; i < result.data.length; i++)
            result.data[i] = fill.get();
        return result;
    }

    /**
     * @param indices                       Range of indices.
     * @param initializer                   Creates the element for each index.
     * @return                              New array.
     */
    public static <K, V> IndexedArray<K, V> generate(Segment<K> indices, Function<? super K, ? extends V> initializer) {
        IndexedArray<K, V> result = new IndexedArray<>(indices);
        for (int i = 0; i < result.data.length; i++)
            result.data[i] = initializer.apply(indices.get(i));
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
        return indices;
    }

    public int size() {
        return data.length;
    }

    @SuppressWarnings("unchecked")
    public V get(K key) {
        return (V) data[indices.indexOf(key)];
    }

    public void set(K key, V value) {
        data[indices.indexOf(key)] = value;
    }

    public void fill(V value) {
        Arrays.fill(data, value);
    }

    public V front() {
        return get(indices.front());
    }

    public V back() {
        return get(indices.back());
    }

    /** Mutable list view of the elements in index order. */
    public List<V> values() {
        return new AbstractList<>() {
            @Override
            @SuppressWarnings("unchecked")
            public V get(int index) {
                return (V) data[index];
            }

            @Override
            @SuppressWarnings("unchecked")
            public V set(int index, V element) {
                V result = (V) data[index];
                data[index] = element;
                return result;
            }

            @Override
            public int size() {
                return data.length;
            }
        };
    }

    @Override
    public Iterator<V> iterator() {
        return values().iterator();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IndexedArray<?, ?> array && Arrays.equals(data, array.data);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(data);
    }

    @Override
    public String toString() {
        return Arrays.toString(data);
    }

    public static final class Builder<K, V> {
        private final Segment<K> indices;
        private final Map<Integer, V> values = new LinkedHashMap<>();

        private Builder(Segment<K> indices) {
            this.indices = indices;
        }

        public Builder<K, V> put(K key, V value) {
            int index = indices.indexOf(key);
            if (values.containsKey(index))
                throw new OeException("Duplicate IndexedArray key {}", key);
            values.put(index, value);
            return this;
        }

        public IndexedArray<K, V> build() {
            if (values.size() != indices.size())
                throw new OeException("IndexedArray initializer has {} entries, expected {}",
                        values.size(), indices.size());
            IndexedArray<K, V> result = new IndexedArray<>(indices);
            values.forEach((index, value) -> result.data[index] = value);
            return result;
        }
    }
}
