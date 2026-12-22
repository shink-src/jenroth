package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * `SFTItem` in MMExtension code.
 *
 * @see https://github.com/GrayFace/MMExtension/blob/a2ab9b12705de7576aecf8111168666d6398f830/Scripts/Structs/01%20common%20structs.lua#L2405
 */
public class SpriteFrame_MM6 implements BinaryWritable {
    public static final int SIZE = 56;

    // E.g. "spell11", only used to look up sprites by name. Only set for the 1st
    // frame in an animated sequence.
    public byte[] spriteName = new byte[12];
    public byte[] textureName = new byte[12]; // Texture name in sprites.lod w/o rotational suffixes.
    public short[] hwSpriteIds = new short[8];
    public int scale;
    public int flags; // TODO(captainurist): 2 bytes in MM6?
    public short glowRadius;
    public short paletteId; // Palette id, a number in [0, 999] referencing palXXX in bitmaps.lod.
    // Not used in OE, this was an index in a palette array that had non-existing palettes removed.
    public short paletteIndex;
    public short frameLength;

    public static SpriteFrame_MM6 read(BinaryReader reader) {
        SpriteFrame_MM6 result = new SpriteFrame_MM6();
        result.readFields(reader);
        return result;
    }

    protected void readFields(BinaryReader reader) {
        this.spriteName = reader.bytes(12);
        this.textureName = reader.bytes(12);
        this.hwSpriteIds = reader.i16Array(8);
        this.scale = reader.i32();
        this.flags = reader.i32();
        this.glowRadius = reader.i16();
        this.paletteId = reader.i16();
        this.paletteIndex = reader.i16();
        this.frameLength = reader.i16();
    }

    @Override
    public void write(BinaryWriter writer) {
        writeFields(writer);
    }

    protected void writeFields(BinaryWriter writer) {
        assert spriteName.length == 12;
        writer.bytes(spriteName);
        assert textureName.length == 12;
        writer.bytes(textureName);
        assert hwSpriteIds.length == 8;
        writer.i16Array(hwSpriteIds);
        writer.i32(scale);
        writer.i32(flags);
        writer.i16(glowRadius);
        writer.i16(paletteId);
        writer.i16(paletteIndex);
        writer.i16(frameLength);
    }
}
