package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class DecorationData_MM7 extends DecorationData_MM6 {
    public static final int SIZE = 84;

    public int uColoredLightRed;
    public int uColoredLightGreen;
    public int uColoredLightBlue;
    public int _pad;

    public static DecorationData_MM7 read(BinaryReader reader) {
        DecorationData_MM7 result = new DecorationData_MM7();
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
