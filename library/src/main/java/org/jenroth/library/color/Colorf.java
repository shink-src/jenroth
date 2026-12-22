package org.jenroth.library.color;

import org.jenroth.utility.math.MathUtils;

/**
 * Color with float components.
 */
public record Colorf(float r, float g, float b, float a) {
    public Colorf(float r, float g, float b) {
        this(r, g, b, 1.0f);
    }

    public Colorf() {
        this(0, 0, 0, 0);
    }

    public Color toColor() {
        return new Color(toByte(r), toByte(g), toByte(b), toByte(a));
    }

    //----- (0x0048A7AA)
    public HsvColorf toHsvColorf() {
        assert r >= 0 && r <= 1.0f;
        assert g >= 0 && g <= 1.0f;
        assert b >= 0 && b <= 1.0f;
        assert a >= 0 && a <= 1.0f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;

        float s = max == 0 ? 0 : delta / max;

        float hcalc;
        if (max == min) {
            hcalc = 0;
        } else if (max == r) {
            hcalc = (g - b) / delta;
        } else if (max == g) {
            hcalc = (float) ((b - r) / delta + 2.0);
        } else {
            hcalc = (float) ((r - g) / delta + 4.0);
        }
        float h = hcalc * 60.0f;
        if (h < 0)
            h += 360;

        return new HsvColorf(h, s, max, a);
    }

    private static int toByte(float component) {
        return (int) Math.clamp(MathUtils.round(component * 255.0f), 0.0f, 255.0f);
    }
}
