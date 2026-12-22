package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class LevelDecoration_MM7 implements BinaryWritable {
    public static final int SIZE = 32;

    public int uDecorationDescID;
    public int uFlags;
    public Vec3i vPosition = new Vec3i();
    public int _yawAngle;
    public int uCog;
    public int uEventID;
    public int uTriggerRange;
    public short field_1A;
    public short eventVarId;
    public short field_1E;

    public static LevelDecoration_MM7 read(BinaryReader reader) {
        LevelDecoration_MM7 result = new LevelDecoration_MM7();
        result.uDecorationDescID = reader.u16();
        result.uFlags = reader.u16();
        result.vPosition = reader.vec3i();
        result._yawAngle = reader.i32();
        result.uCog = reader.u16();
        result.uEventID = reader.u16();
        result.uTriggerRange = reader.u16();
        result.field_1A = reader.i16();
        result.eventVarId = reader.i16();
        result.field_1E = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(uDecorationDescID);
        writer.u16(uFlags);
        writer.vec3i(vPosition);
        writer.i32(_yawAngle);
        writer.u16(uCog);
        writer.u16(uEventID);
        writer.u16(uTriggerRange);
        writer.i16(field_1A);
        writer.i16(eventVarId);
        writer.i16(field_1E);
    }
}
