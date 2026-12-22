package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public record LodFontMetrics_MM6(int leftSpacing, int width, int rightSpacing) implements BinaryWritable {
    public static final int SIZE = 12;

    public static LodFontMetrics_MM6 read(BinaryReader reader) {
        return new LodFontMetrics_MM6(reader.i32(), reader.i32(), reader.i32());
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(leftSpacing);
        writer.i32(width);
        writer.i32(rightSpacing);
    }
}
