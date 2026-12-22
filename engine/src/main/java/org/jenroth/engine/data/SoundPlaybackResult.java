package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum SoundPlaybackResult implements IntEnum {
    SOUND_PLAYBACK_INVALID(0),
    SOUND_PLAYBACK_FAILED(1),
    SOUND_PLAYBACK_SKIPPED(2),
    SOUND_PLAYBACK_SUCCEEDED(3);

    private final int _value;

    SoundPlaybackResult(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static SoundPlaybackResult of(int value) {
        return IntEnum.of(SoundPlaybackResult.class, value);
    }
}
