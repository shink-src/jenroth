package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class SpawnPoint_MM7 implements BinaryWritable {
    public static final int SIZE = 24;

    public Vec3i position = new Vec3i();
    public int radius; // Unused in OE.
    public int type; // Item or actor.
    public int treasureLevelOrMonsterIndex; // Item treasure level, or 1 to 12 for an actor's encounter and tier.
    public int attributes; // Bit 0 is `SpawnPoint::spawnsOnAlert`.
    public int group;

    public static SpawnPoint_MM7 read(BinaryReader reader) {
        SpawnPoint_MM7 result = new SpawnPoint_MM7();
        result.position = reader.vec3i();
        result.radius = reader.u16();
        result.type = reader.u16();
        result.treasureLevelOrMonsterIndex = reader.u16();
        result.attributes = reader.u16();
        result.group = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.vec3i(position);
        writer.u16(radius);
        writer.u16(type);
        writer.u16(treasureLevelOrMonsterIndex);
        writer.u16(attributes);
        writer.i32(group);
    }
}
