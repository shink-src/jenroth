package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVHeader_MM7 implements BinaryWritable {
    public static final int SIZE = 136;

    public byte[] field_0 = new byte[104];
    public int faceDataSizeBytes;
    public int sectorDataSizeBytes;
    public int sectorLightDataSizeBytes;
    public int doorsDataSizeBytes;
    public byte[] field_78 = new byte[16];

    public static BLVHeader_MM7 read(BinaryReader reader) {
        BLVHeader_MM7 result = new BLVHeader_MM7();
        result.field_0 = reader.bytes(104);
        result.faceDataSizeBytes = reader.i32();
        result.sectorDataSizeBytes = reader.i32();
        result.sectorLightDataSizeBytes = reader.i32();
        result.doorsDataSizeBytes = reader.i32();
        result.field_78 = reader.bytes(16);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert field_0.length == 104;
        writer.bytes(field_0);
        writer.i32(faceDataSizeBytes);
        writer.i32(sectorDataSizeBytes);
        writer.i32(sectorLightDataSizeBytes);
        writer.i32(doorsDataSizeBytes);
        assert field_78.length == 16;
        writer.bytes(field_78);
    }
}
