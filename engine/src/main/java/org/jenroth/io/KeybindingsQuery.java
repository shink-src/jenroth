package org.jenroth.io;

import org.jenroth.utility.IntEnum;

public enum KeybindingsQuery implements IntEnum {
    KEYBINDINGS_ALL(0),
    KEYBINDINGS_CONFIGURABLE(1);

    private final int value;

    KeybindingsQuery(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static KeybindingsQuery of(int value) {
        return IntEnum.of(KeybindingsQuery.class, value);
    }
}
