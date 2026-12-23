package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class PointerMm7 implements BinaryWritable {
    public static final int SIZE = 4;

    public int value;

    public static PointerMm7 read(BinaryReader reader) {
        PointerMm7 result = new PointerMm7();
        result.value = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(value);
    }
}
