package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

public enum PlatformKey implements IntEnum {
    // usual text input
    KEY_CHAR(0), // TODO(captainurist): this doesn't belong here

    // scancodes (language and case neutral)
    KEY_F1(1),
    KEY_F2(2),
    KEY_F3(3),
    KEY_F4(4),
    KEY_F5(5),
    KEY_F6(6),
    KEY_F7(7),
    KEY_F8(8),
    KEY_F9(9),
    KEY_F10(10),
    KEY_F11(11),
    KEY_F12(12),
    KEY_F13(13),
    KEY_F14(14),
    KEY_F15(15),
    KEY_F16(16),
    KEY_F17(17),
    KEY_F18(18),
    KEY_F19(19),
    KEY_F20(20),
    KEY_F21(21),
    KEY_F22(22),
    KEY_F23(23),
    KEY_F24(24),

    KEY_DIGIT_0(25), KEY_DIGIT_1(26), KEY_DIGIT_2(27), KEY_DIGIT_3(28), KEY_DIGIT_4(29), KEY_DIGIT_5(30),
    KEY_DIGIT_6(31), KEY_DIGIT_7(32), KEY_DIGIT_8(33), KEY_DIGIT_9(34),

    KEY_A(35), KEY_B(36), KEY_C(37), KEY_D(38), KEY_E(39), KEY_F(40), KEY_G(41),
    KEY_H(42), KEY_I(43), KEY_J(44), KEY_K(45), KEY_L(46), KEY_M(47), KEY_N(48), KEY_O(49), KEY_P(50),
    KEY_Q(51), KEY_R(52), KEY_S(53),
    KEY_T(54), KEY_U(55), KEY_V(56),
    KEY_W(57), KEY_X(58), KEY_Y(59), KEY_Z(60),

    KEY_RETURN(61),
    KEY_ESCAPE(62),
    KEY_TAB(63),
    KEY_BACKSPACE(64),
    KEY_SPACE(65),

    KEY_ADD(66),
    KEY_SUBTRACT(67),
    KEY_COMMA(68),
    KEY_LEFTBRACKET(69),
    KEY_RIGHTBRACKET(70),
    KEY_DECIMAL(71),
    KEY_SEMICOLON(72),
    KEY_PERIOD(73),
    KEY_SLASH(74),
    KEY_SINGLEQUOTE(75),
    KEY_BACKSLASH(76),
    KEY_TILDE(77),

    KEY_LEFT(78),
    KEY_RIGHT(79),
    KEY_UP(80),
    KEY_DOWN(81),

    KEY_PRINTSCREEN(82),

    KEY_INSERT(83),
    KEY_HOME(84),
    KEY_END(85),
    KEY_PAGEUP(86),
    KEY_PAGEDOWN(87),
    KEY_DELETE(88),
    KEY_SELECT(89),

    KEY_CONTROL(90),
    KEY_ALT(91),
    KEY_SHIFT(92),

    KEY_NUMPAD_0(93), KEY_NUMPAD_1(94), KEY_NUMPAD_2(95), KEY_NUMPAD_3(96), KEY_NUMPAD_4(97), KEY_NUMPAD_5(98),
    KEY_NUMPAD_6(99), KEY_NUMPAD_7(100), KEY_NUMPAD_8(101), KEY_NUMPAD_9(102),

    KEY_GAMEPAD_A(103),
    KEY_GAMEPAD_B(104),
    KEY_GAMEPAD_X(105),
    KEY_GAMEPAD_Y(106),
    KEY_GAMEPAD_LEFT(107),
    KEY_GAMEPAD_RIGHT(108),
    KEY_GAMEPAD_UP(109),
    KEY_GAMEPAD_DOWN(110),
    KEY_GAMEPAD_L1(111),
    KEY_GAMEPAD_R1(112),
    KEY_GAMEPAD_L3(113),
    KEY_GAMEPAD_R3(114),
    KEY_GAMEPAD_START(115),
    KEY_GAMEPAD_BACK(116),
    KEY_GAMEPAD_GUIDE(117),
    KEY_GAMEPAD_TOUCHPAD(118),

    KEY_GAMEPAD_LEFTSTICK_LEFT(119),
    KEY_GAMEPAD_LEFTSTICK_RIGHT(120),
    KEY_GAMEPAD_LEFTSTICK_UP(121),
    KEY_GAMEPAD_LEFTSTICK_DOWN(122),
    KEY_GAMEPAD_RIGHTSTICK_LEFT(123),
    KEY_GAMEPAD_RIGHTSTICK_RIGHT(124),
    KEY_GAMEPAD_RIGHTSTICK_UP(125),
    KEY_GAMEPAD_RIGHTSTICK_DOWN(126),
    KEY_GAMEPAD_L2(127),
    KEY_GAMEPAD_R2(128),

    KEY_NONE(129);

    public static final PlatformKey KEY_FIRST = KEY_CHAR;
    public static final PlatformKey KEY_LAST = KEY_GAMEPAD_R2;

    private final int value;

    PlatformKey(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformKey of(int value) {
        return IntEnum.of(PlatformKey.class, value);
    }
}
