package org.jenroth.core.serialization;

import static org.jenroth.library.platform.PlatformKey.*;

import java.util.Optional;

import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.serialization.CaseSensitivity;
import org.jenroth.library.serialization.EnumSerializer;

/**
 * Serialization of {@link PlatformKey}, registered when this class is initialized. Classes that serialize keys through
 * {@link org.jenroth.library.serialization.Serialization} call {@link #init()} from their static initializer.
 */
public final class PlatformKeySerialization {
    // TODO(captainurist): these should be localizable?
    public static final EnumSerializer<PlatformKey> SERIALIZER =
            EnumSerializer.builder(PlatformKey.class, CaseSensitivity.CASE_INSENSITIVE)
                    .add(KEY_F1, "F1")
                    .add(KEY_F2, "F2")
                    .add(KEY_F3, "F3")
                    .add(KEY_F4, "F4")
                    .add(KEY_F5, "F5")
                    .add(KEY_F6, "F6")
                    .add(KEY_F7, "F7")
                    .add(KEY_F8, "F8")
                    .add(KEY_F9, "F9")
                    .add(KEY_F10, "F10")
                    .add(KEY_F11, "F11")
                    .add(KEY_F12, "F12")
                    .add(KEY_F13, "F13")
                    .add(KEY_F14, "F14")
                    .add(KEY_F15, "F15")
                    .add(KEY_F16, "F16")
                    .add(KEY_F17, "F17")
                    .add(KEY_F18, "F18")
                    .add(KEY_F19, "F19")
                    .add(KEY_F20, "F20")
                    .add(KEY_F21, "F21")
                    .add(KEY_F22, "F22")
                    .add(KEY_F23, "F23")
                    .add(KEY_F24, "F24")

                    .add(KEY_A, "A")
                    .add(KEY_B, "B")
                    .add(KEY_C, "C")
                    .add(KEY_D, "D")
                    .add(KEY_E, "E")
                    .add(KEY_F, "F")
                    .add(KEY_G, "G")
                    .add(KEY_H, "H")
                    .add(KEY_I, "I")
                    .add(KEY_J, "J")
                    .add(KEY_K, "K")
                    .add(KEY_L, "L")
                    .add(KEY_M, "M")
                    .add(KEY_N, "N")
                    .add(KEY_O, "O")
                    .add(KEY_P, "P")
                    .add(KEY_Q, "Q")
                    .add(KEY_R, "R")
                    .add(KEY_S, "S")
                    .add(KEY_T, "T")
                    .add(KEY_U, "U")
                    .add(KEY_V, "V")
                    .add(KEY_W, "W")
                    .add(KEY_X, "X")
                    .add(KEY_Y, "Y")
                    .add(KEY_Z, "Z")

                    .add(KEY_DIGIT_1, "1")
                    .add(KEY_DIGIT_2, "2")
                    .add(KEY_DIGIT_3, "3")
                    .add(KEY_DIGIT_4, "4")
                    .add(KEY_DIGIT_5, "5")
                    .add(KEY_DIGIT_6, "6")
                    .add(KEY_DIGIT_7, "7")
                    .add(KEY_DIGIT_8, "8")
                    .add(KEY_DIGIT_9, "9")
                    .add(KEY_DIGIT_0, "0")

                    .add(KEY_UP, "UP")
                    .add(KEY_DOWN, "DOWN")
                    .add(KEY_LEFT, "LEFT")
                    .add(KEY_RIGHT, "RIGHT")
                    .add(KEY_RETURN, "RETURN")
                    .add(KEY_ESCAPE, "ESCAPE")
                    .add(KEY_SPACE, "SPACE")
                    .add(KEY_PAGEDOWN, "PAGE DOWN")
                    .add(KEY_PAGEUP, "PAGE UP")
                    .add(KEY_TAB, "TAB")
                    .add(KEY_SUBTRACT, "SUBTRACT")
                    .add(KEY_ADD, "ADD")
                    .add(KEY_END, "END")
                    .add(KEY_DELETE, "DELETE")
                    .add(KEY_HOME, "HOME")
                    .add(KEY_INSERT, "INSERT")
                    .add(KEY_COMMA, "COMMA")
                    .add(KEY_DECIMAL, "DECIMAL")
                    .add(KEY_SEMICOLON, "SEMICOLON")
                    .add(KEY_PERIOD, "PERIOD")
                    .add(KEY_SLASH, "SLASH")
                    .add(KEY_SINGLEQUOTE, "SQUOTE")
                    .add(KEY_BACKSLASH, "BACKSLASH")
                    .add(KEY_BACKSPACE, "BACKSPACE")
                    .add(KEY_LEFTBRACKET, "L BRACKET")
                    .add(KEY_RIGHTBRACKET, "R BRACKET")
                    .add(KEY_TILDE, "~")
                    .add(KEY_PRINTSCREEN, "PRINT SCREEN")
                    .add(KEY_SELECT, "SELECT")

