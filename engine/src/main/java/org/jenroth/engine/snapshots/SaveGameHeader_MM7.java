package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class SaveGameHeader_MM7 implements BinaryWritable {
    public static final int SIZE = 0x64;

    public byte[] name = new byte[20]; // Savegame as displayed in the save/load menu.
    public byte[] locationName = new byte[20]; // E.g. "out06.odm".
    public long playingTime;
    public byte[] field_30 = new byte[52];

    public static SaveGameHeader_MM7 read(BinaryReader reader) {
        SaveGameHeader_MM7 result = new SaveGameHeader_MM7();
        result.name = reader.bytes(20);
        result.locationName = reader.bytes(20);
        result.playingTime = reader.i64();
        result.field_30 = reader.bytes(52);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 20;
        writer.bytes(name);
        assert locationName.length == 20;
        writer.bytes(locationName);
        writer.i64(playingTime);
        assert field_30.length == 52;
        writer.bytes(field_30);
    }
}
