package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

public enum PlatformOpenGLProfile implements IntEnum {
    GL_PROFILE_CORE(0),
    GL_PROFILE_COMPATIBILITY(1),
    GL_PROFILE_ES(2);

    private final int value;

    PlatformOpenGLProfile(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformOpenGLProfile of(int value) {
        return IntEnum.of(PlatformOpenGLProfile.class, value);
    }
}
