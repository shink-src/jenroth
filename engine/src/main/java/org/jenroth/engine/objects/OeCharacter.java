package org.jenroth.engine.objects;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data.IsEnchantingInProgress;
import static org.jenroth.engine.Mm7Data.base_recovery_times_per_weapon_type;
import static org.jenroth.engine.Mm7Data.byte_4ECF08;
import static org.jenroth.engine.Mm7Data.debug_non_combat_recovery_mul;
import static org.jenroth.engine.Mm7Data.enchantingActiveCharacter;
import static org.jenroth.engine.Mm7Data.flt_debugrecmod3;
import static org.jenroth.engine.Mm7Data.pSkillAvailabilityPerClass;
import static org.jenroth.engine.Mm7Data.portraitVariants;
import static org.jenroth.engine.Mm7Data.skills_max_level;
import static org.jenroth.engine.Mm7Data.speechVariants;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.PartyBuff.*;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.BodyType.*;
import static org.jenroth.engine.objects.CharacterBuff.*;
import static org.jenroth.engine.objects.CharacterEnumFunctions.skillForSpell;
import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.objects.Item.ptr_50C9A4_ItemToEnchant;
import static org.jenroth.engine.objects.ItemEnchantment.*;
import static org.jenroth.engine.objects.ItemEnumFunctions.spellForScroll;
import static org.jenroth.engine.objects.ItemEnumFunctions.spellForSpellbook;
import static org.jenroth.engine.objects.ItemEnumFunctions.spellForWand;
import static org.jenroth.engine.objects.ItemEnumFunctions.statForPureStatPotion;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.NPC.checkHiredNPCSpeciality;
import static org.jenroth.engine.objects.NPC.partyHasDragon;
import static org.jenroth.engine.objects.NpcProfession.*;
import static org.jenroth.engine.objects.PortraitId.*;
import static org.jenroth.engine.objects.Race.*;
import static org.jenroth.engine.objects.Sex.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.SpriteEnumFunctions.isMonsterProjectileSprite;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.objects.Stru319.stru_50C198;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.spells.SpellEnumFunctions.isSpellTargetsItem;
import static org.jenroth.engine.tables.AutonoteTable.pAutonoteTxt;
import static org.jenroth.engine.tables.AwardTable.pAwards;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.gui.GUIWindow.current_character_screen_window;
import static org.jenroth.gui.ui.ItemGrid.itemOffset;
import static org.jenroth.gui.ui.ItemGrid.mapToInventoryGrid;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.AttackList;
import org.jenroth.engine.Conditions;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellCastFlag;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.spells.Spells;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.ShopScreen;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindowMessageScroll;
import org.jenroth.gui.ui.UICharacter;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.gui.ui.books.GUIWindowAutonotesBook;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IndexedBitset;
import org.jenroth.utility.Segment;

public class OeCharacter {
    public record StealFromShopResult(int result, int fineIfFailed) {}

    private record CharacterCreationAttributeProps(int uBaseValue, int uMaxValue, int uDroppedStep, int uBaseStep) {}

    private static CharacterCreationAttributeProps props(int base, int max, int droppedStep, int baseStep) {
        return new CharacterCreationAttributeProps(base, max, droppedStep, baseStep);
    }

    // Indexed by mastery.
    private static final int[] StealingMasteryBonuses = {0, 100, 200, 300, 500};
    private static final int[] StealingRandomBonuses = {-200, -100, 0, 100, 200};
    private static final int[] goldStealingDieSidesByMastery = {0, 2, 4, 6, 10};

    // Race Stat Points Bonus/ Penalty
    private static final CharacterCreationAttributeProps[][] StatTable = { // [race][stat]
        { // RACE_HUMAN
            props(11, 25, 1, 1), props(11, 25, 1, 1), props(11, 25, 1, 1), props(9, 25, 1, 1),
            props(11, 25, 1, 1), props(11, 25, 1, 1), props(9, 25, 1, 1)
        },
        { // RACE_ELF
            props(7, 15, 2, 1), props(14, 30, 1, 2), props(11, 25, 1, 1), props(7, 15, 2, 1),
            props(14, 30, 1, 2), props(11, 25, 1, 1), props(9, 20, 1, 1)
        },
        { // RACE_GOBLIN
            props(14, 30, 1, 2), props(7, 15, 2, 1), props(7, 15, 2, 1), props(11, 25, 1, 1),
            props(11, 25, 1, 1), props(14, 30, 1, 2), props(9, 20, 1, 1)
        },
        { // RACE_DWARF
            props(14, 30, 1, 2), props(11, 25, 1, 1), props(11, 25, 1, 1), props(14, 30, 1, 2),
            props(7, 15, 2, 1), props(7, 15, 2, 1), props(9, 20, 1, 1)
        }
    };

    private static IndexedArray<CharacterClass, Integer> perClass(int... values) {
        Segment<CharacterClass> classes = Segment.of(CLASS_FIRST, CLASS_LAST);
        assert values.length == classes.size();
        return IndexedArray.generate(classes, classType -> values[classes.indexOf(classType)]);
    }

    private static final IndexedArray<CharacterClass, Integer> pBaseHealthByClass = perClass(
            40, 40, 40, 40,
            35, 35, 35, 35,
            35, 35, 35, 35,
            30, 30, 30, 30,
            30, 30, 30, 30,
            30, 30, 30, 30,
            25, 25, 25, 25,
            20, 20, 20, 20,
            20, 20, 20, 20);

    private static final IndexedArray<CharacterClass, Integer> pBaseManaByClass = perClass(
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            5, 5, 5, 5,
            5, 5, 5, 5,
            0, 0, 0, 0,
            10, 10, 10, 10,
            10, 10, 10, 10,
            15, 15, 15, 15);

    private static final IndexedArray<CharacterClass, Integer> pBaseHealthPerLevelByClass = perClass(
            5, 7, 9, 9,
            4, 6, 8, 8,
            5, 6, 8, 8,
            4, 5, 6, 6,
            3, 4, 6, 6,
            4, 5, 6, 6,
            2, 3, 4, 4,
            2, 3, 4, 4,
            2, 3, 3, 3);

    private static final IndexedArray<CharacterClass, Integer> pBaseManaPerLevelByClass = perClass(
            0, 0, 0, 0,
            0, 1, 1, 1,
            0, 1, 1, 1,
            1, 2, 3, 3,
            1, 2, 3, 3,
            0, 2, 3, 3,
            3, 4, 5, 5,
            3, 4, 5, 5,
            3, 4, 6, 6);

    private static final int[][] pConditionAttributeModifier = { // [stat][condition]
        {100, 100, 100, 120, 50, 200, 75, 60, 50, 30, 25, 10, 100, 100, 100, 100, 100, 100, 100},
        {100, 100, 100, 50, 25, 10, 100, 100, 75, 60, 50, 30, 100, 100, 100, 100, 100, 1, 100},
        {100, 100, 100, 50, 25, 10, 100, 100, 75, 60, 50, 30, 100, 100, 100, 100, 100, 1, 100},
        {100, 100, 100, 100, 50, 150, 75, 60, 50, 30, 25, 10, 100, 100, 100, 100, 100, 100, 100},
        {100, 100, 100, 50, 10, 100, 75, 60, 50, 30, 25, 10, 100, 100, 100, 100, 100, 50, 100},
        {100, 100, 100, 120, 20, 120, 75, 60, 50, 30, 25, 10, 100, 100, 100, 100, 100, 50, 100},
        {100, 100, 100, 100, 200, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100}
    };

    private static final int[][] pAgingAttributeModifier = { // [stat][age bracket]
        {100, 75, 40, 10},
        {100, 150, 100, 10},
        {100, 150, 100, 10},
        {100, 75, 40, 10},
        {100, 100, 40, 10},
        {100, 100, 40, 10},
        {100, 100, 100, 100}
    };

    private static final int[] pAgeingTable = {50, 100, 150, 0xFFFF};

    private static final int[] param_to_bonus_table = {
        500, 400, 350, 300, 275, 250, 225, 200, 175, 150, 125, 100, 75, 50, 40,
        35, 30, 25, 21, 19, 17, 15, 13, 11, 9, 7, 5, 3, 0};
    private static final int[] parameter_to_bonus_value = {
        30, 25, 20, 19, 18, 17, 16, 15, 14, 13, 12, 11, 10, 9, 8,
        7, 6, 5, 4, 3, 2, 1, 0, -1, -2, -3, -4, -5, -6};

    public CharacterConditions conditions = new CharacterConditions();
    public long experience = 0;
    public String name = "";
    public Sex uSex = SEX_MALE;
    public CharacterClass classType = CLASS_KNIGHT;
    public int uCurrentFace = 0;
    public IndexedArray<Attribute, Integer> _stats =
            IndexedArray.filled(Segment.of(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT), () -> 0);
    public IndexedArray<Attribute, Integer> _statBonuses =
            IndexedArray.filled(Segment.of(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT), () -> 0);
    public short sACModifier = 0;
    public int uLevel = 0;
    public short sLevelModifier = 0;
    public short sAgeModifier = 0;
    public IndexedArray<Skill, CombinedSkillValue> pActiveSkills =
            IndexedArray.filled(Segment.of(SKILL_FIRST, SKILL_LAST), CombinedSkillValue::none);
    public IndexedBitset<AwardId> _achievedAwardsBits =
            new IndexedBitset<>(Segment.of(AwardId.AWARD_FIRST, AwardId.AWARD_LAST, AwardId::of));
    public IndexedArray<SpellId, Boolean> bHaveSpell =
            IndexedArray.filled(Segment.of(SpellId.SPELL_FIRST_REGULAR, SpellId.SPELL_LAST_REGULAR), () -> false);
    public IndexedArray<Attribute, Boolean> _pureStatPotionUsed =
            IndexedArray.filled(Segment.of(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT), () -> false);
    public CharacterInventory inventory = new CharacterInventory();
    public short sResFireBase = 0;
    public short sResAirBase = 0;
    public short sResWaterBase = 0;
    public short sResEarthBase = 0;
    public short sResPhysicalBase = 0;
    public short sResMagicBase = 0;
    public short sResSpiritBase = 0;
    public short sResMindBase = 0;
    public short sResBodyBase = 0;
    public short sResLightBase = 0;
    public short sResDarkBase = 0;
    public short sResFireBonus = 0;
    public short sResAirBonus = 0;
    public short sResWaterBonus = 0;
    public short sResEarthBonus = 0;
    public short sResPhysicalBonus = 0;
    public short sResMagicBonus = 0;
    public short sResSpiritBonus = 0;
    public short sResMindBonus = 0;
    public short sResBodyBonus = 0;
    public short sResLightBonus = 0;
    public short sResDarkBonus = 0;
    public IndexedArray<CharacterBuff, SpellBuff> pCharacterBuffs =
            IndexedArray.filled(Segment.of(CHARACTER_BUFF_FIRST, CHARACTER_BUFF_LAST), SpellBuff::new);
    public int uVoiceID = 0;
    public int uPrevVoiceID = 0;
    public int uPrevFace = 0;
    public Duration timeToRecovery = new Duration();
    public int uSkillPoints = 0;
    public int health = 0;
    public int mana = 0;
    public int uBirthYear = 0;
    public MagicSchool lastOpenedSpellbookPage = MagicSchool.MAGIC_SCHOOL_FIRE;
    public SpellId uQuickSpell = SpellId.SPELL_NONE;
    public IndexedBitset<Integer> _characterEventBits = new IndexedBitset<>(Segment.of(1, 512));
    public byte _some_attack_bonus = 0;
    public byte _melee_dmg_bonus = 0;
    public byte _ranged_atk_bonus = 0;
    public byte _ranged_dmg_bonus = 0;
    public byte uFullHealthBonus = 0;
    public byte _health_related = 0;
    public byte uFullManaBonus = 0;
    public byte _mana_related = 0;
    public PortraitId portrait = PORTRAIT_INVALID;
    public Duration portraitTimePassed = new Duration();
    public Duration portraitTimeLength = new Duration();
    public short portraitImageIndex = 0;
    public TalkAnimation talkAnimation = new TalkAnimation();
    public LloydBeacon[] vBeacons = new LloydBeacon[5];
    public byte uNumDivineInterventionCastsThisDay = 0;
    public byte uNumArmageddonCasts = 0;
    public byte uNumFireSpikeCasts = 0;

    //----- (0048C6AF) --------------------------------------------------------
    public OeCharacter() {
        zero();
    }

    public void zero() {
        // Character stats.
        name = "";
        uSex = SEX_MALE;
        classType = CLASS_KNIGHT;
        uCurrentFace = 0;
        uVoiceID = 0;
        uPrevVoiceID = 0;
        uPrevFace = 0;
        uSkillPoints = 0;
        _stats.fill(0);
        _statBonuses.fill(0);
        health = 0;
        uFullHealthBonus = 0;
        _health_related = 0;
        mana = 0;
        uFullManaBonus = 0;
        _mana_related = 0;
        sACModifier = 0;
        conditions.resetAll();
        uBirthYear = 0;
        sAgeModifier = 0;
        uLevel = 0;
        sLevelModifier = 0;
        experience = 0;
        _some_attack_bonus = 0;
        _melee_dmg_bonus = 0;
        _ranged_atk_bonus = 0;
        _ranged_dmg_bonus = 0;
        timeToRecovery = new Duration();

        sResFireBase = 0;
        sResAirBase = 0;
        sResWaterBase = 0;
        sResEarthBase = 0;
        sResPhysicalBase = 0;
        sResMagicBase = 0;
        sResSpiritBase = 0;
        sResMindBase = 0;
        sResBodyBase = 0;
        sResLightBase = 0;
        sResDarkBase = 0;
        sResFireBonus = 0;
        sResAirBonus = 0;
        sResWaterBonus = 0;
        sResEarthBonus = 0;
        sResPhysicalBonus = 0;
        sResMagicBonus = 0;
        sResSpiritBonus = 0;
        sResMindBonus = 0;
        sResBodyBonus = 0;
        sResLightBonus = 0;
        sResDarkBonus = 0;

        pActiveSkills.fill(CombinedSkillValue.none());
        pActiveSkills.set(SKILL_CLUB, CombinedSkillValue.novice()); // Hidden skills, always known.
        pActiveSkills.set(SKILL_MISC, CombinedSkillValue.novice());

        inventory = new CharacterInventory();
        for (SpellBuff buff : pCharacterBuffs)
            buff.reset();
        bHaveSpell.fill(false);
        lastOpenedSpellbookPage = MagicSchool.MAGIC_SCHOOL_FIRE;
        uQuickSpell = SpellId.SPELL_NONE;

        uNumDivineInterventionCastsThisDay = 0;
        uNumArmageddonCasts = 0;
        uNumFireSpikeCasts = 0; // TODO(pskelton): firespike meant to remain permanantly??
        for (int i = 0; i < vBeacons.length; i++)
            vBeacons[i] = null;
        _characterEventBits.reset();
        _achievedAwardsBits.reset();

        portrait = PORTRAIT_INVALID;
        portraitTimePassed = new Duration();
        portraitTimeLength = new Duration();
        portraitImageIndex = 0;
        talkAnimation = new TalkAnimation();
        _pureStatPotionUsed.fill(false);
    }

    public boolean matchesAttackPreference(MonsterAttackPreference preference) {
        CharacterClass baseClass = engine.config.gameplay.AttackPreferencesIncludePromotions.value()
                ? CharacterEnumFunctions.getTier1Class(classType)
                : classType;
        return switch (preference) {
            case ATTACK_PREFERENCE_KNIGHT -> baseClass == CLASS_KNIGHT;
            case ATTACK_PREFERENCE_PALADIN -> baseClass == CLASS_PALADIN;
            case ATTACK_PREFERENCE_ARCHER -> baseClass == CLASS_ARCHER;
            case ATTACK_PREFERENCE_DRUID -> baseClass == CLASS_DRUID;
            case ATTACK_PREFERENCE_CLERIC -> baseClass == CLASS_CLERIC;
            case ATTACK_PREFERENCE_SORCERER -> baseClass == CLASS_SORCERER;
            case ATTACK_PREFERENCE_RANGER -> baseClass == CLASS_RANGER;
            case ATTACK_PREFERENCE_THIEF -> baseClass == CLASS_THIEF;
            case ATTACK_PREFERENCE_MONK -> baseClass == CLASS_MONK;
            case ATTACK_PREFERENCE_MALE -> uSex == SEX_MALE;
            case ATTACK_PREFERENCE_FEMALE -> uSex == SEX_FEMALE;
            case ATTACK_PREFERENCE_HUMAN -> getRace() == RACE_HUMAN;
            case ATTACK_PREFERENCE_ELF -> getRace() == RACE_ELF;
            case ATTACK_PREFERENCE_DWARF -> getRace() == RACE_DWARF;
            case ATTACK_PREFERENCE_GOBLIN -> getRace() == RACE_GOBLIN;
            default -> {
                assert false;
                yield false;
            }
        };
    }

    /**
     * Adds the award to this character's awards. If the award is new and has text in the awards table, then the
     * award sound plays and the character reacts.
     *
     * @param award                     Award to give.
     */
    public void giveAward(AwardId award) {
        if (!_achievedAwardsBits.test(award) && !pAwards.get(award).pText.isEmpty()) {
            playAwardSoundAnim();
            playReaction(SpeechId.SPEECH_AWARD_GOT);
        }
        _achievedAwardsBits.set(award);
    }

    /**
     * Adds the autonote to the party's autonotes and plays the award sound. If the note is new and has text in the
     * autonotes table, then the character reacts, and the autonotes book flashes and switches to the note's category.
     *
     * @param autonote                  Autonote to give, an index into {@code pAutonoteTxt}.
     */
    public void giveAutonote(int autonote) {
        if (!pParty._autonoteBits.test(autonote) && !pAutonoteTxt[autonote].pText.isEmpty()) {
            setPlayerBuffAnim(SpellId.BECOME_MAGIC_GUILD_MEMBER, characterIndex());
            playReaction(SpeechId.SPEECH_AWARD_GOT);
            UIGame.bFlashAutonotesBook = true;
            GUIWindowAutonotesBook.autonoteBookDisplayType = pAutonoteTxt[autonote].eType;
        }
        pParty._autonoteBits.set(autonote);
        playAwardSound();
    }

