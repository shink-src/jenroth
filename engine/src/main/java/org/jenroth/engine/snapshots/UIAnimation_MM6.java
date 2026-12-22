package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

// This seems to be an MM6-only struct, not used in MM7.
public final class UIAnimation_MM6 implements BinaryWritable {
    public static final int SIZE = 0xD;

    public int iconId;
    public short field_2;
    public short animTime;
    public short animLength;
    public short x;
    public short y;
    public byte field_C;

    public static UIAnimation_MM6 read(BinaryReader reader) {
        UIAnimation_MM6 result = new UIAnimation_MM6();
        result.iconId = reader.u16();
        result.field_2 = reader.i16();
        result.animTime = reader.i16();
        result.animLength = reader.i16();
        result.x = reader.i16();
        result.y = reader.i16();
        result.field_C = reader.i8();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(iconId);
        writer.i16(field_2);
        writer.i16(animTime);
        writer.i16(animLength);
        writer.i16(x);
        writer.i16(y);
        writer.i8(field_C);
    }
}
