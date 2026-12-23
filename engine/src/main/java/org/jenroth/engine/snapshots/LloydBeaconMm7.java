package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LloydBeaconMm7 implements BinaryWritable {
    public static final int SIZE = 0x1C;

    public long beaconTime;
    public int partyPosX;
    public int partyPosY;
    public int partyPosZ;
    public short partyViewYaw;
    public short partyViewPitch;
    public int field_18;
    // This one is convoluted - sane people would have stored a map id here,
    // but what we have here instead is the index of the map in games.lod.
    public int mapIndexInGamesLod;

    public static LloydBeaconMm7 read(BinaryReader reader) {
        LloydBeaconMm7 result = new LloydBeaconMm7();
        result.beaconTime = reader.i64();
        result.partyPosX = reader.i32();
        result.partyPosY = reader.i32();
        result.partyPosZ = reader.i32();
        result.partyViewYaw = reader.i16();
        result.partyViewPitch = reader.i16();
        result.field_18 = reader.u16();
        result.mapIndexInGamesLod = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i64(beaconTime);
        writer.i32(partyPosX);
        writer.i32(partyPosY);
        writer.i32(partyPosZ);
        writer.i16(partyViewYaw);
        writer.i16(partyViewPitch);
        writer.u16(field_18);
        writer.u16(mapIndexInGamesLod);
    }
}
