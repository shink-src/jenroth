package org.jenroth.engine.data;

public final class OverlayData {
    public int uOverlayID = 0; // Id this row is looked up by, see ActiveOverlayList._4418B6.
    public int uOverlayType = 0; // Placement mode, 0 centers the sprite and 2 is transparent. MM6 branches on it, we don't.
    public int uSpriteFramesetID = 0; // Index into SpriteFrameTable. Set only in MM6, zero in every MM7 and MM8 record.
}
