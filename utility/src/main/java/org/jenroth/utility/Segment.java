package org.jenroth.utility;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Inclusive range of integers or enum values, the port of C++ {@code Segment<T>}. Iterating walks every integer from
 * first to last.
 *
 * @param <T>                               Element type.
 */
public final class Segment<T> implements Iterable<T> {
    private final int _first;
    private final int _last;
    private final IntFunction<T> _fromInt;
    private final ToIntFunction<T> _toInt;

    private Segment(int first, int last, IntFunction<T> fromInt, ToIntFunction<T> toInt) {
        _first = first;
        _last = last;
        _fromInt = fromInt;
        _toInt = toInt;
    }

    public static Segment<Integer> of(int first, int last) {
        return new Segment<>(first, last, Integer::valueOf, Integer::intValue);
    }

    public static <E extends Enum<E> & IntEnum> Segment<E> of(E first, E last) {
        Class<E> type = first.getDeclaringClass();
        return new Segment<>(first.value(), last.value(), value -> IntEnum.of(type, value), IntEnum::value);
    }

    /**
     * @param first                         First value.
     * @param last                          Last value.
     * @param factory                       Creates an element from its integer value, for records used as enums.
     * @return                              Segment over {@code [first, last]}.
     */
    public static <T extends IntEnum> Segment<T> of(T first, T last, IntFunction<T> factory) {
        return new Segment<>(first.value(), last.value(), factory, IntEnum::value);
    }

    /** The default constructed C++ segment. */
    public static <T> Segment<T> empty() {
        return new Segment<>(1, 0, null, null);
    }

    public T front() {
        return get(0);
    }

    public T back() {
        return get(size() - 1);
    }

    public T get(int index) {
        assert index >= 0 && index < size();
        return _fromInt.apply(_first + index);
    }

    public boolean contains(T value) {
        if (isEmpty())
            return false;
        int intValue = _toInt.applyAsInt(value);
        return _first <= intValue && intValue <= _last;
    }

    /**
     * @param value                         Value in this segment.
     * @return                              Offset of the value from the first one.
     * @throws IndexOutOfBoundsException    If the value isn't in the segment.
     */
    public int indexOf(T value) {
        if (!contains(value))
            throw new IndexOutOfBoundsException("Value " + value + " is outside of the segment " + this);
        return _toInt.applyAsInt(value) - _first;
    }

    public int size() {
        return Math.max(0, _last - _first + 1);
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    /** Integer values of the elements. */
    public IntStream intValues() {
        return IntStream.rangeClosed(_first, _last);
    }

    public Stream<T> stream() {
        return intValues().mapToObj(_fromInt);
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int _pos = _first;

            @Override
            public boolean hasNext() {
                return _pos <= _last;
            }

            @Override
            public T next() {
                if (!hasNext())
                    throw new NoSuchElementException();
                return _fromInt.apply(_pos++);
            }
        };
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Segment<?> segment && _first == segment._first && _last == segment._last;
    }

    @Override
    public int hashCode() {
        return 31 * _first + _last;
    }

    @Override
    public String toString() {
        return "[" + _first + ", " + _last + "]";
    }
}
