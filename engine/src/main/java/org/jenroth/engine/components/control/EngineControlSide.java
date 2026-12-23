package org.jenroth.engine.components.control;

import org.jenroth.utility.IntEnum;

public enum EngineControlSide implements IntEnum {
    SIDE_GAME(0),
    SIDE_CONTROL(1);

    private final int value;

    EngineControlSide(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
