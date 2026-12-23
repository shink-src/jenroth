package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

public enum PlatformVSyncMode implements IntEnum {
    GL_VSYNC_NONE(0),
    GL_VSYNC_ADAPTIVE(1),
    GL_VSYNC_NORMAL(2);

    private final int value;

    PlatformVSyncMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformVSyncMode of(int value) {
        return IntEnum.of(PlatformVSyncMode.class, value);
    }
}
