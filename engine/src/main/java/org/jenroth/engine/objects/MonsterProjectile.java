package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterProjectile implements IntEnum {
    MONSTER_PROJECTILE_NONE(0),
    MONSTER_PROJECTILE_ARROW(1),
    MONSTER_PROJECTILE_FLAMING_ARROW(2),
    MONSTER_PROJECTILE_FIRE_BOLT(3),
    MONSTER_PROJECTILE_AIR_BOLT(4),
    MONSTER_PROJECTILE_WATER_BOLT(5),
    MONSTER_PROJECTILE_EARTH_BOLT(6),
    MONSTER_PROJECTILE_SPIRIT_BOLT(7),
    MONSTER_PROJECTILE_MIND_BOLT(8),
    MONSTER_PROJECTILE_BODY_BOLT(9),
    MONSTER_PROJECTILE_LIGHT_BOLT(10),
    MONSTER_PROJECTILE_DARK_BOLT(11),
    MONSTER_PROJECTILE_ENERGY_BOLT(13);

    private final int value;

    MonsterProjectile(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterProjectile of(int value) {
        return IntEnum.of(MonsterProjectile.class, value);
    }
}
