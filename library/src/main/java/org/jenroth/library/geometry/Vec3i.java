package org.jenroth.library.geometry;

import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

/**
 * 3D integer vector.
 */
public record Vec3i(int x, int y, int z) {
    public Vec3i() {
        this(0, 0, 0);
    }

    public static Vec3i fromPolar(int length, int yaw, int pitch) {
        float cosPitch = TrigLUT.cos(pitch);
        float sinPitch = TrigLUT.sin(pitch);
        float cosYaw = TrigLUT.cos(yaw);
        float sinYaw = TrigLUT.sin(yaw);
        return new Vec3i((int) (cosYaw * cosPitch * length), (int) (sinYaw * cosPitch * length),
                (int) (sinPitch * length));
    }

    public Vec3i withX(int newX) {
        return new Vec3i(newX, y, z);
    }

    public Vec3i withY(int newY) {
        return new Vec3i(x, newY, z);
    }

    public Vec3i withZ(int newZ) {
        return new Vec3i(x, y, newZ);
    }

    public Vec2i xy() {
        return new Vec2i(x, y);
    }

    public Vec3f toFloat() {
        return new Vec3f(x, y, z);
    }

    public Vec3f toFloatFromFixpoint() {
        return new Vec3f((float) (x / 65536.0), (float) (y / 65536.0), (float) (z / 65536.0));
    }

    public long lengthSqr() {
        return (long) x * x + (long) y * y + (long) z * z; // Squares of outdoor distances overflow an int.
    }

    public int length() {
        return (int) Math.sqrt((double) lengthSqr());
    }

    /**
     * @return                              L-inf norm.
     */
    public int chebyshevLength() {
        return Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
    }

    public Vec3i plus(Vec3i r) {
        return new Vec3i(x + r.x, y + r.y, z + r.z);
    }

    public Vec3i minus(Vec3i r) {
        return new Vec3i(x - r.x, y - r.y, z - r.z);
    }

    public Vec3i times(int r) {
        return new Vec3i(x * r, y * r, z * r);
    }

    public Vec3i dividedBy(int r) {
        return new Vec3i(x / r, y / r, z / r);
    }

    public Vec3i negated() {
        return new Vec3i(-x, -y, -z);
    }

    public Vec3i cross(Vec3i r) {
        return new Vec3i(y * r.z - z * r.y, z * r.x - x * r.z, x * r.y - y * r.x);
    }

    public int dot(Vec3i r) {
        return x * r.x + y * r.y + z * r.z;
    }
}
