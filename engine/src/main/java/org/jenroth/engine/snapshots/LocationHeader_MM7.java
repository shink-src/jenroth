package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LocationHeader_MM7 implements BinaryWritable {
    public static final int SIZE = 40;

    public LocationInfo_MM7 info = new LocationInfo_MM7();
    // Outdoor: total number of faces in all bmodels in the level. Indoor: total number of faces in the level.
    public int totalFacesCount;
    public int decorationCount;
    public int bmodelCount;
    public int field_1C;
    public int field_20;
    public int field_24;

    public static LocationHeader_MM7 read(BinaryReader reader) {
        LocationHeader_MM7 result = new LocationHeader_MM7();
        result.info = LocationInfo_MM7.read(reader);
        result.totalFacesCount = reader.i32();
        result.decorationCount = reader.i32();
        result.bmodelCount = reader.i32();
        result.field_1C = reader.i32();
        result.field_20 = reader.i32();
        result.field_24 = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        info.write(writer);
        writer.i32(totalFacesCount);
        writer.i32(decorationCount);
        writer.i32(bmodelCount);
        writer.i32(field_1C);
        writer.i32(field_20);
        writer.i32(field_24);
    }
}
