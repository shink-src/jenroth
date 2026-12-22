package org.jenroth.library.geometry;

/**
 * Float rectangle, which doesn't include its right and bottom borders. Equality compares components with {@code ==}.
 */
public record Rectf(float x, float y, float w, float h) {
    public Rectf() {
        this(0, 0, 0, 0);
    }

    public Rectf(Vec2f topLeft, Sizef size) {
        this(topLeft.x(), topLeft.y(), size.w(), size.h());
    }

    public Rectf(Vec2f topLeft, Vec2f bottomRight) {
        this(topLeft.x(), topLeft.y(), bottomRight.x() - topLeft.x(), bottomRight.y() - topLeft.y());
    }

    public Rectf withX(float newX) {
        return new Rectf(newX, y, w, h);
    }

    public Rectf withY(float newY) {
        return new Rectf(x, newY, w, h);
    }

    public Rectf withW(float newW) {
        return new Rectf(x, y, newW, h);
    }

    public Rectf withH(float newH) {
        return new Rectf(x, y, w, newH);
    }

    public boolean contains(Vec2f point) {
        return x <= point.x() && point.x() < x + w && y <= point.y() && point.y() < y + h;
    }

    public boolean contains(Rectf rect) {
        return x <= rect.x && rect.x + rect.w <= x + w && y <= rect.y && rect.y + rect.h <= y + h;
    }

    public Vec2f topLeft() {
        return new Vec2f(x, y);
    }

    public Vec2f bottomRight() {
        return new Vec2f(x + w, y + h);
    }

    public Vec2f topRight() {
        return new Vec2f(x + w, y);
    }

    public Vec2f bottomLeft() {
        return new Vec2f(x, y + h);
    }

    public Vec2f center() {
        return new Vec2f(x + w / 2, y + h / 2);
    }

    public Sizef size() {
        return new Sizef(w, h);
    }

    public boolean intersects(Rectf other) {
        // An empty rect (w=0, h=0) intersects nothing.
        return x < other.x + other.w && x + w > other.x && y < other.y + other.h && y + h > other.y;
    }

    public boolean intersects(Recti other) {
        return x < other.x() + other.w() && x + w > other.x() && y < other.y() + other.h() && y + h > other.y();
    }

    /**
     * @param r                             Second rectangle.
     * @return                              Intersection of two rectangles. Can return an empty rect with negative
     *                                      size if the rectangles don't intersect.
     */
    public Rectf and(Rectf r) {
        float x1 = Math.max(x, r.x);
        float y1 = Math.max(y, r.y);
        float x2 = Math.min(x + w, r.x + r.w);
        float y2 = Math.min(y + h, r.y + r.h);
        return new Rectf(x1, y1, x2 - x1, y2 - y1);
    }

    /**
     * @param r                             Second rectangle.
     * @return                              Bounding box of two rectangles (smallest rectangle that contains both).
     */
    public Rectf or(Rectf r) {
        float x1 = Math.min(x, r.x);
        float y1 = Math.min(y, r.y);
        float x2 = Math.max(x + w, r.x + r.w);
        float y2 = Math.max(y + h, r.y + r.h);
        return new Rectf(x1, y1, x2 - x1, y2 - y1);
    }

    public boolean isEmpty() {
        return w <= 0 || h <= 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Rectf r && x == r.x && y == r.y && w == r.w && h == r.h;
    }

    @Override
    public int hashCode() {
        int result = 31 * Float.hashCode(x + 0.0f) + Float.hashCode(y + 0.0f);
        return 31 * (31 * result + Float.hashCode(w + 0.0f)) + Float.hashCode(h + 0.0f);
    }
}
