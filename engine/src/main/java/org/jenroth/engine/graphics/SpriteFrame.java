package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.utility.Flags;

public class SpriteFrame {
    public String spriteName = ""; // E.g. "spell11", only used to look up sprites by name. Only set for the 1st
                                   // frame in an animated sequence.
    public String textureName = ""; // Texture name in sprites.lod w/o rotational suffixes.
    public GraphicsImage[] sprites = new GraphicsImage[8];
    public float scale = 1.0f;
    public Flags<SpriteFrameFlag> flags = Flags.none();
    public int glowRadius = 0;
    public int paletteId = 0;
    public Duration frameLength = new Duration();
    public Duration animationLength = new Duration();
}
