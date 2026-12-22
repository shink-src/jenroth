package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class SpawnPoint_MM6 implements BinaryWritable {
    public static final int SIZE = 20;

    public Vec3i position = new Vec3i();
    public int radius;
    public int type;
    public int treasureLevelOrMonsterIndex;
    public int attributes;

    public static SpawnPoint_MM6 read(BinaryReader reader) {
        SpawnPoint_MM6 result = new SpawnPoint_MM6();
        result.position = reader.vec3i();
        result.radius = reader.u16();
        result.type = reader.u16();
        result.treasureLevelOrMonsterIndex = reader.u16();
        result.attributes = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3i(position);
        writer.u16(radius);
        writer.u16(type);
        writer.u16(treasureLevelOrMonsterIndex);
        writer.u16(attributes);
    }
}
