package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum Race implements IntEnum {
    RACE_HUMAN(0),
    RACE_ELF(1),
    RACE_GOBLIN(2),
    RACE_DWARF(3);

    public static final Race RACE_FIRST = RACE_HUMAN;
    public static final Race RACE_LAST = RACE_DWARF;

    private final int value;

    Race(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Race of(int value) {
        return IntEnum.of(Race.class, value);
    }
}
