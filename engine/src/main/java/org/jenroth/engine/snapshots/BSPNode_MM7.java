package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BSPNode_MM7 implements BinaryWritable {
    public static final int SIZE = 8;

    public short uFront;
    public short uBack;
    public short uBSPFaceIDOffset;
    public short uNumBSPFaces;

    public static BSPNode_MM7 read(BinaryReader reader) {
        BSPNode_MM7 result = new BSPNode_MM7();
        result.uFront = reader.i16();
        result.uBack = reader.i16();
        result.uBSPFaceIDOffset = reader.i16();
        result.uNumBSPFaces = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(uFront);
        writer.i16(uBack);
        writer.i16(uBSPFaceIDOffset);
        writer.i16(uNumBSPFaces);
    }
}
