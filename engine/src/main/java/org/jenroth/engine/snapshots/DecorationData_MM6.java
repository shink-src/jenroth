package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public class DecorationData_MM6 implements BinaryWritable {
    public static final int SIZE = 80;

    public byte[] internalName = new byte[32]; // Internal name of the decoration (e.g. "dec03").
    public byte[] hint = new byte[32];
    public short uType;
    public int uDecorationHeight;
    public short uRadius;
    public short uLightRadius;
    public int uSpriteID;
    public int uFlags;
    public short uSoundID;
    public short _pad;

    public static DecorationData_MM6 read(BinaryReader reader) {
        DecorationData_MM6 result = new DecorationData_MM6();
        result.readFields(reader);
        return result;
    }

    protected void readFields(BinaryReader reader) {
        this.internalName = reader.bytes(32);
        this.hint = reader.bytes(32);
        this.uType = reader.i16();
        this.uDecorationHeight = reader.u16();
        this.uRadius = reader.i16();
        this.uLightRadius = reader.i16();
        this.uSpriteID = reader.u16();
        this.uFlags = reader.u16();
        this.uSoundID = reader.i16();
        this._pad = reader.i16();
    }

    @Override
    public void write(BinaryWriter writer) {
        writeFields(writer);
    }

    protected void writeFields(BinaryWriter writer) {
        assert internalName.length == 32;
        writer.bytes(internalName);
        assert hint.length == 32;
        writer.bytes(hint);
        writer.i16(uType);
        writer.u16(uDecorationHeight);
        writer.i16(uRadius);
        writer.i16(uLightRadius);
        writer.u16(uSpriteID);
        writer.u16(uFlags);
        writer.i16(uSoundID);
        writer.i16(_pad);
    }
}
