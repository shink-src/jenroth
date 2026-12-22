package org.jenroth.engine.objects;

public final class SpriteEnumFunctions {
    private SpriteEnumFunctions() {
    }

    public static SpriteId impactSprite(SpriteId projectile) {
        assert projectile.value() % 5 == 0;
        return SpriteId.of(projectile.value() + 1);
    }

    /**
     * @param sprite                        Sprite id to check.
     * @return                              Whether `sprite` is a sprite for a monster projectile attack. Note that
     *                                      monsters can also attack with spells, and this function only checks for
     *                                      non-spell projectile attacks.
     * @see MonsterEnumFunctions#spriteForMonsterProjectile
     */
    public static boolean isMonsterProjectileSprite(SpriteId sprite) {
        return switch (sprite.value()) {
            case SpriteId.Values.SPRITE_PROJECTILE_ARROW,
                    SpriteId.Values.SPRITE_PROJECTILE_FLAMING_ARROW,
                    SpriteId.Values.SPRITE_PROJECTILE_FIRE_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_AIR_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_WATER_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_EARTH_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_SPIRIT_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_MIND_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_BODY_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_LIGHT_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_DARK_BOLT,
                    SpriteId.Values.SPRITE_PROJECTILE_BLASTER -> true;
            default -> false;
        };
    }
}
