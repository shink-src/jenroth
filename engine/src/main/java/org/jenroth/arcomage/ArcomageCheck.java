package org.jenroth.arcomage;

import org.jenroth.utility.IntEnum;

public enum ArcomageCheck implements IntEnum {
    CHECK_ALWAYS_SECONDARY(0),
    CHECK_ALWAYS_PRIMARY(1),
    CHECK_LESSER_QUARRY(2),
    CHECK_LESSER_MAGIC(3),
    CHECK_LESSER_ZOO(4),
    CHECK_EQUAL_QUARRY(5),
    CHECK_EQUAL_MAGIC(6),
    CHECK_EQUAL_ZOO(7),
    CHECK_GREATER_QUARRY(8),
    CHECK_GREATER_MAGIC(9),
    CHECK_GREATER_ZOO(10),
    CHECK_NO_WALL(11),
    CHECK_HAVE_WALL(12),
    CHECK_ENEMY_HAS_NO_WALL(13),
    CHECK_ENEMY_HAS_WALL(14),
    CHECK_LESSER_WALL(15),
    CHECK_LESSER_TOWER(16),
    CHECK_EQUAL_WALL(17),
    CHECK_EQUAL_TOWER(18),
    CHECK_GREATER_WALL(19),
    CHECK_GREATER_TOWER(20);

    private final int value;

    ArcomageCheck(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
