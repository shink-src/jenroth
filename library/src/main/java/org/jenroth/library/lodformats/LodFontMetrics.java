package org.jenroth.library.lodformats;

/**
 * @param leftSpacing                   Spacing in pixels to the left of the character. Can be negative.
 * @param width                         Width of the character image.
 * @param rightSpacing                  Spacing in pixels to the right of the character. Can be negative.
 */
public record LodFontMetrics(int leftSpacing, int width, int rightSpacing) {
    public LodFontMetrics() {
        this(0, 0, 0);
    }
}
