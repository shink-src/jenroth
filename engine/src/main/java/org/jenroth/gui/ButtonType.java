package org.jenroth.gui;

import org.jenroth.utility.IntEnum;

// TODO(pskelton): move to button
public enum ButtonType implements IntEnum {
    BUTTON_TYPE_NORMAL(0),
    BUTTON_TYPE_CHARACTER(1),
    BUTTON_TYPE_SKILLS(2);

    private final int value;

    ButtonType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
