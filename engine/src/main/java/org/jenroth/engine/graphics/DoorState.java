package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): most closed doors are in DOOR_OPEN, and most open doors are in DOOR_CLOSED. Rename states?
public enum DoorState implements IntEnum {
    DOOR_OPEN(0), // Initial state, door mesh is at a position where BLVDoor::p[XYZ]Offsets point.
    DOOR_CLOSING(1), // Going into alternative state.
    DOOR_CLOSED(2), // Alternative state, door mesh is at BLVDoor::p[XYZ]Offsets + BLVDoor::vDirection * BLVDoor::uMoveLength.
    DOOR_OPENING(3); // Going into initial state.

    private final int value;

    DoorState(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static DoorState of(int value) {
        return IntEnum.of(DoorState.class, value);
    }
}
