package org.jenroth.engine;

import static org.jenroth.core.time.Time.gameStartingTime;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Mm7_data.debug_non_combat_recovery_mul;
import static org.jenroth.engine.Mm7_data.flt_debugrecmod3;
import static org.jenroth.engine.Mm7_data.uDefaultTravelTime_ByFoot;
import static org.jenroth.engine.PartyAlignment.PartyAlignment_Neutral;
import static org.jenroth.engine.PartyBuff.*;
import static org.jenroth.engine.PartyFlag.*;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.LocationFunctions.currentLocationInfo;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.NPC.CheckHiredNPCSpeciality;
import static org.jenroth.engine.objects.NpcProfession.*;
import static org.jenroth.engine.objects.PortraitId.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.gui.GUIWindow.current_character_screen_window;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.jenroth.core.time.CivilTime;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterMovementType;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellEnumFunctions;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCSacrificeStatus;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindow_Rest;
import org.jenroth.gui.ui.RestType;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IndexedBitset;
import org.jenroth.utility.Segment;

public class Party {
    public static Party pParty = null;
    public static ActionQueue pPartyActionQueue = new ActionQueue();

    public int height = 0; // Party height, 192 by default.
    public int eyeLevel = 0; // Party eye level, 160 by default.
    public int radius = 0; // Party radius, 37 by default.
    public int _yawGranularity = 0;
    public int walkSpeed = 0; // Party walk speed, units per real time second.
    public int _yawRotationSpeed = 0; // deg/s
    public int jump_strength = 0; // jump strength, higher value => higher jumps, default 5.
    public Time playing_time = new Time(); // uint64_t uTimePlayed
    public Time last_regenerated = new Time(); // Timestamp when HP/MP regeneration was done last time.
    public PartyTimeStruct PartyTimes = new PartyTimeStruct();
    public Vec3f pos = new Vec3f();
    /**
     * Party speed, negative z => falling, positive z => jumping. Note that only z component is preserved between
     * frames, x and y are fully determined by the keys pressed.
     */
    public Vec3f velocity = new Vec3f();
    public int _viewYaw = 0; // View yaw in polar coordinates, 0 is positive X, 512 (pi/2) is positive Y.
    /** View pitch in polar coordinates, 0 is horizontal, positive is looking up, negative is looking down. */
    public int _viewPitch = 0;
    public int sPartySavedFlightZ = 0; // this saves the Z position when flying without bob mods
    public int floor_face_id = -1; // Face the party is standing on, -1 for none.
    public SoundId currentWalkingSound = SoundId.SOUND_Invalid; // previously was 'walk_sound_timer'
    public Time _6FC_water_lava_timer = new Time();
    public int uFallStartZ = 0;
    public int bFlying = 0;
    public int hirelingScrollPosition = 0;
    public byte cNonHireFollowers = 0; // number of non hireling party guests

    // TODO(captainurist): #time replace with GetCurrentCivilTime().
    public int uCurrentYear = 0;
    public int uCurrentMonth = 0;
    public int uCurrentMonthWeek = 0;
    public int uCurrentDayOfMonth = 0; // unsigned int uDaysPlayed
    public int uCurrentHour = 0;
    public int uCurrentMinute = 0;
    public int uCurrentTimeSecond = 0;

    public int uNumFoodRations = 0;
    public int uNumGold = 0;
    public int uNumGoldInBank = 0;
    public int uNumDeaths = 0;
    public int uNumPrisonTerms = 0;
    public int uNumBountiesCollected = 0;
    public IndexedArray<HouseId, MonsterId> monster_id_for_hunting = IndexedArray.filled(
            Segment.of(HouseId.HOUSE_FIRST_TOWN_HALL, HouseId.HOUSE_LAST_TOWN_HALL, HouseId::of),
            () -> MonsterId.MONSTER_INVALID);
    public IndexedArray<HouseId, Boolean> monster_for_hunting_killed = IndexedArray.filled(
            Segment.of(HouseId.HOUSE_FIRST_TOWN_HALL, HouseId.HOUSE_LAST_TOWN_HALL, HouseId::of), () -> false);
    public int days_played_without_rest = 0;
    public IndexedBitset<QuestBit> _questBits =
            new IndexedBitset<>(Segment.of(QuestBit.QBIT_FIRST, QuestBit.QBIT_LAST, QuestBit::of));
    public IndexedArray<HouseId, Boolean> pArcomageWins = IndexedArray.filled(
            Segment.of(HouseId.HOUSE_FIRST_ARCOMAGE_TAVERN, HouseId.HOUSE_LAST_ARCOMAGE_TAVERN, HouseId::of),
            () -> false);
    public ArenaState arenaState = ArenaState.ARENA_STATE_INITIAL;
    public ArenaLevel arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
    public IndexedArray<ArenaLevel, Integer> uNumArenaWins = IndexedArray.filled(
            Segment.of(ArenaLevel.ARENA_LEVEL_FIRST_VALID, ArenaLevel.ARENA_LEVEL_LAST_VALID), () -> 0);
    public IndexedArray<ItemId, Boolean> isArtifactGenerated = IndexedArray.filled(
            Segment.of(ITEM_FIRST_SPAWNABLE_ARTIFACT, ITEM_LAST_SPAWNABLE_ARTIFACT), () -> false); // 7ba
    public IndexedBitset<Integer> _autonoteBits = new IndexedBitset<>(Segment.of(1, 208));
    public int uNumArcomageWins = 0;
    public int uNumArcomageLoses = 0;
    public boolean bTurnBasedModeOn = false;
    public Flags<PARTY_FLAG_2> uFlags2 = Flags.none();
    public PartyAlignment alignment = PartyAlignment_Neutral;
    public IndexedArray<PartyBuff, SpellBuff> pPartyBuffs =
            IndexedArray.filled(Segment.of(PARTY_BUFF_FIRST, PARTY_BUFF_LAST), SpellBuff::new);
    public OeCharacter[] pCharacters = Stream.generate(OeCharacter::new).limit(4).toArray(OeCharacter[]::new);
    public NPCData[] pHirelings = {new NPCData(), new NPCData()};
    public NPCSacrificeStatus[] pHirelingsSacrifice = {new NPCSacrificeStatus(), new NPCSacrificeStatus()};
    public Item pPickedItem = new Item();
    public Flags<PartyFlag> uFlags = Flags.none();
    public IndexedArray<HouseId, Item[]> standartItemsInShops =
            houseItems(HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP);
    public IndexedArray<HouseId, Item[]> specialItemsInShops =
            houseItems(HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP);
    public IndexedArray<HouseId, Item[]> spellBooksInGuilds =
            houseItems(HouseId.HOUSE_FIRST_MAGIC_GUILD, HouseId.HOUSE_LAST_MAGIC_GUILD);
    public String pHireling1Name = "";
    public String pHireling2Name = "";
    public Duration armageddon_timer = new Duration();
    public int armageddonDamage = 0;
    /**
     * Keeps track of how many impulses have been applied to actors during armeggeddon. Stops actors being yeeted high
     * in the air at high fps.
     */
    public int armageddonForceCount = 0;
    public Duration[] pTurnBasedCharacterRecoveryTimes =
            {new Duration(), new Duration(), new Duration(), new Duration()};
    public IndexedArray<HouseId, Integer> InTheShopFlags = IndexedArray.filled(
            Segment.of(HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP, HouseId::of), () -> 0);
    public int uFine = 0;
    public float TorchLightLastIntensity = 0.0f;

