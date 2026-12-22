package org.jenroth.library.geometry;

/**
 * Float size. Equality compares components with {@code ==}.
 */
public record Sizef(float w, float h) {
    public Sizef() {
        this(0, 0);
    }

    public Sizef withW(float newW) {
        return new Sizef(newW, h);
    }

    public Sizef withH(float newH) {
        return new Sizef(w, newH);
    }

    public Sizef dividedBy(float r) {
        return new Sizef(w / r, h / r);
    }

    public boolean isEmpty() {
        return w <= 0 || h <= 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Sizef r && w == r.w && h == r.h;
    }

    @Override
    public int hashCode() {
        return 31 * Float.hashCode(w + 0.0f) + Float.hashCode(h + 0.0f);
    }
}
