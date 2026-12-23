package org.jenroth.engine.evt;

import org.jenroth.utility.IntEnum;

/**
 * Whether an event started a map transition.
 */
public enum EvtTransition implements IntEnum {
    EVT_TRANSITION_NONE(0), // The party stays on this map.
    EVT_TRANSITION_STARTED(1); // The party is leaving this map.

    private final int value;

    EvtTransition(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtTransition of(int value) {
        return IntEnum.of(EvtTransition.class, value);
    }
}
