package org.jenroth.engine.evt;

import org.jenroth.utility.IntEnum;

/**
 * Which evt file an event comes from.
 */
public enum EvtSource implements IntEnum {
    EVT_SOURCE_MAP(0), // The current map's, with texts from the map's string table.
    EVT_SOURCE_GLOBAL(1); // global.evt, with texts from the NPC topic table.

    private final int value;

    EvtSource(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtSource of(int value) {
        return IntEnum.of(EvtSource.class, value);
    }
}
