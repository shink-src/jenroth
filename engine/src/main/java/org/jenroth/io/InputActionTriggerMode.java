package org.jenroth.io;

import org.jenroth.utility.IntEnum;

public enum InputActionTriggerMode implements IntEnum {
    TRIGGER_CONTINUOUSLY(0), // Trigger every frame as long as the key as pressed.
    TRIGGER_ONCE(1), // Trigger once per keypress (but not more than once per frame).
    TRIGGER_WITH_KEYREPEAT(2); // Trigger once, then trigger once every 66ms after a 500ms delay.

    private final int value;

    InputActionTriggerMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static InputActionTriggerMode of(int value) {
        return IntEnum.of(InputActionTriggerMode.class, value);
    }
}
