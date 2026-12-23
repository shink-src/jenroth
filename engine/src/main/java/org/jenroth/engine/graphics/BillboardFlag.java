package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): somehow most flags aren't used. Figure out why.
public enum BillboardFlag implements IntEnum {
    BILLBOARD_LIT(2),
    BILLBOARD_MIRRORED(4), // Mirror horizontally.
    BILLBOARD_TRANSPARENT(64),
    BILLBOARD_GLOWING(128),
    BILLBOARD_STONED(256); // Affected by ACTOR_BUFF_STONED.

    private final int value;

    BillboardFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static BillboardFlag of(int value) {
        return IntEnum.of(BillboardFlag.class, value);
    }
}
