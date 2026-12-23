package org.jenroth.library.environment;

import org.jenroth.utility.IntEnum;

public enum EnvironmentPath implements IntEnum {
    PATH_HOME(0),
    PATH_ANDROID_STORAGE_INTERNAL(1),
    PATH_ANDROID_STORAGE_EXTERNAL(2),
    PATH_WINDOWS_SAVED_GAMES(3);

    private final int value;

    EnvironmentPath(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EnvironmentPath of(int value) {
        return IntEnum.of(EnvironmentPath.class, value);
    }
}