    /**
     * Use item on character.
     * This includes potion drinking, spell scroll/books usages and so on.
     *
     * @param targetCharacter           Character that uses the item.
     * @param isPortraitClick           True if item used on character portrait, false if on character doll in
     *                                  inventory screen.
     */
    //----- (004680ED) --------------------------------------------------------
    public void useItem(int targetCharacter, boolean isPortraitClick) {
        OeCharacter playerAffected = pParty.pCharacters[targetCharacter];
        if (pParty.bTurnBasedModeOn && (pTurnEngine.turn_stage == TurnEngineStep.TE_WAIT
                || pTurnEngine.turn_stage == TurnEngineStep.TE_MOVEMENT))
            return;

        Item pickedItem = pParty.pPickedItem;
        if (pickedItem.isReagent()) {
            // TODO(Nik-RE-dev): this looks like some artifact from MM6 (where you can eat reagents)
            // In MM7 these item IDs are invalid (plus index 161 used twice which is wrong)
            if (pickedItem.itemId == ITEM_161) {
                playerAffected.setCondition(CONDITION_POISON_WEAK, 1);
            } else if (pickedItem.itemId == ITEM_162) {
                playerAffected.heal(2);
                playerAffected.playReaction(SpeechId.SPEECH_DRINK_POTION);
            } else {
                setStatusEvent(LstrId.LSTR_S_CAN_NOT_BE_USED_THAT_WAY, pickedItem.getDisplayName());
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            pAudioPlayer.playUISound(SoundId.SOUND_eat);
            finishItemUse(targetCharacter);
            return;
        }

        if (pickedItem.isPotion()) {
            drinkPotion(playerAffected, targetCharacter);
            return;
        }

        if (pickedItem.isSpellScroll()) {
            if (GUIWindow.current_screen_type == ScreenType.SCREEN_CASTING)
                return;
            if (!playerAffected.canAct()) {
                setStatusEvent(LstrId.LSTR_THAT_PLAYER_IS_S,
                        localization.characterConditionName(playerAffected.getMajorConditionIdx()));
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            if (engine.isUnderwater()) {
                setStatusEvent(LstrId.LSTR_YOU_CAN_NOT_DO_THAT_WHILE_YOU_ARE);
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            if (playerAffected.timeToRecovery.isNonZero()) {
                setStatusEvent(LstrId.LSTR_PLAYER_IS_NOT_ACTIVE);
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            // TODO(Nik-RE-dev): spell scroll is removed before actual casting and will be consumed even if casting is
            //                   canceled.
            SpellId scrollSpellId = spellForScroll(pickedItem.itemId);
            if (isSpellTargetsItem(scrollSpellId)) {
                pParty.takeHoldingItem();
                GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);
                GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
                CastSpellInfo.pushScrollSpell(scrollSpellId, targetCharacter);
            } else {
                pParty.takeHoldingItem();
                // Process spell on next frame after game exits inventory window.
                engine._messageQueue.addMessageNextFrame(UIMessageType.UIMSG_SpellScrollUse, scrollSpellId.value(),
                        targetCharacter);
                if (GUIWindow.current_screen_type != ScreenType.SCREEN_GAME && GUIWindow.pGUIWindow_CurrentMenu != null
                        && GUIWindow.pGUIWindow_CurrentMenu.eWindowType != WindowType.WINDOW_NULL)
                    engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            }
            return;
        }

        if (pickedItem.isBook()) {
            SpellId bookSpellId = spellForSpellbook(pickedItem.itemId);
            if (playerAffected.bHaveSpell.get(bookSpellId)) {
                setStatusEvent(LstrId.LSTR_YOU_ALREADY_KNOW_THE_S_SPELL, pickedItem.getDisplayName());
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            if (!playerAffected.canAct()) {
                setStatusEvent(LstrId.LSTR_THAT_PLAYER_IS_S,
                        localization.characterConditionName(playerAffected.getMajorConditionIdx()));
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
            Mastery requiredMastery = Spells.pSpellDatas.get(bookSpellId).skillMastery;
            Skill skill = skillForSpell(bookSpellId);
            CombinedSkillValue val = playerAffected.getSkillValue(skill);

            if (requiredMastery.compareTo(val.mastery()) > 0 || val.level() == 0) {
                setStatusEvent(LstrId.LSTR_YOU_DONT_HAVE_THE_SKILL_TO_LEARN_S, pickedItem.getDisplayName());
                playerAffected.playReaction(SpeechId.SPEECH_CANT_LEARN_SPELL);
                return;
            }
            playerAffected.bHaveSpell.set(bookSpellId, true);
            playerAffected.playReaction(SpeechId.SPEECH_LEARN_SPELL);
            pParty.takeHoldingItem();
            return;
        }

        if (pickedItem.isMessageScroll()) {
            if (playerAffected.canAct()) {
                GUIWindowMessageScroll.createMsgScrollWindow(pickedItem.itemId);
                playerAffected.playReaction(SpeechId.SPEECH_READ_SCROLL);
                return;
            }

            setStatusEvent(LstrId.LSTR_THAT_PLAYER_IS_S,
                    localization.characterConditionName(playerAffected.getMajorConditionIdx()));
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }

        // Everything else
        if (pickedItem.itemId == ITEM_GENIE_LAMP) {
            rubGenieLamp(playerAffected, targetCharacter);
        } else if (pickedItem.itemId == ITEM_RED_APPLE) {
            pParty.giveFood(1);
            pAudioPlayer.playUISound(SoundId.SOUND_eat);
        } else if (pickedItem.itemId == ITEM_QUEST_LUTE) {
            pAudioPlayer.playUISound(SoundId.SOUND_luteguitar);
            return;
        } else if (pickedItem.itemId == ITEM_QUEST_FAERIE_PIPES) {
            pAudioPlayer.playUISound(SoundId.SOUND_panflute);
            return;
        } else if (pickedItem.itemId == ITEM_QUEST_GRYPHONHEARTS_TRUMPET) {
            pAudioPlayer.playUISound(SoundId.SOUND_trumpet);
            return;
        } else if (pickedItem.itemId == ITEM_HORSESHOE) {
            setPlayerBuffAnim(SpellId.SPELL_QUEST_COMPLETED, targetCharacter);
            pAudioPlayer.playUISound(SoundId.SOUND_quest);
            setStatusEvent(LstrId.LSTR_2_SKILL_POINTS);
            playerAffected.uSkillPoints += 2;
        } else if (pickedItem.itemId == ITEM_TEMPLE_IN_A_BOTTLE) {
            Engine.teleportToNWCDungeon();
            return;
        } else {
            setStatusEvent(LstrId.LSTR_S_CAN_NOT_BE_USED_THAT_WAY, pickedItem.getDisplayName());
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }

        pParty.takeHoldingItem();
    }

    private void drinkPotion(OeCharacter playerAffected, int targetCharacter) {
        Item pickedItem = pParty.pPickedItem;

        // Eradicated characters have no body left to drink with. Vanilla lets them, so this is behind a config option.
        if (engine.config.gameplay.NoPotionsForEradicated.value() && playerAffected.isEradicated()) {
            setStatusEvent(LstrId.LSTR_THAT_PLAYER_IS_S,
                    localization.characterConditionName(playerAffected.getMajorConditionIdx()));
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }
        // TODO(Nik-RE-dev): no CanAct check?
        int potionStrength = pickedItem.potionPower;
        // All buffs have the same duration based on potion strength.
        Duration buffDuration = Duration.fromMinutes(30 * potionStrength);
        switch (pickedItem.itemId) {
            case ITEM_POTION_CATALYST -> playerAffected.setCondition(CONDITION_POISON_WEAK, 1);
            case ITEM_POTION_CURE_WOUNDS -> playerAffected.heal(potionStrength + 10);
            case ITEM_POTION_MAGIC -> playerAffected.restoreMana(potionStrength + 10);
            case ITEM_POTION_CURE_WEAKNESS -> playerAffected.conditions.reset(CONDITION_WEAK);
            case ITEM_POTION_CURE_DISEASE -> {
                playerAffected.conditions.reset(CONDITION_DISEASE_SEVERE);
                playerAffected.conditions.reset(CONDITION_DISEASE_MEDIUM);
                playerAffected.conditions.reset(CONDITION_DISEASE_WEAK);
            }
            case ITEM_POTION_CURE_POISON -> {
                playerAffected.conditions.reset(CONDITION_POISON_SEVERE);
                playerAffected.conditions.reset(CONDITION_POISON_MEDIUM);
                playerAffected.conditions.reset(CONDITION_POISON_WEAK);
            }
            case ITEM_POTION_AWAKEN -> playerAffected.conditions.reset(CONDITION_SLEEP);
            case ITEM_POTION_HASTE -> {
                if (!playerAffected.conditions.has(CONDITION_WEAK))
                    playerAffected.applyPotionBuff(CHARACTER_BUFF_HASTE, buffDuration, 5);
            }
            case ITEM_POTION_HEROISM -> playerAffected.applyPotionBuff(CHARACTER_BUFF_HEROISM, buffDuration, 5);
            case ITEM_POTION_BLESS -> playerAffected.applyPotionBuff(CHARACTER_BUFF_BLESS, buffDuration, 5);
            case ITEM_POTION_PRESERVATION ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_PRESERVATION, buffDuration, potionStrength * 3);
            case ITEM_POTION_SHIELD ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_SHIELD, buffDuration, potionStrength * 3);
            case ITEM_POTION_STONESKIN -> playerAffected.applyPotionBuff(CHARACTER_BUFF_STONESKIN, buffDuration, 5);
            case ITEM_POTION_WATER_BREATHING ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_WATER_WALK, buffDuration, 5);
            case ITEM_POTION_REMOVE_FEAR -> playerAffected.conditions.reset(CONDITION_FEAR);
            case ITEM_POTION_REMOVE_CURSE -> playerAffected.conditions.reset(CONDITION_CURSED);
            case ITEM_POTION_CURE_INSANITY -> playerAffected.conditions.reset(CONDITION_INSANE);
            case ITEM_POTION_MIGHT_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_STRENGTH, buffDuration, potionStrength * 3);
            case ITEM_POTION_INTELLECT_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_INTELLIGENCE, buffDuration, potionStrength * 3);
            case ITEM_POTION_PERSONALITY_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_PERSONALITY, buffDuration, potionStrength * 3);
            case ITEM_POTION_ENDURANCE_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_ENDURANCE, buffDuration, potionStrength * 3);
            case ITEM_POTION_SPEED_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_SPEED, buffDuration, potionStrength * 3);
            case ITEM_POTION_ACCURACY_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_ACCURACY, buffDuration, potionStrength * 3);
            case ITEM_POTION_CURE_PARALYSIS -> playerAffected.conditions.reset(CONDITION_PARALYZED);
            case ITEM_POTION_DIVINE_RESTORATION -> {
                Time deadTime = playerAffected.conditions.get(CONDITION_DEAD);
                Time petrifiedTime = playerAffected.conditions.get(CONDITION_PETRIFIED);
                Time eradicatedTime = playerAffected.conditions.get(CONDITION_ERADICATED);
                playerAffected.resetAllConditions();
                playerAffected.conditions.set(CONDITION_DEAD, deadTime);
                playerAffected.conditions.set(CONDITION_PETRIFIED, petrifiedTime);
                playerAffected.conditions.set(CONDITION_ERADICATED, eradicatedTime);
            }
            case ITEM_POTION_DIVINE_CURE -> playerAffected.heal(5 * potionStrength);
            case ITEM_POTION_DIVINE_POWER -> playerAffected.restoreMana(5 * potionStrength);
            case ITEM_POTION_LUCK_BOOST ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_LUCK, buffDuration, potionStrength * 3);
            case ITEM_POTION_FIRE_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_FIRE, buffDuration, potionStrength * 3);
            case ITEM_POTION_AIR_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_AIR, buffDuration, potionStrength * 3);
            case ITEM_POTION_WATER_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_WATER, buffDuration, potionStrength * 3);
            case ITEM_POTION_EARTH_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_EARTH, buffDuration, potionStrength * 3);
            case ITEM_POTION_MIND_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_MIND, buffDuration, potionStrength * 3);
            case ITEM_POTION_BODY_RESISTANCE ->
                playerAffected.applyPotionBuff(CHARACTER_BUFF_RESIST_BODY, buffDuration, potionStrength * 3);
            case ITEM_POTION_STONE_TO_FLESH -> playerAffected.conditions.reset(CONDITION_PETRIFIED);
            case ITEM_POTION_PURE_LUCK, ITEM_POTION_PURE_SPEED, ITEM_POTION_PURE_INTELLECT, ITEM_POTION_PURE_ENDURANCE,
                    ITEM_POTION_PURE_PERSONALITY, ITEM_POTION_PURE_ACCURACY, ITEM_POTION_PURE_MIGHT -> {
                Attribute stat = statForPureStatPotion(pickedItem.itemId);
                if (!playerAffected._pureStatPotionUsed.get(stat)) {
                    playerAffected._stats.set(stat, playerAffected._stats.get(stat) + 50);
                    playerAffected._pureStatPotionUsed.set(stat, true);
                }
            }
            case ITEM_POTION_REJUVENATION -> playerAffected.sAgeModifier = 0;
            default -> {
                setStatusEvent(LstrId.LSTR_S_CAN_NOT_BE_USED_THAT_WAY, pickedItem.getDisplayName());
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                return;
            }
        }
        if (pickedItem.itemId != ITEM_POTION_CATALYST)
            playerAffected.playReaction(SpeechId.SPEECH_DRINK_POTION);
        pAudioPlayer.playUISound(SoundId.SOUND_drink);
        finishItemUse(targetCharacter);
    }

    private void restoreMana(int amount) {
        mana += amount;
        if (mana > getMaxMana())
            mana = getMaxMana();
    }

    private void applyPotionBuff(CharacterBuff buff, Duration duration, int power) {
        pCharacterBuffs.get(buff).apply(pParty.getPlayingTime().plus(duration), MASTERY_MASTER, power, 0, -1);
    }

    /** Recovery and cleanup shared by eating a reagent and drinking a potion. */
    private void finishItemUse(int targetCharacter) {
        if (GUIWindow.pGUIWindow_CurrentMenu != null
                && GUIWindow.pGUIWindow_CurrentMenu.eWindowType != WindowType.WINDOW_NULL)
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
        if (pParty.bTurnBasedModeOn) {
            pParty.pTurnBasedCharacterRecoveryTimes[targetCharacter] = Duration.fromTicks(100);
            setRecoveryTime(Duration.fromTicks(100));
            pTurnEngine.applyPlayerAction();
        } else {
            setRecoveryTime(Duration.fromTicks(100).times(debug_non_combat_recovery_mul * flt_debugrecmod3));
        }
        pParty.takeHoldingItem();
    }

    /** The reward depends on the month. On some days of the month the character also gets a deadly condition. */
    private void rubGenieLamp(OeCharacter playerAffected, int targetCharacter) {
        int value = pParty.uCurrentMonthWeek + 1;

        String status;
        switch (pParty.uCurrentMonth) {
            case 0 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_MIGHT, value); // Jan
            case 1 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_INTELLIGENCE, value); // Feb
            case 2 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_PERSONALITY, value); // Mar
            case 3 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_ENDURANCE, value); // Apr
            case 4 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_ACCURACY, value); // May
            case 5 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_SPEED, value); // Jun
            case 6 -> status = playerAffected.raiseStatPermanently(ATTRIBUTE_LUCK, value); // Jul
            case 7 -> { // Aug
                pParty.partyFindsGold(1000 * value, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
                status = "+" + 1000 * value + " " + localization.str(LstrId.LSTR_GOLD);
            }
            case 8 -> { // Sep
                pParty.giveFood(5 * value);
                status = "+" + 5 * value + " " + localization.str(LstrId.LSTR_FOOD);
            }
            case 9 -> { // Oct
                playerAffected.uSkillPoints += 2 * value;
                status = "+" + 2 * value + " " + localization.str(LstrId.LSTR_SKILL_POINTS);
            }
            case 10 -> { // Nov
                playerAffected.experience += 2500L * value;
                status = "+" + 2500L * value + " " + localization.str(LstrId.LSTR_EXPERIENCE);
            }
            case 11 -> { // Dec, no spirit resistance.
                MagicSchool res = grng.randomSample(MagicSchool.MAGIC_SCHOOL_FIRE, MagicSchool.MAGIC_SCHOOL_AIR,
                        MagicSchool.MAGIC_SCHOOL_WATER, MagicSchool.MAGIC_SCHOOL_EARTH, MagicSchool.MAGIC_SCHOOL_MIND,
                        MagicSchool.MAGIC_SCHOOL_BODY);

                String spellSchoolName = localization.spellSchoolName(res);

                switch (res) {
                    case MAGIC_SCHOOL_FIRE -> playerAffected.sResFireBase += value;
                    case MAGIC_SCHOOL_AIR -> playerAffected.sResAirBase += value;
                    case MAGIC_SCHOOL_WATER -> playerAffected.sResWaterBase += value;
                    case MAGIC_SCHOOL_EARTH -> playerAffected.sResEarthBase += value;
                    case MAGIC_SCHOOL_MIND -> playerAffected.sResMindBase += value;
                    case MAGIC_SCHOOL_BODY -> playerAffected.sResBodyBase += value;
                    default -> throw new AssertionError(res);
                }
                status = "+" + value + " " + spellSchoolName + " " + localization.str(LstrId.LSTR_PERMANENT);
            }
            default -> throw new AssertionError(pParty.uCurrentMonth);
        }
        setStatusEvent(status);

        setPlayerBuffAnim(SpellId.SPELL_QUEST_COMPLETED, targetCharacter);
        playerAffected.playReaction(SpeechId.SPEECH_QUEST_GOT);
        pAudioPlayer.playUISound(SoundId.SOUND_chimes);
        if (pParty.uCurrentDayOfMonth == 6 || pParty.uCurrentDayOfMonth == 20) {
            playerAffected.setCondition(CONDITION_ERADICATED, 0);
            pAudioPlayer.playUISound(SoundId.SOUND_gong);
        } else if (pParty.uCurrentDayOfMonth == 12 || pParty.uCurrentDayOfMonth == 26) {
            playerAffected.setCondition(CONDITION_DEAD, 0);
            pAudioPlayer.playUISound(SoundId.SOUND_gong);
        } else if (pParty.uCurrentDayOfMonth == 4 || pParty.uCurrentDayOfMonth == 25) {
            playerAffected.setCondition(CONDITION_PETRIFIED, 0);
            pAudioPlayer.playUISound(SoundId.SOUND_gong);
        }
    }

    private String raiseStatPermanently(Attribute stat, int value) {
        _stats.set(stat, _stats.get(stat) + value);
        return "+" + value + " " + localization.attributeName(stat) + " " + localization.str(LstrId.LSTR_PERMANENT);
    }

    //----- (0048C855) --------------------------------------------------------
    public int getBaseMight() {
        return getBaseStat(ATTRIBUTE_MIGHT);
    }

    //----- (0048C86C) --------------------------------------------------------
    public int getBaseIntelligence() {
        return getBaseStat(ATTRIBUTE_INTELLIGENCE);
    }

    //----- (0048C883) --------------------------------------------------------
    public int getBasePersonality() {
        return getBaseStat(ATTRIBUTE_PERSONALITY);
    }

    //----- (0048C89A) --------------------------------------------------------
    public int getBaseEndurance() {
        return getBaseStat(ATTRIBUTE_ENDURANCE);
    }

    //----- (0048C8B1) --------------------------------------------------------
    public int getBaseAccuracy() {
        return getBaseStat(ATTRIBUTE_ACCURACY);
    }

    //----- (0048C8C8) --------------------------------------------------------
    public int getBaseSpeed() {
        return getBaseStat(ATTRIBUTE_SPEED);
    }

    //----- (0048C8DF) --------------------------------------------------------
    public int getBaseLuck() {
        return getBaseStat(ATTRIBUTE_LUCK);
    }

    public int getBaseStat(Attribute stat) {
        return _stats.get(stat) + getItemsBonus(stat);
    }

    //----- (0048C8F6) --------------------------------------------------------
    public int getBaseLevel() {
        return uLevel + getItemsBonus(ATTRIBUTE_LEVEL);
    }

    //----- (0048C90D) --------------------------------------------------------
    public int getActualLevel() {
        return uLevel + sLevelModifier + getMagicalBonus(ATTRIBUTE_LEVEL) + getItemsBonus(ATTRIBUTE_LEVEL);
    }

    //----- (0048C93C) --------------------------------------------------------
    public int getActualMight() {
        return getActualStat(ATTRIBUTE_MIGHT);
    }

    //----- (0048C9C2) --------------------------------------------------------
    public int getActualIntelligence() {
        return getActualStat(ATTRIBUTE_INTELLIGENCE);
    }

    //----- (0048CA3F) --------------------------------------------------------
    public int getActualPersonality() {
        return getActualStat(ATTRIBUTE_PERSONALITY);
    }

    //----- (0048CABC) --------------------------------------------------------
    public int getActualEndurance() {
        return getActualStat(ATTRIBUTE_ENDURANCE);
    }

    //----- (0048CB39) --------------------------------------------------------
    public int getActualAccuracy() {
        return getActualStat(ATTRIBUTE_ACCURACY);
    }

    //----- (0048CBB6) --------------------------------------------------------
    public int getActualSpeed() {
        return getActualStat(ATTRIBUTE_SPEED);
    }

    //----- (0048CC33) --------------------------------------------------------
    public int getActualLuck() {
        return getActualStat(ATTRIBUTE_LUCK);
    }

    //----- (new function) --------------------------------------------------------
    public int getActualStat(Attribute stat) {
        int attrValue = _stats.get(stat);
        int attrBonus = _statBonuses.get(stat);

        int uActualAge = sAgeModifier + getBaseAge();
        int uAgeingMultiplier = 100;

        for (int i = 0; i < 4; ++i) {
            if (uActualAge >= pAgeingTable[i]) { // is the character old enough to need attrib adjust
                uAgeingMultiplier = pAgingAttributeModifier[stat.value()][i];
            } else {
                break;
            }
        }

        float uConditionMult = 100.0f;
        if (conditions.hasNone(CONDITION_DEAD, CONDITION_ERADICATED, CONDITION_PETRIFIED))
            for (Condition cond : CharacterEnumFunctions.allConditions()) // accumulate all condition effects
                if (conditions.has(cond)) // weak from disease or poison ect
                    uConditionMult *= 0.01f * pConditionAttributeModifier[stat.value()][cond.value()];

        int magicBonus = getMagicalBonus(stat);
        int itemBonus = getItemsBonus(stat);

        int npcBonus = 0;
        if (stat == ATTRIBUTE_LUCK) {
            if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_FOOL))
                npcBonus += 5;
            if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_CHIMNEY_SWEEP))
                npcBonus += 20;
            if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_PSYCHIC))
                npcBonus += 10;
        }

        return (int) (uConditionMult * uAgeingMultiplier * attrValue / 100 / 100
                + magicBonus + itemBonus + attrBonus + npcBonus);
    }

    //----- (0048CCF5) --------------------------------------------------------
    public int getActualAttack(boolean onlyMainHandDmg) {
        int parbonus = getParameterBonus(getActualAccuracy()); // bonus points for steps of accuracy level
        int atkskillbonus = getSkillBonus(ATTRIBUTE_ATTACK); // bonus for skill with weapon
        int weapbonus = getItemsBonus(ATTRIBUTE_ATTACK, onlyMainHandDmg);
        return parbonus + atkskillbonus + weapbonus + getMagicalBonus(ATTRIBUTE_ATTACK) + _some_attack_bonus;
    }

    //----- (0048CD45) --------------------------------------------------------
    public int getMeleeDamageMinimal() {
        int result = getParameterBonus(getActualMight()) + getItemsBonus(ATTRIBUTE_MELEE_DMG_MIN)
                + getSkillBonus(ATTRIBUTE_MELEE_DMG_BONUS) + _melee_dmg_bonus
                + getMagicalBonus(ATTRIBUTE_MELEE_DMG_BONUS);
        return Math.max(result, 1);
    }

    //----- (0048CD90) --------------------------------------------------------
    public int getMeleeDamageMaximal() {
        int result = getParameterBonus(getActualMight()) + getItemsBonus(ATTRIBUTE_MELEE_DMG_MAX)
                + getSkillBonus(ATTRIBUTE_MELEE_DMG_BONUS) + _melee_dmg_bonus
                + getMagicalBonus(ATTRIBUTE_MELEE_DMG_BONUS);
        return Math.max(result, 1);
    }

    //----- (0048CDDB) --------------------------------------------------------
    public int calculateMeleeDamageTo(boolean ignoreSkillBonus, boolean ignoreOffhand, MonsterId uTargetActorID) {
        int mainWpnDmg = 0;
        int offHndWpnDmg = 0;

        if (isUnarmed()) { // no weapons
            mainWpnDmg = grng.random(3) + 1;
        } else {
            InventoryEntry mainHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
            if (mainHandItem.isValid()) {
                boolean addOneDice = false;
                if (mainHandItem.get().skill() == SKILL_SPEAR // using spear in two hands adds a dice roll
                        && !inventory.entry(ItemSlot.ITEM_SLOT_OFF_HAND).isValid())
                    addOneDice = true;

                mainWpnDmg = calculateMeleeDmgToEnemyWithWeapon(mainHandItem.get(), uTargetActorID, addOneDice);
            }

            if (!ignoreOffhand) {
                InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
                if (offHandItem.isValid() && !offHandItem.get().isShield())
                    offHndWpnDmg = calculateMeleeDmgToEnemyWithWeapon(offHandItem.get(), uTargetActorID, false);
            }
        }

        int dmgSum = mainWpnDmg + offHndWpnDmg;

        if (!ignoreSkillBonus) {
            int mightBonus = getParameterBonus(getActualMight());
            int mightAndSkillbonus = getSkillBonus(ATTRIBUTE_MELEE_DMG_BONUS) + mightBonus;
            dmgSum += _melee_dmg_bonus + getMagicalBonus(ATTRIBUTE_MELEE_DMG_BONUS) + mightAndSkillbonus;
        }

        return Math.max(dmgSum, 1);
    }

    //----- (0048D0B9) --------------------------------------------------------
    public int getRangedAttack() {
        InventoryEntry mainHandItem = inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);

        // blasters and charged wands
        if (mainHandItem.isValid() && (ItemEnumFunctions.isAncientWeapon(mainHandItem.get().itemId)
                || (mainHandItem.get().isWand() && mainHandItem.get().numCharges > 0))) {
            return getActualAttack(true);
        } else { // bows
            int weapbonus = getItemsBonus(ATTRIBUTE_RANGED_ATTACK) + getParameterBonus(getActualAccuracy());
            int skillbonus = getSkillBonus(ATTRIBUTE_RANGED_ATTACK) + weapbonus;
            return _ranged_atk_bonus + getMagicalBonus(ATTRIBUTE_RANGED_ATTACK) + skillbonus;
        }
    }

    public int visibleSkillCount() {
        int result = 0;
        for (Skill skill : CharacterEnumFunctions.allVisibleSkills())
            if (pActiveSkills.get(skill).exists())
                ++result;
        return result;
    }

    //----- (0048D124) --------------------------------------------------------
    public int getRangedDamageMin() {
        int weapbonus = getItemsBonus(ATTRIBUTE_RANGED_DMG_MIN);
        int skillbonus = getSkillBonus(ATTRIBUTE_RANGED_DMG_BONUS) + weapbonus;
        int result = _ranged_dmg_bonus + getMagicalBonus(ATTRIBUTE_RANGED_DMG_BONUS) + skillbonus;

        return Math.max(result, 0); // cant be less than 0
    }

    //----- (0048D191) --------------------------------------------------------
    public int getRangedDamageMax() {
        int weapbonus = getItemsBonus(ATTRIBUTE_RANGED_DMG_MAX);
        int skillbonus = getSkillBonus(ATTRIBUTE_RANGED_DMG_BONUS) + weapbonus;
        int result = _ranged_dmg_bonus + getMagicalBonus(ATTRIBUTE_RANGED_DMG_BONUS) + skillbonus;

        return Math.max(result, 0);
    }

    //----- (0048D1FE) --------------------------------------------------------
    public int calculateRangedDamageTo(MonsterId uMonsterInfoID) {
        InventoryEntry bow = inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW);
        if (!bow.isValid())
            return 0;

        ItemEnchantment itemenchant = bow.get().specialEnchantment;

        int damagefromroll = grng.randomDice(bow.get().getDamageDice(), bow.get().getDamageRoll());

        int damage = bow.get().getDamageMod() + damagefromroll; // total damage

        if (uMonsterInfoID != MonsterId.MONSTER_INVALID) { // check against bow enchantments
            if (itemenchant == ITEM_ENCHANTMENT_UNDEAD_SLAYING // double damage vs undead
                    && supertype(uMonsterInfoID) == MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD) {
                damage *= 2;
            } else if (itemenchant == ITEM_ENCHANTMENT_DEMON_SLAYING
                    && supertype(uMonsterInfoID) == MonsterSupertype.MONSTER_SUPERTYPE_KREEGAN) { // double vs devils
                damage *= 2;
            } else if (itemenchant == ITEM_ENCHANTMENT_DRAGON_SLAYING
                    && supertype(uMonsterInfoID) == MonsterSupertype.MONSTER_SUPERTYPE_DRAGON) { // double vs dragons
                damage *= 2;
            } else if (itemenchant == ITEM_ENCHANTMENT_ELF_SLAYING
                    && supertype(uMonsterInfoID) == MonsterSupertype.MONSTER_SUPERTYPE_ELF) { // double vs elf
                damage *= 2;
            } else if (itemenchant == ITEM_ENCHANTMENT_TITAN_SLAYING
                    && supertype(uMonsterInfoID) == MonsterSupertype.MONSTER_SUPERTYPE_TITAN) { // double vs titans
                damage *= 2;
            }
        }

        return damage + getSkillBonus(ATTRIBUTE_RANGED_DMG_BONUS);
    }

    private static MonsterSupertype supertype(MonsterId monsterId) {
        return MonsterEnumFunctions.supertypeForMonsterId(monsterId);
    }

    //----- (0048D2EA) --------------------------------------------------------
    public String getMeleeDamageString() {
        int min_damage;
        int max_damage;

        InventoryEntry mainHandItem = inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);

        if (mainHandItem.isValid() && mainHandItem.get().isWand() && mainHandItem.get().numCharges > 0) {
            return localization.str(LstrId.LSTR_WAND);
        } else if (mainHandItem.isValid() && ItemEnumFunctions.isAncientWeapon(mainHandItem.get().itemId)) {
            min_damage = getItemsBonus(ATTRIBUTE_MELEE_DMG_MIN); // blasters
            max_damage = getItemsBonus(ATTRIBUTE_MELEE_DMG_MAX);
        } else {
            min_damage = getMeleeDamageMinimal(); // weapons
            max_damage = getMeleeDamageMaximal();
        }

        if (min_damage == max_damage) {
            return Integer.toString(min_damage);
        } else {
            return min_damage + " - " + max_damage;
        }
    }

    //----- (0048D396) --------------------------------------------------------
    public String getRangedDamageString() {
        int min_damage;
        int max_damage;

        InventoryEntry mainHandItem = inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);

        if (mainHandItem.isValid() && mainHandItem.get().isWand() && mainHandItem.get().numCharges > 0) {
            return localization.str(LstrId.LSTR_WAND);
        } else if (mainHandItem.isValid() && ItemEnumFunctions.isAncientWeapon(mainHandItem.get().itemId)) {
            min_damage = getItemsBonus(ATTRIBUTE_MELEE_DMG_MIN, true); // blasters
            max_damage = getItemsBonus(ATTRIBUTE_MELEE_DMG_MAX, true);
        } else {
            min_damage = getRangedDamageMin(); // weaposn
            max_damage = getRangedDamageMax();
        }

        if (max_damage > 0) {
            if (min_damage == max_damage) {
                return Integer.toString(min_damage);
            } else {
                return min_damage + " - " + max_damage;
            }
        } else {
            return "N/A"; // no bow equipped
        }
    }

    //----- (0048D45A) --------------------------------------------------------
    public boolean canTrainToNextLevel() {
        int lvl = uLevel + 1;
        int neededExp = ((lvl * (lvl - 1)) / 2 * 1000);
        return experience >= neededExp;
    }

    //----- (0048D498) --------------------------------------------------------
    public Color getExperienceDisplayColor() {
        return canTrainToNextLevel() ? colorTable.Green : colorTable.White;
    }

    //----- (0048D4B3) --------------------------------------------------------
    public int calculateIncommingDamage(DamageType dmg_type, int amount) {
        if (isImmuneTo(dmg_type))
            return 0;

        int dmg = amount;
        Optional<Attribute> resistance = ItemEnumFunctions.resistanceForDamageType(dmg_type);
        int resist_value = resistance.isPresent() ? getActualResistance(resistance.get()) : 0;

        int player_luck = getActualLuck();
        int res_rand_divider = getParameterBonus(player_luck) + resist_value + 30;

        if (getParameterBonus(player_luck) + resist_value > 0) {
            for (int i = 0; i < 4; i++) {
                if (grng.random(res_rand_divider) >= 30) {
                    dmg /= 2; // damage reduction on successful check
                } else {
                    break;
                }
            }
        }

        InventoryEntry armor = inventory.functionalEntry(ItemSlot.ITEM_SLOT_ARMOUR);
        if (dmg_type == DAMAGE_PHYSICAL && armor.isValid()) { // physical damage and wearing armour
            Skill armor_skill = armor.get().skill();

            // master and above half incoming damage
            if (armor_skill == SKILL_PLATE
                    && getActualSkillValue(SKILL_PLATE).mastery().value() >= MASTERY_MASTER.value())
                return dmg / 2;

            // grandmaster and chain damage reduce
            if (armor_skill == SKILL_CHAIN && getActualSkillValue(SKILL_CHAIN).mastery() == MASTERY_GRANDMASTER)
                return dmg * 2 / 3;
        }

        return dmg;
    }

    //----- (0048D676) --------------------------------------------------------
    public boolean isUnarmed() {
        InventoryEntry mainHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
        InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
        return !mainHandItem.isValid() && (!offHandItem.isValid() || offHandItem.get().isShield());
    }

    //----- (0048D6D0) --------------------------------------------------------
    public boolean wearsEnchantedItem(ItemEnchantment enchantment) {
        assert enchantment != ITEM_ENCHANTMENT_NULL;
        for (InventoryEntry entry : inventory.functionalEquipment())
            if (entry.get().specialEnchantment == enchantment)
                return true;
        return false;
    }

    //----- (0048D709) --------------------------------------------------------
    public boolean wearsItem(ItemId itemId) {
        assert itemId != ITEM_NULL;
        for (ItemSlot slot : ItemEnumFunctions.itemSlotsForItemType(pItemTable.items.get(itemId).type)) {
            InventoryEntry entry = inventory.functionalEntry(slot);
            if (entry.isValid() && entry.get().itemId == itemId)
                return true;
        }
        return false;
    }

    /**
     * @param itemToSteal               Item on the shop shelf, may be {@code null}.
     * @param extraStealDifficulty      Shop-specific addition to the fine and the difficulty.
     * @param reputation                Party's location reputation, higher is worse.
     * @param extraStealFine            Non-zero adds 500 to the fine.
     * @return                          Result 0 for a failed theft with no item, 1 for a failed theft that still gets
     *                                  the item, 2 for a theft nobody noticed, and the fine if caught.
     */
    //----- (0048D76C) --------------------------------------------------------
    public StealFromShopResult stealFromShop(Item itemToSteal, int extraStealDifficulty, int reputation,
                                             int extraStealFine) {
        if (itemToSteal == null || !canAct())
            return new StealFromShopResult(0, 0); // no item or cant act - no stealing

        CombinedSkillValue val = getActualSkillValue(SKILL_STEALING);
        int itemValue = itemToSteal.getValue();

        if (itemToSteal.isWeapon())
            itemValue *= 3;

        int currMaxItemValue = StealingRandomBonuses[grng.random(5)]
                + val.level() * StealingMasteryBonuses[val.mastery().value()];
        int fineIfFailed = 100 * (reputation + extraStealDifficulty) + itemValue;

        if (extraStealFine != 0)
            fineIfFailed += 500;

        if (grng.random(100) < 5)
            return new StealFromShopResult(0, fineIfFailed); // failed no item

        if (fineIfFailed <= currMaxItemValue)
            return new StealFromShopResult(2, fineIfFailed); // perfect crime

        int result = fineIfFailed - currMaxItemValue < 500 ? 1 : 0;
        return new StealFromShopResult(result, fineIfFailed);
    }

    //----- (0048D88B) --------------------------------------------------------
    public StealResult stealFromActor(int uActorID, int _steal_perm, int reputation) {
        // TODO(captainurist): returns not used - should luck attribute affect?
        Actor actroPtr = pActors.get(uActorID);

        if (!canAct()) // character cant act
            return StealResult.STEAL_BUSTED;

        if (!actroPtr.actorHasItem()) // if actor does not have an item
            actroPtr.setRandomGoldIfTheresNoItem(); // add some gold

        CombinedSkillValue stealingSkill = getActualSkillValue(SKILL_STEALING);
        int currMaxItemValue = StealingRandomBonuses[grng.random(5)]
                + stealingSkill.level() * StealingMasteryBonuses[stealingSkill.mastery().value()];
        int fineIfFailed = actroPtr.monsterInfo.level + 100 * (_steal_perm + reputation);

        if (grng.random(100) < 5 || fineIfFailed > currMaxItemValue || actroPtr.actorEnemy()) { // busted
            Actor.aggroSurroundingPeasants(uActorID, 1);
            setStatusEvent(LstrId.LSTR_S_WAS_CAUGHT_STEALING, name);
            return StealResult.STEAL_BUSTED;
        }

        int random = grng.random(100);

        if (random >= 70) { // stealing gold
            if (!actroPtr.items[3].isGold()) {
                // no gold to steal - fail
                setStatusEvent(LstrId.LSTR_S_FAILED_TO_STEAL_ANYTHING, name);
                return StealResult.STEAL_NOTHING;
            }

            int stolenGold = grng.randomDice(stealingSkill.level(),
                    goldStealingDieSidesByMastery[stealingSkill.mastery().value()]);

            if (stolenGold >= actroPtr.items[3].goldAmount) { // steal all the gold
                stolenGold = actroPtr.items[3].goldAmount;
                actroPtr.items[3].itemId = ITEM_NULL;
                actroPtr.items[3].goldAmount = 0;
            } else {
                actroPtr.items[3].goldAmount -= stolenGold; // steal some of the gold
            }

            if (stolenGold != 0) {
                pParty.partyFindsGold(stolenGold, GoldReceivePolicy.GOLD_RECEIVE_NOSHARE_SILENT);
                setStatusEvent(LstrId.LSTR_S_STOLE_D_GOLD, name, stolenGold);
            } else {
                setStatusEvent(LstrId.LSTR_S_FAILED_TO_STEAL_ANYTHING, name);
            }

            return StealResult.STEAL_SUCCESS;
        } else if (random >= 40) { // stealing an item
            Item tempItem = new Item();

            int randslot = grng.random(4);
            ItemId carriedItemId = actroPtr.carriedItemId;

            // check if we have an item to steal
            if (carriedItemId != ITEM_NULL
                    || actroPtr.items[randslot].itemId != ITEM_NULL && !actroPtr.items[randslot].isGold()) {
                if (carriedItemId != ITEM_NULL) { // load item into tempitem
                    actroPtr.carriedItemId = ITEM_NULL;
                    tempItem.itemId = carriedItemId;
                    tempItem.postGenerate(ItemSource.ITEM_SOURCE_MONSTER);
                } else {
                    tempItem = actroPtr.items[randslot].copy();
                    actroPtr.items[randslot].reset();
                    carriedItemId = tempItem.itemId;
                }

                if (carriedItemId != ITEM_NULL) {
                    setStatusEvent(LstrId.LSTR_FMT_S_STOLE_D_ITEM, name,
                            pItemTable.items.get(carriedItemId).unidentifiedName);
                    pParty.setHoldingItem(tempItem);
                    return StealResult.STEAL_SUCCESS;
                }
            }
        }

        setStatusEvent(LstrId.LSTR_S_FAILED_TO_STEAL_ANYTHING, name);
        return StealResult.STEAL_NOTHING;
    }

    //----- (0048DBB9) --------------------------------------------------------
    public void heal(int amount) {
        if (!isEradicated() && !isDead()) {
            int max_health = getMaxHealth();
            if (isZombie())
                max_health /= 2;

            health += amount;
            if (health > max_health)
                health = max_health;

            if (isUnconcious() && health > 0)
                resetCondition(CONDITION_UNCONSCIOUS);
        }
    }

    //----- (0048DC1E) --------------------------------------------------------
    public int receiveDamage(int amount, DamageType dmg_type) {
        conditions.reset(CONDITION_SLEEP); // wake up if asleep
        int recieved_dmg = calculateIncommingDamage(dmg_type, amount); // get damage
        // for no damage cheat - moved from elsewhere
        if (!engine.config.debug.NoDamage.value())
            health -= recieved_dmg; // reduce health

        if (health < 1) { // character unconscious or if too hurt - dead
            if (health + getBaseEndurance() >= 1 || pCharacterBuffs.get(CHARACTER_BUFF_PRESERVATION).active()) {
                setCondUnconsciousWithBlockCheck(0);
            } else {
                setCondDeadWithBlockCheck(0);
            }

            // break armor if health has dropped below -10 (if it's not hardened).
            if (health <= -10) {
                InventoryEntry armor = inventory.entry(ItemSlot.ITEM_SLOT_ARMOUR);
                if (armor.isValid() && !armor.get().flags.has(ItemFlag.ITEM_HARDENED))
                    armor.get().setBroken();
            }
        }

        if (recieved_dmg != 0 && canAct())
            playReaction(SpeechId.SPEECH_DAMAGED); // oww

        return recieved_dmg;
    }

    //----- (0048DCF6) --------------------------------------------------------
    public int receiveSpecialAttackEffect(MonsterSpecialAttack attType, Actor pActor) {
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_SPECIAL_ATTACK, attType);

        int statcheckbonus;
        int luckstat = getActualLuck();
        List<InventoryEntry> itemstobreaklist = new ArrayList<>();
        InventoryEntry itemtobreak = null;
        InventoryEntry itemtostealinvindex = null;

        switch (attType) {
            case SPECIAL_ATTACK_CURSE:
                statcheckbonus = getParameterBonus(getActualPersonality());
                break;

            case SPECIAL_ATTACK_WEAK:
            case SPECIAL_ATTACK_SLEEP:
            case SPECIAL_ATTACK_DRUNK:
            case SPECIAL_ATTACK_DISEASE_WEAK:
            case SPECIAL_ATTACK_DISEASE_MEDIUM:
            case SPECIAL_ATTACK_DISEASE_SEVERE:
            case SPECIAL_ATTACK_UNCONSCIOUS:
            case SPECIAL_ATTACK_AGING:
                statcheckbonus = getParameterBonus(getActualEndurance());
                break;

            case SPECIAL_ATTACK_INSANE:
            case SPECIAL_ATTACK_PARALYZED:
            case SPECIAL_ATTACK_FEAR:
                statcheckbonus = getActualResistance(ATTRIBUTE_RESIST_MIND);
                break;

            case SPECIAL_ATTACK_PETRIFIED:
                statcheckbonus = getActualResistance(ATTRIBUTE_RESIST_EARTH);
                break;

            case SPECIAL_ATTACK_POISON_WEAK:
            case SPECIAL_ATTACK_POISON_MEDIUM:
            case SPECIAL_ATTACK_POISON_SEVERE:
            case SPECIAL_ATTACK_DEAD:
            case SPECIAL_ATTACK_ERADICATED:
                statcheckbonus = getActualResistance(ATTRIBUTE_RESIST_BODY);
                break;

            case SPECIAL_ATTACK_MANA_DRAIN:
                statcheckbonus = (getParameterBonus(getActualIntelligence())
                        + getParameterBonus(getActualPersonality())) / 2;
                break;

            case SPECIAL_ATTACK_BREAK_ANY:
                // TODO(captainurist): can't break wands b/c they are not regular items. Makes little in-game sense IMO.
                for (InventoryEntry entry : inventory.entries())
                    if (ItemEnumFunctions.isRegular(entry.get().itemId) && !entry.get().isBroken())
                        itemstobreaklist.add(entry);

                if (itemstobreaklist.isEmpty())
                    return 0;

                itemtobreak = grng.randomSample(itemstobreaklist);
                statcheckbonus = itemBreakResistance(itemtobreak.get());
                break;

            case SPECIAL_ATTACK_BREAK_ARMOR:
                // TODO(captainurist): This can break a wetsuit, and this looks like vanilla behavior. But the code in
                //                     SPECIAL_ATTACK_BREAK_ANY can't break a wetsuit. Huh.
                for (InventoryEntry entry : inventory.equipment()) {
                    ItemType type = entry.get().type();
                    if (!entry.get().isBroken()
                            && (type == ItemType.ITEM_TYPE_ARMOUR || type == ItemType.ITEM_TYPE_SHIELD))
                        itemstobreaklist.add(entry);
                }

                if (itemstobreaklist.isEmpty())
                    return 0;

                itemtobreak = grng.randomSample(itemstobreaklist);
                statcheckbonus = itemBreakResistance(itemtobreak.get());
                break;

            case SPECIAL_ATTACK_BREAK_WEAPON:
                // TODO(captainurist): why doesn't this affect wands?
                for (InventoryEntry entry : inventory.equipment()) {
                    ItemType type = entry.get().type();
                    if (!entry.get().isBroken() && (type == ItemType.ITEM_TYPE_BOW
                            || type == ItemType.ITEM_TYPE_SINGLE_HANDED || type == ItemType.ITEM_TYPE_TWO_HANDED))
                        itemstobreaklist.add(entry);
                }

                if (itemstobreaklist.isEmpty())
                    return 0;

                itemtobreak = grng.randomSample(itemstobreaklist);
                statcheckbonus = itemBreakResistance(itemtobreak.get());
                break;

            case SPECIAL_ATTACK_STEAL:
                for (InventoryEntry entry : inventory.entries())
                    if (ItemEnumFunctions.isRegular(entry.get().itemId))
                        itemstobreaklist.add(entry);

                if (itemstobreaklist.isEmpty())
                    return 0;

                itemtostealinvindex = grng.randomSample(itemstobreaklist);
                statcheckbonus = getParameterBonus(getActualAccuracy());
                break;

            default:
                statcheckbonus = 0;
                break;
        }

        int savecheck = getParameterBonus(luckstat) + statcheckbonus + 30;

        if (grng.random(savecheck) >= 30) // saving throw if attacke is avoided
            return 0;

        int whichplayer = pParty.getCharacterIdInParty(this);

        switch (attType) {
            case SPECIAL_ATTACK_CURSE:
                return applyAttackCondition(CONDITION_CURSED, SoundId.SOUND_star1, whichplayer);
            case SPECIAL_ATTACK_WEAK:
                return applyAttackCondition(CONDITION_WEAK, SoundId.SOUND_star1, whichplayer);
            case SPECIAL_ATTACK_SLEEP:
                return applyAttackCondition(CONDITION_SLEEP, SoundId.SOUND_star1, whichplayer);
            case SPECIAL_ATTACK_DRUNK:
                return applyAttackCondition(CONDITION_DRUNK, SoundId.SOUND_star1, whichplayer);
            case SPECIAL_ATTACK_INSANE:
                return applyAttackCondition(CONDITION_INSANE, SoundId.SOUND_star4, whichplayer);
            case SPECIAL_ATTACK_POISON_WEAK:
                return applyAttackCondition(CONDITION_POISON_WEAK, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_POISON_MEDIUM:
                return applyAttackCondition(CONDITION_POISON_MEDIUM, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_POISON_SEVERE:
                return applyAttackCondition(CONDITION_POISON_SEVERE, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_DISEASE_WEAK:
                return applyAttackCondition(CONDITION_DISEASE_WEAK, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_DISEASE_MEDIUM:
                return applyAttackCondition(CONDITION_DISEASE_MEDIUM, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_DISEASE_SEVERE:
                return applyAttackCondition(CONDITION_DISEASE_SEVERE, SoundId.SOUND_star2, whichplayer);
            case SPECIAL_ATTACK_PARALYZED:
                return applyAttackCondition(CONDITION_PARALYZED, SoundId.SOUND_star4, whichplayer);
            case SPECIAL_ATTACK_UNCONSCIOUS:
                return applyAttackCondition(CONDITION_UNCONSCIOUS, SoundId.SOUND_star4, whichplayer);
            case SPECIAL_ATTACK_DEAD:
                return applyAttackCondition(CONDITION_DEAD, SoundId.SOUND_eradicate, whichplayer);
            case SPECIAL_ATTACK_PETRIFIED:
                return applyAttackCondition(CONDITION_PETRIFIED, SoundId.SOUND_eradicate, whichplayer);
            case SPECIAL_ATTACK_ERADICATED:
                return applyAttackCondition(CONDITION_ERADICATED, SoundId.SOUND_eradicate, whichplayer);
            case SPECIAL_ATTACK_FEAR:
                return applyAttackCondition(CONDITION_FEAR, SoundId.SOUND_star1, whichplayer);

            case SPECIAL_ATTACK_BREAK_ANY:
            case SPECIAL_ATTACK_BREAK_ARMOR:
            case SPECIAL_ATTACK_BREAK_WEAPON:
                if (!itemtobreak.get().flags.has(ItemFlag.ITEM_HARDENED)) {
                    playReaction(SpeechId.SPEECH_ITEM_BROKEN);
                    itemtobreak.get().setBroken();
                    pAudioPlayer.playUISound(SoundId.SOUND_metal_vs_metal03h);
                }
                setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
                return 1;

            case SPECIAL_ATTACK_STEAL: {
                playReaction(SpeechId.SPEECH_ITEM_BROKEN);
                int actorSlot = 0;
                if (pActor.items[0].itemId != ITEM_NULL) {
                    actorSlot = 1;
                    if (pActor.items[1].itemId != ITEM_NULL) {
                        setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
                        return 1;
                    }
                }

                pActor.items[actorSlot] = inventory.take(itemtostealinvindex);
                pAudioPlayer.playUISound(SoundId.SOUND_metal_vs_metal03h);
                setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
                return 1;
            }

            case SPECIAL_ATTACK_AGING:
                playReaction(SpeechId.SPEECH_AGING);
                ++sAgeModifier;
                pAudioPlayer.playUISound(SoundId.SOUND_eleccircle);
                setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
                return 1;

            case SPECIAL_ATTACK_MANA_DRAIN:
                playReaction(SpeechId.SPEECH_SP_DRAINED);
                mana = 0;
                pAudioPlayer.playUISound(SoundId.SOUND_eleccircle);
                setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
                return 1;

            default:
                return 0;
        }
    }

    private int applyAttackCondition(Condition condition, SoundId sound, int whichplayer) {
        setCondition(condition, 1);
        pAudioPlayer.playUISound(sound);
        setPlayerBuffAnim(SpellId.SPELL_DISEASE, whichplayer);
        return 1;
    }

    private static int itemBreakResistance(Item item) {
        return 3 * (pItemTable.items.get(item.itemId).rarity.value() + item.getDamageMod());
    }

    //----- (0048E1B5) --------------------------------------------------------
    public Duration getAttackRecoveryTime(boolean attackUsesBow) {
        InventoryEntry weapon = null;
        Duration weapon_recovery = base_recovery_times_per_weapon_type.get(SKILL_STAFF);
        if (attackUsesBow) {
            weapon = inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW);
            assert weapon.isValid();
            weapon_recovery = base_recovery_times_per_weapon_type.get(weapon.get().skill());
        } else if (isUnarmed() && getActualSkillValue(SKILL_UNARMED).level() > 0) {
            weapon_recovery = base_recovery_times_per_weapon_type.get(SKILL_UNARMED);
        } else {
            InventoryEntry mainHand = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
            if (mainHand.isValid()) {
                weapon = mainHand;
                if (weapon.get().isWand()) {
                    weapon_recovery = Spells.pSpellDatas.get(spellForWand(weapon.get().itemId))
                            .recovery_per_skill.get(MASTERY_EXPERT);
                } else {
                    weapon_recovery = base_recovery_times_per_weapon_type.get(weapon.get().skill());
                }
            }
        }

        // TODO(captainurist): I don't like this logic. We first take the weapon with larger recovery time, then apply
        //                     recovery bonuses. Should be the other way around.

        Duration shield_recovery = new Duration();
        InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
        if (offHandItem.isValid()) {
            if (offHandItem.get().isShield()) {
                Skill skill_type = offHandItem.get().skill();
                Duration shield_base_recovery = base_recovery_times_per_weapon_type.get(skill_type);
                float multiplier = getArmorRecoveryMultiplierFromSkillLevel(skill_type, 1.0f, 0, 0, 0);
                shield_recovery = shield_base_recovery.times(multiplier);
            } else {
                Duration offHandRecovery = base_recovery_times_per_weapon_type.get(offHandItem.get().skill());
                if (offHandRecovery.compareTo(weapon_recovery) > 0) {
                    weapon = offHandItem;
                    weapon_recovery = offHandRecovery;
                }
            }
        }

        Duration armour_recovery = new Duration();
        InventoryEntry armor = inventory.functionalEntry(ItemSlot.ITEM_SLOT_ARMOUR);
        if (armor.isValid()) {
            Skill armour_skill_type = armor.get().skill();
            Duration base_armour_recovery = base_recovery_times_per_weapon_type.get(armour_skill_type);
            float multiplier;

            if (armour_skill_type == SKILL_LEATHER) {
                multiplier = getArmorRecoveryMultiplierFromSkillLevel(armour_skill_type, 1.0f, 0, 0, 0);
            } else if (armour_skill_type == SKILL_CHAIN) {
                multiplier = getArmorRecoveryMultiplierFromSkillLevel(armour_skill_type, 1.0f, 0.5f, 0, 0);
            } else if (armour_skill_type == SKILL_PLATE) {
                multiplier = getArmorRecoveryMultiplierFromSkillLevel(armour_skill_type, 1.0f, 0.5f, 0.5f, 0);
            } else {
                assert armour_skill_type == SKILL_MISC && armor.get().itemId == ITEM_QUEST_WETSUIT;
                multiplier = getArmorRecoveryMultiplierFromSkillLevel(armour_skill_type, 1.0f, 1.0f, 1.0f, 1.0f);
            }

            armour_recovery = base_armour_recovery.times(multiplier);
        }

        Duration player_speed_recovery_reduction = Duration.fromTicks(getParameterBonus(getActualSpeed()));

        Duration sword_axe_bow_recovery_reduction = new Duration();
        if (weapon != null) {
            Skill skill = weapon.get().skill();
            CombinedSkillValue weaponSkill = getActualSkillValue(skill);
            if (weaponSkill.level() > 0 && (skill == SKILL_SWORD || skill == SKILL_AXE || skill == SKILL_BOW)) {
                if (weaponSkill.mastery().value() >= MASTERY_EXPERT.value())
                    sword_axe_bow_recovery_reduction = Duration.fromTicks(weaponSkill.level());
            }
        }

        boolean shooting_laser = weapon != null && weapon.get().skill() == SKILL_BLASTER;
        assert !shooting_laser || !attackUsesBow; // For blasters we expect attackUsesBow == false.

        Duration armsmaster_recovery_reduction = new Duration();
        if (!attackUsesBow && !shooting_laser) {
            CombinedSkillValue armsmasterSkill = getActualSkillValue(SKILL_ARMSMASTER);
            if (armsmasterSkill.level() > 0) {
                armsmaster_recovery_reduction = Duration.fromTicks(armsmasterSkill.level());
                if (armsmasterSkill.mastery().value() >= MASTERY_GRANDMASTER.value())
                    armsmaster_recovery_reduction = armsmaster_recovery_reduction.times(2L);
            }
        }

        Duration hasteRecoveryReduction = new Duration();
        if (pCharacterBuffs.get(CHARACTER_BUFF_HASTE).active())
            hasteRecoveryReduction = Duration.fromTicks(25);
        if (pParty.pPartyBuffs.get(PARTY_BUFF_HASTE).active())
            hasteRecoveryReduction = Duration.fromTicks(25);

        Duration weapon_enchantment_recovery_reduction = new Duration();
        if (weapon != null && (weapon.get().specialEnchantment == ITEM_ENCHANTMENT_SWIFT
                || weapon.get().specialEnchantment == ITEM_ENCHANTMENT_OF_DARKNESS
                || weapon.get().itemId == ITEM_ARTIFACT_PUCK))
            weapon_enchantment_recovery_reduction = Duration.fromTicks(20);

        Duration recovery = weapon_recovery.plus(armour_recovery).plus(shield_recovery)
                .minus(armsmaster_recovery_reduction)
                .minus(weapon_enchantment_recovery_reduction)
                .minus(hasteRecoveryReduction)
                .minus(sword_axe_bow_recovery_reduction)
                .minus(player_speed_recovery_reduction);

        Duration minRecovery;
        if (shooting_laser) {
            minRecovery = Duration.fromTicks(engine.config.gameplay.MinRecoveryBlasters.value());
        } else if (attackUsesBow) {
            minRecovery = Duration.fromTicks(engine.config.gameplay.MinRecoveryRanged.value());
        } else {
            minRecovery = Duration.fromTicks(engine.config.gameplay.MinRecoveryMelee.value());
        }

        if (recovery.compareTo(minRecovery) < 0)
            recovery = minRecovery;

        return recovery;
    }

    public int getHealth() {
        return health;
    }

    //----- (0048E4F8) --------------------------------------------------------
    public int getMaxHealth() {
        int healthPerLevel = pBaseHealthPerLevelByClass.get(classType);
        int healthByLevel = healthPerLevel * (getActualLevel() + getParameterBonus(getActualEndurance()));
        int result = uFullHealthBonus + pBaseHealthByClass.get(classType) + getSkillBonus(ATTRIBUTE_HEALTH)
                + getItemsBonus(ATTRIBUTE_HEALTH) + healthByLevel;
        return Math.max(0, result);
    }

    public int getMana() {
        return mana;
    }

    //----- (0048E565) --------------------------------------------------------
    public int getMaxMana() {
        int statBonus;
        switch (classType) {
            case CLASS_ROGUE, CLASS_SPY, CLASS_ASSASSIN, CLASS_ARCHER, CLASS_WARRIOR_MAGE, CLASS_MASTER_ARCHER,
                    CLASS_SNIPER, CLASS_SORCERER, CLASS_WIZARD, CLASS_ARCHAMGE, CLASS_LICH ->
                statBonus = getParameterBonus(getActualIntelligence());
            case CLASS_INITIATE, CLASS_MASTER, CLASS_NINJA, CLASS_PALADIN, CLASS_CRUSADER, CLASS_HERO, CLASS_VILLIAN,
                    CLASS_CLERIC, CLASS_PRIEST, CLASS_PRIEST_OF_SUN, CLASS_PRIEST_OF_MOON ->
                statBonus = getParameterBonus(getActualPersonality());
            case CLASS_HUNTER, CLASS_RANGER_LORD, CLASS_BOUNTY_HUNTER, CLASS_DRUID, CLASS_GREAT_DRUID,
                    CLASS_ARCH_DRUID, CLASS_WARLOCK -> {
                statBonus = getParameterBonus(getActualIntelligence());
                statBonus += getParameterBonus(getActualPersonality());
            }
            default -> {
                return 0;
            }
        }
        int manaByLevel = pBaseManaPerLevelByClass.get(classType) * (getActualLevel() + statBonus);
        int result = uFullManaBonus + pBaseManaByClass.get(classType) + getSkillBonus(ATTRIBUTE_MANA)
                + getItemsBonus(ATTRIBUTE_MANA) + manaByLevel;
        return Math.max(0, result);
    }

    //----- (0048E656) --------------------------------------------------------
    public int getBaseAC() {
        int result = getSkillBonus(ATTRIBUTE_AC_BONUS) + getItemsBonus(ATTRIBUTE_AC_BONUS)
                + getParameterBonus(getActualSpeed());
        return Math.max(0, result);
    }

    //----- (0048E68F) --------------------------------------------------------
    public int getActualAC() {
        int result = getSkillBonus(ATTRIBUTE_AC_BONUS) + getItemsBonus(ATTRIBUTE_AC_BONUS)
                + getParameterBonus(getActualSpeed()) + sACModifier + getMagicalBonus(ATTRIBUTE_AC_BONUS);
        return Math.max(0, result);
    }

    //----- (0048E6DC) --------------------------------------------------------
    public int getBaseAge() {
        return pParty.getPlayingTime().toYears() - uBirthYear + Time.gameStartingYear;
    }

    //----- (0048E72C) --------------------------------------------------------
    public int getActualAge() {
        return sAgeModifier + getBaseAge();
    }

    //----- (0048E73F) --------------------------------------------------------
    public int getBaseResistance(Attribute a2) {
        int racialBonus = 0;
        int resistance;

        switch (a2) {
            case ATTRIBUTE_RESIST_FIRE -> {
                resistance = sResFireBase;
                if (isRaceGoblin())
                    racialBonus = 5;
            }
            case ATTRIBUTE_RESIST_AIR -> {
                resistance = sResAirBase;
                if (isRaceGoblin())
                    racialBonus = 5;
            }
            case ATTRIBUTE_RESIST_WATER -> {
                resistance = sResWaterBase;
                if (isRaceDwarf())
                    racialBonus = 5;
            }
            case ATTRIBUTE_RESIST_EARTH -> {
                resistance = sResEarthBase;
                if (isRaceDwarf())
                    racialBonus = 5;
            }
            case ATTRIBUTE_RESIST_MIND -> {
                resistance = sResMindBase;
                if (isRaceElf())
                    racialBonus = 10;
            }
            case ATTRIBUTE_RESIST_BODY, ATTRIBUTE_RESIST_SPIRIT -> {
                resistance = sResBodyBase;
                if (isRaceHuman())
                    racialBonus = 5;
            }
            default -> {
                assert false;
                return 0;
            }
        }
        int result = getItemsBonus(a2) + racialBonus + resistance;
        if (classType == CLASS_LICH && result > 200)
            result = 200;
        return result;
    }

    //----- (0048E7D0) --------------------------------------------------------
    public int getActualResistance(Attribute resistance) {
        CombinedSkillValue leatherSkill = getActualSkillValue(SKILL_LEATHER);
        int result = NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_ENCHANTER) ? 20 : 0;

        if ((resistance == ATTRIBUTE_RESIST_FIRE || resistance == ATTRIBUTE_RESIST_AIR
                || resistance == ATTRIBUTE_RESIST_WATER || resistance == ATTRIBUTE_RESIST_EARTH)
                && leatherSkill.mastery() == MASTERY_GRANDMASTER) {
            InventoryEntry armor = inventory.functionalEntry(ItemSlot.ITEM_SLOT_ARMOUR);
            if (armor.isValid() && armor.get().skill() == SKILL_LEATHER)
                result += leatherSkill.level();
        }

        int resistanceBonus;
        switch (resistance) {
            case ATTRIBUTE_RESIST_FIRE -> resistanceBonus = sResFireBonus;
            case ATTRIBUTE_RESIST_AIR -> resistanceBonus = sResAirBonus;
            case ATTRIBUTE_RESIST_WATER -> resistanceBonus = sResWaterBonus;
            case ATTRIBUTE_RESIST_EARTH -> resistanceBonus = sResEarthBonus;
            case ATTRIBUTE_RESIST_MIND -> resistanceBonus = sResMindBonus;
            case ATTRIBUTE_RESIST_BODY, ATTRIBUTE_RESIST_SPIRIT -> resistanceBonus = sResBodyBonus;
            default -> {
                assert false;
                return 0;
            }
        }

        result += getMagicalBonus(resistance) + getBaseResistance(resistance) + resistanceBonus;
        if (classType == CLASS_LICH && result > 200)
            result = 200;
        return result;
    }

    public boolean isImmuneTo(DamageType damageType) {
        // This deviates from vanilla MM7. Vanilla zeroes damage only for a Lich, and does it for any element whose
        // resistance has reached 200, while other classes are never immune at any resistance.
        return classType == CLASS_LICH
                && (damageType == DAMAGE_MIND || damageType == DAMAGE_BODY || damageType == DAMAGE_SPIRIT);
    }

    //----- (0048E96A) --------------------------------------------------------
    public void setRecoveryTime(Duration sRecoveryTime) {
        // to avoid switching characters if endurance eliminates hit recovery
        if (sRecoveryTime.compareTo(new Duration()) <= 0)
            return;

        if (sRecoveryTime.compareTo(timeToRecovery) > 0)
            timeToRecovery = sRecoveryTime;

        if (pParty.hasActiveCharacter() && pParty.activeCharacter() == this && enchantingActiveCharacter == -1)
            pParty.switchToNextActiveCharacter();
    }

    //----- (0048E9B7) --------------------------------------------------------
    public void randomizeName() {
        if (!portraitTimePassed.isNonZero())
            name = grng.randomSample(NPCStats.pNPCStats.pNPCNames.get(uSex));
    }

    //----- (0048E9F4) --------------------------------------------------------
    public Condition getMajorConditionIdx() {
        for (Condition condition : Conditions.conditionImportancyTable())
            if (conditions.has(condition))
                return condition; // return worst condition
        return CONDITION_GOOD; // condition good
    }

    //----- (0048EA1B) --------------------------------------------------------
    public int getParameterBonus(int character_parameter) {
        int i = 0;
        while (param_to_bonus_table[i] != 0) {
            if (character_parameter >= param_to_bonus_table[i])
                break;
            ++i;
        }
        return parameter_to_bonus_value[i];
    }

    //----- (0048EA46) --------------------------------------------------------
    public int getSpecialItemBonus(ItemEnchantment enchantment) {
        for (InventoryEntry entry : inventory.functionalEquipment()) {
            Item item = entry.get();
            if (enchantment == ITEM_ENCHANTMENT_OF_RECOVERY
                    && (item.specialEnchantment == ITEM_ENCHANTMENT_OF_RECOVERY
                            || item.itemId == ITEM_ARTIFACT_ELVEN_CHAINMAIL))
                return 50;
            if (enchantment == ITEM_ENCHANTMENT_OF_FORCE && item.specialEnchantment == ITEM_ENCHANTMENT_OF_FORCE)
                return 5;
        }
        return 0;
    }

    public int getItemsBonus(Attribute attr) {
        return getItemsBonus(attr, false);
    }

    //----- (0048EAAE) --------------------------------------------------------
    public int getItemsBonus(Attribute attr, boolean getOnlyMainHandDmg) {
        Skill requiredSkill = switch (attr) {
            case ATTRIBUTE_SKILL_ALCHEMY -> SKILL_ALCHEMY;
            case ATTRIBUTE_SKILL_STEALING -> SKILL_STEALING;
            case ATTRIBUTE_SKILL_TRAP_DISARM -> SKILL_TRAP_DISARM;
            case ATTRIBUTE_SKILL_ITEM_ID -> SKILL_ITEM_ID;
            case ATTRIBUTE_SKILL_MONSTER_ID -> SKILL_MONSTER_ID;
            case ATTRIBUTE_SKILL_ARMSMASTER -> SKILL_ARMSMASTER;
            case ATTRIBUTE_SKILL_DODGE -> SKILL_DODGE;
            case ATTRIBUTE_SKILL_UNARMED -> SKILL_UNARMED;
            case ATTRIBUTE_SKILL_FIRE -> SKILL_FIRE;
            case ATTRIBUTE_SKILL_AIR -> SKILL_AIR;
            case ATTRIBUTE_SKILL_WATER -> SKILL_WATER;
            case ATTRIBUTE_SKILL_EARTH -> SKILL_EARTH;
            case ATTRIBUTE_SKILL_SPIRIT -> SKILL_SPIRIT;
            case ATTRIBUTE_SKILL_MIND -> SKILL_MIND;
            case ATTRIBUTE_SKILL_BODY -> SKILL_BODY;
            case ATTRIBUTE_SKILL_LIGHT -> SKILL_LIGHT;
            case ATTRIBUTE_SKILL_DARK -> SKILL_DARK;
            case ATTRIBUTE_SKILL_MEDITATION -> SKILL_MEDITATION;
            case ATTRIBUTE_SKILL_BOW -> SKILL_BOW;
            case ATTRIBUTE_SKILL_SHIELD -> SKILL_SHIELD;
            case ATTRIBUTE_SKILL_LEARNING -> SKILL_LEARNING;
            default -> null;
        };
        if (requiredSkill != null && !pActiveSkills.get(requiredSkill).exists())
            return 0;

        int result = 0;
        switch (attr) { // TODO(_) would be nice to move these into separate functions
            case ATTRIBUTE_RANGED_DMG_BONUS, ATTRIBUTE_RANGED_ATTACK -> {
                InventoryEntry bow = inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW);
                if (bow.isValid())
                    result = bow.get().getDamageMod();
                return result;
            }
            case ATTRIBUTE_RANGED_DMG_MIN -> {
                InventoryEntry bow = inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW);
                if (!bow.isValid())
                    return 0;
                return bow.get().getDamageMod() + bow.get().getDamageDice();
            }
            case ATTRIBUTE_RANGED_DMG_MAX -> {
                InventoryEntry bow = inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW);
                if (!bow.isValid())
                    return 0;
                return bow.get().getDamageDice() * bow.get().getDamageRoll() + bow.get().getDamageMod();
            }
            case ATTRIBUTE_LEVEL -> {
                if (!wearsEnchantedItem(ITEM_ENCHANTMENT_OF_POWER))
                    return 0;
                return 5;
            }
            case ATTRIBUTE_MELEE_DMG_MAX -> {
                if (isUnarmed())
                    return 3;

                InventoryEntry mainHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
                if (mainHandItem.isValid() && mainHandItem.get().isWeapon()) { // Not a wand.
                    int diceSides = mainHandItem.get().getDamageRoll();
                    int diceCount;
                    if (inventory.entry(ItemSlot.ITEM_SLOT_OFF_HAND).isValid()
                            || mainHandItem.get().skill() != SKILL_SPEAR) {
                        diceCount = mainHandItem.get().getDamageDice();
                    } else {
                        diceCount = mainHandItem.get().getDamageDice() + 1;
                    }
                    result = mainHandItem.get().getDamageMod() + diceCount * diceSides;
                }
                InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
                if (getOnlyMainHandDmg || !offHandItem.isValid() || !offHandItem.get().isWeapon())
                    return result;
                return result + offHandItem.get().getDamageMod()
                        + offHandItem.get().getDamageDice() * offHandItem.get().getDamageRoll();
            }
            case ATTRIBUTE_MELEE_DMG_BONUS, ATTRIBUTE_ATTACK -> {
                if (isUnarmed())
                    return 0;
                InventoryEntry mainHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
                if (mainHandItem.isValid() && mainHandItem.get().isWeapon()) // Not a wand.
                    result = mainHandItem.get().getDamageMod();
                InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
                if (getOnlyMainHandDmg || !offHandItem.isValid() || !offHandItem.get().isWeapon())
                    return result;
                return result + offHandItem.get().getDamageMod();
            }
            case ATTRIBUTE_MELEE_DMG_MIN -> {
                if (isUnarmed())
                    return 1;
                InventoryEntry mainHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
                if (mainHandItem.isValid() && mainHandItem.get().isWeapon()) { // Not a wand.
                    result = mainHandItem.get().getDamageDice() + mainHandItem.get().getDamageMod();
                    if (!inventory.entry(ItemSlot.ITEM_SLOT_OFF_HAND).isValid()
                            && mainHandItem.get().skill() == SKILL_SPEAR)
                        ++result;
                }

                InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
                if (getOnlyMainHandDmg || !offHandItem.isValid() || !offHandItem.get().isWeapon())
                    return result;
                return result + offHandItem.get().getDamageDice() + offHandItem.get().getDamageMod();
            }
            case ATTRIBUTE_MIGHT, ATTRIBUTE_INTELLIGENCE, ATTRIBUTE_PERSONALITY, ATTRIBUTE_ENDURANCE,
                    ATTRIBUTE_ACCURACY, ATTRIBUTE_SPEED, ATTRIBUTE_LUCK, ATTRIBUTE_HEALTH, ATTRIBUTE_MANA,
                    ATTRIBUTE_AC_BONUS, ATTRIBUTE_RESIST_FIRE, ATTRIBUTE_RESIST_AIR, ATTRIBUTE_RESIST_WATER,
                    ATTRIBUTE_RESIST_EARTH, ATTRIBUTE_RESIST_MIND, ATTRIBUTE_RESIST_BODY, ATTRIBUTE_RESIST_SPIRIT,
                    ATTRIBUTE_SKILL_ALCHEMY, ATTRIBUTE_SKILL_STEALING, ATTRIBUTE_SKILL_TRAP_DISARM,
                    ATTRIBUTE_SKILL_ITEM_ID, ATTRIBUTE_SKILL_MONSTER_ID, ATTRIBUTE_SKILL_ARMSMASTER,
                    ATTRIBUTE_SKILL_DODGE, ATTRIBUTE_SKILL_UNARMED, ATTRIBUTE_SKILL_FIRE, ATTRIBUTE_SKILL_AIR,
                    ATTRIBUTE_SKILL_WATER, ATTRIBUTE_SKILL_EARTH, ATTRIBUTE_SKILL_SPIRIT, ATTRIBUTE_SKILL_MIND,
                    ATTRIBUTE_SKILL_BODY, ATTRIBUTE_SKILL_LIGHT, ATTRIBUTE_SKILL_DARK, ATTRIBUTE_SKILL_MEDITATION,
                    ATTRIBUTE_SKILL_BOW, ATTRIBUTE_SKILL_SHIELD, ATTRIBUTE_SKILL_LEARNING -> {
                int[] additiveBonus = {0};
                int[] halfSkillBonus = {0};
                int[] artifactBonus = {0};
                for (InventoryEntry entry : inventory.functionalEquipment()) {
                    Item item = entry.get();
                    if (attr == ATTRIBUTE_AC_BONUS && item.isPassiveEquipment())
                        additiveBonus[0] += item.getDamageDice() + item.getDamageMod();

                    if (item.rarity() == ItemRarity.RARITY_ARTIFACT || item.rarity() == ItemRarity.RARITY_RELIC) {
                        item.getItemBonusArtifact(this, attr, artifactBonus);
                    } else if (item.standardEnchantment == attr) {
                        additiveBonus[0] += item.standardEnchantmentStrength;
                    } else {
                        item.getItemBonusSpecialEnchantment(this, attr, additiveBonus, halfSkillBonus);
                    }
                }
                return additiveBonus[0] + artifactBonus[0] + halfSkillBonus[0];
            }
            default -> {
                return 0;
            }
        }
    }

    //----- (0048F73C) --------------------------------------------------------
    public int getMagicalBonus(Attribute a2) {
        int v3 = 0;
        int v4 = 0;

        switch (a2) {
            case ATTRIBUTE_RESIST_FIRE -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_FIRE).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_FIRE).power;
            }
            case ATTRIBUTE_RESIST_AIR -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_AIR).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_AIR).power;
            }
            case ATTRIBUTE_RESIST_BODY -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_BODY).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_BODY).power;
            }
            case ATTRIBUTE_RESIST_WATER -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_WATER).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_WATER).power;
            }
            case ATTRIBUTE_RESIST_EARTH -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_EARTH).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_EARTH).power;
            }
            case ATTRIBUTE_RESIST_MIND -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_RESIST_MIND).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_RESIST_MIND).power;
            }
            case ATTRIBUTE_ATTACK, ATTRIBUTE_RANGED_ATTACK ->
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_BLESS).power; // only character effect spell in both VI and VII
            case ATTRIBUTE_MELEE_DMG_BONUS -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_HEROISM).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_HEROISM).power;
            }
            case ATTRIBUTE_MIGHT -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_STRENGTH).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_INTELLIGENCE -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_INTELLIGENCE).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_PERSONALITY -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_PERSONALITY).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_ENDURANCE -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_ENDURANCE).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_ACCURACY -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_ACCURACY).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_SPEED -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_SPEED).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_LUCK -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_LUCK).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_DAY_OF_GODS).power;
            }
            case ATTRIBUTE_AC_BONUS -> {
                v3 = pCharacterBuffs.get(CHARACTER_BUFF_STONESKIN).power;
                v4 = pParty.pPartyBuffs.get(PARTY_BUFF_STONE_SKIN).power;
            }
            default -> {}
        }
        return v3 + v4;
    }

    //----- (0048F882) --------------------------------------------------------
    public int actualSkillLevel(Skill skill) {
        if (skill == SKILL_CLUB && engine.config.gameplay.TreatClubAsMace.value())
            skill = SKILL_MACE; // Some items are loaded as clubs.

        // Vanilla returned 0 for CHARACTER_SKILL_MISC here, we return 1.
        int base = getSkillValue(skill).level();

        int bonus = 0;
        switch (skill) {
            case SKILL_STAFF, SKILL_SWORD, SKILL_DAGGER, SKILL_AXE, SKILL_SPEAR, SKILL_MACE, SKILL_BLASTER,
                    SKILL_LEATHER, SKILL_CHAIN, SKILL_PLATE -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SQUIRE))
                    bonus += 2;
            }
            case SKILL_MONSTER_ID -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_HUNTER))
                    bonus = 6;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SAGE))
                    bonus += 6;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_MONSTER_ID);
            }
            case SKILL_ARMSMASTER -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_ARMS_MASTER))
                    bonus = 2;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_WEAPONS_MASTER))
                    bonus += 3;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_ARMSMASTER);
            }
            case SKILL_STEALING -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_BURGLAR))
                    bonus = 8;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_STEALING);
            }
            case SKILL_ALCHEMY -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_HERBALIST))
                    bonus = 4;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_APOTHECARY))
                    bonus += 8;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_ALCHEMY);
            }
            case SKILL_LEARNING -> bonus += getItemsBonus(ATTRIBUTE_SKILL_LEARNING);
            case SKILL_UNARMED -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_MONK))
                    bonus = 2;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_UNARMED);
            }
            case SKILL_DODGE -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_MONK))
                    bonus = 2;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_DODGE);
            }
            case SKILL_BOW -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SQUIRE))
                    bonus += 2;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_BOW);
            }
            case SKILL_SHIELD -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SQUIRE))
                    bonus += 2;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_SHIELD);
            }
            case SKILL_FIRE, SKILL_AIR, SKILL_WATER, SKILL_EARTH -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_APPRENTICE))
                    bonus = 2;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_MYSTIC))
                    bonus += 3;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SPELL_MASTER))
                    bonus += 4;
                if (classType == CLASS_WARLOCK && partyHasDragon())
                    bonus += 3;
                bonus += getItemsBonus(switch (skill) {
                    case SKILL_FIRE -> ATTRIBUTE_SKILL_FIRE;
                    case SKILL_AIR -> ATTRIBUTE_SKILL_AIR;
                    case SKILL_WATER -> ATTRIBUTE_SKILL_WATER;
                    default -> ATTRIBUTE_SKILL_EARTH;
                });
            }
            case SKILL_SPIRIT, SKILL_MIND, SKILL_BODY -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_ACOLYTE))
                    bonus = 2;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_INITIATE))
                    bonus += 3;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_PRELATE))
                    bonus += 4;
                if (classType == CLASS_WARLOCK && partyHasDragon())
                    bonus += 3;
                bonus += getItemsBonus(switch (skill) {
                    case SKILL_SPIRIT -> ATTRIBUTE_SKILL_SPIRIT;
                    case SKILL_MIND -> ATTRIBUTE_SKILL_MIND;
                    default -> ATTRIBUTE_SKILL_BODY;
                });
            }
            case SKILL_LIGHT -> bonus += getItemsBonus(ATTRIBUTE_SKILL_LIGHT);
            case SKILL_DARK -> bonus += getItemsBonus(ATTRIBUTE_SKILL_DARK);
            case SKILL_MERCHANT -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_TRADER))
                    bonus = 4;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_MERCHANT))
                    bonus += 6;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_GYPSY))
                    bonus += 3;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_DUPER))
                    bonus += 8;
            }
            case SKILL_PERCEPTION -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SCOUT))
                    bonus = 6;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_PSYCHIC))
                    bonus += 5;
            }
            case SKILL_ITEM_ID -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_SAGE))
                    bonus += 6;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_ITEM_ID);
            }
            case SKILL_MEDITATION -> bonus += getItemsBonus(ATTRIBUTE_SKILL_MEDITATION);
            case SKILL_TRAP_DISARM -> {
                if (checkHiredNPCSpeciality(NPC_PROFESSION_TINKER))
                    bonus = 4;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_LOCKSMITH))
                    bonus += 6;
                if (checkHiredNPCSpeciality(NPC_PROFESSION_BURGLAR))
                    bonus += 8;
                bonus += getItemsBonus(ATTRIBUTE_SKILL_TRAP_DISARM);
            }
            default -> {}
        }

        // Cap skill and bonus at 60.
        return Math.min(skills_max_level.get(skill), bonus + base);
    }

    public CombinedSkillValue getActualSkillValue(Skill skill) {
        int level = actualSkillLevel(skill);
        Mastery mastery = pActiveSkills.get(skill).mastery();
        if (level > 0 && mastery.value() < MASTERY_NOVICE.value())
            mastery = MASTERY_NOVICE;
        return new CombinedSkillValue(level, mastery);
    }

    //----- (0048FC00) --------------------------------------------------------
    public int getSkillBonus(Attribute a2) {
        // TODO(_): move the individual implementations to attribute classes once possible ?? check
        int armsMasterBonus = 0;
        int armmaster_skill = getActualSkillValue(SKILL_ARMSMASTER).level();
        if (armmaster_skill > 0) {
            int multiplier = 0;
            if (a2 == ATTRIBUTE_MELEE_DMG_BONUS) {
                multiplier = getMultiplierForSkillLevel(SKILL_ARMSMASTER, 0, 0, 1, 2);
            } else if (a2 == ATTRIBUTE_ATTACK) {
                multiplier = getMultiplierForSkillLevel(SKILL_ARMSMASTER, 0, 1, 1, 2);
            }
            armsMasterBonus = multiplier * armmaster_skill;
        }

        switch (a2) {
            case ATTRIBUTE_RANGED_DMG_BONUS -> {
                if (inventory.functionalEntry(ItemSlot.ITEM_SLOT_BOW).isValid()) {
                    int bowSkillLevel = getActualSkillValue(SKILL_BOW).level();
                    int multiplier = getMultiplierForSkillLevel(SKILL_BOW, 0, 0, 0, 1);
                    return multiplier * bowSkillLevel;
                }
                return 0;
            }
            case ATTRIBUTE_HEALTH -> {
                return pBaseHealthPerLevelByClass.get(classType) * getBodybuilding();
            }
            case ATTRIBUTE_MANA -> {
                return pBaseManaPerLevelByClass.get(classType) * getMeditation();
            }
            case ATTRIBUTE_AC_BONUS -> {
                boolean wearingArmor = false;
                boolean wearingLeather = false;
                int ACSum = 0;

                for (InventoryEntry item : inventory.functionalEquipment()) {
                    Skill itemSkillType = item.get().skill();
                    int currArmorSkillLevel = 0;
                    int multiplier = 0;
                    switch (itemSkillType) {
                        case SKILL_STAFF -> {
                            currArmorSkillLevel = getActualSkillValue(itemSkillType).level();
                            multiplier = getMultiplierForSkillLevel(itemSkillType, 0, 1, 1, 1);
                        }
                        case SKILL_SWORD, SKILL_SPEAR -> {
                            currArmorSkillLevel = getActualSkillValue(itemSkillType).level();
                            multiplier = getMultiplierForSkillLevel(itemSkillType, 0, 0, 0, 1);
                        }
                        case SKILL_SHIELD -> {
                            currArmorSkillLevel = getActualSkillValue(itemSkillType).level();
                            wearingArmor = true;
                            multiplier = getMultiplierForSkillLevel(itemSkillType, 1, 1, 2, 2);
                        }
                        case SKILL_LEATHER -> {
                            currArmorSkillLevel = getActualSkillValue(itemSkillType).level();
                            wearingLeather = true;
                            multiplier = getMultiplierForSkillLevel(itemSkillType, 1, 1, 2, 2);
                        }
                        case SKILL_CHAIN, SKILL_PLATE -> {
                            currArmorSkillLevel = getActualSkillValue(itemSkillType).level();
                            wearingArmor = true;
                            multiplier = getMultiplierForSkillLevel(itemSkillType, 1, 1, 1, 1);
                        }
                        default -> {}
                    }
                    ACSum += multiplier * currArmorSkillLevel;
                }

                CombinedSkillValue dodgeValue = getActualSkillValue(SKILL_DODGE);
                int multiplier = getMultiplierForSkillLevel(SKILL_DODGE, 1, 2, 3, 3);
                if (!wearingArmor && (!wearingLeather || dodgeValue.mastery() == MASTERY_GRANDMASTER))
                    ACSum += multiplier * dodgeValue.level();
                return ACSum;
            }
            case ATTRIBUTE_ATTACK -> {
                if (isUnarmed()) {
                    int unarmedSkill = getActualSkillValue(SKILL_UNARMED).level();
                    if (unarmedSkill == 0)
                        return 0;
                    int multiplier = getMultiplierForSkillLevel(SKILL_UNARMED, 1, 1, 2, 2);
                    return armsMasterBonus + multiplier * unarmedSkill;
                }
                for (InventoryEntry item : inventory.functionalEquipment()) {
                    if (item.get().isMeleeWeapon()) {
                        Skill currItemSkillType = item.get().skill();
                        int currentItemSkillLevel = getActualSkillValue(currItemSkillType).level();
                        if (currItemSkillType == SKILL_BLASTER) {
                            int multiplier = getMultiplierForSkillLevel(currItemSkillType, 1, 2, 3, 5);
                            return multiplier * currentItemSkillLevel;
                        } else if (currItemSkillType == SKILL_STAFF
                                && getActualSkillValue(SKILL_STAFF).mastery() == MASTERY_GRANDMASTER) {
                            int unarmedSkillLevel = getActualSkillValue(SKILL_UNARMED).level();
                            int multiplier = getMultiplierForSkillLevel(SKILL_UNARMED, 1, 1, 2, 2);
                            return multiplier * unarmedSkillLevel + armsMasterBonus + currentItemSkillLevel;
                        } else {
                            return armsMasterBonus + currentItemSkillLevel;
                        }
                    }
                }
                return 0;
            }
            case ATTRIBUTE_RANGED_ATTACK -> {
                for (InventoryEntry item : inventory.functionalEquipment()) {
                    if (item.get().isWeapon()) {
                        Skill currentItemSkillType = item.get().skill();
                        int currentItemSkillLevel = getActualSkillValue(currentItemSkillType).level();
                        if (currentItemSkillType == SKILL_BOW) {
                            int multiplier = getMultiplierForSkillLevel(SKILL_BOW, 1, 1, 1, 1);
                            return multiplier * currentItemSkillLevel;
                        } else if (currentItemSkillType == SKILL_BLASTER) {
                            int multiplier = getMultiplierForSkillLevel(SKILL_BLASTER, 1, 2, 3, 5);
                            return multiplier * currentItemSkillLevel;
                        }
                    }
                }
                return 0;
            }
            case ATTRIBUTE_MELEE_DMG_BONUS -> {
                if (isUnarmed()) {
                    int unarmedSkillLevel = getActualSkillValue(SKILL_UNARMED).level();
                    if (unarmedSkillLevel == 0)
                        return 0;
                    int multiplier = getMultiplierForSkillLevel(SKILL_UNARMED, 0, 1, 2, 2);
                    return multiplier * unarmedSkillLevel;
                }
                for (InventoryEntry item : inventory.functionalEquipment()) {
                    if (item.get().isMeleeWeapon()) {
                        Skill currItemSkillType = item.get().skill();
                        int currItemSkillLevel = getActualSkillValue(currItemSkillType).level();
                        switch (currItemSkillType) {
                            case SKILL_STAFF -> {
                                if (getActualSkillValue(SKILL_STAFF).mastery().value() >= MASTERY_GRANDMASTER.value()
                                        && getActualSkillValue(SKILL_UNARMED).level() > 0) {
                                    int unarmedSkillLevel = getActualSkillValue(SKILL_UNARMED).level();
                                    int multiplier = getMultiplierForSkillLevel(SKILL_UNARMED, 0, 1, 2, 2);
                                    return multiplier * unarmedSkillLevel;
                                } else {
                                    return armsMasterBonus;
                                }
                            }
                            case SKILL_DAGGER -> {
                                int multiplier = getMultiplierForSkillLevel(SKILL_DAGGER, 0, 0, 0, 1);
                                return armsMasterBonus + multiplier * currItemSkillLevel;
                            }
                            case SKILL_SWORD -> {
                                int multiplier = getMultiplierForSkillLevel(SKILL_SWORD, 0, 0, 0, 0);
                                return armsMasterBonus + multiplier * currItemSkillLevel;
                            }
                            case SKILL_MACE, SKILL_SPEAR -> {
                                int multiplier = getMultiplierForSkillLevel(currItemSkillType, 0, 1, 1, 1);
                                return armsMasterBonus + multiplier * currItemSkillLevel;
                            }
                            case SKILL_AXE -> {
                                int multiplier = getMultiplierForSkillLevel(SKILL_AXE, 0, 0, 1, 1);
                                return armsMasterBonus + multiplier * currItemSkillLevel;
                            }
                            default -> {}
                        }
                    }
                }
                return 0;
            }
            default -> {
                assert false;
                return 0;
            }
        }
    }

    //----- (00490109) --------------------------------------------------------
    public Race getRace() {
        // faces are:  0  1  2  3   human males
        //             4  5  6  7   human females
        //                   8  9   elf males
        //                  10 11   elf females
        //                  12 13   dwarf males
        //                  14 15   dwarf females
        //                  16 17   goblin males
        //                  18 19   goblin females
        //                     20   lich male
        //                     21   lich female
        //                     22   underwater suits (unused)
        //                     23   zombie male
        //                     24   zombie female
        if (uCurrentFace <= 7) {
            return RACE_HUMAN;
        } else if (uCurrentFace <= 11) {
            return RACE_ELF;
        } else if (uCurrentFace <= 15) {
            return RACE_DWARF;
        } else if (uCurrentFace <= 19) {
            return RACE_GOBLIN;
        } else {
            return RACE_HUMAN;
        }
    }

    public String getRaceName() {
        return localization.str(switch (getRace()) {
            case RACE_HUMAN -> LstrId.LSTR_RACE_HUMAN;
            case RACE_ELF -> LstrId.LSTR_RACE_ELF;
            case RACE_GOBLIN -> LstrId.LSTR_RACE_GOBLIN;
            case RACE_DWARF -> LstrId.LSTR_RACE_DWARF;
        });
    }

    private Sex sexByVoiceId() {
        return switch (uVoiceID) {
            case 0, 1, 2, 3, 8, 9, 12, 13, 16, 17, 20, 23 -> SEX_MALE;
            case 4, 5, 6, 7, 10, 11, 14, 15, 18, 19, 21, 24 -> SEX_FEMALE;
            default -> null;
        };
    }

    //----- (00490141) --------------------------------------------------------
    public Sex getSexByVoice() {
        Sex sex = sexByVoiceId();
        assert sex != null;
        return sex != null ? sex : SEX_MALE;
    }

    public BodyType bodyType() {
        boolean male = getSexByVoice() == SEX_MALE;
        if (getRace() == RACE_DWARF) {
            return male ? BODY_TYPE_DWARF_MALE : BODY_TYPE_DWARF_FEMALE;
        } else {
            return male ? BODY_TYPE_HUMAN_MALE : BODY_TYPE_HUMAN_FEMALE;
        }
    }

    //----- (00490188) --------------------------------------------------------
    public void setInitialStats() {
        Race race = getRace();
        for (Attribute stat : CharacterEnumFunctions.allStatAttributes())
            _stats.set(stat, StatTable[race.value()][stat.value()].uBaseValue());
    }

    //----- (004901FC) --------------------------------------------------------
    public void setSexByVoice() {
        Sex sex = sexByVoiceId();
        assert sex != null;
        if (sex != null)
            uSex = sex;
    }

    //----- (0049024A) --------------------------------------------------------
    public void changeClass(CharacterClass classType) {
        this.classType = classType;
        uLevel = 1;
        experience = 251L + grng.random(100);
        uBirthYear = 1147 - grng.random(6);

        for (Skill i : CharacterEnumFunctions.allVisibleSkills()) {
            if (pSkillAvailabilityPerClass.get(classType.value() / 4).get(i) != SkillAffinity.SKILL_AFFINITY_PRIMARY) {
                setSkillValue(i, new CombinedSkillValue());
            } else {
                setSkillValue(i, CombinedSkillValue.novice());
            }
        }

        health = getMaxHealth();
        mana = getMaxMana();
    }

    //----- (004903C9) --------------------------------------------------------
    public Skill getSkillIdxByOrder(int order) {
        boolean canBeInactive;
        SkillAffinity requiredValue;
        int offset;

        if (order <= 1) {
            canBeInactive = false;
            requiredValue = SkillAffinity.SKILL_AFFINITY_PRIMARY;
            offset = 0;
        } else if (order <= 3) {
            canBeInactive = false;
            requiredValue = SkillAffinity.SKILL_AFFINITY_AVAILABLE;
            offset = 2;
        } else if (order <= 12) {
            canBeInactive = true;
            requiredValue = SkillAffinity.SKILL_AFFINITY_AVAILABLE;
            offset = 4;
        } else {
            return SKILL_INVALID;
        }

        int counter = 0;
        for (Skill i : CharacterEnumFunctions.allVisibleSkills()) {
            if ((pActiveSkills.get(i).exists() || canBeInactive)
                    && pSkillAvailabilityPerClass.get(classType.value() / 4).get(i) == requiredValue) {
                if (counter == order - offset)
                    return i;
                ++counter;
            }
        }

        return SKILL_INVALID;
    }

    //----- (0049048D) --------------------------------------------------------
    public void decreaseAttribute(Attribute eAttribute) {
        CharacterCreationAttributeProps statProps = StatTable[getRace().value()][eAttribute.value()];
        int pBaseValue = statProps.uBaseValue();
        int pDroppedStep = statProps.uDroppedStep();
        int uMinValue = pBaseValue - 2;
        int pStep = statProps.uBaseStep();
        int value = _stats.get(eAttribute);
        if (value <= pBaseValue)
            pStep = pDroppedStep;
        if (value - pStep >= uMinValue)
            _stats.set(eAttribute, value - pStep);
    }

    //----- (004905F5) --------------------------------------------------------
    public void increaseAttribute(Attribute eAttribute) {
        CharacterCreationAttributeProps statProps = StatTable[getRace().value()][eAttribute.value()];
        int maxValue = statProps.uMaxValue();
        int baseStep = statProps.uBaseStep();
        int baseValue = statProps.uBaseValue();
        int droppedStep = statProps.uDroppedStep();
        int value = _stats.get(eAttribute);
        if (value < baseValue) {
            int tmp = baseStep;
            baseStep = droppedStep;
            droppedStep = tmp;
        }
        if (characterCreationGetUnspentAttributePointCount() >= droppedStep && baseStep + value <= maxValue)
            _stats.set(eAttribute, value + baseStep);
    }

    //----- (0049070F) --------------------------------------------------------
    public void resetTempBonuses() {
        // this is also used during party rest and heal so only buffs and bonuses are reset
        sLevelModifier = 0;
        sACModifier = 0;
        _statBonuses.fill(0);
        sResFireBonus = 0;
        sResAirBonus = 0;
        sResWaterBonus = 0;
        sResEarthBonus = 0;
        sResPhysicalBonus = 0;
        sResMagicBonus = 0;
        sResSpiritBonus = 0;
        sResMindBonus = 0;
        sResBodyBonus = 0;
        sResLightBonus = 0;
        sResDarkBonus = 0;
        _ranged_dmg_bonus = 0;
        _ranged_atk_bonus = 0;
        _melee_dmg_bonus = 0;
        _some_attack_bonus = 0;
        _mana_related = 0;
        uFullManaBonus = 0;
        _health_related = 0;
        uFullHealthBonus = 0;
    }

    //----- (004907E7) --------------------------------------------------------
    public Color getStatColor(Attribute uStat) {
        int base_attribute_value = StatTable[getRace().value()][uStat.value()].uBaseValue();

        int attribute_value = _stats.get(uStat);
        if (attribute_value == base_attribute_value) {
            return colorTable.White;
        } else if (attribute_value > base_attribute_value) {
            return colorTable.Green;
        } else {
            return colorTable.Scarlet;
        }
    }

    //----- (004908A8) --------------------------------------------------------
    public boolean discardConditionIfLastsLongerThan(Condition uCondition, Time time) {
        if (conditions.has(uCondition) && time.compareTo(conditions.get(uCondition)) < 0) {
            conditions.reset(uCondition);
            return true;
        } else {
            return false;
        }
    }

    //----- (00490EEE) --------------------------------------------------------
    public MerchantPhrase selectPhrasesTransaction(Item pItem, HouseType building_type, HouseId houseId,
                                                   ShopScreen ShopMenuType) {
        // TODO(_): probably move this somewhere else, not really Character:: stuff
        int merchantLevel = getActualSkillValue(SKILL_MERCHANT).level();
        ItemId idemId = pItem.itemId;
        ItemType equipType = pItem.type();
        int itemValue = pItem.getValue();
        boolean isArtifact = idemId.value() >= ITEM_ARTIFACT_HERMES_SANDALS.value();

        switch (building_type) {
            case HOUSE_TYPE_WEAPON_SHOP:
                if (isArtifact)
                    return MerchantPhrase.MERCHANT_PHRASE_INVALID_ACTION;
                if (!ItemEnumFunctions.isWeapon(equipType))
                    return MerchantPhrase.MERCHANT_PHRASE_INCOMPATIBLE_ITEM;
                break;
            case HOUSE_TYPE_ARMOR_SHOP:
                if (isArtifact)
                    return MerchantPhrase.MERCHANT_PHRASE_INVALID_ACTION;
                if (!ItemEnumFunctions.isArmor(equipType))
                    return MerchantPhrase.MERCHANT_PHRASE_INCOMPATIBLE_ITEM;
                break;
            case HOUSE_TYPE_MAGIC_SHOP:
                if (isArtifact)
                    return MerchantPhrase.MERCHANT_PHRASE_INVALID_ACTION;
                if (pItem.skill() != SKILL_MISC)
                    return MerchantPhrase.MERCHANT_PHRASE_INCOMPATIBLE_ITEM;
                break;
            case HOUSE_TYPE_ALCHEMY_SHOP:
                if (isArtifact && !ItemEnumFunctions.isRecipe(idemId))
                    return MerchantPhrase.MERCHANT_PHRASE_INVALID_ACTION;
                if (equipType != ItemType.ITEM_TYPE_REAGENT && equipType != ItemType.ITEM_TYPE_POTION
                        && equipType != ItemType.ITEM_TYPE_MESSAGE_SCROLL)
                    return MerchantPhrase.MERCHANT_PHRASE_INCOMPATIBLE_ITEM;
                break;
            default:
                assert false;
                break;
        }
        if (pItem.isStolen())
            return MerchantPhrase.MERCAHNT_PHRASE_STOLEN_ITEM;

        float multiplier = houseTable.get(houseId).fPriceMultiplier;
        int price = switch (ShopMenuType) {
            case SHOP_SCREEN_BUY -> PriceCalculator.itemBuyingPriceForPlayer(this, itemValue, multiplier);
            case SHOP_SCREEN_SELL -> PriceCalculator.itemSellingPriceForPlayer(this, pItem, multiplier);
            case SHOP_SCREEN_IDENTIFY -> PriceCalculator.itemIdentificationPriceForPlayer(this, multiplier);
            case SHOP_SCREEN_REPAIR -> PriceCalculator.itemRepairPriceForPlayer(this, itemValue, multiplier);
            default -> {
                assert false;
                yield 0;
            }
        };
        if (merchantLevel != 0) {
            if (price == itemValue) {
                return MerchantPhrase.MERCHANT_PHRASE_PRICE_HAGGLE_TO_ACTUAL_PRICE;
            } else {
                return MerchantPhrase.MERCHANT_PHRASE_PRICE_HAGGLE;
            }
        } else {
            return MerchantPhrase.MERCHANT_PHRASE_PRICE;
        }
    }

    //----- (0049107D) --------------------------------------------------------
    public int getBodybuilding() {
        int multiplier = getMultiplierForSkillLevel(SKILL_BODYBUILDING, 1, 2, 3, 5);
        return multiplier * getActualSkillValue(SKILL_BODYBUILDING).level();
    }

    //----- (004910A8) --------------------------------------------------------
    public int getMeditation() {
        int multiplier = getMultiplierForSkillLevel(SKILL_MEDITATION, 1, 2, 3, 5);
        return multiplier * getActualSkillValue(SKILL_MEDITATION).level();
    }

    //----- (004910D3) --------------------------------------------------------
    public boolean canIdentify(Item item) {
        CombinedSkillValue val = getActualSkillValue(SKILL_ITEM_ID);
        int multiplier = getMultiplierForSkillLevel(SKILL_ITEM_ID, 1, 2, 3, 5);

        if (checkHiredNPCSpeciality(NPC_PROFESSION_SCHOLAR) || val.mastery() == MASTERY_GRANDMASTER) // always identify
            return true;

        // check item level against skill
        return multiplier * val.level() >= pItemTable.items.get(item.itemId).identifyAndRepairDifficulty;
    }

    //----- (00491151) --------------------------------------------------------
    public boolean canRepair(Item item) {
        CombinedSkillValue val = getActualSkillValue(SKILL_REPAIR);
        int multiplier = getMultiplierForSkillLevel(SKILL_REPAIR, 1, 2, 3, 5);

        // TODO(Nik-RE-dev): is check for boots correct?
        if (checkHiredNPCSpeciality(NPC_PROFESSION_SMITH) && item.isWeapon()
                || checkHiredNPCSpeciality(NPC_PROFESSION_ARMORER) && item.isArmor()
                || checkHiredNPCSpeciality(NPC_PROFESSION_ALCHEMIST)
                        && item.type().value() >= ItemType.ITEM_TYPE_BOOTS.value())
            return true; // check against hired help

        if (val.mastery() == MASTERY_GRANDMASTER) // gm repair
            return true;

        // check item level against skill
        return multiplier * val.level() >= pItemTable.items.get(item.itemId).identifyAndRepairDifficulty;
    }

    //----- (0049125A) --------------------------------------------------------
    public int getPerception() {
        int multiplier = getMultiplierForSkillLevel(SKILL_PERCEPTION, 1, 2, 3, 5);
        if (getActualSkillValue(SKILL_PERCEPTION).mastery() == MASTERY_GRANDMASTER)
            return 10000;
        return multiplier * getActualSkillValue(SKILL_PERCEPTION).level();
    }

    //----- (004912B0) --------------------------------------------------------
    public int getDisarmTrap() {
        int multiplier = getMultiplierForSkillLevel(SKILL_TRAP_DISARM, 1, 2, 3, 5);
        if (getActualSkillValue(SKILL_TRAP_DISARM).mastery() == MASTERY_GRANDMASTER)
            return 10000;
        if (wearsEnchantedItem(ITEM_ENCHANTMENT_OF_THIEVERY))
            multiplier++;
        return multiplier * getActualSkillValue(SKILL_TRAP_DISARM).level();
    }

    /** Get percentage bonus for character EXP received. */
    //----- (00491317) --------------------------------------------------------
    public int learningPercent() {
        // The in-game descriptions of Scholar, Teacher and Instructor promise a flat 5%, 10% and 15% experience
        // bonus. Vanilla MM7 adds them to the Learning level instead, so a character without Learning also gets the
        // starting 9%, and a Teacher alone gives 19%. Vanilla MM6 adds Teacher and Instructor to the percent
        // directly and gives the 9% only with the skill, so a Teacher alone gives 10%. Vanilla MM6 also has a bug
        // where it never applies the Scholar's bonus. OE gives the flat bonuses the descriptions promise.
        int bonus = 0;
        if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_TEACHER))
            bonus += 10;
        if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_INSTRUCTOR))
            bonus += 15;
        if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_SCHOLAR))
            bonus += 5;

        int skillLevel = getActualSkillValue(SKILL_LEARNING).level();
        if (skillLevel != 0) {
            int multiplier = getMultiplierForSkillLevel(SKILL_LEARNING, 1, 2, 3, 5);
            bonus += multiplier * skillLevel + 9;
        }

        return bonus;
    }

    //----- (00492700) --------------------------------------------------------
    public boolean hasSkill(Skill skill) {
        if (pActiveSkills.get(skill).exists())
            return true;
        // TODO(captainurist): this doesn't belong to a getter!!!
        engine._statusBar.setEvent(LstrId.LSTR_S_DOES_NOT_HAVE_THE_SKILL, name);
        return false;
    }

    //----- (00492C0B) --------------------------------------------------------
    public boolean canAct() {
        return !(isAsleep() || isParalyzed() || isUnconcious() || isDead() || isPetrified() || isEradicated());
    }

    //----- (00492C40) --------------------------------------------------------
    public boolean canSteal() {
        return getActualSkillValue(SKILL_STEALING).level() != 0;
    }

    //----- (00492C4E) --------------------------------------------------------
    public boolean canEquipRaceAndAlignmentCheck(ItemId uItemID) {
        return switch (uItemID) {
            case ITEM_RELIC_ETHRICS_STAFF, ITEM_RELIC_OLD_NICK, ITEM_RELIC_TWILIGHT -> pParty.isPartyEvil();
            case ITEM_RELIC_TALEDONS_HELM, ITEM_RELIC_JUSTICE -> pParty.isPartyGood();
            case ITEM_ARTIFACT_ELFBANE -> isRaceGoblin();
            case ITEM_ARTIFACT_MINDS_EYE -> isRaceHuman();
            case ITEM_ARTIFACT_ELVEN_CHAINMAIL -> isRaceElf();
            case ITEM_ARTIFACT_FORGE_GAUNTLETS -> isRaceDwarf();
            case ITEM_ARTIFACT_HEROS_BELT -> isMale();
            case ITEM_ARTIFACT_LADYS_ESCORT -> isFemale();
            case ITEM_QUEST_WETSUIT -> nothingOrJustBlastersEquipped();
            default -> true;
        };
    }

    // TODO(captainurist): make `blockable` a bool, which is what callers already pass as 0 and 1. The
    //                     SetCond*WithBlockCheck wrappers below are only ever called with false.
    /**
     * Does nothing if the character already has the condition, or if {@code blockable} is set and Protection from
     * Magic or a worn item wards it off. Setting Zombie swaps in the zombie face and voice, and a Lich must not get
     * it.
     *
     * @param condition                 Condition to set.
     * @param blockable                 Whether Protection from Magic and worn items can block the condition.
     */
    //----- (00492D65) --------------------------------------------------------
    public void setCondition(Condition condition, int blockable) {
        if (conditions.has(condition)) // cant get the same condition twice
            return;

        if (blockable != 0 && Conditions.blockCondition(this, condition))
            return;

        switch (condition) { // conditions noises
            case CONDITION_CURSED -> playReaction(SpeechId.SPEECH_CURSED);
            case CONDITION_WEAK -> playReaction(SpeechId.SPEECH_WEAK);
            case CONDITION_FEAR -> playReaction(SpeechId.SPEECH_FEAR);
            case CONDITION_DRUNK -> playReaction(SpeechId.SPEECH_DRUNK);
            case CONDITION_INSANE -> playReaction(SpeechId.SPEECH_INSANE);
            case CONDITION_POISON_WEAK, CONDITION_POISON_MEDIUM, CONDITION_POISON_SEVERE ->
                    playReaction(SpeechId.SPEECH_POISONED);
            case CONDITION_DISEASE_WEAK, CONDITION_DISEASE_MEDIUM, CONDITION_DISEASE_SEVERE ->
                    playReaction(SpeechId.SPEECH_DISEASED);
            case CONDITION_UNCONSCIOUS -> {
                playReaction(SpeechId.SPEECH_UNCONSCIOUS);
                if (health > 0)
                    health = 0;
            }
            case CONDITION_DEAD -> {
                playReaction(SpeechId.SPEECH_DEAD);
                if (health > 0)
                    health = 0;
                if (mana > 0)
                    mana = 0;
            }
            case CONDITION_PETRIFIED -> playReaction(SpeechId.SPEECH_PETRIFIED);
            case CONDITION_ERADICATED -> {
                playReaction(SpeechId.SPEECH_ERADICATED);
                if (health > 0)
                    health = 0;
                if (mana > 0)
                    mana = 0;
            }
            case CONDITION_ZOMBIE -> {
                assert classType != CLASS_LICH;

                uPrevFace = uCurrentFace;
                uPrevVoiceID = uVoiceID;

                if (isMale()) {
                    uCurrentFace = 23;
                    uVoiceID = 23;
                } else {
                    uCurrentFace = 24;
                    uVoiceID = 24;
                }
                UIGame.gameUIReloadPlayerPortraits(characterIndex(), uCurrentFace);

                playReaction(SpeechId.SPEECH_CHEATED_DEATH);
            }
            default -> {} // nosound
        }

        int playersBefore = 0;
        for (OeCharacter character : pParty.pCharacters) // count active players before activating condition
            playersBefore += character.canAct() ? 1 : 0;

        conditions.set(condition, pParty.getPlayingTime()); // set condition

        int playersAfter = 0;
        OeCharacter remainingPlayer = null;
        for (OeCharacter character : pParty.pCharacters) {
            if (character.canAct()) {
                remainingPlayer = character;
                playersAfter++;
            }
        }

        if (playersBefore == 2 && playersAfter == 1) // if was 2 and now down to 1 - "its just you and me now"
            remainingPlayer.playReaction(SpeechId.SPEECH_LAST_MAN_STANDING);
    }

    /**
     * Clears a condition. For Zombie, also restores the character's original face and voice. Does nothing if the
     * character doesn't have the condition.
     *
     * @param condition                 Condition to clear.
     */
    public void resetCondition(Condition condition) {
        if (!conditions.has(condition))
            return;

        conditions.reset(condition);

        if (condition == CONDITION_ZOMBIE) {
            uCurrentFace = uPrevFace;
            uVoiceID = uPrevVoiceID;
            UIGame.gameUIReloadPlayerPortraits(characterIndex(), uCurrentFace);
        }
    }

    /**
     * Clears every condition through {@link #resetCondition}, so a cured zombie gets its original face and voice
     * back.
     */
    public void resetAllConditions() {
        for (Condition condition : CharacterEnumFunctions.allConditions())
            resetCondition(condition);
    }

    public boolean isClass(CharacterClass class_type) {
        return isClass(class_type, true);
    }

    //----- (0049327B) --------------------------------------------------------
    public boolean isClass(CharacterClass class_type, boolean check_honorary) {
        if (classType == class_type)
            return true;

        if (!check_honorary)
            return false;

        switch (class_type) { // TODO(captainurist): just implement properly?
            case CLASS_PRIEST_OF_SUN:
                return _achievedAwardsBits.test(AwardId.AWARD_PROMOTION_PRIEST_OF_LIGHT_HONORARY);
            case CLASS_PRIEST_OF_MOON:
                return _achievedAwardsBits.test(AwardId.AWARD_PROMOTION_PRIEST_OF_DARK_HONORARY);
            case CLASS_ARCHAMGE:
                return _achievedAwardsBits.test(AwardId.AWARD_PROMOTION_ARCHMAGE_HONORARY);
            case CLASS_LICH:
                return _achievedAwardsBits.test(AwardId.AWARD_PROMOTION_LICH_HONORARY);
            default:
                assert false;
                return false;
        }
    }

    public void playReaction(SpeechId speech) {
        playReaction(speech, 0);
    }

    //----- (004948B1) --------------------------------------------------------
    public void playReaction(SpeechId speech, int a3) {
        int speechCount = 0;
        int portraitCount = 0;
        SoundId pickedSoundID = SoundId.SOUND_Invalid;

        if (engine.config.settings.VoiceLevel.value() > 0) {
            for (int variant : speechVariants.get(speech))
                if (variant != 0)
                    speechCount++;
            if (speechCount != 0) {
                // TODO(captainurist): roll the sound from speechSounds(speech).
                int pickedVariant = speechVariants.get(speech)[vrng.random(speechCount)];
                int numberOfSubvariants = byte_4ECF08[pickedVariant - 1][uVoiceID];
                if (numberOfSubvariants > 0) {
                    pickedSoundID = speechSound(pickedVariant, uVoiceID, vrng.random(numberOfSubvariants));
                    pAudioPlayer.playSound(pickedSoundID, SoundPlaybackMode.SOUND_MODE_PID,
                            new Pid(ObjectType.OBJECT_Character, characterIndex()));
                }
            }
        }

        for (PortraitId portrait : portraitVariants.get(speech))
            if (portrait != PORTRAIT_INVALID)
                portraitCount++;
        if (portraitCount != 0) {
            PortraitId newPortrait = portraitVariants.get(speech)[vrng.random(portraitCount)];
            Duration expressionDuration = new Duration();
            if (newPortrait == PORTRAIT_TALK && pickedSoundID != SoundId.SOUND_Invalid) {
                expressionDuration = Duration.fromRealtimeMilliseconds(
                        (long) (1000 * pAudioPlayer.getSoundLength(pickedSoundID)));
            }
            playEmotion(newPortrait, expressionDuration);
        }
    }

    /**
     * There are at most six: a speech has room for three variants, and a voice for two clips of each.
     *
     * @param speech                    Speech the character would say.
     * @return                          Every sound this character's voice can play for the speech.
     */
    public List<SoundId> speechSounds(SpeechId speech) {
        List<SoundId> result = new ArrayList<>();
        for (int variant : speechVariants.get(speech)) {
            if (variant == 0)
                continue;
            for (int subvariant = 0; subvariant < byte_4ECF08[variant - 1][uVoiceID]; subvariant++)
                result.add(speechSound(variant, uVoiceID, subvariant));
        }
        return result;
    }

    private static SoundId speechSound(int variant, int voiceId, int subvariant) {
        return SoundId.of(subvariant + 2 * (variant + 50 * voiceId) + 4998);
    }

    //----- (00494A25) --------------------------------------------------------
    public void playEmotion(PortraitId newPortrait, Duration duration) {
        // 38 - sparkles 1 character?

        if (portrait == PORTRAIT_DEAD || portrait == PORTRAIT_ERADICATED) {
            return; // no react
        } else if (portrait == PORTRAIT_PETRIFIED && newPortrait != PORTRAIT_WAKE_UP) {
            return; // no react
        } else if (!(portrait == PORTRAIT_SLEEP && newPortrait == PORTRAIT_WAKE_UP)) {
            if (portrait.value() >= PORTRAIT_CURSED.value() && portrait.value() <= PORTRAIT_UNCONSCIOUS.value()
                    && portrait != PORTRAIT_POISONED
                    && !(newPortrait == PORTRAIT_DMGRECVD_MINOR
                            || newPortrait == PORTRAIT_DMGRECVD_MODERATE
                            || newPortrait == PORTRAIT_DMGRECVD_MAJOR)) {
                return; // no react
            }
        }

        portraitTimePassed = new Duration();

        if (!duration.isNonZero()) {
            portraitTimeLength = pPortraitFrameTable.animationDuration(newPortrait);
            assert portraitTimeLength.isNonZero(); // animationDuration should have found the expression.
        } else {
            portraitTimeLength = duration;
        }

        if (newPortrait == PORTRAIT_TALK)
            talkAnimation.init();

        portrait = newPortrait;
    }

    //----- (004160CA) --------------------------------------------------------
    public void itemsPotionDmgBreak(int count) {
        List<InventoryEntry> entries = new ArrayList<>();
        for (InventoryEntry entry : inventory.entries())
            if (ItemEnumFunctions.isRegular(entry.get().itemId))
                entries.add(entry);

        if (entries.isEmpty())
            return;

        if (count != 0) {
            for (int i = 0; i < count; ++i) {
                Item indexbreak = entries.get(grng.random(entries.size())).get();

                if (!indexbreak.flags.has(ItemFlag.ITEM_HARDENED))
                    indexbreak.flags = indexbreak.flags.with(ItemFlag.ITEM_BROKEN);
            }
        } else {
            // break everything on eradication, item hardening doesn't help in this case.
            for (InventoryEntry entry : entries)
                entry.get().flags = entry.get().flags.with(ItemFlag.ITEM_BROKEN);
        }
    }

    //----- (004B8040) --------------------------------------------------------
    public int getConditionDaysPassed(Condition condition) {
        // PS - CHECK ?? is this the intedned behavior - RETURN NUMBER OF DAYS CONDITION HAS BEEN ACTIVE FOR
        if (!conditions.has(condition))
            return 0;

        return pParty.getPlayingTime().minus(conditions.get(condition)).days() + 1;
    }

    //----- (0043EEF3) --------------------------------------------------------
    public boolean nothingOrJustBlastersEquipped() {
        for (InventoryEntry entry : inventory.equipment())
            if (!ItemEnumFunctions.isAncientWeapon(entry.get().itemId))
                return false;
        return true;
    }

    //----- (004BE2DD) --------------------------------------------------------
    public void salesProcess(InventoryEntry entry, HouseId houseId) {
        float shop_mult = houseTable.get(houseId).fPriceMultiplier;
        int sell_price = PriceCalculator.itemSellingPriceForPlayer(this, entry.get(), shop_mult);

        // remove item and add gold
        inventory.take(entry);
        pParty.addGold(sell_price);
    }

    //----- (0048E8F5) --------------------------------------------------------
    public boolean recover(Duration dt) {
        Duration timepassed =
                dt.times(100 + getSpecialItemBonus(ITEM_ENCHANTMENT_OF_RECOVERY)).dividedBy(100);

        if (timeToRecovery.compareTo(timepassed) > 0) { // need more time till recovery
            timeToRecovery = timeToRecovery.minus(timepassed);
            return true;
        } else {
            timeToRecovery = new Duration(); // recovered

            if (!pParty.hasActiveCharacter()) // set recoverd char as active
                pParty.switchToNextActiveCharacter();

            return false;
        }
    }

    //----- (00427730) --------------------------------------------------------
    public boolean canCastSpell(int uRequiredMana) {
        if (engine.config.debug.AllMagic.value())
            return true;
        return mana >= uRequiredMana;
    }

    /**
     * @return                          This character's quick spell, or {@code SPELL_NONE} if none is set, the
     *                                  character doesn't know it, or doesn't have the mana to cast it.
     */
    public SpellId castableQuickSpell() {
        if (uQuickSpell == SpellId.SPELL_NONE || engine.config.debug.AllMagic.value())
            return uQuickSpell;
        if (!bHaveSpell.get(uQuickSpell))
            return SpellId.SPELL_NONE; // Can end up here after setting the quick spell in all magic mode.
        Skill school = skillForSpell(uQuickSpell);
        if (CastSpellInfo.isSpellFreeNow(school))
            return uQuickSpell;
        Mastery mastery = getActualSkillValue(school).mastery();
        return mana >= Spells.pSpellDatas.get(uQuickSpell).mana_per_skill.get(mastery) ? uQuickSpell
                : SpellId.SPELL_NONE;
    }

    public void spendMana(int uRequiredMana) {
        if (engine.config.debug.AllMagic.value())
            return;
        assert mana >= uRequiredMana;
        mana -= uRequiredMana; // remove mana required for spell
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSound() {
        pAudioPlayer.playUISound(SoundId.SOUND_quest);
    }

    //----- (0043EE77) --------------------------------------------------------
    public boolean hasUnderwaterSuitEquipped() {
        InventoryEntry armor = inventory.entry(ItemSlot.ITEM_SLOT_ARMOUR);
        return armor.isValid() && armor.get().itemId == ITEM_QUEST_WETSUIT;
    }

    public void onInventoryLeftClick() {
        if (current_character_screen_window != WindowType.WINDOW_CHARACTER_INVENTORY)
            return;

        Vec2i mousePos = mouse.position();
        Vec2i mouseOffset = mouse.pickedItemOffset;

        Vec2i inventoryPos = mapToInventoryGrid(mousePos.plus(mouseOffset), new Vec2i(14, 17), pParty.pPickedItem);
        // If a held item is overlapping outside the grid
        if (pParty.pPickedItem.itemId != ITEM_NULL
                && !inventory.gridRect().contains(new Recti(inventoryPos, pParty.pPickedItem.inventorySize()))) {
            pAudioPlayer.playUISound(SoundId.SOUND_error);
            return;
        }

        if (inventory.gridRect().contains(inventoryPos)) {
            if (IsEnchantingInProgress) {
                InventoryEntry enchantedItemPos = inventory.entry(inventoryPos);

                if (enchantedItemPos.isValid())
                    UICharacter.enchantItem(enchantedItemPos);

                return;
            }

            if (ptr_50C9A4_ItemToEnchant != null)
                return;

            InventoryEntry entry = inventory.entry(inventoryPos);
            if (!entry.isValid() && pParty.pPickedItem.itemId == ITEM_NULL)
                return; // nothing to do

            if (pParty.pPickedItem.itemId == ITEM_NULL) {
                // calc offsets of where on the item was clicked
                // first need index of top left corner of the item
                Vec2i corner = entry.geometry().topLeft();
                GraphicsImage texture = assets.getIcon(entry.get().getIconName());
                int itemXOffset = mousePos.x() + mouseOffset.x() - 14 - (corner.x() * 32) - itemOffset(texture.width());
                int itemYOffset = mousePos.y() + mouseOffset.y() - 17 - (corner.y() * 32) - itemOffset(texture.height());

                // pick up the item
                pParty.setHoldingItem(inventory.take(entry), new Vec2i(-itemXOffset, -itemYOffset));
            } else if (entry.isValid()) {
                // take out
                Vec2i pos = entry.geometry().topLeft();
                Item tmp = inventory.take(entry);

                // try to add where we clicked
                if (!inventory.tryAdd(pos, pParty.pPickedItem).isValid()) {
                    // try to add anywhere
                    if (!inventory.tryAdd(pParty.pPickedItem).isValid()) {
                        // failed to add, put back the old item
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        inventory.add(pos, tmp);
                        return;
                    }
                }

                pParty.takeHoldingItem();
                pParty.setHoldingItem(tmp);
            } else {
                // place picked item
                if (inventory.tryAdd(inventoryPos, pParty.pPickedItem).isValid()) {
                    pParty.takeHoldingItem();
                } else {
                    pAudioPlayer.playUISound(SoundId.SOUND_error); // Overlapping items or out of inventory space.
                }
            }
        }
    }

    //----- (004272F5) --------------------------------------------------------
    public boolean characterHitOrMiss(Actor pActor, int distancemod, int skillmod) { // PS - RETURN IF ATTACK WILL HIT
        int naturalArmor = (int) pActor.monsterInfo.ac; // actor usual armour
        int armorBuff = 0;

        if (pActor.buffs.get(ActorBuff.ACTOR_BUFF_HALVED_ARMOR).active())
            naturalArmor /= 2;

        if (pActor.buffs.get(ActorBuff.ACTOR_BUFF_HOUR_OF_POWER).active())
            armorBuff = pActor.buffs.get(ActorBuff.ACTOR_BUFF_SHIELD).power;

        if (pActor.buffs.get(ActorBuff.ACTOR_BUFF_STONESKIN).active()
                && pActor.buffs.get(ActorBuff.ACTOR_BUFF_STONESKIN).power > armorBuff)
            armorBuff = pActor.buffs.get(ActorBuff.ACTOR_BUFF_STONESKIN).power;

        int effectiveActorArmor = armorBuff + naturalArmor;

        int attBonus; // character attack bonus
        if (distancemod != 0) {
            attBonus = getRangedAttack(); // range
        } else {
            attBonus = getActualAttack(false); // melee
        }

        // positive effects to hit on attack
        int attPositiveMod = skillmod + grng.random(effectiveActorArmor + 2 * attBonus + 30);

        int attNegativeMod; // negative effects to hit on attack

        if (distancemod == 2) { // medium range
            attNegativeMod = ((effectiveActorArmor + 15) / 2) + effectiveActorArmor + 15;
        } else if (distancemod == 3) { // far range
            attNegativeMod = 2 * effectiveActorArmor + 30;
        } else { // close range
            attNegativeMod = effectiveActorArmor + 15;
        }

        return attPositiveMod > attNegativeMod; // do the pos outweight the negs
    }

    public int getMultiplierForSkillLevel(Skill uSkillType, int mult1, int mult2, int mult3, int mult4) {
        // TODO(pskelton): ?? needs changing - check behavious
        Mastery masteryLvl = getActualSkillValue(uSkillType).mastery();
        return switch (masteryLvl) {
            case MASTERY_NOVICE -> mult1;
            case MASTERY_EXPERT -> mult2;
            case MASTERY_MASTER -> mult3;
            case MASTERY_GRANDMASTER -> mult4;
            default -> 0;
        };
    }

    public int calculateMeleeDmgToEnemyWithWeapon(Item weapon, MonsterId uTargetActorID, boolean addOneDice) {
        ItemId itemId = weapon.itemId;
        int diceCount = weapon.getDamageDice();

        if (addOneDice)
            diceCount++;

        int diceSides = weapon.getDamageRoll();
        int diceResult = 0;

        for (int i = 0; i < diceCount; i++) // roll dice
            diceResult += grng.random(diceSides) + 1;

        int totalDmg = weapon.getDamageMod() + diceResult; // add modifer

        if (uTargetActorID != MonsterId.MONSTER_INVALID) { // if an actor has been provided
            ItemEnchantment enchType = weapon.specialEnchantment; // check against enchantments

            if (supertype(uTargetActorID) == MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD
                    && (enchType == ITEM_ENCHANTMENT_UNDEAD_SLAYING || itemId == ITEM_ARTIFACT_GHOULSBANE
                            || itemId == ITEM_ARTIFACT_GIBBET || itemId == ITEM_RELIC_JUSTICE)) {
                totalDmg *= 2; // double damage vs undead
            } else if (supertype(uTargetActorID) == MonsterSupertype.MONSTER_SUPERTYPE_KREEGAN
                    && (enchType == ITEM_ENCHANTMENT_DEMON_SLAYING || itemId == ITEM_ARTIFACT_GIBBET)) {
                totalDmg *= 2; // double damage vs devils
            } else if (supertype(uTargetActorID) == MonsterSupertype.MONSTER_SUPERTYPE_DRAGON
                    && (enchType == ITEM_ENCHANTMENT_DRAGON_SLAYING || itemId == ITEM_ARTIFACT_GIBBET)) {
                totalDmg *= 2; // double damage vs dragons
            } else if (supertype(uTargetActorID) == MonsterSupertype.MONSTER_SUPERTYPE_ELF
                    && (enchType == ITEM_ENCHANTMENT_ELF_SLAYING || itemId == ITEM_RELIC_OLD_NICK)) {
                totalDmg *= 2; // double damage vs elf
            } else if (supertype(uTargetActorID) == MonsterSupertype.MONSTER_SUPERTYPE_TITAN
                    && (enchType == ITEM_ENCHANTMENT_TITAN_SLAYING)) {
                totalDmg *= 2; // double damage vs titan
            }
        }

        // master dagger triple damage backstab
        // Vanilla bug: chance was fixed at 10%. Per GrayFace's documentation it
        // should scale at 1% per skill point (see issue #1721).
        CombinedSkillValue daggerSkill = getActualSkillValue(SKILL_DAGGER);
        if (daggerSkill.mastery().value() >= MASTERY_MASTER.value()
                && weapon.skill() == SKILL_DAGGER && grng.random(100) < daggerSkill.level())
            totalDmg *= 3;

        return totalDmg;
    }

    //----- (new function) --------------------------------------------------------
    public float getArmorRecoveryMultiplierFromSkillLevel(Skill armour_skill_type, float param2, float param3,
                                                          float param4, float param5) {
        Mastery mastery = getSkillValue(armour_skill_type).mastery();
        switch (mastery) {
            case MASTERY_NOVICE:
                return param2;
            case MASTERY_EXPERT:
                return param3;
            case MASTERY_MASTER:
                return param4;
            case MASTERY_GRANDMASTER:
                return param5;
            default:
                assert false;
                return 0;
        }
    }

    //----- (new function) --------------------------------------------------------
    public void setSkillReaction() {
        setPlayerBuffAnim(SpellId.BECOME_MAGIC_GUILD_MEMBER, characterIndex());
        playAwardSound();
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnim() {
        setPlayerBuffAnim(SpellId.BECOME_MAGIC_GUILD_MEMBER, characterIndex());
        playAwardSound();
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnimFace(SpeechId speech) {
        playReaction(speech);
        playAwardSoundAnim();
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnim97() {
        setPlayerBuffAnim(SpellId.SPELL_QUEST_COMPLETED, characterIndex());
        playAwardSound();
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnim97Face(SpeechId speech) {
        playReaction(speech);
        playAwardSoundAnim97();
    }

    //----- (new function) --------------------------------------------------------
    /**
     * Adds levels to a skill and raises its mastery, capping the level at {@code skills_max_level}.
     *
     * @param skill                     Skill to change.
     * @param level                     Number of levels to add.
     * @param mastery                   Mastery to raise the skill to, a lower one leaves it as is.
     */
    public void addSkillByEvent(Skill skill, int level, Mastery mastery) {
        CombinedSkillValue value = pActiveSkills.get(skill);
        int newLevel = Math.min(value.level() + level, skills_max_level.get(skill));
        Mastery newMastery = value.mastery().value() >= mastery.value() ? value.mastery() : mastery;
        pActiveSkills.set(skill, new CombinedSkillValue(newLevel, newMastery));
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnimSubtract() {
        setPlayerBuffAnim(SpellId.SPELL_STAT_DECREASE, characterIndex());
        playAwardSound();
    }

    //----- (new function) --------------------------------------------------------
    public void playAwardSoundAnimSubtractFace(SpeechId speech) {
        playReaction(speech);
        playAwardSoundAnimSubtract();
    }

    /**
     * Removes levels from a skill, keeping at least one level and the mastery. A skill the character doesn't have
     * stays unlearned.
     *
     * @param skill                     Skill to change.
     * @param level                     Number of levels to remove.
     */
    public void subtractSkillByEvent(Skill skill, int level) {
        CombinedSkillValue value = pActiveSkills.get(skill);
        if (!value.exists())
            return; // Already at zero!

        // TODO(pskelton): check - should this be able to forget a skill '0' or min of '1'
        int newLevel = Math.max(1, value.level() - level);
        // TODO(pskelton): check - should this modify mastery as well
        pActiveSkills.set(skill, new CombinedSkillValue(newLevel, value.mastery()));
    }

    public boolean isWeak() {
        return conditions.has(CONDITION_WEAK);
    }

    public boolean isDead() {
        return conditions.has(CONDITION_DEAD);
    }

    public boolean isEradicated() {
        return conditions.has(CONDITION_ERADICATED);
    }

    public boolean isZombie() {
        return conditions.has(CONDITION_ZOMBIE);
    }

    public boolean isCursed() {
        return conditions.has(CONDITION_CURSED);
    }

    public boolean isPetrified() {
        return conditions.has(CONDITION_PETRIFIED);
    }

    public boolean isUnconcious() {
        return conditions.has(CONDITION_UNCONSCIOUS);
    }

    public boolean isAsleep() {
        return conditions.has(CONDITION_SLEEP);
    }

    public boolean isParalyzed() {
        return conditions.has(CONDITION_PARALYZED);
    }

    public boolean isDrunk() {
        return conditions.has(CONDITION_DRUNK);
    }

    public void setCondWeakWithBlockCheck(int blockable) {
        setCondition(CONDITION_WEAK, blockable);
    }

    public void setCondInsaneWithBlockCheck(int blockable) {
        setCondition(CONDITION_INSANE, blockable);
    }

    public void setCondDeadWithBlockCheck(int blockable) {
        setCondition(CONDITION_DEAD, blockable);
    }

    public void setCondUnconsciousWithBlockCheck(int blockable) {
        setCondition(CONDITION_UNCONSCIOUS, blockable);
    }

    public boolean isRaceHuman() {
        return getRace() == RACE_HUMAN;
    }

    public boolean isRaceDwarf() {
        return getRace() == RACE_DWARF;
    }

    public boolean isRaceElf() {
        return getRace() == RACE_ELF;
    }

    public boolean isRaceGoblin() {
        return getRace() == RACE_GOBLIN;
    }

    public boolean isMale() {
        return getSexByVoice() == SEX_MALE;
    }

    public boolean isFemale() {
        return !isMale();
    }

    // TODO(Nik-RE-dev): use getCharacterIdInParty directly where this function is called.
    /**
     * @return                          0-based index of this character in the party.
     */
    public int characterIndex() {
        return pParty.getCharacterIdInParty(this);
    }

    //----- (0042ECB5) --------------------------------------------------------
    public static void characterAttacksActor() {
        OeCharacter character = pParty.activeCharacter();
        if (!character.canAct())
            return;

        CastSpellInfoHelpers.cancelSpellCastInProgress();
        if (pParty.invisible())
            pParty.pPartyBuffs.get(PARTY_BUFF_INVISIBILITY).reset();

        InventoryEntry bow = character.inventory.entry(ItemSlot.ITEM_SLOT_BOW);
        boolean hasBow = bow.isValid() && !bow.get().isBroken();

        ItemId wandItemId = ITEM_NULL;
        ItemId laserWeaponItemId = ITEM_NULL;

        InventoryEntry mainHand = character.inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);
        if (mainHand.isValid()) {
            if (!mainHand.get().isBroken()) {
                if (mainHand.get().isWand()) {
                    if (mainHand.get().numCharges <= 0) {
                        if (engine.config.gameplay.DestroyDischargedWands.value())
                            character.inventory.take(mainHand);
                    } else {
                        wandItemId = mainHand.get().itemId;
                    }
                } else if (ItemEnumFunctions.isAncientWeapon(mainHand.get().itemId)) {
                    laserWeaponItemId = mainHand.get().itemId;
                }
            }
        }

        Pid targetPid = engine.pickMouseForTargeting().pid();
        ObjectType targetType = targetPid.type();
        int targetId = targetPid.id();
        if (targetType != ObjectType.OBJECT_Actor || !pActors.get(targetId).canBeDamaged()) {
            targetPid = stru_50C198.findClosestActor(5120, 0, 0);
            targetType = targetPid.type();
            targetId = targetPid.id();
        }

        Actor actor = null;
        int actorDistance = 0;

        if (targetType == ObjectType.OBJECT_Actor) {
            actor = pActors.get(targetId);

            Vec3i distance = new Vec3i((int) (actor.pos.x() - pParty.pos.x()), (int) (actor.pos.y() - pParty.pos.y()),
                    (int) (actor.pos.z() - pParty.pos.z()));
            actorDistance = Math.max(0, distance.length() - actor.radius);
        }

        boolean shootingBow = false;
        boolean shootingLaser = false;
        boolean shootingWand = false;
        boolean meleeAttack = false;
        if (laserWeaponItemId != ITEM_NULL) {
            shootingLaser = true;
            CastSpellInfo.pushSpellOrRangedAttack(SpellId.SPELL_BLASTER_PROJECTILE, pParty.activeCharacterIndex(),
                    CombinedSkillValue.none(), Flags.none());
        } else if (wandItemId != ITEM_NULL) {
            shootingWand = true;

            CastSpellInfo.pushSpellOrRangedAttack(ItemEnumFunctions.spellForWand(wandItemId),
                    pParty.activeCharacterIndex(), CastSpellInfo.WANDS_SKILL_VALUE,
                    Flags.of(SpellCastFlag.ON_CAST_CastViaWand));

            // reduce wand charges
            if (--mainHand.get().numCharges == 0 && engine.config.gameplay.DestroyDischargedWands.value())
                character.inventory.take(mainHand);
        } else if (targetType == ObjectType.OBJECT_Actor && actorDistance <= 407.2) {
            meleeAttack = true;

            Vec3f direction = actor.pos.minus(pParty.pos).normalized();

            Actor.damageMonsterFromParty(new Pid(ObjectType.OBJECT_Character, pParty.activeCharacterIndex()),
                    targetId, direction);
            if (character.wearsItem(ITEM_ARTIFACT_SPLITTER))
                doExplosiveImpact(actor.pos.plus(new Vec3f(0, 0, actor.height / 2)), 0, (short) 512,
                        pParty.activeCharacterIndex());
        } else if (hasBow) {
            shootingBow = true;
            // TODO(captainurist): target_pid is ignored here - the arrow re-resolves its target in castSpell() with a
            //                     different fallback, so it can fly at a different actor than the one checked above.
            CastSpellInfo.pushSpellOrRangedAttack(SpellId.SPELL_BOW_ARROW, pParty.activeCharacterIndex(),
                    CombinedSkillValue.none(), Flags.none());
        } else {
            meleeAttack = true;
            // actor out of range or no actor; no ranged weapon so melee attacking air
        }

        if (!pParty.bTurnBasedModeOn && meleeAttack) {
            // wands, bows & lasers will add recovery while shooting spell effect
            Duration recovery = character.getAttackRecoveryTime(false);
            character.setRecoveryTime(recovery.times(debug_non_combat_recovery_mul * flt_debugrecmod3));
        }

        Skill skill = SKILL_STAFF;
        if (shootingWand) {
            return;
        } else if (shootingBow) {
            skill = SKILL_BOW;
            character.playReaction(SpeechId.SPEECH_SHOOT);
        } else if (shootingLaser) {
            skill = SKILL_BLASTER;
        } else {
            if (character.inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND).isValid() && mainHand.isValid())
                skill = mainHand.get().skill();

            pTurnEngine.applyPlayerAction();
        }

        switch (skill) {
            case SKILL_STAFF -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_blunt_weapon01);
            case SKILL_SWORD -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_sword01);
            case SKILL_DAGGER -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_sword02);
            case SKILL_AXE -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_axe01);
            case SKILL_SPEAR -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_axe03);
            case SKILL_BOW -> pAudioPlayer.playUISound(SoundId.SOUND_shoot_bow01);
            case SKILL_MACE -> pAudioPlayer.playUISound(SoundId.SOUND_swing_with_blunt_weapon03);
            case SKILL_BLASTER -> pAudioPlayer.playUISound(SoundId.SOUND_shoot_blaster01);
            default -> {
            }
        }
    }

    //----- (0042FA66) --------------------------------------------------------
    public static void doExplosiveImpact(Vec3f pos, int a4, short a5, int actchar) {
        assert actchar >= 0 && actchar < pParty.pCharacters.length;

        // EXPLOSIVE IMPACT OF ARTIFACT SPLITTER

        SpriteObject a1a = new SpriteObject();
        a1a.spriteId = SpriteId.SPRITE_OBJECT_EXPLODE;
        a1a.containing_item.reset();
        a1a.uSpellID = SpellId.SPELL_FIRE_FIREBALL;
        a1a.spell_level = 8;
        a1a.spell_skill = MASTERY_MASTER;
        a1a.uObjectDescID = pObjectTable.objectIDByItemID(a1a.spriteId);
        a1a.vPosition = pos;
        a1a.uAttributes = Flags.none();
        a1a.uSectorID = pIndoor.getSector(pos);
        a1a.timeSinceCreated = new Duration();
        a1a.spell_target_pid = new Pid();
        a1a.field_60_distance_related_prolly_lod = 0;
        a1a.uFacing = 0;
        a1a.spell_caster_pid = new Pid(ObjectType.OBJECT_Character, actchar);

        int id = a1a.create(0, 0, 0, 0);
        if (id != -1)
            AttackList.pushAoeAttack(new Pid(ObjectType.OBJECT_Sprite, id), a5, a1a.vPosition,
                    ActorAbility.ABILITY_ATTACK1);
    }

    public void cleanupBeacons() {
        for (int i = 0; i < vBeacons.length; i++) {
            if (vBeacons[i] == null || vBeacons[i].uBeaconTime.compareTo(pParty.getPlayingTime()) >= 0)
                continue;
            vBeacons[i] = null;
        }
    }

    public boolean setBeacon(int index, Duration duration) {
        if (engine._currentLoadedMapId == MapId.MAP_INVALID)
            return false;

        LloydBeacon beacon = new LloydBeacon();

        beacon.image = GraphicsImage.create(render.makeViewportScreenshot(92, 68));
        beacon.uBeaconTime = pParty.getPlayingTime().plus(duration);
        beacon._partyPos = pParty.pos;
        beacon._partyViewYaw = (short) pParty._viewYaw;
        beacon._partyViewPitch = (short) pParty._viewPitch;
        beacon.mapId = engine._currentLoadedMapId;

        vBeacons[index] = beacon;

        return true;
    }

    // TODO(captainurist): check all usages, most should be using getActualSkillValue.
    public CombinedSkillValue getSkillValue(Skill skill) {
        return pActiveSkills.get(skill);
    }

    public void setSkillValue(Skill skill, CombinedSkillValue value) {
        pActiveSkills.set(skill, value);
    }

    public void setXP(int xp) {
        if (xp > 4000000000L || xp < 0)
            xp = 0;
        experience = xp;
    }

    /**
     * Adds HP and SP regeneration for the 5-minute ticks that have passed, as configured by {@code regen_stacking}
     * and {@code regen_keeps_overflow}.
     *
     * @param tick5                     Number of 5-minute regeneration ticks to apply.
     * @param rData                     Per-tick HP and SP regeneration from items and spells.
     */
    public void tickRegeneration(int tick5, RegenData rData) {
        boolean stacking = engine.config.gameplay.RegenStacking.value();

        if (stacking) {
            if (rData.hpSpellRegen != 0 || rData.hpRegen != 0)
                health = regen(health, getMaxHealth(), tick5 * (rData.hpRegen + rData.hpSpellRegen));

            if (rData.spRegen != 0)
                mana = regen(mana, getMaxMana(), tick5 * rData.spRegen);
        } else {
            if (rData.hpSpellRegen != 0) {
                health = regen(health, getMaxHealth(), tick5 * rData.hpSpellRegen);
            } else if (rData.hpRegen != 0) {
                health = regen(health, getMaxHealth(), tick5);
            }

            if (rData.spRegen != 0)
                mana = regen(mana, getMaxMana(), tick5);
        }
    }

    private static int regen(int current, int limit, int amount) {
        int result = Math.min(limit, current + amount);
        return engine.config.gameplay.RegenKeepsOverflow.value() ? Math.max(current, result) : result;
    }

    private static void setStatusEvent(LstrId id, Object... args) {
        engine._statusBar.setEvent(id, args);
    }

    private static void setStatusEvent(String status) {
        engine._statusBar.setEvent(status);
    }

    private static void setPlayerBuffAnim(SpellId spell, int playerIndex) {
        EngineIocContainer.resolveSpellFxRenderer().setPlayerBuffAnim(spell, playerIndex);
    }

    public OeCharacter copy() {
        OeCharacter result = new OeCharacter();
        result.conditions = conditions.copy();
        result.experience = experience;
        result.name = name;
        result.uSex = uSex;
        result.classType = classType;
        result.uCurrentFace = uCurrentFace;
        for (Attribute stat : _stats.indices()) {
            result._stats.set(stat, _stats.get(stat));
            result._statBonuses.set(stat, _statBonuses.get(stat));
            result._pureStatPotionUsed.set(stat, _pureStatPotionUsed.get(stat));
        }
        result.sACModifier = sACModifier;
        result.uLevel = uLevel;
        result.sLevelModifier = sLevelModifier;
        result.sAgeModifier = sAgeModifier;
        for (Skill skill : pActiveSkills.indices())
            result.pActiveSkills.set(skill, pActiveSkills.get(skill));
        result._achievedAwardsBits = _achievedAwardsBits.copy();
        for (SpellId spell : bHaveSpell.indices())
            result.bHaveSpell.set(spell, bHaveSpell.get(spell));
        result.inventory = inventory.copy();
        result.sResFireBase = sResFireBase;
        result.sResAirBase = sResAirBase;
        result.sResWaterBase = sResWaterBase;
        result.sResEarthBase = sResEarthBase;
        result.sResPhysicalBase = sResPhysicalBase;
        result.sResMagicBase = sResMagicBase;
        result.sResSpiritBase = sResSpiritBase;
        result.sResMindBase = sResMindBase;
        result.sResBodyBase = sResBodyBase;
        result.sResLightBase = sResLightBase;
        result.sResDarkBase = sResDarkBase;
        result.sResFireBonus = sResFireBonus;
        result.sResAirBonus = sResAirBonus;
        result.sResWaterBonus = sResWaterBonus;
        result.sResEarthBonus = sResEarthBonus;
        result.sResPhysicalBonus = sResPhysicalBonus;
        result.sResMagicBonus = sResMagicBonus;
        result.sResSpiritBonus = sResSpiritBonus;
        result.sResMindBonus = sResMindBonus;
        result.sResBodyBonus = sResBodyBonus;
        result.sResLightBonus = sResLightBonus;
        result.sResDarkBonus = sResDarkBonus;
        for (CharacterBuff buff : pCharacterBuffs.indices())
            result.pCharacterBuffs.set(buff, pCharacterBuffs.get(buff).copy());
        result.uVoiceID = uVoiceID;
        result.uPrevVoiceID = uPrevVoiceID;
        result.uPrevFace = uPrevFace;
        result.timeToRecovery = timeToRecovery;
        result.uSkillPoints = uSkillPoints;
        result.health = health;
        result.mana = mana;
        result.uBirthYear = uBirthYear;
        result.lastOpenedSpellbookPage = lastOpenedSpellbookPage;
        result.uQuickSpell = uQuickSpell;
        result._characterEventBits = _characterEventBits.copy();
        result._some_attack_bonus = _some_attack_bonus;
        result._melee_dmg_bonus = _melee_dmg_bonus;
        result._ranged_atk_bonus = _ranged_atk_bonus;
        result._ranged_dmg_bonus = _ranged_dmg_bonus;
        result.uFullHealthBonus = uFullHealthBonus;
        result._health_related = _health_related;
        result.uFullManaBonus = uFullManaBonus;
        result._mana_related = _mana_related;
        result.portrait = portrait;
        result.portraitTimePassed = portraitTimePassed;
        result.portraitTimeLength = portraitTimeLength;
        result.portraitImageIndex = portraitImageIndex;
        result.talkAnimation = talkAnimation.copy();
        for (int i = 0; i < vBeacons.length; i++)
            result.vBeacons[i] = vBeacons[i] != null ? vBeacons[i].copy() : null;
        result.uNumDivineInterventionCastsThisDay = uNumDivineInterventionCastsThisDay;
        result.uNumArmageddonCasts = uNumArmageddonCasts;
        result.uNumFireSpikeCasts = uNumFireSpikeCasts;
        return result;
    }

    //----- (00439FCB) --------------------------------------------------------
    public static void damageCharacterFromMonster(Pid uObjID, ActorAbility dmgSource, int targetchar) {
        ObjectType pidtype = uObjID.type();

        if (pidtype != ObjectType.OBJECT_Sprite) { // not an item
            // hit by monster
            assert pidtype == ObjectType.OBJECT_Actor;
            assert targetchar != -1;
            damageFromActorMelee(uObjID.id(), dmgSource, targetchar);
            return;
        }

        SpriteObject spritefrom = pSpriteObjects.get(uObjID.id());
        ObjectType uActorType = spritefrom.spell_caster_pid.type();
        int uActorID = spritefrom.spell_caster_pid.id();

        if (uActorType == ObjectType.OBJECT_Sprite) {
            OeCharacter playerPtr;

            // select char target or pick random
            if (targetchar != -1) {
                playerPtr = pParty.pCharacters[targetchar];
            } else {
                int id = pParty.getRandomActiveCharacterId(grng);

                if (id != -1) {
                    playerPtr = pParty.pCharacters[id];
                } else {
                    // for rare instances where party is "dead" at this point but still being damaged
                    playerPtr = pParty.pCharacters[grng.random(3)];
                }
            }

            damageFromPartySprite(spritefrom, playerPtr);
        } else if (uActorType == ObjectType.OBJECT_Actor) { // missile fired by actor
            damageFromActorMissile(spritefrom, uActorID, dmgSource, targetchar);
        } else {
            // party hits self
            damageFromPartySprite(spritefrom, pParty.pCharacters[targetchar]);
        }
    }

    private static void damageFromActorMelee(int uActorID, ActorAbility dmgSource, int targetchar) {
        OeCharacter playerPtr = pParty.pCharacters[targetchar];
        Actor actorPtr = pActors.get(uActorID);
        int healthBeforeRecvdDamage = playerPtr.health;
        if (!actorPtr.actorHitOrMiss(playerPtr))
            return;

        if (playerPtr.evadesAsGrandmasterUnarmed())
            return;

        // play hit sound
        InventoryEntry armor = playerPtr.inventory.functionalEntry(ItemSlot.ITEM_SLOT_ARMOUR);
        SoundId soundToPlay;
        if (!armor.isValid() || (armor.get().skill() != SKILL_CHAIN && armor.get().skill() != SKILL_PLATE)) {
            soundToPlay = vrng.randomSample(SoundId.SOUND_dull_armor_strike1, SoundId.SOUND_dull_armor_strike2,
                    SoundId.SOUND_dull_armor_strike3, SoundId.SOUND_dull_strike);
        } else {
            soundToPlay = vrng.randomSample(SoundId.SOUND_metal_armor_strike1, SoundId.SOUND_metal_armor_strike2,
                    SoundId.SOUND_metal_armor_strike3, SoundId.SOUND_metal_vs_metal01h);
        }
        pAudioPlayer.playNonResetableSound(soundToPlay);

        // calc damage
        int dmgToReceive = shrunkDamage(actorPtr, actorPtr.calcDamage(dmgSource));
        DamageType damageType = monsterDamageType(actorPtr, dmgSource);
        dmgToReceive = playerPtr.receiveDamage(dmgToReceive, damageType);

        // pain reflection back on attacker
        playerPtr.reflectPain(uActorID, targetchar, damageType, dmgToReceive);

        // special attack trigger
        playerPtr.rollSpecialAttack(actorPtr);

        // add recovery after being hit
        playerPtr.recoverFromHit();

        // badly hurt speech
        int yellThreshold = playerPtr.getMaxHealth() / 4;
        if (yellThreshold > playerPtr.health && yellThreshold <= healthBeforeRecvdDamage && playerPtr.health > 0)
            playerPtr.playReaction(SpeechId.SPEECH_BADLY_HURT);
    }

    private static void damageFromActorMissile(SpriteObject spritefrom, int uActorID, ActorAbility dmgSource,
            int targetchar) {
        Actor actorPtr = pActors.get(uActorID);
        if (targetchar == -1)
            targetchar = stru_50C198.whichPlayerToAttack(actorPtr);
        OeCharacter playerPtr = pParty.pCharacters[targetchar];
        int dmgToReceive = actorPtr.calcDamage(dmgSource);
        SpriteId spriteType = spritefrom.spriteId;

        // TODO(captainurist): should this include other projectile attacks? Vanilla only checks arrows.
        // TODO(captainurist): should we check that the character is actually unarmed? Vanilla doesn't check, apparently.
        if (spriteType.equals(SpriteId.SPRITE_PROJECTILE_ARROW) && playerPtr.evadesAsGrandmasterUnarmed())
            return;

        if (isMonsterProjectileSprite(spriteType)) {
            if (!actorPtr.actorHitOrMiss(playerPtr))
                return;

            if (playerPtr.isShieldedFromProjectiles())
                dmgToReceive >>= 1;
        }

        dmgToReceive = shrunkDamage(actorPtr, dmgToReceive);
        DamageType damageType = monsterDamageType(actorPtr, dmgSource);
        int reflectedDmg = playerPtr.receiveDamage(dmgToReceive, damageType);
        playerPtr.reflectPain(uActorID, targetchar, damageType, reflectedDmg);

        // special attack trigger
        if (dmgSource == ActorAbility.ABILITY_ATTACK1)
            playerPtr.rollSpecialAttack(actorPtr);

        // set recovery after hit
        playerPtr.recoverFromHit();
    }

    /** Damage from a sprite that the party has shot, or that no one has. */
    private static void damageFromPartySprite(SpriteObject spritefrom, OeCharacter playerPtr) {
        ObjectType uActorType = spritefrom.spell_caster_pid.type();
        int uActorID = spritefrom.spell_caster_pid.id();

        int damage;
        DamageType damageType;
        if (uActorType != ObjectType.OBJECT_Character || spritefrom.uSpellID != SpellId.SPELL_BOW_ARROW) {
            damage = Spells.calcSpellDamage(spritefrom.uSpellID, spritefrom.spell_level, spritefrom.spell_skill,
                    playerPtr.getMaxHealth());
            damageType = Spells.pSpellStats.pInfos.get(spritefrom.uSpellID).damageType;
        } else {
            damage = pParty.pCharacters[uActorID].calculateRangedDamageTo(MonsterId.MONSTER_INVALID);
            damageType = DAMAGE_FIRE; // TODO(captainurist): doesn't look like a proper default.
        }

        playerPtr.receiveDamage(damage, damageType);
        if (uActorType == ObjectType.OBJECT_Character)
            pParty.setDelayedReaction(SpeechId.SPEECH_DAMAGED_PARTY, uActorID);
    }

    private boolean evadesAsGrandmasterUnarmed() {
        // GM unarmed 1% chance to evade attacks per skill point
        if (getActualSkillValue(SKILL_UNARMED).mastery().compareTo(MASTERY_GRANDMASTER) < 0
                || grng.random(100) >= getActualSkillValue(SKILL_UNARMED).level())
            return false;

        setStatusEvent(LstrId.LSTR_S_EVADES_DAMAGE, name);
        playReaction(SpeechId.SPEECH_AVOID_DAMAGE);
        return true;
    }

    private boolean isShieldedFromProjectiles() {
        if (pCharacterBuffs.get(CHARACTER_BUFF_SHIELD).active() || pParty.pPartyBuffs.get(PARTY_BUFF_SHIELD).active())
            return true;
        if (wearsEnchantedItem(ITEM_ENCHANTMENT_OF_SHIELDING) || wearsEnchantedItem(ITEM_ENCHANTMENT_OF_STORM))
            return true;
        if (wearsItem(ITEM_ARTIFACT_GOVERNORS_ARMOR) || wearsItem(ITEM_RELIC_KELEBRIM)
                || wearsItem(ITEM_ARTIFACT_ELFBANE))
            return true;

        InventoryEntry offHandItem = inventory.functionalEntry(ItemSlot.ITEM_SLOT_OFF_HAND);
        return offHandItem.isValid() && offHandItem.get().isShield()
                && getActualSkillValue(SKILL_SHIELD).mastery() == MASTERY_GRANDMASTER;
    }

    private static int shrunkDamage(Actor actor, int damage) {
        SpellBuff shrink = actor.buffs.get(ActorBuff.ACTOR_BUFF_SHRINK);
        if (shrink.active() && shrink.power > 0)
            return damage / shrink.power;
        return damage;
    }

    private static DamageType monsterDamageType(Actor actor, ActorAbility dmgSource) {
        return switch (dmgSource) {
            case ABILITY_ATTACK1 -> actor.monsterInfo.attack1Type;
            case ABILITY_ATTACK2 -> actor.monsterInfo.attack2Type;
            case ABILITY_SPELL1 -> Spells.pSpellStats.pInfos.get(actor.monsterInfo.spell1Id).damageType;
            case ABILITY_SPELL2 -> Spells.pSpellStats.pInfos.get(actor.monsterInfo.spell2Id).damageType;
            case ABILITY_SPECIAL -> DamageType.of(actor.monsterInfo.field_3C_some_special_attack);
        };
    }

    private void reflectPain(int uActorID, int targetchar, DamageType damageType, int damage) {
        if (!pCharacterBuffs.get(CHARACTER_BUFF_PAIN_REFLECTION).active())
            return;

        Actor actorPtr = pActors.get(uActorID);
        if (actorPtr.aiState == AIState.Dying || actorPtr.aiState == AIState.Dead)
            return;

        int reflectedDamage = actorPtr.calcMagicalDamageToActor(damageType, damage);
        actorPtr.hp -= reflectedDamage;
        if (reflectedDamage < 0)
            return;

        if (actorPtr.hp >= 1) {
            Actor.aiPain(uActorID, new Pid(ObjectType.OBJECT_Character, targetchar), 0);
            Actor.aggroSurroundingPeasants(uActorID, 1);
            return;
        }

        // actor has died from retaliation
        Actor.die(uActorID);
        Actor.applyFineForKillingPeasant(uActorID);
        Actor.aggroSurroundingPeasants(uActorID, 1);
        if (actorPtr.monsterInfo.exp != 0)
            pParty.givePartyExp((int) pMonsterStats.infos.get(actorPtr.monsterInfo.id).exp);

        // kill speech
        SpeechId speechToPlay = SpeechId.SPEECH_ATTACK_HIT;
        if (vrng.random(100) < 20) {
            speechToPlay = actorPtr.monsterInfo.hp >= 100 ? SpeechId.SPEECH_KILL_STRONG_ENEMY
                    : SpeechId.SPEECH_KILL_WEAK_ENEMY;
        }
        playReaction(speechToPlay);
    }

    private void rollSpecialAttack(Actor actor) {
        if (!engine.config.debug.NoDamage.value()
                && actor.monsterInfo.specialAttackType != MonsterSpecialAttack.SPECIAL_ATTACK_NONE
                && grng.random(100) < actor.monsterInfo.level * actor.monsterInfo.specialAttackLevel)
            receiveSpecialAttackEffect(actor.monsterInfo.specialAttackType, actor);
    }

    private void recoverFromHit() {
        if (pParty.bTurnBasedModeOn)
            return;

        int ticks = 20 - getParameterBonus(getActualEndurance());
        setRecoveryTime(Duration.fromTicks((long) (ticks * debug_non_combat_recovery_mul * flt_debugrecmod3)));
    }

    //----- (0043ED6F) --------------------------------------------------------
    public static boolean isDwarfPresentInParty(boolean a1) {
        for (OeCharacter character : pParty.pCharacters) {
            Race race = character.getRace();

            if (race == RACE_DWARF && a1) {
                return true;
            } else if (race != RACE_DWARF && !a1) {
                return true;
            }
        }
        return false;
    }

    //----- (0043EDB9) --------------------------------------------------------
    public static boolean isBodyTypeInParty(BodyType bodyType) {
        for (OeCharacter character : pParty.pCharacters)
            if (character.bodyType() == bodyType)
                return true;
        return false;
    }

    //----- (00490913) --------------------------------------------------------
    public static int characterCreationGetUnspentAttributePointCount() {
        int RemainingStatPoints = 50;

        for (OeCharacter character : pParty.pCharacters) {
            Race raceId = character.getRace();

            for (Attribute statNum : CharacterEnumFunctions.allStatAttributes()) {
                int CurrentStatValue = character._stats.get(statNum);
                CharacterCreationAttributeProps statProps = StatTable[raceId.value()][statNum.value()];
                int StatBaseValue = statProps.uBaseValue();
                int PenaltyMult;
                int BonusMult;

                if (CurrentStatValue >= StatBaseValue) { // bonus or penalty increase
                    PenaltyMult = statProps.uDroppedStep();
                    BonusMult = statProps.uBaseStep();
                } else { // less than base
                    PenaltyMult = statProps.uBaseStep();
                    BonusMult = statProps.uDroppedStep();
                }

                RemainingStatPoints += PenaltyMult * (StatBaseValue - CurrentStatValue) / BonusMult;
            }
        }

        return RemainingStatPoints;
    }

    //----- (0049387A) --------------------------------------------------------
    public static int cycleCharacter(boolean backwards) {
        int currentId = pParty.activeCharacterIndex();

        for (int i = 0; i < pParty.pCharacters.length; i++) {
            currentId += (backwards ? -1 : 1);

            if (currentId < 0) {
                currentId = pParty.pCharacters.length - 1;
            } else if (currentId >= pParty.pCharacters.length) {
                currentId = 0;
            }
            if (!pParty.pCharacters[currentId].timeToRecovery.isNonZero())
                return currentId;
        }

        return pParty.activeCharacterIndex();
    }
}
