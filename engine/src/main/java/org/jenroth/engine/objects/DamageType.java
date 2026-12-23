package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * @see https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Scripts/Core/ConstAndBits.lua#L666
 */
public enum DamageType implements IntEnum {
    DAMAGE_FIRE(0),
    DAMAGE_AIR(1),
    DAMAGE_WATER(2),
    DAMAGE_EARTH(3),
    DAMAGE_PHYSICAL(4),
    DAMAGE_MAGIC(5), // Only used for Armageddon in MM7, and cannot be resisted.
    DAMAGE_SPIRIT(6),
    DAMAGE_MIND(7),
    DAMAGE_BODY(8),
    DAMAGE_LIGHT(9),
    DAMAGE_DARK(10),
    DAMAGE_ENERGY(12);

    private final int value;

    DamageType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static DamageType of(int value) {
        return IntEnum.of(DamageType.class, value);
    }
}
