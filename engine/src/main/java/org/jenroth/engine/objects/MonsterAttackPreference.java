package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterAttackPreference implements IntEnum {
    ATTACK_PREFERENCE_KNIGHT(1),
    ATTACK_PREFERENCE_PALADIN(2),
    ATTACK_PREFERENCE_ARCHER(4),
    ATTACK_PREFERENCE_DRUID(8),
    ATTACK_PREFERENCE_CLERIC(16),
    ATTACK_PREFERENCE_SORCERER(32),
    ATTACK_PREFERENCE_RANGER(64),
    ATTACK_PREFERENCE_THIEF(128),
    ATTACK_PREFERENCE_MONK(256),

    ATTACK_PREFERENCE_MALE(512),
    ATTACK_PREFERENCE_FEMALE(1024),

    ATTACK_PREFERENCE_HUMAN(2048),
    ATTACK_PREFERENCE_ELF(4096),
    ATTACK_PREFERENCE_DWARF(8192),
    ATTACK_PREFERENCE_GOBLIN(16384);

    private final int value;

    MonsterAttackPreference(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterAttackPreference of(int value) {
        return IntEnum.of(MonsterAttackPreference.class, value);
    }
}
