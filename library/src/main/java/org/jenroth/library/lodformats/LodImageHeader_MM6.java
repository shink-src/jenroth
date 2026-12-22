package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class LodImageHeader_MM6 extends LodImageHeader {
    public static final int SIZE = 48;

    public LodImageHeader_MM6() {
        super(16);
    }

    public static LodImageHeader_MM6 read(BinaryReader reader) {
        LodImageHeader_MM6 result = new LodImageHeader_MM6();
        result.readFields(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 16;
        writeFields(writer);
    }
}
