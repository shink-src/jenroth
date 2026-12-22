package org.jenroth.library.image;

import java.util.Arrays;

import org.jenroth.library.color.Color;

/**
 * A 256 color palette. Copy with {@link #copy()} where the C++ code copies the struct by value.
 */
public final class Palette {
    public final Color[] colors = new Color[256];

    /**
     * Palette with every color set to transparent black.
     */
    public Palette() {
        Arrays.fill(colors, new Color());
    }

    public static Palette solid(Color color) {
        Palette result = new Palette();
        Arrays.fill(result.colors, color);
        return result;
    }

    /**
     * @param colors                    Colors of the first indices, at most 256 of them.
     * @param tail                      Color of the indices past {@code colors}.
     * @return                          Palette that maps index {@code i} to {@code colors[i]}, and the rest to
     *                                  {@code tail}.
     */
    public static Palette fromColors(Color[] colors, Color tail) {
        assert colors.length <= 256;
        Palette result = solid(tail);
        System.arraycopy(colors, 0, result.colors, 0, colors.length);
        return result;
    }

    /**
     * @return                          Palette that maps index {@code i} to an opaque gray of intensity {@code i}.
     */
    public static Palette grayscale() {
        Palette result = new Palette();
        for (int i = 0; i < 256; i++)
            result.colors[i] = new Color(i, i, i);
        return result;
    }

    public Palette copy() {
        Palette result = new Palette();
        System.arraycopy(colors, 0, result.colors, 0, colors.length);
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Palette palette && Arrays.equals(colors, palette.colors);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(colors);
    }
}
