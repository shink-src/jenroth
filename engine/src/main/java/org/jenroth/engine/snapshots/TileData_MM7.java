package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class TileData_MM7 implements BinaryWritable {
    public static final int SIZE = 26;

    public byte[] textureName = new byte[16]; // E.g. "dirttyl", texture name in bitmaps.lod.
    public int tileId; // Seems to be always 0 in mm7 data files.
    public int bitmapId; // Also seems to be always 0.
    public Tileset_MM7 tileset = new Tileset_MM7(0);
    public TileVariant_MM7 variant = new TileVariant_MM7(0);
    public int flags;

    public static TileData_MM7 read(BinaryReader reader) {
        TileData_MM7 result = new TileData_MM7();
        result.textureName = reader.bytes(16);
        result.tileId = reader.u16();
        result.bitmapId = reader.u16();
        result.tileset = new Tileset_MM7(reader.u16());
        result.variant = new TileVariant_MM7(reader.u16());
        result.flags = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert textureName.length == 16;
        writer.bytes(textureName);
        writer.u16(tileId);
        writer.u16(bitmapId);
        writer.u16(tileset.value());
        writer.u16(variant.value());
        writer.u16(flags);
    }
}
