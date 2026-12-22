package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;

/**
 * Contents of the sprite frame table file.
 */
public final class SpriteFrameTable_MM7 {
    public long frameCount;
    public long eframeCount;
    public ArrayList<SpriteFrame_MM7> frames = new ArrayList<>();
    public int[] eframes = new int[0];

    public static SpriteFrameTable_MM7 read(BinaryReader reader) {
        SpriteFrameTable_MM7 result = new SpriteFrameTable_MM7();
        result.frameCount = reader.u32();
        result.eframeCount = reader.u32();
        result.frames = reader.array(Math.toIntExact(result.frameCount), SpriteFrame_MM7::read);
        result.eframes = reader.u16Array(Math.toIntExact(result.eframeCount));
        return result;
    }
}
