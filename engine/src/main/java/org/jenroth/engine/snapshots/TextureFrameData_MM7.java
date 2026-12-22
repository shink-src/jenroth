package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class TextureFrameData_MM7 implements BinaryWritable {
    public static final int SIZE = 20;

    public byte[] textureName = new byte[12]; // Texture name in bitmaps.lod.
    public short textureId;
    public short frameLength; // Frame duration, in 1/16th of a real-time second.
    public short animationLength; // Total animation time, set only on the 1st frame, in 1/16th of a real-time second.
    public short flags;

    public static TextureFrameData_MM7 read(BinaryReader reader) {
        TextureFrameData_MM7 result = new TextureFrameData_MM7();
        result.textureName = reader.bytes(12);
        result.textureId = reader.i16();
        result.frameLength = reader.i16();
        result.animationLength = reader.i16();
        result.flags = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert textureName.length == 12;
        writer.bytes(textureName);
        writer.i16(textureId);
        writer.i16(frameLength);
        writer.i16(animationLength);
        writer.i16(flags);
    }
}
