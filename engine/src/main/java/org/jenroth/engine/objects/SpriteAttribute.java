package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Sprite attributes, values taken from MMExtension, see MMExtension code,
 * function `structs.f.MapObject(define)`.
 */
public enum SpriteAttribute implements IntEnum {
    SPRITE_VISIBLE(1),
    SPRITE_TEMPORARY(2),
    SPRITE_HALT_TURN_BASED(4), // turn based mode must wait until this object hits or is removed
    SPRITE_DROPPED_BY_PLAYER(8), // item was dropped by the party, map load does not snap it to the floor
    SPRITE_IGNORE_RANGE(16), // override any range limits of this object
    SPRITE_NO_Z_BUFFER(32), // object should not check zbuffer
    SPRITE_SKIP_A_FRAME(64), // object movement will not update for one frame
    SPRITE_ATTACHED_TO_HEAD(128), // object moves with target, seemingly attached to it's head.
    SPRITE_MISSILE(256), // item field contains the launching weapon
    SPRITE_REMOVED(512); // item was removed

    private final int value;

    SpriteAttribute(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SpriteAttribute of(int value) {
        return IntEnum.of(SpriteAttribute.class, value);
    }
}
