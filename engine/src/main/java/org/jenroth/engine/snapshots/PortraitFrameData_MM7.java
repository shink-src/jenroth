package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class PortraitFrameData_MM7 implements BinaryWritable {
    public static final int SIZE = 10;

    public int portrait;
    public int textureIndex;
    public short frameLength;
    public short animationLength;
    public short flags;

    public static PortraitFrameData_MM7 read(BinaryReader reader) {
        PortraitFrameData_MM7 result = new PortraitFrameData_MM7();
        result.portrait = reader.u16();
        result.textureIndex = reader.u16();
        result.frameLength = reader.i16();
        result.animationLength = reader.i16();
        result.flags = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(portrait);
        writer.u16(textureIndex);
        writer.i16(frameLength);
        writer.i16(animationLength);
        writer.i16(flags);
    }
}
