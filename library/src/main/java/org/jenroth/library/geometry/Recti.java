package org.jenroth.library.geometry;

/**
 * Integer rectangle, which doesn't include its right and bottom borders.
 */
public record Recti(int x, int y, int w, int h) {
    public Recti() {
        this(0, 0, 0, 0);
    }

    public Recti(Vec2i topLeft, Sizei size) {
        this(topLeft.x(), topLeft.y(), size.w(), size.h());
    }

    public Recti(Vec2i topLeft, Vec2i bottomRight) {
        this(topLeft.x(), topLeft.y(), bottomRight.x() - topLeft.x(), bottomRight.y() - topLeft.y());
    }

    public Recti withX(int newX) {
        return new Recti(newX, y, w, h);
    }

    public Recti withY(int newY) {
        return new Recti(x, newY, w, h);
    }

    public Recti withW(int newW) {
        return new Recti(x, y, newW, h);
    }

    public Recti withH(int newH) {
        return new Recti(x, y, w, newH);
    }

    public boolean contains(Vec2i point) {
        return x <= point.x() && point.x() < x + w && y <= point.y() && point.y() < y + h;
    }

    public boolean contains(Recti rect) {
        return x <= rect.x && rect.x + rect.w <= x + w && y <= rect.y && rect.y + rect.h <= y + h;
    }

    public Vec2i topLeft() {
        return new Vec2i(x, y);
    }

    public Vec2i bottomRight() {
        return new Vec2i(x + w, y + h);
    }

    public Vec2i topRight() {
        return new Vec2i(x + w, y);
    }

    public Vec2i bottomLeft() {
        return new Vec2i(x, y + h);
    }

    public Vec2i center() {
        return new Vec2i(x + w / 2, y + h / 2);
    }

    public Sizei size() {
        return new Sizei(w, h);
    }

    public boolean intersects(Recti other) {
        // An empty rect (w=0, h=0) intersects nothing.
        return x < other.x + other.w && x + w > other.x && y < other.y + other.h && y + h > other.y;
    }

    public boolean intersects(Rectf other) {
        return x < other.x() + other.w() && x + w > other.x() && y < other.y() + other.h() && y + h > other.y();
    }

    /**
     * @param r                             Second rectangle.
     * @return                              Intersection of two rectangles. Can return an empty rect with negative
     *                                      size if the rectangles don't intersect.
     */
    public Recti and(Recti r) {
        int x1 = Math.max(x, r.x);
        int y1 = Math.max(y, r.y);
        int x2 = Math.min(x + w, r.x + r.w);
        int y2 = Math.min(y + h, r.y + r.h);
        return new Recti(x1, y1, x2 - x1, y2 - y1);
    }

    /**
     * @param r                             Second rectangle.
     * @return                              Bounding box of two rectangles (smallest rectangle that contains both).
     */
    public Recti or(Recti r) {
        int x1 = Math.min(x, r.x);
        int y1 = Math.min(y, r.y);
        int x2 = Math.max(x + w, r.x + r.w);
        int y2 = Math.max(y + h, r.y + r.h);
        return new Recti(x1, y1, x2 - x1, y2 - y1);
    }

    public boolean isEmpty() {
        return w <= 0 || h <= 0;
    }
}
