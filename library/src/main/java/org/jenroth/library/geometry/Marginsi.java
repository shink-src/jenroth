package org.jenroth.library.geometry;

public record Marginsi(int left, int top, int right, int bottom) {
    public Marginsi() {
        this(0, 0, 0, 0);
    }
}
