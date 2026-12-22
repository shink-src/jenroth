package org.jenroth.engine.components.control;

import org.jenroth.utility.IntEnum;

public enum EngineControlSide implements IntEnum {
    SIDE_GAME(0),
    SIDE_CONTROL(1);

    private final int _value;

    EngineControlSide(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }
}
