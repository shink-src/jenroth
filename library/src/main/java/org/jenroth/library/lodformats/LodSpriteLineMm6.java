package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/** A row of a sprite, the pixels in {@code [begin, end)} are stored at {@code offset} of the pixel data. */
public record LodSpriteLineMm6(short begin, short end, long offset) implements BinaryWritable {
    public static final int SIZE = 8;

    public static LodSpriteLineMm6 read(BinaryReader reader) {
        return new LodSpriteLineMm6(reader.i16(), reader.i16(), reader.u32());
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(begin);
        writer.i16(end);
        writer.u32(offset);
    }
}
