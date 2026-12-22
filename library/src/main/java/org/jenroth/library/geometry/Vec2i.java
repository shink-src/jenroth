package org.jenroth.library.geometry;

/**
 * 2D integer vector, also used as {@code Pointi}.
 */
public record Vec2i(int x, int y) {
    public Vec2i() {
        this(0, 0);
    }

    public Vec2i withX(int newX) {
        return new Vec2i(newX, y);
    }

    public Vec2i withY(int newY) {
        return new Vec2i(x, newY);
    }

    public Vec2f toFloat() {
        return new Vec2f(x, y);
    }

    public long lengthSqr() {
        return (long) x * x + (long) y * y; // Squares of outdoor distances overflow an int.
    }

    public int length() {
        return (int) Math.sqrt((double) lengthSqr());
    }

    public Vec2i plus(Vec2i r) {
        return new Vec2i(x + r.x, y + r.y);
    }

    public Vec2i plus(Sizei r) {
        return new Vec2i(x + r.w(), y + r.h());
    }

    public Vec2i minus(Vec2i r) {
        return new Vec2i(x - r.x, y - r.y);
    }

    public Vec2i minus(Sizei r) {
        return new Vec2i(x - r.w(), y - r.h());
    }

    public Vec2i times(int r) {
        return new Vec2i(x * r, y * r);
    }

    public Vec2i dividedBy(int r) {
        return new Vec2i(x / r, y / r);
    }

    public Vec2i negated() {
        return new Vec2i(-x, -y);
    }

    public int dot(Vec2i r) {
        return x * r.x + y * r.y;
    }
}
