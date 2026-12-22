package org.jenroth.io;

import org.jenroth.utility.IntEnum;

public enum TextInputType implements IntEnum {
    TEXT_INPUT_NONE(0),
    TEXT_INPUT_TEXT(1),
    TEXT_INPUT_NUMBER(2);

    private final int _value;

    TextInputType(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static TextInputType of(int value) {
        return IntEnum.of(TextInputType.class, value);
    }
}
