package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum DoorAction implements IntEnum {
    DOOR_ACTION_OPEN(0), // If closed or closing, transitions to opening.
    DOOR_ACTION_CLOSE(1), // If open or opening, transitions to closing.
    DOOR_ACTION_TRIGGER(2); // Only works on fully open / closed doors. Closes / opens the door.

    private final int value;

    DoorAction(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static DoorAction of(int value) {
        return IntEnum.of(DoorAction.class, value);
    }
}
