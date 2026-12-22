package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * @see <a href="https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Src/RSPak/Extra/RSLod.pas#L553">RSLod.pas</a>
 */
public final class LodSpriteHeader_MM6 implements BinaryWritable {
    public static final int SIZE = 32;

    public byte[] name = new byte[12];
    public long dataSize; // Size of the pixel data, in bytes.
    public int width; // SW width.
    public int height; // SW height, also the number of `LODSpriteLine`s that follow.
    public int paletteId; // Default palette id, references "palXXX".
    public int unk_0; // Always 0.
    // Number of clear lines at the bottom (tail of sprite lines array). They are still set in sprite lines array, so
    // this info is redundant.
    public int emptyBottomLines;
    public int flags; // Used at runtime only?
    public long decompressedSize; // Size of the decompressed pixel data, 0 if pixel data is not compressed.

    public static LodSpriteHeader_MM6 read(BinaryReader reader) {
        LodSpriteHeader_MM6 result = new LodSpriteHeader_MM6();
        result.name = reader.bytes(12);
        result.dataSize = reader.u32();
        result.width = reader.u16();
        result.height = reader.u16();
        result.paletteId = reader.u16();
        result.unk_0 = reader.u16();
        result.emptyBottomLines = reader.u16();
        result.flags = reader.u16();
        result.decompressedSize = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 12;
        writer.bytes(name);
        writer.u32(dataSize);
        writer.u16(width);
        writer.u16(height);
        writer.u16(paletteId);
        writer.u16(unk_0);
        writer.u16(emptyBottomLines);
        writer.u16(flags);
        writer.u32(decompressedSize);
    }
}
