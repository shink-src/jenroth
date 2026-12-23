package org.jenroth.engine.spells;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.PartyBuff.*;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.SoundPlaybackMode.*;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.SpriteId.*;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.spells.SpellFlag.*;
import static org.jenroth.engine.spells.SpellId.*;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import org.jenroth.utility.math.TrigTableLookup;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class Spells {
    public static SpellFxRenderer spell_fx_renderer = EngineIocContainer.resolveSpellFxRenderer();

    public static SpellStats pSpellStats = null;

    /**
     * @offset 0x4E3ACC
     */
    public static final IndexedArray<SpellId, SpriteId> SpellSpriteMapping =
            IndexedArray.<SpellId, SpriteId>builder(Segment.of(SPELL_FIRST_WITH_SPRITE, SPELL_LAST_WITH_SPRITE))
                .put(SPELL_FIRE_TORCH_LIGHT, SPRITE_SPELL_FIRE_TORCH_LIGHT)
                .put(SPELL_FIRE_FIRE_BOLT, SPRITE_SPELL_FIRE_FIRE_BOLT)
                .put(SPELL_FIRE_PROTECTION_FROM_FIRE, SPRITE_SPELL_FIRE_PROTECTION_FROM_FIRE)
                .put(SPELL_FIRE_FIRE_AURA, SPRITE_SPELL_FIRE_FIRE_AURA)
                .put(SPELL_FIRE_HASTE, SPRITE_SPELL_FIRE_HASTE)
                .put(SPELL_FIRE_FIREBALL, SPRITE_SPELL_FIRE_FIREBALL)
                .put(SPELL_FIRE_FIRE_SPIKE, SPRITE_SPELL_FIRE_FIRE_SPIKE)
                .put(SPELL_FIRE_IMMOLATION, SPRITE_SPELL_FIRE_IMMOLATION)
                .put(SPELL_FIRE_METEOR_SHOWER, SPRITE_SPELL_FIRE_METEOR_SHOWER)
                .put(SPELL_FIRE_INFERNO, SPRITE_SPELL_FIRE_INFERNO)
                .put(SPELL_FIRE_INCINERATE, SPRITE_SPELL_FIRE_INCINERATE)

                .put(SPELL_AIR_WIZARD_EYE, SPRITE_SPELL_AIR_WIZARD_EYE)
                .put(SPELL_AIR_FEATHER_FALL, SPRITE_SPELL_AIR_FEATHER_FALL)
                .put(SPELL_AIR_PROTECTION_FROM_AIR, SPRITE_SPELL_AIR_PROTECTION_FROM_AIR)
                .put(SPELL_AIR_SPARKS, SPRITE_SPELL_AIR_SPARKS)
                .put(SPELL_AIR_JUMP, SPRITE_SPELL_AIR_JUMP)
                .put(SPELL_AIR_SHIELD, SPRITE_SPELL_AIR_SHIELD)
                .put(SPELL_AIR_LIGHTNING_BOLT, SPRITE_SPELL_AIR_LIGHTNING_BOLT)
                .put(SPELL_AIR_INVISIBILITY, SPRITE_SPELL_AIR_INVISIBILITY)
                .put(SPELL_AIR_IMPLOSION, SPRITE_SPELL_AIR_IMPLOSION)
                .put(SPELL_AIR_FLY, SPRITE_SPELL_AIR_FLY)
                .put(SPELL_AIR_STARBURST, SPRITE_SPELL_AIR_STARBURST)

                .put(SPELL_WATER_AWAKEN, SPRITE_SPELL_WATER_AWAKEN)
                .put(SPELL_WATER_POISON_SPRAY, SPRITE_SPELL_WATER_POISON_SPRAY)
                .put(SPELL_WATER_PROTECTION_FROM_WATER, SPRITE_SPELL_WATER_PROTECTION_FROM_WATER)
                .put(SPELL_WATER_ICE_BOLT, SPRITE_SPELL_WATER_ICE_BOLT)
                .put(SPELL_WATER_WATER_WALK, SPRITE_SPELL_WATER_WATER_WALK)
                .put(SPELL_WATER_RECHARGE_ITEM, SPRITE_SPELL_WATER_RECHARGE_ITEM)
                .put(SPELL_WATER_ACID_BURST, SPRITE_SPELL_WATER_ACID_BURST)
                .put(SPELL_WATER_ENCHANT_ITEM, SPRITE_SPELL_WATER_ENCHANT_ITEM)
                .put(SPELL_WATER_TOWN_PORTAL, SPRITE_SPELL_WATER_TOWN_PORTAL)
                .put(SPELL_WATER_ICE_BLAST, SPRITE_SPELL_WATER_ICE_BLAST)
                .put(SPELL_WATER_LLOYDS_BEACON, SPRITE_SPELL_WATER_LLOYDS_BEACON)

                .put(SPELL_EARTH_STUN, SPRITE_SPELL_EARTH_STUN)
                .put(SPELL_EARTH_SLOW, SPRITE_SPELL_EARTH_SLOW)
                .put(SPELL_EARTH_PROTECTION_FROM_EARTH, SPRITE_SPELL_EARTH_PROTECTION_FROM_EARTH)
                .put(SPELL_EARTH_DEADLY_SWARM, SPRITE_SPELL_EARTH_DEADLY_SWARM)
                .put(SPELL_EARTH_STONESKIN, SPRITE_SPELL_EARTH_STONESKIN)
                .put(SPELL_EARTH_BLADES, SPRITE_SPELL_EARTH_BLADES)
                .put(SPELL_EARTH_STONE_TO_FLESH, SPRITE_SPELL_EARTH_STONE_TO_FLESH)
                .put(SPELL_EARTH_ROCK_BLAST, SPRITE_SPELL_EARTH_ROCK_BLAST)
                .put(SPELL_EARTH_TELEKINESIS, SPRITE_SPELL_EARTH_TELEKINESIS)
                .put(SPELL_EARTH_DEATH_BLOSSOM, SPRITE_SPELL_EARTH_DEATH_BLOSSOM)
                .put(SPELL_EARTH_MASS_DISTORTION, SPRITE_SPELL_EARTH_MASS_DISTORTION)

                .put(SPELL_SPIRIT_DETECT_LIFE, SPRITE_SPELL_SPIRIT_DETECT_LIFE)
                .put(SPELL_SPIRIT_BLESS, SPRITE_SPELL_SPIRIT_BLESS)
                .put(SPELL_SPIRIT_FATE, SPRITE_SPELL_SPIRIT_FATE)
                .put(SPELL_SPIRIT_TURN_UNDEAD, SPRITE_SPELL_SPIRIT_TURN_UNDEAD)
                .put(SPELL_SPIRIT_REMOVE_CURSE, SPRITE_SPELL_SPIRIT_REMOVE_CURSE)
                .put(SPELL_SPIRIT_PRESERVATION, SPRITE_SPELL_SPIRIT_PRESERVATION)
                .put(SPELL_SPIRIT_HEROISM, SPRITE_SPELL_SPIRIT_HEROISM)
                .put(SPELL_SPIRIT_SPIRIT_LASH, SPRITE_SPELL_SPIRIT_SPIRIT_LASH)
                .put(SPELL_SPIRIT_RAISE_DEAD, SPRITE_SPELL_SPIRIT_RAISE_DEAD)
                .put(SPELL_SPIRIT_SHARED_LIFE, SPRITE_SPELL_SPIRIT_SHARED_LIFE)
                .put(SPELL_SPIRIT_RESSURECTION, SPRITE_SPELL_SPIRIT_RESSURECTION)

                .put(SPELL_MIND_REMOVE_FEAR, SPRITE_SPELL_MIND_REMOVE_FEAR)
                .put(SPELL_MIND_MIND_BLAST, SPRITE_SPELL_MIND_MIND_BLAST)
                .put(SPELL_MIND_PROTECTION_FROM_MIND, SPRITE_SPELL_MIND_PROTECTION_FROM_MIND)
                .put(SPELL_MIND_TELEPATHY, SPRITE_SPELL_MIND_TELEPATHY)
                .put(SPELL_MIND_CHARM, SPRITE_SPELL_MIND_CHARM)
                .put(SPELL_MIND_CURE_PARALYSIS, SPRITE_SPELL_MIND_CURE_PARALYSIS)
                .put(SPELL_MIND_BERSERK, SPRITE_SPELL_MIND_BERSERK)
                .put(SPELL_MIND_MASS_FEAR, SPRITE_SPELL_MIND_MASS_FEAR)
                .put(SPELL_MIND_CURE_INSANITY, SPRITE_SPELL_MIND_CURE_INSANITY)
                .put(SPELL_MIND_PSYCHIC_SHOCK, SPRITE_SPELL_MIND_PSYCHIC_SHOCK)
                .put(SPELL_MIND_ENSLAVE, SPRITE_SPELL_MIND_ENSLAVE)

                .put(SPELL_BODY_CURE_WEAKNESS, SPRITE_SPELL_BODY_CURE_WEAKNESS)
                .put(SPELL_BODY_FIRST_AID, SPRITE_SPELL_BODY_FIRST_AID)
                .put(SPELL_BODY_PROTECTION_FROM_BODY, SPRITE_SPELL_BODY_PROTECTION_FROM_BODY)
                .put(SPELL_BODY_HARM, SPRITE_SPELL_BODY_HARM)
                .put(SPELL_BODY_REGENERATION, SPRITE_SPELL_BODY_REGENERATION)
                .put(SPELL_BODY_CURE_POISON, SPRITE_SPELL_BODY_CURE_POISON)
                .put(SPELL_BODY_HAMMERHANDS, SPRITE_SPELL_BODY_HAMMERHANDS)
                .put(SPELL_BODY_CURE_DISEASE, SPRITE_SPELL_BODY_CURE_DISEASE)
                .put(SPELL_BODY_PROTECTION_FROM_MAGIC, SPRITE_SPELL_BODY_PROTECTION_FROM_MAGIC)
                .put(SPELL_BODY_FLYING_FIST, SPRITE_SPELL_BODY_FLYING_FIST)
                .put(SPELL_BODY_POWER_CURE, SPRITE_SPELL_BODY_POWER_CURE)

                .put(SPELL_LIGHT_LIGHT_BOLT, SPRITE_SPELL_LIGHT_LIGHT_BOLT)
                .put(SPELL_LIGHT_DESTROY_UNDEAD, SPRITE_SPELL_LIGHT_DESTROY_UNDEAD)
                .put(SPELL_LIGHT_DISPEL_MAGIC, SPRITE_SPELL_LIGHT_DISPEL_MAGIC)
                .put(SPELL_LIGHT_PARALYZE, SPRITE_SPELL_LIGHT_PARALYZE)
                .put(SPELL_LIGHT_SUMMON_ELEMENTAL, SPRITE_SPELL_LIGHT_SUMMON_ELEMENTAL)
                .put(SPELL_LIGHT_DAY_OF_THE_GODS, SPRITE_SPELL_LIGHT_DAY_OF_THE_GODS)
                .put(SPELL_LIGHT_PRISMATIC_LIGHT, SPRITE_SPELL_LIGHT_PRISMATIC_LIGHT)
                .put(SPELL_LIGHT_DAY_OF_PROTECTION, SPRITE_SPELL_LIGHT_DAY_OF_PROTECTION)
                .put(SPELL_LIGHT_HOUR_OF_POWER, SPRITE_SPELL_LIGHT_HOUR_OF_POWER)
                .put(SPELL_LIGHT_SUNRAY, SPRITE_SPELL_LIGHT_SUNRAY)
                .put(SPELL_LIGHT_DIVINE_INTERVENTION, SPRITE_SPELL_LIGHT_DIVINE_INTERVENTION)

                .put(SPELL_DARK_REANIMATE, SPRITE_SPELL_DARK_REANIMATE)
                .put(SPELL_DARK_TOXIC_CLOUD, SPRITE_SPELL_DARK_TOXIC_CLOUD)
                .put(SPELL_DARK_VAMPIRIC_WEAPON, SPRITE_SPELL_DARK_VAMPIRIC_WEAPON)
                .put(SPELL_DARK_SHRINKING_RAY, SPRITE_SPELL_DARK_SHRINKING_RAY)
                .put(SPELL_DARK_SHARPMETAL, SPRITE_SPELL_DARK_SHARPMETAL)
                .put(SPELL_DARK_CONTROL_UNDEAD, SPRITE_SPELL_DARK_CONTROL_UNDEAD)
                .put(SPELL_DARK_PAIN_REFLECTION, SPRITE_SPELL_DARK_PAIN_REFLECTION)
                .put(SPELL_DARK_SACRIFICE, SPRITE_SPELL_DARK_SACRIFICE)
                .put(SPELL_DARK_DRAGON_BREATH, SPRITE_SPELL_DARK_DRAGON_BREATH)
                .put(SPELL_DARK_ARMAGEDDON, SPRITE_SPELL_DARK_ARMAGEDDON)
                .put(SPELL_DARK_SOULDRINKER, SPRITE_SPELL_DARK_SOULDRINKER)

                .put(SPELL_BOW_ARROW, SPRITE_PROJECTILE_ARROW)
                // TODO(captainurist): Looks like this is a flaming arrow spell, should map to
                // SPRITE_PROJECTILE_FLAMING_ARROW?
                .put(SPELL_101, SPRITE_PROJECTILE_ARROW)
                .put(SPELL_BLASTER_PROJECTILE, SPRITE_PROJECTILE_BLASTER)
                .build();

    /**
     * Description of spells. Columns are mana per mastery (novice to grandmaster), recovery per mastery, base damage,
     * bonus skill damage and required skill mastery.
     */
    public static final IndexedArray<SpellId, SpellData> pSpellDatas =
            IndexedArray.<SpellId, SpellData>builder(Segment.of(SPELL_FIRST_REGULAR, SPELL_LAST_REGULAR))
        .put(SPELL_FIRE_TORCH_LIGHT,            data( 1,  1,  1,  1,   60,   60,   60,   40,  0,  0, MASTERY_NOVICE))
        .put(SPELL_FIRE_FIRE_BOLT,              data( 2,  2,  2,  2,  110,  110,  100,   90,  0,  3, MASTERY_NOVICE))
        .put(SPELL_FIRE_PROTECTION_FROM_FIRE,   data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_FIRE_FIRE_AURA,              data( 4,  4,  4,  4,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_FIRE_HASTE,                  data( 5,  5,  5,  5,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_FIRE_FIREBALL,               data( 8,  8,  8,  8,  100,  100,   90,   80,  0,  6, MASTERY_EXPERT))
        .put(SPELL_FIRE_FIRE_SPIKE,             data(10, 10, 10, 10,  150,  150,  150,  150,  0,  6, MASTERY_EXPERT))
        .put(SPELL_FIRE_IMMOLATION,             data(15, 15, 15, 15,  120,  120,  120,  120,  0,  6, MASTERY_MASTER))
        .put(SPELL_FIRE_METEOR_SHOWER,          data(20, 20, 20, 20,  100,  100,  100,   90,  0,  8, MASTERY_MASTER))
        .put(SPELL_FIRE_INFERNO,                data(25, 25, 25, 25,  100,  100,  100,   90, 12,  1, MASTERY_MASTER))
        .put(SPELL_FIRE_INCINERATE,             data(30, 30, 30, 30,   90,   90,   90,   90, 15, 15,
                MASTERY_GRANDMASTER))

        .put(SPELL_AIR_WIZARD_EYE,              data( 1,  1,  1,  0,   60,   60,   60,   60,  0,  0, MASTERY_NOVICE))
        .put(SPELL_AIR_FEATHER_FALL,            data( 2,  2,  2,  2,  120,  120,  120,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_AIR_PROTECTION_FROM_AIR,     data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_AIR_SPARKS,                  data( 4,  4,  4,  4,  110,  100,   90,   80,  2,  1, MASTERY_NOVICE))
        .put(SPELL_AIR_JUMP,                    data( 5,  5,  5,  5,   90,   90,   70,   50,  0,  0, MASTERY_EXPERT))
        .put(SPELL_AIR_SHIELD,                  data( 8,  8,  8,  8,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_AIR_LIGHTNING_BOLT,          data(10, 10, 10, 10,  100,  100,   90,   70,  0,  8, MASTERY_EXPERT))
        .put(SPELL_AIR_INVISIBILITY,            data(15, 15, 15, 15,  200,  200,  200,  200,  0,  0, MASTERY_MASTER))
        .put(SPELL_AIR_IMPLOSION,               data(20, 20, 20, 20,  100,  100,  100,   90, 10, 10, MASTERY_MASTER))
        .put(SPELL_AIR_FLY,                     data(25, 25, 25, 25,  250,  250,  250,  250,  0,  0, MASTERY_MASTER))
        .put(SPELL_AIR_STARBURST,               data(30, 30, 30, 30,   90,   90,   90,   90, 20,  1,
                MASTERY_GRANDMASTER))

        .put(SPELL_WATER_AWAKEN,                data( 1,  1,  1,  1,   60,   60,   60,   20,  0,  0, MASTERY_NOVICE))
        .put(SPELL_WATER_POISON_SPRAY,          data( 2,  2,  2,  2,  110,  100,   90,   70,  2,  2, MASTERY_NOVICE))
        .put(SPELL_WATER_PROTECTION_FROM_WATER, data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_WATER_ICE_BOLT,              data( 4,  4,  4,  4,  110,  100,   90,   80,  0,  4, MASTERY_NOVICE))
        .put(SPELL_WATER_WATER_WALK,            data( 5,  5,  5,  5,  150,  150,  150,  150,  0,  0, MASTERY_EXPERT))
        .put(SPELL_WATER_RECHARGE_ITEM,         data( 8,  8,  8,  8,  200,  200,  200,  200,  0,  0, MASTERY_EXPERT))
        .put(SPELL_WATER_ACID_BURST,            data(10, 10, 10, 10,  100,  100,   90,   80,  9,  9, MASTERY_EXPERT))
        .put(SPELL_WATER_ENCHANT_ITEM,          data(15, 15, 15, 15,  140,  140,  140,  140,  0,  0, MASTERY_MASTER))
        .put(SPELL_WATER_TOWN_PORTAL,           data(20, 20, 20, 20,  200,  200,  200,  200,  0,  0, MASTERY_MASTER))
        .put(SPELL_WATER_ICE_BLAST,             data(25, 25, 25, 25,   80,   80,   80,   80, 12,  3, MASTERY_MASTER))
        .put(SPELL_WATER_LLOYDS_BEACON,         data(30, 30, 30, 30,  250,  250,  250,  250,  0,  0,
                MASTERY_GRANDMASTER))

        .put(SPELL_EARTH_STUN,                  data( 1,  1,  1,  1,   80,   80,   80,   80,  0,  0, MASTERY_NOVICE))
        .put(SPELL_EARTH_SLOW,                  data( 2,  2,  2,  2,  100,  100,  100,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_EARTH_PROTECTION_FROM_EARTH, data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_EARTH_DEADLY_SWARM,          data( 4,  4,  4,  4,  110,  100,   90,   80,  5,  3, MASTERY_NOVICE))
        .put(SPELL_EARTH_STONESKIN,             data( 5,  5,  5,  5,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_EARTH_BLADES,                data( 8,  8,  8,  8,  100,  100,   90,   80,  0,  9, MASTERY_EXPERT))
        .put(SPELL_EARTH_STONE_TO_FLESH,        data(10, 10, 10, 10,  140,  140,  140,  140,  0,  0, MASTERY_EXPERT))
        .put(SPELL_EARTH_ROCK_BLAST,            data(15, 15, 15, 15,   90,   90,   90,   80,  0,  8, MASTERY_MASTER))
        .put(SPELL_EARTH_TELEKINESIS,           data(20, 20, 20, 20,  150,  150,  150,  150,  0,  0, MASTERY_MASTER))
        .put(SPELL_EARTH_DEATH_BLOSSOM,         data(25, 25, 25, 25,  100,  100,  100,   90, 20,  1, MASTERY_MASTER))
        .put(SPELL_EARTH_MASS_DISTORTION,       data(30, 30, 30, 30,   90,   90,   90,   90, 25,  2,
                MASTERY_GRANDMASTER))

        .put(SPELL_SPIRIT_DETECT_LIFE,          data( 1,  1,  1,  1,  100,  100,  100,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_SPIRIT_BLESS,                data( 2,  2,  2,  2,  100,  100,  100,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_SPIRIT_FATE,                 data( 3,  3,  3,  3,   90,   90,   90,   90,  0,  0, MASTERY_NOVICE))
        .put(SPELL_SPIRIT_TURN_UNDEAD,          data( 4,  4,  4,  4,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_SPIRIT_REMOVE_CURSE,         data( 5,  5,  5,  5,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_SPIRIT_PRESERVATION,         data( 8,  8,  8,  8,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_SPIRIT_HEROISM,              data(10, 10, 10, 10,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_SPIRIT_SPIRIT_LASH,          data(15, 15, 15, 15,  100,  100,  100,  100, 10,  8, MASTERY_MASTER))
        .put(SPELL_SPIRIT_RAISE_DEAD,           data(20, 20, 20, 20,  240,  240,  240,  240,  0,  0, MASTERY_MASTER))
        .put(SPELL_SPIRIT_SHARED_LIFE,          data(25, 25, 25, 25,  150,  150,  150,  150,  0,  0, MASTERY_MASTER))
        .put(SPELL_SPIRIT_RESSURECTION,         data(30, 30, 30, 30, 1000, 1000, 1000, 1000,  0,  0,
                MASTERY_GRANDMASTER))

        .put(SPELL_MIND_REMOVE_FEAR,            data( 1,  1,  1,  1,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_MIND_MIND_BLAST,             data( 2,  2,  2,  2,  110,  110,  110,  110,  3,  3, MASTERY_NOVICE))
        .put(SPELL_MIND_PROTECTION_FROM_MIND,   data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_MIND_TELEPATHY,              data( 4,  4,  4,  4,  110,  100,   90,   80,  0,  0, MASTERY_NOVICE))
        .put(SPELL_MIND_CHARM,                  data( 5,  5,  5,  5,  100,  100,  100,  100,  0,  0, MASTERY_EXPERT))
        .put(SPELL_MIND_CURE_PARALYSIS,         data( 8,  8,  8,  8,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_MIND_BERSERK,                data(10, 10, 10, 10,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_MIND_MASS_FEAR,              data(15, 15, 15, 15,   80,   80,   80,   80,  0,  0, MASTERY_MASTER))
        .put(SPELL_MIND_CURE_INSANITY,          data(20, 20, 20, 20,  120,  120,  120,  120,  0,  0, MASTERY_MASTER))
        .put(SPELL_MIND_PSYCHIC_SHOCK,          data(25, 25, 25, 25,  110,  110,  110,  100, 12, 12, MASTERY_MASTER))
        .put(SPELL_MIND_ENSLAVE,                data(30, 30, 30, 30,  120,  120,  120,  120,  0,  0,
                MASTERY_GRANDMASTER))

        .put(SPELL_BODY_CURE_WEAKNESS,          data( 1,  1,  1,  1,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_BODY_FIRST_AID,              data( 2,  2,  2,  2,  100,  100,  100,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_BODY_PROTECTION_FROM_BODY,   data( 3,  3,  3,  3,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_BODY_HARM,                   data( 4,  4,  4,  4,  110,  100,   90,   80,  8,  2, MASTERY_NOVICE))
        .put(SPELL_BODY_REGENERATION,           data( 5,  5,  5,  5,  110,  110,  110,  110,  0,  0, MASTERY_EXPERT))
        .put(SPELL_BODY_CURE_POISON,            data( 8,  8,  8,  8,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_BODY_HAMMERHANDS,            data(10, 10, 10, 10,  120,  120,  120,  120,  0,  0, MASTERY_EXPERT))
        .put(SPELL_BODY_CURE_DISEASE,           data(15, 15, 15, 15,  120,  120,  120,  120,  0,  0, MASTERY_MASTER))
        .put(SPELL_BODY_PROTECTION_FROM_MAGIC,  data(20, 20, 20, 20,  120,  120,  120,  120,  0,  0, MASTERY_MASTER))
        .put(SPELL_BODY_FLYING_FIST,            data(25, 25, 25, 25,  110,  110,  110,  100, 30,  5, MASTERY_MASTER))
        .put(SPELL_BODY_POWER_CURE,             data(30, 30, 30, 30,  100,  100,  100,  100,  0,  0,
                MASTERY_GRANDMASTER))

        .put(SPELL_LIGHT_LIGHT_BOLT,            data( 5,  5,  5,  5,  110,  100,   90,   80,  0,  4, MASTERY_NOVICE))
        .put(SPELL_LIGHT_DESTROY_UNDEAD,        data(10, 10, 10, 10,  120,  110,  100,   90, 16, 16, MASTERY_NOVICE))
        .put(SPELL_LIGHT_DISPEL_MAGIC,          data(15, 15, 15, 15,  120,  110,  100,   90,  0,  0, MASTERY_NOVICE))
        .put(SPELL_LIGHT_PARALYZE,              data(20, 20, 20, 20,  160,  140,  120,  100,  0,  0, MASTERY_NOVICE))
        .put(SPELL_LIGHT_SUMMON_ELEMENTAL,      data(25, 25, 25, 25,  140,  140,  140,  140,  0,  0, MASTERY_EXPERT))
        .put(SPELL_LIGHT_DAY_OF_THE_GODS,       data(30, 30, 30, 30,  500,  500,  500,  500,  0,  0, MASTERY_EXPERT))
        .put(SPELL_LIGHT_PRISMATIC_LIGHT,       data(35, 35, 35, 35,  135,  135,  120,  100, 25,  1, MASTERY_EXPERT))
        .put(SPELL_LIGHT_DAY_OF_PROTECTION,     data(40, 40, 40, 40,  500,  500,  500,  500,  0,  0, MASTERY_MASTER))
        .put(SPELL_LIGHT_HOUR_OF_POWER,         data(45, 45, 45, 45,  250,  250,  250,  250,  0,  0, MASTERY_MASTER))
        .put(SPELL_LIGHT_SUNRAY,                data(50, 50, 50, 50,  150,  150,  150,  135, 20, 20, MASTERY_MASTER))
        .put(SPELL_LIGHT_DIVINE_INTERVENTION,   data(55, 55, 55, 55,  300,  300,  300,  300,  0,  0,
                MASTERY_GRANDMASTER))

        .put(SPELL_DARK_REANIMATE,              data(10, 10, 10, 10,  140,  140,  140,  140,  0,  0, MASTERY_NOVICE))
        .put(SPELL_DARK_TOXIC_CLOUD,            data(15, 15, 15, 15,  120,  110,  100,   90, 25, 10, MASTERY_NOVICE))
        .put(SPELL_DARK_VAMPIRIC_WEAPON,        data(20, 20, 20, 20,  120,  100,   90,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_DARK_SHRINKING_RAY,          data(25, 25, 25, 25,  120,  120,  120,  120,  0,  0, MASTERY_NOVICE))
        .put(SPELL_DARK_SHARPMETAL,             data(30, 30, 30, 30,   90,   90,   80,   70,  6,  6, MASTERY_EXPERT))
        .put(SPELL_DARK_CONTROL_UNDEAD,         data(35, 35, 35, 35,  120,  120,  100,   80,  0,  0, MASTERY_EXPERT))
        .put(SPELL_DARK_PAIN_REFLECTION,        data(40, 40, 40, 40,  110,  110,  110,  110,  0,  0, MASTERY_EXPERT))
        .put(SPELL_DARK_SACRIFICE,              data(45, 45, 45, 45,  200,  200,  200,  150,  0,  0, MASTERY_MASTER))
        .put(SPELL_DARK_DRAGON_BREATH,          data(50, 50, 50, 50,  120,  120,  120,  100,  0, 25, MASTERY_MASTER))
        .put(SPELL_DARK_ARMAGEDDON,             data(55, 55, 55, 55,  250,  250,  250,  250, 50,  1, MASTERY_MASTER))
        .put(SPELL_DARK_SOULDRINKER,            data(60, 60, 60, 60,  300,  300,  300,  300, 25,  8,
                MASTERY_GRANDMASTER))
        .build();

    // TODO: use SoundID not uint16_t
    // TODO(captainurist): Originally the array was two elements shorter, last two zeros are my addition. Can we drop
    // elements for non-regular spells?
    public static final IndexedArray<SpellId, Integer> SpellSoundIds =
            IndexedArray.generate(Segment.of(SPELL_FIRST_WITH_SPRITE, SPELL_LAST_WITH_SPRITE), Spells::spellSoundId);

    private static SpellData data(int inNormalMana, int inExpertLevelMana, int inMasterLevelMana,
                                  int inMagisterLevelMana, int inNormalLevelRecovery, int inExpertLevelRecovery,
                                  int inMasterLevelRecovery, int inMagisterLevelRecovery, int inBaseDamage,
                                  int inBonusSkillDamage, Mastery inSkillMastery) {
        return new SpellData(inNormalMana, inExpertLevelMana, inMasterLevelMana, inMagisterLevelMana,
                inNormalLevelRecovery, inExpertLevelRecovery, inMasterLevelRecovery, inMagisterLevelRecovery,
                inBaseDamage, inBonusSkillDamage, Flags.none(), inSkillMastery);
    }

    private static int spellSoundId(SpellId spell) {
        if (SpellEnumFunctions.isRegularSpell(spell)) {
            return 10000 + 1000 * SpellEnumFunctions.magicSchoolForSpell(spell).value()
                    + 10 * SpellEnumFunctions.spellIndexInMagicSchool(spell);
        }
        return spell == SPELL_BOW_ARROW ? 1 : 0;
    }

    /**
     * Processes spells cast from game scripts.
     */
    public static void eventCastSpell(SpellId uSpellID, Mastery skillMastery, int skillLevel, Vec3f from, Vec3f to) {
        // For bug catching
        assert skillMastery.compareTo(MASTERY_NOVICE) >= 0 && skillMastery.compareTo(MASTERY_GRANDMASTER) <= 0;

        Vec3f coord_delta;
        if (to.lengthSqr() > 1.0f) {
            coord_delta = to.minus(from);
        } else {
            coord_delta = pParty.pos.minus(from).plus(new Vec3f(0, 0, pParty.eyeLevel));
        }

        int yaw = 0;
        int pitch = 0;
        float distance_to_target = coord_delta.length();
        if (distance_to_target <= 1.0) {
            distance_to_target = 1;
        } else {
            long ySquared = (long) (coord_delta.y() * coord_delta.y());
            long xSquared = (long) (coord_delta.x() * coord_delta.x());
            int xy_distance = (int) Math.sqrt((double) (xSquared + ySquared));
            yaw = TrigLUT.atan2((int) coord_delta.x(), (int) coord_delta.y());
            pitch = TrigLUT.atan2(xy_distance, (int) coord_delta.z());
        }

        SpriteObject spell_sprites = new SpriteObject();

        switch (uSpellID) {
            case SPELL_FIRE_FIRE_BOLT, SPELL_FIRE_FIREBALL, SPELL_AIR_LIGHTNING_BOLT, SPELL_WATER_ICE_BOLT,
                    SPELL_WATER_ACID_BURST, SPELL_WATER_ICE_BLAST, SPELL_EARTH_BLADES, SPELL_EARTH_ROCK_BLAST,
                    SPELL_WATER_POISON_SPRAY, SPELL_AIR_SPARKS, SPELL_EARTH_DEATH_BLOSSOM -> {
                spell_sprites.spriteId = SpellSpriteMapping.get(uSpellID);
                spell_sprites.containing_item.reset();
                spell_sprites.uSpellID = uSpellID;
                spell_sprites.spell_level = skillLevel;
                spell_sprites.spell_skill = skillMastery;
                spell_sprites.uObjectDescID = pObjectTable.objectIDByItemID(spell_sprites.spriteId);
                spell_sprites.vPosition = from;
                spell_sprites.uAttributes = Flags.of(SpriteAttribute.SPRITE_IGNORE_RANGE);
                spell_sprites.uSectorID = pIndoor.getSector(from);
                spell_sprites.field_60_distance_related_prolly_lod = (byte) (int) distance_to_target;
                spell_sprites.timeSinceCreated = new Duration();
                spell_sprites.spell_caster_pid = new Pid(ObjectType.OBJECT_Sprite, 1000); // 8000 | OBJECT_Sprite
            }
            default -> {}
        }

        Duration spell_length = new Duration();
        int spell_power = 0;
        int launch_angle;
        int launch_speed;
        int spell_num_objects;
        int spell_spray_arc;
        int spell_spray_angles;
        int spriteid = 0;
        PartyBuff buff_id;

        switch (uSpellID) {
            case SPELL_FIRE_FIRE_BOLT, SPELL_FIRE_FIREBALL, SPELL_AIR_LIGHTNING_BOLT, SPELL_WATER_ICE_BOLT,
                    SPELL_WATER_ACID_BURST, SPELL_WATER_ICE_BLAST, SPELL_EARTH_BLADES, SPELL_EARTH_ROCK_BLAST -> {
                spell_sprites.spell_target_pid = new Pid();
                spell_sprites.uFacing = yaw;
                launch_speed = pObjectTable.pObjects.get((short) spell_sprites.uObjectDescID).uSpeed;
                spriteid = spell_sprites.create(yaw, pitch, launch_speed, 0);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID,
                        new Pid(ObjectType.OBJECT_Sprite, spriteid));
            }
            case SPELL_WATER_POISON_SPRAY -> {
                spell_num_objects = (skillMastery.value() * 2) - 1;
                spell_sprites.spell_target_pid = new Pid();
                spell_sprites.uFacing = yaw;
                if (spell_num_objects == 1) {
                    launch_speed = pObjectTable.pObjects.get((short) spell_sprites.uObjectDescID).uSpeed;
                    spriteid = spell_sprites.create(yaw, pitch, launch_speed, 0);
                } else {
                    spell_spray_arc = (60 * TrigTableLookup.uIntegerDoublePi) / 360;
                    spell_spray_angles = spell_spray_arc / (spell_num_objects - 1);
                    for (int i = spell_spray_arc / -2; i <= spell_spray_arc / 2; i += spell_spray_angles) {
                        spell_sprites.uFacing = i + yaw;
                        spriteid = spell_sprites.create(i + yaw, pitch,
                                pObjectTable.pObjects.get(spell_sprites.uObjectDescID).uSpeed, 0);
                    }
                }
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID,
                        new Pid(ObjectType.OBJECT_Sprite, spriteid));
            }
            case SPELL_AIR_SPARKS -> {
                spell_num_objects = (skillMastery.value() * 2) + 1;
                spell_spray_arc = (60 * TrigTableLookup.uIntegerDoublePi) / 360;
                spell_spray_angles = spell_spray_arc / (spell_num_objects - 1);
                spell_sprites.spell_target_pid = Pid.character(0);
                for (int i = spell_spray_arc / -2; i <= spell_spray_arc / 2; i += spell_spray_angles) {
                    spell_sprites.uFacing = i + yaw;
                    spriteid = spell_sprites.create(i + yaw, pitch,
                            pObjectTable.pObjects.get(spell_sprites.uObjectDescID).uSpeed, 0);
                }
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID,
                        new Pid(ObjectType.OBJECT_Sprite, spriteid));
            }
            case SPELL_EARTH_DEATH_BLOSSOM -> {
                if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
                    return;
                spell_sprites.spell_target_pid = Pid.character(0);
                launch_speed = pObjectTable.pObjects.get(spell_sprites.uObjectDescID).uSpeed;
                launch_angle = TrigTableLookup.uIntegerHalfPi / 2;
                spriteid = spell_sprites.create(yaw, launch_angle, launch_speed, 0);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID,
                        new Pid(ObjectType.OBJECT_Sprite, spriteid));
            }
            case SPELL_FIRE_HASTE -> {
                if (skillMastery.compareTo(MASTERY_NOVICE) >= 0) {
                    if (skillMastery.compareTo(MASTERY_EXPERT) <= 0) {
                        spell_length = Duration.fromHours(1).plus(Duration.fromMinutes(skillLevel));
                    } else if (skillMastery == MASTERY_MASTER) {
                        spell_length = Duration.fromHours(1).plus(Duration.fromMinutes(3 * skillLevel));
                    } else if (skillMastery == MASTERY_GRANDMASTER) {
                        spell_length = Duration.fromHours(1).plus(Duration.fromMinutes(4 * skillLevel));
                    }
                }
                for (OeCharacter player : pParty.pCharacters)
                    if (player.isWeak())
                        return;
                pParty.pPartyBuffs.get(PARTY_BUFF_HASTE)
                        .apply(pParty.getPlayingTime().plus(spell_length), skillMastery, 0, 0, -1);
                spell_fx_renderer.setPartyBuffAnim(uSpellID);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE);
            }
            case SPELL_AIR_SHIELD, SPELL_EARTH_STONESKIN, SPELL_SPIRIT_HEROISM -> {
                switch (skillMastery) {
                    case MASTERY_NOVICE, MASTERY_EXPERT ->
                            spell_length = Duration.fromHours(1).plus(Duration.fromMinutes(5 * skillLevel));
                    case MASTERY_MASTER ->
                            spell_length = Duration.fromHours(1).plus(Duration.fromMinutes(15 * skillLevel));
                    case MASTERY_GRANDMASTER -> spell_length = Duration.fromHours(skillLevel + 1);
                    default -> { assert false; }
                }
                if (uSpellID == SPELL_AIR_SHIELD) {
                    spell_power = 0;
                    buff_id = PARTY_BUFF_SHIELD;
                } else if (uSpellID == SPELL_EARTH_STONESKIN) {
                    spell_power = skillLevel + 5;
                    buff_id = PARTY_BUFF_STONE_SKIN;
                } else {
                    assert uSpellID == SPELL_SPIRIT_HEROISM;
                    spell_power = skillLevel + 5;
                    buff_id = PARTY_BUFF_HEROISM;
                }
                spell_fx_renderer.setPartyBuffAnim(uSpellID);
                pParty.pPartyBuffs.get(buff_id)
                        .apply(pParty.getPlayingTime().plus(spell_length), skillMastery, spell_power, 0, -1);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE);
            }
            case SPELL_FIRE_IMMOLATION -> {
                if (skillMastery == MASTERY_GRANDMASTER) {
                    spell_length = Duration.fromMinutes(10 * skillLevel);
                } else {
                    spell_length = Duration.fromMinutes(skillLevel);
                }
                spell_fx_renderer.setPartyBuffAnim(uSpellID);
                pParty.pPartyBuffs.get(PARTY_BUFF_IMMOLATION)
                        .apply(pParty.getPlayingTime().plus(spell_length), skillMastery, skillLevel, 0, -1);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE);
            }
            case SPELL_FIRE_PROTECTION_FROM_FIRE, SPELL_AIR_PROTECTION_FROM_AIR, SPELL_WATER_PROTECTION_FROM_WATER,
                    SPELL_EARTH_PROTECTION_FROM_EARTH, SPELL_MIND_PROTECTION_FROM_MIND,
                    SPELL_BODY_PROTECTION_FROM_BODY -> {
                spell_length = Duration.fromHours(skillLevel);
                spell_power = skillLevel * skillMastery.value();

                if (uSpellID == SPELL_FIRE_PROTECTION_FROM_FIRE) {
                    buff_id = PARTY_BUFF_RESIST_FIRE;
                } else if (uSpellID == SPELL_AIR_PROTECTION_FROM_AIR) {
                    buff_id = PARTY_BUFF_RESIST_AIR;
                } else if (uSpellID == SPELL_WATER_PROTECTION_FROM_WATER) {
                    buff_id = PARTY_BUFF_RESIST_WATER;
                } else if (uSpellID == SPELL_EARTH_PROTECTION_FROM_EARTH) {
                    buff_id = PARTY_BUFF_RESIST_EARTH;
                } else if (uSpellID == SPELL_MIND_PROTECTION_FROM_MIND) {
                    buff_id = PARTY_BUFF_RESIST_MIND;
                } else {
                    assert uSpellID == SPELL_BODY_PROTECTION_FROM_BODY;
                    buff_id = PARTY_BUFF_RESIST_BODY;
                }

                spell_fx_renderer.setPartyBuffAnim(uSpellID);
                pParty.pPartyBuffs.get(buff_id)
                        .apply(pParty.getPlayingTime().plus(spell_length), skillMastery, spell_power, 0, -1);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE);
            }
            case SPELL_LIGHT_DAY_OF_THE_GODS -> {
                // Spell lengths for master and grandmaster were mixed up
                switch (skillMastery) {
                    case MASTERY_EXPERT -> {
                        spell_length = Duration.fromHours(3 * skillLevel);
                        spell_power = 3 * skillLevel + 10;
                    }
                    case MASTERY_MASTER -> {
                        spell_length = Duration.fromHours(4 * skillLevel);
                        spell_power = 5 * skillLevel + 10;
                    }
                    case MASTERY_GRANDMASTER -> {
                        spell_length = Duration.fromHours(5 * skillLevel);
                        spell_power = 4 * skillLevel + 10;
                    }
                    default -> {}
                }
                spell_fx_renderer.setPartyBuffAnim(uSpellID);

                pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS)
                        .apply(pParty.getPlayingTime().plus(spell_length), skillMastery, spell_power, 0, -1);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE);
            }
            default -> {}
        }
    }

    //----- (00427769) --------------------------------------------------------
    public static boolean isSpellQuickCastableOnShiftClick(SpellId uSpellID) {
        return pSpellDatas.get(uSpellID).flags.has(SPELL_SHIFT_CLICK_CASTABLE);
    }

    //----- (0043AFE3) --------------------------------------------------------
    public static int calcSpellDamage(SpellId uSpellID, int spellLevel, Mastery skillMastery, int currentHp) {
        int result;
        int diceSides;

        if (uSpellID == SPELL_FIRE_FIRE_SPIKE) {
            switch (skillMastery) {
                case MASTERY_NOVICE, MASTERY_EXPERT -> diceSides = 6;
                case MASTERY_MASTER -> diceSides = 8;
                case MASTERY_GRANDMASTER -> diceSides = 10;
                default -> {
                    return 0;
                }
            }
            result = grng.randomDice(spellLevel, diceSides);
        } else if (uSpellID == SPELL_EARTH_DEATH_BLOSSOM && skillMastery == MASTERY_GRANDMASTER) {
            result = pSpellDatas.get(uSpellID).baseDamage + spellLevel * 2; // does 2 damage per point of skill at GM
        } else if (uSpellID == SPELL_EARTH_MASS_DISTORTION) {
            result = currentHp * (pSpellDatas.get(SPELL_EARTH_MASS_DISTORTION).baseDamage
                    + pSpellDatas.get(uSpellID).bonusSkillDamage * spellLevel) / 100;
        } else if (uSpellID == SPELL_SPIRIT_SPIRIT_LASH) {
            result = pSpellDatas.get(uSpellID).baseDamage + spellLevel // damage is 2-8 per point of skill
                    + grng.randomDice(spellLevel, pSpellDatas.get(uSpellID).bonusSkillDamage - 1);
        } else {
            result = pSpellDatas.get(uSpellID).baseDamage
                    + grng.randomDice(spellLevel, pSpellDatas.get(uSpellID).bonusSkillDamage);
        }

        return result;
    }

    public static void armageddonProgress() {
        assert uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR
                && pParty.armageddon_timer.compareTo(new Duration()) > 0;

        if (pParty.armageddon_timer.compareTo(Duration.fromTicks(417)) > 0) {
            pParty.armageddon_timer = new Duration();
            return; // TODO(captainurist): wtf? Looks like a quick hack for some bug.
        }

        if (pTurnEngine.pending_actions != 0)
            --pTurnEngine.pending_actions;

        // Was RandomInSegment(-8, 7)
        pParty._viewYaw = TrigTableLookup.uDoublePiMask & (pParty._viewYaw + grng.randomInSegment(-8, 8));
        pParty._viewPitch = Math.clamp(pParty._viewPitch + grng.randomInSegment(-8, 8), -128, 128);
        Duration timeLeft = pParty.armageddon_timer.minus(gameTimer.dt()); // Was animTimer
        pParty.armageddon_timer = timeLeft.compareTo(new Duration()) > 0 ? timeLeft : new Duration();

        // TODO(pskelton): ignore if gameTimer->uTimeElapsed is zero?
        --pParty.armageddonForceCount;
        if (pParty.armageddon_timer.isNonZero())
            return; // Deal damage only when timer gets to 0.

        int outgoingDamage = pParty.armageddonDamage + 50;

        for (Actor actor : pActors) {
            if (!actor.canBeDamaged())
                continue;

            int incomingDamage = actor.calcMagicalDamageToActor(DAMAGE_MAGIC, outgoingDamage);
            if (incomingDamage > 0) {
                actor.hp = (short) (actor.hp - incomingDamage);

                if (actor.hp >= 0) {
                    Actor.aiPain(actor.id, Pid.character(0), 0);
                } else {
                    Actor.die(actor.id);
                    if (actor.monsterInfo.exp != 0)
                        pParty.givePartyExp((int) pMonsterStats.infos.get(actor.monsterInfo.id).exp);
                }
            }
        }

        for (OeCharacter player : pParty.pCharacters)
            if (!player.conditions.hasAny(CONDITION_DEAD, CONDITION_PETRIFIED, CONDITION_ERADICATED))
                player.receiveDamage(outgoingDamage, DAMAGE_MAGIC);
    }

    private Spells() {
    }
}
