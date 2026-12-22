package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.HitMap;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.BodyType;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.InventoryZone;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemSlot;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Race;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.engine.spells.SpellCastFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_EXIT_DIALOGUE;
import static org.jenroth.engine.LstrId.LSTR_LEVEL;
import static org.jenroth.engine.LstrId.LSTR_NONE;
import static org.jenroth.engine.Mm7_data.*;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allBodyTypes;
import static org.jenroth.engine.objects.CharacterEnumFunctions.humanBodyType;
import static org.jenroth.engine.objects.ItemEnumFunctions.allRingSlots;
import static org.jenroth.engine.objects.ItemEnumFunctions.isAncientWeapon;
import static org.jenroth.engine.objects.ItemEnumFunctions.itemSlotsForItemType;
import static org.jenroth.engine.objects.ItemEnumFunctions.ringSlot;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.GUIWindow.*;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.ItemGrid.itemOffset;
import static org.jenroth.gui.ui.ItemGrid.mapFromInventoryGrid;
import static org.jenroth.gui.ui.ItemGrid.mapToInventoryGrid;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public final class UICharacter {
    private UICharacter() {
    }

    public static final HitMap<Integer> equipmentHitMap = new HitMap<>();

    public static int bRingsShownInCharScreen; // 5118E0

    public static GraphicsImage ui_character_skills_background;
    public static GraphicsImage ui_character_awards_background;
    public static GraphicsImage ui_character_stats_background;
    public static GraphicsImage ui_character_inventory_background;
    public static GraphicsImage ui_character_inventory_background_strip;
    public static GraphicsImage ui_character_inventory_paperdoll_background;
    private static GraphicsImage ui_character_inventory_magnification_glass;
    private static GraphicsImage ui_character_inventory_paperdoll_rings_background;

    static GraphicsImage scrollstop;

    public static final GraphicsImage[] paperdoll_dbrds = new GraphicsImage[16];

    static Recti savedInventoryLeftClickButtonRect = new Recti();

    public static void set_default_ui_skin_colors() {
        ui_mainmenu_copyright_color = colorTable.White;

        ui_character_tooltip_header_default_color = colorTable.PaleCanary;
        ui_character_default_text_color = colorTable.White;
        ui_character_header_text_color = colorTable.PaleCanary;
        ui_character_bonus_text_color = colorTable.Green;
        ui_character_bonus_text_color_neg = colorTable.Red;

        ui_character_skill_upgradeable_color = colorTable.BoltBlue;
        ui_character_skill_default_color = colorTable.Red;
        ui_character_skill_highlight_color = colorTable.Red;

        ui_character_stat_default_color = colorTable.White;
        ui_character_stat_buffed_color = colorTable.Green;
        ui_character_stat_debuffed_color = colorTable.Scarlet;

        ui_character_skillinfo_can_learn = colorTable.White;
        ui_character_skillinfo_can_learn_gm = colorTable.Yellow;
        ui_character_skillinfo_cant_learn = colorTable.Red;

        ui_character_condition_normal_color = colorTable.White;
        ui_character_condition_light_color = colorTable.Green;
        ui_character_condition_moderate_color = colorTable.Sunflower;
        ui_character_condition_severe_color = colorTable.Scarlet;

        ui_character_award_color[0] = colorTable.Magenta;
        ui_character_award_color[1] = colorTable.Malibu;
        ui_character_award_color[2] = colorTable.MoonRaker;
        ui_character_award_color[3] = colorTable.ScreaminGreen;
        ui_character_award_color[4] = colorTable.Canary;
        ui_character_award_color[5] = colorTable.Mimosa;

        ui_game_minimap_outline_color = colorTable.Blue;
        ui_game_minimap_actor_friendly_color = colorTable.Green;
        ui_game_minimap_actor_hostile_color = colorTable.Red;
        ui_game_minimap_actor_corpse_color = colorTable.Yellow;
        ui_game_minimap_decoration_color_1 = colorTable.White;
        ui_game_minimap_projectile_color = colorTable.Red;
        ui_game_minimap_treasure_color = colorTable.Blue;

        ui_gamemenu_video_gamma_title_color = colorTable.PaleCanary;
        ui_gamemenu_keys_action_name_color = colorTable.White;
        ui_gamemenu_keys_key_selection_blink_color_1 = colorTable.Temptress;
        ui_gamemenu_keys_key_selection_blink_color_2 = colorTable.Sunflower;
        ui_gamemenu_keys_key_default_color = colorTable.White;

        ui_book_quests_title_color = colorTable.White;
        ui_book_quests_text_color = colorTable.White;
        ui_book_autonotes_title_color = colorTable.White;
        ui_book_autonotes_text_color = colorTable.White;
        ui_book_map_title_color = colorTable.White;
        ui_book_map_coordinates_color = colorTable.White;

        ui_book_calendar_title_color = colorTable.White;
        ui_book_calendar_time_color = colorTable.Tundora;
        ui_book_calendar_day_color = colorTable.Tundora;
        ui_book_calendar_month_color = colorTable.Tundora;
        ui_book_calendar_year_color = colorTable.Tundora;
        ui_book_calendar_moon_color = colorTable.Tundora;
        ui_book_calendar_location_color = colorTable.Tundora;

        ui_book_journal_title_color = colorTable.White;
        ui_book_journal_text_color = colorTable.White;
        ui_book_journal_text_shadow = colorTable.Black;

        ui_game_dialogue_npc_name_color = colorTable.EasternBlue;
        ui_game_dialogue_option_highlight_color = colorTable.Sunflower;
        ui_game_dialogue_option_normal_color = colorTable.White;

        ui_house_player_cant_interact_color = colorTable.PaleCanary;
    }

    private static final GraphicsImage[] paperdoll_drhs = new GraphicsImage[4];
    private static final GraphicsImage[] paperdoll_dlhus = new GraphicsImage[4];
    private static final GraphicsImage[] paperdoll_dlhs = new GraphicsImage[4];
    private static final GraphicsImage[] paperdoll_dbods = new GraphicsImage[5];
    private static final IndexedArray<BodyType, GraphicsImage[][]> paperdoll_armor_texture =
            IndexedArray.filled(allBodyTypes(), () -> new GraphicsImage[17][3]); // 0x511294
    private static final GraphicsImage[] paperdoll_dlaus = new GraphicsImage[5];
    private static final GraphicsImage[] paperdoll_dlads = new GraphicsImage[4];
    private static final GraphicsImage[] paperdoll_flying_feet = new GraphicsImage[25]; // 005115E0
    private static final IndexedArray<BodyType, GraphicsImage[]> paperdoll_boots_texture =
            IndexedArray.filled(allBodyTypes(), () -> new GraphicsImage[6]); // 511638
    private static final IndexedArray<BodyType, GraphicsImage[]> paperdoll_cloak_collar_texture =
            IndexedArray.filled(allBodyTypes(), () -> new GraphicsImage[10]);
    private static final IndexedArray<BodyType, GraphicsImage[]> paperdoll_cloak_texture =
            IndexedArray.filled(allBodyTypes(), () -> new GraphicsImage[10]);
    private static final IndexedArray<BodyType, GraphicsImage[]> paperdoll_helm_texture = IndexedArray.filled(
            Segment.of(BodyType.BODY_TYPE_HUMAN_MALE, BodyType.BODY_TYPE_HUMAN_FEMALE),
            () -> new GraphicsImage[16]); // 511698
    private static final IndexedArray<BodyType, GraphicsImage[]> paperdoll_belt_texture =
            IndexedArray.filled(allBodyTypes(), () -> new GraphicsImage[7]); // 511718

    private static <V> IndexedArray<BodyType, V> byBodyType(V humanMale, V humanFemale, V dwarfMale, V dwarfFemale) {
        return IndexedArray.<BodyType, V>builder(allBodyTypes())
                .put(BodyType.BODY_TYPE_HUMAN_MALE, humanMale)
                .put(BodyType.BODY_TYPE_HUMAN_FEMALE, humanFemale)
                .put(BodyType.BODY_TYPE_DWARF_MALE, dwarfMale)
                .put(BodyType.BODY_TYPE_DWARF_FEMALE, dwarfFemale)
                .build();
    }

    private static Map<ItemId, Integer> indexByType(ItemId[] typeByIndex) {
        Map<ItemId, Integer> result = new EnumMap<>(ItemId.class);
        for (int i = 0; i < typeByIndex.length; ++i)
            result.put(typeByIndex[i], i);
        return result;
    }

    private static final IndexedArray<BodyType, int[][]> paperdoll_Weapon = byBodyType( // 4E4C30
            new int[][] {
                    {128, 205}, {30, 144}, {88, 85}, {0, 0}, {0, 0}, {0, 0}, {17, 104}, {0, 0},
                    {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
            },
            new int[][] {
                    {131, 201}, {38, 158}, {98, 87}, {0, 0}, {0, 0}, {0, 0}, {21, 100}, {0, 0},
                    {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
            },
            new int[][] {
                    {131, 216}, {29, 186}, {88, 119}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
                    {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
            },
            new int[][] {
                    {123, 216}, {35, 184}, {98, 119}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
                    {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0}, {0, 0},
            });

    private static final IndexedArray<BodyType, int[][]> paperdoll_Boot = byBodyType( // 4E5490
            new int[][] {
                    {0x0E, 0x11D}, {0x0D, 0x11D}, {0x0C, 0x10A}, {0x0A, 0xFF}, {0x0D, 0xF9}, {0x0C, 0x10E},
                    {0x0D, 0x137},
            },
            new int[][] {
                    {0x14, 0x125}, {0x13, 0x122}, {0x15, 0x120}, {0x15, 0x114}, {0x13, 0x10A}, {0x11, 0x116},
                    {0x11, 0x13E},
            },
            new int[][] {
                    {0x1D, 0x121}, {0x1C, 0x11F}, {0x1B, 0x11B}, {0x1C, 0x117}, {0x16, 0x116}, {0x1B, 0x11B},
                    {0x1B, 0x137},
            },
            new int[][] {
                    {0x1F, 0x127}, {0x1F, 0x122}, {0x1B, 0x11B}, {0x1D, 0x117}, {0x1D, 0x116}, {0x1B, 0x11F},
                    {0x1D, 0x137},
            });

    private static final ItemId[] paperdoll_boots_typeByIndex = {
            ItemId.ITEM_LEATHER_BOOTS,
            ItemId.ITEM_STEEL_PLATED_BOOTS,
            ItemId.ITEM_RANGER_BOOTS,
            ItemId.ITEM_KNIGHTS_BOOTS,
            ItemId.ITEM_PALADIN_BOOTS,
            ItemId.ITEM_ARTIFACT_SEVEN_LEAGUE_BOOTS,
            ItemId.ITEM_ARTIFACT_HERMES_SANDALS,
    };
    private static final Map<ItemId, Integer> paperdoll_boots_indexByType = indexByType(paperdoll_boots_typeByIndex);

    private static final IndexedArray<BodyType, int[][]> paperdoll_Cloak = byBodyType( // 4E5570
            new int[][] {
                    {0x11, 0x68}, {0x0F, 0x68}, {0x14, 0x71}, {0x19, 0x6B}, {0x21, 0x6F}, {0x05, 0x68}, {0x05, 0x68},
                    {0x14, 0x71}, {0x03, 0x6B}, {0x0F, 0x6F},
            },
            new int[][] {
                    {0x15, 0x64}, {0xB, 0x6B}, {0x0E, 0x67}, {0x15, 0x6B}, {0x1B, 0x6F}, {0x03, 0x6B}, {0, 0x6B},
                    {0xE, 0x67}, {0, 0x6B}, {0x3, 0x6F},
            },
            new int[][] {
                    {0x10, 0x8A}, {0x9, 0x8B}, {0x18, 0x98}, {0x25, 0x91}, {0x29, 0x90}, {0x08, 0x8A}, {0x9, 0x8B},
                    {0x18, 0x98}, {0x3, 0x91}, {0x3, 0x90},
            },
            new int[][] {
                    {0x14, 0x92}, {0x10, 0x92}, {0x15, 0x98}, {0x1F, 0x91}, {0x22, 0x90}, {0x08, 0x92}, {0x0C, 0x92},
                    {0x15, 0x98}, {0x03, 0x91}, {0x03, 0x90},
            });

    private static final ItemId[] paperdoll_cloak_typeByIndex = {
            ItemId.ITEM_LEATHER_CLOAK,
            ItemId.ITEM_HUNTSMANS_CLOAK,
            ItemId.ITEM_RANGERS_CLOAK,
            ItemId.ITEM_ELEGANT_CLOAK,
            ItemId.ITEM_GLORIOUS_CLOAK,
            ItemId.ITEM_RELIC_TWILIGHT,
            ItemId.ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP,
            ItemId.ITEM_SPECIAL_SUN_CLOAK,
            ItemId.ITEM_SPECIAL_MOON_CLOAK,
            ItemId.ITEM_SPECIAL_VAMPIRES_CAPE,
    };
    private static final Map<ItemId, Integer> paperdoll_cloak_indexByType = indexByType(paperdoll_cloak_typeByIndex);

    private static final IndexedArray<BodyType, int[][]> paperdoll_CloakCollar = byBodyType( // 4E56B0
            new int[][] {
                    {0, 0}, {0x34, 0x64}, {0x21, 0x69}, {0x1D, 0x67}, {0x20, 0x67}, {0x21, 0x68}, {0x34, 0x64},
                    {0x21, 0x69}, {0x1D, 0x67}, {0x1F, 0x67},
            },
            new int[][] {
                    {0, 0}, {0x35, 0x66}, {0x29, 0x68}, {0x1F, 0x68}, {0x1F, 0x6A}, {0x21, 0x6A}, {0x2B, 0x66},
                    {0x26, 0x68}, {0x1F, 0x68}, {0x1F, 0x6A},
            },
            new int[][] {
                    {0, 0}, {0x30, 0x87}, {0x1E, 0x86}, {0x1B, 0x86}, {0x1C, 0x8A}, {0x21, 0x87}, {0x30, 0x87},
                    {0x1E, 0x86}, {0x1B, 0x86}, {0x1C, 0x8A},
            },
            new int[][] {
                    {0, 0}, {0x38, 0x8A}, {0x24, 0x8B}, {0x1D, 0x8B}, {0x21, 0x8C}, {0x27, 0x8A}, {0x34, 0x8A},
                    {0x24, 0x8B}, {0x25, 0x8B}, {0x21, 0x8C},
            });

    private static final IndexedArray<BodyType, int[][]> paperdoll_Belt = byBodyType( // 4E57F0
            new int[][] {
                    {0x3A, 0xB6}, {0x37, 0xB2}, {0x34, 0xB9}, {0x3A, 0xB9}, {0x37, 0xB7}, {0x38, 0xAC}, {0x37, 0xB7},
            },
            new int[][] {
                    {0x3E, 0xAD}, {0x3A, 0xAC}, {0x37, 0xB0}, {0x3A, 0xB1}, {0x39, 0xB0}, {0x3C, 0xA5}, {0x39, 0xB0},
            },
            new int[][] {
                    {0x3B, 0xD5}, {0x37, 0xD2}, {0x31, 0xD5}, {0x39, 0xD6}, {0x37, 0xD8}, {0x37, 0xD1}, {0x37, 0xD8},
            },
            new int[][] {
                    {0x42, 0xD2}, {0x3F, 0xD0}, {0x3B, 0xD7}, {0x3C, 0xD5}, {0x3B, 0xD6}, {0x3E, 0xCF}, {0x36, 0xD6},
            });

    private static final ItemId[] paperdoll_belt_typeByIndex = {
            ItemId.ITEM_LEATHER_BELT,
            ItemId.ITEM_FINE_BELT,
            ItemId.ITEM_STRONG_BELT,
            ItemId.ITEM_SILVER_BELT,
            ItemId.ITEM_GILDED_BELT,
            ItemId.ITEM_RELIC_TITANS_BELT,
            ItemId.ITEM_ARTIFACT_HEROS_BELT,
    };
    private static final Map<ItemId, Integer> paperdoll_belt_indexByType = indexByType(paperdoll_belt_typeByIndex);

    private static final IndexedArray<BodyType, int[][]> paperdoll_Helm = byBodyType( // 4E58D0
            new int[][] {
                    {0x3E, 0x1F}, {0x41, 0x2C}, {0x37, 0x2F}, {0x31, 0x32}, {0x37, 0x2A}, {0x39, 0x28}, {0x36, 0x34},
                    {0x41, 0x38}, {0x40, 0x31}, {0x40, 0x21}, {0x40, 0x31}, {0x3C, 0x33}, {0x3D, 0x24}, {0x3A, 0x1A},
                    {0x37, 0x2A}, {0x41, 0x48},
            },
            new int[][] {
                    {0x41, 0x1E}, {0x42, 0x2B}, {0x37, 0x2F}, {0x34, 0x30}, {0x39, 0x29}, {0x3A, 0x26}, {0x36, 0x34},
                    {0x41, 0x37}, {0x42, 0x32}, {0x40, 0x21}, {0x40, 0x31}, {0x40, 0x2F}, {0x3E, 0x22}, {0x3B, 0x1A},
                    {0x39, 0x29}, {0x42, 0x47},
            },
            new int[][] {
                    {0x3F, 0x47}, {0x41, 0x56}, {0x37, 0x59}, {0x32, 0x5E}, {0x37, 0x58}, {0x39, 0x54}, {0x34, 0x61},
                    {0x40, 0x61}, {0x41, 0x5D}, {0x3E, 0x4F}, {0x3E, 0x5B}, {0x3D, 0x5B}, {0x3F, 0x4C}, {0x3B, 0x45},
                    {0x37, 0x58}, {0x41, 0x74},
            },
            new int[][] {
                    {0x45, 0x45}, {0x46, 0x54}, {0x3A, 0x55}, {0x38, 0x58}, {0x3C, 0x54}, {0x3F, 0x52}, {0x39, 0x5B},
                    {0x45, 0x5C}, {0x47, 0x5C}, {0x44, 0x4B}, {0x44, 0x57}, {0x43, 0x55}, {0x44, 0x4A}, {0x3E, 0x45},
                    {0x3C, 0x54}, {0x47, 0x70},
            });

    private static final ItemId[] paperdoll_helm_typeByIndex = {
            ItemId.ITEM_HORNED_HELM,
            ItemId.ITEM_CONSCRIPTS_HELM,
            ItemId.ITEM_FULL_HELM,
            ItemId.ITEM_PHYNAXIAN_HELM,
            ItemId.ITEM_MOGRED_HELM,
            ItemId.ITEM_PEASANT_HAT,
            ItemId.ITEM_TRAVELLERS_HAT,
            ItemId.ITEM_FANCY_HAT,
            ItemId.ITEM_CROWN,
            ItemId.ITEM_NOBLE_CROWN,
            ItemId.ITEM_REGAL_CROWN,
            ItemId.ITEM_RELIC_TALEDONS_HELM,
            ItemId.ITEM_RELIC_SCHOLARS_CAP,
            ItemId.ITEM_RELIC_PHYNAXIAN_CROWN,
            ItemId.ITEM_ARTIFACT_MINDS_EYE,
            ItemId.ITEM_SPECIAL_SHADOWS_MASK,
    };
    private static final Map<ItemId, Integer> paperdoll_helm_indexByType = indexByType(paperdoll_helm_typeByIndex);

    private static final int[] pPaperdoll_Beards = {52, 130, 56, 136}; // 4E5AD0

    private static final IndexedArray<BodyType, int[]> pPaperdoll_LeftHand = byBodyType( // 4E5AE0
            new int[] {0x67, 0x6A}, new int[] {0x65, 0x6C}, new int[] {0x74, 0x8D}, new int[] {0x74, 0x93});
    private static final IndexedArray<BodyType, int[]> pPaperdoll_SecondLeftHand = byBodyType( // 4E5B00
            new int[] {0x1A, 0x6B}, new int[] {0x28, 0x6D}, new int[] {0x19, 0x8D}, new int[] {0x20, 0x92});
    private static final IndexedArray<BodyType, int[]> pPaperdoll_RightHand = byBodyType( // 4E5B20
            new int[] {0x1E, 0x90}, new int[] {0x22, 0x9E}, new int[] {0x19, 0xBA}, new int[] {0x1F, 0xB8});
    private static final IndexedArray<BodyType, int[]> pPaperdollLeftEmptyHand = byBodyType( // 4E5B40
            new int[] {0x80, 0xCD}, new int[] {0x83, 0xC9}, new int[] {0x83, 0xD8}, new int[] {0x7B, 0xD8});

    private static final int pPaperdoll_BodyX = 481; // 004E4C28
    private static final int pPaperdoll_BodyY = 0; // 004E4C2C

    private static final IndexedArray<BodyType, int[][]> paperdoll_Armor_Coord = byBodyType( // 4E4E30
            new int[][] {
                    {0x2C, 0x67}, {0x30, 0x69}, {0x2D, 0x67}, {0x2C, 0x64}, {0x14, 0x66}, {0x22, 0x67}, {0x20, 0x66},
                    {0x25, 0x66}, {0x12, 0x66}, {0x0A, 0x66}, {0x13, 0x64}, {0x0E, 0x64}, {0x0A, 0x63}, {0x14, 0x66},
                    {0x0A, 0x63}, {0x0A, 0x66}, {0x25, 0x66},
            },
            new int[][] {
                    {0x32, 0x68}, {0x32, 0x69}, {0x35, 0x69}, {0x33, 0x68}, {0x24, 0x67}, {0x30, 0x69}, {0x33, 0x68},
                    {0x31, 0x69}, {0x19, 0x69}, {0x19, 0x6A}, {0x16, 0x66}, {0x16, 0x65}, {0x0F, 0x6B}, {0x24, 0x67},
                    {0x0F, 0x6B}, {0x19, 0x6A}, {0x31, 0x69},
            },
            new int[][] {
                    {0x2A, 0x8C}, {0x29, 0x8C}, {0x2A, 0x89}, {0x29, 0x86}, {0x12, 0x87}, {0x2D, 0x89}, {0x2A, 0x88},
                    {0x25, 0x87}, {0x12, 0x8B}, {0x12, 0x8B}, {0x11, 0x8A}, {0x15, 0x87}, {0x09, 0x89}, {0x12, 0x87},
                    {0x09, 0x89}, {0x12, 0x8B}, {0x25, 0x87},
            },
            new int[][] {
                    {0x33, 0x90}, {0x32, 0x90}, {0x34, 0x91}, {0x32, 0x8E}, {0x21, 0x8B}, {0x31, 0x8B}, {0x33, 0x8E},
                    {0x2F, 0x8F}, {0x16, 0x8D}, {0x18, 0x8C}, {0x19, 0x8C}, {0x1B, 0x8E}, {0x0C, 0x8C}, {0x21, 0x8B},
                    {0x0C, 0x8C}, {0x18, 0x8C}, {0x2F, 0x8F},
            });

    private static final ItemId[] paperdoll_armor_typeByIndex = {
            ItemId.ITEM_LEATHER_ARMOR,
            ItemId.ITEM_STUDDED_LEATHER,
            ItemId.ITEM_OFFICERS_LEATHER,
            ItemId.ITEM_REGNAN_LEATHER,
            ItemId.ITEM_ROYAL_LEATHER,
            ItemId.ITEM_CHAIN_MAIL,
            ItemId.ITEM_STEEL_CHAIN_MAIL,
            ItemId.ITEM_FINE_CHAIN_MAIL,
            ItemId.ITEM_RESPLENDENT_CHAIN_MAIL,
            ItemId.ITEM_GOLDEN_CHAIN_MAIL,
            ItemId.ITEM_PLATE_ARMOR,
            ItemId.ITEM_SPLENDID_PLATE_ARMOR,
            ItemId.ITEM_NOBLE_PLATE_ARMOR,
            ItemId.ITEM_RELIC_HARECKS_LEATHER,
            ItemId.ITEM_ARTIFACT_YORUBA,
            ItemId.ITEM_ARTIFACT_GOVERNORS_ARMOR,
            ItemId.ITEM_ARTIFACT_ELVEN_CHAINMAIL,
    };
    private static final Map<ItemId, Integer> paperdoll_armor_indexByType = indexByType(paperdoll_armor_typeByIndex);

    private static final IndexedArray<BodyType, int[][]> paperdoll_shoulder_coord = byBodyType( // 4E5050
            new int[][] {
                    {0x64, 0x67}, {0x61, 0x67}, {0x65, 0x68}, {0x6E, 0x74}, {0x6C, 0x68}, {0x61, 0x67}, {0x66, 0x68},
                    {0x6C, 0x6A}, {0x6E, 0x6D}, {0x67, 0x69}, {0x70, 0x67}, {0x6E, 0x6D}, {0x6C, 0x6F}, {0x6C, 0x68},
                    {0x6C, 0x6F}, {0x67, 0x69}, {0x6C, 0x6A},
            },
            new int[][] {
                    {0x60, 0x6B}, {0x60, 0x6C}, {0x60, 0x6B}, {0x61, 0x6A}, {0x60, 0x69}, {0, 0}, {0x60, 0x6A},
                    {0x61, 0x69}, {0x63, 0x6A}, {0x64, 0x6A}, {0x61, 0x66}, {0x66, 0x67}, {0x64, 0x6C}, {0x60, 0x69},
                    {0x64, 0x6C}, {0x64, 0x6A}, {0x61, 0x69},
            },
            new int[][] {
                    {0x6D, 0x8C}, {0x75, 0x8C}, {0, 0}, {0x72, 0x8D}, {0x6A, 0x89}, {0, 0}, {0x73, 0x8C},
                    {0x69, 0x8C}, {0x6E, 0x8D}, {0x71, 0x8D}, {0x70, 0x8D}, {0x72, 0x8D}, {0x74, 0x8E}, {0x6A, 0x89},
                    {0x74, 0x8E}, {0x71, 0x8D}, {0x69, 0x8C},
            },
            new int[][] {
                    {0x72, 0x91}, {0x72, 0x91}, {0, 0}, {0x6E, 0x92}, {0x6F, 0x91}, {0, 0}, {0, 0},
                    {0x6E, 0x91}, {0x71, 0x90}, {0x72, 0x8D}, {0x72, 0x90}, {0x73, 0x93}, {0x73, 0x90}, {0x6F, 0x91},
                    {0x73, 0x90}, {0x72, 0x8D}, {0x6E, 0x91},
            });

    private static final IndexedArray<BodyType, int[][]> paperdoll_shoulder_second_coord = byBodyType( // dword_4E5270
            new int[][] {
                    {0, 0}, {0x61, 0x67}, {0, 0}, {0x64, 0x69}, {0x64, 0x68}, {0, 0}, {0, 0},
                    {0x5E, 0x66}, {0x5F, 0x69}, {0x55, 0x69}, {0x5F, 0x67}, {0x5F, 0x68}, {0x32, 0x69}, {0x64, 0x68},
                    {0x32, 0x69}, {0x55, 0x69}, {0x5E, 0x66},
            },
            new int[][] {
                    {0, 0}, {0, 0}, {0, 0}, {0x60, 0x6C}, {0x5E, 0x69}, {0, 0}, {0, 0},
                    {0x5D, 0x6A}, {0x5B, 0x6A}, {0x5B, 0x6A}, {0x59, 0x69}, {0x56, 0x68}, {0x38, 0x6E}, {0x5E, 0x69},
                    {0x38, 0x6E}, {0x5B, 0x6A}, {0x5D, 0x6A},
            },
            new int[][] {
                    {0, 0}, {0, 0}, {0, 0}, {0x72, 0x8D}, {0x62, 0x89}, {0, 0}, {0, 0},
                    {0x69, 0x8C}, {0x5E, 0x8D}, {0x61, 0x8D}, {0x5F, 0x8D}, {0x60, 0x8D}, {0x2E, 0x8C}, {0x62, 0x89},
                    {0x2E, 0x8C}, {0x61, 0x8D}, {0x69, 0x8C},
            },
            new int[][] {
                    {0, 0}, {0, 0}, {0, 0}, {0x72, 0x91}, {0x67, 0x8F}, {0, 0}, {0, 0},
                    {0, 0}, {0x64, 0x93}, {0x65, 0x8C}, {0x65, 0x91}, {0x67, 0x91}, {0x36, 0x90}, {0x67, 0x8F},
                    {0x36, 0x90}, {0x65, 0x8C}, {0x6E, 0x91},
            });

    private static String[] texnamesByFace(String suffix) {
        String[] result = new String[25];
        for (int face = 0; face < result.length; ++face)
            result[face] = Format.format("pc{:02}{}", face + 1, suffix);
        return result;
    }

    private static final String[] dlad_texnames_by_face = texnamesByFace("lad");
    private static final String[] dlau_texnames_by_face = texnamesByFace("lau");
    private static final String[] dbod_texnames_by_face = texnamesByFace("bod");
    private static final String[] drh_texnames_by_face = texnamesByFace("rh");
    private static final String[] dlh_texnames_by_face = texnamesByFace("lh");
    private static final String[] dlhu_texnames_by_face = texnamesByFace("lhu");

    public static TargetedSpellUI GetCastSpellInInventoryWindow(CastSpellInfo spellInfo) {
        gameTimer.setPaused(true);
        bRingsShownInCharScreen = 0;
        CharacterUI_LoadPaperdollTextures();
        current_screen_type = ScreenType.SCREEN_CASTING;
        TargetedSpellUI CS_inventory_window =
                new GUIWindow_Inventory_CastSpell(new Vec2i(0, 0), render.GetRenderDimensions(), spellInfo, "");
        pCharacterScreen_ExitBtn = CS_inventory_window.CreateButton(new Vec2i(394, 318), new Sizei(75, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickExitCharacterWindowBtn, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_EXIT_DIALOGUE),
                paperdoll_dbrds[2], paperdoll_dbrds[1]);
        CS_inventory_window.CreateButton(new Vec2i(0, 0), new Sizei(0x1DC, 0x159), ButtonType.BUTTON_TYPE_NORMAL, 122,
                UIMessageType.UIMSG_InventoryLeftClick, 0);
        pCharacterScreen_DollBtn = CS_inventory_window.CreateButton(new Vec2i(0x1DC, 0), new Sizei(0xA4, 0x159),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_ClickPaperdoll, 0);

        CS_inventory_window.CreateCharacterButtons();

        return CS_inventory_window;
    }

    static int drawSkillTable(OeCharacter player, int x, int y, List<Skill> skill_list, int right_margin,
                              String skill_group_name) {
        int y_offset = y;
        Vec2i pt = deps.mousePosition();

        String str = Format.format("{}\r{:03}{}", skill_group_name, right_margin, localization.str(LSTR_LEVEL));
        DrawText(assets.pFontArrus, new Vec2i(x, y), ui_character_header_text_color, str,
                pGUIWindow_CurrentMenu.frameRect);

        int num_skills_drawn = 0;
        for (Skill skill : skill_list) {
            for (int j = 0; j < pGUIWindow_CurrentMenu.vButtons.size(); ++j) {
                GUIButton button = pGUIWindow_CurrentMenu.GetControl(j);
                if ((short) button.uData >= 0)
                    continue; // skips an of the stats skills innv awards buttons

                if ((button.uData & 0x7FFF) != skill.value())
                    continue; // skips buttons that dont match skill

                ++num_skills_drawn;
                y_offset = button.rect.y();

                int skill_level = player.getSkillValue(skill).level();

                Color skill_color = colorTable.White;
                Color skill_mastery_color = new Color();
                if (player.uSkillPoints > skill_level && skills_max_level.get(skill) != 1)
                    skill_color = ui_character_skill_upgradeable_color;

                if (button.Contains(pt)) {
                    if (player.uSkillPoints > skill_level && skills_max_level.get(skill) > skill_level
                            && skills_max_level.get(skill) != 1) {
                        skill_mastery_color = ui_character_bonus_text_color;
                    } else {
                        skill_mastery_color = ui_character_skill_default_color;
                    }
                    skill_color = skill_mastery_color;
                }

                Mastery skill_mastery = player.getSkillValue(skill).mastery();
                if (skill_mastery == Mastery.MASTERY_NOVICE) {
                    String Strsk;
                    if (skills_max_level.get(skill) == 1) { // Non-investable skill
                        Strsk = Format.format("{}\r{:03}-", localization.skillName(skill), right_margin);
                    } else {
                        Strsk = Format.format("{}\r{:03}{}", localization.skillName(skill), right_margin, skill_level);
                    }
                    DrawText(assets.pFontLucida, new Vec2i(x, button.rect.y()), skill_color, Strsk,
                            pGUIWindow_CurrentMenu.frameRect);
                } else {
                    String skill_level_str = localization.masteryName(skill_mastery);

                    if (skill_mastery_color.equals(new Color()))
                        skill_mastery_color = ui_character_header_text_color;

                    String Strsk = Format.format("{} {::}{}{::}\r{:03}{}", localization.skillName(skill),
                            skill_mastery_color.tag(), skill_level_str, skill_color.tag(), right_margin, skill_level);
                    DrawText(assets.pFontLucida, new Vec2i(x, button.rect.y()), skill_color, Strsk,
                            pGUIWindow_CurrentMenu.frameRect);
                }
            }
        }

        if (num_skills_drawn == 0) {
            y_offset += assets.pFontLucida.GetHeight() - 3;
            DrawText(assets.pFontLucida, new Vec2i(x, y_offset), colorTable.White, localization.str(LSTR_NONE),
                    pGUIWindow_CurrentMenu.frameRect);
        }

        return y_offset;
    }

    //----- (0041A2C1) --------------------------------------------------------
    public static int GetSizeInInventorySlots(int uNumPixels) {
        if (uNumPixels < 14)
            uNumPixels = 14;

        return ((uNumPixels - 14) >> 5) + 1;
    }

    //----- (0041A556) --------------------------------------------------------
    public static void draw_leather() {
        render.DrawQuad2D(ui_leather_mm7, new Vec2i(8, 8));
    }

    private static Vec2i paperdollPosition(int[] offset) {
        return new Vec2i(pPaperdoll_BodyX + offset[0], pPaperdoll_BodyY + offset[1]);
    }

    private static Vec2i paperdollWeaponPosition(BodyType bodyType, int weaponSlot, ItemId itemId) {
        return paperdollPosition(paperdoll_Weapon.get(bodyType)[weaponSlot])
                .minus(pItemTable.items.get(itemId).paperdollAnchorOffset);
    }

    private static void CharacterUI_DrawItem(Vec2i pos, InventoryEntry entry, GraphicsImage item_texture,
                                             boolean doZDraw) {
        CharacterUI_DrawItem(pos.x(), pos.y(), entry.get(), entry.index(), item_texture, doZDraw);
    }

    //----- (0043CC7C) --------------------------------------------------------
    public static void CharacterUI_DrawPaperdoll(OeCharacter player) {
        int index;

        boolean isDwarf = player.GetRace() == Race.RACE_DWARF;
        BodyType bodyType = player.bodyType();

        int uPlayerID = pParty.getCharacterIdInParty(player);

        equipmentHitMap.clear();
        render.ResetUIClipRect();
        render.DrawQuad2D(ui_character_inventory_paperdoll_background, new Vec2i(467, 0));

        InventoryEntry itemMainHand = player.inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);
        InventoryEntry itemOffHand = player.inventory.entry(ItemSlot.ITEM_SLOT_OFF_HAND);
        boolean bTwoHandedGrip = itemMainHand.isValid()
                && (itemMainHand.get().type() == ItemType.ITEM_TYPE_TWO_HANDED
                        || itemMainHand.get().skill() == Skill.SKILL_SPEAR && !itemOffHand.isValid());

        boolean doZDraw = bRingsShownInCharScreen == 0;
        Vec2i body = new Vec2i(pPaperdoll_BodyX, pPaperdoll_BodyY);

        // Aqua-Lung
        if (player.hasUnderwaterSuitEquipped()) {
            // TODO(captainurist): need to also z-draw arms and wrists.
            render.DrawQuad2D(paperdoll_dbods[uPlayerID], body);
            if (bRingsShownInCharScreen == 0)
                equipmentHitMap.add(body, paperdoll_dbods[uPlayerID],
                        player.inventory.entry(ItemSlot.ITEM_SLOT_ARMOUR).index());

            // hands aren't in two handed grip pose
            if (!bTwoHandedGrip)
                render.DrawQuad2D(paperdoll_dlads[uPlayerID], paperdollPosition(pPaperdoll_LeftHand.get(bodyType)));

            // main hand's item
            if (itemMainHand.isValid()) {
                Vec2i pos = paperdollWeaponPosition(bodyType, 1, itemMainHand.get().itemId);

                GraphicsImage texture = null;
                if (itemMainHand.get().itemId == ItemId.ITEM_BLASTER)
                    texture = assets.getIcon("item64v1");

                CharacterUI_DrawItem(pos, itemMainHand, texture, doZDraw);
            }
        } else {
            // bow
            InventoryEntry bow = player.inventory.entry(ItemSlot.ITEM_SLOT_BOW);
            if (bow.isValid()) {
                Vec2i pos = paperdollWeaponPosition(bodyType, 2, bow.get().itemId);

                CharacterUI_DrawItem(pos, bow, null, doZDraw);
            }

            // cloak
            InventoryEntry cloak = player.inventory.entry(ItemSlot.ITEM_SLOT_CLOAK);
            if (cloak.isValid()) {
                index = paperdoll_cloak_indexByType.getOrDefault(cloak.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture = paperdoll_cloak_texture.get(bodyType)[index];
                    CharacterUI_DrawItem(paperdollPosition(paperdoll_Cloak.get(bodyType)[index]), cloak, texture,
                            doZDraw);
                }
            }

            // paperdoll
            render.DrawQuad2D(paperdoll_dbods[uPlayerID], body);

            // armor
            InventoryEntry armor = player.inventory.entry(ItemSlot.ITEM_SLOT_ARMOUR);
            if (armor.isValid()) {
                index = paperdoll_armor_indexByType.getOrDefault(armor.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture = paperdoll_armor_texture.get(bodyType)[index][0];
                    CharacterUI_DrawItem(paperdollPosition(paperdoll_Armor_Coord.get(bodyType)[index]), armor, texture,
                            doZDraw);
                }
            }

            // boots
            InventoryEntry boots = player.inventory.entry(ItemSlot.ITEM_SLOT_BOOTS);
            if (boots.isValid()) {
                index = paperdoll_boots_indexByType.getOrDefault(boots.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture;
                    if (boots.get().itemId == ItemId.ITEM_ARTIFACT_HERMES_SANDALS) {
                        texture = paperdoll_flying_feet[player.uCurrentFace];
                    } else {
                        texture = paperdoll_boots_texture.get(bodyType)[index];
                    }

                    CharacterUI_DrawItem(paperdollPosition(paperdoll_Boot.get(bodyType)[index]), boots, texture,
                            doZDraw);
                }
            }

            // offhand depending on grip
            if (!bTwoHandedGrip) {
                render.DrawQuad2D(paperdoll_dlads[uPlayerID], paperdollPosition(pPaperdoll_LeftHand.get(bodyType)));
            } else {
                render.DrawQuad2D(paperdoll_dlaus[uPlayerID],
                        paperdollPosition(pPaperdoll_SecondLeftHand.get(bodyType)));
            }

            // belt
            InventoryEntry belt = player.inventory.entry(ItemSlot.ITEM_SLOT_BELT);
            if (belt.isValid()) {
                index = paperdoll_belt_indexByType.getOrDefault(belt.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture;
                    if (index == 5) { // Titan's Belt has dwarf textures.
                        texture = paperdoll_belt_texture.get(bodyType)[index];
                    } else {
                        texture = paperdoll_belt_texture.get(humanBodyType(bodyType))[index];
                    }

                    CharacterUI_DrawItem(paperdollPosition(paperdoll_Belt.get(bodyType)[index]), belt, texture,
                            doZDraw);
                }
            }

            // armor's shoulders
            if (armor.isValid()) {
                index = paperdoll_armor_indexByType.getOrDefault(armor.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture = null;
                    Vec2i pos = null;
                    // Some armors doesn't have sleeves so use normal one for two-handed or none if it also unavailable
                    if (bTwoHandedGrip && paperdoll_shoulder_second_coord.get(bodyType)[index][0] != 0) {
                        pos = paperdollPosition(paperdoll_shoulder_second_coord.get(bodyType)[index]);
                        texture = paperdoll_armor_texture.get(bodyType)[index][2];
                    } else if (paperdoll_shoulder_coord.get(bodyType)[index][0] != 0) {
                        pos = paperdollPosition(paperdoll_shoulder_coord.get(bodyType)[index]);
                        texture = paperdoll_armor_texture.get(bodyType)[index][1];
                    }

                    if (texture != null)
                        CharacterUI_DrawItem(pos, armor, texture, doZDraw);
                }
            }

            // cloak's collar
            if (cloak.isValid()) {
                index = paperdoll_cloak_indexByType.getOrDefault(cloak.get().itemId, -1);
                if (index != -1) {
                    // leather cloak has no collar
                    if (paperdoll_CloakCollar.get(bodyType)[index][0] != 0) {
                        GraphicsImage texture = paperdoll_cloak_collar_texture.get(bodyType)[index];
                        CharacterUI_DrawItem(paperdollPosition(paperdoll_CloakCollar.get(bodyType)[index]), cloak,
                                texture, doZDraw);
                    }
                }
            }

            // beard
            if ((player.uCurrentFace == 12 || player.uCurrentFace == 13)
                    && paperdoll_dbrds[player.uCurrentFace] != null) {
                int item_X = pPaperdoll_BodyX + pPaperdoll_Beards[2 * player.uCurrentFace - 24];
                int item_Y = pPaperdoll_BodyY + pPaperdoll_Beards[2 * player.uCurrentFace - 23];

                render.DrawQuad2D(paperdoll_dbrds[player.uCurrentFace], new Vec2i(item_X, item_Y));
            }

            // helm
            InventoryEntry helm = player.inventory.entry(ItemSlot.ITEM_SLOT_HELMET);
            if (helm.isValid()) {
                index = paperdoll_helm_indexByType.getOrDefault(helm.get().itemId, -1);
                if (index != -1) {
                    GraphicsImage texture;
                    if (!isDwarf || helm.get().itemId != ItemId.ITEM_PHYNAXIAN_HELM) {
                        texture = paperdoll_helm_texture.get(humanBodyType(bodyType))[index];
                    } else {
                        texture = paperdoll_dbrds[11];
                    }

                    CharacterUI_DrawItem(paperdollPosition(paperdoll_Helm.get(bodyType)[index]), helm, texture,
                            doZDraw);
                }
            }

            // main hand's item
            if (itemMainHand.isValid()) {
                Vec2i pos = paperdollWeaponPosition(bodyType, 1, itemMainHand.get().itemId);

                GraphicsImage texture = null;
                if (itemMainHand.get().itemId == ItemId.ITEM_BLASTER)
                    texture = assets.getIcon("item64v1");

                CharacterUI_DrawItem(pos, itemMainHand, texture, doZDraw);
            }

            // offhand's item
            if (itemOffHand.isValid()) {
                Vec2i pos = paperdollWeaponPosition(bodyType, 0, itemOffHand.get().itemId);

                /*
                 * MM6 artifacts.
                 * These cases should never execute in MM7 as we have spell books in these positions.
                 * Also MM6 doesn't have variable size paperdoll's so cordinates need to account pPaperdoll_BodyX/Y.
                 */
                if (itemOffHand.get().skill() == Skill.SKILL_DAGGER || itemOffHand.get().skill() == Skill.SKILL_SWORD) {
                    switch (itemOffHand.get().itemId) {
                        case ITEM_SPELLBOOK_TORCH_LIGHT: // Mordred
                            pos = new Vec2i(596, 86);
                            assert false;
                            break;
                        case ITEM_SPELLBOOK_FIRE_AURA: // Excalibur
                            pos = new Vec2i(596, 28);
                            assert false;
                            break;
                        case ITEM_SPELLBOOK_JUMP: // Hades
                            pos = new Vec2i(595, 33);
                            assert false;
                            break;
                        default:
                            break;
                    }
                }

                CharacterUI_DrawItem(pos, itemOffHand, null, doZDraw);
            }
        }

        // mainhand's wrist
        render.DrawQuad2D(paperdoll_drhs[uPlayerID], paperdollPosition(pPaperdoll_RightHand.get(bodyType)));

        // offhand's wrist
        if (bTwoHandedGrip) {
            render.DrawQuad2D(paperdoll_dlhus[uPlayerID], paperdollPosition(pPaperdoll_SecondLeftHand.get(bodyType)));
        } else if (!itemOffHand.isValid() || !itemOffHand.get().isShield()) {
            render.DrawQuad2D(paperdoll_dlhs[uPlayerID], paperdollPosition(pPaperdollLeftEmptyHand.get(bodyType)));
        }

        // magnifying glass
        if (bRingsShownInCharScreen == 0)
            render.DrawQuad2D(ui_character_inventory_magnification_glass, new Vec2i(603, 299));

        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));
    }

    //----- (0041A2D1) --------------------------------------------------------
    public static void CharacterUI_InventoryTab_Draw(OeCharacter player, boolean Cover_Strip) {
        render.DrawQuad2D(ui_character_inventory_background, new Vec2i(8, 8));

        if (Cover_Strip) {
            ui_character_inventory_background_strip = assets.getIcon("fr_strip");
            render.DrawQuad2D(ui_character_inventory_background_strip, new Vec2i(8, 305));
        }

        render.SetUIClipRect(new Recti(14, 17, 32 * 14, 32 * 9));
        CharacterUI_DrawPickedItemUnderlay(new Vec2i(14, 17));
        render.ResetUIClipRect();

        for (InventoryEntry entry : player.inventory.entries()) {
            if (entry.zone() != InventoryZone.INVENTORY_ZONE_GRID)
                continue;

            Vec2i cellPos = mapFromInventoryGrid(entry.geometry().topLeft(), new Vec2i(14, 17));

            GraphicsImage pTexture = assets.getIcon(entry.get().GetIconName());

            int X_offset = itemOffset(pTexture.width());
            int Y_offset = itemOffset(pTexture.height());
            CharacterUI_DrawItem(cellPos.x() + X_offset, cellPos.y() + Y_offset, entry.get(), Cover_Strip ? 1 : 0);
        }
    }

    public static void CharacterUI_DrawPickedItemUnderlay(Vec2i gridOffset) {
        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) {
            // draw shadow of position
            Vec2i mousePos = deps.mousePosition();
            Vec2i mouseOffset = deps.mousePickedItemOffset();

            // this is a correction so that the shadow is drawn in the same place as the item
            // in the inventory grid, and that it is not drawn centered on the mouse cursor
            Vec2i inventoryPos = mapToInventoryGrid(mousePos.plus(mouseOffset), gridOffset, pParty.pPickedItem);
            Sizei itemSize = pParty.pPickedItem.inventorySize();

            render.FillRect(new Recti(inventoryPos.x() * 32 + gridOffset.x(), inventoryPos.y() * 32 + gridOffset.y(),
                    itemSize.w() * 32, itemSize.h() * 32), new Color(96, 96, 96, 128));
        }
    }

    private static void CharacterUI_DrawItem(int x, int y, Item item, int id) {
        CharacterUI_DrawItem(x, y, item, id, null, false);
    }

    private static void CharacterUI_DrawItem(int x, int y, Item item, int id, GraphicsImage item_texture,
                                             boolean doZDraw) {
        if (item_texture == null)
            item_texture = assets.getIcon(item.GetIconName());

        if (item.ItemEnchanted()) { // enchant animation
            GraphicsImage enchantment_texture = null;
            if (item.AuraEffectRed()) {
                enchantment_texture = assets.getIcon("sptext01");
            } else if (item.AuraEffectBlue()) {
                enchantment_texture = assets.getIcon("sp28a");
            } else if (item.AuraEffectGreen()) {
                enchantment_texture = assets.getIcon("sp30a");
            } else if (item.AuraEffectPurple()) {
                enchantment_texture = assets.getIcon("sp91a");
            } else {
                assert false;
            }

            ItemEnchantmentTimer =
                    Duration.fromTicks(Math.max(0, ItemEnchantmentTimer.minus(gameTimer.dt()).ticks()));
            if (!ItemEnchantmentTimer.isNonZero()) {
                item.ResetEnchantAnimation(); // TODO(captainurist): doesn't belong here, and doesn't belong in Item.
                Item.ptr_50C9A4_ItemToEnchant = null;
            }

            // TODO(pskelton): #time check tickcount usage here
            render.BlendTextures(x, y, item_texture, enchantment_texture, (int) (platform.tickCount() / 10), 0, 255);
        } else if (item.IsBroken()) {
            render.DrawQuad2D(item_texture, new Vec2i(x, y), colorTable.Red);
        } else if (!item.IsIdentified() && (engine.config.gameplay.ShowUndentifiedItem.value() || id != 0)) {
            // TODO(captainurist): after my changes id==0 is a valid item id
            render.DrawQuad2D(item_texture, new Vec2i(x, y), colorTable.Green);
        } else {
            render.DrawQuad2D(item_texture, new Vec2i(x, y));
        }

        if (doZDraw)
            equipmentHitMap.add(new Vec2i(x, y), item_texture, id);
    }

    private static final int[] CharacterUI_DrawPaperdollWithRingOverlay_pPaperdollRingsX =
            {0x1EA, 0x21A, 0x248, 0x1EA, 0x21A, 0x248};
    private static final int[] CharacterUI_DrawPaperdollWithRingOverlay_pPaperdollRingsY =
            {0x0CA, 0x0CA, 0x0CA, 0x0FA, 0x0FA, 0x0FA};

    //----- (0043E825) --------------------------------------------------------
    public static void CharacterUI_DrawPaperdollWithRingOverlay(OeCharacter player) {
        CharacterUI_DrawPaperdoll(player);

        render.DrawQuad2D(ui_character_inventory_paperdoll_rings_background, new Vec2i(473, 0));
        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));
        render.DrawQuad2D(ui_exit_cancel_button_background, pCharacterScreen_DetalizBtn.rect.topLeft());

        for (int i = 0; i < 6; ++i) {
            InventoryEntry entry = player.inventory.entry(ringSlot(i));
            if (!entry.isValid())
                continue;

            CharacterUI_DrawItem(
                    CharacterUI_DrawPaperdollWithRingOverlay_pPaperdollRingsX[i],
                    CharacterUI_DrawPaperdollWithRingOverlay_pPaperdollRingsY[i],
                    entry.get(),
                    entry.index());
        }
        InventoryEntry amulet = player.inventory.entry(ItemSlot.ITEM_SLOT_AMULET);
        if (amulet.isValid())
            CharacterUI_DrawItem(493, 91, amulet.get(), amulet.index());
        InventoryEntry gauntlets = player.inventory.entry(ItemSlot.ITEM_SLOT_GAUNTLETS);
        if (gauntlets.isValid())
            CharacterUI_DrawItem(586, 88, gauntlets.get(), gauntlets.index());
    }

    private static GraphicsImage loadPaperdollTexture(ItemId[] typeByIndex, int itemIndex, BodyType bodyType,
                                                      int shoulderIndex) {
        String name = Item.GetItemTextureFilename(typeByIndex[itemIndex], bodyType.value(), shoulderIndex);
        return assets.getIcon(name);
    }

    //----- (0043BCA7) --------------------------------------------------------
    static void CharacterUI_LoadPaperdollTextures() {
        ui_character_inventory_magnification_glass = assets.getIcon("MAGNIF-B");
        ui_character_inventory_paperdoll_background = assets.getIcon("BACKDOLL");
        ui_character_inventory_paperdoll_rings_background = assets.getIcon("BACKHAND");

        for (int i = 0; i < pParty.pCharacters.length; ++i) {
            if (pParty.pCharacters[i].hasUnderwaterSuitEquipped()) {
                WetsuitOn(i);
            } else {
                WetsuitOff(i);
            }
        }

        ui_ar_up_up = assets.getIcon("ar_up_up");
        ui_ar_up_dn = assets.getIcon("ar_up_dn");
        ui_ar_dn_up = assets.getIcon("ar_dn_up");
        ui_ar_dn_dn = assets.getIcon("ar_dn_dn");

        paperdoll_dbrds[9] = assets.getIcon("ib-cd1-d");
        paperdoll_dbrds[7] = assets.getIcon("ib-cd2-d");
        paperdoll_dbrds[5] = assets.getIcon("ib-cd3-d");
        paperdoll_dbrds[3] = assets.getIcon("ib-cd4-d");
        paperdoll_dbrds[1] = assets.getIcon("ib-cd5-d");

        for (BodyType bodyType : new BodyType[] {BodyType.BODY_TYPE_HUMAN_MALE, BodyType.BODY_TYPE_HUMAN_FEMALE}) {
            for (int j : new int[] {0, 1, 2, 3, 4, 6}) // Belt
                paperdoll_belt_texture.get(bodyType)[j] =
                        loadPaperdollTexture(paperdoll_belt_typeByIndex, j, bodyType, 0);

            // TODO(captainurist): MM7 ships distinct dwarf helm textures that are never loaded: item091v3, item240v3,
            //                     item344v3 and item344v4. And item092v3, loaded for dwarves below, is a copy of
            //                     item092v1. Check whether dwarves should use the dwarf variants.
            for (int j = 0; j < 16; ++j) // Helm
                paperdoll_helm_texture.get(bodyType)[j] =
                        loadPaperdollTexture(paperdoll_helm_typeByIndex, j, bodyType, 0);

            if (OeCharacter.IsDwarfPresentInParty(true))
                paperdoll_dbrds[11] = assets.getIcon("item092v3");
        }

        for (BodyType bodyType : allBodyTypes()) {
            if (OeCharacter.isBodyTypeInParty(bodyType)) {
                paperdoll_belt_texture.get(bodyType)[5] =
                        loadPaperdollTexture(paperdoll_belt_typeByIndex, 5, bodyType, 0); // Titan's Belt

                for (int armorIndex = 0; armorIndex < 17; ++armorIndex) {
                    GraphicsImage[] textures = paperdoll_armor_texture.get(bodyType)[armorIndex];
                    textures[0] = loadPaperdollTexture(paperdoll_armor_typeByIndex, armorIndex, bodyType, 0); // armor
                    textures[1] = loadPaperdollTexture(paperdoll_armor_typeByIndex, armorIndex, bodyType, 1); // shoulder 1
                    textures[2] = loadPaperdollTexture(paperdoll_armor_typeByIndex, armorIndex, bodyType, 2); // shoulder 2
                }

                for (int bootsIndex = 0; bootsIndex < 6; ++bootsIndex)
                    paperdoll_boots_texture.get(bodyType)[bootsIndex] =
                            loadPaperdollTexture(paperdoll_boots_typeByIndex, bootsIndex, bodyType, 0);

                for (int cloakIndex = 0; cloakIndex < 10; ++cloakIndex) {
                    paperdoll_cloak_texture.get(bodyType)[cloakIndex] =
                            loadPaperdollTexture(paperdoll_cloak_typeByIndex, cloakIndex, bodyType, 0);
                    paperdoll_cloak_collar_texture.get(bodyType)[cloakIndex] =
                            loadPaperdollTexture(paperdoll_cloak_typeByIndex, cloakIndex, bodyType, 1);
                }
            }
        }
    }

    /**
     * Prepare textures of character doll with wetsuit on.
     *
     * @param characterIndex                0-based index of the character.
     * @offset 0x43EF2B
     */
    private static void WetsuitOn(int characterIndex) {
        OeCharacter player = pParty.pCharacters[characterIndex];
        int texture_num = player.bodyType().value();
        paperdoll_dbods[characterIndex] = assets.getIcon(Format.format("pc23v{}Bod", texture_num)); // Body texture
        paperdoll_dlads[characterIndex] = assets.getIcon(Format.format("pc23v{}lad", texture_num)); // Left Hand
        paperdoll_dlaus[characterIndex] = assets.getIcon(Format.format("pc23v{}lau", texture_num)); // Left Hand2
        paperdoll_drhs[characterIndex] = assets.getIcon(Format.format("pc23v{}rh", texture_num)); // Right Hand
        paperdoll_dlhs[characterIndex] = assets.getIcon(Format.format("pc23v{}lh", texture_num)); // Left Palm
        paperdoll_dlhus[characterIndex] = assets.getIcon(Format.format("pc23v{}lhu", texture_num)); // Left Fist

        if (player.uCurrentFace == 12 || player.uCurrentFace == 13)
            paperdoll_dbrds[player.uCurrentFace] = null;
        paperdoll_flying_feet[player.uCurrentFace] = null;
    }

    /**
     * Prepare textures of character doll with wetsuit off.
     *
     * @param characterIndex                0-based index of the character.
     * @offset 0x43F0BD
     */
    private static void WetsuitOff(int characterIndex) {
        OeCharacter player = pParty.pCharacters[characterIndex];

        paperdoll_dbods[characterIndex] = assets.getIcon(dbod_texnames_by_face[player.uCurrentFace]);
        paperdoll_dlads[characterIndex] = assets.getIcon(dlad_texnames_by_face[player.uCurrentFace]);
        paperdoll_dlaus[characterIndex] = assets.getIcon(dlau_texnames_by_face[player.uCurrentFace]);
        paperdoll_drhs[characterIndex] = assets.getIcon(drh_texnames_by_face[player.uCurrentFace]);
        paperdoll_dlhs[characterIndex] = assets.getIcon(dlh_texnames_by_face[player.uCurrentFace]);
        paperdoll_dlhus[characterIndex] = assets.getIcon(dlhu_texnames_by_face[player.uCurrentFace]);

        if (player.uCurrentFace == 12 || player.uCurrentFace == 13)
            paperdoll_dbrds[player.uCurrentFace] =
                    assets.getIcon(Format.format("pc{:02}brd", player.uCurrentFace + 1));

        paperdoll_flying_feet[player.uCurrentFace] =
                assets.getIcon(Format.format("item281pc{:02}", player.uCurrentFace + 1));
    }

    private static final int[] OnPaperdollLeftClick_RingsX = {0x1EA, 0x21A, 0x248, 0x1EA, 0x21A, 0x248};
    private static final int[] OnPaperdollLeftClick_RingsY = {0x0CA, 0x0CA, 0x0CA, 0x0FA, 0x0FA, 0x0FA};

    private static final int OnPaperdollLeftClick_glovex = 586;
    private static final int OnPaperdollLeftClick_glovey = 88;

    private static final int OnPaperdollLeftClick_amuletx = 493;
    private static final int OnPaperdollLeftClick_amulety = 91;

    //----- (00468F8A) --------------------------------------------------------
    public static void OnPaperdollLeftClick() {
        int mousex = deps.mousePosition().x();
        int mousey = deps.mousePosition().y();

        int cellSize = 32;
        ItemSlot pos = ItemSlot.ITEM_SLOT_INVALID;

        Skill pSkillType = Skill.SKILL_INVALID;

        ItemType pEquipType = ItemType.ITEM_TYPE_INVALID;

        InventoryEntry twohandedequip = new InventoryEntry();
        InventoryEntry mainhandequip = pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);
        InventoryEntry shieldequip = pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_OFF_HAND);

        if (mainhandequip.isValid() && mainhandequip.get().type() == ItemType.ITEM_TYPE_TWO_HANDED)
            twohandedequip = mainhandequip;

        ItemId pickeditem = pParty.pPickedItem.itemId;

        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) { // hold item
            pEquipType = pParty.pPickedItem.type();
            pSkillType = pParty.pPickedItem.skill();

            if (pSkillType == Skill.SKILL_SPEAR) {
                if (shieldequip.isValid()) {
                    // cant use spear in one hand till master
                    if (pParty.activeCharacter().getActualSkillValue(Skill.SKILL_SPEAR).mastery()
                            .compareTo(Mastery.MASTERY_MASTER) < 0) {
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);

                        return;
                    }

                    pickeditem = pParty.pPickedItem.itemId;
                }
            } else {
                if ((pSkillType == Skill.SKILL_SHIELD || pSkillType == Skill.SKILL_SWORD
                        || pSkillType == Skill.SKILL_DAGGER) && mainhandequip.isValid()
                        && mainhandequip.get().skill() == Skill.SKILL_SPEAR) {
                    // cant use spear in one hand till master
                    if (pParty.activeCharacter().getActualSkillValue(Skill.SKILL_SPEAR).mastery()
                            .compareTo(Mastery.MASTERY_MASTER) < 0) {
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                        return;
                    }
                }
            }

            if (!pParty.activeCharacter().CanEquip_RaceAndAlignmentCheck(pickeditem)) { // special item checks
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                return;
            }

            switch (pEquipType) {
                case ITEM_TYPE_BOW:
                case ITEM_TYPE_ARMOUR:
                case ITEM_TYPE_HELMET:
                case ITEM_TYPE_BELT:
                case ITEM_TYPE_CLOAK:
                case ITEM_TYPE_GAUNTLETS:
                case ITEM_TYPE_BOOTS:
                case ITEM_TYPE_AMULET: {
                    if (!pParty.activeCharacter().HasSkill(pSkillType)) { // hasnt got the skill to use that
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                        return;
                    }

                    if (pParty.activeCharacter().hasUnderwaterSuitEquipped()
                            && (pEquipType != ItemType.ITEM_TYPE_ARMOUR || engine.IsUnderwater())) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error); // cant put anything on wearing wetsuit
                        return;
                    }

                    boolean puttingWetsuitsOn = pParty.pPickedItem.itemId == ItemId.ITEM_QUEST_WETSUIT;
                    boolean takingWetsuitsOff = false;

                    assert itemSlotsForItemType(pEquipType).size() == 1;
                    ItemSlot slot = itemSlotsForItemType(pEquipType).front();
                    InventoryEntry entry = pParty.activeCharacter().inventory.entry(slot);
                    if (entry.isValid()) {
                        Item tmpItem = pParty.activeCharacter().inventory.take(entry);
                        takingWetsuitsOff = tmpItem.itemId == ItemId.ITEM_QUEST_WETSUIT;
                        pParty.activeCharacter().inventory.equip(slot, pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmpItem);
                    } else {
                        // Need to check canEquip here b/c we can run out of inventory space. The branch above doesn't
                        // need this check b/c we're freeing space first.
                        if (pParty.activeCharacter().inventory.canEquip(slot)) {
                            pParty.activeCharacter().inventory.equip(slot, pParty.takeHoldingItem());
                        } else {
                            pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                            return;
                        }
                    }

                    if (puttingWetsuitsOn)
                        WetsuitOn(pParty.activeCharacterIndex());
                    if (takingWetsuitsOff)
                        WetsuitOff(pParty.activeCharacterIndex());

                    return;
                }

                case ITEM_TYPE_RING:
                    if (pParty.activeCharacter().hasUnderwaterSuitEquipped()) { // cant put anything
                                                                               // on wearing wetsuit
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        return;
                    }

                    if (bRingsShownInCharScreen == 0) { // rings not displayd
                        for (ItemSlot equippos : allRingSlots()) {
                            if (pParty.activeCharacter().inventory.canEquip(equippos)) {
                                pParty.activeCharacter().inventory.equip(equippos, pParty.takeHoldingItem());
                                return;
                            }
                        }

                        // cant fit rings so swap out
                        InventoryEntry freeslot = // slot of last ring
                                pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_RING6);
                        if (!freeslot.isValid()) {
                            pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                            return;
                        }

                        Item tmp = pParty.activeCharacter().inventory.take(freeslot);
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_RING6, pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmp);
                        return;

                    } else { // rings displayed if in ring area
                        for (int i = 0; i < 6; ++i) {
                            if (mousex >= OnPaperdollLeftClick_RingsX[i]
                                    && mousex <= (OnPaperdollLeftClick_RingsX[i] + cellSize)
                                    && mousey >= OnPaperdollLeftClick_RingsY[i]
                                    && mousey <= (OnPaperdollLeftClick_RingsY[i] + cellSize)) { // check ring slots
                                pos = ringSlot(i);
                            }
                        }

                        if (pos != ItemSlot.ITEM_SLOT_INVALID) { // we have a position to aim for
                            InventoryEntry entry = pParty.activeCharacter().inventory.entry(pos);
                            if (!entry.isValid()) { // no item in slot so just drop
                                if (pParty.activeCharacter().inventory.canEquip(pos)) { // drop ring into free space
                                    pParty.activeCharacter().inventory.equip(pos, pParty.takeHoldingItem());
                                    return;
                                }
                            } else { // item so swap out
                                Item tmp = pParty.activeCharacter().inventory.take(entry);
                                pParty.activeCharacter().inventory.equip(pos, pParty.takeHoldingItem());
                                pParty.setHoldingItem(tmp);
                                return;
                            }
                        } else { // not click on right area so exit
                            return;
                        }

                        return; // shouldnt get here but in case??
                    }

                case ITEM_TYPE_SHIELD:
                    if (pParty.activeCharacter().hasUnderwaterSuitEquipped()) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        return;
                    }
                    if (!pParty.activeCharacter().HasSkill(pSkillType)) {
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                        return;
                    }
                    if (shieldequip.isValid()) {
                        Item tmp = pParty.activeCharacter().inventory.take(shieldequip);
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_OFF_HAND,
                                pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmp);
                        if (!twohandedequip.isValid())
                            return;
                    } else {
                        if (!pParty.activeCharacter().inventory.canEquip(ItemSlot.ITEM_SLOT_OFF_HAND)) {
                            pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                            return;
                        }
                        if (!twohandedequip.isValid()) {
                            pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_OFF_HAND,
                                    pParty.takeHoldingItem());
                            return;
                        }
                        Item tmp = pParty.activeCharacter().inventory.take(twohandedequip);
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_OFF_HAND,
                                pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmp);
                    }
                    return;
                case ITEM_TYPE_SINGLE_HANDED:
                case ITEM_TYPE_WAND:
                    if (pParty.activeCharacter().hasUnderwaterSuitEquipped()
                            && !isAncientWeapon(pParty.pPickedItem.itemId)) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        return;
                    }
                    if (!pParty.activeCharacter().HasSkill(pSkillType)) {
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                        return;
                    }
                    // dagger at expert or sword at master in left hand
                    if (pSkillType == Skill.SKILL_DAGGER
                            && pParty.activeCharacter().getActualSkillValue(Skill.SKILL_DAGGER).mastery()
                                    .compareTo(Mastery.MASTERY_EXPERT) >= 0
                            || pSkillType == Skill.SKILL_SWORD
                            && pParty.activeCharacter().getActualSkillValue(Skill.SKILL_SWORD).mastery()
                                    .compareTo(Mastery.MASTERY_MASTER) >= 0) {
                        if (deps.mousePosition().x() >= 560) {
                            if (!twohandedequip.isValid()) {
                                if (shieldequip.isValid()) {
                                    Item tmp = pParty.activeCharacter().inventory.take(shieldequip);
                                    pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_OFF_HAND,
                                            pParty.takeHoldingItem());
                                    pParty.setHoldingItem(tmp);
                                    return;
                                }
                                if (!pParty.activeCharacter().inventory.canEquip(ItemSlot.ITEM_SLOT_OFF_HAND)) {
                                    pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                                    return;
                                }
                                pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_OFF_HAND,
                                        pParty.takeHoldingItem());
                                return;
                            }
                        }
                    }
                    if (!mainhandequip.isValid()) {
                        if (!pParty.activeCharacter().inventory.canEquip(ItemSlot.ITEM_SLOT_MAIN_HAND)) {
                            pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                            return;
                        }
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND,
                                pParty.takeHoldingItem());
                        return;
                    }

                    {
                        Item tmp = pParty.activeCharacter().inventory.take(mainhandequip);
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND,
                                pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmp);
                        return;
                    }
                case ITEM_TYPE_TWO_HANDED:
                    if (pParty.activeCharacter().hasUnderwaterSuitEquipped()) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        return;
                    }
                    if (!pParty.activeCharacter().HasSkill(pSkillType)) {
                        pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_EQUIP);
                        return;
                    }
                    if (mainhandequip.isValid()) {
                        if (shieldequip.isValid()) {
                            pAudioPlayer.playUISound(SoundId.SOUND_error);
                            return;
                        }
                        Item tmp = pParty.activeCharacter().inventory.take(mainhandequip);
                        pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND,
                                pParty.takeHoldingItem());
                        pParty.setHoldingItem(tmp);
                    } else {
                        if (shieldequip.isValid()) {
                            Item tmp = pParty.activeCharacter().inventory.take(shieldequip);
                            pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND,
                                    pParty.takeHoldingItem());
                            pParty.setHoldingItem(tmp);
                        } else if (pParty.activeCharacter().inventory.canEquip(ItemSlot.ITEM_SLOT_MAIN_HAND)) {
                            pParty.activeCharacter().inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND,
                                    pParty.takeHoldingItem());
                        } else {
                            pAudioPlayer.playUISound(SoundId.SOUND_error); // Out of inventory space.
                            return;
                        }
                    }
                    return;
                    //-------------------------------------------------------------------------------
                default:
                    pParty.activeCharacter().useItem(pParty.activeCharacterIndex(), false);
                    return;
            }
        }

        // no hold item

        // check if on rings screen - it doesnt use zbuffer
        if (bRingsShownInCharScreen != 0) {
            // assume slot width 32 as per inventory
            if (mousex < 490 || mousex > 618) return;

            if (mousey < 88 || mousey > 282) return;

            if (mousex >= OnPaperdollLeftClick_amuletx && mousex <= (OnPaperdollLeftClick_amuletx + cellSize)
                    && mousey >= OnPaperdollLeftClick_amulety
                    && mousey <= (OnPaperdollLeftClick_amulety + 2 * cellSize)) {
                pos = ItemSlot.ITEM_SLOT_AMULET;
            }

            if (mousex >= OnPaperdollLeftClick_glovex && mousex <= (OnPaperdollLeftClick_glovex + cellSize)
                    && mousey >= OnPaperdollLeftClick_glovey
                    && mousey <= (OnPaperdollLeftClick_glovey + 2 * cellSize)) {
                pos = ItemSlot.ITEM_SLOT_GAUNTLETS;
            }

            for (int i = 0; i < 6; ++i) {
                if (mousex >= OnPaperdollLeftClick_RingsX[i]
                        && mousex <= (OnPaperdollLeftClick_RingsX[i] + cellSize)
                        && mousey >= OnPaperdollLeftClick_RingsY[i]
                        && mousey <= (OnPaperdollLeftClick_RingsY[i] + cellSize)) {
                    pos = ringSlot(i);
                }
            }

            InventoryEntry entry = new InventoryEntry();
            if (pos != ItemSlot.ITEM_SLOT_INVALID)
                entry = pParty.activeCharacter().inventory.entry(pos);

            if (!entry.isValid()) return;

            // enchant / recharge item
            if (IsEnchantingInProgress) {
                enchantItem(entry);
            } else if (Item.ptr_50C9A4_ItemToEnchant == null) {
                pParty.setHoldingItem(pParty.activeCharacter().inventory.take(entry));
            }
        } else { // z picking as before
            int v34 = equipmentHitMap.query(deps.mousePosition(), -1);
            InventoryEntry entry = pParty.activeCharacter().inventory.entry(v34);

            if (entry.isValid()) {
                if (entry.get().itemId == ItemId.ITEM_QUEST_WETSUIT) {
                    if (engine.IsUnderwater()) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                        return;
                    }
                    WetsuitOff(pParty.activeCharacterIndex());
                }

                if (IsEnchantingInProgress) {
                    enchantItem(entry);
                } else if (Item.ptr_50C9A4_ItemToEnchant == null) {
                    pParty.setHoldingItem(pParty.activeCharacter().inventory.take(entry));
                }
            } else {
                InventoryEntry bow = pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_BOW);
                if (bow.isValid())
                    pParty.setHoldingItem(pParty.activeCharacter().inventory.take(bow));
            }
        }
    }

    public static void enchantItem(InventoryEntry entry) {
        CastSpellInfo pSpellInfo = pGUIWindow_CastTargetedSpell.spellInfo();
        pSpellInfo.flags = pSpellInfo.flags.without(SpellCastFlag.ON_CAST_TargetedEnchantment);
        pSpellInfo.targetCharacterIndex = pParty.activeCharacterIndex();
        pSpellInfo.targetInventoryIndex = entry.index();

        Item.ptr_50C9A4_ItemToEnchant = entry.get();
        IsEnchantingInProgress = false;
        engine._messageQueue.clear();
        deps.SetCursorImage("MICON1");
        AfterEnchClickEventId = UIMessageType.UIMSG_Escape;
        AfterEnchClickEventSecondParam = 0;
        AfterEnchClickEventTimeout = Duration.fromRealtimeSeconds(2);
    }

    public static void CharacterUI_ReleaseButtons() {
        if (dword_507CC0_activ_ch != -1) {
            dword_507CC0_activ_ch = -1;
            List<GUIButton> to_delete = new ArrayList<>();
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons)
                if ((pButton.uData & 0x8000) != 0)
                    to_delete.add(pButton);
            for (GUIButton pButton : to_delete)
                pButton.Release();
            for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons)
                if (pButton.msg == UIMessageType.UIMSG_InventoryLeftClick)
                    pButton.rect = savedInventoryLeftClickButtonRect;
        }
    }

    public static boolean ringscreenactive() {
        return bRingsShownInCharScreen != 0;
    }
}
