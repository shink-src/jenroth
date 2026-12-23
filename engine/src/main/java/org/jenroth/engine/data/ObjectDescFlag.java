package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): rename to ObjectDataFlag/OBJECT_DATA_*. Plain OBJECT_* is taken by ObjectType.
public enum ObjectDescFlag implements IntEnum {
    OBJECT_DESC_NO_SPRITE(1),
    OBJECT_DESC_NO_COLLISION(2),
    OBJECT_DESC_TEMPORARY(4),
    OBJECT_DESC_SFT_LIFETIME(8),
    OBJECT_DESC_UNPICKABLE(16),
    OBJECT_DESC_NO_GRAVITY(32),
    OBJECT_DESC_INTERACTABLE(64),
    OBJECT_DESC_BOUNCE(128),
    OBJECT_DESC_TRAIL_PARTICLE(256),
    OBJECT_DESC_TRAIL_FIRE(512),
    OBJECT_DESC_TRAIL_LINE(1024);

    private final int value;

    ObjectDescFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ObjectDescFlag of(int value) {
        return IntEnum.of(ObjectDescFlag.class, value);
    }
}
