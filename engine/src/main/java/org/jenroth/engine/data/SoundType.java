package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum SoundType implements IntEnum {
    SOUND_TYPE_LEVEL(0),
    SOUND_TYPE_SYSTEM(1),
    SOUND_TYPE_SWAP(2),
    SOUND_TYPE_UNKNOWN(3),
    SOUND_TYPE_LOCK(4);

    private final int _value;

    SoundType(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static SoundType of(int value) {
        return IntEnum.of(SoundType.class, value);
    }
}
