package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * @see <a href="https://github.com/might-and-magic/fnt-generator/blob/master/fntgen.py#L217">fntgen.py</a>
 * @see <a href="https://github.com/GrayFace/MMExtension/blob/master/Scripts/Structs/01%20common%20structs.lua#L3034">
 * common structs.lua</a>
 */
public final class LodFontHeader_MM6 implements BinaryWritable {
    public static final int SIZE = 32;

    public int firstChar; // Always 30 or 31. Internet says can also be 64.
    public int lastChar; // Always 255.
    public int field_3; // Always 8.
    public int field_4; // Always 0.
    public int field_5; // Always 0.
    public int height;
    public int field_7; // Always 0.
    public int field_8; // Always 0.
    public long paletteCount; // Always 0.
    public long[] palettes = new long[5]; // Always 0. Looks like these were pointers originally.

    public static LodFontHeader_MM6 read(BinaryReader reader) {
        LodFontHeader_MM6 result = new LodFontHeader_MM6();
        result.firstChar = reader.u8();
        result.lastChar = reader.u8();
        result.field_3 = reader.u8();
        result.field_4 = reader.u8();
        result.field_5 = reader.u8();
        result.height = reader.u8();
        result.field_7 = reader.u8();
        result.field_8 = reader.u8();
        result.paletteCount = reader.u32();
        for (int i = 0; i < result.palettes.length; i++)
            result.palettes[i] = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert palettes.length == 5;
        writer.u8(firstChar);
        writer.u8(lastChar);
        writer.u8(field_3);
        writer.u8(field_4);
        writer.u8(field_5);
        writer.u8(height);
        writer.u8(field_7);
        writer.u8(field_8);
        writer.u32(paletteCount);
        for (long palette : palettes)
            writer.u32(palette);
    }
}
