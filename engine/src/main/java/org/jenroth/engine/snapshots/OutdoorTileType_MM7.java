package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class OutdoorTileType_MM7 implements BinaryWritable {
    public static final int SIZE = 4;

    public Tileset_MM7 tileset = new Tileset_MM7(0);
    public int tileId;

    public static OutdoorTileType_MM7 read(BinaryReader reader) {
        OutdoorTileType_MM7 result = new OutdoorTileType_MM7();
        result.tileset = new Tileset_MM7(reader.u16());
        result.tileId = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(tileset.value());
        writer.u16(tileId);
    }
}
