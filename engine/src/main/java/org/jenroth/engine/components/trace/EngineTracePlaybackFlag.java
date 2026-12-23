package org.jenroth.engine.components.trace;

import org.jenroth.utility.IntEnum;

public enum EngineTracePlaybackFlag implements IntEnum {
    TRACE_PLAYBACK_SKIP_RANDOM_CHECKS(1),
    TRACE_PLAYBACK_SKIP_TIME_CHECKS(2),
    TRACE_PLAYBACK_SKIP_STATE_CHECKS(4);

    private final int value;

    EngineTracePlaybackFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EngineTracePlaybackFlag of(int value) {
        return IntEnum.of(EngineTracePlaybackFlag.class, value);
    }
}
