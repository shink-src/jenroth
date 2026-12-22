package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class Pointer_MM7 implements BinaryWritable {
    public static final int SIZE = 4;

    public int value;

    public static Pointer_MM7 read(BinaryReader reader) {
        Pointer_MM7 result = new Pointer_MM7();
        result.value = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(value);
    }
}