    public Duration _roundingDt = new Duration(); // keeps track of rounding remainder for recovery

    public Duration _delayedReactionTimer = new Duration();
    public SpeechId _delayedReactionSpeech = SpeechId.SPEECH_NONE;
    public int _delayedReactionCharacterId = -1;

    /** Was at offset 0xAE3368 in vanilla, we moved it into Party in OE. */
    public boolean[] playerAlreadyPicked = new boolean[4];

    private int _activeCharacterIndex = -1;

    private static IndexedArray<HouseId, Item[]> houseItems(HouseId first, HouseId last) {
        return IndexedArray.filled(Segment.of(first, last, HouseId::of),
                () -> Stream.generate(Item::new).limit(12).toArray(Item[]::new));
    }

    public Party() {
        zeroState();
        if (engine != null) // Unit tests create parties without an engine.
            zeroFromConfig();
    }

    // inlined
    //----- (mm6c::004858D0) --------------------------------------------------
    public void Zero() {
        zeroFromConfig();
        zeroState();
        takeHoldingItem();
    }

    private void zeroFromConfig() {
        height = engine.config.gameplay.PartyHeight.value();
        eyeLevel = engine.config.gameplay.PartyEyeLevel.value();
        walkSpeed = engine.config.gameplay.PartyWalkSpeed.value();
    }

    /** The part of {@link #Zero} that doesn't depend on the config and the mouse cursor. */
    public void zeroState() {
        radius = 37;
        _yawGranularity = 25;
        _yawRotationSpeed = 90;
        jump_strength = 5;
        playing_time = new Time(0, 0, 0);
        last_regenerated = new Time(0, 0, 0);
        PartyTimes.bountyHuntNextGenTime.fill(new Time());
        Arrays.fill(PartyTimes.CounterEventValues, new Time());
        Arrays.fill(PartyTimes.HistoryEventTimes, new Time());
        PartyTimes.shopNextRefreshTime.fill(new Time());
        PartyTimes.guildNextRefreshTime.fill(new Time());
        PartyTimes.shopBanTimes.fill(new Time());
        Arrays.fill(PartyTimes._s_times, new Time());
        pos = new Vec3f();
        velocity = new Vec3f();
        _viewYaw = 0;
        _viewPitch = 0;
        sPartySavedFlightZ = 0;
        floor_face_id = -1;
        currentWalkingSound = SoundId.SOUND_Invalid;
        _6FC_water_lava_timer = new Time();
        uFallStartZ = 0;
        bFlying = 0;
        hirelingScrollPosition = 0;
        cNonHireFollowers = 0;
        uCurrentYear = 0;
        uCurrentMonth = 0;
        uCurrentMonthWeek = 0;
        uCurrentDayOfMonth = 0;
        uCurrentHour = 0;
        uCurrentMinute = 0;
        uCurrentTimeSecond = 0;
        uNumFoodRations = 0;
        uNumGold = 0;
        uNumGoldInBank = 0;
        uNumDeaths = 0;
        uNumPrisonTerms = 0;
        uNumBountiesCollected = 0;
        monster_id_for_hunting.fill(MonsterId.MONSTER_INVALID);
        monster_for_hunting_killed.fill(false);
        days_played_without_rest = 1;
        _questBits.reset();
        pArcomageWins.fill(false);
        arenaState = ArenaState.ARENA_STATE_INITIAL;
        arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
        uNumArenaWins.fill(0);
        isArtifactGenerated.fill(false);
        _autonoteBits.reset();
        uNumArcomageWins = 0;
        uNumArcomageLoses = 0;
        bTurnBasedModeOn = false;
        uFlags2 = Flags.none();
        alignment = PartyAlignment_Neutral;
        for (SpellBuff buff : pPartyBuffs)
            buff.Reset();
        pPickedItem.Reset();
        uFlags = Flags.none();

        for (Item[] items : standartItemsInShops)
            for (Item item : items)
                item.Reset();

        for (Item[] items : specialItemsInShops)
            for (Item item : items)
                item.Reset();

        for (Item[] items : spellBooksInGuilds)
            for (Item item : items)
                item.Reset();

        pHireling1Name = "";
        pHireling2Name = "";
        armageddon_timer = new Duration();
        armageddonDamage = 0;
        Arrays.fill(pTurnBasedCharacterRecoveryTimes, new Duration());
        InTheShopFlags.fill(0);
        uFine = 0;
        TorchLightLastIntensity = 0.0f;

        _roundingDt = new Duration();

        // Characters
        for (OeCharacter player : pCharacters)
            player.Zero();

        // hirelings
        for (int i = 0; i < pHirelings.length; i++)
            pHirelings[i] = new NPCData();
        for (int i = 0; i < pHirelingsSacrifice.length; i++)
            pHirelingsSacrifice[i] = new NPCSacrificeStatus();

        Arrays.fill(playerAlreadyPicked, false);
    }

    public void resetCharacterEmotions() {
        for (OeCharacter player : pCharacters) {
            Condition condition = player.GetMajorConditionIdx();
            if (condition == CONDITION_GOOD || condition == CONDITION_ZOMBIE) {
                player.portraitTimeLength = Duration.fromTicks(32);
                player.portrait = PORTRAIT_NORMAL;
            } else {
                player.portraitTimeLength = new Duration();
                player.portraitTimePassed = new Duration();
                player.portrait = CharacterEnumFunctions.portraitForCondition(condition);
            }
        }
    }

