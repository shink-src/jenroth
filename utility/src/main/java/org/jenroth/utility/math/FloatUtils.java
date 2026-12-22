package org.jenroth.utility.math;

public final class FloatUtils {
    public static boolean fuzzyIsNull(float value) {
        return fuzzyIsNull(value, 0.00001f);
    }

    public static boolean fuzzyIsNull(float value, float eps) {
        return Math.abs(value) < eps;
    }

    public static boolean fuzzyIsNull(double value) {
        return fuzzyIsNull(value, 0.000000000001);
    }

    public static boolean fuzzyIsNull(double value, double eps) {
        return Math.abs(value) < eps;
    }

    public static boolean fuzzyEquals(float l, float r) {
        return fuzzyEquals(l, r, 0.00001f);
    }

    public static boolean fuzzyEquals(float l, float r, float eps) {
        return Math.abs(l - r) <= Math.min(Math.abs(l), Math.abs(r)) * eps;
    }

    public static boolean fuzzyEquals(double l, double r) {
        return fuzzyEquals(l, r, 0.000000000001);
    }

    public static boolean fuzzyEquals(double l, double r, double eps) {
        return Math.abs(l - r) <= Math.min(Math.abs(l), Math.abs(r)) * eps;
    }

    private FloatUtils() {
    }
}
