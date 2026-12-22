package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ChestData_MM7 implements BinaryWritable {
    public static final int SIZE = 36;

    public byte[] name = new byte[32]; // Chest name, not actually used anywhere by the engine.
    public int width;
    // Supposed chest size in inventory cells. Always 14x10 in mm7 data, which is not valid. Actual
    // chest size is 9x9, and it's hardcoded by `textureId` in the binary.
    public int height;
    // Chest texture id, in mm7 it's a value in [1, 8]. Actual texture is "chestXX" from icons.lod.
    public short textureId;

    public static ChestData_MM7 read(BinaryReader reader) {
        ChestData_MM7 result = new ChestData_MM7();
        result.name = reader.bytes(32);
        result.width = reader.u8();
        result.height = reader.u8();
        result.textureId = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 32;
        writer.bytes(name);
        writer.u8(width);
        writer.u8(height);
        writer.i16(textureId);
    }
}
