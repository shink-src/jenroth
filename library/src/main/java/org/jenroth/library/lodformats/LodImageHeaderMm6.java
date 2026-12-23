package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class LodImageHeaderMm6 extends LodImageHeader {
    public static final int SIZE = 48;

    public LodImageHeaderMm6() {
        super(16);
    }

    public static LodImageHeaderMm6 read(BinaryReader reader) {
        LodImageHeaderMm6 result = new LodImageHeaderMm6();
        result.readFields(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 16;
        writeFields(writer);
    }
}
