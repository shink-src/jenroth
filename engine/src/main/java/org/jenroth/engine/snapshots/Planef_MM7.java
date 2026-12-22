package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3f;

public final class Planef_MM7 implements BinaryWritable {
    public static final int SIZE = 16;

    public Vec3f normal = new Vec3f();
    public float dist;

    public static Planef_MM7 read(BinaryReader reader) {
        Planef_MM7 result = new Planef_MM7();
        result.normal = reader.vec3f();
        result.dist = reader.f32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3f(normal);
        writer.f32(dist);
    }
}