    //----- (004909F4) --------------------------------------------------------
    public void updateCharactersAndHirelingsEmotions() {
        if (pParty.cNonHireFollowers < 0)
            pParty.CountHirelings();

        for (OeCharacter player : pCharacters) {
            player.portraitTimePassed = player.portraitTimePassed.plus(animTimer.dt());

            Condition condition = player.GetMajorConditionIdx();
            if (condition == CONDITION_GOOD || condition == CONDITION_ZOMBIE) {
                if (player.portrait == PORTRAIT_TALK)
                    player.talkAnimation.update(animTimer.dt());

                if (player.portraitTimePassed.compareTo(player.portraitTimeLength) < 0)
                    continue;

                player.portraitTimePassed = new Duration();
                if (player.portrait != PORTRAIT_NORMAL || vrng.random(5) != 0) {
                    player.portrait = PORTRAIT_NORMAL;
                    player.portraitTimeLength = Duration.randomRealtimeMilliseconds(vrng, 250, 2250);
                } else {
                    int randomVal = vrng.random(100);
                    if (randomVal < 25) {
                        player.portrait = PORTRAIT_BLINK;
                    } else if (randomVal < 31) {
                        player.portrait = PORTRAIT_WINK;
                    } else if (randomVal < 37) {
                        player.portrait = PORTRAIT_MOUTH_OPEN_RANDOM;
                    } else if (randomVal < 43) {
                        player.portrait = PORTRAIT_PURSE_LIPS_RANDOM;
                    } else if (randomVal < 46) {
                        player.portrait = PORTRAIT_LOOK_UP;
                    } else if (randomVal < 52) {
                        player.portrait = PORTRAIT_LOOK_RIGHT;
                    } else if (randomVal < 58) {
                        player.portrait = PORTRAIT_LOOK_LEFT;
                    } else if (randomVal < 64) {
                        player.portrait = PORTRAIT_LOOK_DOWN;
                    } else if (randomVal < 70) {
                        player.portrait = PORTRAIT_54;
                    } else if (randomVal < 76) {
                        player.portrait = PORTRAIT_55;
                    } else if (randomVal < 82) {
                        player.portrait = PORTRAIT_56;
                    } else if (randomVal < 88) {
                        player.portrait = PORTRAIT_57;
                    } else if (randomVal < 94) {
                        player.portrait = PORTRAIT_PURSE_LIPS_1;
                    } else {
                        player.portrait = PORTRAIT_PURSE_LIPS_2;
                    }
                }

                // TODO(captainurist): We overwrite the random timing from the PORTRAIT_NORMAL branch here.
                //                     Doesn't seem intentional!
                Duration timeLength = pPortraitFrameTable.animationDuration(player.portrait);
                if (timeLength.isNonZero())
                    player.portraitTimeLength = timeLength;
            } else if (player.portrait != PORTRAIT_DMGRECVD_MINOR
                    && player.portrait != PORTRAIT_DMGRECVD_MODERATE
                    && player.portrait != PORTRAIT_DMGRECVD_MAJOR
                    || player.portraitTimePassed.compareTo(player.portraitTimeLength) >= 0) {
                player.portraitTimeLength = new Duration();
                player.portraitTimePassed = new Duration();
                player.portrait = CharacterEnumFunctions.portraitForCondition(condition);
            }
        }

        for (int i = 0; i < 2; ++i) {
            if (!pHirelingsSacrifice[i].inProgress)
                continue;

            pHirelingsSacrifice[i].elapsedTime = pHirelingsSacrifice[i].elapsedTime.plus(animTimer.dt());
            if (pHirelingsSacrifice[i].elapsedTime.compareTo(pHirelingsSacrifice[i].endTime) >= 0) {
                pHirelings[i] = new NPCData();
                pHirelingsSacrifice[i] = new NPCSacrificeStatus();
                pParty.hirelingScrollPosition = 0;
                pParty.CountHirelings();
            }
        }
    }

    //----- (00490D02) --------------------------------------------------------
    public void restAndHeal() {
        for (SpellBuff buff : pParty.pPartyBuffs)
            buff.Reset();

        for (int id = 0; id < pCharacters.length; ++id) {
            OeCharacter player = pParty.pCharacters[id];
            for (SpellBuff buff : player.pCharacterBuffs)
                buff.Reset();

            player.resetTempBonuses();
            if (player.conditions.hasAny(CONDITION_DEAD, CONDITION_PETRIFIED, CONDITION_ERADICATED))
                continue;

            player.conditions.reset(CONDITION_UNCONSCIOUS);
            player.conditions.reset(CONDITION_DRUNK);
            player.conditions.reset(CONDITION_FEAR);
            player.conditions.reset(CONDITION_SLEEP);
            player.conditions.reset(CONDITION_WEAK);

            player.timeToRecovery = new Duration();
            player.health = player.GetMaxHealth();
            player.mana = player.GetMaxMana();
            if (player.classType == CLASS_LICH) {
                boolean haveVesselsSoul = false;
                for (InventoryEntry jar : player.inventory.entries(ITEM_QUEST_LICH_JAR_FULL))
                    if (jar.get().lichJarCharacterIndex == id)
                        haveVesselsSoul = true;
                if (!haveVesselsSoul) {
                    player.health = player.GetMaxHealth() / 2;
                    player.mana = player.GetMaxMana() / 2;
                }
            }

            if (player.conditions.has(CONDITION_ZOMBIE)) {
                player.mana = 0;
                player.health /= 2;
            } else if (player.conditions.hasAny(CONDITION_POISON_SEVERE, CONDITION_DISEASE_SEVERE)) {
                player.health /= 4;
                player.mana /= 4;
            } else if (player.conditions.hasAny(CONDITION_POISON_MEDIUM, CONDITION_DISEASE_MEDIUM)) {
                player.health /= 3;
                player.mana /= 3;
            } else if (player.conditions.hasAny(CONDITION_POISON_WEAK, CONDITION_DISEASE_WEAK)) {
                player.health /= 2;
                player.mana /= 2;
            }
            if (player.conditions.has(CONDITION_INSANE))
                player.mana = 0;
            updateCharactersAndHirelingsEmotions();
        }
        pParty.days_played_without_rest = 0;
    }

    //----- (0049135E) --------------------------------------------------------
    public long fame() {
        long total_exp = 0;
        for (OeCharacter player : pCharacters)
            total_exp += player.experience;
        // min wasn't present, but could be incorrect without it
        return Math.min(Long.divideUnsigned(total_exp, 1000) & 0xFFFFFFFFL, 0xFFFFFFFFL);
    }

