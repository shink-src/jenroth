package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3s;

public final class BLVLight_MM7 implements BinaryWritable {
    public static final int SIZE = 16;

    public Vec3s vPosition = new Vec3s();
    public short uRadius;
    public byte uRed;
    public byte uGreen;
    public byte uBlue;
    public byte uType;
    public short uAtributes;
    public short uBrightness;

    public static BLVLight_MM7 read(BinaryReader reader) {
        BLVLight_MM7 result = new BLVLight_MM7();
        result.vPosition = reader.vec3s();
        result.uRadius = reader.i16();
        result.uRed = reader.i8();
        result.uGreen = reader.i8();
        result.uBlue = reader.i8();
        result.uType = reader.i8();
        result.uAtributes = reader.i16();
        result.uBrightness = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3s(vPosition);
        writer.i16(uRadius);
        writer.i8(uRed);
        writer.i8(uGreen);
        writer.i8(uBlue);
        writer.i8(uType);
        writer.i16(uAtributes);
        writer.i16(uBrightness);
    }
}
