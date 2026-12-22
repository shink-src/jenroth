package org.jenroth.library.geometry;

public record Sizei(int w, int h) {
    public Sizei() {
        this(0, 0);
    }

    public Sizei withW(int newW) {
        return new Sizei(newW, h);
    }

    public Sizei withH(int newH) {
        return new Sizei(w, newH);
    }

    public Sizei dividedBy(int r) {
        return new Sizei(w / r, h / r);
    }

    public boolean isEmpty() {
        return w <= 0 || h <= 0;
    }
}
