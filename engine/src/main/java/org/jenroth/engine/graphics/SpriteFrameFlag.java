package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

/**
 * @see https://github.com/GrayFace/MMExtension/blob/a2ab9b12705de7576aecf8111168666d6398f830/Scripts/Structs/01%20common%20structs.lua#L2412
 */
public enum SpriteFrameFlag implements IntEnum {
    SPRITE_FRAME_HAS_MORE(1), // Animation continues with more frames.
    SPRITE_FRAME_LIT(2), // Self-lit sprite, not dimmed indoors, not affected by lights.
    SPRITE_FRAME_FIRST(4), // First frame of animation.
    SPRITE_FRAME_IMAGE1(16), // Single image for all 8 octants.
    SPRITE_FRAME_CENTER(32), // Z-center the sprite. If not set, `pos.z` will be at the bottom of the sprite.
    SPRITE_FRAME_FIDGET(64), // Part of a monster fidget sequence. No sprite in MM6, MM7 or MM8 uses it. Fidgets are regular animations that actors play as `ANIM_Bored`.
    SPRITE_FRAME_LOADED(128), // Sprite group has been loaded.
    SPRITE_FRAME_MIRROR_0(256), // Mirror octant 0.
    SPRITE_FRAME_MIRROR_1(512), // Mirror octant 1.
    SPRITE_FRAME_MIRROR_2(1024), // Mirror octant 2.
    SPRITE_FRAME_MIRROR_3(2048), // Mirror octant 3.
    SPRITE_FRAME_MIRROR_4(4096), // Mirror octant 4.
    SPRITE_FRAME_MIRROR_5(8192), // Mirror octant 5.
    SPRITE_FRAME_MIRROR_6(16384), // Mirror octant 6.
    SPRITE_FRAME_MIRROR_7(32768), // Mirror octant 7.
    SPRITE_FRAME_IMAGES3(0x10000), // Only views 0,2,4 exist (mirrored). Defined in MM7 and MM8, but no sprite in either game uses it.
    SPRITE_FRAME_GLOWING(0x20000), // Glow effect. MM7+.
    SPRITE_FRAME_TRANSPARENT(0x40000); // Transparent sprite. MM7+.

    private final int value;

    SpriteFrameFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SpriteFrameFlag of(int value) {
        return IntEnum.of(SpriteFrameFlag.class, value);
    }
}
