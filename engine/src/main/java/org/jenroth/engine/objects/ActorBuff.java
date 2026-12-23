package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ActorBuff implements IntEnum {
    ACTOR_BUFF_NONE(0),
    ACTOR_BUFF_CHARM(1),
    ACTOR_BUFF_SUMMONED(2),
    ACTOR_BUFF_SHRINK(3),
    ACTOR_BUFF_AFRAID(4),
    ACTOR_BUFF_STONED(5), // MM6 leftover (Turn to Stone), nothing in MM7 applies it.
    // TODO(captainurist): medusas should stone other actors?
    ACTOR_BUFF_PARALYZED(6),
    ACTOR_BUFF_SLOWED(7),
    ACTOR_BUFF_HALVED_ARMOR(8), // Grandmaster axe hit.
    ACTOR_BUFF_BERSERK(9),
    ACTOR_BUFF_MASS_DISTORTION(10), // Fake debuff, was used in vanilla to animate the momentary shrinkage of a monster
    // when mass distortion is cast. Not used in OE, see Actor::massDistortionTime.
    ACTOR_BUFF_FATE(11),
    ACTOR_BUFF_ENSLAVED(12),
    ACTOR_BUFF_DAY_OF_PROTECTION(13),
    ACTOR_BUFF_HOUR_OF_POWER(14),
    ACTOR_BUFF_SHIELD(15),
    ACTOR_BUFF_STONESKIN(16),
    ACTOR_BUFF_BLESS(17),
    ACTOR_BUFF_HEROISM(18),
    ACTOR_BUFF_HASTE(19),
    ACTOR_BUFF_PAIN_REFLECTION(20),
    ACTOR_BUFF_HAMMERHANDS(21);

    public static final ActorBuff ACTOR_BUFF_FIRST = ACTOR_BUFF_CHARM;
    public static final ActorBuff ACTOR_BUFF_LAST = ACTOR_BUFF_HAMMERHANDS;

    private final int value;

    ActorBuff(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorBuff of(int value) {
        return IntEnum.of(ActorBuff.class, value);
    }
}
