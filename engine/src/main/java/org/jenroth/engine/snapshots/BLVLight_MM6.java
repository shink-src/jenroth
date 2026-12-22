package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3s;

public final class BLVLight_MM6 implements BinaryWritable {
    public static final int SIZE = 12;

    public Vec3s vPosition = new Vec3s();
    public short uRadius;
    public short uAttributes;
    public int uBrightness;

    public static BLVLight_MM6 read(BinaryReader reader) {
        BLVLight_MM6 result = new BLVLight_MM6();
        result.vPosition = reader.vec3s();
        result.uRadius = reader.i16();
        result.uAttributes = reader.i16();
        result.uBrightness = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3s(vPosition);
        writer.i16(uRadius);
        writer.i16(uAttributes);
        writer.u16(uBrightness);
    }
}
