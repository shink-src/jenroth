package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterSpecialAttack implements IntEnum {
    SPECIAL_ATTACK_NONE(0),
    SPECIAL_ATTACK_CURSE(1),
    SPECIAL_ATTACK_WEAK(2),
    SPECIAL_ATTACK_SLEEP(3),
    SPECIAL_ATTACK_DRUNK(4),
    SPECIAL_ATTACK_INSANE(5),
    SPECIAL_ATTACK_POISON_WEAK(6),
    SPECIAL_ATTACK_POISON_MEDIUM(7),
    SPECIAL_ATTACK_POISON_SEVERE(8),
    SPECIAL_ATTACK_DISEASE_WEAK(9),
    SPECIAL_ATTACK_DISEASE_MEDIUM(10),
    SPECIAL_ATTACK_DISEASE_SEVERE(11),
    SPECIAL_ATTACK_PARALYZED(12),
    SPECIAL_ATTACK_UNCONSCIOUS(13),
    SPECIAL_ATTACK_DEAD(14),
    SPECIAL_ATTACK_PETRIFIED(15),
    SPECIAL_ATTACK_ERADICATED(16),
    SPECIAL_ATTACK_BREAK_ANY(17),
    SPECIAL_ATTACK_BREAK_ARMOR(18),
    SPECIAL_ATTACK_BREAK_WEAPON(19),
    SPECIAL_ATTACK_STEAL(20),
    SPECIAL_ATTACK_AGING(21),
    SPECIAL_ATTACK_MANA_DRAIN(22),
    SPECIAL_ATTACK_FEAR(23);

    public static final MonsterSpecialAttack SPECIAL_ATTACK_FIRST = SPECIAL_ATTACK_CURSE;
    public static final MonsterSpecialAttack SPECIAL_ATTACK_LAST = SPECIAL_ATTACK_FEAR;

    private final int value;

    MonsterSpecialAttack(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterSpecialAttack of(int value) {
        return IntEnum.of(MonsterSpecialAttack.class, value);
    }
}
