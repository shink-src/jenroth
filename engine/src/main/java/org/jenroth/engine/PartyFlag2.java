package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): is there other flag values? Maybe just drop this enum.
public enum PartyFlag2 implements IntEnum {
    PARTY_FLAGS_2_RUNNING(2);

    private final int value;

    PartyFlag2(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PartyFlag2 of(int value) {
        return IntEnum.of(PartyFlag2.class, value);
    }
}
