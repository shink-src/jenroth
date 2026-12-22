package org.jenroth.library.binary;

import static org.jenroth.library.binary.BinaryExceptions.throwBinarySerializationNoMoreDataError;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.geometry.Vec3s;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;
import org.jenroth.utility.streams.InputStream;

/**
 * Reads little-endian binary data from an {@link InputStream}, the Java replacement for {@code memcpy} into packed
 * structs. Every read fails with an exception if the stream ends before the value does.
 * <p>
 * C++ calls map as follows: {@code deserialize(src, &vector)} is {@link #vector}, {@code tags::presized(n)} is
 * {@link #array(int, BinaryReadable)}, {@code tags::append} is {@link #appendVector} or {@link #appendArray},
 * {@code std::array} is {@link #array(Object[], BinaryReadable)} and {@code tags::nullTerminated} is
 * {@link #nullTerminatedString}.
 */
public class BinaryReader {
    private static final int CHUNK_SIZE = 64 * 1024;
    private static final int MAX_PREALLOCATED_ELEMENTS = 64 * 1024;

    private final InputStream _stream;
    private final byte[] _scratch = new byte[8];
    private final ByteBuffer _scratchBuffer = ByteBuffer.wrap(_scratch).order(ByteOrder.LITTLE_ENDIAN);

    public BinaryReader(InputStream stream) {
        _stream = stream;
    }

    public static BinaryReader of(Blob blob) {
        return new BinaryReader(new BlobInputStream(blob));
    }

    public InputStream stream() {
        return _stream;
    }

    public long position() {
        return _stream.position();
    }

    public byte i8() {
        fill(1, "int8");
        return _scratch[0];
    }

    public int u8() {
        fill(1, "uint8");
        return _scratch[0] & 0xFF;
    }

    public boolean bool() {
        fill(1, "bool");
        return _scratch[0] != 0;
    }

    public short i16() {
        fill(2, "int16");
        return _scratchBuffer.getShort(0);
    }

    public int u16() {
        fill(2, "uint16");
        return _scratchBuffer.getShort(0) & 0xFFFF;
    }

    public int i32() {
        fill(4, "int32");
        return _scratchBuffer.getInt(0);
    }

    /** Use {@link #i32} for values that are used as bits. */
    public long u32() {
        fill(4, "uint32");
        return Integer.toUnsignedLong(_scratchBuffer.getInt(0));
    }

    public long i64() {
        fill(8, "int64");
        return _scratchBuffer.getLong(0);
    }

    public float f32() {
        fill(4, "float");
        return Float.intBitsToFloat(_scratchBuffer.getInt(0));
    }

    public double f64() {
        fill(8, "double");
        return Double.longBitsToDouble(_scratchBuffer.getLong(0));
    }

    public Vec3s vec3s() {
        return new Vec3s(i16(), i16(), i16());
    }

    public Vec3i vec3i() {
        return new Vec3i(i32(), i32(), i32());
    }

    public Vec3f vec3f() {
        return new Vec3f(f32(), f32(), f32());
    }

    /** Reads {@code size} raw bytes, e.g. a {@code std::array<char, N>}. */
    public byte[] bytes(int size) {
        return elements(size, 1, "uint8");
    }

    public void skip(long size) {
        long bytesSkipped = _stream.skip(size);
        if (bytesSkipped != size)
            throwBinarySerializationNoMoreDataError(bytesSkipped, size, "padding");
    }

    public int[] u8Array(int size) {
        byte[] data = elements(size, 1, "uint8");
        int[] result = new int[size];
        for (int i = 0; i < size; i++)
            result[i] = data[i] & 0xFF;
        return result;
    }

    public short[] i16Array(int size) {
        short[] result = new short[size(size)];
        buffer(size, 2, "int16").asShortBuffer().get(result);
        return result;
    }

    public int[] u16Array(int size) {
        ByteBuffer data = buffer(size, 2, "uint16");
        int[] result = new int[size];
        for (int i = 0; i < size; i++)
            result[i] = data.getShort() & 0xFFFF;
        return result;
    }

