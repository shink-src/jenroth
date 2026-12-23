package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum StealResult implements IntEnum {
    STEAL_BUSTED(0), // Failed to steal & was caught.
    STEAL_NOTHING(1), // Either failed to steal, or there was nothing to steal.
    STEAL_SUCCESS(2); // Stolen successfully.

    private final int value;

    StealResult(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
