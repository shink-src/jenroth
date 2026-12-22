package org.jenroth.engine.objects;

import org.jenroth.engine.spells.SpellId;

public final class ActorEnumFunctions {
    private ActorEnumFunctions() {
    }

    public static SpellId spellForActorBuff(ActorBuff buff) {
        return switch (buff) {
            case ACTOR_BUFF_NONE -> SpellId.SPELL_NONE;
            case ACTOR_BUFF_CHARM -> SpellId.SPELL_MIND_CHARM;
            case ACTOR_BUFF_SUMMONED -> SpellId.SPELL_LIGHT_SUMMON_ELEMENTAL;
            case ACTOR_BUFF_SHRINK -> SpellId.SPELL_DARK_SHRINKING_RAY;
            case ACTOR_BUFF_AFRAID -> SpellId.SPELL_MIND_MASS_FEAR;
            case ACTOR_BUFF_STONED -> SpellId.SPELL_LIGHT_PARALYZE;
            case ACTOR_BUFF_PARALYZED -> SpellId.SPELL_LIGHT_PARALYZE;
            case ACTOR_BUFF_SLOWED -> SpellId.SPELL_EARTH_SLOW;
            case ACTOR_BUFF_BERSERK -> SpellId.SPELL_MIND_BERSERK;
            case ACTOR_BUFF_HALVED_ARMOR -> SpellId.SPELL_NONE;
            case ACTOR_BUFF_MASS_DISTORTION -> SpellId.SPELL_EARTH_MASS_DISTORTION;
            case ACTOR_BUFF_FATE -> SpellId.SPELL_SPIRIT_FATE;
            case ACTOR_BUFF_ENSLAVED -> SpellId.SPELL_MIND_ENSLAVE;
            case ACTOR_BUFF_DAY_OF_PROTECTION -> SpellId.SPELL_LIGHT_DAY_OF_PROTECTION;
            case ACTOR_BUFF_HOUR_OF_POWER -> SpellId.SPELL_LIGHT_HOUR_OF_POWER;
            case ACTOR_BUFF_SHIELD -> SpellId.SPELL_AIR_SHIELD;
            case ACTOR_BUFF_STONESKIN -> SpellId.SPELL_EARTH_STONESKIN;
            case ACTOR_BUFF_BLESS -> SpellId.SPELL_SPIRIT_BLESS;
            case ACTOR_BUFF_HEROISM -> SpellId.SPELL_SPIRIT_HEROISM;
            case ACTOR_BUFF_HASTE -> SpellId.SPELL_FIRE_HASTE;
            case ACTOR_BUFF_PAIN_REFLECTION -> SpellId.SPELL_DARK_PAIN_REFLECTION;
            case ACTOR_BUFF_HAMMERHANDS -> SpellId.SPELL_BODY_HAMMERHANDS;
            default -> {
                assert false;
                yield SpellId.SPELL_NONE;
            }
        };
    }
}
