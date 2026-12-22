package org.jenroth.gui;

import org.jenroth.utility.IntEnum;

// TODO(pskelton): move to button
public enum ButtonType implements IntEnum {
    BUTTON_TYPE_NORMAL(0),
    BUTTON_TYPE_CHARACTER(1),
    BUTTON_TYPE_SKILLS(2);

    private final int _value;

    ButtonType(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }
}
