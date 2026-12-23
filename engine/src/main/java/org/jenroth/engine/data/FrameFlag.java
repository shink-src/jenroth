package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum FrameFlag implements IntEnum {
    FRAME_HAS_MORE(1), // There are more frames belonging to the current animation after this frame.
    FRAME_FIRST(4); // This frame is the first one in an animation.

    private final int value;

    FrameFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static FrameFlag of(int value) {
        return IntEnum.of(FrameFlag.class, value);
    }
}
