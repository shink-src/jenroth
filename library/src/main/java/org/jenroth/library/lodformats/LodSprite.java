package org.jenroth.library.lodformats;

import org.jenroth.library.image.GrayscaleImage;

public final class LodSprite {
    public GrayscaleImage image = new GrayscaleImage();

    /**
     * Index of default palette for this sprite. Not used in the code, actual palette index is taken from
     * {@code SpriteFrameTable}. Default palette for monster sprites usually has cyan / magenta for parts that are
     * recolored, and this is obviously not the palette that's used in the game.
     */
    public int paletteId = 0;

    public LodSprite copy() {
        LodSprite result = new LodSprite();
        result.image = GrayscaleImage.copy(image);
        result.paletteId = paletteId;
        return result;
    }
}
