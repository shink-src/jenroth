package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVMapOutline_MM7 implements BinaryWritable {
    public static final int SIZE = 12;

    public int uVertex1ID;
    public int uVertex2ID;
    public int uFace1ID;
    public int uFace2ID;
    public short sZ;
    public int uFlags;

    public static BLVMapOutline_MM7 read(BinaryReader reader) {
        BLVMapOutline_MM7 result = new BLVMapOutline_MM7();
        result.uVertex1ID = reader.u16();
        result.uVertex2ID = reader.u16();
        result.uFace1ID = reader.u16();
        result.uFace2ID = reader.u16();
        result.sZ = reader.i16();
        result.uFlags = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(uVertex1ID);
        writer.u16(uVertex2ID);
        writer.u16(uFace1ID);
        writer.u16(uFace2ID);
        writer.i16(sZ);
        writer.u16(uFlags);
    }
}
