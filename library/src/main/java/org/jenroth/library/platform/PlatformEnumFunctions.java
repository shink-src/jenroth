package org.jenroth.library.platform;

public final class PlatformEnumFunctions {
    private PlatformEnumFunctions() {}

    public static PlatformKey platformKeyForDigit(int digit) {
        assert digit >= 0 && digit <= 9;

        return PlatformKey.of(PlatformKey.KEY_DIGIT_0.value() + digit);
    }
}
