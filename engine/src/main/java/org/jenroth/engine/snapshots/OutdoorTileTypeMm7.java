package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class OutdoorTileTypeMm7 implements BinaryWritable {
    public static final int SIZE = 4;

    public TilesetMm7 tileset = new TilesetMm7(0);
    public int tileId;

    public static OutdoorTileTypeMm7 read(BinaryReader reader) {
        OutdoorTileTypeMm7 result = new OutdoorTileTypeMm7();
        result.tileset = new TilesetMm7(reader.u16());
        result.tileId = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(tileset.value());
        writer.u16(tileId);
    }
}
