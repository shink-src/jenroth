package org.jenroth.library.lodformats;

/**
 * Header of a LOD font, the range of characters that it has images for, and their height.
 *
 * @param firstChar                     First char that has an image in this font.
 * @param lastChar                      Last char that has an image in this font.
 * @param fontHeight                    Height of every glyph.
 */
public record LodFontHeader(int firstChar, int lastChar, int fontHeight) {
    public LodFontHeader() {
        this(0, 0, 0);
    }
}
