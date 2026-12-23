package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class IconFrameDataMm7 implements BinaryWritable {
    public static final int SIZE = 0x20;

    public byte[] animationName = new byte[12]; // Animation name (e.g. "turnstart"), set only on the 1st frame.
    public byte[] textureName = new byte[12]; // Texture name in icons.lod.
    public short frameLength;
    public short animationLength;
    public short flags;
    public int textureId;

    public static IconFrameDataMm7 read(BinaryReader reader) {
        IconFrameDataMm7 result = new IconFrameDataMm7();
        result.animationName = reader.bytes(12);
        result.textureName = reader.bytes(12);
        result.frameLength = reader.i16();
        result.animationLength = reader.i16();
        result.flags = reader.i16();
        result.textureId = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert animationName.length == 12;
        writer.bytes(animationName);
        assert textureName.length == 12;
        writer.bytes(textureName);
        writer.i16(frameLength);
        writer.i16(animationLength);
        writer.i16(flags);
        writer.u16(textureId);
    }
}
