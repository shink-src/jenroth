package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): is there other flag values? Maybe just drop this enum.
public enum PARTY_FLAG_2 implements IntEnum {
    PARTY_FLAGS_2_RUNNING(2);

    private final int _value;

    PARTY_FLAG_2(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static PARTY_FLAG_2 of(int value) {
        return IntEnum.of(PARTY_FLAG_2.class, value);
    }
}
