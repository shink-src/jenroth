package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class SpriteFrame_MM7 extends SpriteFrame_MM6 {
    public static final int SIZE = 60;

    public short animationLength;
    public short _pad;

    public static SpriteFrame_MM7 read(BinaryReader reader) {
        SpriteFrame_MM7 result = new SpriteFrame_MM7();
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
