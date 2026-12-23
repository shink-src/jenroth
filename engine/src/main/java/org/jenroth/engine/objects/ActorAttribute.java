package org.jenroth.engine.objects;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum ActorAttribute implements IntEnum {
    ACTOR_UNKNOWN_4(4),
    ACTOR_VISIBLE(8),
    ACTOR_STAND_IN_QUEUE(128),

    // nearest 30 actors to the players are put into this state - where the ai will attack/ flee/ cast spells/ wander
    // out of this state actors will idle on the spot
    ACTOR_FULL_AI_STATE(1024),

    ACTOR_ACTIVE(16384), // actor ai has been activated
    ACTOR_NEARBY(32768), // detected player / monster
    ACTOR_UNKNOW11(0x10000), // aidisabled?
    ACTOR_FLEEING(0x20000),
    ACTOR_LAST_SPELL_MISSED(0x40000),
    ACTOR_AGGRESSOR(0x80000),
    ACTOR_UNKNOW7(0x100000), // alertstatus ?
    ACTOR_ANIMATION(0x200000),
    ACTOR_UNKNOW9(0x400000), // actor has job - never finished feature
    ACTOR_HAS_ITEM(0x800000),
    ACTOR_HOSTILE(0x1000000);

    public static final EnumSerializer<ActorAttribute> SERIALIZER =
            EnumSerializer.builder(ActorAttribute.class, CASE_SENSITIVE)
                .add(ACTOR_FULL_AI_STATE, "Active")
                .add(ACTOR_NEARBY, "ShowOnMap")
                .add(ACTOR_UNKNOW11, "Invisible") // TODO(captainurist): rename to ACTOR_INVISIBLE.
                .add(ACTOR_FLEEING, "NoFlee") // TODO(captainurist): the two names disagree, find out which one is right.
                .add(ACTOR_AGGRESSOR, "Hostile")
                .add(ACTOR_UNKNOW7, "OnAlertMap") // TODO(captainurist): rename to ACTOR_ON_ALERT_MAP.
                .add(ACTOR_HAS_ITEM, "TreasureGenerated")
                .add(ACTOR_HOSTILE, "ShowAsHostile")
                .register();

    private final int value;

    ActorAttribute(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorAttribute of(int value) {
        return IntEnum.of(ActorAttribute.class, value);
    }
}
