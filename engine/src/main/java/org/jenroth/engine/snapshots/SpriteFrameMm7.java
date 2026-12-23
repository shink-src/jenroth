package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class SpriteFrameMm7 extends SpriteFrameMm6 {
    public static final int SIZE = 60;

    public short animationLength;
    public short _pad;

    public static SpriteFrameMm7 read(BinaryReader reader) {
        SpriteFrameMm7 result = new SpriteFrameMm7();
        result.readFields(reader);
        return result;
    }

    @Override
    protected void readFields(BinaryReader reader) {
        super.readFields(reader);
        this.animationLength = reader.i16();
        this._pad = reader.i16();
    }

    @Override
    protected void writeFields(BinaryWriter writer) {
        super.writeFields(writer);
        writer.i16(animationLength);
        writer.i16(_pad);
    }
}
