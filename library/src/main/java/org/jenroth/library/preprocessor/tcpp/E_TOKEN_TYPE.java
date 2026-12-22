package org.jenroth.library.preprocessor.tcpp;

import org.jenroth.utility.IntEnum;

public enum E_TOKEN_TYPE implements IntEnum {
    IDENTIFIER(0),
    DEFINE(1),
    IF(2),
    ELSE(3),
    ELIF(4),
    UNDEF(5),
    ENDIF(6),
    INCLUDE(7),
    DEFINED(8),
    IFNDEF(9),
    IFDEF(10),
    SPACE(11),
    BLOB(12),
    OPEN_BRACKET(13),
    CLOSE_BRACKET(14),
    OPEN_SQUARE_BRACKET(15),
    CLOSE_SQUARE_BRACKET(16),
    OPEN_BRACE(17),
    CLOSE_BRACE(18),
    COMMA(19),
    NEWLINE(20),
    LESS(21),
    GREATER(22),
    QUOTES(23),
    KEYWORD(24),
    END(25),
    REJECT_MACRO(26), // Special type of a token to provide meta information.
    STRINGIZE_OP(27),
    CONCAT_OP(28),
    NUMBER(29),
    PLUS(30),
    MINUS(31),
    SLASH(32),
    STAR(33),
    OR(34),
    AND(35),
    AMPERSAND(36),
    VLINE(37),
    LSHIFT(38),
    RSHIFT(39),
    NOT(40),
    GE(41),
    LE(42),
    EQ(43),
    NE(44),
    SEMICOLON(45),
    CUSTOM_DIRECTIVE(46),
    COMMENTARY(47),
    UNKNOWN(48),
    ELLIPSIS(49);

    private final int _value;

    E_TOKEN_TYPE(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static E_TOKEN_TYPE of(int value) {
        return IntEnum.of(E_TOKEN_TYPE.class, value);
    }
}