    //----- (0049137D) --------------------------------------------------------
    public void createDefaultParty() {
        pHireling1Name = "";
        pHireling2Name = "";
        hirelingScrollPosition = 0;
        for (int i = 0; i < pHirelings.length; i++)
            pHirelings[i] = new NPCData();
        for (int i = 0; i < pHirelingsSacrifice.length; i++)
            pHirelingsSacrifice[i] = new NPCSacrificeStatus();

        defaultCharacter(pCharacters[0], LstrId.LSTR_NAME_ZOLTAN, 17, new int[] {30, 5, 5, 13, 13, 14, 7},
                SKILL_LEATHER, SKILL_ARMSMASTER, SKILL_BOW, SKILL_SWORD);
        defaultCharacter(pCharacters[1], LstrId.LSTR_NAME_RODERICK, 3, new int[] {13, 9, 9, 13, 13, 13, 13},
                SKILL_LEATHER, SKILL_STEALING, SKILL_DAGGER, SKILL_TRAP_DISARM);
        defaultCharacter(pCharacters[2], LstrId.LSTR_NAME_SERENA, 14, new int[] {12, 9, 20, 22, 7, 13, 7},
                SKILL_ALCHEMY, SKILL_LEATHER, SKILL_BODY, SKILL_MACE);
        defaultCharacter(pCharacters[3], LstrId.LSTR_NAME_ALEXIS, 10, new int[] {5, 30, 9, 13, 13, 13, 7},
                SKILL_LEATHER, SKILL_AIR, SKILL_FIRE, SKILL_STAFF);

        for (OeCharacter character : pCharacters) {
            if (character.classType == CLASS_KNIGHT)
                character.sResMagicBase = 10;

            character.lastOpenedSpellbookPage = MagicSchool.MAGIC_SCHOOL_FIRE;
            for (MagicSchool page : SpellEnumFunctions.allMagicSchools()) {
                if (character.pActiveSkills.get(CharacterEnumFunctions.skillForMagicSchool(page)).exists()) {
                    character.lastOpenedSpellbookPage = page;
                    break;
                }
            }

            character.portraitTimePassed = new Duration();
            character.health = character.GetMaxHealth();
            character.mana = character.GetMaxMana();
        }
    }

    // Stats are might, intelligence, personality, endurance, accuracy, speed and luck.
    private static void defaultCharacter(OeCharacter character, LstrId name, int face, int[] stats, Skill... skills) {
        character.name = Localization.localization.str(name);
        character.uPrevFace = face;
        character.uCurrentFace = face;
        character.uPrevVoiceID = face;
        character.uVoiceID = face;
        character._stats.set(ATTRIBUTE_MIGHT, stats[0]);
        character._stats.set(ATTRIBUTE_INTELLIGENCE, stats[1]);
        character._stats.set(ATTRIBUTE_PERSONALITY, stats[2]);
        character._stats.set(ATTRIBUTE_ENDURANCE, stats[3]);
        character._stats.set(ATTRIBUTE_ACCURACY, stats[4]);
        character._stats.set(ATTRIBUTE_SPEED, stats[5]);
        character._stats.set(ATTRIBUTE_LUCK, stats[6]);
        for (Skill skill : skills)
            character.pActiveSkills.set(skill, CombinedSkillValue.novice());
    }

