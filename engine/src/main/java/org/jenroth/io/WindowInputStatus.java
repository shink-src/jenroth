package org.jenroth.io;

import org.jenroth.utility.IntEnum;

public enum WindowInputStatus implements IntEnum {
    WINDOW_INPUT_NONE(0),
    WINDOW_INPUT_IN_PROGRESS(1),
    WINDOW_INPUT_CONFIRMED(2);

    private final int value;

    WindowInputStatus(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static WindowInputStatus of(int value) {
        return IntEnum.of(WindowInputStatus.class, value);
    }
}
