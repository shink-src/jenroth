package org.jenroth.library.image;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;

class PaletteTest {
    @Test
    void solid() {
        // Every index should map to the one color.
        Palette palette = Palette.solid(new Color(1, 2, 3, 4));
        assertEquals(new Color(1, 2, 3, 4), palette.colors[0]);
        assertEquals(new Color(1, 2, 3, 4), palette.colors[255]);
    }

    @Test
    void grayscale() {
        // Index `i` should map to an opaque gray of intensity `i`.
        Palette palette = Palette.grayscale();
        assertEquals(new Color(0, 0, 0, 255), palette.colors[0]);
        assertEquals(new Color(128, 128, 128, 255), palette.colors[128]);
        assertEquals(new Color(255, 255, 255, 255), palette.colors[255]);
    }

    @Test
    void fromColors() {
        // The given colors should fill the first indices, and the tail color the rest.
        Palette palette = Palette.fromColors(new Color[] {new Color(1, 2, 3), new Color(4, 5, 6)}, new Color(7, 8, 9));
        assertEquals(new Color(1, 2, 3), palette.colors[0]);
        assertEquals(new Color(4, 5, 6), palette.colors[1]);
        assertEquals(new Color(7, 8, 9), palette.colors[2]);
        assertEquals(new Color(7, 8, 9), palette.colors[255]);
        assertEquals(Palette.solid(new Color(7, 8, 9)), Palette.fromColors(new Color[] {}, new Color(7, 8, 9)));
    }
}
