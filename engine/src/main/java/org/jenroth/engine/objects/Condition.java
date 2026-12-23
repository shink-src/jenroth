package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum Condition implements IntEnum {
    CONDITION_CURSED(0),
    CONDITION_WEAK(1),
    CONDITION_SLEEP(2),
    CONDITION_FEAR(3),
    CONDITION_DRUNK(4),
    CONDITION_INSANE(5),
    CONDITION_POISON_WEAK(6),
    CONDITION_DISEASE_WEAK(7),
    CONDITION_POISON_MEDIUM(8),
    CONDITION_DISEASE_MEDIUM(9),
    CONDITION_POISON_SEVERE(10),
    CONDITION_DISEASE_SEVERE(11),
    CONDITION_PARALYZED(12),
    CONDITION_UNCONSCIOUS(13),
    CONDITION_DEAD(14),
    CONDITION_PETRIFIED(15),
    CONDITION_ERADICATED(16),
    CONDITION_ZOMBIE(17),
    CONDITION_GOOD(18);

    public static final Condition CONDITION_FIRST = CONDITION_CURSED;
    public static final Condition CONDITION_LAST = CONDITION_GOOD;

    private final int value;

    Condition(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Condition of(int value) {
        return IntEnum.of(Condition.class, value);
    }
}
