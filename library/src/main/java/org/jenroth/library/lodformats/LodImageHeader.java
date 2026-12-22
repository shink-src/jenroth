package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

/**
 * The common part of the MM6 and MM8 image headers, which only differ in the length of the name.
 *
 * <p>For a palette-only image, all the fields after the name are zeros, except {@code paletteId} in MM8's pal857.
 */
public abstract sealed class LodImageHeader extends LodPayloadHeader permits LodImageHeader_MM6, LodImageHeader_MM8 {
    public byte[] name;

    public long size; // Width * height, size of the first mipmap. Smaller bitmaps may follow, down to 16x16.
    // The inherited dataSize is the size of the pixel data that follows, in bytes. Can be larger than `size` if mipmaps
    // are present. Can be compressed. Doesn't include palette.
    public int width;
    public int height;
    public short widthLn2; // log2(width) for power of 2 sizes, otherwise 0.
    public short heightLn2; // log2(height) for power of 2 sizes, otherwise 0.
    public short widthMinus1; // Seems to be set only for power of 2 sizes. Can be random garbage.
    public short heightMinus1; // Seems to be set only for power of 2 sizes. Can be random garbage.
    public short paletteId; // Palette id, actually palette is stored with the image, so this field isn't needed.
    public short anotherPaletteId; // Seems to always be zero?
    // The inherited decompressedSize is the size of the decompressed pixel data, 0 if pixel data is not compressed.

    // 0x0002 - has mipmaps
    // 0x0100 - not an image, but a text file (???)
    // 0x0200 - 0th palette entry is transparent, else colorkey
    // 0x0400 - don't free buffers (???)
    // See https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Src/RSPak/Extra/RSLod.pas#L542
    public long flags;

    LodImageHeader(int nameSize) {
        name = new byte[nameSize];
    }

    final void readFields(BinaryReader reader) {
        name = reader.bytes(name.length);
        size = reader.u32();
        dataSize = reader.u32();
        width = reader.u16();
        height = reader.u16();
        widthLn2 = reader.i16();
        heightLn2 = reader.i16();
        widthMinus1 = reader.i16();
        heightMinus1 = reader.i16();
        paletteId = reader.i16();
        anotherPaletteId = reader.i16();
        decompressedSize = reader.u32();
        flags = reader.u32();
    }

    final void writeFields(BinaryWriter writer) {
        writer.bytes(name);
        writer.u32(size);
        writer.u32(dataSize);
        writer.u16(width);
        writer.u16(height);
        writer.i16(widthLn2);
        writer.i16(heightLn2);
        writer.i16(widthMinus1);
        writer.i16(heightMinus1);
        writer.i16(paletteId);
        writer.i16(anotherPaletteId);
        writer.u32(decompressedSize);
        writer.u32(flags);
    }
}
