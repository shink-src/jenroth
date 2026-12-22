package org.jenroth.library.geometry;

/**
 * Float bounding box. Equality compares components with {@code ==}.
 */
public record BBoxf(float x1, float x2, float y1, float y2, float z1, float z2) {
    public BBoxf() {
        this(0, 0, 0, 0, 0, 0);
    }

    /**
     * @param center                        Center of the bounding box.
     * @param halfSide                      Half the length of the edge of the resulting bounding box cube.
     * @return                              Cubic bounding box centered at {@code center} with sides twice the
     *                                      {@code halfSide}.
     */
    public static BBoxf cubic(Vec3f center, float halfSide) {
        assert halfSide >= 0;

        return new BBoxf(center.x() - halfSide, center.x() + halfSide,
                center.y() - halfSide, center.y() + halfSide,
                center.z() - halfSide, center.z() + halfSide);
    }

    /**
     * @param a                             Point a.
     * @param b                             Point b.
     * @return                              Bounding box containing both passed points.
     */
    public static BBoxf forPoints(Vec3f a, Vec3f b) {
        return new BBoxf(Math.min(a.x(), b.x()), Math.max(a.x(), b.x()),
                Math.min(a.y(), b.y()), Math.max(a.y(), b.y()),
                Math.min(a.z(), b.z()), Math.max(a.z(), b.z()));
    }

    public static BBoxf forPoints(Iterable<Vec3f> range) {
        BBoxf result = null;
        for (Vec3f point : range) {
            BBoxf box = forPoints(point, point);
            result = result == null ? box : result.or(box);
        }
        return result == null ? new BBoxf() : result;
    }

    public static BBoxf forCylinder(Vec3f bottomCenter, float radius, float height) {
        assert radius >= 0 && height >= 0;

        return new BBoxf(bottomCenter.x() - radius, bottomCenter.x() + radius,
                bottomCenter.y() - radius, bottomCenter.y() + radius,
                bottomCenter.z(), bottomCenter.z() + height);
    }

    public boolean containsXY(float x, float y) {
        return x >= x1 && x <= x2 && y >= y1 && y <= y2;
    }

    public boolean contains(Vec3f pos) {
        return x1 <= pos.x() && pos.x() <= x2 && y1 <= pos.y() && pos.y() <= y2 && z1 <= pos.z() && pos.z() <= z2;
    }

    public boolean intersects(BBoxf other) {
        return x1 <= other.x2 && x2 >= other.x1 &&
                y1 <= other.y2 && y2 >= other.y1 &&
                z1 <= other.z2 && z2 >= other.z1;
    }

    public boolean intersects(BBoxi other) {
        return x1 <= other.x2() && x2 >= other.x1() &&
                y1 <= other.y2() && y2 >= other.y1() &&
                z1 <= other.z2() && z2 >= other.z1();
    }

    public boolean intersectsCube(Vec3f center, float halfSide) {
        assert halfSide >= 0;

        return x1 <= center.x() + halfSide && x2 >= center.x() - halfSide &&
                y1 <= center.y() + halfSide && y2 >= center.y() - halfSide &&
                z1 <= center.z() + halfSide && z2 >= center.z() - halfSide;
    }

    public boolean intersectsCuboid(Vec3f center, Vec3f halfSize) {
        assert halfSize.x() >= 0 && halfSize.y() >= 0 && halfSize.z() >= 0;

        return x1 <= center.x() + halfSize.x() && x2 >= center.x() - halfSize.x() &&
                y1 <= center.y() + halfSize.y() && y2 >= center.y() - halfSize.y() &&
                z1 <= center.z() + halfSize.z() && z2 >= center.z() - halfSize.z();
    }

    public BBoxf or(BBoxf r) {
        return new BBoxf(Math.min(x1, r.x1), Math.max(x2, r.x2),
                Math.min(y1, r.y1), Math.max(y2, r.y2),
                Math.min(z1, r.z1), Math.max(z2, r.z2));
    }

    public Vec3f center() {
        return new Vec3f((x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2);
    }

    public Vec3f size() {
        return new Vec3f(x2 - x1, y2 - y1, z2 - z1);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BBoxf r && x1 == r.x1 && x2 == r.x2 && y1 == r.y1 && y2 == r.y2 && z1 == r.z1 &&
                z2 == r.z2;
    }

    @Override
    public int hashCode() {
        int result = 31 * Float.hashCode(x1 + 0.0f) + Float.hashCode(x2 + 0.0f);
        result = 31 * (31 * result + Float.hashCode(y1 + 0.0f)) + Float.hashCode(y2 + 0.0f);
        return 31 * (31 * result + Float.hashCode(z1 + 0.0f)) + Float.hashCode(z2 + 0.0f);
    }
}
