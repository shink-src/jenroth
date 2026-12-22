package org.jenroth.library.snapshots;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IndexedBitset;
import org.jenroth.utility.Segment;

/**
 * Generic conversions between runtime values and their on-disk representation. {@code snapshot} converts towards the
 * disk, {@code reconstruct} converts back.
 * <p>
 * The element converters are usually method references to the {@code snapshot} and {@code reconstruct} overloads of
 * the element type. Identity copies and {@code tags::cast} are plain Java assignments and casts.
 */
public final class CommonSnapshots {
    private CommonSnapshots() {}

    //
    // std::string to/from std::array<char, N> support. Each char of the string is one byte of the data.
    //

    /** Fills {@code dst} with the string, zero padded and always zero terminated. */
    public static void snapshot(String src, byte[] dst) {
        byte[] data = src.getBytes(StandardCharsets.ISO_8859_1);
        int size = Math.min(data.length, dst.length - 1);
        System.arraycopy(data, 0, dst, 0, size);
        Arrays.fill(dst, size, dst.length, (byte) 0);
    }

    public static String reconstruct(byte[] src) {
        int size = 0;
        while (size < src.length && src[size] != 0)
            size++;
        return new String(src, 0, size, StandardCharsets.ISO_8859_1);
    }

    //
    // std::vector and std::deque support, the destination is replaced.
    //

    public static <S, D> void snapshot(List<S> src, List<D> dst, Supplier<? extends D> factory,
                                       BiConsumer<? super S, ? super D> element) {
        convert(src, dst, factory, element);
    }

    public static <S, D> void reconstruct(List<S> src, List<D> dst, Supplier<? extends D> factory,
                                          BiConsumer<? super S, ? super D> element) {
        convert(src, dst, factory, element);
    }

    public static <S, D> void snapshot(List<S> src, List<D> dst, Function<? super S, ? extends D> element) {
        convert(src, dst, element);
    }

    public static <S, D> void reconstruct(List<S> src, List<D> dst, Function<? super S, ? extends D> element) {
        convert(src, dst, element);
    }

    //
    // std::array support, both arrays already hold the elements.
    //

    public static <S, D> void snapshot(S[] src, D[] dst, BiConsumer<? super S, ? super D> element) {
        convert(src, dst, element);
    }

    public static <S, D> void reconstruct(S[] src, D[] dst, BiConsumer<? super S, ? super D> element) {
        convert(src, dst, element);
    }

    //
    // IndexedArray support.
    //

    public static <K, S, D> void snapshot(IndexedArray<K, S> src, D[] dst, BiConsumer<? super S, ? super D> element) {
        snapshot(src, dst, src.indices(), element);
    }

    public static <K, S, D> void reconstruct(S[] src, IndexedArray<K, D> dst,
                                             BiConsumer<? super S, ? super D> element) {
        reconstruct(src, dst, dst.indices(), element);
    }

    /** Converts only the {@code segment} of the indexed array, the port of {@code tags::segment<First, Last>}. */
    public static <K, S, D> void snapshot(IndexedArray<K, S> src, D[] dst, Segment<K> segment,
                                          BiConsumer<? super S, ? super D> element) {
        assert segment.size() == dst.length;
        int i = 0;
        for (K index : segment)
            element.accept(src.get(index), dst[i++]);
    }

    public static <K, S, D> void reconstruct(S[] src, IndexedArray<K, D> dst, Segment<K> segment,
                                             BiConsumer<? super S, ? super D> element) {
        assert segment.size() == src.length;
        int i = 0;
        for (K index : segment)
            element.accept(src[i++], dst.get(index));
    }

    //
    // IndexedBitset support. MM7 stores the first index in the most significant bit, the port of tags::reverseBits.
    //

    public static <K> void snapshot(IndexedBitset<K> src, byte[] dst) {
        assert dst.length * 8 == src.size();

        Arrays.fill(dst, (byte) 0);
        int i = 0;
        for (K index : src.indices()) {
            if (src.test(index))
                dst[i / 8] |= (byte) (1 << (7 - i % 8));
            i++;
        }
    }

    public static <K> void reconstruct(byte[] src, IndexedBitset<K> dst) {
        assert src.length * 8 == dst.size();

        int i = 0;
        for (K index : dst.indices()) {
            dst.set(index, ((src[i / 8] >> (7 - i % 8)) & 1) != 0);
            i++;
        }
    }

    private static <S, D> void convert(List<S> src, List<D> dst, Supplier<? extends D> factory,
                                       BiConsumer<? super S, ? super D> element) {
        dst.clear();
        for (S value : src) {
            D result = factory.get();
            element.accept(value, result);
            dst.add(result);
        }
    }

    private static <S, D> void convert(List<S> src, List<D> dst, Function<? super S, ? extends D> element) {
        dst.clear();
        for (S value : src)
            dst.add(element.apply(value));
    }

    private static <S, D> void convert(S[] src, D[] dst, BiConsumer<? super S, ? super D> element) {
        assert src.length == dst.length;
        for (int i = 0; i < src.length; i++)
            element.accept(src[i], dst[i]);
    }
}
