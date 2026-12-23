package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum CharacterClass implements IntEnum {
    CLASS_KNIGHT(0),
    CLASS_CAVALIER(1),
    CLASS_CHAMPION(2),
    CLASS_BLACK_KNIGHT(3),
    CLASS_THIEF(4),
    CLASS_ROGUE(5),
    CLASS_SPY(6),
    CLASS_ASSASSIN(7),
    CLASS_MONK(8),
    CLASS_INITIATE(9),
    CLASS_MASTER(10),
    CLASS_NINJA(11),
    CLASS_PALADIN(12),
    CLASS_CRUSADER(13),
    CLASS_HERO(14),
    CLASS_VILLIAN(15),
    CLASS_ARCHER(16),
    CLASS_WARRIOR_MAGE(17),
    CLASS_MASTER_ARCHER(18),
    CLASS_SNIPER(19),
    CLASS_RANGER(20),
    CLASS_HUNTER(21),
    CLASS_RANGER_LORD(22),
    CLASS_BOUNTY_HUNTER(23),
    CLASS_CLERIC(24),
    CLASS_PRIEST(25),
    CLASS_PRIEST_OF_SUN(26),
    CLASS_PRIEST_OF_MOON(27),
    CLASS_DRUID(28),
    CLASS_GREAT_DRUID(29),
    CLASS_ARCH_DRUID(30),
    CLASS_WARLOCK(31),
    CLASS_SORCERER(32),
    CLASS_WIZARD(33),
    CLASS_ARCHAMGE(34),
    CLASS_LICH(35);

    public static final CharacterClass CLASS_FIRST = CLASS_KNIGHT;
    public static final CharacterClass CLASS_LAST = CLASS_LICH;

    private final int value;

    CharacterClass(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static CharacterClass of(int value) {
        return IntEnum.of(CharacterClass.class, value);
    }
}
