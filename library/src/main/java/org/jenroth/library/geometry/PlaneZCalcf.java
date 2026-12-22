package org.jenroth.library.geometry;

import org.jenroth.utility.math.FloatUtils;

/**
 * Helper structure for calculating Z-coordinate of a point on a plane given x and y, basically a storage for
 * coefficients in {@code z = ax + by + c} equation.
 */
public record PlaneZCalcf(float a, float b, float c) {
    public PlaneZCalcf() {
        this(0, 0, 0);
    }

    /**
     * @param plane                         Plane to calculate Z-coordinates on.
     * @return                              Coefficients for {@code plane}, all zero for a vertical plane.
     */
    public static PlaneZCalcf of(Planef plane) {
        Vec3f normal = plane.normal();
        if (FloatUtils.fuzzyIsNull(normal.z()))
            return new PlaneZCalcf();
        return new PlaneZCalcf(-normal.x() / normal.z(), -normal.y() / normal.z(), -plane.dist() / normal.z());
    }

    public float calculate(float x, float y) {
        return a * x + b * y + c;
    }
}
