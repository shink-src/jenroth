package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class OverlayData_MM7 implements BinaryWritable {
    public static final int SIZE = 8;

    public int uOverlayID;
    public int uOverlayType;
    public int uSpriteFramesetID;
    public short field_6; // Zero in all shipped MM6, MM7 and MM8 records, and no engine reads it.

    public static OverlayData_MM7 read(BinaryReader reader) {
        OverlayData_MM7 result = new OverlayData_MM7();
        result.uOverlayID = reader.u16();
        result.uOverlayType = reader.u16();
        result.uSpriteFramesetID = reader.u16();
        result.field_6 = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(uOverlayID);
        writer.u16(uOverlayType);
        writer.u16(uSpriteFramesetID);
        writer.i16(field_6);
    }
}
