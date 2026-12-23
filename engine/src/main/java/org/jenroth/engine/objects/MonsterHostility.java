package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterHostility implements IntEnum {
    HOSTILITY_FRIENDLY(0),
    HOSTILITY_CLOSE(1),
    HOSTILITY_SHORT(2),
    HOSTILITY_MEDIUM(3),
    HOSTILITY_LONG(4);

    public static final MonsterHostility HOSTILITY_FIRST = HOSTILITY_FRIENDLY;
    public static final MonsterHostility HOSTILITY_LAST = HOSTILITY_LONG;

    private final int value;

    MonsterHostility(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterHostility of(int value) {
        return IntEnum.of(MonsterHostility.class, value);
    }
}
