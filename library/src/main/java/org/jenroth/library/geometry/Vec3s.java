package org.jenroth.library.geometry;

/**
 * 3D vector of signed 16-bit integers, the int constructor truncates like {@code int16_t}.
 */
public record Vec3s(short x, short y, short z) {
    public Vec3s() {
        this(0, 0, 0);
    }

    public Vec3s(int x, int y, int z) {
        this((short) x, (short) y, (short) z);
    }

    public Vec3s withX(int newX) {
        return new Vec3s(newX, y, z);
    }

    public Vec3s withY(int newY) {
        return new Vec3s(x, newY, z);
    }

    public Vec3s withZ(int newZ) {
        return new Vec3s(x, y, newZ);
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

    public short length() {
        return (short) Math.sqrt((double) lengthSqr());
    }

    /**
     * @return                              L-inf norm.
     */
    public short chebyshevLength() {
        return (short) Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
    }

    public Vec3s plus(Vec3s r) {
        return new Vec3s(x + r.x, y + r.y, z + r.z);
    }

    public Vec3s minus(Vec3s r) {
        return new Vec3s(x - r.x, y - r.y, z - r.z);
    }

    public Vec3s times(int r) {
        short s = (short) r;
        return new Vec3s(x * s, y * s, z * s);
    }

    public Vec3s dividedBy(int r) {
        short s = (short) r;
        return new Vec3s(x / s, y / s, z / s);
    }

    public Vec3s negated() {
        return new Vec3s(-x, -y, -z);
    }

    public Vec3s cross(Vec3s r) {
        return new Vec3s(y * r.z - z * r.y, z * r.x - x * r.z, x * r.y - y * r.x);
    }

    public short dot(Vec3s r) {
        return (short) (x * r.x + y * r.y + z * r.z);
    }

    public Vec2i xy() {
        return new Vec2i(x, y);
    }
}
