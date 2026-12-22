package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

public enum PlatformOpenGLProfile implements IntEnum {
    GL_PROFILE_CORE(0),
    GL_PROFILE_COMPATIBILITY(1),
    GL_PROFILE_ES(2);

    private final int _value;

    PlatformOpenGLProfile(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static PlatformOpenGLProfile of(int value) {
        return IntEnum.of(PlatformOpenGLProfile.class, value);
    }
}
