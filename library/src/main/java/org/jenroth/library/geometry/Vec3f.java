package org.jenroth.library.geometry;

import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

import org.jenroth.utility.math.MathUtils;

/**
 * 3D float vector. Equality compares components with {@code ==}.
 */
public record Vec3f(float x, float y, float z) {
    public Vec3f() {
        this(0, 0, 0);
    }

    public static Vec3f fromPolar(float length, int yaw, int pitch) {
        float cosPitch = TrigLUT.cos(pitch);
        float sinPitch = TrigLUT.sin(pitch);
        float cosYaw = TrigLUT.cos(yaw);
        float sinYaw = TrigLUT.sin(yaw);
        return new Vec3f(cosYaw * cosPitch * length, sinYaw * cosPitch * length, sinPitch * length);
    }

    public Vec3f withX(float newX) {
        return new Vec3f(newX, y, z);
    }

    public Vec3f withY(float newY) {
        return new Vec3f(x, newY, z);
    }

    public Vec3f withZ(float newZ) {
        return new Vec3f(x, y, newZ);
    }

    public Vec2f xy() {
        return new Vec2f(x, y);
    }

    /**
     * @return                              Unit vector with the same direction, or a zero vector.
     */
    public Vec3f normalized() {
        float length = length();
        float denom = 0;
        if (length > 0)
            denom = 1.0f / length;
        return new Vec3f(x * denom, y * denom, z * denom);
    }

    public Vec3i toInt() {
        return new Vec3i((int) MathUtils.round(x), (int) MathUtils.round(y), (int) MathUtils.round(z));
    }

    public Vec3i toFixpoint() {
        return new Vec3i((int) MathUtils.round(x * 65536.0), (int) MathUtils.round(y * 65536.0),
                (int) MathUtils.round(z * 65536.0));
    }

    public float lengthSqr() {
        return x * x + y * y + z * z;
    }

    public float length() {
        return (float) Math.sqrt(lengthSqr());
    }

    /**
     * @return                              L-inf norm.
     */
    public float chebyshevLength() {
        return Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
    }

    public Vec3f plus(Vec3f r) {
        return new Vec3f(x + r.x, y + r.y, z + r.z);
    }

    public Vec3f minus(Vec3f r) {
        return new Vec3f(x - r.x, y - r.y, z - r.z);
    }

    public Vec3f times(float r) {
        return new Vec3f(x * r, y * r, z * r);
    }

    public Vec3f dividedBy(float r) {
        return new Vec3f(x / r, y / r, z / r);
    }

    public Vec3f negated() {
        return new Vec3f(-x, -y, -z);
    }

    public Vec3f cross(Vec3f r) {
        return new Vec3f(y * r.z - z * r.y, z * r.x - x * r.z, x * r.y - y * r.x);
    }

    public float dot(Vec3f r) {
        return x * r.x + y * r.y + z * r.z;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Vec3f r && x == r.x && y == r.y && z == r.z;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * Float.hashCode(x + 0.0f) + Float.hashCode(y + 0.0f)) + Float.hashCode(z + 0.0f);
    }
}
