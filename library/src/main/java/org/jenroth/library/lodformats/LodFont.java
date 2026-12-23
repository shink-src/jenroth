package org.jenroth.library.lodformats;

import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.utility.memory.Blob;

/**
 * A bitmap font. Immutable.
 *
 * <p>Characters are byte values. The character arguments are masked to {@code [0, 255]}, so signed bytes work too.
 */
public final class LodFont {
    public static final int MIN_HEIGHT = 4;
    public static final int MAX_HEIGHT = 63;
    public static final int MIN_GLYPH_WIDTH = 1;
    public static final int MAX_GLYPH_WIDTH = 63;
    public static final int MIN_GLYPH_SPACING = -63;
    public static final int MAX_GLYPH_SPACING = 63;

    private final LodFontHeader header;
    private final LodFontAtlas atlas;
    private final Blob pixels;

    /** A font without glyphs. */
    public LodFont() {
        header = new LodFontHeader();
        atlas = new LodFontAtlas();
        pixels = new Blob();
    }

    /**
     * @param header                        Font header. Height must be {@code MIN_HEIGHT} to {@code MAX_HEIGHT}.
     * @param atlas                         Glyph metrics and pixel offsets. Characters in
     *                                      {@code [firstChar, lastChar]} must have metrics that pass
     *                                      {@code isValidMetrics}, and glyphs that fit into {@code pixels}.
     *                                      Characters outside that range must have zero metrics and a zero offset.
     * @param pixels                        Glyph pixel data.
     */
    public LodFont(LodFontHeader header, LodFontAtlas atlas, Blob pixels) {
        this.header = header;
        this.atlas = atlas.copy();
        this.pixels = pixels;
        assert isValid(this.header, this.atlas, this.pixels);
    }

    public int height() {
        return header.fontHeight();
    }

    public boolean supports(int c) {
        int index = c & 0xFF;
        return index >= header.firstChar() && index <= header.lastChar();
    }

    /**
     * @param c                             Character to get metrics for.
     * @return                              Font glyph metrics for the character. Will return all zeros for chars that
     *                                      are not supported.
     */
    public LodFontMetrics metrics(int c) {
        return atlas.metrics[c & 0xFF];
    }

    /**
     * @param c                             Character to get image for.
     * @return                              Copy of the character image. Pixels are {@code 0} for background, {@code 1}
     *                                      for shadow, {@code 255} for text. Will return an empty image for chars that
     *                                      are not supported.
     */
    public GrayscaleImage image(int c) {
        int width = atlas.metrics[c & 0xFF].width();
        byte[] pixels = this.pixels.subBlob(atlas.offsets[c & 0xFF], (long) width * header.fontHeight()).toByteArray();
        return GrayscaleImage.copy(pixels, width, header.fontHeight());
    }

    /**
     * @param metrics                       Glyph metrics.
     * @return                              Whether the width is {@code MIN_GLYPH_WIDTH} to {@code MAX_GLYPH_WIDTH},
     *                                      and both spacings are {@code MIN_GLYPH_SPACING} to
     *                                      {@code MAX_GLYPH_SPACING}.
     */
    public static boolean isValidMetrics(LodFontMetrics metrics) {
        return metrics.width() >= MIN_GLYPH_WIDTH && metrics.width() <= MAX_GLYPH_WIDTH
                && metrics.leftSpacing() >= MIN_GLYPH_SPACING && metrics.leftSpacing() <= MAX_GLYPH_SPACING
                && metrics.rightSpacing() >= MIN_GLYPH_SPACING && metrics.rightSpacing() <= MAX_GLYPH_SPACING;
    }

    LodFontHeader header() {
        return header;
    }

    LodFontAtlas atlas() {
        return atlas;
    }

    Blob pixels() {
        return pixels;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LodFont font && header.equals(font.header) && atlas.equals(font.atlas)
                && pixels.asByteBuffer().equals(font.pixels.asByteBuffer());
    }

    @Override
    public int hashCode() {
        return (header.hashCode() * 31 + atlas.hashCode()) * 31 + pixels.asByteBuffer().hashCode();
    }

    /**
     * @param header                        Font header.
     * @param atlas                         Glyph metrics and pixel offsets.
     * @param pixels                        Glyph pixel data.
     * @return                              Whether these make a valid font: a character range within
     *                                      {@code [0, 255]}, zero metrics and offsets for the characters outside it,
     *                                      a height and glyph metrics within the limits above, and every glyph inside
     *                                      {@code pixels}.
     */
    private static boolean isValid(LodFontHeader header, LodFontAtlas atlas, Blob pixels) {
        if (header.firstChar() < 0 || header.firstChar() > header.lastChar() || header.lastChar() > 255
                || header.fontHeight() < MIN_HEIGHT || header.fontHeight() > MAX_HEIGHT)
            return false;

        for (int c = 0; c <= 255; c++) {
            LodFontMetrics metrics = atlas.metrics[c];
            if (c < header.firstChar() || c > header.lastChar()) {
                if (metrics.leftSpacing() != 0 || metrics.width() != 0 || metrics.rightSpacing() != 0
                        || atlas.offsets[c] != 0)
                    return false;
            } else if (!isValidMetrics(metrics) || atlas.offsets[c] < 0
                    || atlas.offsets[c] + (long) header.fontHeight() * metrics.width() > pixels.size()) {
                return false;
            }
        }

        return true;
    }
}
