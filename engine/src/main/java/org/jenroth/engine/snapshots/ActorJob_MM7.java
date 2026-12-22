package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3s;

public final class ActorJob_MM7 implements BinaryWritable {
    public static final int SIZE = 12;

    public Vec3s pos = new Vec3s();
    public int attributes;
    public int action;
    public int hour;
    public int day;
    public int month;

    public static ActorJob_MM7 read(BinaryReader reader) {
        ActorJob_MM7 result = new ActorJob_MM7();
        result.pos = reader.vec3s();
        result.attributes = reader.u16();
        result.action = reader.u8();
        result.hour = reader.u8();
        result.day = reader.u8();
        result.month = reader.u8();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3s(pos);
        writer.u16(attributes);
        writer.u8(action);
        writer.u8(hour);
        writer.u8(day);
        writer.u8(month);
    }
}
