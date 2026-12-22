package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.BillboardFlag.BILLBOARD_GLOWING;
import static org.jenroth.engine.graphics.BillboardFlag.BILLBOARD_LIT;
import static org.jenroth.engine.graphics.BillboardFlag.BILLBOARD_MIRRORED;
import static org.jenroth.engine.graphics.BillboardFlag.BILLBOARD_TRANSPARENT;
import static org.jenroth.engine.graphics.SpriteFrameFlag.SPRITE_FRAME_GLOWING;
import static org.jenroth.engine.graphics.SpriteFrameFlag.SPRITE_FRAME_LIT;
import static org.jenroth.engine.graphics.SpriteFrameFlag.SPRITE_FRAME_TRANSPARENT;

import org.jenroth.utility.Flags;

public final class SpriteEnumFunctions {
    private SpriteEnumFunctions() {
    }

    /**
     * @param octant                        Octant in {@code [0, 7]}.
     * @return                              Mirror flag for octant N: mirrorFlagForOctant(3) returns
     *                                      SPRITE_FRAME_MIRROR_3.
     */
    public static SpriteFrameFlag mirrorFlagForOctant(int octant) {
        assert octant >= 0 && octant <= 7;
        return SpriteFrameFlag.of(0x100 << octant);
    }

    public static Flags<BillboardFlag> billboardFlagsForSprite(Flags<SpriteFrameFlag> flags, int octant) {
        Flags<BillboardFlag> result = Flags.none();
        if (flags.has(SPRITE_FRAME_LIT))
            result = result.with(BILLBOARD_LIT);
        if (flags.has(mirrorFlagForOctant(octant)))
            result = result.with(BILLBOARD_MIRRORED);
        if (flags.has(SPRITE_FRAME_TRANSPARENT))
            result = result.with(BILLBOARD_TRANSPARENT);
        if (flags.has(SPRITE_FRAME_GLOWING))
            result = result.with(BILLBOARD_GLOWING);
        return result;
    }
}
