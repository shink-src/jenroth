package org.jenroth.library.geometry;

import org.jenroth.utility.math.MathUtils;

/**
 * 2D float vector, also used as {@code Point<float>}. Equality compares components with {@code ==}.
 */
public record Vec2f(float x, float y) {
    public Vec2f() {
        this(0, 0);
    }

    public Vec2f withX(float newX) {
        return new Vec2f(newX, y);
    }

    public Vec2f withY(float newY) {
        return new Vec2f(x, newY);
    }

    public Vec2i toInt() {
        return new Vec2i((int) MathUtils.round(x), (int) MathUtils.round(y));
    }

    public float lengthSqr() {
        return x * x + y * y;
    }

    public float length() {
        return (float) Math.sqrt(lengthSqr());
    }

    public Vec2f plus(Vec2f r) {
        return new Vec2f(x + r.x, y + r.y);
    }

    public Vec2f plus(Sizef r) {
        return new Vec2f(x + r.w(), y + r.h());
    }

    public Vec2f minus(Vec2f r) {
        return new Vec2f(x - r.x, y - r.y);
    }

    public Vec2f minus(Sizef r) {
        return new Vec2f(x - r.w(), y - r.h());
    }

    public Vec2f times(float r) {
        return new Vec2f(x * r, y * r);
    }

    public Vec2f dividedBy(float r) {
        return new Vec2f(x / r, y / r);
    }

    public Vec2f negated() {
        return new Vec2f(-x, -y);
    }

    public float dot(Vec2f r) {
        return x * r.x + y * r.y;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Vec2f r && x == r.x && y == r.y;
    }

    @Override
    public int hashCode() {
        return 31 * Float.hashCode(x + 0.0f) + Float.hashCode(y + 0.0f);
    }
}
