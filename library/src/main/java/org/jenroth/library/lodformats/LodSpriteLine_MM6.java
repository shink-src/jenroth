package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/** A row of a sprite, the pixels in {@code [begin, end)} are stored at {@code offset} of the pixel data. */
public record LodSpriteLine_MM6(short begin, short end, long offset) implements BinaryWritable {
    public static final int SIZE = 8;

    public static LodSpriteLine_MM6 read(BinaryReader reader) {
        return new LodSpriteLine_MM6(reader.i16(), reader.i16(), reader.u32());
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(begin);
        writer.i16(end);
        writer.u32(offset);
    }
}
