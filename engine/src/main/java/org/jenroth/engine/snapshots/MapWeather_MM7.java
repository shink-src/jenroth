package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class MapWeather_MM7 implements BinaryWritable {
    public static final int SIZE = 0x30;

    public byte[] skyTextureName = new byte[12]; // Texture name in bitmaps.lod.
    public int weatherFlags; // In MM7 we have only one flag here - for foggy weather.
    public int fogWeakDistance; // Zero if no fog. Otherwise, the distance where stronger fog starts.
    public int fogStrongDistance; // Zero if no fog. Otherwise, the distance where super strong fog starts.
    public byte[] field_2F4 = new byte[24];

    public static MapWeather_MM7 read(BinaryReader reader) {
        MapWeather_MM7 result = new MapWeather_MM7();
        result.skyTextureName = reader.bytes(12);
        result.weatherFlags = reader.i32();
        result.fogWeakDistance = reader.i32();
        result.fogStrongDistance = reader.i32();
        result.field_2F4 = reader.bytes(24);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert skyTextureName.length == 12;
        writer.bytes(skyTextureName);
        writer.i32(weatherFlags);
        writer.i32(fogWeakDistance);
        writer.i32(fogStrongDistance);
        assert field_2F4.length == 24;
        writer.bytes(field_2F4);
    }
}
