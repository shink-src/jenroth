package org.jenroth.engine.objects;

import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.CharacterEnumFunctions.spellCountForMastery;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.ItemSlot.*;
import static org.jenroth.engine.objects.ItemType.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.spells.SpellId.*;

import java.util.List;
import java.util.Optional;

import org.jenroth.engine.Localization;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class ItemEnumFunctions {
    private static final IndexedArray<ItemId, SpellId> spellByWand =
            IndexedArray.<ItemId, SpellId>builder(Segment.of(ITEM_FIRST_WAND, ITEM_LAST_WAND))
                    .put(ITEM_WAND_OF_FIRE,                SPELL_FIRE_FIRE_BOLT)
                    .put(ITEM_WAND_OF_SPARKS,              SPELL_AIR_SPARKS)
                    .put(ITEM_WAND_OF_POISON,              SPELL_WATER_POISON_SPRAY)
                    .put(ITEM_WAND_OF_STUNNING,            SPELL_EARTH_STUN)
                    .put(ITEM_WAND_OF_HARM,                SPELL_BODY_HARM)

                    .put(ITEM_FAIRY_WAND_OF_LIGHT,         SPELL_LIGHT_LIGHT_BOLT)
                    .put(ITEM_FAIRY_WAND_OF_ICE,           SPELL_WATER_ICE_BOLT)
                    .put(ITEM_FAIRY_WAND_OF_LASHING,       SPELL_SPIRIT_SPIRIT_LASH)
                    .put(ITEM_FAIRY_WAND_OF_MIND,          SPELL_MIND_MIND_BLAST)
                    .put(ITEM_FAIRY_WAND_OF_SWARMS,        SPELL_EARTH_DEADLY_SWARM)

                    .put(ITEM_ALACORN_WAND_OF_FIREBALLS,   SPELL_FIRE_FIREBALL)
                    .put(ITEM_ALACORN_WAND_OF_ACID,        SPELL_WATER_ACID_BURST)
                    .put(ITEM_ALACORN_WAND_OF_LIGHTNING,   SPELL_AIR_LIGHTNING_BOLT)
                    .put(ITEM_ALACORN_WAND_OF_BLADES,      SPELL_EARTH_BLADES)
                    .put(ITEM_ALACORN_WAND_OF_CHARMS,      SPELL_MIND_CHARM)

                    .put(ITEM_ARCANE_WAND_OF_BLASTING,     SPELL_WATER_ICE_BLAST)
                    .put(ITEM_ARCANE_WAND_OF_THE_FIST,     SPELL_BODY_FLYING_FIST)
                    .put(ITEM_ARCANE_WAND_OF_ROCKS,        SPELL_EARTH_ROCK_BLAST)
                    .put(ITEM_ARCANE_WAND_OF_PARALYZING,   SPELL_LIGHT_PARALYZE)
                    .put(ITEM_ARCANE_WAND_OF_CLOUDS,       SPELL_DARK_TOXIC_CLOUD)

                    .put(ITEM_MYSTIC_WAND_OF_IMPLOSION,    SPELL_AIR_IMPLOSION)
                    .put(ITEM_MYSTIC_WAND_OF_DISTORTION,   SPELL_EARTH_MASS_DISTORTION)
                    .put(ITEM_MYSTIC_WAND_OF_SHRAPMETAL,   SPELL_DARK_SHARPMETAL)
                    .put(ITEM_MYSTIC_WAND_OF_SHRINKING,    SPELL_DARK_SHRINKING_RAY)
                    .put(ITEM_MYSTIC_WAND_OF_INCINERATION, SPELL_FIRE_INCINERATE)
                    .build();

    private static final IndexedArray<ItemId, SpellId> spellByScroll =
            IndexedArray.<ItemId, SpellId>builder(Segment.of(ITEM_FIRST_SPELL_SCROLL, ITEM_LAST_SPELL_SCROLL))
                    .put(ITEM_SCROLL_TORCH_LIGHT,           SPELL_FIRE_TORCH_LIGHT)
                    .put(ITEM_SCROLL_FIRE_BOLT,             SPELL_FIRE_FIRE_BOLT)
                    .put(ITEM_SCROLL_FIRE_RESISTANCE,       SPELL_FIRE_PROTECTION_FROM_FIRE)
                    .put(ITEM_SCROLL_FIRE_AURA,             SPELL_FIRE_FIRE_AURA)
                    .put(ITEM_SCROLL_HASTE,                 SPELL_FIRE_HASTE)
                    .put(ITEM_SCROLL_FIREBALL,              SPELL_FIRE_FIREBALL)
                    .put(ITEM_SCROLL_FIRE_SPIKE,            SPELL_FIRE_FIRE_SPIKE)
                    .put(ITEM_SCROLL_IMMOLATION,            SPELL_FIRE_IMMOLATION)
                    .put(ITEM_SCROLL_METEOR_SHOWER,         SPELL_FIRE_METEOR_SHOWER)
                    .put(ITEM_SCROLL_INFERNO,               SPELL_FIRE_INFERNO)
                    .put(ITEM_SCROLL_INCINERATE,            SPELL_FIRE_INCINERATE)

                    .put(ITEM_SCROLL_WIZARD_EYE,            SPELL_AIR_WIZARD_EYE)
                    .put(ITEM_SCROLL_FEATHER_FALL,          SPELL_AIR_FEATHER_FALL)
                    .put(ITEM_SCROLL_AIR_RESISTANCE,        SPELL_AIR_PROTECTION_FROM_AIR)
                    .put(ITEM_SCROLL_SPARKS,                SPELL_AIR_SPARKS)
                    .put(ITEM_SCROLL_JUMP,                  SPELL_AIR_JUMP)
                    .put(ITEM_SCROLL_SHIELD,                SPELL_AIR_SHIELD)
                    .put(ITEM_SCROLL_LIGHTNING_BOLT,        SPELL_AIR_LIGHTNING_BOLT)
                    .put(ITEM_SCROLL_INVISIBILITY,          SPELL_AIR_INVISIBILITY)
                    .put(ITEM_SCROLL_IMPLOSION,             SPELL_AIR_IMPLOSION)
                    .put(ITEM_SCROLL_FLY,                   SPELL_AIR_FLY)
                    .put(ITEM_SCROLL_STARBURST,             SPELL_AIR_STARBURST)

                    .put(ITEM_SCROLL_AWAKEN,                SPELL_WATER_AWAKEN)
                    .put(ITEM_SCROLL_POISON_SPRAY,          SPELL_WATER_POISON_SPRAY)
                    .put(ITEM_SCROLL_WATER_RESISTANCE,      SPELL_WATER_PROTECTION_FROM_WATER)
                    .put(ITEM_SCROLL_ICE_BOLT,              SPELL_WATER_ICE_BOLT)
                    .put(ITEM_SCROLL_WATER_WALK,            SPELL_WATER_WATER_WALK)
                    .put(ITEM_SCROLL_RECHARGE_ITEM,         SPELL_WATER_RECHARGE_ITEM)
                    .put(ITEM_SCROLL_ACID_BURST,            SPELL_WATER_ACID_BURST)
                    .put(ITEM_SCROLL_ENCHANT_ITEM,          SPELL_WATER_ENCHANT_ITEM)
                    .put(ITEM_SCROLL_TOWN_PORTAL,           SPELL_WATER_TOWN_PORTAL)
                    .put(ITEM_SCROLL_ICE_BLAST,             SPELL_WATER_ICE_BLAST)
                    .put(ITEM_SCROLL_LLOYDS_BEACON,         SPELL_WATER_LLOYDS_BEACON)

                    .put(ITEM_SCROLL_STUN,                  SPELL_EARTH_STUN)
                    .put(ITEM_SCROLL_SLOW,                  SPELL_EARTH_SLOW)
                    .put(ITEM_SCROLL_EARTH_RESISTANCE,      SPELL_EARTH_PROTECTION_FROM_EARTH)
                    .put(ITEM_SCROLL_DEADLY_SWARM,          SPELL_EARTH_DEADLY_SWARM)
                    .put(ITEM_SCROLL_STONE_SKIN,            SPELL_EARTH_STONESKIN)
                    .put(ITEM_SCROLL_BLADES,                SPELL_EARTH_BLADES)
                    .put(ITEM_SCROLL_STONE_TO_FLESH,        SPELL_EARTH_STONE_TO_FLESH)
                    .put(ITEM_SCROLL_ROCK_BLAST,            SPELL_EARTH_ROCK_BLAST)
                    .put(ITEM_SCROLL_TELEKINESIS,           SPELL_EARTH_TELEKINESIS)
                    .put(ITEM_SCROLL_DEATH_BLOSSOM,         SPELL_EARTH_DEATH_BLOSSOM)
                    .put(ITEM_SCROLL_MASS_DISTORTION,       SPELL_EARTH_MASS_DISTORTION)

                    .put(ITEM_SCROLL_DETECT_LIFE,           SPELL_SPIRIT_DETECT_LIFE)
                    .put(ITEM_SCROLL_BLESS,                 SPELL_SPIRIT_BLESS)
                    .put(ITEM_SCROLL_FATE,                  SPELL_SPIRIT_FATE)
                    .put(ITEM_SCROLL_TURN_UNDEAD,           SPELL_SPIRIT_TURN_UNDEAD)
                    .put(ITEM_SCROLL_REMOVE_CURSE,          SPELL_SPIRIT_REMOVE_CURSE)
                    .put(ITEM_SCROLL_PRESERVATION,          SPELL_SPIRIT_PRESERVATION)
                    .put(ITEM_SCROLL_HEROISM,               SPELL_SPIRIT_HEROISM)
                    .put(ITEM_SCROLL_SPIRIT_LASH,           SPELL_SPIRIT_SPIRIT_LASH)
                    .put(ITEM_SCROLL_RAISE_DEAD,            SPELL_SPIRIT_RAISE_DEAD)
                    .put(ITEM_SCROLL_SHARED_LIFE,           SPELL_SPIRIT_SHARED_LIFE)
                    .put(ITEM_SCROLL_RESURRECTION,          SPELL_SPIRIT_RESSURECTION)

                    .put(ITEM_SCROLL_REMOVE_FEAR,           SPELL_MIND_REMOVE_FEAR)
                    .put(ITEM_SCROLL_MIND_BLAST,            SPELL_MIND_MIND_BLAST)
                    .put(ITEM_SCROLL_MIND_RESISTANCE,       SPELL_MIND_PROTECTION_FROM_MIND)
                    .put(ITEM_SCROLL_TELEPATHY,             SPELL_MIND_TELEPATHY)
                    .put(ITEM_SCROLL_CHARM,                 SPELL_MIND_CHARM)
                    .put(ITEM_SCROLL_CURE_PARALYSIS,        SPELL_MIND_CURE_PARALYSIS)
                    .put(ITEM_SCROLL_BERSERK,               SPELL_MIND_BERSERK)
                    .put(ITEM_SCROLL_MASS_FEAR,             SPELL_MIND_MASS_FEAR)
                    .put(ITEM_SCROLL_CURE_INSANITY,         SPELL_MIND_CURE_INSANITY)
                    .put(ITEM_SCROLL_PSYCHIC_SHOCK,         SPELL_MIND_PSYCHIC_SHOCK)
                    .put(ITEM_SCROLL_ENSLAVE,               SPELL_MIND_ENSLAVE)

                    .put(ITEM_SCROLL_CURE_WEAKNESS,         SPELL_BODY_CURE_WEAKNESS)
                    .put(ITEM_SCROLL_HEAL,                  SPELL_BODY_FIRST_AID)
                    .put(ITEM_SCROLL_BODY_RESISTANCE,       SPELL_BODY_PROTECTION_FROM_BODY)
                    .put(ITEM_SCROLL_HARM,                  SPELL_BODY_HARM)
                    .put(ITEM_SCROLL_REGENERATION,          SPELL_BODY_REGENERATION)
                    .put(ITEM_SCROLL_CURE_POISON,           SPELL_BODY_CURE_POISON)
                    .put(ITEM_SCROLL_HAMMERHANDS,           SPELL_BODY_HAMMERHANDS)
                    .put(ITEM_SCROLL_CURE_DISEASE,          SPELL_BODY_CURE_DISEASE)
                    .put(ITEM_SCROLL_PROTECTION_FROM_MAGIC, SPELL_BODY_PROTECTION_FROM_MAGIC)
                    .put(ITEM_SCROLL_FLYING_FIST,           SPELL_BODY_FLYING_FIST)
                    .put(ITEM_SCROLL_POWER_CURE,            SPELL_BODY_POWER_CURE)

                    .put(ITEM_SCROLL_LIGHT_BOLT,            SPELL_LIGHT_LIGHT_BOLT)
                    .put(ITEM_SCROLL_DESTROY_UNDEAD,        SPELL_LIGHT_DESTROY_UNDEAD)
                    .put(ITEM_SCROLL_DISPEL_MAGIC,          SPELL_LIGHT_DISPEL_MAGIC)
                    .put(ITEM_SCROLL_PARALYZE,              SPELL_LIGHT_PARALYZE)
                    .put(ITEM_SCROLL_SUMMON_ELEMENTAL,      SPELL_LIGHT_SUMMON_ELEMENTAL)
                    .put(ITEM_SCROLL_DAY_OF_THE_GODS,       SPELL_LIGHT_DAY_OF_THE_GODS)
                    .put(ITEM_SCROLL_PRISMATIC_LIGHT,       SPELL_LIGHT_PRISMATIC_LIGHT)
                    .put(ITEM_SCROLL_DAY_OF_PROTECTION,     SPELL_LIGHT_DAY_OF_PROTECTION)
                    .put(ITEM_SCROLL_HOUR_OF_POWER,         SPELL_LIGHT_HOUR_OF_POWER)
                    .put(ITEM_SCROLL_SUNRAY,                SPELL_LIGHT_SUNRAY)
                    .put(ITEM_SCROLL_DIVINE_INTERVENTION,   SPELL_LIGHT_DIVINE_INTERVENTION)

                    .put(ITEM_SCROLL_REANIMATE,             SPELL_DARK_REANIMATE)
                    .put(ITEM_SCROLL_TOXIC_CLOUD,           SPELL_DARK_TOXIC_CLOUD)
                    .put(ITEM_SCROLL_VAMPIRIC_WEAPON,       SPELL_DARK_VAMPIRIC_WEAPON)
                    .put(ITEM_SCROLL_SHRINKING_RAY,         SPELL_DARK_SHRINKING_RAY)
                    .put(ITEM_SCROLL_SHRAPMETAL,            SPELL_DARK_SHARPMETAL)
                    .put(ITEM_SCROLL_CONTROL_UNDEAD,        SPELL_DARK_CONTROL_UNDEAD)
                    .put(ITEM_SCROLL_PAIN_REFLECTION,       SPELL_DARK_PAIN_REFLECTION)
                    .put(ITEM_SCROLL_SACRIFICE,             SPELL_DARK_SACRIFICE)
                    .put(ITEM_SCROLL_DRAGON_BREATH,         SPELL_DARK_DRAGON_BREATH)
                    .put(ITEM_SCROLL_ARMAGEDDON,            SPELL_DARK_ARMAGEDDON)
                    .put(ITEM_SCROLL_SOULDRINKER,           SPELL_DARK_SOULDRINKER)
                    .build();

    private static final IndexedArray<ItemId, SpellId> spellBySpellbook =
            IndexedArray.<ItemId, SpellId>builder(Segment.of(ITEM_FIRST_SPELLBOOK, ITEM_LAST_SPELLBOOK))
                    .put(ITEM_SPELLBOOK_TORCH_LIGHT,           SPELL_FIRE_TORCH_LIGHT)
                    .put(ITEM_SPELLBOOK_FIRE_BOLT,             SPELL_FIRE_FIRE_BOLT)
                    .put(ITEM_SPELLBOOK_FIRE_RESISTANCE,       SPELL_FIRE_PROTECTION_FROM_FIRE)
                    .put(ITEM_SPELLBOOK_FIRE_AURA,             SPELL_FIRE_FIRE_AURA)
                    .put(ITEM_SPELLBOOK_HASTE,                 SPELL_FIRE_HASTE)
                    .put(ITEM_SPELLBOOK_FIREBALL,              SPELL_FIRE_FIREBALL)
                    .put(ITEM_SPELLBOOK_FIRE_SPIKE,            SPELL_FIRE_FIRE_SPIKE)
                    .put(ITEM_SPELLBOOK_IMMOLATION,            SPELL_FIRE_IMMOLATION)
                    .put(ITEM_SPELLBOOK_METEOR_SHOWER,         SPELL_FIRE_METEOR_SHOWER)
                    .put(ITEM_SPELLBOOK_INFERNO,               SPELL_FIRE_INFERNO)
                    .put(ITEM_SPELLBOOK_INCINERATE,            SPELL_FIRE_INCINERATE)

                    .put(ITEM_SPELLBOOK_WIZARD_EYE,            SPELL_AIR_WIZARD_EYE)
                    .put(ITEM_SPELLBOOK_FEATHER_FALL,          SPELL_AIR_FEATHER_FALL)
                    .put(ITEM_SPELLBOOK_AIR_RESISTANCE,        SPELL_AIR_PROTECTION_FROM_AIR)
                    .put(ITEM_SPELLBOOK_SPARKS,                SPELL_AIR_SPARKS)
                    .put(ITEM_SPELLBOOK_JUMP,                  SPELL_AIR_JUMP)
                    .put(ITEM_SPELLBOOK_SHIELD,                SPELL_AIR_SHIELD)
                    .put(ITEM_SPELLBOOK_LIGHTNING_BOLT,        SPELL_AIR_LIGHTNING_BOLT)
                    .put(ITEM_SPELLBOOK_INVISIBILITY,          SPELL_AIR_INVISIBILITY)
                    .put(ITEM_SPELLBOOK_IMPLOSION,             SPELL_AIR_IMPLOSION)
                    .put(ITEM_SPELLBOOK_FLY,                   SPELL_AIR_FLY)
                    .put(ITEM_SPELLBOOK_STARBURST,             SPELL_AIR_STARBURST)

                    .put(ITEM_SPELLBOOK_AWAKEN,                SPELL_WATER_AWAKEN)
                    .put(ITEM_SPELLBOOK_POISON_SPRAY,          SPELL_WATER_POISON_SPRAY)
                    .put(ITEM_SPELLBOOK_WATER_RESISTANCE,      SPELL_WATER_PROTECTION_FROM_WATER)
                    .put(ITEM_SPELLBOOK_ICE_BOLT,              SPELL_WATER_ICE_BOLT)
                    .put(ITEM_SPELLBOOK_WATER_WALK,            SPELL_WATER_WATER_WALK)
                    .put(ITEM_SPELLBOOK_RECHARGE_ITEM,         SPELL_WATER_RECHARGE_ITEM)
                    .put(ITEM_SPELLBOOK_ACID_BURST,            SPELL_WATER_ACID_BURST)
                    .put(ITEM_SPELLBOOK_ENCHANT_ITEM,          SPELL_WATER_ENCHANT_ITEM)
                    .put(ITEM_SPELLBOOK_TOWN_PORTAL,           SPELL_WATER_TOWN_PORTAL)
                    .put(ITEM_SPELLBOOK_ICE_BLAST,             SPELL_WATER_ICE_BLAST)
                    .put(ITEM_SPELLBOOK_LLOYDS_BEACON,         SPELL_WATER_LLOYDS_BEACON)

                    .put(ITEM_SPELLBOOK_STUN,                  SPELL_EARTH_STUN)
                    .put(ITEM_SPELLBOOK_SLOW,                  SPELL_EARTH_SLOW)
                    .put(ITEM_SPELLBOOK_EARTH_RESISTANCE,      SPELL_EARTH_PROTECTION_FROM_EARTH)
                    .put(ITEM_SPELLBOOK_DEADLY_SWARM,          SPELL_EARTH_DEADLY_SWARM)
                    .put(ITEM_SPELLBOOK_STONE_SKIN,            SPELL_EARTH_STONESKIN)
                    .put(ITEM_SPELLBOOK_BLADES,                SPELL_EARTH_BLADES)
                    .put(ITEM_SPELLBOOK_STONE_TO_FLESH,        SPELL_EARTH_STONE_TO_FLESH)
                    .put(ITEM_SPELLBOOK_ROCK_BLAST,            SPELL_EARTH_ROCK_BLAST)
                    .put(ITEM_SPELLBOOK_TELEKINESIS,           SPELL_EARTH_TELEKINESIS)
                    .put(ITEM_SPELLBOOK_DEATH_BLOSSOM,         SPELL_EARTH_DEATH_BLOSSOM)
                    .put(ITEM_SPELLBOOK_MASS_DISTORTION,       SPELL_EARTH_MASS_DISTORTION)

                    .put(ITEM_SPELLBOOK_DETECT_LIFE,           SPELL_SPIRIT_DETECT_LIFE)
                    .put(ITEM_SPELLBOOK_BLESS,                 SPELL_SPIRIT_BLESS)
                    .put(ITEM_SPELLBOOK_FATE,                  SPELL_SPIRIT_FATE)
                    .put(ITEM_SPELLBOOK_TURN_UNDEAD,           SPELL_SPIRIT_TURN_UNDEAD)
                    .put(ITEM_SPELLBOOK_REMOVE_CURSE,          SPELL_SPIRIT_REMOVE_CURSE)
                    .put(ITEM_SPELLBOOK_PRESERVATION,          SPELL_SPIRIT_PRESERVATION)
                    .put(ITEM_SPELLBOOK_HEROISM,               SPELL_SPIRIT_HEROISM)
                    .put(ITEM_SPELLBOOK_SPIRIT_LASH,           SPELL_SPIRIT_SPIRIT_LASH)
                    .put(ITEM_SPELLBOOK_RAISE_DEAD,            SPELL_SPIRIT_RAISE_DEAD)
                    .put(ITEM_SPELLBOOK_SHARED_LIFE,           SPELL_SPIRIT_SHARED_LIFE)
                    .put(ITEM_SPELLBOOK_RESURRECTION,          SPELL_SPIRIT_RESSURECTION)

                    .put(ITEM_SPELLBOOK_REMOVE_FEAR,           SPELL_MIND_REMOVE_FEAR)
                    .put(ITEM_SPELLBOOK_MIND_BLAST,            SPELL_MIND_MIND_BLAST)
                    .put(ITEM_SPELLBOOK_MIND_RESISTANCE,       SPELL_MIND_PROTECTION_FROM_MIND)
                    .put(ITEM_SPELLBOOK_TELEPATHY,             SPELL_MIND_TELEPATHY)
                    .put(ITEM_SPELLBOOK_CHARM,                 SPELL_MIND_CHARM)
                    .put(ITEM_SPELLBOOK_CURE_PARALYSIS,        SPELL_MIND_CURE_PARALYSIS)
                    .put(ITEM_SPELLBOOK_BERSERK,               SPELL_MIND_BERSERK)
                    .put(ITEM_SPELLBOOK_MASS_FEAR,             SPELL_MIND_MASS_FEAR)
                    .put(ITEM_SPELLBOOK_CURE_INSANITY,         SPELL_MIND_CURE_INSANITY)
                    .put(ITEM_SPELLBOOK_PSYCHIC_SHOCK,         SPELL_MIND_PSYCHIC_SHOCK)
                    .put(ITEM_SPELLBOOK_ENSLAVE,               SPELL_MIND_ENSLAVE)

                    .put(ITEM_SPELLBOOK_CURE_WEAKNESS,         SPELL_BODY_CURE_WEAKNESS)
                    .put(ITEM_SPELLBOOK_HEAL,                  SPELL_BODY_FIRST_AID)
                    .put(ITEM_SPELLBOOK_BODY_RESISTANCE,       SPELL_BODY_PROTECTION_FROM_BODY)
                    .put(ITEM_SPELLBOOK_HARM,                  SPELL_BODY_HARM)
                    .put(ITEM_SPELLBOOK_REGENERATION,          SPELL_BODY_REGENERATION)
                    .put(ITEM_SPELLBOOK_CURE_POISON,           SPELL_BODY_CURE_POISON)
                    .put(ITEM_SPELLBOOK_HAMMERHANDS,           SPELL_BODY_HAMMERHANDS)
                    .put(ITEM_SPELLBOOK_CURE_DISEASE,          SPELL_BODY_CURE_DISEASE)
                    .put(ITEM_SPELLBOOK_PROTECTION_FROM_MAGIC, SPELL_BODY_PROTECTION_FROM_MAGIC)
                    .put(ITEM_SPELLBOOK_FLYING_FIST,           SPELL_BODY_FLYING_FIST)
                    .put(ITEM_SPELLBOOK_POWER_CURE,            SPELL_BODY_POWER_CURE)

                    .put(ITEM_SPELLBOOK_LIGHT_BOLT,            SPELL_LIGHT_LIGHT_BOLT)
                    .put(ITEM_SPELLBOOK_DESTROY_UNDEAD,        SPELL_LIGHT_DESTROY_UNDEAD)
                    .put(ITEM_SPELLBOOK_DISPEL_MAGIC,          SPELL_LIGHT_DISPEL_MAGIC)
                    .put(ITEM_SPELLBOOK_PARALYZE,              SPELL_LIGHT_PARALYZE)
                    .put(ITEM_SPELLBOOK_SUMMON_ELEMENTAL,      SPELL_LIGHT_SUMMON_ELEMENTAL)
                    .put(ITEM_SPELLBOOK_DAY_OF_THE_GODS,       SPELL_LIGHT_DAY_OF_THE_GODS)
                    .put(ITEM_SPELLBOOK_PRISMATIC_LIGHT,       SPELL_LIGHT_PRISMATIC_LIGHT)
                    .put(ITEM_SPELLBOOK_DAY_OF_PROTECTION,     SPELL_LIGHT_DAY_OF_PROTECTION)
                    .put(ITEM_SPELLBOOK_HOUR_OF_POWER,         SPELL_LIGHT_HOUR_OF_POWER)
                    .put(ITEM_SPELLBOOK_SUNRAY,                SPELL_LIGHT_SUNRAY)
                    .put(ITEM_SPELLBOOK_DIVINE_INTERVENTION,   SPELL_LIGHT_DIVINE_INTERVENTION)

                    .put(ITEM_SPELLBOOK_REANIMATE,             SPELL_DARK_REANIMATE)
                    .put(ITEM_SPELLBOOK_TOXIC_CLOUD,           SPELL_DARK_TOXIC_CLOUD)
                    .put(ITEM_SPELLBOOK_VAMPIRIC_WEAPON,       SPELL_DARK_VAMPIRIC_WEAPON)
                    .put(ITEM_SPELLBOOK_SHRINKING_RAY,         SPELL_DARK_SHRINKING_RAY)
                    .put(ITEM_SPELLBOOK_SHRAPMETAL,            SPELL_DARK_SHARPMETAL)
                    .put(ITEM_SPELLBOOK_CONTROL_UNDEAD,        SPELL_DARK_CONTROL_UNDEAD)
                    .put(ITEM_SPELLBOOK_PAIN_REFLECTION,       SPELL_DARK_PAIN_REFLECTION)
                    .put(ITEM_SPELLBOOK_SACRIFICE,             SPELL_DARK_SACRIFICE)
                    .put(ITEM_SPELLBOOK_DRAGON_BREATH,         SPELL_DARK_DRAGON_BREATH)
                    .put(ITEM_SPELLBOOK_ARMAGEDDON,            SPELL_DARK_ARMAGEDDON)
                    .put(ITEM_SPELLBOOK_SOULDRINKER,           SPELL_DARK_SOULDRINKER)
                    .build();

    private static final List<ItemId> allLevel1Reagents_result = List.of(
            ITEM_REAGENT_WIDOWSWEEP_BERRIES,
            ITEM_REAGENT_PHIRNA_ROOT,
            ITEM_REAGENT_POPPYSNAPS);

    private ItemEnumFunctions() {
    }

    //
    // DamageType
    //

    /**
     * @param damageType                    Damage type to look up.
     * @return                              Resistance that protects a character against this damage type, or an empty
     *                                      {@code Optional} if characters can't resist it.
     */
    // TODO(captainurist): return ATTRIBUTE_NULL instead of Optional once it exists, see Item::standardEnchantment.
    public static Optional<Attribute> resistanceForDamageType(DamageType damageType) {
        return switch (damageType) {
            case DAMAGE_FIRE -> Optional.of(ATTRIBUTE_RESIST_FIRE);
            case DAMAGE_AIR -> Optional.of(ATTRIBUTE_RESIST_AIR);
            case DAMAGE_WATER -> Optional.of(ATTRIBUTE_RESIST_WATER);
            case DAMAGE_EARTH -> Optional.of(ATTRIBUTE_RESIST_EARTH);
            case DAMAGE_SPIRIT -> Optional.of(ATTRIBUTE_RESIST_SPIRIT);
            case DAMAGE_MIND -> Optional.of(ATTRIBUTE_RESIST_MIND);
            case DAMAGE_BODY -> Optional.of(ATTRIBUTE_RESIST_BODY);
            default -> Optional.empty();
        };
    }

    public static String displayNameForDamageType(DamageType damageType, Localization localization) {
        return switch (damageType) {
            case DAMAGE_FIRE -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_FIRE);
            case DAMAGE_AIR -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_AIR);
            case DAMAGE_WATER -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_WATER);
            case DAMAGE_EARTH -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_EARTH);
            case DAMAGE_SPIRIT -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_SPIRIT);
            case DAMAGE_MIND -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_MIND);
            case DAMAGE_BODY -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_BODY);
            case DAMAGE_LIGHT -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_LIGHT);
            case DAMAGE_DARK -> localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_DARK);
            case DAMAGE_PHYSICAL -> localization.str(LstrId.LSTR_PHYSICAL);
            case DAMAGE_MAGIC -> localization.str(LstrId.LSTR_MAGIC);
            case DAMAGE_ENERGY -> localization.str(LstrId.LSTR_ENERGY);
        };
    }

    //
    // ItemTreasureLevel
    //

    public static boolean isRandomTreasureLevel(ItemTreasureLevel level) {
        return level.value() >= ItemTreasureLevel.ITEM_TREASURE_LEVEL_FIRST_RANDOM.value()
                && level.value() <= ItemTreasureLevel.ITEM_TREASURE_LEVEL_LAST_RANDOM.value();
    }

    //
    // ItemId
    //

    /**
     * Checks if item is a regular item - a weapon or equipment that's not a quest item or an artifact.
     *
     * Regular items can be enchanted, unlike other types of items.
     *
     * @param type                          Item type to check.
     * @return                              Whether the provided item is a regular item.
     */
    public static boolean isRegular(ItemId type) {
        return isBetween(type, ITEM_FIRST_REGULAR, ITEM_LAST_REGULAR);
    }

    public static boolean isRecipe(ItemId type) {
        return isBetween(type, ITEM_FIRST_RECIPE, ITEM_LAST_RECIPE);
    }

    public static boolean isWand(ItemId type) {
        return isBetween(type, ITEM_FIRST_WAND, ITEM_LAST_WAND);
    }

    public static boolean isPotion(ItemId type) {
        return isBetween(type, ITEM_FIRST_POTION, ITEM_LAST_POTION);
    }

    public static boolean isReagent(ItemId type) {
        return isBetween(type, ITEM_FIRST_REAGENT, ITEM_LAST_REAGENT);
    }

    public static boolean isEnchantingPotion(ItemId type) {
        return isBetween(type, ITEM_POTION_FLAMING, ITEM_POTION_SWIFT) || type == ITEM_POTION_SLAYING;
    }

    public static boolean isMessageScroll(ItemId type) {
        return isBetween(type, ITEM_FIRST_MESSAGE_SCROLL, ITEM_LAST_MESSAGE_SCROLL);
    }

    public static boolean isArtifact(ItemId type) {
        return isBetween(type, ITEM_FIRST_ARTIFACT, ITEM_LAST_ARTIFACT);
    }

    public static boolean isSpawnableArtifact(ItemId type) {
        return isBetween(type, ITEM_FIRST_SPAWNABLE_ARTIFACT, ITEM_LAST_SPAWNABLE_ARTIFACT);
    }

    public static boolean isGold(ItemId type) {
        return isBetween(type, ITEM_FIRST_GOLD, ITEM_LAST_GOLD);
    }

    public static boolean isRandomItem(ItemId type) {
        return isBetween(type, ITEM_FIRST_RANDOM, ITEM_LAST_RANDOM);
    }

    public static boolean isSpellbook(ItemId item) {
        return isBetween(item, ITEM_FIRST_SPELLBOOK, ITEM_LAST_SPELLBOOK);
    }

    public static boolean isQuestItem(ItemId item) {
        return isBetween(item, ITEM_FIRST_QUEST, ITEM_LAST_QUEST);
    }

    public static boolean isAncientWeapon(ItemId item) {
        return item == ITEM_BLASTER || item == ITEM_BLASTER_RIFLE;
    }

    public static ItemTreasureLevel randomItemTreasureLevel(ItemId type) {
        assert isRandomItem(type);
        return ItemTreasureLevel.of(-type.value());
    }

    public static Segment<ItemId> spellbooksForSchool(MagicSchool school) {
        return spellbooksForSchool(school, Mastery.MASTERY_GRANDMASTER);
    }

    public static Segment<ItemId> spellbooksForSchool(MagicSchool school, Mastery maxMastery) {
        int spellSchoolSequential = school.value();
        int firstSpell = ITEM_FIRST_SPELLBOOK.value();
        int numSpells = spellCountForMastery(maxMastery);
        int firstSpellInSchool = firstSpell + 11 * spellSchoolSequential;
        int lastSpellInSchool = firstSpellInSchool + numSpells - 1;
        return Segment.of(ItemId.of(firstSpellInSchool), ItemId.of(lastSpellInSchool));
    }

    public static Segment<ItemId> allRecipeScrolls() {
        return Segment.of(ITEM_FIRST_RECIPE, ITEM_LAST_RECIPE);
    }

    /**
     * @return                              Range of all items that can be randomly generated as loot. Note that not all
     *                                      of the entries might actually be valid.
     */
    public static Segment<ItemId> allSpawnableItems() {
        return Segment.of(ITEM_FIRST_SPAWNABLE, ITEM_LAST_SPAWNABLE);
    }

    /**
     * @return                              Range of all artifacts and relics that can be randomly generated as loot
     *                                      (e.g. picked up from a dragon corpse). Note that not all artifacts can be
     *                                      generated this way, e.g. Hermes' Sandals can only be picked up from a
     *                                      Mega Dragon's corpse.
     */
    public static Segment<ItemId> allSpawnableArtifacts() {
        return Segment.of(ITEM_FIRST_SPAWNABLE_ARTIFACT, ITEM_LAST_SPAWNABLE_ARTIFACT);
    }

    /**
     * @return                              List of lowest level (power=1) alchemical reagents.
     */
    public static List<ItemId> allLevel1Reagents() {
        return allLevel1Reagents_result;
    }

    public static ItemEnchantment potionEnchantment(ItemId enchantingPotion) {
        assert isEnchantingPotion(enchantingPotion);

        return switch (enchantingPotion) {
            case ITEM_POTION_SLAYING -> ItemEnchantment.ITEM_ENCHANTMENT_DRAGON_SLAYING;
            case ITEM_POTION_FLAMING -> ItemEnchantment.ITEM_ENCHANTMENT_OF_FLAME;
            case ITEM_POTION_FREEZING -> ItemEnchantment.ITEM_ENCHANTMENT_OF_FROST;
            case ITEM_POTION_NOXIOUS -> ItemEnchantment.ITEM_ENCHANTMENT_OF_POISON;
            case ITEM_POTION_SHOCKING -> ItemEnchantment.ITEM_ENCHANTMENT_OF_SPARKS;
            case ITEM_POTION_SWIFT -> ItemEnchantment.ITEM_ENCHANTMENT_SWIFT;
            default -> {
                assert false;
                yield ItemEnchantment.ITEM_ENCHANTMENT_NULL;
            }
        };
    }

    public static SpellId spellForSpellbook(ItemId spellbook) {
        return spellBySpellbook.get(spellbook);
    }

    public static SpellId spellForScroll(ItemId scroll) {
        return spellByScroll.get(scroll);
    }

    public static SpellId spellForWand(ItemId wand) {
        return spellByWand.get(wand);
    }

    public static Attribute statForPureStatPotion(ItemId pureStatPotion) {
        return switch (pureStatPotion) {
            case ITEM_POTION_PURE_LUCK -> ATTRIBUTE_LUCK;
            case ITEM_POTION_PURE_SPEED -> ATTRIBUTE_SPEED;
            case ITEM_POTION_PURE_INTELLECT -> ATTRIBUTE_INTELLIGENCE;
            case ITEM_POTION_PURE_ENDURANCE -> ATTRIBUTE_ENDURANCE;
            case ITEM_POTION_PURE_PERSONALITY -> ATTRIBUTE_PERSONALITY;
            case ITEM_POTION_PURE_ACCURACY -> ATTRIBUTE_ACCURACY;
            case ITEM_POTION_PURE_MIGHT -> ATTRIBUTE_MIGHT;
            default -> {
                assert false;
                yield ATTRIBUTE_LUCK;
            }
        };
    }

    //
    // ItemSlot
    //

    public static Segment<ItemSlot> allRingSlots() {
        return Segment.of(ITEM_SLOT_RING1, ITEM_SLOT_RING6);
    }

    public static ItemSlot ringSlot(int index) {
        assert index >= 0 && index <= 5;
        return ItemSlot.of(ITEM_SLOT_RING1.value() + index);
    }

    public static Segment<ItemSlot> allItemSlots() {
        return Segment.of(ITEM_SLOT_FIRST_VALID, ITEM_SLOT_LAST_VALID);
    }

    //
    // ItemType
    //

    /**
     * @param type                          Type to check.
     * @return                              Whether the provided type represents a `passive` equipment, e.g. shields,
     *                                      armor, rings, amulets, etc.
     */
    public static boolean isPassiveEquipment(ItemType type) {
        return type.value() >= ITEM_TYPE_ARMOUR.value() && type.value() <= ITEM_TYPE_AMULET.value();
    }

    /**
     * @param type                          Type to check.
     * @return                              Whether the provided type represents wearable armor, e.g. any passive
     *                                      equipment except amulets and rings.
     */
    public static boolean isArmor(ItemType type) {
        return type.value() >= ITEM_TYPE_ARMOUR.value() && type.value() <= ITEM_TYPE_BOOTS.value();
    }

    /**
     * @param type                          Type to check.
     * @return                              Whether the provided type represents a weapon. Note that wands are not
     *                                      considered weapons.
     */
    public static boolean isWeapon(ItemType type) {
        return type.value() >= ITEM_TYPE_SINGLE_HANDED.value() && type.value() <= ITEM_TYPE_BOW.value();
    }

    /**
     * @param type                          Type to check.
     * @return                              Item slots where an item of given type might be (but not necessarily can be)
     *                                      equipped.
     */
    public static Segment<ItemSlot> itemSlotsForItemType(ItemType type) {
        return switch (type) {
            case ITEM_TYPE_SINGLE_HANDED -> Segment.of(ITEM_SLOT_OFF_HAND, ITEM_SLOT_MAIN_HAND);
            case ITEM_TYPE_TWO_HANDED -> Segment.of(ITEM_SLOT_MAIN_HAND, ITEM_SLOT_MAIN_HAND);
            case ITEM_TYPE_BOW -> Segment.of(ITEM_SLOT_BOW, ITEM_SLOT_BOW);
            case ITEM_TYPE_ARMOUR -> Segment.of(ITEM_SLOT_ARMOUR, ITEM_SLOT_ARMOUR);
            case ITEM_TYPE_SHIELD -> Segment.of(ITEM_SLOT_OFF_HAND, ITEM_SLOT_OFF_HAND);
            case ITEM_TYPE_HELMET -> Segment.of(ITEM_SLOT_HELMET, ITEM_SLOT_HELMET);
            case ITEM_TYPE_BELT -> Segment.of(ITEM_SLOT_BELT, ITEM_SLOT_BELT);
            case ITEM_TYPE_CLOAK -> Segment.of(ITEM_SLOT_CLOAK, ITEM_SLOT_CLOAK);
            case ITEM_TYPE_GAUNTLETS -> Segment.of(ITEM_SLOT_GAUNTLETS, ITEM_SLOT_GAUNTLETS);
            case ITEM_TYPE_BOOTS -> Segment.of(ITEM_SLOT_BOOTS, ITEM_SLOT_BOOTS);
            case ITEM_TYPE_RING -> allRingSlots();
            case ITEM_TYPE_AMULET -> Segment.of(ITEM_SLOT_AMULET, ITEM_SLOT_AMULET);
            case ITEM_TYPE_WAND -> Segment.of(ITEM_SLOT_MAIN_HAND, ITEM_SLOT_MAIN_HAND);
            case ITEM_TYPE_REAGENT,
                    ITEM_TYPE_POTION,
                    ITEM_TYPE_SPELL_SCROLL,
                    ITEM_TYPE_BOOK,
                    ITEM_TYPE_MESSAGE_SCROLL,
                    ITEM_TYPE_GOLD,
                    ITEM_TYPE_GEM,
                    ITEM_TYPE_MISC -> Segment.empty();
            default -> {
                assert false;
                yield Segment.empty();
            }
        };
    }

    //
    // RandomItemType
    //

    public static Segment<RandomItemType> allSpawnableRandomItemTypes() {
        return Segment.of(RandomItemType.RANDOM_ITEM_FIRST_SPAWNABLE, RandomItemType.RANDOM_ITEM_LAST_SPAWNABLE);
    }

    public record ItemTypeOrSkill(ItemType itemType, Skill skill) {
    }

    public static ItemTypeOrSkill itemTypeOrSkillForRandomItemType(RandomItemType type) {
        return switch (type) {
            case RANDOM_ITEM_ANY -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_INVALID);
            case RANDOM_ITEM_WEAPON -> new ItemTypeOrSkill(ITEM_TYPE_SINGLE_HANDED, SKILL_INVALID);
            case RANDOM_ITEM_ARMOR -> new ItemTypeOrSkill(ITEM_TYPE_ARMOUR, SKILL_INVALID);
            case RANDOM_ITEM_MICS -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_MISC);
            case RANDOM_ITEM_SWORD -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_SWORD);
            case RANDOM_ITEM_DAGGER -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_DAGGER);
            case RANDOM_ITEM_AXE -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_AXE);
            case RANDOM_ITEM_SPEAR -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_SPEAR);
            case RANDOM_ITEM_BOW -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_BOW);
            case RANDOM_ITEM_MACE -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_MACE);
            case RANDOM_ITEM_CLUB -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_CLUB);
            case RANDOM_ITEM_STAFF -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_STAFF);
            case RANDOM_ITEM_LEATHER_ARMOR -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_LEATHER);
            case RANDOM_ITEM_CHAIN_ARMOR -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_CHAIN);
            case RANDOM_ITEM_PLATE_ARMOR -> new ItemTypeOrSkill(ITEM_TYPE_INVALID, SKILL_PLATE);
            case RANDOM_ITEM_SHIELD -> new ItemTypeOrSkill(ITEM_TYPE_SHIELD, SKILL_INVALID);
            case RANDOM_ITEM_HELMET -> new ItemTypeOrSkill(ITEM_TYPE_HELMET, SKILL_INVALID);
            case RANDOM_ITEM_BELT -> new ItemTypeOrSkill(ITEM_TYPE_BELT, SKILL_INVALID);
            case RANDOM_ITEM_CLOAK -> new ItemTypeOrSkill(ITEM_TYPE_CLOAK, SKILL_INVALID);
            case RANDOM_ITEM_GAUNTLETS -> new ItemTypeOrSkill(ITEM_TYPE_GAUNTLETS, SKILL_INVALID);
            case RANDOM_ITEM_BOOTS -> new ItemTypeOrSkill(ITEM_TYPE_BOOTS, SKILL_INVALID);
            case RANDOM_ITEM_RING -> new ItemTypeOrSkill(ITEM_TYPE_RING, SKILL_INVALID);
            case RANDOM_ITEM_AMULET -> new ItemTypeOrSkill(ITEM_TYPE_AMULET, SKILL_INVALID);
            case RANDOM_ITEM_WAND -> new ItemTypeOrSkill(ITEM_TYPE_WAND, SKILL_INVALID);
            case RANDOM_ITEM_SPELL_SCROLL -> new ItemTypeOrSkill(ITEM_TYPE_SPELL_SCROLL, SKILL_INVALID);
            case RANDOM_ITEM_POTION -> new ItemTypeOrSkill(ITEM_TYPE_POTION, SKILL_INVALID);
            case RANDOM_ITEM_REAGENT -> new ItemTypeOrSkill(ITEM_TYPE_REAGENT, SKILL_INVALID);
            case RANDOM_ITEM_GEM -> new ItemTypeOrSkill(ITEM_TYPE_GEM, SKILL_INVALID);
            default -> {
                // TODO(captainurist): Values 1-19 are supposedly mapped to ItemType, but are not used in MM7.
                //                     Figure out if this is an MM6 remnant, if not then just drop.
                assert false;
                yield new ItemTypeOrSkill(ItemType.of(type.value() - 1), SKILL_INVALID);
            }
        };
    }

    private static boolean isBetween(ItemId type, ItemId first, ItemId last) {
        return type.value() >= first.value() && type.value() <= last.value();
    }
}
