package org.jenroth.io;

import org.jenroth.utility.IntEnum;

public enum KeybindingsQuery implements IntEnum {
    KEYBINDINGS_ALL(0),
    KEYBINDINGS_CONFIGURABLE(1);

    private final int _value;

    KeybindingsQuery(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static KeybindingsQuery of(int value) {
        return IntEnum.of(KeybindingsQuery.class, value);
    }
}
