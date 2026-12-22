package org.jenroth.engine;

import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.PortraitId.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.objects.SkillAffinity.*;
import static org.jenroth.engine.objects.SpeechId.*;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SkillAffinity;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.color.Color;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class Mm7_data {
    public static float flt_4D84E8 = 0.0f;

    public static int uGammaPos = 0;

    public static final int[] teleportX = new int[6];
    public static final int[] teleportY = new int[6];
    public static final int[] teleportZ = new int[6];
    public static final int[] teleportYaw = new int[6];

    public static final float[] flt_4E4A80 = {
            0.050000001f, 0.1f, 0.30000001f, 0.5f,
            0.60000002f, 1.0f, 6.0f, 25.0f,
            50.0f, 100.0f
    };

    public static final int[][] pNPCPortraits_x = { // 004E5E50
            {521, 0, 0, 0, 0, 0},
            {521, 521, 0, 0, 0, 0},
            {521, 521, 521, 0, 0, 0},
            {521, 486, 564, 521, 0, 0},
            {521, 486, 564, 486, 564, 0},
            {486, 564, 486, 564, 486, 564}
    };
    public static final int[][] pNPCPortraits_y = { // 004E5EE0
            {38, 0, 0, 0, 0, 0},
            {38, 165, 0, 0, 0, 0},
            {38, 133, 228, 0, 0, 0},
            {38, 133, 133, 228, 0, 0},
            {38, 133, 133, 228, 228, 0},
            {38, 38, 133, 133, 228, 228}
    };
    public static final String[] pHouse_ExitPictures = {
            "", "ticon01", "ticon02", "ticon03", "ticon04", "ticon05",
            "istairup", "itrap", "outside", "idoor", "isecdoor"
    };

    public static int _4E94D0_light_type = 5; // stationary??
    public static int _4E94D2_light_type = 6;
    public static int _4E94D3_light_type = 10;
    // TODO(captainurist): face ids index this table as bare ints, 20/21 are the Lich faces and 23/24 the zombie ones.
    // Give them an enum, then use it for uCurrentFace, uPrevFace and the voice ids that mirror them.
    public static final String[] pPlayerPortraitsNames = {
            "pc01-", "pc02", "pc03", "pc04", "pc05-", "pc06", "pc07",
            "pc08", "pc09-", "pc10", "pc11-", "pc12", "pc13", "pc14",
            "pc15", "pc16", "pc17-", "pc18", "pc19", "pc20", "pc21-",
            "pc22-", "pc23", "pc24-", "pc25-"
    };

    public static final int[][] byte_4ECF08 = {
            {2, 1, 2, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 1, 1},  // 1
            {2, 1, 2, 1, 2, 2, 2, 2, 2, 2, 2, 1, 1, 1, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 2
            {2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 3
            {2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 4
            {2, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 5
            {2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 6
            {2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 7
            {2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 1, 1},  // 8
            {2, 1, 2, 2, 2, 2, 1, 2, 1, 2, 2, 2, 1, 2, 2, 1, 2, 2, 1, 2, 2, 2, 2, 2, 2},  // 9
            {2, 1, 2, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 10
            {2, 2, 2, 2, 2, 1, 1, 2, 2, 2, 2, 1, 1, 2, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 11
            {1, 1, 2, 1, 2, 1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 1, 2, 1, 1, 2, 1, 2, 1, 2, 2},  // 12
            {2, 1, 2, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 13
            {1, 1, 2, 1, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 1, 2, 2, 1, 2, 1, 2, 1, 2, 2},  // 14
            {2, 1, 1, 2, 1, 1, 2, 1, 2, 2, 2, 1, 2, 2, 2, 2, 1, 1, 2, 2, 2, 2, 2, 2, 2},  // 15
            {1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 1, 1},  // 16
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 17
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 2, 2, 1, 2, 1, 1, 1, 2, 1, 2, 1, 1},  // 18
            {1, 1, 1, 1, 2, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 19
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 20
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 21
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 22
            {2, 2, 2, 1, 2, 2, 2, 2, 1, 2, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1},  // 23
            {2, 2, 2, 1, 2, 2, 2, 2, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2},  // 24
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1, 2, 1, 1, 1, 1, 2, 2, 2, 1, 2, 1, 1},  // 25
            {2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 26
            {2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 1, 2, 1, 2, 2, 2, 2, 2, 2, 2},  // 27
            {1, 2, 2, 1, 2, 2, 2, 2, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 28
            {2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1, 1, 2, 2, 2, 2, 2, 1, 2, 2, 1, 2, 1, 1},  // 29
            {1, 2, 2, 1, 2, 1, 2, 2, 1, 2, 2, 1, 1, 1, 2, 1, 1, 2, 1, 2, 1, 1, 1, 1, 1},  // 30
            {1, 1, 2, 1, 2, 1, 2, 2, 2, 2, 2, 1, 2, 1, 2, 1, 2, 2, 2, 2, 2, 1, 2, 1, 1},  // 31
            {1, 1, 2, 1, 1, 2, 2, 2, 2, 1, 2, 2, 1, 1, 2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2},  // 32
            {1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 2, 1, 1, 2, 2, 2, 1, 1, 1, 1, 1},  // 33
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 2, 1, 2, 1, 2, 1, 1, 1, 1, 1, 1},  // 34
            {1, 1, 1, 2, 1, 2, 2, 1, 1, 2, 2, 1, 2, 2, 1, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2},  // 35
            {1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2},  // 36
            {2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2},  // 37
            {2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 2, 1, 2, 2, 1, 2, 1, 1},  // 38
            {1, 1, 1, 1, 2, 2, 1, 2, 1, 1, 1, 1, 1, 2, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1},  // 39
            {1, 2, 2, 1, 2, 2, 2, 2, 2, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 40
            {2, 1, 2, 1, 2, 1, 2, 2, 2, 1, 1, 2, 1, 2, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1},  // 41
            {1, 2, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 2, 1, 2, 1, 1},  // 42
            {1, 2, 1, 2, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},  // 43
            {1, 2, 1, 2, 2, 2, 2, 2, 1, 1, 1, 1, 1, 2, 1, 1, 2, 1, 2, 1, 1, 2, 1, 2, 2},  // 44
            {2, 1, 1, 1, 2, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2, 2, 1, 2, 2, 2, 1, 2, 1, 2, 2},  // 45
            {1, 1, 1, 2, 2, 2, 1, 1, 2, 1, 2, 1, 2, 2, 2, 2, 2, 1, 1, 2, 1, 2, 1, 2, 2},  // 46
            {1, 1, 1, 1, 1, 1, 2, 1, 2, 1, 1, 2, 2, 2, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1},  // 47
            {1, 1, 1, 1, 1, 1, 2, 1, 2, 1, 1, 2, 2, 2, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1}  // 48
    };

    public static final IndexedArray<SpeechId, int[]> speechVariants = speechVariantsTable();

    public static final IndexedArray<SpeechId, PortraitId[]> portraitVariants = portraitVariantsTable();

    public static final int[] pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing = {34, 149, 264, 379};

    public static final IndexedArray<Skill, Integer> skills_max_level = IndexedArray.generate(
            Segment.of(SKILL_FIRST, SKILL_LAST), skill -> skill == SKILL_CLUB || skill == SKILL_MISC ? 1 : 60);

    public static final IndexedArray<Skill, Duration> base_recovery_times_per_weapon_type = baseRecoveryTimesTable();

    // byte[] @ MM7.exe::004ED820, some of these are started at 4ED94C, but needs to be here
    public static final List<IndexedArray<Skill, SkillAffinity>> pSkillAvailabilityPerClass = skillAvailabilityTable();

    public static final IndexedArray<CharacterClass, IndexedArray<Skill, Mastery>> skillMaxMasteryPerClass =
            skillMaxMasteryTable();

    public static final List<Pid> ai_near_actors_targets_pid = new ArrayList<>();
    public static final List<Integer> ai_near_actors_ids = new ArrayList<>();
    public static int ai_arrays_size;

    public static Pid uLastPointedObjectID = new Pid();
    public static int KeyboardPageNum;
    public static Color uGameUIFontShadow = new Color();
    public static Color uGameUIFontMain = new Color();
    public static SpellId dword_507B00_spell_info_to_draw_in_popup = SpellId.SPELL_NONE;
    public static int dword_507CC0_activ_ch = -1;
    public static boolean OpenedTelekinesis;
    public static int enchantingActiveCharacter = -1;
    public static int uSpriteID_Spell11;
    public static boolean IsEnchantingInProgress; // 50C9A0 Inventory window is open for an enchant-like spell
    public static Duration ItemEnchantmentTimer = new Duration(); // 50C9A8 Timer for enchanting animation for item
    public static UIMessageType AfterEnchClickEventId = UIMessageType.UIMSG_0; // 50C9D0 Pushed after an enchant click
    public static int AfterEnchClickEventSecondParam; // 50C9D4 Parameter passed for event "AfterEnchClickEventId"
    public static Duration AfterEnchClickEventTimeout = new Duration(); // 50C9D8 Timer before that event is pushed

    public static int uNumBlueFacesInBLVMinimap;
    public static final int[] pBlueFacesInBLVMinimapIDs = new int[50];

    public static final GraphicsImage[] party_buff_icons = new GraphicsImage[14];
    public static int uIconIdx_FlySpell;
    public static int uIconIdx_WaterWalk;

    public static int uCurrentHouse_Animation;

    public static String branchless_dialogue_str = "";

    public static int npcIdToDismissAfterDialogue;
    public static int bDialogueUI_InitializeActor_NPC_ID;

    public static int uDefaultTravelTime_ByFoot;

    public static float fWalkSpeedMultiplier = 1.0f;
    public static float fBackwardWalkSpeedMultiplier = 1.0f;
    public static float fTurnSpeedMultiplier = 1.0f;

    /**
     * Recovery multiplier for non-combat actions, e.g. receiving fall damage, casting buffs, and receiving damage from
     * monsters.
     */
    public static final float debug_non_combat_recovery_mul = 1.0f;

    /** Recovery multiplier for combat actions, e.g. hand-to-hand and ranged attacks and combat spells. */
    public static final float debug_combat_recovery_mul = 1.0f;

    /**
     * Speed multiplier for monsters in turn-based mode. It does affect actual move distance, but setting a high value
     * doesn't make monsters dart like crazy because monster speed is capped at 1000. Doh.
     */
    public static final float debug_turn_based_monster_movespeed_mul = 1.666666666666667f;

    public static final float flt_debugrecmod3 = 2.133333333333333f;

    public static final float meleeRange = 307.2f;

    // maximum +/- XY distance party can reach outdoors
    public static final float maxPartyAxisDistance = 22528.0f;

    public static int uPlayerCreationUI_SelectedCharacter;
    public static int uPlayerCreationUI_NameEditCharacter;
    public static String current_npc_text = ""; // F8B1E8
    public static int dialogue_show_profession_details = 0; // F8B1EC

    public static boolean GameOverNoSound = false;

    private Mm7_data() {}

    private static IndexedArray<SpeechId, int[]> speechVariantsTable() {
        return IndexedArray.<SpeechId, int[]>builder(Segment.of(SPEECH_FIRST, SPEECH_LAST))
                .put(SPEECH_NONE, new int[] {0, 0, 0}).put(SPEECH_KILL_WEAK_ENEMY, new int[] {38, 0, 0})
                .put(SPEECH_KILL_STRONG_ENEMY, new int[] {37, 0, 0}).put(SPEECH_STORE_CLOSED, new int[] {2, 0, 0})
                .put(SPEECH_TRAP_DISARMED, new int[] {1, 0, 0}).put(SPEECH_TRAP_EXPLODED, new int[] {3, 0, 0})
                .put(SPEECH_AVOID_DAMAGE, new int[] {0, 0, 0}).put(SPEECH_ID_ITEM_WEAK, new int[] {5, 0, 0})
                .put(SPEECH_ID_ITEM_STRONG, new int[] {6, 0, 0}).put(SPEECH_ID_ITEM_FAIL, new int[] {7, 0, 0})
                .put(SPEECH_REPAIR_SUCCESS, new int[] {8, 0, 0}).put(SPEECH_REPAIR_FAIL, new int[] {9, 0, 0})
                .put(SPEECH_SET_QUICK_SPELL, new int[] {13, 0, 0}).put(SPEECH_CANT_REST_HERE, new int[] {23, 0, 0})
                .put(SPEECH_SKILL_INCREASE, new int[] {0, 0, 0}).put(SPEECH_NO_ROOM, new int[] {25, 0, 0})
                .put(SPEECH_POTION_SUCCESS, new int[] {26, 0, 0}).put(SPEECH_POTION_EXPLODE, new int[] {27, 0, 0})
                .put(SPEECH_DOOR_LOCKED, new int[] {28, 0, 0}).put(SPEECH_WONT_BUDGE, new int[] {0, 0, 0})
                .put(SPEECH_CANT_LEARN_SPELL, new int[] {30, 0, 0}).put(SPEECH_LEARN_SPELL, new int[] {29, 0, 0})
                .put(SPEECH_GOOD_DAY, new int[] {32, 33, 0}).put(SPEECH_GOOD_EVENING, new int[] {34, 0, 0})
                .put(SPEECH_DAMAGED, new int[] {15, 0, 0}).put(SPEECH_WEAK, new int[] {0, 0, 0})
                .put(SPEECH_FEAR, new int[] {22, 0, 0}).put(SPEECH_POISONED, new int[] {20, 0, 0})
                .put(SPEECH_DISEASED, new int[] {20, 0, 0}).put(SPEECH_INSANE, new int[] {19, 0, 0})
                .put(SPEECH_CURSED, new int[] {21, 0, 0}).put(SPEECH_DRUNK, new int[] {18, 0, 0})
                .put(SPEECH_UNCONSCIOUS, new int[] {0, 0, 0}).put(SPEECH_DEAD, new int[] {17, 0, 0})
                .put(SPEECH_PETRIFIED, new int[] {0, 0, 0}).put(SPEECH_ERADICATED, new int[] {17, 0, 0})
                .put(SPEECH_DRINK_POTION, new int[] {0, 0, 0}).put(SPEECH_READ_SCROLL, new int[] {0, 0, 0})
                .put(SPEECH_NOT_ENOUGH_GOLD, new int[] {24, 0, 0}).put(SPEECH_CANT_EQUIP, new int[] {31, 0, 0})
                .put(SPEECH_ITEM_BROKEN, new int[] {0, 0, 0}).put(SPEECH_SP_DRAINED, new int[] {0, 0, 0})
                .put(SPEECH_AGING, new int[] {0, 0, 0}).put(SPEECH_SPELL_FAILED, new int[] {0, 0, 0})
                .put(SPEECH_DAMAGED_PARTY, new int[] {0, 0, 0}).put(SPEECH_TIRED, new int[] {0, 0, 0})
                .put(SPEECH_ENTER_DUNGEON, new int[] {41, 0, 0}).put(SPEECH_LEAVE_DUNGEON, new int[] {40, 0, 0})
                .put(SPEECH_BADLY_HURT, new int[] {16, 0, 0}).put(SPEECH_CAST_SPELL, new int[] {0, 0, 0})
                .put(SPEECH_SHOOT, new int[] {0, 0, 0}).put(SPEECH_ATTACK_HIT, new int[] {0, 0, 0})
                .put(SPEECH_ATTACK_MISS, new int[] {0, 0, 0}).put(SPEECH_BEG, new int[] {0, 0, 0})
                .put(SPEECH_BEG_FAIL, new int[] {0, 0, 0}).put(SPEECH_THREAT, new int[] {0, 0, 0})
                .put(SPEECH_THREAT_FAIL, new int[] {0, 0, 0}).put(SPEECH_BRIBE, new int[] {0, 0, 0})
                .put(SPEECH_BRIBE_FAIL, new int[] {0, 0, 0}).put(SPEECH_NPC_DONT_TALK, new int[] {0, 0, 0})
                .put(SPEECH_FOUND_ITEM, new int[] {0, 0, 0}).put(SPEECH_HIRE_NPC, new int[] {0, 0, 0})
                .put(SPEECH_62, new int[] {0, 0, 0}).put(SPEECH_LOOK_UP, new int[] {0, 0, 0})
                .put(SPEECH_LOOK_DOWN, new int[] {0, 0, 0}).put(SPEECH_YELL, new int[] {47, 0, 0})
                .put(SPEECH_FALLING, new int[] {22, 0, 0}).put(SPEECH_PACKS_FULL, new int[] {0, 0, 0})
                .put(SPEECH_TAVERN_DRINK, new int[] {0, 0, 0}).put(SPEECH_TAVERN_GOT_DRUNK, new int[] {0, 0, 0})
                .put(SPEECH_TAVERN_TIP, new int[] {0, 0, 0}).put(SPEECH_TRAVEL_HORSE, new int[] {0, 0, 0})
                .put(SPEECH_TRAVEL_BOAT, new int[] {0, 0, 0}).put(SPEECH_SHOP_IDENTIFY, new int[] {0, 0, 0})
                .put(SPEECH_SHOP_REPAIR, new int[] {0, 0, 0}).put(SPEECH_ITEM_BUY, new int[] {0, 0, 0})
                .put(SPEECH_ALREADY_INDENTIFIED, new int[] {0, 0, 0}).put(SPEECH_ITEM_SOLD, new int[] {0, 0, 0})
                .put(SPEECH_SKILL_LEARNED, new int[] {0, 0, 0}).put(SPEECH_WRONG_SHOP, new int[] {0, 0, 0})
                .put(SPEECH_SHOP_RUDE, new int[] {44, 0, 0}).put(SPEECH_BANK_DEPOSIT, new int[] {0, 0, 0})
                .put(SPEECH_TEMPLE_HEAL, new int[] {0, 0, 0}).put(SPEECH_TEMPLE_DONATE, new int[] {0, 0, 0})
                .put(SPEECH_HELLO_HOUSE, new int[] {32, 33, 0}).put(SPEECH_SKILL_MASTERY_INC, new int[] {0, 0, 0})
                .put(SPEECH_JOINED_GUILD, new int[] {0, 0, 0}).put(SPEECH_LEVEL_UP, new int[] {0, 0, 0})
                .put(SPEECH_88, new int[] {0, 0, 0}).put(SPEECH_89, new int[] {0, 0, 0})
                .put(SPEECH_90, new int[] {0, 0, 0}).put(SPEECH_STAT_BONUS_INC, new int[] {0, 0, 0})
                .put(SPEECH_STAT_BASE_INC, new int[] {0, 0, 0}).put(SPEECH_QUEST_GOT, new int[] {0, 0, 0})
                .put(SPEECH_94, new int[] {0, 0, 0}).put(SPEECH_95, new int[] {0, 0, 0})
                .put(SPEECH_AWARD_GOT, new int[] {0, 0, 0}).put(SPEECH_97, new int[] {0, 0, 0})
                .put(SPEECH_AFRAID_SILENT, new int[] {0, 0, 0}).put(SPEECH_CHEATED_DEATH, new int[] {0, 0, 0})
                .put(SPEECH_IN_PRISON, new int[] {0, 0, 0}).put(SPEECH_101, new int[] {0, 0, 0})
                .put(SPEECH_PICK_ME, new int[] {4, 0, 0}).put(SPEECH_AWAKEN, new int[] {0, 0, 0})
                .put(SPEECH_ID_MONSTER_WEAK, new int[] {10, 0, 0}).put(SPEECH_ID_MONSTER_STRONG, new int[] {11, 0, 0})
                .put(SPEECH_ID_MONSTER_FAIL, new int[] {12, 0, 0}).put(SPEECH_LAST_MAN_STANDING, new int[] {39, 0, 0})
                .put(SPEECH_NOT_ENOUGH_FOOD, new int[] {14, 0, 0}).put(SPEECH_DEATH_BLOW, new int[] {17, 0, 0})
                .put(SPEECH_110, new int[] {0, 0, 0})
                .build();
    }

    // The arguments are the leading variants, the rest of the five are PORTRAIT_INVALID.
    private static PortraitId[] portraits(PortraitId... ids) {
        PortraitId[] result = {PORTRAIT_INVALID, PORTRAIT_INVALID, PORTRAIT_INVALID, PORTRAIT_INVALID,
                PORTRAIT_INVALID};
        System.arraycopy(ids, 0, result, 0, ids.length);
        return result;
    }

    private static IndexedArray<SpeechId, PortraitId[]> portraitVariantsTable() {
        return IndexedArray.<SpeechId, PortraitId[]>builder(Segment.of(SPEECH_FIRST, SPEECH_LAST))
                .put(SPEECH_NONE, portraits())
                .put(SPEECH_KILL_WEAK_ENEMY, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE, PORTRAIT_45))
                .put(SPEECH_KILL_STRONG_ENEMY, portraits(PORTRAIT_47, PORTRAIT_53))
                .put(SPEECH_STORE_CLOSED, portraits(PORTRAIT_NO))
                .put(SPEECH_TRAP_DISARMED, portraits(PORTRAIT_47))
                .put(SPEECH_TRAP_EXPLODED, portraits(PORTRAIT_41, PORTRAIT_42))
                .put(SPEECH_AVOID_DAMAGE, portraits(PORTRAIT_AVOID_DAMAGE))
                // TODO(captainurist): Something's off here. PORTRAIT_TALK is a special animated portrait that's
                // played back for the length of the speech sound.
                .put(SPEECH_ID_ITEM_WEAK, portraits(
                        PORTRAIT_TALK, PORTRAIT_MOUTH_OPEN_WIDE, PORTRAIT_MOUTH_OPEN_A, PORTRAIT_MOUTH_OPEN_O, 
                        PORTRAIT_45))
                .put(SPEECH_ID_ITEM_STRONG, portraits(PORTRAIT_47))
                .put(SPEECH_ID_ITEM_FAIL, portraits(PORTRAIT_43, PORTRAIT_48))
                .put(SPEECH_REPAIR_SUCCESS, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_REPAIR_FAIL, portraits(PORTRAIT_SAD))
                .put(SPEECH_SET_QUICK_SPELL, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_CANT_REST_HERE, portraits(PORTRAIT_NO))
                .put(SPEECH_SKILL_INCREASE, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE, PORTRAIT_45))
                .put(SPEECH_NO_ROOM, portraits(PORTRAIT_NO))
                .put(SPEECH_POTION_SUCCESS, portraits(PORTRAIT_WIDE_SMILE, PORTRAIT_47))
                .put(SPEECH_POTION_EXPLODE, portraits(PORTRAIT_41, PORTRAIT_42))
                .put(SPEECH_DOOR_LOCKED, portraits(PORTRAIT_NO))
                .put(SPEECH_WONT_BUDGE, portraits(PORTRAIT_51))
                .put(SPEECH_CANT_LEARN_SPELL, portraits(PORTRAIT_NO))
                .put(SPEECH_LEARN_SPELL, portraits(PORTRAIT_YES))
                .put(SPEECH_GOOD_DAY, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_GOOD_EVENING, portraits(PORTRAIT_53))
                .put(SPEECH_DAMAGED, portraits(
                        PORTRAIT_DMGRECVD_MINOR, PORTRAIT_DMGRECVD_MODERATE, PORTRAIT_DMGRECVD_MAJOR))
                .put(SPEECH_WEAK, portraits(PORTRAIT_WEAK))
                .put(SPEECH_FEAR, portraits(PORTRAIT_FEAR))
                .put(SPEECH_POISONED, portraits(PORTRAIT_POISONED))
                .put(SPEECH_DISEASED, portraits(PORTRAIT_DISEASED))
                .put(SPEECH_INSANE, portraits(PORTRAIT_INSANE))
                .put(SPEECH_CURSED, portraits(PORTRAIT_CURSED))
                .put(SPEECH_DRUNK, portraits(PORTRAIT_DRUNK))
                .put(SPEECH_UNCONSCIOUS, portraits(PORTRAIT_UNCONSCIOUS))
                .put(SPEECH_DEAD, portraits())
                .put(SPEECH_PETRIFIED, portraits(PORTRAIT_PETRIFIED))
                .put(SPEECH_ERADICATED, portraits())
                .put(SPEECH_DRINK_POTION, portraits(PORTRAIT_SMILE))
                .put(SPEECH_READ_SCROLL, portraits(PORTRAIT_49))
                .put(SPEECH_NOT_ENOUGH_GOLD, portraits(PORTRAIT_NO))
                .put(SPEECH_CANT_EQUIP, portraits(PORTRAIT_NO))
                .put(SPEECH_ITEM_BROKEN, portraits(PORTRAIT_41, PORTRAIT_42))
                .put(SPEECH_SP_DRAINED, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_AGING, portraits(PORTRAIT_SCARED))
                .put(SPEECH_SPELL_FAILED, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_DAMAGED_PARTY, portraits(PORTRAIT_41, PORTRAIT_42))
                .put(SPEECH_TIRED, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_ENTER_DUNGEON, portraits(PORTRAIT_TALK))
                .put(SPEECH_LEAVE_DUNGEON, portraits(PORTRAIT_TALK))
                .put(SPEECH_BADLY_HURT, portraits(PORTRAIT_SCARED))
                .put(SPEECH_CAST_SPELL, portraits(PORTRAIT_CAST_SPELL))
                .put(SPEECH_SHOOT, portraits(PORTRAIT_SAD))
                .put(SPEECH_ATTACK_HIT, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_ATTACK_MISS, portraits(PORTRAIT_48, PORTRAIT_49, PORTRAIT_50))
                .put(SPEECH_BEG, portraits(PORTRAIT_44))
                .put(SPEECH_BEG_FAIL, portraits(PORTRAIT_48))
                .put(SPEECH_THREAT, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE, PORTRAIT_45))
                .put(SPEECH_THREAT_FAIL, portraits(PORTRAIT_41, PORTRAIT_42))
                .put(SPEECH_BRIBE, portraits(PORTRAIT_47))
                .put(SPEECH_BRIBE_FAIL, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_NPC_DONT_TALK, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_FOUND_ITEM, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_HIRE_NPC, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_62, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_LOOK_UP, portraits(PORTRAIT_LOOK_UP))
                .put(SPEECH_LOOK_DOWN, portraits(PORTRAIT_LOOK_DOWN))
                .put(SPEECH_YELL, portraits(PORTRAIT_SCARED))
                .put(SPEECH_FALLING, portraits(PORTRAIT_FEAR))
                .put(SPEECH_PACKS_FULL, portraits(PORTRAIT_NO))
                .put(SPEECH_TAVERN_DRINK, portraits(PORTRAIT_SMILE))
                .put(SPEECH_TAVERN_GOT_DRUNK, portraits(PORTRAIT_52))
                .put(SPEECH_TAVERN_TIP, portraits(PORTRAIT_45))
                .put(SPEECH_TRAVEL_HORSE, portraits(PORTRAIT_YES))
                .put(SPEECH_TRAVEL_BOAT, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_SHOP_IDENTIFY, portraits(PORTRAIT_49))
                .put(SPEECH_SHOP_REPAIR, portraits(PORTRAIT_48))
                .put(SPEECH_ITEM_BUY, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE, PORTRAIT_45))
                .put(SPEECH_ALREADY_INDENTIFIED, portraits(PORTRAIT_48))
                .put(SPEECH_ITEM_SOLD, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE, PORTRAIT_45))
                .put(SPEECH_SKILL_LEARNED, portraits(PORTRAIT_47))
                .put(SPEECH_WRONG_SHOP, portraits(PORTRAIT_48))
                .put(SPEECH_SHOP_RUDE, portraits(PORTRAIT_SAD, PORTRAIT_48))
                .put(SPEECH_BANK_DEPOSIT, portraits(PORTRAIT_48, PORTRAIT_49))
                .put(SPEECH_TEMPLE_HEAL, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_TEMPLE_DONATE, portraits(PORTRAIT_PURSE_LIPS_3))
                .put(SPEECH_HELLO_HOUSE, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_SKILL_MASTERY_INC, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_JOINED_GUILD, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_LEVEL_UP, portraits(PORTRAIT_47))
                .put(SPEECH_88, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_89, portraits(PORTRAIT_48))
                .put(SPEECH_90, portraits())
                .put(SPEECH_STAT_BONUS_INC, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_STAT_BASE_INC, portraits(PORTRAIT_47))
                .put(SPEECH_QUEST_GOT, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_94, portraits())
                .put(SPEECH_95, portraits())
                .put(SPEECH_AWARD_GOT, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_97, portraits(PORTRAIT_WIDE_SMILE))
                .put(SPEECH_AFRAID_SILENT, portraits(PORTRAIT_FEAR))
                .put(SPEECH_CHEATED_DEATH, portraits(PORTRAIT_SMILE, PORTRAIT_WIDE_SMILE))
                .put(SPEECH_IN_PRISON, portraits(PORTRAIT_44))
                .put(SPEECH_101, portraits(PORTRAIT_48))
                .put(SPEECH_PICK_ME, portraits())
                .put(SPEECH_AWAKEN, portraits(PORTRAIT_WAKE_UP))
                .put(SPEECH_ID_MONSTER_WEAK, portraits(PORTRAIT_45))
                .put(SPEECH_ID_MONSTER_STRONG, portraits(PORTRAIT_47))
                .put(SPEECH_ID_MONSTER_FAIL, portraits(PORTRAIT_43, PORTRAIT_48))
                .put(SPEECH_LAST_MAN_STANDING, portraits(PORTRAIT_48))
                .put(SPEECH_NOT_ENOUGH_FOOD, portraits(PORTRAIT_48))
                .put(SPEECH_DEATH_BLOW, portraits())
                .put(SPEECH_110, portraits()) // Not in the original game's table.
                .build();
    }

    private static IndexedArray<Skill, Duration> baseRecoveryTimesTable() {
        // Skills that aren't listed below aren't accessed.
        IndexedArray<Skill, Duration> result = IndexedArray.filled(Segment.of(SKILL_FIRST, SKILL_LAST),
                Duration::new);

        // Base recovery value for staffs, and for unarmed combat w/o the unarmed skill.
        result.set(SKILL_STAFF, Duration.fromTicks(100));

        // Base recovery for unarmed combat when the character has unarmed skill. Original binary was reading this
        // value from an entry for CHARACTER_SKILL_DAGGER, in OE we have a separate table entry.
        result.set(SKILL_UNARMED, Duration.fromTicks(60));

        // Base recovery values for different weapon types.
        result.set(SKILL_SWORD, Duration.fromTicks(90));
        result.set(SKILL_DAGGER, Duration.fromTicks(60));
        result.set(SKILL_AXE, Duration.fromTicks(100));
        result.set(SKILL_SPEAR, Duration.fromTicks(80));
        result.set(SKILL_BOW, Duration.fromTicks(100));
        result.set(SKILL_MACE, Duration.fromTicks(80));
        result.set(SKILL_BLASTER, Duration.fromTicks(30));

        // Base recovery penalties for different armor types.
        result.set(SKILL_SHIELD, Duration.fromTicks(10));
        result.set(SKILL_LEATHER, Duration.fromTicks(10));
        result.set(SKILL_CHAIN, Duration.fromTicks(20));
        result.set(SKILL_PLATE, Duration.fromTicks(30));

        // Recovery penalty for wetsuits.
        result.set(SKILL_MISC, new Duration());

        // In MM6 clubs had 100 base recovery, in MM7/MM8 they don't have base recovery, and so they were always capped
        // by minimal recovery for melee weapons (30). Was this change was intentional to make them more viable, or
        // they were just forgotten?
        result.set(SKILL_CLUB, Duration.fromTicks(100));
        return result;
    }

    private static <V> IndexedArray.Builder<Skill, V> bySkill() {
        return IndexedArray.builder(Segment.of(SKILL_FIRST, SKILL_LAST));
    }

    private static List<IndexedArray<Skill, SkillAffinity>> skillAvailabilityTable() {
        return List.of(
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_DENIED).put(SKILL_AXE, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_AVAILABLE).put(SKILL_BOW, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MACE, SKILL_AFFINITY_AVAILABLE).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_AVAILABLE).put(SKILL_LEATHER, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_AVAILABLE).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_DENIED).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_AVAILABLE).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_AVAILABLE).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_PRIMARY).put(SKILL_AXE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MACE, SKILL_AFFINITY_DENIED).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_AVAILABLE).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_DENIED).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_AVAILABLE).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DODGE, SKILL_AFFINITY_AVAILABLE).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_STEALING, SKILL_AFFINITY_PRIMARY).put(SKILL_ALCHEMY, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_AVAILABLE).put(SKILL_SWORD, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_AVAILABLE).put(SKILL_AXE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_AVAILABLE).put(SKILL_BOW, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MACE, SKILL_AFFINITY_DENIED).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_DENIED).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_AVAILABLE).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_AVAILABLE).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_PRIMARY).put(SKILL_UNARMED, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_AVAILABLE).put(SKILL_ARMSMASTER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_AVAILABLE).put(SKILL_AXE, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MACE, SKILL_AFFINITY_PRIMARY).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_AVAILABLE).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_PRIMARY).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_AVAILABLE).put(SKILL_REPAIR, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_AVAILABLE).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_DENIED).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_DENIED).put(SKILL_AXE, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_AVAILABLE).put(SKILL_BOW, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_MACE, SKILL_AFFINITY_DENIED).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_AVAILABLE).put(SKILL_AIR, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_WATER, SKILL_AFFINITY_AVAILABLE).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_DENIED).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_DENIED).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_AVAILABLE).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_AVAILABLE).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_AVAILABLE).put(SKILL_AXE, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MACE, SKILL_AFFINITY_DENIED).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_DENIED).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_AVAILABLE).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_PRIMARY).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_DODGE, SKILL_AFFINITY_AVAILABLE).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_AVAILABLE).put(SKILL_ARMSMASTER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_DENIED).put(SKILL_AXE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MACE, SKILL_AFFINITY_PRIMARY).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_AVAILABLE).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_DENIED).put(SKILL_EARTH, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_AVAILABLE).put(SKILL_MIND, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_BODY, SKILL_AFFINITY_PRIMARY).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_AVAILABLE).put(SKILL_REPAIR, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_DENIED).put(SKILL_MEDITATION, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_DENIED).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_AVAILABLE).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_DENIED).put(SKILL_SWORD, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_PRIMARY).put(SKILL_AXE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MACE, SKILL_AFFINITY_AVAILABLE).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_DENIED).put(SKILL_AIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_WATER, SKILL_AFFINITY_AVAILABLE).put(SKILL_EARTH, SKILL_AFFINITY_PRIMARY)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_AVAILABLE).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_AVAILABLE).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_DENIED).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_DENIED).put(SKILL_MEDITATION, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_AVAILABLE).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_DENIED).put(SKILL_ARMSMASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_AVAILABLE).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build(),
                Mm7_data.<SkillAffinity>bySkill()
                        .put(SKILL_STAFF, SKILL_AFFINITY_PRIMARY).put(SKILL_SWORD, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DAGGER, SKILL_AFFINITY_AVAILABLE).put(SKILL_AXE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SPEAR, SKILL_AFFINITY_DENIED).put(SKILL_BOW, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MACE, SKILL_AFFINITY_DENIED).put(SKILL_BLASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_SHIELD, SKILL_AFFINITY_DENIED).put(SKILL_LEATHER, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_CHAIN, SKILL_AFFINITY_DENIED).put(SKILL_PLATE, SKILL_AFFINITY_DENIED)
                        .put(SKILL_FIRE, SKILL_AFFINITY_PRIMARY).put(SKILL_AIR, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_WATER, SKILL_AFFINITY_AVAILABLE).put(SKILL_EARTH, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_SPIRIT, SKILL_AFFINITY_DENIED).put(SKILL_MIND, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODY, SKILL_AFFINITY_DENIED).put(SKILL_LIGHT, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DARK, SKILL_AFFINITY_DENIED).put(SKILL_ITEM_ID, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MERCHANT, SKILL_AFFINITY_AVAILABLE).put(SKILL_REPAIR, SKILL_AFFINITY_DENIED)
                        .put(SKILL_BODYBUILDING, SKILL_AFFINITY_DENIED).put(SKILL_MEDITATION, SKILL_AFFINITY_DENIED)
                        .put(SKILL_PERCEPTION, SKILL_AFFINITY_DENIED).put(SKILL_DIPLOMACY, SKILL_AFFINITY_DENIED)
                        .put(SKILL_THIEVERY, SKILL_AFFINITY_DENIED).put(SKILL_TRAP_DISARM, SKILL_AFFINITY_DENIED)
                        .put(SKILL_DODGE, SKILL_AFFINITY_DENIED).put(SKILL_UNARMED, SKILL_AFFINITY_DENIED)
                        .put(SKILL_MONSTER_ID, SKILL_AFFINITY_AVAILABLE).put(SKILL_ARMSMASTER, SKILL_AFFINITY_DENIED)
                        .put(SKILL_STEALING, SKILL_AFFINITY_DENIED).put(SKILL_ALCHEMY, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_LEARNING, SKILL_AFFINITY_DENIED).put(SKILL_CLUB, SKILL_AFFINITY_AVAILABLE)
                        .put(SKILL_MISC, SKILL_AFFINITY_AVAILABLE)
                        .build());
    }

    private static IndexedArray<CharacterClass, IndexedArray<Skill, Mastery>> skillMaxMasteryTable() {
        return IndexedArray.<CharacterClass, IndexedArray<Skill, Mastery>>builder(Segment.of(CLASS_FIRST, CLASS_LAST))
                .put(CLASS_KNIGHT, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_EXPERT).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_MASTER)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_MASTER)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NOVICE)
                        .put(SKILL_DODGE, MASTERY_EXPERT).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_NOVICE).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_CAVALIER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_EXPERT).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_MASTER)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_MASTER)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NOVICE)
                        .put(SKILL_DODGE, MASTERY_EXPERT).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_NOVICE).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_CHAMPION, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_EXPERT).put(SKILL_SWORD, MASTERY_GRANDMASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_GRANDMASTER).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_GRANDMASTER).put(SKILL_LEATHER, MASTERY_MASTER)
                        .put(SKILL_CHAIN, MASTERY_MASTER).put(SKILL_PLATE, MASTERY_GRANDMASTER)
                        .put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE)
                        .put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE)
                        .put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_GRANDMASTER).put(SKILL_BODYBUILDING, MASTERY_GRANDMASTER)
                        .put(SKILL_MEDITATION, MASTERY_NONE).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NOVICE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NOVICE).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_EXPERT).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_GRANDMASTER).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_NOVICE)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_BLACK_KNIGHT, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_EXPERT).put(SKILL_SWORD, MASTERY_GRANDMASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_GRANDMASTER).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_GRANDMASTER).put(SKILL_LEATHER, MASTERY_MASTER)
                        .put(SKILL_CHAIN, MASTERY_MASTER).put(SKILL_PLATE, MASTERY_GRANDMASTER)
                        .put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE)
                        .put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE)
                        .put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_GRANDMASTER).put(SKILL_BODYBUILDING, MASTERY_GRANDMASTER)
                        .put(SKILL_MEDITATION, MASTERY_NONE).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NOVICE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NOVICE).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_EXPERT).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_GRANDMASTER).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_NOVICE)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_THIEF, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NONE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NOVICE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_MASTER).put(SKILL_REPAIR, MASTERY_NOVICE)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_MASTER)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_MASTER).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_EXPERT).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_ROGUE, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NONE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NOVICE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NOVICE).put(SKILL_AIR, MASTERY_NOVICE)
                        .put(SKILL_WATER, MASTERY_NOVICE).put(SKILL_EARTH, MASTERY_NOVICE)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_MASTER).put(SKILL_REPAIR, MASTERY_NOVICE)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_MASTER)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_MASTER).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_EXPERT).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_SPY, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NONE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_GRANDMASTER).put(SKILL_AXE, MASTERY_NONE)
                        .put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NOVICE)
                        .put(SKILL_LEATHER, MASTERY_GRANDMASTER).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NOVICE).put(SKILL_AIR, MASTERY_NOVICE)
                        .put(SKILL_WATER, MASTERY_NOVICE).put(SKILL_EARTH, MASTERY_NOVICE)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_MASTER).put(SKILL_REPAIR, MASTERY_NOVICE)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_GRANDMASTER)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_GRANDMASTER).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_EXPERT).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_ASSASSIN, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NONE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_GRANDMASTER).put(SKILL_AXE, MASTERY_NONE)
                        .put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NOVICE)
                        .put(SKILL_LEATHER, MASTERY_GRANDMASTER).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NOVICE).put(SKILL_AIR, MASTERY_NOVICE)
                        .put(SKILL_WATER, MASTERY_NOVICE).put(SKILL_EARTH, MASTERY_NOVICE)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_MASTER).put(SKILL_REPAIR, MASTERY_NOVICE)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_GRANDMASTER)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_EXPERT)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_GRANDMASTER).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_EXPERT).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_MONK, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_EXPERT)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_NONE).put(SKILL_REPAIR, MASTERY_NONE)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NOVICE)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_MASTER)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_NOVICE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_INITIATE, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_EXPERT)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NOVICE)
                        .put(SKILL_MIND, MASTERY_NOVICE).put(SKILL_BODY, MASTERY_NOVICE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_NONE).put(SKILL_REPAIR, MASTERY_NONE)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_EXPERT)
                        .put(SKILL_DODGE, MASTERY_MASTER).put(SKILL_UNARMED, MASTERY_MASTER)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_NOVICE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_MASTER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_GRANDMASTER).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_EXPERT)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_EXPERT)
                        .put(SKILL_MIND, MASTERY_EXPERT).put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_NONE).put(SKILL_REPAIR, MASTERY_NONE)
                        .put(SKILL_BODYBUILDING, MASTERY_GRANDMASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_EXPERT)
                        .put(SKILL_DODGE, MASTERY_GRANDMASTER).put(SKILL_UNARMED, MASTERY_GRANDMASTER)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_NOVICE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_GRANDMASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_NINJA, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_GRANDMASTER).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_EXPERT)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NOVICE)
                        .put(SKILL_MIND, MASTERY_NOVICE).put(SKILL_BODY, MASTERY_NOVICE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_NONE).put(SKILL_REPAIR, MASTERY_NONE)
                        .put(SKILL_BODYBUILDING, MASTERY_GRANDMASTER).put(SKILL_MEDITATION, MASTERY_NONE)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_MASTER)
                        .put(SKILL_DODGE, MASTERY_GRANDMASTER).put(SKILL_UNARMED, MASTERY_GRANDMASTER)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_MASTER)
                        .put(SKILL_STEALING, MASTERY_EXPERT).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_GRANDMASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_PALADIN, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_MASTER)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_MASTER)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NOVICE)
                        .put(SKILL_MIND, MASTERY_NOVICE).put(SKILL_BODY, MASTERY_NOVICE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_EXPERT)
                        .put(SKILL_PERCEPTION, MASTERY_NOVICE).put(SKILL_DIPLOMACY, MASTERY_MASTER)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NOVICE).put(SKILL_UNARMED, MASTERY_NOVICE)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_EXPERT)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_NOVICE).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_CRUSADER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_EXPERT).put(SKILL_MACE, MASTERY_MASTER)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_MASTER)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_EXPERT)
                        .put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_EXPERT)
                        .put(SKILL_MIND, MASTERY_EXPERT).put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_MASTER).put(SKILL_MEDITATION, MASTERY_EXPERT)
                        .put(SKILL_PERCEPTION, MASTERY_NOVICE).put(SKILL_DIPLOMACY, MASTERY_MASTER)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NOVICE).put(SKILL_UNARMED, MASTERY_NOVICE)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_EXPERT)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_NOVICE).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_HERO, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_GRANDMASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_GRANDMASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NOVICE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_GRANDMASTER).put(SKILL_BODYBUILDING, MASTERY_MASTER)
                        .put(SKILL_MEDITATION, MASTERY_EXPERT).put(SKILL_PERCEPTION, MASTERY_NOVICE)
                        .put(SKILL_DIPLOMACY, MASTERY_GRANDMASTER).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NOVICE)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_NOVICE)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_VILLIAN, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_MASTER)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_GRANDMASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_GRANDMASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_MASTER).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NOVICE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_GRANDMASTER).put(SKILL_BODYBUILDING, MASTERY_MASTER)
                        .put(SKILL_MEDITATION, MASTERY_EXPERT).put(SKILL_PERCEPTION, MASTERY_NOVICE)
                        .put(SKILL_DIPLOMACY, MASTERY_GRANDMASTER).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NOVICE)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_NOVICE)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_ARCHER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NOVICE).put(SKILL_AIR, MASTERY_NOVICE)
                        .put(SKILL_WATER, MASTERY_NOVICE).put(SKILL_EARTH, MASTERY_NOVICE)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_EXPERT)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_EXPERT)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NOVICE)
                        .put(SKILL_DODGE, MASTERY_EXPERT).put(SKILL_UNARMED, MASTERY_NOVICE)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_EXPERT)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_WARRIOR_MAGE, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_EXPERT).put(SKILL_AIR, MASTERY_EXPERT)
                        .put(SKILL_WATER, MASTERY_EXPERT).put(SKILL_EARTH, MASTERY_EXPERT)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_EXPERT).put(SKILL_REPAIR, MASTERY_EXPERT)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_EXPERT)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_NONE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NOVICE)
                        .put(SKILL_DODGE, MASTERY_EXPERT).put(SKILL_UNARMED, MASTERY_NOVICE)
                        .put(SKILL_MONSTER_ID, MASTERY_NONE).put(SKILL_ARMSMASTER, MASTERY_EXPERT)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_NONE)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_MASTER_ARCHER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_GRANDMASTER)
                        .put(SKILL_MACE, MASTERY_NONE).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_NONE).put(SKILL_LEATHER, MASTERY_MASTER)
                        .put(SKILL_CHAIN, MASTERY_GRANDMASTER).put(SKILL_PLATE, MASTERY_NONE)
                        .put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER).put(SKILL_WATER, MASTERY_MASTER)
                        .put(SKILL_EARTH, MASTERY_MASTER).put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE)
                        .put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NOVICE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_EXPERT).put(SKILL_BODYBUILDING, MASTERY_EXPERT)
                        .put(SKILL_MEDITATION, MASTERY_EXPERT).put(SKILL_PERCEPTION, MASTERY_GRANDMASTER)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_EXPERT).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_SNIPER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_EXPERT)
                        .put(SKILL_SPEAR, MASTERY_MASTER).put(SKILL_BOW, MASTERY_GRANDMASTER)
                        .put(SKILL_MACE, MASTERY_NONE).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_NONE).put(SKILL_LEATHER, MASTERY_MASTER)
                        .put(SKILL_CHAIN, MASTERY_GRANDMASTER).put(SKILL_PLATE, MASTERY_NONE)
                        .put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER).put(SKILL_WATER, MASTERY_MASTER)
                        .put(SKILL_EARTH, MASTERY_MASTER).put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE)
                        .put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NOVICE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_EXPERT).put(SKILL_BODYBUILDING, MASTERY_EXPERT)
                        .put(SKILL_MEDITATION, MASTERY_EXPERT).put(SKILL_PERCEPTION, MASTERY_GRANDMASTER)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_EXPERT).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_NONE)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_NONE).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_RANGER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE).put(SKILL_AIR, MASTERY_NONE)
                        .put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NOVICE)
                        .put(SKILL_MERCHANT, MASTERY_NOVICE).put(SKILL_REPAIR, MASTERY_NOVICE)
                        .put(SKILL_BODYBUILDING, MASTERY_EXPERT).put(SKILL_MEDITATION, MASTERY_NOVICE)
                        .put(SKILL_PERCEPTION, MASTERY_MASTER).put(SKILL_DIPLOMACY, MASTERY_EXPERT)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_EXPERT)
                        .put(SKILL_DODGE, MASTERY_EXPERT).put(SKILL_UNARMED, MASTERY_NOVICE)
                        .put(SKILL_MONSTER_ID, MASTERY_MASTER).put(SKILL_ARMSMASTER, MASTERY_EXPERT)
                        .put(SKILL_STEALING, MASTERY_EXPERT).put(SKILL_ALCHEMY, MASTERY_NOVICE)
                        .put(SKILL_LEARNING, MASTERY_EXPERT).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_HUNTER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_MASTER)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NOVICE).put(SKILL_AIR, MASTERY_NOVICE)
                        .put(SKILL_WATER, MASTERY_NOVICE).put(SKILL_EARTH, MASTERY_NOVICE)
                        .put(SKILL_SPIRIT, MASTERY_NOVICE).put(SKILL_MIND, MASTERY_NOVICE)
                        .put(SKILL_BODY, MASTERY_NOVICE).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NOVICE).put(SKILL_MERCHANT, MASTERY_NOVICE)
                        .put(SKILL_REPAIR, MASTERY_NOVICE).put(SKILL_BODYBUILDING, MASTERY_EXPERT)
                        .put(SKILL_MEDITATION, MASTERY_NOVICE).put(SKILL_PERCEPTION, MASTERY_MASTER)
                        .put(SKILL_DIPLOMACY, MASTERY_EXPERT).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_EXPERT).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_MASTER)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_EXPERT)
                        .put(SKILL_ALCHEMY, MASTERY_NOVICE).put(SKILL_LEARNING, MASTERY_EXPERT)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_RANGER_LORD, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_GRANDMASTER)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_EXPERT).put(SKILL_AIR, MASTERY_EXPERT)
                        .put(SKILL_WATER, MASTERY_EXPERT).put(SKILL_EARTH, MASTERY_EXPERT)
                        .put(SKILL_SPIRIT, MASTERY_EXPERT).put(SKILL_MIND, MASTERY_EXPERT)
                        .put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NOVICE).put(SKILL_MERCHANT, MASTERY_NOVICE)
                        .put(SKILL_REPAIR, MASTERY_NOVICE).put(SKILL_BODYBUILDING, MASTERY_EXPERT)
                        .put(SKILL_MEDITATION, MASTERY_NOVICE).put(SKILL_PERCEPTION, MASTERY_MASTER)
                        .put(SKILL_DIPLOMACY, MASTERY_EXPERT).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_EXPERT).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_GRANDMASTER)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_EXPERT)
                        .put(SKILL_ALCHEMY, MASTERY_NOVICE).put(SKILL_LEARNING, MASTERY_EXPERT)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_BOUNTY_HUNTER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_EXPERT)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_GRANDMASTER)
                        .put(SKILL_SPEAR, MASTERY_EXPERT).put(SKILL_BOW, MASTERY_MASTER).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_MASTER).put(SKILL_CHAIN, MASTERY_MASTER)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_EXPERT).put(SKILL_AIR, MASTERY_EXPERT)
                        .put(SKILL_WATER, MASTERY_EXPERT).put(SKILL_EARTH, MASTERY_EXPERT)
                        .put(SKILL_SPIRIT, MASTERY_EXPERT).put(SKILL_MIND, MASTERY_EXPERT)
                        .put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NOVICE).put(SKILL_MERCHANT, MASTERY_NOVICE)
                        .put(SKILL_REPAIR, MASTERY_NOVICE).put(SKILL_BODYBUILDING, MASTERY_EXPERT)
                        .put(SKILL_MEDITATION, MASTERY_NOVICE).put(SKILL_PERCEPTION, MASTERY_MASTER)
                        .put(SKILL_DIPLOMACY, MASTERY_EXPERT).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_EXPERT).put(SKILL_DODGE, MASTERY_EXPERT)
                        .put(SKILL_UNARMED, MASTERY_NOVICE).put(SKILL_MONSTER_ID, MASTERY_GRANDMASTER)
                        .put(SKILL_ARMSMASTER, MASTERY_EXPERT).put(SKILL_STEALING, MASTERY_EXPERT)
                        .put(SKILL_ALCHEMY, MASTERY_NOVICE).put(SKILL_LEARNING, MASTERY_EXPERT)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_CLERIC, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE).put(SKILL_DAGGER, MASTERY_NONE)
                        .put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_MASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_EXPERT).put(SKILL_MIND, MASTERY_EXPERT)
                        .put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_MASTER)
                        .put(SKILL_REPAIR, MASTERY_MASTER).put(SKILL_BODYBUILDING, MASTERY_NOVICE)
                        .put(SKILL_MEDITATION, MASTERY_MASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_MASTER).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NONE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_EXPERT).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_PRIEST, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE).put(SKILL_DAGGER, MASTERY_NONE)
                        .put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_MASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_NONE).put(SKILL_MERCHANT, MASTERY_MASTER)
                        .put(SKILL_REPAIR, MASTERY_MASTER).put(SKILL_BODYBUILDING, MASTERY_NOVICE)
                        .put(SKILL_MEDITATION, MASTERY_MASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_MASTER).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NONE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_EXPERT).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_PRIEST_OF_SUN, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE).put(SKILL_DAGGER, MASTERY_NONE)
                        .put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_MASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_GRANDMASTER).put(SKILL_MIND, MASTERY_GRANDMASTER)
                        .put(SKILL_BODY, MASTERY_GRANDMASTER).put(SKILL_LIGHT, MASTERY_GRANDMASTER)
                        .put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_GRANDMASTER).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_NOVICE).put(SKILL_MEDITATION, MASTERY_MASTER)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_MASTER)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NONE).put(SKILL_UNARMED, MASTERY_NONE)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_NONE)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_PRIEST_OF_MOON, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE).put(SKILL_DAGGER, MASTERY_NONE)
                        .put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE).put(SKILL_BOW, MASTERY_EXPERT)
                        .put(SKILL_MACE, MASTERY_MASTER).put(SKILL_BLASTER, MASTERY_GRANDMASTER)
                        .put(SKILL_SHIELD, MASTERY_MASTER).put(SKILL_LEATHER, MASTERY_EXPERT)
                        .put(SKILL_CHAIN, MASTERY_EXPERT).put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_NONE)
                        .put(SKILL_AIR, MASTERY_NONE).put(SKILL_WATER, MASTERY_NONE).put(SKILL_EARTH, MASTERY_NONE)
                        .put(SKILL_SPIRIT, MASTERY_GRANDMASTER).put(SKILL_MIND, MASTERY_GRANDMASTER)
                        .put(SKILL_BODY, MASTERY_GRANDMASTER).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_GRANDMASTER).put(SKILL_ITEM_ID, MASTERY_NONE)
                        .put(SKILL_MERCHANT, MASTERY_GRANDMASTER).put(SKILL_REPAIR, MASTERY_MASTER)
                        .put(SKILL_BODYBUILDING, MASTERY_NOVICE).put(SKILL_MEDITATION, MASTERY_MASTER)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_MASTER)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NONE).put(SKILL_UNARMED, MASTERY_NONE)
                        .put(SKILL_MONSTER_ID, MASTERY_EXPERT).put(SKILL_ARMSMASTER, MASTERY_NONE)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_EXPERT)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_DRUID, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_EXPERT).put(SKILL_AIR, MASTERY_EXPERT)
                        .put(SKILL_WATER, MASTERY_EXPERT).put(SKILL_EARTH, MASTERY_EXPERT)
                        .put(SKILL_SPIRIT, MASTERY_EXPERT).put(SKILL_MIND, MASTERY_EXPERT)
                        .put(SKILL_BODY, MASTERY_EXPERT).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_EXPERT).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_NONE).put(SKILL_BODYBUILDING, MASTERY_NONE)
                        .put(SKILL_MEDITATION, MASTERY_MASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NOVICE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_MASTER).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_GREAT_DRUID, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER)
                        .put(SKILL_WATER, MASTERY_MASTER).put(SKILL_EARTH, MASTERY_MASTER)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_EXPERT).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_NONE).put(SKILL_BODYBUILDING, MASTERY_NONE)
                        .put(SKILL_MEDITATION, MASTERY_MASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NOVICE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_MASTER).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_ARCH_DRUID, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER)
                        .put(SKILL_WATER, MASTERY_MASTER).put(SKILL_EARTH, MASTERY_MASTER)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_EXPERT).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_NONE).put(SKILL_BODYBUILDING, MASTERY_NONE)
                        .put(SKILL_MEDITATION, MASTERY_GRANDMASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NOVICE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_GRANDMASTER).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_WARLOCK, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_NOVICE).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_MASTER).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_EXPERT)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_EXPERT)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER)
                        .put(SKILL_WATER, MASTERY_MASTER).put(SKILL_EARTH, MASTERY_MASTER)
                        .put(SKILL_SPIRIT, MASTERY_MASTER).put(SKILL_MIND, MASTERY_MASTER)
                        .put(SKILL_BODY, MASTERY_MASTER).put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_EXPERT).put(SKILL_MERCHANT, MASTERY_EXPERT)
                        .put(SKILL_REPAIR, MASTERY_NONE).put(SKILL_BODYBUILDING, MASTERY_NONE)
                        .put(SKILL_MEDITATION, MASTERY_GRANDMASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NONE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_EXPERT)
                        .put(SKILL_ARMSMASTER, MASTERY_NOVICE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_GRANDMASTER).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_SORCERER, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_EXPERT).put(SKILL_AIR, MASTERY_EXPERT)
                        .put(SKILL_WATER, MASTERY_EXPERT).put(SKILL_EARTH, MASTERY_EXPERT)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_NOVICE).put(SKILL_REPAIR, MASTERY_EXPERT)
                        .put(SKILL_BODYBUILDING, MASTERY_NONE).put(SKILL_MEDITATION, MASTERY_MASTER)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NONE).put(SKILL_UNARMED, MASTERY_NONE)
                        .put(SKILL_MONSTER_ID, MASTERY_MASTER).put(SKILL_ARMSMASTER, MASTERY_NONE)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_MASTER)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_WIZARD, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_MASTER).put(SKILL_AIR, MASTERY_MASTER)
                        .put(SKILL_WATER, MASTERY_MASTER).put(SKILL_EARTH, MASTERY_MASTER)
                        .put(SKILL_SPIRIT, MASTERY_NONE).put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_NONE).put(SKILL_DARK, MASTERY_NONE).put(SKILL_ITEM_ID, MASTERY_MASTER)
                        .put(SKILL_MERCHANT, MASTERY_NOVICE).put(SKILL_REPAIR, MASTERY_EXPERT)
                        .put(SKILL_BODYBUILDING, MASTERY_NONE).put(SKILL_MEDITATION, MASTERY_MASTER)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NONE).put(SKILL_UNARMED, MASTERY_NONE)
                        .put(SKILL_MONSTER_ID, MASTERY_MASTER).put(SKILL_ARMSMASTER, MASTERY_NONE)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_MASTER)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_ARCHAMGE, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_GRANDMASTER)
                        .put(SKILL_AIR, MASTERY_GRANDMASTER).put(SKILL_WATER, MASTERY_GRANDMASTER)
                        .put(SKILL_EARTH, MASTERY_GRANDMASTER).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE)
                        .put(SKILL_LIGHT, MASTERY_GRANDMASTER).put(SKILL_DARK, MASTERY_NONE)
                        .put(SKILL_ITEM_ID, MASTERY_GRANDMASTER).put(SKILL_MERCHANT, MASTERY_NOVICE)
                        .put(SKILL_REPAIR, MASTERY_EXPERT).put(SKILL_BODYBUILDING, MASTERY_NONE)
                        .put(SKILL_MEDITATION, MASTERY_MASTER).put(SKILL_PERCEPTION, MASTERY_EXPERT)
                        .put(SKILL_DIPLOMACY, MASTERY_NOVICE).put(SKILL_THIEVERY, MASTERY_NONE)
                        .put(SKILL_TRAP_DISARM, MASTERY_NONE).put(SKILL_DODGE, MASTERY_NONE)
                        .put(SKILL_UNARMED, MASTERY_NONE).put(SKILL_MONSTER_ID, MASTERY_GRANDMASTER)
                        .put(SKILL_ARMSMASTER, MASTERY_NONE).put(SKILL_STEALING, MASTERY_NONE)
                        .put(SKILL_ALCHEMY, MASTERY_MASTER).put(SKILL_LEARNING, MASTERY_MASTER)
                        .put(SKILL_CLUB, MASTERY_NOVICE).put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .put(CLASS_LICH, Mm7_data.<Mastery>bySkill()
                        .put(SKILL_STAFF, MASTERY_MASTER).put(SKILL_SWORD, MASTERY_NONE)
                        .put(SKILL_DAGGER, MASTERY_EXPERT).put(SKILL_AXE, MASTERY_NONE).put(SKILL_SPEAR, MASTERY_NONE)
                        .put(SKILL_BOW, MASTERY_NOVICE).put(SKILL_MACE, MASTERY_NONE)
                        .put(SKILL_BLASTER, MASTERY_GRANDMASTER).put(SKILL_SHIELD, MASTERY_NONE)
                        .put(SKILL_LEATHER, MASTERY_EXPERT).put(SKILL_CHAIN, MASTERY_NONE)
                        .put(SKILL_PLATE, MASTERY_NONE).put(SKILL_FIRE, MASTERY_GRANDMASTER)
                        .put(SKILL_AIR, MASTERY_GRANDMASTER).put(SKILL_WATER, MASTERY_GRANDMASTER)
                        .put(SKILL_EARTH, MASTERY_GRANDMASTER).put(SKILL_SPIRIT, MASTERY_NONE)
                        .put(SKILL_MIND, MASTERY_NONE).put(SKILL_BODY, MASTERY_NONE).put(SKILL_LIGHT, MASTERY_NONE)
                        .put(SKILL_DARK, MASTERY_GRANDMASTER).put(SKILL_ITEM_ID, MASTERY_GRANDMASTER)
                        .put(SKILL_MERCHANT, MASTERY_NOVICE).put(SKILL_REPAIR, MASTERY_EXPERT)
                        .put(SKILL_BODYBUILDING, MASTERY_NONE).put(SKILL_MEDITATION, MASTERY_MASTER)
                        .put(SKILL_PERCEPTION, MASTERY_EXPERT).put(SKILL_DIPLOMACY, MASTERY_NOVICE)
                        .put(SKILL_THIEVERY, MASTERY_NONE).put(SKILL_TRAP_DISARM, MASTERY_NONE)
                        .put(SKILL_DODGE, MASTERY_NONE).put(SKILL_UNARMED, MASTERY_NONE)
                        .put(SKILL_MONSTER_ID, MASTERY_GRANDMASTER).put(SKILL_ARMSMASTER, MASTERY_NONE)
                        .put(SKILL_STEALING, MASTERY_NONE).put(SKILL_ALCHEMY, MASTERY_MASTER)
                        .put(SKILL_LEARNING, MASTERY_MASTER).put(SKILL_CLUB, MASTERY_NOVICE)
                        .put(SKILL_MISC, MASTERY_NOVICE)
                        .build())
                .build();
    }
}
