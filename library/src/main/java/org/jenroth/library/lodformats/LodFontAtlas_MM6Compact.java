package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * Compact version of {@code LodFontAtlas_MM6}, with a one-byte width and no spacing for each glyph. {@code calig.fnt}
 * in MM6, MM7 and MM8 is the only font that uses it, and the {@code calig.fnt} in Russian MM8's {@code EnglishT.lod}
 * uses {@code LodFontAtlas_MM6} instead. The engine doesn't load this font.
 */
public final class LodFontAtlas_MM6Compact implements BinaryWritable {
    public static final int SIZE = 1280;

    public final int[] widths = new int[256];
    public final long[] offsets = new long[256];

    public static LodFontAtlas_MM6Compact read(BinaryReader reader) {
        LodFontAtlas_MM6Compact result = new LodFontAtlas_MM6Compact();
        for (int i = 0; i < result.widths.length; i++)
            result.widths[i] = reader.u8();
        for (int i = 0; i < result.offsets.length; i++)
            result.offsets[i] = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        for (int width : widths)
            writer.u8(width);
        for (long offset : offsets)
            writer.u32(offset);
    }
}
