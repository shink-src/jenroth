package org.jenroth.utility.math;

public final class MathUtils {
    /** {@code std::round}, rounds halves away from zero. */
    public static double round(double value) {
        double result = Math.floor(Math.abs(value));
        if (Math.abs(value) - result >= 0.5)
            result += 1;
        return Math.copySign(result, value);
    }

    /** {@code std::round}, rounds halves away from zero. */
    public static float round(float value) {
        return (float) round((double) value);
    }

    private MathUtils() {
    }
}
