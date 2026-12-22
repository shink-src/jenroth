package org.jenroth.library.color;

/**
 * Color in HSV format.
 *
 * @param h                                 Hue, in [0, 360).
 * @param s                                 Saturation, in [0, 1].
 * @param v                                 Value, in [0, 1].
 * @param a                                 Alpha.
 */
public record HsvColorf(float h, float s, float v, float a) {
    public HsvColorf() {
        this(0, 0, 0, 0);
    }

    //----- (0x0048A643)
    public Colorf toColorf() {
        assert h >= 0.0f && h <= 360.0f;
        assert s >= 0.0f && s <= 1.0f;
        assert v >= 0.0f && v <= 1.0f;
        assert a >= 0.0f && a <= 1.0f;

        if (s == 0.0f)
            return new Colorf(v, v, v, a);

        float h2 = h;
        if (h2 == 360.0f)
            h2 = 0.0f;

        float hh = h2 / 60; // to sixth segments
        int segment = (int) hh;
        float fraction = hh - segment;
        float p = (1.0f - s) * v;
        float q = (1.0f - fraction * s) * v;
        float t = (1.0f - (1.0f - fraction) * s) * v;

        return switch (segment) {
            case 0 -> new Colorf(v, t, p, a);
            case 1 -> new Colorf(q, v, p, a);
            case 2 -> new Colorf(p, v, t, a);
            case 3 -> new Colorf(p, q, v, a);
            case 4 -> new Colorf(t, p, v, a);
            default -> new Colorf(v, p, q, a);
        };
    }

    public Color toColor() {
        return toColorf().toColor();
    }

    /**
     * Performs a hue-saturation-value adjustment.
     *
     * @param dh                            Hue delta, must be in [-180, 180].
     * @param xs                            Saturation multiplier, must be non-negative.
     * @param xv                            Value multiplier, must be non-negative.
     * @return                              Adjusted {@code HsvColorf}.
     */
    public HsvColorf adjusted(float dh, float xs, float xv) {
        assert dh >= -180.0f && dh <= 180.0f;
        assert xs >= 0.0f;
        assert xv >= 0.0f;

        return new HsvColorf(
                (h + dh + 360.0f) % 360.0f,
                Math.clamp(s * xs, 0.0f, 1.0f),
                Math.clamp(v * xv, 0.0f, 1.0f),
                a);
    }
}
