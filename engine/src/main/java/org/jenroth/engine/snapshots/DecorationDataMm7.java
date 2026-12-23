package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class DecorationDataMm7 extends DecorationDataMm6 {
    public static final int SIZE = 84;

    public int uColoredLightRed;
    public int uColoredLightGreen;
    public int uColoredLightBlue;
    public int _pad;

    public static DecorationDataMm7 read(BinaryReader reader) {
        DecorationDataMm7 result = new DecorationDataMm7();
        result.readFields(reader);
        return result;
    }

    @Override
    protected void readFields(BinaryReader reader) {
        super.readFields(reader);
        this.uColoredLightRed = reader.u8();
        this.uColoredLightGreen = reader.u8();
        this.uColoredLightBlue = reader.u8();
        this._pad = reader.u8();
    }

    @Override
    protected void writeFields(BinaryWriter writer) {
        super.writeFields(writer);
        writer.u8(uColoredLightRed);
        writer.u8(uColoredLightGreen);
        writer.u8(uColoredLightBlue);
        writer.u8(_pad);
    }
}