    //----- (004917CE) --------------------------------------------------------
    public void Reset() {
        Zero();

        eyeLevel = engine.config.gameplay.PartyEyeLevel.value();
        uNumGold = engine.config.gameplay.NewGameGold.value();
        uNumFoodRations = engine.config.gameplay.NewGameFood.value();

        alignment = PartyAlignment_Neutral;
        GUIWindow.SetUserInterface(alignment);

        playing_time = gameStartingTime;
        last_regenerated = gameStartingTime;
        uCurrentHour = 9;

        bTurnBasedModeOn = false;

        _activeCharacterIndex = 0;

        pCharacters[0].ChangeClass(CLASS_KNIGHT);
        pCharacters[0].uCurrentFace = 17;
        pCharacters[0].uPrevVoiceID = 17;
        pCharacters[0].uVoiceID = 17;
        pCharacters[0].SetInitialStats();
        pCharacters[0].uSex = pCharacters[0].GetSexByVoice();
        pCharacters[0].name = Localization.localization.str(LstrId.LSTR_NAME_ZOLTAN);

        pCharacters[1].ChangeClass(CLASS_THIEF);
        pCharacters[1].uCurrentFace = 3;
        pCharacters[1].uPrevVoiceID = 3;
        pCharacters[1].uVoiceID = 3;
        pCharacters[1].SetInitialStats();
        pCharacters[1].uSex = pCharacters[1].GetSexByVoice();
        pCharacters[1].name = Localization.localization.str(LstrId.LSTR_NAME_RODERICK);

        pCharacters[2].ChangeClass(CLASS_CLERIC);
        pCharacters[2].uCurrentFace = 14;
        pCharacters[2].uPrevVoiceID = 14;
        pCharacters[2].uVoiceID = 14;
        pCharacters[2].SetInitialStats();
        pCharacters[2].uSex = pCharacters[3].GetSexByVoice(); // As in vanilla, the sorcerer's voice.
        pCharacters[2].name = Localization.localization.str(LstrId.LSTR_NAME_SERENA);

        pCharacters[3].ChangeClass(CLASS_SORCERER);
        pCharacters[3].uCurrentFace = 10;
        pCharacters[3].uPrevVoiceID = 10;
        pCharacters[3].uVoiceID = 10;
        pCharacters[3].SetInitialStats();
        pCharacters[3].uSex = pCharacters[3].GetSexByVoice();
        pCharacters[3].name = Localization.localization.str(LstrId.LSTR_NAME_ALEXIS);

        for (OeCharacter player : pCharacters) {
            player.timeToRecovery = new Duration();
            player.conditions.resetAll();

            for (SpellBuff buff : player.pCharacterBuffs)
                buff.Reset();

            player.portrait = PORTRAIT_NORMAL;
            player.portraitTimePassed = new Duration();
            player.portraitTimeLength = Duration.randomRealtimeSeconds(vrng, 1, 3);
        }

        for (SpellBuff buff : pPartyBuffs)
            buff.Reset();

        current_character_screen_window = WindowType.WINDOW_CHARACTER_STATS; // default character ui - stats
        uFlags = Flags.none();
        _autonoteBits.reset();

        _questBits.reset();
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_RED_POTION_ACTIVE);
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_SEASHELL_ACTIVE);
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_LONGBOW_ACTIVE);
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_FLOOR_TILE_ACTIVE);
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_LUTE_ACTIVE);
        _questBits.set(QuestBit.QBIT_EMERALD_ISLAND_HAT_ACTIVE);

        isArtifactGenerated.fill(false);

        PartyTimes.shopBanTimes.fill(new Time());

        pPickedItem.itemId = ITEM_NULL;
    }

    //----- (00491BF9) --------------------------------------------------------
    public void ResetPosMiscAndSpellBuffs() {
        pos = new Vec3f();
        velocity = new Vec3f();
        uFallStartZ = 0;
        _viewYaw = 0;
        _viewPitch = 0;
        radius = 37;
        _yawGranularity = 25;
        walkSpeed = engine.config.gameplay.PartyWalkSpeed.value();
        _yawRotationSpeed = 90;
        jump_strength = 5;
        _6FC_water_lava_timer = new Time();

        for (OeCharacter player : pCharacters)
            for (SpellBuff buff : player.pCharacterBuffs)
                buff.Reset();
        for (SpellBuff buff : pPartyBuffs)
            buff.Reset();
    }

    //----- (00493244) --------------------------------------------------------
    public boolean hasItem(ItemId uItemID) {
        for (OeCharacter player : pCharacters)
            if (player.inventory.find(uItemID).isValid())
                return true;
        return false;
    }

    /**
     * @param item                      Item to hold in mouse.
     * @param offset                    Item's bitmap offset relative to cursor position. Always non-positive.
     */
    //----- (004936E1) --------------------------------------------------------
    public void setHoldingItem(Item item, Vec2i offset) {
        assert offset.x() <= 9 && offset.y() <= 9; // max item size grid offset is 9 see itemOffset in ItemGrid.cpp

        placeHeldItemInInventoryOrDrop();
        pPickedItem.assign(item);
        mouse.SetCursorBitmapFromItemID(pPickedItem.itemId);
        mouse.pickedItemOffset = offset;
    }

    public void setHoldingItem(Item item) {
        setHoldingItem(item, new Vec2i());
    }

    public Item takeHoldingItem() {
        Item result = pPickedItem.copy();

        pPickedItem.Reset();
        mouse.SetCursorImage("MICON1");
        mouse.pickedItemOffset = new Vec2i();
        return result;
    }

    /** Makes the first character that can act the active one. */
    public void setActiveToFirstCanAct() { // added to fix some nzi problems entering shops
        for (int i = 0; i < pCharacters.length; ++i) {
            if (pCharacters[i].CanAct()) {
                _activeCharacterIndex = i;
                return;
            }
        }

        assert false; // should not get here
    }

    /**
     * Picks the active character for the next action. Keeps the current one if it can act and has recovered,
     * otherwise picks the next character that has, or no one if none has.
     */
    //----- (0049370F) --------------------------------------------------------
    public void switchToNextActiveCharacter() {
        // avoid switching away from char that can act
        if (hasActiveCharacter() && pCharacters[_activeCharacterIndex].CanAct()
                && pCharacters[_activeCharacterIndex].timeToRecovery.compareTo(new Duration()) <= 0)
            return;

        if (pParty.bTurnBasedModeOn) {
            // The queue is not re-sorted until the turn ticks, so its head can be a character that just went down.
            if (pTurnEngine.turn_stage != TurnEngineStep.TE_ATTACK
                    || pTurnEngine.pQueue.get(0).uPackedID.type() != ObjectType.OBJECT_Character
                    || !pCharacters[pTurnEngine.pQueue.get(0).uPackedID.id()].CanAct()) {
                _activeCharacterIndex = -1;
            } else {
                _activeCharacterIndex = pTurnEngine.pQueue.get(0).uPackedID.id();
            }
            return;
        }

        if (playerAlreadyPicked[0] && playerAlreadyPicked[1]
                && playerAlreadyPicked[2] && playerAlreadyPicked[3])
            Arrays.fill(playerAlreadyPicked, false);

        for (int i = 0; i < pCharacters.length; i++) {
            if (!pCharacters[i].CanAct()
                    || pCharacters[i].timeToRecovery.compareTo(new Duration()) > 0) {
                playerAlreadyPicked[i] = true;
            } else if (!playerAlreadyPicked[i]) {
                playerAlreadyPicked[i] = true;
                if (i > 0) { // TODO(_) check if this condition really should be here. it is
                    // equal to the original source but still seems kind of weird
                    _activeCharacterIndex = i;
                    return;
                }
                break;
            }
        }

        int selectedChar = -1;
        int highestSpeed = 0;
        for (int i = 0; i < pCharacters.length; i++) {
            if (pCharacters[i].CanAct() && !pCharacters[i].timeToRecovery.isNonZero()) {
                if (selectedChar == -1 || pCharacters[i]._statBonuses.get(ATTRIBUTE_SPEED) > highestSpeed) {
                    highestSpeed = pCharacters[i]._statBonuses.get(ATTRIBUTE_SPEED);
                    selectedChar = i;
                }
            }
        }
        _activeCharacterIndex = selectedChar;
    }

    //----- (00497FC5) --------------------------------------------------------
    public boolean checkPartyPerceptionAgainstCurrentMap() {
        int maxPerception = 0;
        for (OeCharacter player : pCharacters) {
            if (player.CanAct()) {
                int playerPerception = player.GetPerception();
                if (playerPerception > maxPerception)
                    maxPerception = playerPerception;
            }
        }
        return maxPerception >= 2 * MapTable.pMapTable.pInfos.get(engine._currentLoadedMapId).perceptionDifficulty;
    }

    /**
     * @return                          Total number of characters who can act.
     */
    public int canActCount() {
        int result = 0;
        for (OeCharacter character : pCharacters)
            result += character.CanAct() ? 1 : 0;
        return result;
    }

    //----- (0048C6F6) --------------------------------------------------------
    public boolean addItemToParty(Item pItem, boolean isSilent) {
        if (pItemTable.items.get(pItem.itemId).identifyAndRepairDifficulty == 0)
            pItem.SetIdentified();

        if (!pItemTable.items.get(pItem.itemId).iconName.isEmpty()) {
            int playerId = hasActiveCharacter() ? pParty._activeCharacterIndex : 0;
            for (int i = 0; i < pCharacters.length; i++, playerId++) {
                if (playerId >= pCharacters.length)
                    playerId = 0;
                if (pCharacters[playerId].inventory.tryAdd(pItem).isValid()) {
                    pItem.Reset();
                    if (!isSilent) {
                        pAudioPlayer.playUISound(SoundId.SOUND_gold01);
                        pCharacters[playerId].playReaction(SpeechId.SPEECH_FOUND_ITEM);
                    }

                    return true;
                }
            }
        } else {
            MM_WARNING("Invalid picture_name detected ::addItem()");
        }
        return false;
    }

    public boolean addItemToParty(Item pItem) {
        return addItemToParty(pItem, false);
    }

    //----- (0043AD34) --------------------------------------------------------
    public void yell() {
        if (pParty.pPartyBuffs.get(PARTY_BUFF_INVISIBILITY).Active())
            pParty.pPartyBuffs.get(PARTY_BUFF_INVISIBILITY).Reset();

        if (!pParty.bTurnBasedModeOn) {
            for (int i = 0; i < pActors.size(); i++) {
                Actor actor = pActors.get(i);
                if (actor.CanAct()
                        && actor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_LONG
                        && actor.monsterInfo.movementType != MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                    if (actor.pos.minus(pParty.pos).length() < 512)
                        Actor.AI_Flee(i, Pid.character(0), new Duration(), null);
                }
            }
        }
    }

    //----- (0044A56A) --------------------------------------------------------
    public int CountHirelings() { // non hired followers
        cNonHireFollowers = 0;

        for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i) {
            NPCData npc = pNPCStats.pNPCData[i];
            if (npc.Hired() && !npc.name.equals(pHirelings[0].name) && !npc.name.equals(pHirelings[1].name))
                ++cNonHireFollowers;
        }

        return cNonHireFollowers;
    }

    //----- (004269A2) --------------------------------------------------------
    public void GivePartyExp(int pEXPNum) {
        if (pEXPNum > 0) {
            // Count active characters
            int pActivePlayerCount = 0;
            for (OeCharacter player : pCharacters)
                if (player.conditions.hasNone(
                        CONDITION_UNCONSCIOUS, CONDITION_DEAD, CONDITION_PETRIFIED, CONDITION_ERADICATED))
                    pActivePlayerCount++;
            // Split gained xp between active characters
            if (pActivePlayerCount != 0) {
                int perCharXP = pEXPNum / pActivePlayerCount;
                for (OeCharacter player : pCharacters) {
                    if (player.conditions.hasNone(
                            CONDITION_UNCONSCIOUS, CONDITION_DEAD, CONDITION_PETRIFIED, CONDITION_ERADICATED)) {
                        int playermodexp = perCharXP + perCharXP * player.learningPercent() / 100;
                        player.setXP((int) (player.experience + playermodexp));
                    }
                }
            }
        }
    }

    //----- (0047752B) --------------------------------------------------------
    public int GetPartyReputation() {
        LocationInfo ddm_dlv = currentLocationInfo();

        int npcRep = 0;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_PIRATE))
            npcRep += 5;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_BURGLAR))
            npcRep += 5;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_GYPSY))
            npcRep += 5;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_DUPER))
            npcRep += 5;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_FALLEN_WIZARD))
            npcRep += 5;
        return npcRep + ddm_dlv.reputation;
    }

    //----- (00420C05) --------------------------------------------------------
    public void partyFindsGold(int amount, GoldReceivePolicy policy) {
        int hirelingSalaries = 0;
        int goldToGain = amount;

        String status = "";
        if (policy == GoldReceivePolicy.GOLD_RECEIVE_NOSHARE_SILENT) {
            // No status message.
        } else if (policy == GoldReceivePolicy.GOLD_RECEIVE_NOSHARE_MSG) {
            status = Localization.localization.format(LstrId.LSTR_YOU_FOUND_LU_GOLD, amount);
        } else {
            FlatHirelings buf = new FlatHirelings();
            buf.Prepare();

            for (int i = 0; i < buf.Size(); i++) {
                NpcProfession prof = buf.Get(i).profession;
                if (prof != NPC_PROFESSION_NONE)
                    hirelingSalaries += pNPCStats.pProfessions.get(prof).uHirePrice;
            }
            if (CheckHiredNPCSpeciality(NPC_PROFESSION_FACTOR))
                goldToGain += 10 * goldToGain / 100;
            if (CheckHiredNPCSpeciality(NPC_PROFESSION_BANKER))
                goldToGain += 20 * goldToGain / 100;
            if (CheckHiredNPCSpeciality(NPC_PROFESSION_PIRATE))
                goldToGain += 10 * goldToGain / 100;
            if (hirelingSalaries != 0) {
                hirelingSalaries = goldToGain * hirelingSalaries / 100 / 100;
                if (hirelingSalaries < 1)
                    hirelingSalaries = 1;
                status = Localization.localization.format(
                        LstrId.LSTR_YOU_FOUND_LU_GOLD_FOLLOWERS_TAKE_LU, goldToGain, hirelingSalaries);
            } else {
                status = Localization.localization.format(LstrId.LSTR_YOU_FOUND_LU_GOLD, amount);
            }
        }
        AddGold(goldToGain - hirelingSalaries);
        if (!status.isEmpty())
            engine._statusBar.setEvent(status);
    }

    public void placeHeldItemInInventoryOrDrop() {
        // no picked item
        if (pPickedItem.itemId == ITEM_NULL)
            return;

        if (addItemToParty(pPickedItem, true)) {
            pParty.takeHoldingItem();
        } else {
            dropHeldItem();
        }
    }

    public void dropHeldItem() {
        if (pPickedItem.itemId == ITEM_NULL)
            return;

        SpriteObject sprite = new SpriteObject();
        sprite.spriteId = pItemTable.items.get(pPickedItem.itemId).spriteId;
        sprite.uObjectDescID = pObjectTable.ObjectIDByItemID(sprite.spriteId);
        sprite.spell_caster_pid = new Pid(ObjectType.OBJECT_Character, 0);
        sprite.vPosition = pos.plus(new Vec3f(0, 0, eyeLevel));
        sprite.uFacing = 0;
        sprite.uAttributes = Flags.of(SpriteAttribute.SPRITE_DROPPED_BY_PLAYER);
        sprite.uSectorID = pBLVRenderParams.uPartyEyeSectorID;
        sprite.timeSinceCreated = new Duration();
        sprite.containing_item = pPickedItem.copy();
        sprite.Create(_viewYaw, 184, 200, 0);

        pParty.takeHoldingItem();
    }

    public int GetGold() {
        if (engine.config.debug.InfiniteGold.value())
            return 99999;

        return uNumGold;
    }

    //----- (00492B70) --------------------------------------------------------
    public void SetGold(int amount, boolean silent) {
        if (amount < 0)
            amount = 0;

        uNumGold = amount;

        if (!silent)
            pAudioPlayer.playUISound(SoundId.SOUND_gold01);
    }

    public void SetGold(int amount) {
        SetGold(amount, false);
    }

    public void AddGold(int amount) {
        SetGold(GetGold() + amount);
    }

    //----- (00492BB6) --------------------------------------------------------
    public void TakeGold(int amount, boolean silent) {
        SetGold(GetGold() - amount, silent);
    }

    public void TakeGold(int amount) {
        TakeGold(amount, false);
    }

    public int GetFood() {
        if (engine.config.debug.InfiniteFood.value())
            return 99999;

        return uNumFoodRations;
    }

    //----- (00492AD5) --------------------------------------------------------
    public void SetFood(int amount) {
        if (amount > 65535) {
            amount = 65535;
        } else if (amount < 0) {
            amount = 0;
        }

        uNumFoodRations = amount;
    }

    //----- (00492B03) --------------------------------------------------------
    public void TakeFood(int amount) {
        SetFood(GetFood() - amount);
    }

    //----- (00492B42) --------------------------------------------------------
    public void GiveFood(int amount) {
        SetFood(GetFood() + amount);
    }

    public int GetBankGold() {
        return uNumGoldInBank;
    }

    public void SetBankGold(int amount) {
        if (amount < 0)
            amount = 0;

        uNumGoldInBank = amount;
    }

    public void AddBankGold(int amount) {
        SetBankGold(GetBankGold() + amount);
    }

    public void TakeBankGold(int amount) {
        SetBankGold(GetBankGold() - amount);
    }

    public int GetFine() {
        return uFine;
    }

    public void SetFine(int amount) {
        if (amount < 0)
            amount = 0;

        uFine = amount;
    }

    public void AddFine(int amount) {
        SetFine(GetFine() + amount);
    }

    public void TakeFine(int amount) {
        SetFine(GetFine() - amount);
    }

    /** Perform resting activity within current frame. Used to simulate party resting through time. */
    //----- (0041F5BE) --------------------------------------------------------
    public static void restOneFrame() {
        // Game time is 30x real time, so this rests ~6 game hours per realtime second.
        Duration restTick = gameTimer.dt().times(12 * 64);

        if (GUIWindow_Rest.remainingRestTime.ticks() < restTick.ticks())
            restTick = GUIWindow_Rest.remainingRestTime;

        if (restTick.isNonZero()) {
            restAndHeal(restTick);
            GUIWindow_Rest.remainingRestTime = GUIWindow_Rest.remainingRestTime.minus(restTick);
            assert GUIWindow_Rest.remainingRestTime.ticks() >= 0;
            OutdoorLocation.LoadActualSkyFrame();
        }

        if (!GUIWindow_Rest.remainingRestTime.isNonZero()) {
            if (GUIWindow_Rest.currentRestType == RestType.REST_HEAL) {
                // Close rest screen when healing is done. Resting type is reset on Escape processing.
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            } else if (GUIWindow_Rest.currentRestType == RestType.REST_WAIT) {
                GUIWindow_Rest.currentRestType = RestType.REST_NONE;
            }
        }
    }

    /**
     * New function - applies fall damage with modifiers to all party members
     *
     * @param distance                  Fall distance
     */
    public void giveFallDamage(int distance) {
        for (OeCharacter player : pParty.pCharacters) { // receive falling damage
            if (!player.wearsEnchantedItem(ItemEnchantment.ITEM_ENCHANTMENT_OF_FEATHER_FALLING)
                    && !player.wearsItem(ITEM_ARTIFACT_HERMES_SANDALS)) {
                player.receiveDamage((int) ((long) distance * (player.GetMaxHealth() / 10) / 256),
                        DamageType.DAMAGE_PHYSICAL);
                Duration bonus = Duration.fromTicks(20 - player.GetParameterBonus(player.GetActualEndurance()));
                player.SetRecoveryTime(bonus.times(debug_non_combat_recovery_mul).times(flt_debugrecmod3));
            }
        }
    }

    public boolean wizardEyeActive() {
        return pPartyBuffs.get(PARTY_BUFF_WIZARD_EYE).Active();
    }

    public Mastery wizardEyeSkillLevel() {
        return pPartyBuffs.get(PARTY_BUFF_WIZARD_EYE).skillMastery;
    }

    public boolean TorchlightActive() {
        return pPartyBuffs.get(PARTY_BUFF_TORCHLIGHT).Active();
    }

    public boolean FlyActive() {
        return pPartyBuffs.get(PARTY_BUFF_FLY).Active();
    }

    public boolean WaterWalkActive() {
        return pPartyBuffs.get(PARTY_BUFF_WATER_WALK).Active();
    }

    public boolean ImmolationActive() {
        return pPartyBuffs.get(PARTY_BUFF_IMMOLATION).Active();
    }

    public Mastery ImmolationSkillLevel() {
        return pPartyBuffs.get(PARTY_BUFF_IMMOLATION).skillMastery;
    }

    public boolean FeatherFallActive() {
        return pPartyBuffs.get(PARTY_BUFF_FEATHER_FALL).Active();
    }

    public boolean Invisible() {
        return pPartyBuffs.get(PARTY_BUFF_INVISIBILITY).Active();
    }

    public boolean GetRedAlert() {
        return uFlags.has(PARTY_FLAG_ALERT_RED);
    }

    public void SetRedAlert() {
        uFlags = uFlags.with(PARTY_FLAG_ALERT_RED);
    }

    public boolean GetYellowAlert() {
        return uFlags.has(PARTY_FLAG_ALERT_YELLOW);
    }

    public void SetYellowAlert() {
        uFlags = uFlags.with(PARTY_FLAG_ALERT_YELLOW);
    }

    public boolean GetRedOrYellowAlert() {
        return uFlags.hasAny(PARTY_FLAG_ALERT_RED_OR_YELLOW);
    }

    public boolean isAirborne() {
        return uFlags.has(PARTY_FLAG_AIRBORNE);
    }

    public void setAirborne(boolean new_state) {
        uFlags = uFlags.with(PARTY_FLAG_AIRBORNE, new_state);
    }

    /**
     * @param itemId                    Item type to check, e.g. {@code ITEM_ARTIFACT_LADYS_ESCORT}.
     * @return                          Whether the provided item is worn by at least one member of the party.
     */
    public boolean wearsItem(ItemId itemId) {
        for (OeCharacter character : pCharacters)
            if (character.wearsItem(itemId))
                return true;
        return false;
    }

    /**
     * Return id of random character that can still act.
     *
     * @param rng                       Random generator used.
     * @return                          ID of character or -1 if none of the character cat act.
     */
    public int getRandomActiveCharacterId(RandomEngine rng) {
        List<Integer> activeCharacters = new ArrayList<>();
        for (int i = 0; i < pCharacters.length; i++)
            if (pCharacters[i].CanAct())
                activeCharacters.add(i);
        if (!activeCharacters.isEmpty())
            return activeCharacters.get(rng.random(activeCharacters.size()));
        return -1;
    }

    /**
     * Return id of character that is represented by given pointer.
     *
     * @param character                 {@code OeCharacter} reference.
     * @return                          0-based index of the given character in party.
     */
    public int getCharacterIdInParty(OeCharacter character) {
        for (int i = 0; i < pCharacters.length; i++)
            if (pCharacters[i] == character)
                return i;
        throw new AssertionError("Character is not in the party");
    }

    public Time GetPlayingTime() {
        return playing_time;
    }

    public boolean isPartyEvil() {
        return _questBits.test(QuestBit.QBIT_DARK_PATH);
    }

    public boolean isPartyGood() {
        return _questBits.test(QuestBit.QBIT_LIGHT_PATH);
    }

    //----- (0046A89E) --------------------------------------------------------
    public int immolationAffectedActors(int[] affected, int affectedArrSize, int effectRange) {
        int affectedCount = 0;

        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            int x = (int) (actor.pos.x() - pos.x());
            int y = (int) (actor.pos.y() - pos.y());
            int z = (int) (actor.pos.z() - pos.z());
            if (new Vec3i(x, y, z).length() <= effectRange) {
                if (actor.aiState != AIState.Dead && actor.aiState != AIState.Dying
                        && actor.aiState != AIState.Removed
                        && actor.aiState != AIState.Disabled
                        && actor.aiState != AIState.Materializing) {
                    affected[affectedCount] = i;

                    affectedCount++;
                    if (affectedCount >= affectedArrSize)
                        break;
                }
            }
        }

        return affectedCount;
    }

    public void setDelayedReaction(SpeechId speech, int id) {
        if (!_delayedReactionTimer.isNonZero()) {
            _delayedReactionTimer = Duration.fromRealtimeSeconds(2);
            _delayedReactionSpeech = speech;
            _delayedReactionCharacterId = id;
        }
    }

    public void updateDelayedReaction() {
        if (_delayedReactionTimer.isNonZero()) {
            Duration remaining = _delayedReactionTimer.minus(animTimer.dt());
            _delayedReactionTimer = remaining.compareTo(new Duration()) > 0 ? remaining : new Duration();
            if (!_delayedReactionTimer.isNonZero() && pCharacters[_delayedReactionCharacterId].CanAct())
                pCharacters[_delayedReactionCharacterId].playReaction(_delayedReactionSpeech);
        }
    }

    /**
     * @return                          0-based index of the active character. Asserts that there is one, so check
     *                                  {@code hasActiveCharacter()} first.
     */
    public int activeCharacterIndex() {
        assert hasActiveCharacter();
        return _activeCharacterIndex;
    }

    /**
     * @param index                     0-based index of the character to make active. Pass {@code -1} to make no one
     *                                  active.
     */
    public void setActiveCharacterIndex(int index) {
        assert index >= -1 && index < pCharacters.length;
        _activeCharacterIndex = index;
    }

    public boolean hasActiveCharacter() {
        return _activeCharacterIndex >= 0;
    }

    public OeCharacter activeCharacter() {
        assert hasActiveCharacter();
        return pCharacters[_activeCharacterIndex];
    }

    public static boolean TestPartyQuestBit(QuestBit bit) {
        return pParty._questBits.test(bit);
    }

    /**
     * Perform resting without healing.
     *
     * @param restTime                  Resting time.
     */
    //----- (004938D1) --------------------------------------------------------
    public static void Rest(Duration restTime) {
        if (restTime.compareTo(Duration.fromHours(4)) > 0)
            Actor.InitializeActors();

        Engine._494035_timed_effects__water_walking_damage__etc(restTime);
    }

    /**
     * Perform resting with healing.
     *
     * @param restTime                  Resting time.
     */
    //----- (004B1BDB) --------------------------------------------------------
    public static void restAndHeal(Duration restTime) {
        pParty.playing_time = pParty.playing_time.plus(restTime);

        pParty.pHirelings[0].hasUsedAbility = 0;
        pParty.pHirelings[1].hasUsedAbility = 0;

        CivilTime time = pParty.GetPlayingTime().toCivilTime();

        pParty.uCurrentTimeSecond = time.second();
        pParty.uCurrentMinute = time.minute();
        pParty.uCurrentHour = time.hour();
        pParty.uCurrentMonthWeek = time.week() - 1;
        pParty.uCurrentDayOfMonth = time.day() - 1;
        pParty.uCurrentMonth = time.month() - 1;
        pParty.uCurrentYear = time.year();
        pParty.restAndHeal();

        for (OeCharacter player : pParty.pCharacters) {
            player.timeToRecovery = new Duration();
            player.uNumDivineInterventionCastsThisDay = 0;
            player.uNumArmageddonCasts = 0;
            player.uNumFireSpikeCasts = 0;
        }

        pParty.updateCharactersAndHirelingsEmotions();
    }

    //----- (00444D80) --------------------------------------------------------
    public static int getTravelTime() {
        int new_travel_time = uDefaultTravelTime_ByFoot;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_GUIDE))
            --new_travel_time;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_TRACKER))
            new_travel_time -= 2;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_PATHFINDER))
            new_travel_time -= 3;
        if (CheckHiredNPCSpeciality(NPC_PROFESSION_EXPLORER))
            --new_travel_time;
        if (new_travel_time < 1)
            new_travel_time = 1;
        return new_travel_time;
    }
}
