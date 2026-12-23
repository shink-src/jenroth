package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;

/**
 * Contents of the sprite frame table file.
 */
public final class SpriteFrameTableMm7 {
    public long frameCount;
    public long eframeCount;
    public ArrayList<SpriteFrameMm7> frames = new ArrayList<>();
    public int[] eframes = new int[0];

    public static SpriteFrameTableMm7 read(BinaryReader reader) {
        SpriteFrameTableMm7 result = new SpriteFrameTableMm7();
        result.frameCount = reader.u32();
        result.eframeCount = reader.u32();
        result.frames = reader.array(Math.toIntExact(result.frameCount), SpriteFrameMm7::read);
        result.eframes = reader.u16Array(Math.toIntExact(result.eframeCount));
        return result;
    }
}
