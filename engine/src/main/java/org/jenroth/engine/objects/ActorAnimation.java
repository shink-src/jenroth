package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ActorAnimation implements IntEnum {
    ANIM_Standing(0),
    ANIM_Walking(1),
    ANIM_AtkMelee(2),
    ANIM_AtkRanged(3),
    ANIM_GotHit(4),
    ANIM_Dying(5),
    ANIM_Dead(6),
    ANIM_Bored(7);

    public static final ActorAnimation ANIM_First = ANIM_Standing;
    public static final ActorAnimation ANIM_Last = ANIM_Bored;

    private final int value;

    ActorAnimation(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorAnimation of(int value) {
        return IntEnum.of(ActorAnimation.class, value);
    }
}
