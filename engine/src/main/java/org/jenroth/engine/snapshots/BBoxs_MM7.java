package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BBoxs_MM7 implements BinaryWritable {
    public static final int SIZE = 12;

    public short x1;
    public short x2;
    public short y1;
    public short y2;
    public short z1;
    public short z2;

    public static BBoxs_MM7 read(BinaryReader reader) {
        BBoxs_MM7 result = new BBoxs_MM7();
        result.x1 = reader.i16();
        result.x2 = reader.i16();
        result.y1 = reader.i16();
        result.y2 = reader.i16();
        result.z1 = reader.i16();
        result.z2 = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(x1);
        writer.i16(x2);
        writer.i16(y1);
        writer.i16(y2);
        writer.i16(z1);
        writer.i16(z2);
    }
}
