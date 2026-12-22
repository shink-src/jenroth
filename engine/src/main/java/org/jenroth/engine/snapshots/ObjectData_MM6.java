package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ObjectData_MM6 implements BinaryWritable {
    public static final int SIZE = 52;

    public byte[] nameUnused = new byte[32];
    public short uObjectID;
    public short uRadius;
    public short uHeight;
    public short uFlags;
    public int uSpriteID;
    public short uLifetime;
    public int uParticleTrailColor16;
    public short uSpeed;
    public int uParticleTrailColorR;
    public int uParticleTrailColorG;
    public int uParticleTrailColorB;
    public byte _pad;

    public static ObjectData_MM6 read(BinaryReader reader) {
        ObjectData_MM6 result = new ObjectData_MM6();
        result.nameUnused = reader.bytes(32);
        result.uObjectID = reader.i16();
        result.uRadius = reader.i16();
        result.uHeight = reader.i16();
        result.uFlags = reader.i16();
        result.uSpriteID = reader.u16();
        result.uLifetime = reader.i16();
        result.uParticleTrailColor16 = reader.u16();
        result.uSpeed = reader.i16();
        result.uParticleTrailColorR = reader.u8();
        result.uParticleTrailColorG = reader.u8();
        result.uParticleTrailColorB = reader.u8();
        result._pad = reader.i8();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert nameUnused.length == 32;
        writer.bytes(nameUnused);
        writer.i16(uObjectID);
        writer.i16(uRadius);
        writer.i16(uHeight);
        writer.i16(uFlags);
        writer.u16(uSpriteID);
        writer.i16(uLifetime);
        writer.u16(uParticleTrailColor16);
        writer.i16(uSpeed);
        writer.u8(uParticleTrailColorR);
        writer.u8(uParticleTrailColorG);
        writer.u8(uParticleTrailColorB);
        writer.i8(_pad);
    }
}
