package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class PlaneiMm7 implements BinaryWritable {
    public static final int SIZE = 16;

    public Vec3i normal = new Vec3i(); // Fixpoint normal.
    public int dist; // Fixpoint -dot(normal, origin). Plane equation is dot(normal, x) + dist = 0.

    public static PlaneiMm7 read(BinaryReader reader) {
        PlaneiMm7 result = new PlaneiMm7();
        result.normal = reader.vec3i();
        result.dist = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3i(normal);
        writer.i32(dist);
    }
}
