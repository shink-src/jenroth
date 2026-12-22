package org.jenroth.testing.game;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;

/**
 * A list with a couple of methods that make writing tests easier. It compares equal to any list with equal elements.
 *
 * <p>None of the methods tries to be fast, every one of them allocates.
 */
public class AccessibleVector<T> extends AbstractList<T> {
    private final List<T> _data;

    public AccessibleVector() {
        _data = new ArrayList<>();
    }

    /**
     * @param data                          List to view. It's not copied.
     */
    protected AccessibleVector(List<T> data) {
        _data = data;
    }

    public static <T> AccessibleVector<T> copyOf(Collection<? extends T> values) {
        AccessibleVector<T> result = new AccessibleVector<>();
        result.addAll(values);
        return result;
    }

    @Override
    public T get(int index) {
        return _data.get(index);
    }

    @Override
    public int size() {
        return _data.size();
    }

    @Override
    public boolean add(T value) {
        return _data.add(value);
    }

    public T front() {
        return getFirst();
    }

    public T back() {
        return getLast();
    }

    public AccessibleVector<T> frontBack() {
        return copyOf(Arrays.asList(front(), back()));
    }

    /**
     * @return                              {@code back() - front()}. Lists are subtracted element by element. Use
     *                                      {@link #timeDelta} for tapes of {@code Time}.
     */
    public T delta() {
        return calculateDelta(front(), back());
    }

    public AccessibleVector<T> adjacentDeltas() {
        AccessibleVector<T> result = new AccessibleVector<>();
        for (int i = 1; i < size(); i++)
            result.add(calculateDelta(get(i - 1), get(i)));
        return result;
    }

    public static Duration timeDelta(AccessibleVector<Time> values) {
        return values.back().minus(values.front());
    }

    public static AccessibleVector<Duration> adjacentTimeDeltas(AccessibleVector<Time> values) {
        AccessibleVector<Duration> result = new AccessibleVector<>();
        for (int i = 1; i < values.size(); i++)
            result.add(values.get(i).minus(values.get(i - 1)));
        return result;
    }

    public T min() {
        T result = front();
        for (T value : this)
            if (compare(value, result) < 0)
                result = value;
        return result;
    }

    public T max() {
        T result = front();
        for (T value : this)
            if (compare(value, result) > 0)
                result = value;
        return result;
    }

    public AccessibleVector<T> minMax() {
        return copyOf(Arrays.asList(min(), max()));
    }

    /**
     * @return                              Concatenation of the elements, which must be collections.
     */
    @SuppressWarnings("unchecked")
    public <E> AccessibleVector<E> flatten() {
        AccessibleVector<E> result = new AccessibleVector<>();
        for (T chunk : this)
            result.addAll((Collection<E>) chunk);
        return result;
    }

    /**
     * @return                              The {@code subIndex}th element of each element, which must be a list.
     */
    @SuppressWarnings("unchecked")
    public <E> AccessibleVector<E> slice(int subIndex) {
        AccessibleVector<E> result = new AccessibleVector<>();
        for (T chunk : this)
            result.add(((List<E>) chunk).get(subIndex));
        return result;
    }

    /**
     * @return                              Elements with runs of equal values collapsed into one.
     */
    public AccessibleVector<T> unique() {
        AccessibleVector<T> result = new AccessibleVector<>();
        for (T value : this)
            if (result.isEmpty() || !result.back().equals(value))
                result.add(value);
        return result;
    }

    public AccessibleVector<T> filter(Predicate<? super T> filter) {
        AccessibleVector<T> result = new AccessibleVector<>();
        for (T value : this)
            if (filter.test(value))
                result.add(value);
        return result;
    }

    public <R> AccessibleVector<R> map(Function<? super T, ? extends R> mapper) {
        AccessibleVector<R> result = new AccessibleVector<>();
        for (T value : this)
            result.add(mapper.apply(value));
        return result;
    }

    public AccessibleVector<T> reverse() {
        return copyOf(reversed());
    }

    public boolean contains(Predicate<? super T> predicate) {
        return stream().anyMatch(predicate);
    }

    @SafeVarargs
    @SuppressWarnings("varargs")
    public final boolean containsAll(T... values) {
        return containsAll(Arrays.asList(values));
    }

    @SafeVarargs
    @SuppressWarnings("varargs")
    public final boolean containsAny(T... values) {
        return containsAny(Arrays.asList(values));
    }

    public boolean containsAny(Collection<?> values) {
        return values.stream().anyMatch(this::contains);
    }

    public int count(T value) {
        return count((T other) -> other.equals(value));
    }

    public int count(Predicate<? super T> predicate) {
        return (int) stream().filter(predicate).count();
    }

    @SuppressWarnings("unchecked")
    private static <T> int compare(T l, T r) {
        return ((Comparable<T>) l).compareTo(r);
    }

    @SuppressWarnings("unchecked")
    private static <T> T calculateDelta(T l, T r) {
        Object result = switch (l) {
            case Integer value -> (Integer) r - value;
            case Long value -> (Long) r - value;
            case Short value -> (short) ((Short) r - value);
            case Float value -> (Float) r - value;
            case Double value -> (Double) r - value;
            case Duration value -> ((Duration) r).minus(value);
            case AccessibleVector<?> value -> {
                AccessibleVector<?> other = (AccessibleVector<?>) r;
                assert value.size() == other.size();
                AccessibleVector<Object> deltas = new AccessibleVector<>();
                for (int i = 0; i < value.size(); i++)
                    deltas.add(calculateDelta(value.get(i), other.get(i)));
                yield deltas;
            }
            default -> throw new UnsupportedOperationException("Can't compute a delta of " + l.getClass());
        };
        return (T) result;
    }
}
