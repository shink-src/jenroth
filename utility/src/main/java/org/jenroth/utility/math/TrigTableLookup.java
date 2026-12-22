package org.jenroth.utility.math;

/**
 * Lookup table for trigonometric functions. Angles are in 1/2048ths of a full circle.
 */
public final class TrigTableLookup {
    public static final int uIntegerPi = 1024;
    public static final int uIntegerHalfPi = 512;
    public static final int uIntegerQuarterPi = 256;
    public static final int uIntegerDoublePi = 2048;
    public static final int uDoublePiMask = 2047;
    public static final int uPiMask = 1023;
    public static final int uHalfPiMask = 511;

    public static final TrigTableLookup TrigLUT = new TrigTableLookup();

    private final float[] _cosTable = new float[uIntegerHalfPi + 1];

    //----- (0x00452969)
    private TrigTableLookup() {
        for (int i = 0; i <= uIntegerHalfPi; i++)
            _cosTable[i] = (float) StrictMath.cos(i * Math.PI / uIntegerPi);
    }

    //----- (0x00402CAE)
    public float cos(int angle) {
        angle &= uDoublePiMask;

        if (angle > uIntegerPi)
            angle = uIntegerDoublePi - angle;
        if (angle >= uIntegerHalfPi) {
            return -_cosTable[uIntegerPi - angle];
        } else {
            return _cosTable[angle];
        }
    }

    //----- (0x0042EBDB)
    public float sin(int angle) {
        return cos(angle - uIntegerHalfPi);
    }

    /**
     * @param x                             X coordinate.
     * @param y                             Y coordinate.
     * @return                              Angle of the vector, in range [0, 2047].
     */
    //----- (0x0045281E)
    public int atan2(int x, int y) {
        double angle = StrictMath.atan2(y, x);

        // Rounding is important here, otherwise atan2(x, y) + atan2(y, x) != uIntegerHalfPi.
        return (int) MathUtils.round(angle / Math.PI * 1024) & uDoublePiMask;
    }
}
