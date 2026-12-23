package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum AutonoteType implements IntEnum {
    AUTONOTE_POTION_RECIPE(0),
    AUTONOTE_STAT_HINT(1),
    AUTONOTE_OBELISK(2),
    AUTONOTE_SEER(3),
    AUTONOTE_MISC(4),
    AUTONOTE_TEACHER(5);

    private final int value;

    AutonoteType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static AutonoteType of(int value) {
        return IntEnum.of(AutonoteType.class, value);
    }
}
