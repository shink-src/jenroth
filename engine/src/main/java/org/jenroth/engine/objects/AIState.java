package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): #enum need to do some renamings here
public enum AIState implements IntEnum {
    Standing(0),
    Tethered(1),
    AttackingMelee(2),
    AttackingRanged1(3),
    Dying(4),
    Dead(5),
    Pursuing(6),
    Fleeing(7),
    InPain(8),
    Fidgeting(9),
    Interacting(10),
    Removed(11),
    AttackingRanged2(12),
    AttackingRanged3(13),
    Stoned(14),
    Paralyzed(15),
    Rising(16), // A reanimated monster getting up, its death animation played backwards.
    Materializing(17), // A summoned monster appearing, takes 2s.
    AttackingRanged4(18),
    Disabled(19); // TODO(captainurist): what is this? Document properly.

    private final int value;

    AIState(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static AIState of(int value) {
        return IntEnum.of(AIState.class, value);
    }
}
