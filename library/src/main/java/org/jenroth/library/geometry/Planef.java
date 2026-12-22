package org.jenroth.library.geometry;

/**
 * Plane {@code normal.x * x + normal.y * y + normal.z * z + dist = 0}.
 *
 * @param normal                            Plane normal, unit vector.
 * @param dist                              D in A*x + B*y + C*z + D = 0. Basically, D = -A*x_0 - B*y_0 - C*z_0.
 */
public record Planef(Vec3f normal, float dist) {
    public Planef() {
        this(new Vec3f(), 0.0f);
    }

    public Planef withNormal(Vec3f newNormal) {
        return new Planef(newNormal, dist);
    }

    public Planef withDist(float newDist) {
        return new Planef(normal, newDist);
    }

    /**
     * @param point                         Point to calculate distance to.
     * @return                              Signed distance to the provided point from this plane. Positive value
     *                                      means that {@code point} is in the half-space that the normal is pointing
     *                                      to, and this usually is "outside" the model that the face belongs to.
     */
    public float signedDistanceTo(Vec3f point) {
        return dist + normal.x() * point.x() + normal.y() * point.y() + normal.z() * point.z();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Planef r && normal.equals(r.normal) && dist == r.dist;
    }

    @Override
    public int hashCode() {
        return 31 * normal.hashCode() + Float.hashCode(dist + 0.0f);
    }
}
