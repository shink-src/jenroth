package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public record LodFontMetricsMm6(int leftSpacing, int width, int rightSpacing) implements BinaryWritable {
    public static final int SIZE = 12;

    public static LodFontMetricsMm6 read(BinaryReader reader) {
        return new LodFontMetricsMm6(reader.i32(), reader.i32(), reader.i32());
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(leftSpacing);
        writer.i32(width);
        writer.i32(rightSpacing);
    }
}
