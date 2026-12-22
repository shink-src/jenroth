package org.jenroth.engine.graphics.renderer;

import org.jenroth.library.color.Color;

/**
 * Colors for the up to four color channels of a font texture. Unused channels default to transparent black.
 *
 * @see Renderer#DrawTextNew
 */
public record TextColors(Color color0, Color color1, Color color2, Color color3) {
    public TextColors() {
        this(new Color(), new Color(), new Color(), new Color());
    }

    public TextColors(Color color0) {
        this(color0, new Color(), new Color(), new Color());
    }

    public TextColors(Color color0, Color color1) {
        this(color0, color1, new Color(), new Color());
    }

    public TextColors(Color color0, Color color1, Color color2) {
        this(color0, color1, color2, new Color());
    }

    public Color get(int i) {
        return switch (i) {
            case 0 -> color0;
            case 1 -> color1;
            case 2 -> color2;
            case 3 -> color3;
            default -> throw new IndexOutOfBoundsException(i);
        };
    }
}
