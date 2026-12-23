package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum SoundType implements IntEnum {
    SOUND_TYPE_LEVEL(0),
    SOUND_TYPE_SYSTEM(1),
    SOUND_TYPE_SWAP(2),
    SOUND_TYPE_UNKNOWN(3),
    SOUND_TYPE_LOCK(4);

    private final int value;

    SoundType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SoundType of(int value) {
        return IntEnum.of(SoundType.class, value);
    }
}