    public int[] i32Array(int size) {
        int[] result = new int[size(size)];
        buffer(size, 4, "int32").asIntBuffer().get(result);
        return result;
    }

    public long[] u32Array(int size) {
        ByteBuffer data = buffer(size, 4, "uint32");
        long[] result = new long[size];
        for (int i = 0; i < size; i++)
            result[i] = Integer.toUnsignedLong(data.getInt());
        return result;
    }

    public long[] i64Array(int size) {
        long[] result = new long[size(size)];
        buffer(size, 8, "int64").asLongBuffer().get(result);
        return result;
    }

    public float[] f32Array(int size) {
        ByteBuffer data = buffer(size, 4, "float");
        float[] result = new float[size];
        for (int i = 0; i < size; i++)
            result[i] = Float.intBitsToFloat(data.getInt());
        return result;
    }

    /** Reads {@code size} elements, there's no size prefix in the stream. */
    public <T> ArrayList<T> array(int size, BinaryReadable<T> element) {
        ArrayList<T> result = new ArrayList<>(Math.min(size(size), MAX_PREALLOCATED_ELEMENTS));
        appendArray(result, size, element);
        return result;
    }

    /** Fills {@code dst}, there's no size prefix in the stream. */
    public <T> T[] array(T[] dst, BinaryReadable<T> element) {
        for (int i = 0; i < dst.length; i++)
            dst[i] = element.read(this);
        return dst;
    }

    /** Reads a {@code uint32} size prefix followed by that many elements. */
    public <T> ArrayList<T> vector(BinaryReadable<T> element) {
        return array(count(), element);
    }

    public <T> void appendArray(List<T> dst, int size, BinaryReadable<T> element) {
        for (int i = 0; i < size(size); i++)
            dst.add(element.read(this));
    }

    public <T> void appendVector(List<T> dst, BinaryReadable<T> element) {
        appendArray(dst, count(), element);
    }

    /**
     * @return                              The {@code uint32} size prefix of a vector.
     */
    public int count() {
        long size = u32();

        // Best-effort check - number of records required can't be larger than the number of bytes in the stream.
        long left = _stream.size() == -1 ? Long.MAX_VALUE : _stream.size() - _stream.position();
        if (size > left || size > Integer.MAX_VALUE)
            throwBinarySerializationNoMoreDataError(left, size, "vector element");

        return (int) size;
    }

    /** Reads a string up to the next zero byte, which is consumed. Each char is one byte of the data. */
    public String nullTerminatedString() {
        return new String(_stream.readUntil((byte) 0), StandardCharsets.ISO_8859_1);
    }

    private void fill(int size, String typeName) {
        int bytesRead = _stream.read(_scratch, 0, size);
        if (bytesRead != size)
            throwBinarySerializationNoMoreDataError(bytesRead, size, typeName);
    }

    private static int size(int size) {
        if (size < 0)
            throw new OeException("Cannot read {} elements from binary stream", size);
        return size;
    }

    private ByteBuffer buffer(int size, int elementSize, String typeName) {
        return ByteBuffer.wrap(elements(size, elementSize, typeName)).order(ByteOrder.LITTLE_ENDIAN);
    }

    private byte[] elements(int size, int elementSize, String typeName) {
        long bytesExpected = (long) size(size) * elementSize;
        long left = _stream.size() == -1 ? Long.MAX_VALUE : _stream.size() - _stream.position();
        if (bytesExpected > left)
            throwBinarySerializationNoMoreDataError(left % elementSize, elementSize, typeName);

        // The buffer grows as data arrives, so that a garbage size doesn't allocate gigabytes.
        int total = Math.toIntExact(bytesExpected);
        byte[] result = new byte[Math.min(total, _stream.size() == -1 ? CHUNK_SIZE : total)];
        int bytesRead = 0;
        while (true) {
            bytesRead += _stream.read(result, bytesRead, result.length - bytesRead);
            if (bytesRead < result.length)
                throwBinarySerializationNoMoreDataError(bytesRead % elementSize, elementSize, typeName);
            if (result.length == total)
                return result;
            result = Arrays.copyOf(result, (int) Math.min(total, result.length * 2L));
        }
    }
}
