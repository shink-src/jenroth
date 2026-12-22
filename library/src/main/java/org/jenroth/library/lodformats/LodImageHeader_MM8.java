package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

/**
 * {@code LodImageHeader_MM6} with a 64-byte name, as MM8's {@code MMVIII} LODs store it, {@code EnglishT.lod} and
 * {@code EnglishD.lod}. These hold only images and pseudo images, and MM8's other LODs use the MM6 and MM7 formats, so
 * there are no MM8 palettes or sprites.
 */
public final class LodImageHeader_MM8 extends LodImageHeader {
    public static final int SIZE = 96;

    public LodImageHeader_MM8() {
        super(64);
    }

    public static LodImageHeader_MM8 read(BinaryReader reader) {
        LodImageHeader_MM8 result = new LodImageHeader_MM8();
        result.readFields(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 64;
        writeFields(writer);
    }
}
