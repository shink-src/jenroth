package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LocationInfoMm7 implements BinaryWritable {
    public static final int SIZE = 16;

    public int respawnCount;
    public int lastRespawnDay;
    public int reputation;
    public int alertStatus;

    public static LocationInfoMm7 read(BinaryReader reader) {
        LocationInfoMm7 result = new LocationInfoMm7();
        result.respawnCount = reader.i32();
        result.lastRespawnDay = reader.i32();
        result.reputation = reader.i32();
        result.alertStatus = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(respawnCount);
        writer.i32(lastRespawnDay);
        writer.i32(reputation);
        writer.i32(alertStatus);
    }
}