                    .add(KEY_CONTROL, "CONTROL")
                    .add(KEY_ALT, "ALT")
                    .add(KEY_SHIFT, "SHIFT")

                    .add(KEY_NUMPAD_0, "NUMPAD 0")
                    .add(KEY_NUMPAD_1, "NUMPAD 1")
                    .add(KEY_NUMPAD_2, "NUMPAD 2")
                    .add(KEY_NUMPAD_3, "NUMPAD 3")
                    .add(KEY_NUMPAD_4, "NUMPAD 4")
                    .add(KEY_NUMPAD_5, "NUMPAD 5")
                    .add(KEY_NUMPAD_6, "NUMPAD 6")
                    .add(KEY_NUMPAD_7, "NUMPAD 7")
                    .add(KEY_NUMPAD_8, "NUMPAD 8")
                    .add(KEY_NUMPAD_9, "NUMPAD 9")

                    .add(KEY_GAMEPAD_A, "A (CROSS)")
                    .add(KEY_GAMEPAD_B, "B (CIRCLE)")
                    .add(KEY_GAMEPAD_X, "X (SQUARE)")
                    .add(KEY_GAMEPAD_Y, "Y (TRIANGLE)")
                    .add(KEY_GAMEPAD_LEFT, "DPAD LEFT")
                    .add(KEY_GAMEPAD_RIGHT, "DPAD RIGHT")
                    .add(KEY_GAMEPAD_UP, "DPAD UP")
                    .add(KEY_GAMEPAD_DOWN, "DPAD DOWN")
                    .add(KEY_GAMEPAD_L1, "L1")
                    .add(KEY_GAMEPAD_R1, "R1")
                    .add(KEY_GAMEPAD_L3, "L3")
                    .add(KEY_GAMEPAD_R3, "R3")
                    .add(KEY_GAMEPAD_START, "START")
                    .add(KEY_GAMEPAD_BACK, "BACK")
                    .add(KEY_GAMEPAD_GUIDE, "GUIDE")
                    .add(KEY_GAMEPAD_TOUCHPAD, "TOUCHPAD")

                    .add(KEY_GAMEPAD_LEFTSTICK_LEFT, "LSTICK LEFT")
                    .add(KEY_GAMEPAD_LEFTSTICK_RIGHT, "LSTICK RIGHT")
                    .add(KEY_GAMEPAD_LEFTSTICK_UP, "LSTICK UP")
                    .add(KEY_GAMEPAD_LEFTSTICK_DOWN, "LSTICK DOWN")
                    .add(KEY_GAMEPAD_RIGHTSTICK_LEFT, "RSTICK LEFT")
                    .add(KEY_GAMEPAD_RIGHTSTICK_RIGHT, "RSTICK RIGHT")
                    .add(KEY_GAMEPAD_RIGHTSTICK_UP, "RSTICK UP")
                    .add(KEY_GAMEPAD_RIGHTSTICK_DOWN, "RSTICK DOWN")
                    .add(KEY_GAMEPAD_L2, "L2")
                    .add(KEY_GAMEPAD_R2, "R2")
                    .add(KEY_NONE, "")
                    .add(KEY_NONE, "-NOT-SET-") // Deserialization only, tryParseDisplayName relies on it.
                    .register();

    private PlatformKeySerialization() {}

    public static void init() {}

    public static String getDisplayName(PlatformKey key) {
        if (key == KEY_NONE)
            return "-NOT-SET-";
        return SERIALIZER.serialize(key);
    }

    public static Optional<PlatformKey> tryParseDisplayName(String displayName) {
        return SERIALIZER.tryDeserialize(displayName);
    }
}
