package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ObjectData_MM7 implements BinaryWritable {
    public static final int SIZE = 56;

    public byte[] nameUnused = new byte[32]; // Object name, not used by the engine, doesn't always match item names.
    public short uObjectID;
    public short uRadius;
    public short uHeight;
    public int uFlags;
    public int uSpriteID;
    public short uLifetime;
    public int uParticleTrailColor32;
    public short uSpeed;
    public int uParticleTrailColorR;
    public int uParticleTrailColorG;
    public int uParticleTrailColorB;
    public byte[] _pad = new byte[3];

    public static ObjectData_MM7 read(BinaryReader reader) {
        ObjectData_MM7 result = new ObjectData_MM7();
        result.nameUnused = reader.bytes(32);
        result.uObjectID = reader.i16();
        result.uRadius = reader.i16();
        result.uHeight = reader.i16();
        result.uFlags = reader.u16();
        result.uSpriteID = reader.u16();
        result.uLifetime = reader.i16();
        result.uParticleTrailColor32 = reader.i32();
        result.uSpeed = reader.i16();
        result.uParticleTrailColorR = reader.u8();
        result.uParticleTrailColorG = reader.u8();
        result.uParticleTrailColorB = reader.u8();
        result._pad = reader.bytes(3);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert nameUnused.length == 32;
        writer.bytes(nameUnused);
        writer.i16(uObjectID);
        writer.i16(uRadius);
        writer.i16(uHeight);
        writer.u16(uFlags);
        writer.u16(uSpriteID);
        writer.i16(uLifetime);
        writer.i32(uParticleTrailColor32);
        writer.i16(uSpeed);
        writer.u8(uParticleTrailColorR);
        writer.u8(uParticleTrailColorG);
        writer.u8(uParticleTrailColorB);
        assert _pad.length == 3;
        writer.bytes(_pad);
    }
}
