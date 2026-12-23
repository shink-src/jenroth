package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

// door attr
public enum DoorAttribute implements IntEnum {
    DOOR_TRIGGERED(1),
    DOOR_SETTING_UP(2), // unused
    DOOR_NOSOUND(4);

    private final int value;

    DoorAttribute(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static DoorAttribute of(int value) {
        return IntEnum.of(DoorAttribute.class, value);
    }
}
