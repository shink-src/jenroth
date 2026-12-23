package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class TileDataMm7 implements BinaryWritable {
    public static final int SIZE = 26;

    public byte[] textureName = new byte[16]; // E.g. "dirttyl", texture name in bitmaps.lod.
    public int tileId; // Seems to be always 0 in mm7 data files.
    public int bitmapId; // Also seems to be always 0.
    public TilesetMm7 tileset = new TilesetMm7(0);
    public TileVariantMm7 variant = new TileVariantMm7(0);
    public int flags;

    public static TileDataMm7 read(BinaryReader reader) {
        TileDataMm7 result = new TileDataMm7();
        result.textureName = reader.bytes(16);
        result.tileId = reader.u16();
        result.bitmapId = reader.u16();
        result.tileset = new TilesetMm7(reader.u16());
        result.variant = new TileVariantMm7(reader.u16());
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
