package org.jenroth.library.binary;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.function.BiConsumer;

import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.geometry.Vec3s;
import org.jenroth.utility.streams.OutputStream;

/**
 * Writes little-endian binary data into an {@link OutputStream}, the counterpart of {@link BinaryReader}.
 * <p>
 * C++ calls map as follows: {@code serialize(vector, dst)} is {@code vector}, {@code tags::unsized} and
 * {@code std::array} are {@code elements}.
 */
public class BinaryWriter {
    private final OutputStream _stream;
    private final byte[] _scratch = new byte[8];
    private final ByteBuffer _scratchBuffer = ByteBuffer.wrap(_scratch).order(ByteOrder.LITTLE_ENDIAN);

    public BinaryWriter(OutputStream stream) {
        _stream = stream;
    }

    public OutputStream stream() {
        return _stream;
    }

    public long position() {
        return _stream.position();
    }

    public void i8(int value) {
        _scratch[0] = (byte) value;
        _stream.write(_scratch, 0, 1);
    }

    public void u8(int value) {
        i8(value);
    }

    public void bool(boolean value) {
        i8(value ? 1 : 0);
    }

    public void i16(int value) {
        _scratchBuffer.putShort(0, (short) value);
        _stream.write(_scratch, 0, 2);
    }

    public void u16(int value) {
        i16(value);
    }

    public void i32(int value) {
        _scratchBuffer.putInt(0, value);
        _stream.write(_scratch, 0, 4);
    }

    public void u32(long value) {
        i32((int) value);
    }

    public void i64(long value) {
        _scratchBuffer.putLong(0, value);
        _stream.write(_scratch, 0, 8);
    }

    public void f32(float value) {
        i32(Float.floatToRawIntBits(value));
    }

    public void f64(double value) {
        i64(Double.doubleToRawLongBits(value));
    }

    public void vec3s(Vec3s value) {
        i16(value.x());
        i16(value.y());
        i16(value.z());
    }

    public void vec3i(Vec3i value) {
        i32(value.x());
        i32(value.y());
        i32(value.z());
    }

    public void vec3f(Vec3f value) {
        f32(value.x());
        f32(value.y());
        f32(value.z());
    }

    public void bytes(byte[] data) {
        _stream.write(data);
    }

    public void bytes(byte[] data, int offset, int size) {
        _stream.write(data, offset, size);
    }

    public void zeros(int size) {
        _stream.write(new byte[size]);
    }

    public void u8Array(int[] values) {
        for (int value : values)
            u8(value);
    }

    public void i16Array(short[] values) {
        for (short value : values)
            i16(value);
    }

    public void u16Array(int[] values) {
        for (int value : values)
            u16(value);
    }

    public void i32Array(int[] values) {
        for (int value : values)
            i32(value);
    }

    public void u32Array(long[] values) {
        for (long value : values)
            u32(value);
    }

    public void i64Array(long[] values) {
        for (long value : values)
            i64(value);
    }

    public void f32Array(float[] values) {
        for (float value : values)
            f32(value);
    }

    /** Writes the elements without a size prefix. */
    public <T extends BinaryWritable> void elements(List<T> values) {
        for (T value : values)
            value.write(this);
    }

    public <T extends BinaryWritable> void elements(T[] values) {
        for (T value : values)
            value.write(this);
    }

    public <T> void elements(List<T> values, BiConsumer<BinaryWriter, ? super T> element) {
        for (T value : values)
            element.accept(this, value);
    }

    /** Writes a {@code uint32} size prefix followed by the elements. */
    public <T extends BinaryWritable> void vector(List<T> values) {
        u32(values.size());
        elements(values);
    }

    public <T extends BinaryWritable> void vector(T[] values) {
        u32(values.length);
        elements(values);
    }

    public <T> void vector(List<T> values, BiConsumer<BinaryWriter, ? super T> element) {
        u32(values.size());
        elements(values, element);
    }
}
