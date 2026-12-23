package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum SoundFlag implements IntEnum {
    SOUND_FLAG_LOCKED(1),
    SOUND_FLAG_3D(2);

    private final int value;

    SoundFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SoundFlag of(int value) {
        return IntEnum.of(SoundFlag.class, value);
    }
}
