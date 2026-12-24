package org.jenroth.gui.ui;

import org.jenroth.core.time.CivilDuration;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.LongCivilDuration;
import org.jenroth.engine.Mm7Data;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.renderer.HudLayout;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAnimation;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemSlot;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterInfo;
import org.jenroth.engine.objects.MonsterSpecialAbility;
import org.jenroth.engine.objects.MonsterSpecialAttack;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIFont;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Conditions.conditionImportancyTable;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.nameAndTitle;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.Mm7Data.skillMaxMasteryPerClass;
import static org.jenroth.engine.MapEnumFunctions.isHirelingsBlockedOnMap;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.ActorEnumFunctions.spellForActorBuff;
import static org.jenroth.engine.objects.CharacterEnumFunctions.*;
import static org.jenroth.engine.objects.ItemEnchantment.ITEM_ENCHANTMENT_NULL;
import static org.jenroth.engine.objects.ItemEnumFunctions.*;
import static org.jenroth.engine.objects.MonsterEnumFunctions.*;
import static org.jenroth.engine.objects.MonsterSpecialAbility.*;
import static org.jenroth.engine.objects.MonsterSpecialAttack.*;
import static org.jenroth.engine.objects.MonsterType.*;
import static org.jenroth.engine.objects.NPC.getNPCData;
import static org.jenroth.engine.objects.SpeechId.*;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.spells.SpellEnumFunctions.*;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;
import static org.jenroth.gui.GUIDialogues.*;
import static org.jenroth.gui.GUIWindow.*;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.UIMSG_SkillUp;
import static org.jenroth.gui.ui.ItemGrid.mapToInventoryGrid;
import static org.jenroth.gui.ui.UIGame.gameUIGetMinimapHintText;
import static org.jenroth.gui.ui.UIGame.uiGetHealthManaAndOtherQualitiesStringColor;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public final class UIPopup {
    private UIPopup() {
    }

    public static GraphicsImage parchment;
    public static GraphicsImage messagebox_corner_x; // 5076AC
    public static GraphicsImage messagebox_corner_y; // 5076B4
    public static GraphicsImage messagebox_corner_z; // 5076A8
    public static GraphicsImage messagebox_corner_w; // 5076B0
    public static GraphicsImage messagebox_border_top; // 507698
    public static GraphicsImage messagebox_border_bottom; // 5076A4
    public static GraphicsImage messagebox_border_left; // 50769C
    public static GraphicsImage messagebox_border_right; // 5076A0

    public static boolean holdingMouseRightButton = false;
    public static boolean rightClickItemActionPerformed = false;
    public static boolean identifyOrRepairReactionPlayed = false;
    public static boolean monsterIdReactionPlayed = false;

    private record StatCoord(int x, int y, int width, int height) {
    }

    private static final StatCoord[] stat_string_coord = { // 4E2940
        new StatCoord(0x1A, 0x39, 0xDC, 0x12), new StatCoord(0x1A, 0x4A, 0xDC, 0x12),
        new StatCoord(0x1A, 0x5B, 0xDC, 0x12), new StatCoord(0x1A, 0x6C, 0xDC, 0x12),
        new StatCoord(0x1A, 0x7D, 0xDC, 0x12), new StatCoord(0x1A, 0x8E, 0xDC, 0x12),
        new StatCoord(0x1A, 0x9F, 0xDC, 0x12), new StatCoord(0x1A, 0xC6, 0xDC, 0x12),
        new StatCoord(0x1A, 0xD7, 0xDC, 0x12), new StatCoord(0x1A, 0xE8, 0xDC, 0x12),
        new StatCoord(0x1A, 0x10C, 0xDC, 0x12), new StatCoord(0x1A, 0x11E, 0xDC, 0x12),
        new StatCoord(0x111, 0x36, 0xBA, 0x12), new StatCoord(0x111, 0x47, 0xBA, 0x12),
        new StatCoord(0x111, 0x58, 0xBA, 0x12), new StatCoord(0x111, 0x7E, 0xBA, 0x12),
        new StatCoord(0x111, 0x8F, 0xBA, 0x12), new StatCoord(0x111, 0xA0, 0xBA, 0x12),
        new StatCoord(0x111, 0xB1, 0xBA, 0x12), new StatCoord(0x111, 0xCA, 0xBA, 0x12),
        new StatCoord(0x111, 0xDD, 0xBA, 0x12), new StatCoord(0x111, 0xF0, 0xBA, 0x12),
        new StatCoord(0x111, 0x103, 0xBA, 0x12), new StatCoord(0x111, 0x116, 0xBA, 0x12),
        new StatCoord(0x111, 0x129, 0xBA, 0x12), new StatCoord(0x13E, 0x12, 0x89, 0x12),
    };

    private static final int[] RightClickPortraitXmin = {20, 131, 242, 357};
    private static final int[] RightClickPortraitXmax = {83, 198, 312, 423};

    public static boolean tryUseItemOnPortrait(Vec2i mousePos) {
        if (pParty.pPickedItem.itemId == ItemId.ITEM_NULL)
            return false;
        for (int i = 0; i < pParty.pCharacters.length; ++i) {
            if (mousePos.x() > RightClickPortraitXmin[i] && mousePos.x() < RightClickPortraitXmax[i]
                    && mousePos.y() > 375 && mousePos.y() < 466) {
                pParty.activeCharacter().useItem(i, true);
                return true;
            }
        }
        return false;
    }

    public static final IndexedArray<MonsterType, Integer> monster_popup_y_offsets =
            IndexedArray.<MonsterType, Integer>builder(Segment.of(MONSTER_TYPE_FIRST, MONSTER_TYPE_LAST))
                    .put(MONSTER_TYPE_ANGEL, -20)
                    .put(MONSTER_TYPE_ARCHER, 20)
                    .put(MONSTER_TYPE_BAT, 0)
                    .put(MONSTER_TYPE_BEHEMOTH, -40)
                    .put(MONSTER_TYPE_BEHOLDER, 0)
                    .put(MONSTER_TYPE_CLERIC_MOON, 0)
                    .put(MONSTER_TYPE_CLERIC_SUN, 0)
                    .put(MONSTER_TYPE_DEVIL, 0)
                    .put(MONSTER_TYPE_DRAGON, 0)
                    .put(MONSTER_TYPE_DRAGONFLY, 0)
                    .put(MONSTER_TYPE_DWARF, -50)
                    .put(MONSTER_TYPE_ELEMENTAL_AIR, 20)
                    .put(MONSTER_TYPE_ELEMENTAL_EARTH, 0)
                    .put(MONSTER_TYPE_ELEMENTAL_FIRE, -10)
                    .put(MONSTER_TYPE_ELEMENTAL_LIGHT, -10)
                    .put(MONSTER_TYPE_ELEMENTAL_WATER, -20)
                    .put(MONSTER_TYPE_ELF_ARCHER, 10)
                    .put(MONSTER_TYPE_ELF_SPEARMAN, -10)
                    .put(MONSTER_TYPE_FIGHTER_CHAIN, 0)
                    .put(MONSTER_TYPE_FIGHTER_LEATHER, 0)
                    .put(MONSTER_TYPE_FIGHTER_PLATE, 0)
                    .put(MONSTER_TYPE_GARGOYLE, -20)
                    .put(MONSTER_TYPE_GENIE, 10)
                    .put(MONSTER_TYPE_GHOST, -10)
                    .put(MONSTER_TYPE_GOBLIN, 0)
                    .put(MONSTER_TYPE_GOG, 0)
                    .put(MONSTER_TYPE_GOLEM, 0)
                    .put(MONSTER_TYPE_GRIFFIN, -20)
                    .put(MONSTER_TYPE_HARPY, -10)
                    .put(MONSTER_TYPE_HYDRA, 0)
                    .put(MONSTER_TYPE_LICH, 0)
                    .put(MONSTER_TYPE_MAGE, 0)
                    .put(MONSTER_TYPE_MANTICORE, -40)
                    .put(MONSTER_TYPE_MEDUSA, -20)
                    .put(MONSTER_TYPE_MINOTAUR, 0)
                    .put(MONSTER_TYPE_MONK, 0)
                    .put(MONSTER_TYPE_NECROMANCER, 0)
                    .put(MONSTER_TYPE_OOZE, -50)
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_A, -30)
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_B, -30)
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_C, -30)
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_A, -30)
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_B, -30)
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_C, -30)
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_A, 0)
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_B, 0)
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_C, 0)
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_A, 0)
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_B, 0)
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_C, 0)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_A, -20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_B, -20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_C, -20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_A, 20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_B, 20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_C, 20)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_A, 10)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_B, 10)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_C, 10)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_A, 10)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_B, 10)
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_C, 10)
                    .put(MONSTER_TYPE_RAT, -90)
                    .put(MONSTER_TYPE_ROBOT, -60)
                    .put(MONSTER_TYPE_ROC, -40)
                    .put(MONSTER_TYPE_SEA_MONSTER, -20)
                    .put(MONSTER_TYPE_SKELETON_WARRIOR, -20)
                    .put(MONSTER_TYPE_SPIDER, -80)
                    .put(MONSTER_TYPE_SWORDSMAN, -10)
                    .put(MONSTER_TYPE_THIEF, 0)
                    .put(MONSTER_TYPE_TITAN, 0)
                    .put(MONSTER_TYPE_TROGLODYTE, -40)
                    .put(MONSTER_TYPE_VAMPIRE, 0)
                    .put(MONSTER_TYPE_WARLOCK, 0)
                    .put(MONSTER_TYPE_WIGHT, 0)
                    .put(MONSTER_TYPE_WYVERN, -20)
                    .put(MONSTER_TYPE_ZOMBIE, 10)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_A, 0)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_B, 0)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_C, 0)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_A, 0)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_B, 0)
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_C, 0)
                    .put(MONSTER_TYPE_TROLL, -60)
                    .put(MONSTER_TYPE_TREANT, 0)
                    .put(MONSTER_TYPE_GHOUL, 0)
                    .put(MONSTER_TYPE_BLASTERGUY, 0)
                    .put(MONSTER_TYPE_ULTRA_DRAGON, 0)
                    // OE addition, original data table was smaller:
                    .put(MONSTER_TYPE_UNUSED_CAT, 0)
                    .put(MONSTER_TYPE_UNUSED_CHICKEN, 0)
                    .put(MONSTER_TYPE_UNUSED_DOG, 0)
                    .put(MONSTER_TYPE_UNUSED_RAT, 0)
                    .build();

    // OE addition - colors for monster special attack text.
    private static final IndexedArray<MonsterSpecialAttack, Color> monsterSpecialAttackColors =
            IndexedArray.<MonsterSpecialAttack, Color>builder(Segment.of(SPECIAL_ATTACK_FIRST, SPECIAL_ATTACK_LAST))
                    .put(SPECIAL_ATTACK_CURSE, colorTable.Cioccolato)
                    .put(SPECIAL_ATTACK_WEAK, colorTable.Mimosa)
                    .put(SPECIAL_ATTACK_SLEEP, colorTable.ScienceBlue)
                    .put(SPECIAL_ATTACK_DRUNK, colorTable.NavyBlue)
                    .put(SPECIAL_ATTACK_INSANE, colorTable.JazzberryJam)
                    .put(SPECIAL_ATTACK_POISON_WEAK, colorTable.Eucalyptus)
                    .put(SPECIAL_ATTACK_POISON_MEDIUM, colorTable.GreenTeal)
                    .put(SPECIAL_ATTACK_POISON_SEVERE, colorTable.VibrantGreen)
                    .put(SPECIAL_ATTACK_DISEASE_WEAK, colorTable.FlushOrange)
                    .put(SPECIAL_ATTACK_DISEASE_MEDIUM, colorTable.DarkOrange)
                    .put(SPECIAL_ATTACK_DISEASE_SEVERE, colorTable.OrangeyRed)
                    .put(SPECIAL_ATTACK_PARALYZED, colorTable.Primrose)
                    .put(SPECIAL_ATTACK_UNCONSCIOUS, colorTable.StarkWhite)
                    .put(SPECIAL_ATTACK_DEAD, colorTable.BloodRed)
                    .put(SPECIAL_ATTACK_PETRIFIED, colorTable.MediumGrey)
                    .put(SPECIAL_ATTACK_ERADICATED, colorTable.MoonRaker)
                    .put(SPECIAL_ATTACK_BREAK_ANY, colorTable.LaserLemon)
                    .put(SPECIAL_ATTACK_BREAK_ARMOR, colorTable.LaserLemon)
                    .put(SPECIAL_ATTACK_BREAK_WEAPON, colorTable.LaserLemon)
                    .put(SPECIAL_ATTACK_STEAL, colorTable.DirtyYellow)
                    .put(SPECIAL_ATTACK_AGING, colorTable.White)
                    .put(SPECIAL_ATTACK_MANA_DRAIN, colorTable.BoltBlue)
                    .put(SPECIAL_ATTACK_FEAR, colorTable.CornFlowerBlue)
                    .build();

    // OE addition - colors for monster special ability text.
    private static final IndexedArray<MonsterSpecialAbility, Color> monsterSpecialAbilityColors =
            IndexedArray.<MonsterSpecialAbility, Color>builder(
                            Segment.of(MONSTER_SPECIAL_ABILITY_FIRST, MONSTER_SPECIAL_ABILITY_LAST))
                    .put(MONSTER_SPECIAL_ABILITY_MULTI_SHOT, colorTable.Mercury)
                    .put(MONSTER_SPECIAL_ABILITY_SUMMON, colorTable.EasternBlue)
                    .put(MONSTER_SPECIAL_ABILITY_EXPLODE, colorTable.Sunflower)
                    .build();

    /**
     * @offset 0x4179BC
     */
    private static void characterUIDrawTooltip(String title, String content) {
        Vec2i pt = deps.mousePosition();

        Recti popup_window = new Recti(128, pt.y() + 30, 384, 256);
        popup_window = popup_window.withH(assets.pFontSmallnum.calcTextHeight(content, popup_window.w(), 24)
                + 2 * assets.pFontLucida.getHeight() + 24);
        popup_window = GUIWindow.drawMessageBox(popup_window, "");

        popup_window = new Recti(popup_window.x() + 12, popup_window.y() + 12,
                popup_window.w() - 28, popup_window.h() - 12);

        String colored_title = Format.format("{::}{}\f00000\n", ui_character_tooltip_header_default_color.tag(), title);
        GUIWindow.drawTitleText(assets.pFontCreate, 0, 0, colorTable.White, colored_title, 3, popup_window);
        GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(1, assets.pFontLucida.getHeight()), colorTable.White,
                content, popup_window); // popup_window.uFrameY + popup_window.uFrameHeight
    }

    //----- (004151D9) --------------------------------------------------------
    public static void drawPopupWindow(int uX, int uY, int uWidth, int uHeight) {
        if (parchment == null)
            return;

        render.setUIClipRect(new Recti(uX, uY, uWidth, uHeight));

        int parchment_width = parchment.width();
        int parchment_height = parchment.height();

        int uNumTiles = uWidth / parchment_width;
        if (uWidth % parchment_width != 0)
            ++uNumTiles;
        int coord_y = uY;
        for (int j = 0; j <= uHeight / parchment_height; j++) {
            int coord_x = uX - parchment_width;
            for (int i = uNumTiles + 1; i != 0; --i) {
                coord_x += parchment_width;
                render.drawQuad2D(parchment, new Vec2i(coord_x, coord_y));
            }
            coord_y += parchment_height;
        }

        render.drawQuad2D(messagebox_corner_x, new Vec2i(uX, uY));
        render.drawQuad2D(messagebox_corner_y, new Vec2i(uX, uY + uHeight - messagebox_corner_y.height()));
        render.drawQuad2D(messagebox_corner_z, new Vec2i(uX + uWidth - messagebox_corner_z.width(), uY));
        render.drawQuad2D(messagebox_corner_w, new Vec2i(uX + uWidth - messagebox_corner_z.width(),
                uY + uHeight - messagebox_corner_y.height()));

        if (uWidth > messagebox_corner_x.width() + messagebox_corner_z.width()) {
            render.setUIClipRect(new Recti(uX + messagebox_corner_x.width(), uY,
                    uWidth - messagebox_corner_z.width() - messagebox_corner_x.width(), uHeight));

            // horizontal borders
            for (int x = uX + messagebox_corner_x.width();
                    x < uX + uWidth - messagebox_corner_x.width();
                    x += messagebox_border_top.width()) {
                render.drawQuad2D(messagebox_border_top, new Vec2i(x, uY));
                render.drawQuad2D(messagebox_border_bottom,
                        new Vec2i(x, uY + uHeight - messagebox_border_bottom.height()));
            }
        }

        // vertical borders
        if (uHeight > messagebox_corner_x.height() + messagebox_corner_y.height()) {
            render.setUIClipRect(new Recti(uX, uY + messagebox_corner_x.height(), uWidth,
                    uHeight - messagebox_corner_y.height() - messagebox_corner_x.height()));

            for (int y = uY + messagebox_corner_x.height();
                    y < uY + uHeight - messagebox_corner_y.height();
                    y += messagebox_border_right.height()) {
                render.drawQuad2D(messagebox_border_left, new Vec2i(uX, y));
                render.drawQuad2D(messagebox_border_right,
                        new Vec2i(uX + uWidth - messagebox_border_right.width() - 1, y));
            }
        }
        render.resetUIClipRect();
    }

    //----- (0041D895) --------------------------------------------------------
    public static void gameUIDrawItemInfo(Item inspect_item) {
        int frameXpos; // eax@3
        int v34; // esi@81
        int v85;

        if (inspect_item.itemId == ItemId.ITEM_NULL)
            return;

        GraphicsImage inspect_item_image = assets.getIcon(inspect_item.getIconName());

        Recti iteminfo_window = new Recti(0, 40, 384, 180);

        Vec2i pt = deps.mousePosition();
        if (pt.x() <= 320) {
            frameXpos = pt.x() + 30;
        } else {
            frameXpos = pt.x() - iteminfo_window.w() - 30;
        }

        iteminfo_window = iteminfo_window.withX(frameXpos);
        int itemXspacing = 100 - inspect_item_image.width();
        int itemYspacing = 144 - inspect_item_image.height();
        if (itemXspacing > 0)
            itemXspacing = itemXspacing / 2;
        if (itemYspacing <= 0) {
            itemYspacing = 0;
        } else {
            itemYspacing = itemYspacing / 2;
        }

        // added so window is correct size with broken items
        iteminfo_window = iteminfo_window.withH(inspect_item_image.height() + itemYspacing + 54);

        if (pItemTable.items.get(inspect_item.itemId).identifyAndRepairDifficulty == 0)
            inspect_item.setIdentified();

        int GoldAmount = 0;
        if (inspect_item.isGold())
            GoldAmount = inspect_item.goldAmount;

        if (pParty.hasActiveCharacter()) {
            SpeechId speech = SPEECH_NONE;

            // try to identify
            if (!inspect_item.isIdentified()) {
                if (pParty.activeCharacter().canIdentify(inspect_item))
                    inspect_item.setIdentified();
                speech = SPEECH_ID_ITEM_FAIL;
                if (!inspect_item.isIdentified()) {
                    engine._statusBar.setEvent(LSTR_IDENTIFY_FAILED);
                } else {
                    speech = SPEECH_ID_ITEM_STRONG;
                    if (inspect_item.getValue() < 100 * (pParty.activeCharacter().uLevel + 5))
                        speech = SPEECH_ID_ITEM_WEAK;
                }
            }
            inspect_item.updateTempBonus(pParty.getPlayingTime());
            if (inspect_item.isBroken()) {
                if (pParty.activeCharacter().canRepair(inspect_item))
                    inspect_item.setRepaired();
                if (!inspect_item.isBroken()) { // Repair success outranks any identification speech, repair failure yields to it.
                    speech = SPEECH_REPAIR_SUCCESS;
                } else {
                    engine._statusBar.setEvent(LSTR_REPAIR_FAILED);
                    if (speech == SPEECH_NONE)
                        speech = SPEECH_REPAIR_FAIL;
                }
            }
            // TODO(pskelton): replace identifyOrRepairReactionPlayed with a check that the character is already reacting.
            if (speech != SPEECH_NONE && !identifyOrRepairReactionPlayed) {
                pParty.activeCharacter().playReaction(speech);
                identifyOrRepairReactionPlayed = true;
            }
        }

        if (inspect_item.isBroken()) {
            iteminfo_window = GUIWindow.drawMessageBox(iteminfo_window, "");
            render.setUIClipRect(new Recti(iteminfo_window.x() + 12, iteminfo_window.y() + 12,
                    iteminfo_window.w() - 24, iteminfo_window.h() - 24));
            iteminfo_window = iteminfo_window.withW(iteminfo_window.w() - 24).withH(iteminfo_window.h() - 12);

            render.drawQuad2D(inspect_item_image, new Vec2i(iteminfo_window.x() + itemXspacing,
                    itemYspacing + iteminfo_window.y() + 30), colorTable.Red);

            GUIWindow.drawTitleText(assets.pFontArrus, 0, 12, colorTable.PaleCanary, inspect_item.getDisplayName(), 3,
                    iteminfo_window);
            GUIWindow.drawTitleText(assets.pFontArrus, 100,
                    (iteminfo_window.h() >> 1) - assets.pFontArrus.calcTextHeight(localization.str(LSTR_BROKEN_ITEM),
                            iteminfo_window.w(), 0) / 2,
                    colorTable.TorchRed, localization.str(LSTR_BROKEN_ITEM), 3, iteminfo_window);
            render.resetUIClipRect();

            return;
        }

        if (!inspect_item.isIdentified()) {
            iteminfo_window = GUIWindow.drawMessageBox(iteminfo_window, "");
            render.setUIClipRect(new Recti(iteminfo_window.x() + 12, iteminfo_window.y() + 12,
                    iteminfo_window.w() - 24, iteminfo_window.h() - 24));
            iteminfo_window = iteminfo_window.withW(iteminfo_window.w() - 24).withH(iteminfo_window.h() - 12);
            render.drawQuad2D(inspect_item_image, new Vec2i(iteminfo_window.x() + itemXspacing,
                    itemYspacing + iteminfo_window.y() + 30));
            GUIWindow.drawTitleText(assets.pFontArrus, 0, 12, colorTable.PaleCanary,
                    pItemTable.items.get(inspect_item.itemId).unidentifiedName, 3, iteminfo_window);
            GUIWindow.drawTitleText(assets.pFontArrus, 100,
                    (iteminfo_window.h() >> 1) - assets.pFontArrus.calcTextHeight(localization.str(LSTR_NOT_IDENTIFIED),
                            iteminfo_window.w(), 0) / 2,
                    colorTable.TorchRed, localization.str(LSTR_NOT_IDENTIFIED), 3, iteminfo_window);
            render.resetUIClipRect();
            return;
        }

        String[] text = {"", "", ""};

        text[0] = localization.format(LSTR_TYPE_S, pItemTable.items.get(inspect_item.itemId).unidentifiedName);

        switch (inspect_item.type()) {
            case ITEM_TYPE_SINGLE_HANDED, ITEM_TYPE_TWO_HANDED -> {
                text[1] = Format.format("{}: +{}   {}: {}d{}", localization.str(LSTR_ATTACK),
                        inspect_item.getDamageMod(), localization.str(LSTR_DAMAGE), inspect_item.getDamageDice(),
                        inspect_item.getDamageRoll());
                if (inspect_item.getDamageMod() != 0)
                    text[1] += Format.format("+{}", inspect_item.getDamageMod());
            }
            case ITEM_TYPE_BOW -> {
                text[1] = Format.format("{}: +{}   {}: {}d{}", localization.str(LSTR_SHOOT),
                        inspect_item.getDamageMod(), localization.str(LSTR_DAMAGE), inspect_item.getDamageDice(),
                        inspect_item.getDamageRoll());
                if (inspect_item.getDamageMod() != 0)
                    text[1] += Format.format("+{}", inspect_item.getDamageMod());
            }
            case ITEM_TYPE_ARMOUR, ITEM_TYPE_SHIELD, ITEM_TYPE_HELMET, ITEM_TYPE_BELT, ITEM_TYPE_CLOAK,
                    ITEM_TYPE_GAUNTLETS, ITEM_TYPE_BOOTS, ITEM_TYPE_RING, ITEM_TYPE_AMULET -> {
                if (inspect_item.getDamageDice() != 0)
                    text[1] = Format.format("{}: +{}", localization.str(LSTR_ARMOR),
                            inspect_item.getDamageDice() + inspect_item.getDamageMod());
            }
            default -> {
            }
        }

        if (GoldAmount == 0) {
            // this is CORRECT! do not move to switch!
            if (inspect_item.isPotion()) {
                if (inspect_item.potionPower != 0)
                    text[2] = Format.format("{}: {}", localization.str(LSTR_POWER), inspect_item.potionPower);
            } else if (inspect_item.isReagent()) {
                text[2] = Format.format("{}: {}", localization.str(LSTR_POWER), inspect_item.getReagentPower());
            } else if (inspect_item.standardEnchantment != null) {
                text[2] = Format.format("{}: {} +{}", localization.str(LSTR_SPECIAL),
                        pItemTable.standardEnchantments.get(inspect_item.standardEnchantment).attributeName,
                        inspect_item.standardEnchantmentStrength);
            } else if (inspect_item.specialEnchantment != ITEM_ENCHANTMENT_NULL) {
                text[2] = Format.format("{}: {}", localization.str(LSTR_SPECIAL),
                        pItemTable.specialEnchantments.get(inspect_item.specialEnchantment).description);
            } else if (inspect_item.isWand()) {
                text[2] = Format.sprintf(localization.str(LSTR_FMT_S_U_OUT_OF_U), localization.str(LSTR_CHARGES),
                        inspect_item.numCharges, inspect_item.maxCharges);
            }
        }
        iteminfo_window = iteminfo_window.withW(iteminfo_window.w() - 12);
        int Str_int = 3 * (assets.pFontArrus.getHeight() + 8);
        for (String s : text)
            if (!s.isEmpty())
                Str_int += assets.pFontComic.calcTextHeight(s, iteminfo_window.w(), 100) + 3;
        String description = pItemTable.items.get(inspect_item.itemId).description;
        if (!description.isEmpty())
            Str_int += assets.pFontSmallnum.calcTextHeight(description, iteminfo_window.w(), 100);
        iteminfo_window = iteminfo_window.withH(inspect_item_image.height() + itemYspacing + 54);
        if (Str_int > iteminfo_window.h())
            iteminfo_window = iteminfo_window.withH(Str_int);
        boolean hasTempEnchantment = inspect_item.flags.has(ItemFlag.ITEM_TEMP_BONUS)
                && (inspect_item.specialEnchantment != ITEM_ENCHANTMENT_NULL || inspect_item.standardEnchantment != null);
        if (hasTempEnchantment)
            iteminfo_window = iteminfo_window.withH(iteminfo_window.h() + assets.pFontComic.getHeight());
        v85 = 0;
        if (assets.pFontArrus.getHeight() != 0) {
            if (assets.pFontArrus.calcTextHeight(inspect_item.getIdentifiedName(), iteminfo_window.w() - 24, 0)
                    / assets.pFontArrus.getHeight() != 0)
                v85 = assets.pFontArrus.getHeight();
        }
        iteminfo_window = iteminfo_window.withW(iteminfo_window.w() + 12).withH(iteminfo_window.h() + v85);

        // flush draw before starting popup window
        render.drawTwodVerts();

        iteminfo_window = GUIWindow.drawMessageBox(iteminfo_window, "");
        render.setUIClipRect(new Recti(iteminfo_window.x() + 12, iteminfo_window.y() + 12,
                iteminfo_window.w() - 24, iteminfo_window.h() - 24));
        iteminfo_window = iteminfo_window.withW(iteminfo_window.w() - 12).withH(iteminfo_window.h() - 12);
        render.drawQuad2D(inspect_item_image, new Vec2i(iteminfo_window.x() + itemXspacing,
                iteminfo_window.y() + (iteminfo_window.h() - inspect_item_image.height()) / 2));

        v34 = v85 + 35;

        for (String s : text) {
            if (!s.isEmpty()) {
                GUIWindow.drawText(assets.pFontComic, new Vec2i(100, v34), colorTable.White, s, iteminfo_window);
                v34 += assets.pFontComic.calcTextHeight(s, iteminfo_window.w(), 100) + 3;
            }
        }
        if (!description.isEmpty())
            GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(100, v34), colorTable.White, description,
                    iteminfo_window);
        iteminfo_window = iteminfo_window.withX(iteminfo_window.x() + 12).withW(iteminfo_window.w() - 24);
        GUIWindow.drawTitleText(assets.pFontArrus, 0, 12, colorTable.PaleCanary, inspect_item.getIdentifiedName(), 3,
                iteminfo_window);
        iteminfo_window = iteminfo_window.withW(iteminfo_window.w() + 24).withX(iteminfo_window.x() - 12);

        if (GoldAmount != 0) {
            String txt = Format.format("{}: {}", localization.str(LSTR_VALUE), GoldAmount);
            GUIWindow.drawText(assets.pFontComic,
                    new Vec2i(100, iteminfo_window.h() - assets.pFontComic.getHeight()), colorTable.White, txt,
                    iteminfo_window);
            render.resetUIClipRect();
        } else {
            if (hasTempEnchantment) {
                LongCivilDuration d =
                        inspect_item.enchantmentExpirationTime.minus(pParty.getPlayingTime()).toLongCivilDuration();

                String txt4 = "Duration:";
                boolean formatting = false;

                // TODO(captainurist): check how other durations are formatted, this is not the only place that creates
                //                     a CivilDuration. Unify the code?

                formatting |= d.years() != 0;
                if (formatting)
                    txt4 += Format.format(" {}:yr", d.years());

                formatting |= d.months() != 0;
                if (formatting)
                    txt4 += Format.format(" {}:mo", d.months());

                formatting |= d.days() != 0;
                if (formatting)
                    txt4 += Format.format(" {}:dy", d.days());

                formatting |= d.hours() != 0;
                if (formatting)
                    txt4 += Format.format(" {}:hr", d.hours());

                formatting |= d.minutes() != 0;
                if (formatting)
                    txt4 += Format.format(" {}:mn", d.minutes());

                GUIWindow.drawText(assets.pFontComic,
                        new Vec2i(100, iteminfo_window.h() - 2 * assets.pFontComic.getHeight()), colorTable.White,
                        txt4, iteminfo_window);
            }

            String txt2 = Format.format("{}: {}", localization.str(LSTR_VALUE), inspect_item.getValue());
            GUIWindow.drawText(assets.pFontComic,
                    new Vec2i(100, iteminfo_window.h() - assets.pFontComic.getHeight()), colorTable.White, txt2,
                    iteminfo_window);

            String txt3;
            if (inspect_item.flags.has(ItemFlag.ITEM_STOLEN)) {
                txt3 = localization.str(LSTR_STOLEN);
            } else {
                if (!inspect_item.flags.has(ItemFlag.ITEM_HARDENED)) {
                    render.resetUIClipRect();
                    return;
                }
                txt3 = localization.str(LSTR_HARDENED);
            }

            GUIWindow.drawText(assets.pFontComic, new Vec2i(assets.pFontComic.getLineWidth(txt2) + 132,
                    iteminfo_window.h() - assets.pFontComic.getHeight()), colorTable.Red, txt3, iteminfo_window);
            render.resetUIClipRect();
        }
    }

    // TODO(captainurist): function-local static, the doll's animation state should live in the popup window.
    private static final Actor MonsterPopup_Draw_pMonsterInfoUI_Doll = new Actor();

    /**
     * Render the monster info popup.
     *
     * @param uActorID                      ID of the actor to show info for.
     * @param pWindow                       The window to render into, or {@code null} to measure content only.
     * @return                              Actual width/height needed to render.
     */
    public static Sizei monsterPopupDraw(int uActorID, Recti pWindow) {
        // Geometry hardcoded constants
        final int X_LEFT_COLUMN = 12; // "Effects" label
        final int X_EFFECT_LIST = X_LEFT_COLUMN + 16; // Effects list
        final int X_RIGHT_COLUMN = 150; // Most right-side labels
        final int X_RIGHT_INDENTED = X_RIGHT_COLUMN + 20; // Resistance labels & extended spells/specials
        final int X_RIGHT_DEFAULT_SPELLS = X_RIGHT_COLUMN + 70; // Spells when "extended" is off
        final int X_RIGHT_DATA = X_RIGHT_COLUMN + 91; // Numbers
        final int X_POS_DOLL = X_LEFT_COLUMN + 1; // 1px frame
        final int Y_POS_DOLL = 52;
        final int SIZE_DOLL = 128;
        final int Y_EFFECT_LIST = Y_POS_DOLL + SIZE_DOLL; // Lower edge doll frame - add an empty line!
        final int RIGHT_BOTTOM_MARGIN = 16; // Added to measured bottom and right edge of rendered text

        Actor doll = MonsterPopup_Draw_pMonsterInfoUI_Doll;
        Actor actor = Actor.pActors.get(uActorID);
        MonsterInfo monsterInfo = actor.monsterInfo;

        /*------------------------------- Top and Doll -------------------------------*/
        if (pWindow != null) {
            Duration actionLen;
            if (monsterInfo.id == doll.monsterInfo.id) {
                actionLen = doll.currentActionLength;
            } else {
                // copy actor info if different
                doll.assign(actor);
                doll.currentActionAnimation = ActorAnimation.ANIM_Bored;
                doll.currentActionTime = new Duration();
                actionLen = Duration.randomRealtimeSeconds(vrng, 1, 3);
                doll.currentActionLength = actionLen;
            }

            if (doll.currentActionTime.compareTo(actionLen) > 0) {
                doll.currentActionTime = new Duration();
                if (doll.currentActionAnimation == ActorAnimation.ANIM_Bored
                        || doll.currentActionAnimation == ActorAnimation.ANIM_AtkMelee) {
                    doll.currentActionAnimation = ActorAnimation.ANIM_Standing;
                    doll.currentActionLength = Duration.randomRealtimeSeconds(vrng, 1, 2);
                } else {
                    doll.currentActionAnimation = ActorAnimation.ANIM_Bored;
                    if (!isPeasant(doll.monsterInfo.id) && vrng.random(30) < 100)
                        doll.currentActionAnimation = ActorAnimation.ANIM_AtkMelee;
                    doll.currentActionLength = pSpriteFrameTable.pSpriteSFrames
                            .get(actor.spriteIds.get(doll.currentActionAnimation)).animationLength;
                }
            }

            Recti doll_rect = new Recti(pWindow.x() + X_POS_DOLL, pWindow.y() + Y_POS_DOLL, SIZE_DOLL, SIZE_DOLL);

            SpriteFrame Portrait_Sprite = pSpriteFrameTable.getFrame(
                    actor.spriteIds.get(doll.currentActionAnimation), doll.currentActionTime);

            // Draw portrait border
            render.resetUIClipRect();
            render.fillRect(doll_rect, colorTable.Black);

            Recti frameRect = new Recti(doll_rect.topLeft().minus(new Vec2i(1, 1)),
                    doll_rect.bottomRight().plus(new Vec2i(1, 1)));
            render.beginLines2D();
            render.rasterLine2D(frameRect.topLeft(), frameRect.topRight(), colorTable.Jonquil, colorTable.Jonquil);
            render.rasterLine2D(frameRect.topRight(), frameRect.bottomRight(), colorTable.Jonquil, colorTable.Jonquil);
            render.rasterLine2D(frameRect.bottomRight(), frameRect.bottomLeft(), colorTable.Jonquil,
                    colorTable.Jonquil);
            render.rasterLine2D(frameRect.bottomLeft(), frameRect.topLeft(), colorTable.Jonquil, colorTable.Jonquil);
            render.endLines2D();

            // Draw portrait
            int Popup_Y_Offset = monster_popup_y_offsets.get(monsterTypeForMonsterId(monsterInfo.id)) - 40;
            render.drawMonsterPortrait(doll_rect, Portrait_Sprite, Popup_Y_Offset);
            doll.currentActionTime = doll.currentActionTime.plus(animTimer.dt());

            // Draw name and profession
            String str = actor.getDisplayName();
            GUIWindow.drawTitleText(assets.pFontComic, 0, 12, colorTable.PaleCanary, str, 3, pWindow);

            // health bar
            Actor.drawHealthBar(actor, pWindow);
        }

        /*------------------------------- Determine Detail Level -------------------------------*/
        // Debug option for full info
        boolean monster_full_informations = engine.config.debug.FullMonsterID.value();
        boolean normal_level = monster_full_informations;
        boolean expert_level = monster_full_informations;
        boolean master_level = monster_full_informations;
        boolean grandmaster_level = monster_full_informations;
        boolean for_effects = monster_full_informations;
        boolean showCurrentHp = monster_full_informations
                || pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_DETECT_LIFE).active();

        if (pParty.hasActiveCharacter()) {
            Mastery skill_mastery = Mastery.MASTERY_NONE;
            CombinedSkillValue idMonsterSkill =
                    pParty.activeCharacter().getActualSkillValue(Skill.SKILL_MONSTER_ID);
            int skill_points = idMonsterSkill.level();

            if (skill_points > 0) {
                skill_mastery = idMonsterSkill.mastery();
                if (skill_mastery == Mastery.MASTERY_NOVICE) {
                    if (skill_points + 10 >= monsterInfo.level)
                        normal_level = true;
                } else if (skill_mastery == Mastery.MASTERY_EXPERT) {
                    if (2 * skill_points + 10 >= monsterInfo.level) {
                        normal_level = true;
                        expert_level = true;
                    }
                } else if (skill_mastery == Mastery.MASTERY_MASTER) {
                    if (3 * skill_points + 10 >= monsterInfo.level) {
                        normal_level = true;
                        expert_level = true;
                        master_level = true;
                        for_effects = true;
                    }
                } else if (skill_mastery == Mastery.MASTERY_GRANDMASTER) {
                    normal_level = true;
                    expert_level = true;
                    master_level = true;
                    grandmaster_level = true;
                    for_effects = true;
                }
            }

            // Only play reaction once per right click.
            if (actor.aiState != AIState.Dead && actor.aiState != AIState.Dying
                    && !monsterIdReactionPlayed && skill_mastery != Mastery.MASTERY_NONE) {
                SpeechId speech;
                if (normal_level || expert_level || master_level || grandmaster_level) {
                    if (monsterInfo.level >= pParty.activeCharacter().uLevel - 5) {
                        speech = SPEECH_ID_MONSTER_STRONG;
                    } else {
                        speech = SPEECH_ID_MONSTER_WEAK;
                    }
                } else {
                    speech = SPEECH_ID_MONSTER_FAIL;
                }
                pParty.activeCharacter().playReaction(speech);
                monsterIdReactionPlayed = true;
            }
        }

        // Additionally show Attack2 if Attack1 is visible, and Special Attack (Break, Insanity...) if Spells are visible:
        boolean extended = engine.config.settings.ExtendedMonsterInfo.value();

        /*------------------------------- Left side -------------------------------*/
        GUIFont font = assets.pFontSmallnum;
        int lineAdvance = assets.pFontSmallnum.getHeight() - 3;
        int pTextHeight = Y_EFFECT_LIST + lineAdvance; // Start effects below portrait
        if (pWindow != null)
            GUIWindow.drawText(font, new Vec2i(X_LEFT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_EFFECTS), pWindow);
        pTextHeight += lineAdvance;
        if (!for_effects) {
            if (pWindow != null)
                GUIWindow.drawText(font, new Vec2i(X_EFFECT_LIST, pTextHeight), colorTable.White,
                        localization.str(LSTR_UNKNOWN_VALUE), pWindow);
            pTextHeight += lineAdvance;
        } else {
            boolean hasBuffs = false;
            for (ActorBuff buff : actor.buffs.indices()) {
                if (actor.buffs.get(buff).active()) {
                    hasBuffs = true;
                    String text = localization.actorBuffName(buff);
                    if (!text.isEmpty()) {
                        if (pWindow != null)
                            GUIWindow.drawText(font, new Vec2i(X_EFFECT_LIST, pTextHeight),
                                    getSpellColor(spellForActorBuff(buff)), text, pWindow);
                        pTextHeight += lineAdvance;
                    }
                }
            }
            if (!hasBuffs) {
                if (pWindow != null)
                    GUIWindow.drawText(font, new Vec2i(X_EFFECT_LIST, pTextHeight), colorTable.White,
                            localization.str(LSTR_NONE), pWindow);
                pTextHeight += lineAdvance;
            }
        }

        /*------------------------------- Right side -------------------------------*/
        int leftTextHeight = pTextHeight;
        pTextHeight = Y_POS_DOLL;
        int maxWidth = 0; // The max width of the info at X_RIGHT_DATA

        String hpStr, acStr;
        if (normal_level) {
            hpStr = Format.format("{}", monsterInfo.hp);
            acStr = Format.format("{}", monsterInfo.ac);
        } else {
            hpStr = acStr = localization.str(LSTR_UNKNOWN_VALUE);
        }
        if (showCurrentHp && extended)
            hpStr = Format.format("{} / {}", actor.hp, hpStr);
        if (pWindow != null) {
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_HIT_POINTS), pWindow);
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, hpStr, pWindow);
        } else {
            maxWidth = Math.max(maxWidth, font.getLineWidth(hpStr));
        }
        pTextHeight += lineAdvance;
        if (pWindow != null) {
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_ARMOR_CLASS), pWindow);
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, acStr, pWindow);
        } else {
            maxWidth = Math.max(maxWidth, font.getLineWidth(acStr));
        }
        pTextHeight += 2 * lineAdvance;

        // TODO(captainurist): Display ranged attack as "Ranged attack". This currently doesn't fit in the table, we used
        //                     to just do attackStr + " R" but that's cryptic. Redo properly with dynamic alignment.

        String attackStr, damageStr;
        if (expert_level) {
            attackStr = displayNameForDamageType(monsterInfo.attack1Type, localization);
            if (monsterInfo.attack1DamageBonus != 0) {
                damageStr = Format.format("{}d{}+{}", monsterInfo.attack1DamageDiceRolls,
                        monsterInfo.attack1DamageDiceSides, monsterInfo.attack1DamageBonus);
            } else {
                damageStr = Format.format("{}d{}", monsterInfo.attack1DamageDiceRolls,
                        monsterInfo.attack1DamageDiceSides);
            }
        } else {
            attackStr = damageStr = localization.str(LSTR_UNKNOWN_VALUE);
        }
        if (pWindow != null) {
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_ATTACK), pWindow);
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, attackStr, pWindow);
        } else {
            maxWidth = Math.max(maxWidth, font.getLineWidth(attackStr));
        }
        pTextHeight += lineAdvance;
        if (pWindow != null) {
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_DAMAGE), pWindow);
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, damageStr, pWindow);
        } else {
            maxWidth = Math.max(maxWidth, font.getLineWidth(damageStr));
        }
        if (expert_level && extended && monsterInfo.attack2Chance > 0
                && (monsterInfo.attack2DamageDiceRolls > 0 || monsterInfo.attack2DamageBonus > 0)) {
            attackStr = displayNameForDamageType(monsterInfo.attack2Type, localization);
            if (monsterInfo.attack2DamageBonus != 0) {
                damageStr = Format.format("{}d{}+{}", monsterInfo.attack2DamageDiceRolls,
                        monsterInfo.attack2DamageDiceSides, monsterInfo.attack2DamageBonus);
            } else {
                damageStr = Format.format("{}d{}", monsterInfo.attack2DamageDiceRolls,
                        monsterInfo.attack2DamageDiceSides);
            }
            pTextHeight += lineAdvance;
            if (pWindow != null) {
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                        localization.str(LSTR_ATTACK), pWindow);
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, attackStr, pWindow);
            } else {
                maxWidth = Math.max(maxWidth, font.getLineWidth(attackStr));
            }
            pTextHeight += lineAdvance;
            if (pWindow != null) {
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                        localization.str(LSTR_DAMAGE), pWindow);
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, damageStr, pWindow);
            } else {
                maxWidth = Math.max(maxWidth, font.getLineWidth(damageStr));
            }
        }
        if (master_level && extended && monsterInfo.specialAttackType != MonsterSpecialAttack.SPECIAL_ATTACK_NONE) {
            pTextHeight += lineAdvance;
            if (pWindow != null) {
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_INDENTED, pTextHeight),
                        monsterSpecialAttackColors.get(monsterInfo.specialAttackType),
                        localization.specialAttackName(monsterInfo.specialAttackType), pWindow);
            }
        }
        if (master_level && extended
                && monsterInfo.specialAbilityType != MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_NONE) {
            pTextHeight += lineAdvance;
            if (pWindow != null) {
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_INDENTED, pTextHeight),
                        monsterSpecialAbilityColors.get(monsterInfo.specialAbilityType),
                        localization.monsterSpecialAbilityName(monsterInfo.specialAbilityType), pWindow);
            }
        }
        pTextHeight += 2 * lineAdvance;

        String spellTitleStr = localization.str(LSTR_SPELL);
        // 1 is in-line with spellTitleStr (only non-extended), 2 and 3 own lines
        String spell1Str = "", spell2Str = "", spell3Str = "";
        int spellX = extended ? X_RIGHT_INDENTED : X_RIGHT_DEFAULT_SPELLS;
        if (master_level) {
            if (monsterInfo.spell1Id == SpellId.SPELL_NONE && monsterInfo.spell2Id == SpellId.SPELL_NONE) {
                spell1Str = localization.str(LSTR_NONE);
                spellX = X_RIGHT_DATA;
            }
            if (monsterInfo.spell1Id != SpellId.SPELL_NONE && monsterInfo.spell2Id != SpellId.SPELL_NONE)
                spellTitleStr = localization.str(LSTR_SPELLS);
            if (monsterInfo.spell1Id != SpellId.SPELL_NONE) {
                if (extended) {
                    spell2Str = Format.format("{} {}", deps.spellShortName(monsterInfo.spell1Id),
                            localization.skillValueShortString(monsterInfo.spell1SkillMastery));
                } else {
                    spell1Str = deps.spellShortName(monsterInfo.spell1Id);
                }
            }
            if (monsterInfo.spell2Id != SpellId.SPELL_NONE) {
                if (extended) {
                    spell3Str = Format.format("{} {}", deps.spellShortName(monsterInfo.spell2Id),
                            localization.skillValueShortString(monsterInfo.spell2SkillMastery));
                } else {
                    spell2Str = deps.spellShortName(monsterInfo.spell2Id);
                }
            }
        } else {
            spell1Str = localization.str(LSTR_UNKNOWN_VALUE);
            spellX = X_RIGHT_DATA;
        }
        if (pWindow != null) {
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil, spellTitleStr,
                    pWindow);
            if (!spell1Str.isEmpty())
                GUIWindow.drawText(font, new Vec2i(spellX, pTextHeight), colorTable.White, spell1Str, pWindow);
        }
        if (!spell2Str.isEmpty()) {
            pTextHeight += lineAdvance;
            if (pWindow != null)
                GUIWindow.drawText(font, new Vec2i(spellX, pTextHeight), colorTable.White, spell2Str, pWindow);
        }
        if (!spell3Str.isEmpty()) {
            pTextHeight += lineAdvance;
            if (pWindow != null)
                GUIWindow.drawText(font, new Vec2i(spellX, pTextHeight), colorTable.White, spell3Str, pWindow);
        }
        pTextHeight += 2 * lineAdvance;

        String[] resTypes = {
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_FIRE),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_AIR),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_WATER),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_EARTH),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_SPIRIT),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_MIND),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_BODY),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_LIGHT),
            localization.spellSchoolName(MagicSchool.MAGIC_SCHOOL_DARK),
            localization.str(LSTR_PHYSICAL),
        };

        int[] resValues = {
            monsterInfo.resFire,
            monsterInfo.resAir,
            monsterInfo.resWater,
            monsterInfo.resEarth,
            monsterInfo.resSpirit,
            monsterInfo.resMind,
            monsterInfo.resBody,
            monsterInfo.resLight,
            monsterInfo.resDark,
            monsterInfo.resPhysical, // Physical & Dark were switched, was a bug?
        };

        if (pWindow != null)
            GUIWindow.drawText(font, new Vec2i(X_RIGHT_COLUMN, pTextHeight), colorTable.Jonquil,
                    localization.str(LSTR_RESISTANCES), pWindow);
        pTextHeight += lineAdvance;

        String resStr;
        for (int i = 0; i < 10; i++) {
            if (!grandmaster_level) {
                resStr = localization.str(LSTR_UNKNOWN_VALUE);
            } else if (resValues[i] == 200) {
                resStr = localization.str(LSTR_IMMUNE);
            } else if (resValues[i] != 0) {
                if (extended) {
                    resStr = Format.format("{}", resValues[i]);
                } else {
                    resStr = localization.str(LSTR_RESISTANT);
                }
            } else {
                resStr = localization.str(LSTR_NONE);
            }

            if (pWindow != null) {
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_INDENTED, pTextHeight), colorTable.Jonquil, resTypes[i],
                        pWindow);
                GUIWindow.drawText(font, new Vec2i(X_RIGHT_DATA, pTextHeight), colorTable.White, resStr, pWindow);
            } else {
                maxWidth = Math.max(maxWidth, font.getLineWidth(resStr));
            }
            pTextHeight += lineAdvance;
        }

        /*------------------------------- Bottom -------------------------------*/
        if (leftTextHeight > pTextHeight)
            pTextHeight = leftTextHeight;
        pTextHeight += lineAdvance;

        // cast spell: Detect life
        if (showCurrentHp && !extended) {
            if (pWindow != null) {
                String str = Format.format("{}: {}", localization.str(LSTR_CURRENT_HIT_POINTS), actor.hp);
                GUIWindow.drawTitleText(font, 0, pTextHeight, colorTable.White, str, 3, pWindow);
            }
            pTextHeight += lineAdvance;
        }

        // Debug - show actor AI state with full information
        if (monster_full_informations) {
            if (pWindow != null) {
                String str = Format.format("ActorId: {}   AI State: {}", uActorID, actor.aiState.value());
                GUIWindow.drawTitleText(font, 0, pTextHeight, colorTable.White, str, 3, pWindow);
            }
            pTextHeight += lineAdvance;
        }

        return new Sizei(X_RIGHT_DATA + maxWidth + RIGHT_BOTTOM_MARGIN, pTextHeight + RIGHT_BOTTOM_MARGIN);
    }

    /**
     * @offset 0x00417BB5
     *
     * @brief Generating message for skill description popup.
     *
     * @param uPlayerID                     Character identifier.
     * @param uPlayerSkillType              Skill type identifier.
     */
    public static String characterUIGetSkillDescText(int uPlayerID, Skill uPlayerSkillType) {
        int line_width = Math.max(Math.max(Math.max(Math.max(
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_NORMAL)),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_EXPERT))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_MASTER))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_GRAND_1))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_BONUS_2)));

        int base_skill = pParty.pCharacters[uPlayerID].getSkillValue(uPlayerSkillType).level();
        int actual_skill = pParty.pCharacters[uPlayerID].getActualSkillValue(uPlayerSkillType).level();

        String Description = localization.skillDescription(uPlayerSkillType);
        if (!localization.skillDescriptionNormal(uPlayerSkillType).isEmpty()) {
            Description = Format.format("{}\n\n", Description);

            for (Mastery mastery : allSkillMasteries()) {
                Description += Format.format(
                        "{::}{}\t{:03}:\t{:03}{}\t000\n",
                        GUIWindow.getSkillColor(pParty.pCharacters[uPlayerID].classType, uPlayerSkillType, mastery).tag(),
                        localization.masteryName(mastery),
                        line_width + 3,
                        line_width + 10,
                        localization.skillDescription(uPlayerSkillType, mastery));
            }
        }

        if (base_skill != actual_skill)
            Description += Format.format("{::}\n{}\t{:03}:\t{:03}+{}\n", colorTable.White.tag(),
                    localization.str(LSTR_BONUS_2), line_width + 3, line_width + 10, actual_skill - base_skill);

        return Description;
    }

    public static void characterUISkillsTabShowHint() {
        Vec2i mousePos = deps.mousePosition();
        int pX = mousePos.x();
        int pY = mousePos.y();

        if (pX < 24 || pX > 455 || pY < 18 || pY > 36) {
            for (GUIButton pButton : GUIWindow.pGUIWindow_CurrentMenu.vButtons) {
                if (pButton.msg == UIMSG_SkillUp && pButton.contains(pX, pY)) {
                    Skill skill = Skill.of(pButton.msg_param);
                    String pSkillDescText = characterUIGetSkillDescText(pParty.activeCharacterIndex(), skill);
                    characterUIDrawTooltip(localization.skillName(skill), pSkillDescText);
                    return;
                }
            }
        } else {
            characterUIDrawTooltip(localization.str(LSTR_SKILL_POINTS), localization.skillPointsDescription());
        }
    }

    //----- (00418083) --------------------------------------------------------
    public static void characterUIStatsTabShowHint() {
        int pStringNum; // edi@1
        Color pTextColor; // eax@15
        String pHourWord; // ecx@17
        String pDayWord; // eax@20

        Vec2i pt = deps.mousePosition();
        for (pStringNum = 0; pStringNum < stat_string_coord.length; ++pStringNum) {
            if (pt.x() >= stat_string_coord[pStringNum].x()
                    && pt.x() <= stat_string_coord[pStringNum].x() + stat_string_coord[pStringNum].width()) {
                if (pt.y() >= stat_string_coord[pStringNum].y()
                        && pt.y() <= stat_string_coord[pStringNum].y() + stat_string_coord[pStringNum].height())
                    break;
            }
        }

        switch (pStringNum) {
            case 0, 1, 2, 3, 4, 5, 6 -> // Attributes
                    characterUIDrawTooltip(
                            localization.attributeName(Attribute.of(pStringNum)),
                            localization.attributeDescription(Attribute.of(pStringNum)));
            case 7 -> // Health Points
                    characterUIDrawTooltip(localization.str(LSTR_HIT_POINTS), localization.hpDescription());
            case 8 -> // Spell Points
                    characterUIDrawTooltip(localization.str(LSTR_SPELL_POINTS), localization.spDescription());
            case 9 -> // Armour class
                    characterUIDrawTooltip(localization.str(LSTR_ARMOR_CLASS), localization.armourClassDescription());
            case 10 -> { // Character Condition
                String str = localization.characterConditionDescription() + "\n";

                for (Condition condition : conditionImportancyTable()) {
                    if (pParty.activeCharacter().conditions.has(condition)) {
                        str += " \n";
                        Duration condition_time =
                                pParty.getPlayingTime().minus(pParty.activeCharacter().conditions.get(condition));
                        CivilDuration d = condition_time.toCivilDuration();
                        pTextColor = UIGame.getConditionDrawColor(condition);
                        str += Format.format("{::}{}\f00000 - ", pTextColor.tag(),
                                localization.characterConditionName(condition));
                        if (d.hours() != 0 && d.hours() <= 1) {
                            pHourWord = localization.str(LSTR_HOUR);
                        } else {
                            pHourWord = localization.str(LSTR_HOURS);
                        }
                        if (d.days() != 0 && d.days() <= 1) {
                            pDayWord = localization.str(LSTR_DAY_CAPITALIZED);
                        } else {
                            pDayWord = localization.str(LSTR_DAYS);
                        }
                        str += Format.format("{} {}, {} {}", d.days(), pDayWord, d.hours(), pHourWord);
                    }
                }

                if (!str.isEmpty())
                    characterUIDrawTooltip(localization.str(LSTR_CONDITION), str);
            }
            case 11 -> // Fast Spell
                    characterUIDrawTooltip(localization.str(LSTR_QUICK_SPELL), localization.fastSpellDescription());
            case 12 -> // Character Age
                    characterUIDrawTooltip(localization.str(LSTR_AGE), localization.ageDescription());
            case 13 -> // Character Level
                    characterUIDrawTooltip(localization.str(LSTR_LEVEL), localization.levelDescription());
            case 14 -> { // Experience
                int eligbleLevel = pParty.activeCharacter().uLevel;
                do {
                    if (pParty.activeCharacter().experience < getExperienceRequiredForLevel(eligbleLevel))
                        break;
                    ++eligbleLevel;
                } while (eligbleLevel <= 10000);

                String str = "";
                if (eligbleLevel > pParty.activeCharacter().uLevel)
                    str = localization.format(LSTR_YOU_ARE_ELIGIBLE_TO_TRAIN_TO_U, eligbleLevel);
                int nextLevelExp = (int) (getExperienceRequiredForLevel(eligbleLevel)
                        - pParty.activeCharacter().experience);
                str += "\n" + localization.format(LSTR_YOU_NEED_D_MORE_EXPERIENCE_TO_TRAIN_TO, nextLevelExp,
                        eligbleLevel + 1);
                str = localization.expDescription() + "\n \n" + str;

                characterUIDrawTooltip(localization.str(LSTR_EXPERIENCE), str);
            }
            case 15 -> { // Attack Bonus
                Duration meleerecov = pParty.activeCharacter().getAttackRecoveryTime(false);
                // TODO(captainurist): fmt can throw
                // TODO(captainurist): write it out in game seconds?
                String description = Format.sprintf(localization.str(LSTR_FMT_RECOVERY_TIME_D), meleerecov.ticks());
                description = Format.format("{}\n\n{}", localization.meleeAttackDescription(), description);
                characterUIDrawTooltip(localization.str(LSTR_ATTACK_BONUS), description);
            }
            case 16 -> // Attack Damage
                    characterUIDrawTooltip(localization.str(LSTR_ATTACK_DAMAGE),
                            localization.meleeDamageDescription());
            case 17 -> { // Missle Bonus
                boolean hasBow = pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_BOW).isValid();
                InventoryEntry weapon = pParty.activeCharacter().inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND);
                boolean hasBlaster = weapon.isValid() && weapon.get().skill() == Skill.SKILL_BLASTER;
                // TODO(captainurist): fmt can throw
                String description;
                if (hasBow || hasBlaster) {
                    // Blaster takes precendence in the event both are equipped
                    Duration missRecov = pParty.activeCharacter().getAttackRecoveryTime(!hasBlaster);
                    description = Format.sprintf(localization.str(LSTR_FMT_RECOVERY_TIME_D), missRecov.ticks()); // NOLINT: this is not ::sprintf.
                } else {
                    description = localization.str(LSTR_RECOVERY_TIME_NA);
                }
                description = Format.format("{}\n\n{}", localization.rangedAttackDescription(), description);
                characterUIDrawTooltip(localization.str(LSTR_SHOOT_BONUS), description);
            }
            case 18 -> // Missle Damage
                    characterUIDrawTooltip(localization.str(LSTR_SHOOT_DAMAGE),
                            localization.rangedDamageDescription());
            case 19 -> // Fire Resistance
                    characterUIDrawTooltip(localization.str(LSTR_FIRE), localization.fireResistanceDescription());
            case 20 -> // Air Resistance
                    characterUIDrawTooltip(localization.str(LSTR_AIR), localization.airResistanceDescription());
            case 21 -> // Water Resistance
                    characterUIDrawTooltip(localization.str(LSTR_WATER), localization.waterResistanceDescription());
            case 22 -> // Earth Resistance
                    characterUIDrawTooltip(localization.str(LSTR_EARTH), localization.earthResistanceDescription());
            case 23 -> // Mind Resistance
                    characterUIDrawTooltip(localization.str(LSTR_MIND), localization.mindResistanceDescription());
            case 24 -> // Body Resistance
                    characterUIDrawTooltip(localization.str(LSTR_BODY), localization.bodyResistanceDescription());
            case 25 -> // Skill Points
                    characterUIDrawTooltip(localization.str(LSTR_SKILL_POINTS), localization.skillPointsDescription());
            case 26 -> // Class description
                    characterUIDrawTooltip(
                            localization.expand(localization.className(pParty.activeCharacter().classType)),
                            localization.classDescription(pParty.activeCharacter().classType));
            default -> {
            }
        }
    }

    //----- (00410B28) --------------------------------------------------------
    public static void drawSpellDescriptionPopup(SpellId spell_id) {
        int v3; // eax@2

        Vec2i pt = deps.mousePosition();

        if (pt.y() <= 250) {
            v3 = pt.y() + 30;
        } else {
            v3 = 30;
        }

        Recti frameRect = new Recti(90, v3, 328, 68);

        int v5 = Math.max(Math.max(Math.max(
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_NORMAL)),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_EXPERT))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_MASTER))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_GRAND_1)));

        String str = spellDescriptionText(spell_id, v5);
        frameRect = frameRect.withH(frameRect.h() + assets.pFontSmallnum.calcTextHeight(str, frameRect.w(), 0));
        if (frameRect.h() < 150)
            frameRect = frameRect.withH(150);
        frameRect = frameRect.withW(pViewport.w());
        frameRect = GUIWindow.drawMessageBox(frameRect, "");
        frameRect = frameRect.withW(frameRect.w() - 12).withH(frameRect.h() - 12);
        GUIWindow.drawTitleText(assets.pFontArrus, 120, 12, colorTable.PaleCanary, deps.spellName(spell_id), 3,
                frameRect);
        GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(120, 44), colorTable.White, str, frameRect);
        frameRect = frameRect.withW(108);
        Skill skill = skillForMagicSchool(pParty.activeCharacter().lastOpenedSpellbookPage);
        Mastery skill_mastery = pParty.activeCharacter().getSkillValue(skill).mastery();
        GUIWindow.drawTitleText(assets.pFontComic, 12, 75, colorTable.White, localization.skillName(skill), 3,
                frameRect);

        if (skill_mastery == Mastery.MASTERY_NONE) {
            if (engine.config.debug.AllMagic.value()) {
                skill_mastery = Mastery.MASTERY_GRANDMASTER;
            } else {
                assert false : "Character doesnt have this magic skill!";
            }
        }

        String str2 = Format.format("{}\n{}", localization.str(LSTR_SP_COST),
                deps.spellManaCost(spell_id, skill_mastery));
        GUIWindow.drawTitleText(assets.pFontComic, 12, frameRect.h() - assets.pFontComic.getHeight() - 16,
                colorTable.White, str2, 3, frameRect);
        Mm7Data.dword_507B00_spell_info_to_draw_in_popup = SpellId.SPELL_NONE;
    }

    private static String spellDescriptionText(SpellId spell, int lineWidth) {
        return Format.format(
                "{}\n\n{}\t{:03}:\t{:03}{}\t000\n{}\t{:03}:\t{:03}{}\t000\n{}\t{:03}:\t{:03}{}\t000\n{}\t{:03}:\t{:03}{}",
                deps.spellDescription(spell),
                localization.str(LSTR_NORMAL), lineWidth + 3, lineWidth + 10,
                deps.spellSkillDescription(spell, Mastery.MASTERY_NOVICE),
                localization.str(LSTR_EXPERT), lineWidth + 3, lineWidth + 10,
                deps.spellSkillDescription(spell, Mastery.MASTERY_EXPERT),
                localization.str(LSTR_MASTER), lineWidth + 3, lineWidth + 10,
                deps.spellSkillDescription(spell, Mastery.MASTERY_MASTER),
                localization.str(LSTR_GRAND_1), lineWidth + 3, lineWidth + 10,
                deps.spellSkillDescription(spell, Mastery.MASTERY_GRANDMASTER));
    }

    private static final IndexedArray<PartyBuff, Color> drawBuffPopupWindow_spellTooltipColors =
            IndexedArray.<PartyBuff, Color>builder(Segment.of(PartyBuff.PARTY_BUFF_FIRST, PartyBuff.PARTY_BUFF_LAST))
                    .put(PartyBuff.PARTY_BUFF_RESIST_AIR, colorTable.Anakiwa)
                    .put(PartyBuff.PARTY_BUFF_RESIST_BODY, colorTable.FlushOrange)
                    .put(PartyBuff.PARTY_BUFF_DAY_OF_GODS, colorTable.PaleCanary)
                    .put(PartyBuff.PARTY_BUFF_DETECT_LIFE, colorTable.Mercury)
                    .put(PartyBuff.PARTY_BUFF_RESIST_EARTH, colorTable.Gray)
                    .put(PartyBuff.PARTY_BUFF_FEATHER_FALL, colorTable.Anakiwa)
                    .put(PartyBuff.PARTY_BUFF_RESIST_FIRE, colorTable.DarkOrange)
                    .put(PartyBuff.PARTY_BUFF_FLY, colorTable.Anakiwa)
                    .put(PartyBuff.PARTY_BUFF_HASTE, colorTable.DarkOrange)
                    .put(PartyBuff.PARTY_BUFF_HEROISM, colorTable.Mercury)
                    .put(PartyBuff.PARTY_BUFF_IMMOLATION, colorTable.DarkOrange)
                    .put(PartyBuff.PARTY_BUFF_INVISIBILITY, colorTable.Anakiwa)
                    .put(PartyBuff.PARTY_BUFF_RESIST_MIND, colorTable.PurplePink)
                    .put(PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC, colorTable.FlushOrange)
                    .put(PartyBuff.PARTY_BUFF_SHIELD, colorTable.Anakiwa)
                    .put(PartyBuff.PARTY_BUFF_STONE_SKIN, colorTable.Gray)
                    .put(PartyBuff.PARTY_BUFF_TORCHLIGHT, colorTable.DarkOrange)
                    .put(PartyBuff.PARTY_BUFF_RESIST_WATER, colorTable.AzureRadiance)
                    .put(PartyBuff.PARTY_BUFF_WATER_WALK, colorTable.AzureRadiance)
                    .put(PartyBuff.PARTY_BUFF_WIZARD_EYE, colorTable.Anakiwa)
                    .build();

    /**
     * @offset 0x41D73D
     */
    private static void drawBuffPopupWindow() {
        int stringCount;

        Recti frameRect = new Recti(38, 60, 400, 0);

        stringCount = 0;
        for (SpellBuff spellBuff : pParty.pPartyBuffs)
            stringCount += spellBuff.active() ? 1 : 0;

        frameRect = frameRect.withH(assets.pFontArrus.getHeight() + 72);
        frameRect = frameRect.withH(frameRect.h() + (stringCount - 1) * assets.pFontArrus.getHeight());
        frameRect = GUIWindow.drawMessageBox(frameRect, "");
        GUIWindow.drawTitleText(assets.pFontArrus, 0, 12, colorTable.White, localization.str(LSTR_ACTIVE_PARTY_SPELLS),
                3, frameRect);
        if (stringCount == 0)
            GUIWindow.drawTitleText(assets.pFontComic, 0, 40, colorTable.White, localization.str(LSTR_NONE), 3,
                    frameRect);

        stringCount = 0;
        for (PartyBuff i : pParty.pPartyBuffs.indices()) {
            if (pParty.pPartyBuffs.get(i).active()) {
                Duration remaingTime = pParty.pPartyBuffs.get(i).getExpireTime().minus(pParty.getPlayingTime());
                int yPos = stringCount * assets.pFontComic.getHeight() + 40;
                GUIWindow.drawText(assets.pFontComic, new Vec2i(52, yPos),
                        drawBuffPopupWindow_spellTooltipColors.get(i), localization.partyBuffName(i), frameRect);
                GUIWindow.drawBuffRemainingTimeString(yPos, frameRect, remaingTime, assets.pFontComic);
                stringCount++;
                if (i == PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC
                        && engine.config.gameplay.ShowProtectionMagicPower.value()) {
                    yPos = stringCount * assets.pFontComic.getHeight() + 40;
                    GUIWindow.drawText(assets.pFontComic, new Vec2i(32, yPos), colorTable.White,
                            "\r020" + localization.format(LSTR_REMAINING_POWER, pParty.pPartyBuffs.get(i).power),
                            frameRect);
                    stringCount++;
                }
            }
        }
    }

    /**
     * @offset 0x4B1523
     */
    public static void showSpellbookInfo(ItemId spellbook) {
        assert isSpellbook(spellbook);
        SpellId spell = spellForSpellbook(spellbook);

        Vec2i cursorPos = deps.mousePosition();
        int popupVertPos = 30;
        if (cursorPos.y() <= 320)
            popupVertPos = cursorPos.y() + 30;

        Recti popup = new Recti(90, popupVertPos, 328, 68);

        int maxLineWidth = Math.max(Math.max(Math.max(
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_NORMAL)),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_EXPERT))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_MASTER))),
                assets.pFontSmallnum.getLineWidth(localization.str(LSTR_GRAND_1)));

        String str = spellDescriptionText(spell, maxLineWidth);

        popup = popup.withH(popup.h() + assets.pFontSmallnum.calcTextHeight(str, popup.w(), 0));
        if (popup.h() < 150)
            popup = popup.withH(150);
        popup = popup.withW(pViewport.w());
        popup = GUIWindow.drawMessageBox(popup, "");
        popup = popup.withW(popup.w() - 12).withH(popup.h() - 12);
        GUIWindow.drawTitleText(assets.pFontArrus, 120, 12, colorTable.PaleCanary, deps.spellName(spell), 3, popup);
        GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(120, 44), colorTable.White, str, popup);
        popup = popup.withW(108);
        GUIWindow.drawTitleText(assets.pFontComic, 12, 75, colorTable.White,
                localization.skillName(skillForSpell(spell)), 3, popup);

        str = Format.format("{}\n{}", localization.str(LSTR_SP_COST),
                deps.spellManaCost(spell, Mastery.MASTERY_NOVICE));
        GUIWindow.drawTitleText(assets.pFontComic, 12, popup.h() - assets.pFontComic.getHeight() - 16,
                colorTable.White, str, 3, popup);
    }

    //----- new function
    public static void showPopupShopSkills() {
        Vec2i mousePos = deps.mousePosition();
        int pX = mousePos.x();
        int pY = mousePos.y();

        if (GUIWindow.pDialogueWindow != null && GUIWindow.pDialogueWindow.pNumPresenceButton != 0) {
            for (GUIButton pButton : GUIWindow.pDialogueWindow.vButtons) {
                if (pButton.contains(pX, pY)) {
                    if (isSkillLearningDialogue(DialogueId.of(pButton.msg_param))) {
                        Skill skill_id = getLearningDialogueSkill(DialogueId.of(pButton.msg_param));
                        if (skillMaxMasteryPerClass.get(pParty.activeCharacter().classType).get(skill_id)
                                != Mastery.MASTERY_NONE
                                && !pParty.activeCharacter().pActiveSkills.get(skill_id).exists()) {
                            // is this skill visible
                            String pSkillDescText =
                                    characterUIGetSkillDescText(pParty.activeCharacterIndex(), skill_id);
                            characterUIDrawTooltip(localization.skillName(skill_id), pSkillDescText);
                            return;
                        }
                    }
                }
            }
        }
    }

    //----- (004B1A2D) --------------------------------------------------------
    public static void showPopupShopItem() {
        // TODO(pskelton): Extract common item picking code
        Item item; // ecx@13
        int testpos;
        HouseType houseType = deps.houseBuildingType(window_SpeakInHouse);
        DialogueId dialogue = deps.currentDialogue(window_SpeakInHouse);

        if (houseType == HouseType.HOUSE_TYPE_INVALID)
            return;

        if (dialogue.value() < DialogueId.DIALOGUE_SHOP_BUY_STANDARD.value())
            return;

        Vec2i pt = deps.mousePosition();

        if (houseType.value() <= HouseType.HOUSE_TYPE_ALCHEMY_SHOP.value()) {
            if (dialogue == DialogueId.DIALOGUE_SHOP_BUY_STANDARD || dialogue == DialogueId.DIALOGUE_SHOP_BUY_SPECIAL) {
                switch (houseType) {
                    case HOUSE_TYPE_WEAPON_SHOP: {
                        int testx = (pt.x() - 30) / 70;
                        if (testx >= 0 && testx < 6) {
                            item = shopItem(dialogue, testx);

                            if (item.itemId != ItemId.ITEM_NULL) {
                                testpos = ((60 - (deps.shopUiItemInStore(testx).width() / 2)) + testx * 70);
                                if (pt.x() >= testpos
                                        && pt.x() < (testpos + (deps.shopUiItemInStore(testx).width()))) {
                                    if (pt.y() >= deps.weaponYPos(testx) + 30 && pt.y() < (deps.weaponYPos(testx) + 30
                                            + (deps.shopUiItemInStore(testx).height())))
                                        gameUIDrawItemInfo(item);
                                } else {
                                    return;
                                }
                            }
                        } else {
                            return;
                        }

                        break;
                    }

                    case HOUSE_TYPE_ARMOR_SHOP: {
                        int testx = (pt.x() - 40) / 105;
                        if (testx >= 0 && testx < 4) {
                            if (pt.y() >= 126)
                                testx += 4;

                            item = shopItem(dialogue, testx);

                            if (item.itemId != ItemId.ITEM_NULL) {
                                if (testx >= 4) {
                                    testpos = ((90 - (deps.shopUiItemInStore(testx).width() / 2)) + (testx * 105)
                                            - 420); // low row
                                } else {
                                    testpos = ((86 - (deps.shopUiItemInStore(testx).width() / 2)) + testx * 105);
                                }

                                if (pt.x() >= testpos
                                        && pt.x() <= testpos + (deps.shopUiItemInStore(testx).width())) {
                                    if ((pt.y() >= 126 && pt.y() < (126 + (deps.shopUiItemInStore(testx).height())))
                                            || (pt.y() <= 98
                                            && pt.y() >= (98 - (deps.shopUiItemInStore(testx).height())))) {
                                        gameUIDrawItemInfo(item);
                                    } else {
                                        return;
                                    }
                                }
                            } else {
                                return;
                            }
                        }
                        break;
                    }

                    case HOUSE_TYPE_ALCHEMY_SHOP:
                    case HOUSE_TYPE_MAGIC_SHOP: {
                        int testx = (pt.x()) / 75;
                        // testx limits check
                        if (testx >= 0 && testx < 6) {
                            if (pt.y() >= 152)
                                testx += 6;

                            item = shopItem(dialogue, testx);

                            if (item.itemId != ItemId.ITEM_NULL) {
                                if (pt.y() > 152) {
                                    testpos = 75 * testx - (deps.shopUiItemInStore(testx).width() / 2) + 40 - 450;
                                } else {
                                    testpos = 75 * testx - (deps.shopUiItemInStore(testx).width() / 2) + 40;
                                }

                                if (pt.x() >= testpos
                                        && pt.x() <= testpos + (deps.shopUiItemInStore(testx).width())) {
                                    if ((pt.y() <= 308 && pt.y() >= (308 - (deps.shopUiItemInStore(testx).height())))
                                            || (pt.y() <= 152
                                            && pt.y() >= (152 - (deps.shopUiItemInStore(testx).height())))) {
                                        gameUIDrawItemInfo(item);
                                    } else {
                                        return;
                                    }
                                }
                            } else {
                                return;
                            }
                        }
                        break;
                    }

                    default:
                        return;
                }
            }

            if (dialogue.value() >= DialogueId.DIALOGUE_SHOP_SELL.value()
                    && dialogue.value() <= DialogueId.DIALOGUE_SHOP_REPAIR.value()
                    || dialogue == DialogueId.DIALOGUE_SHOP_DISPLAY_EQUIPMENT) {
                Vec2i pos = mapToInventoryGrid(pt, new Vec2i(14, 17));
                if (pt.x() <= 13 || pt.x() >= 462 || !pParty.activeCharacter().inventory.entry(pos).isValid())
                    return;

                gameUIDrawItemInfo(pParty.activeCharacter().inventory.entry(pos).get());
                return;
            }
        }

        if (houseType.value() <= HouseType.HOUSE_TYPE_MIRRORED_PATH_GUILD.value()
                && dialogue == DialogueId.DIALOGUE_GUILD_BUY_BOOKS) {
            int testx = (pt.x() - 32) / 70;
            if (testx >= 0 && testx < 6) {
                if (pt.y() >= 250)
                    testx += 6;

                item = pParty.spellBooksInGuilds.get(deps.houseId(window_SpeakInHouse))[testx];

                if (item.itemId != ItemId.ITEM_NULL) {
                    if (pt.y() >= 250) {
                        testpos = 32 + 70 * testx - 420;
                    } else {
                        testpos = 32 + 70 * testx;
                    }

                    if (pt.x() >= testpos && pt.x() <= testpos + (deps.shopUiItemInStore(testx).width())
                            && ((pt.y() >= 90 && pt.y() <= (90 + (deps.shopUiItemInStore(testx).height())))
                            || (pt.y() >= 250 && pt.y() <= (250 + (deps.shopUiItemInStore(testx).height())))))
                        showSpellbookInfo(pParty.spellBooksInGuilds.get(deps.houseId(window_SpeakInHouse))[testx].itemId);
                }
            }
        }
    }

    private static Item shopItem(DialogueId dialogue, int index) {
        if (dialogue == DialogueId.DIALOGUE_SHOP_BUY_STANDARD) {
            return pParty.standartItemsInShops.get(deps.houseId(window_SpeakInHouse))[index];
        } else {
            return pParty.specialItemsInShops.get(deps.houseId(window_SpeakInHouse))[index];
        }
    }

    //----- (0041D3B7) --------------------------------------------------------
    public static void gameUICharacterQuickRecordDraw(Recti window, int characterIndex) {
        GraphicsImage v13; // eax@6
        String spellName; // eax@16
        int v36; // esi@22
        int uFramesetIDa; // [sp+20h] [bp-8h]@18
        OeCharacter player = pParty.pCharacters[characterIndex];

        int numActivePlayerBuffs = 0;
        for (SpellBuff buff : player.pCharacterBuffs)
            if (buff.active())
                ++numActivePlayerBuffs;

        window = window.withH((assets.pFontArrus.getHeight() + 162)
                + ((numActivePlayerBuffs - 1) * assets.pFontArrus.getHeight()));
        window = GUIWindow.drawMessageBox(window, "");

        if (player.isEradicated()) {
            v13 = UIGame.game_ui_player_face_eradicated;
        } else if (player.isDead()) {
            v13 = UIGame.game_ui_player_face_dead;
        } else {
            int faceTextureIndex = 1;
            if (player.portrait == PortraitId.PORTRAIT_TALK) {
                faceTextureIndex = player.talkAnimation.currentFrameIndex();
            } else {
                faceTextureIndex = pPortraitFrameTable.animationFrameIndex(
                        pPortraitFrameTable.animationId(player.portrait), animTimer.time());
            }
            player.portraitImageIndex = (short) (faceTextureIndex - 1);
            v13 = UIGame.game_ui_player_faces[characterIndex][faceTextureIndex - 1];
        }

        render.drawQuad2D(v13, new Vec2i(window.x() + 24, window.y() + 24));

        // TODO(captainurist): do a 2nd rewrite here
        String str =
                Format.format("{::}{}\f00000\n", ui_character_header_text_color.tag(),
                        nameAndTitle(player.name, player.classType))
                + Format.format("{} : {::}{}\f00000 / {}\n",
                        localization.str(LSTR_HIT_POINTS),
                        uiGetHealthManaAndOtherQualitiesStringColor(player.health, player.getMaxHealth()).tag(),
                        player.health, player.getMaxHealth())
                + Format.format("{} : {::}{}\f00000 / {}\n",
                        localization.str(LSTR_SPELL_POINTS),
                        uiGetHealthManaAndOtherQualitiesStringColor(player.mana, player.getMaxMana()).tag(),
                        player.mana, player.getMaxMana())
                + Format.format("{}: {::}{}\f00000\n",
                        localization.str(LSTR_CONDITION),
                        UIGame.getConditionDrawColor(player.getMajorConditionIdx()).tag(),
                        localization.characterConditionName(player.getMajorConditionIdx()));

        if (player.uQuickSpell != SpellId.SPELL_NONE) {
            spellName = deps.spellShortName(player.uQuickSpell);
        } else {
            spellName = localization.str(LSTR_NONE);
        }

        str += Format.format("{}: {}", localization.str(LSTR_QUICK_SPELL), spellName);

        GUIWindow.drawText(assets.pFontArrus, new Vec2i(120, 22), colorTable.White, str, window);

        uFramesetIDa = 0;
        for (CharacterBuff i : player.pCharacterBuffs.indices()) {
            SpellBuff buff = player.pCharacterBuffs.get(i);
            if (buff.active()) {
                v36 = uFramesetIDa++ * assets.pFontComic.getHeight() + 134;
                GUIWindow.drawText(assets.pFontComic, new Vec2i(52, v36),
                        ui_game_character_record_playerbuff_colors.get(i), localization.characterBuffName(i), window);
                GUIWindow.drawBuffRemainingTimeString(v36, window,
                        buff.getExpireTime().minus(pParty.getPlayingTime()), assets.pFontComic);
            }
        }

        String active_spells = localization.format(LSTR_ACTIVE_SPELLS_S,
                uFramesetIDa == 0 ? localization.str(LSTR_NONE) : "");
        GUIWindow.drawText(assets.pFontArrus, new Vec2i(14, 114), colorTable.White, active_spells, window);
    }

    public static void gameUIDrawNPCPopup(int _this) { // PopupWindowForBenefitAndJoinText
        if (!isHirelingsBlockedOnMap(engine._currentLoadedMapId)) {
            FlatHirelings buf = new FlatHirelings();
            buf.prepare();

            if (_this + pParty.hirelingScrollPosition < buf.size()) {
                NPCData pNPC = getNPCData(-1 - pParty.hirelingScrollPosition - _this);
                String pText = "";

                if (pNPC != null) {
                    // TODO(captainurist): we need a saner check for baby dragon, comparing pointers here is
                    // questionable.
                    if (pNPC == pNPCStats.pNPCData[57]) {
                        pText = pNPCTopics[512].pText; // Baby dragon text.
                    } else if (pNPC.profession != NpcProfession.NPC_PROFESSION_NONE) {
                        pText = pNPCStats.pProfessions.get(pNPC.profession).pBenefits;
                        if (pText.isEmpty())
                            pText = pNPCStats.pProfessions.get(pNPC.profession).pJoinText;
                    }

                    Recti popup_window = new Recti(38, 60, 276, 0);
                    popup_window = popup_window.withH(assets.pFontArrus.calcTextHeight(pText, popup_window.w(), 0)
                            + 2 * assets.pFontArrus.getHeight() + 24);
                    if (popup_window.h() < 130)
                        popup_window = popup_window.withH(130);
                    popup_window = popup_window.withW(400);
                    popup_window = GUIWindow.drawMessageBox(popup_window, "");
                    String tex_name = Format.format("NPC{:03}", pNPC.portraitId);
                    render.drawQuad2D(assets.getIcon(tex_name),
                            new Vec2i(popup_window.x() + 22, popup_window.y() + 36));

                    GUIWindow.drawTitleText(assets.pFontArrus, 0, 12, colorTable.PaleCanary, nameAndTitle(pNPC), 3,
                            popup_window);
                    popup_window = popup_window.withW(popup_window.w() - 24);
                    GUIWindow.drawText(assets.pFontArrus, new Vec2i(100, 36), colorTable.White,
                            GUIWindow.buildDialogueString(pText, 0, pNPC), popup_window);
                }
            }
        }
    }

    /**
     * Right-click dispatcher for the current screen. Called every frame from {@code GUI_UpdateWindows} while
     * {@link #holdingMouseRightButton} is set, as its last step, so the resulting popup lands on top of every window's
     * {@code Update()} output.
     *
     * <p>Not every branch is pure rendering. Does potion mixing, identification, repair, plays the monster-id speech
     * reaction.
     *
     * @param mousePos                      Mouse position in 640x480 UI coordinates.
     * @offset 0x00416D62
     */
    public static void uiOnMouseRightClick(Vec2i mousePos) {
        int pX = mousePos.x();
        int pY = mousePos.y();

        switch (current_screen_type) {
            case SCREEN_CASTING: {
                inventoryItemPopupAndAlchemy();
                break;
            }
            case SCREEN_CHEST: {
                if (!pParty.activeCharacter().canAct()) {
                    Recti popup_window = new Recti(0, 40, 384, 180);
                    if (pX <= 320) {
                        popup_window = popup_window.withX(pX + 30);
                    } else {
                        popup_window = popup_window.withX(pX - 414);
                    }
                    GUIWindow.drawMessageBox(popup_window, localization.format(
                            LSTR_S_IS_IN_NO_CONDITION_TO_S,
                            pParty.activeCharacter().name,
                            localization.str(LSTR_IDENTIFY_ITEMS)));
                } else {
                    // this could be put into a chest function

                    // TODO(captainurist): use pchestoffsets
                    int inventoryYCoord = Integer.divideUnsigned(pY - 34, 32);
                    int inventoryXCoord = Integer.divideUnsigned(pX - 42, 32);

                    InventoryEntry entry = Chest.vChests.get(pGUIWindow_CurrentChest.chestId()).inventory
                            .entry(new Vec2i(inventoryXCoord, inventoryYCoord));
                    if (entry.isValid())
                        gameUIDrawItemInfo(entry.get());
                }
                break;
            }

            case SCREEN_GAME: {
                if (GUIWindow.getCurrentMenuID().value() > MenuType.MENU_MAIN.value())
                    break;

                HudLayout hud = render.hudLayout();
                int rx = hud.rightShiftX();
                int bx = hud.bottomShiftX();
                boolean inBottomBar = hud.floating()
                        ? (pY >= 376 && pX >= bx + 4 && pX < bx + 464)
                        : (pY > pViewport.y() + pViewport.h() - 1);
                boolean inRightPanel = pX >= hud.panelRightX();

                if (inBottomBar) {
                    int characterIndex = Integer.divideUnsigned(pX - bx, 118);
                    if (pX >= bx && characterIndex < 4) // portaits zone
                        gameUICharacterQuickRecordDraw(new Recti(38, 60, 400, 200), characterIndex);
                } else if (inRightPanel) {
                    if (pY >= 130) {
                        if (pX >= 476 + rx && pX <= 636 + rx && pY >= 240 && pY <= 300) { // buff_tooltip zone
                            drawBuffPopupWindow();
                        } else if (pX < 485 + rx || pX > 548 + rx || pY < 156 || pY > 229) { // NPC zone
                            if (!(pX < 566 + rx || pX > 629 + rx || pY < 156 || pY > 229)) {
                                gameUIDrawNPCPopup(1); // NPC 2
                            }
                        } else {
                            gameUIDrawNPCPopup(0); // NPC 1
                        }
                    } else { // minimap zone
                        Recti popupRect = new Recti(130 + rx, 140, 256, 64);
                        GUIWindow.drawMessageBox(popupRect, gameUIGetMinimapHintText());
                    }
                } else { // game zone
                    Recti popup_window = new Recti(pX - 350, 40, 320, 320);
                    if (pX <= pViewport.center().x())
                        popup_window = popup_window.withX(pX + 30);

                    Pid pointedObject = deps.pickMouseForInfo().pid();
                    if (pointedObject.type() == ObjectType.OBJECT_Actor) {
                        render.beginScene2D();
                        Sizei size = monsterPopupDraw(pointedObject.id(), null);
                        popup_window = popup_window.withW(size.w()).withH(size.h());
                        popup_window = GUIWindow.drawMessageBox(popup_window, "");
                        monsterPopupDraw(pointedObject.id(), popup_window);
                    }
                    if (pointedObject.type() == ObjectType.OBJECT_Sprite && !pObjectTable.pObjects
                            .get(pSpriteObjects.get(pointedObject.id()).uObjectDescID).uFlags
                            .has(ObjectDescFlag.OBJECT_DESC_UNPICKABLE))
                        gameUIDrawItemInfo(pSpriteObjects.get(pointedObject.id()).containing_item);
                }
                break;
            }
            case SCREEN_BOOKS: {
                if (pGUIWindow_CurrentMenu.eWindowType != WindowType.WINDOW_MAPS_BOOK || !pViewport.contains(mousePos))
                    break;

                String hint = deps.getMapBookHintText(mousePos.x(), mousePos.y());
                if (!hint.isEmpty()) {
                    Recti popupRect = new Recti(pX + 5, pY + 5, assets.pFontArrus.getLineWidth(hint) + 32, 64);
                    GUIWindow.drawMessageBox(popupRect, hint);
                }
                break;
            }
            case SCREEN_CHARACTERS:
            case SCREEN_SHOP_INVENTORY:
            case SCREEN_CHEST_INVENTORY: {
                if (pX > 467 && current_screen_type != ScreenType.SCREEN_SHOP_INVENTORY) {
                    inventoryItemPopupAndAlchemy();
                } else if (pY >= 345) {
                    break;
                } else if (current_character_screen_window == WindowType.WINDOW_CHARACTER_STATS) {
                    // 2DEvent - CharacerScreenStats
                    characterUIStatsTabShowHint();
                } else if (current_character_screen_window == WindowType.WINDOW_CHARACTER_SKILLS) {
                    // 2DEvent - CharacerScreenSkills
                    characterUISkillsTabShowHint();
                } else if (current_character_screen_window == WindowType.WINDOW_CHARACTER_INVENTORY) {
                    // 2DEvent - CharacerScreenInventory
                    inventoryItemPopupAndAlchemy();
                }
                break;
            }
            case SCREEN_SPELL_BOOK: {
                if (Mm7Data.dword_507B00_spell_info_to_draw_in_popup != SpellId.SPELL_NONE)
                    drawSpellDescriptionPopup(Mm7Data.dword_507B00_spell_info_to_draw_in_popup);
                break;
            }
            case SCREEN_HOUSE: {
                if (pY < 345 && pX < 469)
                    showPopupShopItem();
                if (pX >= 469)
                    showPopupShopSkills();
                break;
            }
            case SCREEN_PARTY_CREATION: {
                String sHint = "";
                String pStr = "";
                for (GUIButton pButton : pGUIWindow_CurrentMenu.vButtons) {
                    if (pButton.uButtonType == ButtonType.BUTTON_TYPE_NORMAL && pButton.contains(pX, pY)) {
                        switch (pButton.msg) {
                            case UIMSG_0: // stats info
                                sHint = localization.attributeDescription(Attribute.of(pButton.msg_param % 7));
                                pStr = localization.attributeName(Attribute.of(pButton.msg_param % 7));
                                break;
                            case UIMSG_PlayerCreationClickPlus: // Plus button info
                                pStr = localization.str(LSTR_ADD);
                                sHint = localization.str(LSTR_ADDS_A_POINT_FROM_THE_HIGHLIGHTED_SKILL);
                                break;
                            case UIMSG_PlayerCreationClickMinus: // Minus button info
                                pStr = localization.str(LSTR_SUBTRACT);
                                sHint = localization.str(LSTR_SUBTRACTS_A_POINT_FROM_THE_HIGHLIGHTED);
                                break;
                            case UIMSG_PlayerCreationSelectActiveSkill: // Available skill button info
                                pStr = localization.skillName(
                                        pParty.pCharacters[Mm7Data.uPlayerCreationUI_SelectedCharacter]
                                                .getSkillIdxByOrder(pButton.msg_param + 4));
                                sHint = localization.skillDescription(
                                        pParty.pCharacters[Mm7Data.uPlayerCreationUI_SelectedCharacter]
                                                .getSkillIdxByOrder(pButton.msg_param + 4));
                                break;
                            case UIMSG_PlayerCreationSelectClass: // Available Class Info
                                sHint = localization.classDescription(CharacterClass.of(pButton.msg_param));
                                pStr = localization.expand(
                                        localization.className(CharacterClass.of(pButton.msg_param)));
                                break;
                            case UIMSG_PlayerCreationClickOK: // OK Info
                                sHint = localization.str(LSTR_CLICK_HERE_TO_ACCEPT_THIS_PARTY_AND);
                                pStr = localization.str(LSTR_OK_BUTTON);
                                break;
                            case UIMSG_PlayerCreationClickReset: // Clear info
                                sHint = localization.str(LSTR_CLEARS_ALL_PARTY_STATS_AND_SKILLS);
                                pStr = localization.str(LSTR_CLEAR_BUTTON);
                                break;
                            case UIMSG_PlayerCreation_SelectAttribute: // Character info
                                pStr = pParty.pCharacters[pButton.msg_param].name;
                                sHint = localization.classDescription(pParty.pCharacters[pButton.msg_param].classType);
                                break;
                            default:
                                break;
                        }
                        if (pButton.msg.value() > UIMessageType.UIMSG_44.value()
                                && pButton.msg.value()
                                <= UIMessageType.UIMSG_PlayerCreationRemoveDownSkill.value()) {
                            // Sellected skills info
                            pY = 0;
                            int order = pButton.msg.value() - UIMessageType.UIMSG_48.value();
                            if (pParty.pCharacters[pButton.msg_param].getSkillIdxByOrder(order) != Skill.SKILL_INVALID) {
                                sHint = characterUIGetSkillDescText(pButton.msg_param,
                                        pParty.pCharacters[pButton.msg_param].getSkillIdxByOrder(order));

                                pStr = localization.skillName(
                                        pParty.pCharacters[pButton.msg_param].getSkillIdxByOrder(order));
                            }
                        }
                    }
                }
                if (!sHint.isEmpty()) {
                    Recti popup_window = new Recti(128, 40, 384, 256);
                    popup_window = popup_window.withH(
                            assets.pFontSmallnum.calcTextHeight(sHint, popup_window.w(), 24)
                                    + 2 * assets.pFontLucida.getHeight() + 24);
                    popup_window = GUIWindow.drawMessageBox(popup_window, "");
                    popup_window = popup_window.withX(popup_window.x() + 12)
                            .withW(popup_window.w() - 24)
                            .withY(popup_window.y() + 12)
                            .withH(popup_window.h() - 12);

                    String str = Format.format("{::}{}\f00000\n", colorTable.PaleCanary.tag(), pStr);
                    GUIWindow.drawTitleText(assets.pFontCreate, 0, 0, colorTable.White, str, 3, popup_window);
                    GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(1, assets.pFontLucida.getHeight()),
                            colorTable.White, sHint, popup_window);
                }
                break;
            }
            default:
                break;
        }
    }

    private static final int[] Inventory_ItemPopupAndAlchemy_ringsX = {0x1EA, 0x21A, 0x248, 0x1EA, 0x21A, 0x248};
    private static final int[] Inventory_ItemPopupAndAlchemy_ringsY = {0x0CA, 0x0CA, 0x0CA, 0x0FA, 0x0FA, 0x0FA};

    //----- (00416196) --------------------------------------------------------
    public static void inventoryItemPopupAndAlchemy() {
        if (rightClickItemActionPerformed)
            return; // Forbid doing anything until the right click has been released.

        InventoryEntry entry = null;

        Vec2i mousePos = deps.mousePosition();
        int pX = mousePos.x();
        int pY = mousePos.y();

        Vec2i gridPos = mapToInventoryGrid(mousePos, new Vec2i(14, 17));

        if (pX <= 13 || pX >= 462) { // items on the player ragdoll
            final int glovex = 586;
            final int glovey = 88;

            final int amuletx = 493;
            final int amulety = 91;

            final int slotSize = 32;

            if (!UICharacter.ringscreenactive()) { // rings not displayed
                int item_pid = UICharacter.equipmentHitMap.query(new Vec2i(pX, pY), -1);
                entry = pParty.activeCharacter().inventory.entry(item_pid);
            } else { // rings displayed
                ItemSlot pos = ItemSlot.ITEM_SLOT_INVALID;

                if (deps.mousePosition().x() < 490 || deps.mousePosition().x() > 618)
                    return;

                if (deps.mousePosition().y() < 88 || deps.mousePosition().y() > 282)
                    return;

                if (deps.mousePosition().x() >= amuletx && deps.mousePosition().x() <= (amuletx + slotSize)
                        && deps.mousePosition().y() >= amulety
                        && deps.mousePosition().y() <= (amulety + 2 * slotSize)) {
                    pos = ItemSlot.ITEM_SLOT_AMULET;
                }

                if (deps.mousePosition().x() >= glovex && deps.mousePosition().x() <= (glovex + slotSize)
                        && deps.mousePosition().y() >= glovey
                        && deps.mousePosition().y() <= (glovey + 2 * slotSize)) {
                    pos = ItemSlot.ITEM_SLOT_GAUNTLETS;
                }

                for (int i = 0; i < 6; ++i) {
                    if (deps.mousePosition().x() >= Inventory_ItemPopupAndAlchemy_ringsX[i]
                            && deps.mousePosition().x() <= (Inventory_ItemPopupAndAlchemy_ringsX[i] + slotSize)
                            && deps.mousePosition().y() >= Inventory_ItemPopupAndAlchemy_ringsY[i]
                            && deps.mousePosition().y() <= (Inventory_ItemPopupAndAlchemy_ringsY[i] + slotSize)) {
                        pos = ringSlot(i);
                    }
                }

                if (pos != ItemSlot.ITEM_SLOT_INVALID)
                    entry = pParty.activeCharacter().inventory.entry(pos);
            }
        } else {
            entry = pParty.activeCharacter().inventory.entry(gridPos);
        }

        if (entry == null || !entry.isValid()) // no item
            return;

        // check character condition
        if (!pParty.activeCharacter().canAct()) {
            String hint_reference = localization.format(LSTR_S_IS_IN_NO_CONDITION_TO_S,
                    pParty.activeCharacter().name, localization.str(LSTR_IDENTIFY_ITEMS));

            Recti frameRect = new Recti(0, 40, 384, 180);
            if (pX <= 320) {
                frameRect = frameRect.withX(pX + 30);
            } else {
                frameRect = frameRect.withX(pX - 414);
            }
            GUIWindow.drawMessageBox(frameRect, hint_reference);
            return;
        }

        CombinedSkillValue alchemySkill = pParty.activeCharacter().getActualSkillValue(Skill.SKILL_ALCHEMY);

        if (pParty.pPickedItem.itemId == ItemId.ITEM_POTION_BOTTLE) {
            gameUIDrawItemInfo(entry.get());
            return;
        }

        if (isPotion(pParty.pPickedItem.itemId) && isPotion(entry.get().itemId)) { // potion mixing
            ItemId potionSrc1 = entry.get().itemId;
            ItemId potionSrc2 = pParty.pPickedItem.itemId;

            ItemId potionID;
            if (pParty.pPickedItem.itemId == ItemId.ITEM_POTION_CATALYST
                    || entry.get().itemId == ItemId.ITEM_POTION_CATALYST) {
                potionID = ItemId.ITEM_POTION_CATALYST;
            } else {
                potionID = pItemTable.potionCombination.get(potionSrc2).get(potionSrc1);
            }

            if (potionID == ItemId.ITEM_NULL) {
                // Combining same potions
                gameUIDrawItemInfo(entry.get());
                return;
            }

            int damage_level = 0;
            if (!isPotion(potionID)) {
                // In this case potionID represent damage level
                damage_level = potionID.value();
            } else {
                // potionID >= ITEM_POTION_CURE_WOUNDS && potionID <= ITEM_POTION_CURE_WEAKNESS does not require skill
                if (potionID.value() >= ItemId.ITEM_POTION_CURE_DISEASE.value()
                        && potionID.value() <= ItemId.ITEM_POTION_AWAKEN.value()
                        && alchemySkill.mastery() == Mastery.MASTERY_NONE) {
                    damage_level = 1;
                }
                if (potionID.value() >= ItemId.ITEM_POTION_HASTE.value()
                        && potionID.value() <= ItemId.ITEM_POTION_CURE_INSANITY.value()
                        && alchemySkill.mastery().value() <= Mastery.MASTERY_NOVICE.value()) {
                    damage_level = 2;
                }
                if (potionID.value() >= ItemId.ITEM_POTION_MIGHT_BOOST.value()
                        && potionID.value() <= ItemId.ITEM_POTION_BODY_RESISTANCE.value()
                        && alchemySkill.mastery().value() <= Mastery.MASTERY_EXPERT.value()) {
                    damage_level = 3;
                }
                if (potionID.value() >= ItemId.ITEM_POTION_STONE_TO_FLESH.value()
                        && alchemySkill.mastery().value() <= Mastery.MASTERY_MASTER.value())
                    damage_level = 4;
            }

            if (damage_level > 0) {
                pParty.activeCharacter().inventory.take(entry);

                if (damage_level == 1) {
                    pParty.activeCharacter().receiveDamage(EngineRandom.grng.random(11) + 10, DamageType.DAMAGE_FIRE);
                } else if (damage_level == 2) {
                    pParty.activeCharacter().receiveDamage(EngineRandom.grng.random(71) + 30, DamageType.DAMAGE_FIRE);
                    pParty.activeCharacter().itemsPotionDmgBreak(1); // break 1
                } else if (damage_level == 3) {
                    pParty.activeCharacter().receiveDamage(EngineRandom.grng.random(201) + 50, DamageType.DAMAGE_FIRE);
                    pParty.activeCharacter().itemsPotionDmgBreak(5); // break 5
                } else if (damage_level >= 4) {
                    pParty.activeCharacter().setCondition(Condition.CONDITION_ERADICATED, 0);
                    pParty.activeCharacter().itemsPotionDmgBreak(0); // break everything
                }

                pAudioPlayer.playUISound(SoundId.SOUND_fireBall);
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);

                Vec3f pos = pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel))
                        .plus(Vec3f.fromPolar(64, pParty._viewYaw, pParty._viewPitch));
                SpriteObject.dropItemAt(SpriteId.SPRITE_SPELL_FIRE_FIREBALL_IMPACT, pos, 0);
                if (pParty.activeCharacter().canAct())
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_POTION_EXPLODE);
                engine._statusBar.setEvent(LSTR_OOOPS);
                pParty.takeHoldingItem();
                rightClickItemActionPerformed = true;
                return;
            } else { // if ( damage_level == 0 )
                Item item = entry.get();
                if (item.itemId == ItemId.ITEM_POTION_CATALYST
                        && pParty.pPickedItem.itemId == ItemId.ITEM_POTION_CATALYST) {
                    // Both potions are catalyst: power is maximum of two
                    item.potionPower = Math.max(item.potionPower, pParty.pPickedItem.potionPower);
                } else if (item.itemId == ItemId.ITEM_POTION_CATALYST
                        || pParty.pPickedItem.itemId == ItemId.ITEM_POTION_CATALYST) {
                    // One of the potion is catalyst: power of potion is replaced by power of catalyst
                    if (item.itemId == ItemId.ITEM_POTION_CATALYST) {
                        item.itemId = pParty.pPickedItem.itemId;
                    } else {
                        item.potionPower = pParty.pPickedItem.potionPower;
                    }
                } else {
                    item.itemId = potionID;
                    item.potionPower = (pParty.pPickedItem.potionPower + item.potionPower) / 2;
                    // Can be zero even for valid potion combination when resulting potion is of lower grade than it's
                    // components. Example: "Cure Paralysis(white) + Cure Wounds(red) = Cure Wounds(red)"
                    if (pItemTable.potionNotes.get(potionSrc1).get(potionSrc2) != 0)
                        pParty.activeCharacter().giveAutonote(pItemTable.potionNotes.get(potionSrc1).get(potionSrc2));
                }
                if (pItemTable.items.get(item.itemId).identifyAndRepairDifficulty == 0)
                    item.flags = item.flags.with(ItemFlag.ITEM_IDENTIFIED);
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_POTION_SUCCESS);
                pParty.takeHoldingItem();
                rightClickItemActionPerformed = true;
                InventoryEntry bottle = pParty.activeCharacter().inventory.tryAdd(new Item(ItemId.ITEM_POTION_BOTTLE));
                if (bottle.isValid()) {
                    bottle.get().flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
                } else {
                    // Can't fit bottle in inventory - place it in hand
                    Item heldBottle = new Item(ItemId.ITEM_POTION_BOTTLE);
                    heldBottle.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
                    pParty.setHoldingItem(heldBottle);
                }
                return;
            }
        }

        if (pParty.pPickedItem.itemId == ItemId.ITEM_POTION_RECHARGE_ITEM) {
            Item item = entry.get();
            if (item.isWand()) { // can recharge only wands
                int maxChargesDecreasePercent = 70 - pParty.pPickedItem.potionPower;
                if (maxChargesDecreasePercent < 0)
                    maxChargesDecreasePercent = 0;

                float invMaxChargesDecrease = (float) ((100 - maxChargesDecreasePercent) * 0.01);
                int newCharges = (int) (item.maxCharges * invMaxChargesDecrease);

                // Disallow if wand will lose charges
                if (newCharges <= item.numCharges) {
                    engine._statusBar.setEvent(LSTR_WAND_ALREADY_CHARGED);
                    pAudioPlayer.playUISound(SoundId.SOUND_spellfail0201);
                } else {
                    item.maxCharges = item.numCharges = newCharges;
                    // Effect and sound was not present previously
                    item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_GREEN);
                    Mm7Data.ItemEnchantmentTimer = Duration.fromRealtimeSeconds(2);
                    pAudioPlayer.playSpellSound(SpellId.SPELL_WATER_RECHARGE_ITEM, false,
                            SoundPlaybackMode.SOUND_MODE_UI);
                }

                pParty.takeHoldingItem();
                rightClickItemActionPerformed = true;
                return;
            }
            gameUIDrawItemInfo(item);
            return;
        }

        if (pParty.pPickedItem.itemId == ItemId.ITEM_POTION_HARDEN_ITEM) {
            Item item = entry.get();
            if (item.isBroken() || isArtifact(item.itemId)) {
                // Sound error and stop right click item actions until button is released
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                rightClickItemActionPerformed = true;
                return;
            }
            if (item.isWeapon() || item.isPassiveEquipment() || item.isWand()) {
                item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_RED).with(ItemFlag.ITEM_HARDENED);

                // Sound was missing previously
                pAudioPlayer.playSpellSound(SpellId.SPELL_WATER_ENCHANT_ITEM, false, SoundPlaybackMode.SOUND_MODE_UI);

                Mm7Data.ItemEnchantmentTimer = Duration.fromRealtimeSeconds(2);
                pParty.takeHoldingItem();
                rightClickItemActionPerformed = true;
                return;
            }
            gameUIDrawItemInfo(item);
            return;
        }

        if (isEnchantingPotion(pParty.pPickedItem.itemId)) {
            Item item = entry.get();
            if (item.isBroken() || isArtifact(item.itemId) || item.isPassiveEquipment() || item.isWand()
                    || isAncientWeapon(item.itemId)) {
                // Sound error and stop right click item actions until button is released
                pAudioPlayer.playUISound(SoundId.SOUND_error);
                rightClickItemActionPerformed = true;
                return;
            }
            if (item.isWeapon()) {
                if (item.specialEnchantment != ItemEnchantment.ITEM_ENCHANTMENT_NULL
                        || item.standardEnchantment != null) {
                    // Sound error and stop right click item actions until button is released
                    pAudioPlayer.playUISound(SoundId.SOUND_error);
                    rightClickItemActionPerformed = true;
                    return;
                }

                Duration effectTime = Duration.fromMinutes(30 * pParty.pPickedItem.potionPower);
                item.updateTempBonus(pParty.getPlayingTime());
                item.specialEnchantment = potionEnchantment(pParty.pPickedItem.itemId);
                item.enchantmentExpirationTime = pParty.getPlayingTime().plus(effectTime);
                // Sound was missing previously
                item.flags = item.flags.with(ItemFlag.ITEM_TEMP_BONUS).with(ItemFlag.ITEM_AURA_EFFECT_RED);
                pAudioPlayer.playSpellSound(SpellId.SPELL_WATER_ENCHANT_ITEM, false, SoundPlaybackMode.SOUND_MODE_UI);

                Mm7Data.ItemEnchantmentTimer = Duration.fromRealtimeSeconds(2);
                pParty.takeHoldingItem();
                rightClickItemActionPerformed = true;
                return;
            }
            gameUIDrawItemInfo(item);
            return;
        }

        if (isReagent(pParty.pPickedItem.itemId) && entry.get().itemId == ItemId.ITEM_POTION_BOTTLE) {
            Item item = entry.get();
            item.potionPower = alchemySkill.level() + pParty.pPickedItem.getReagentPower();
            switch (pParty.pPickedItem.itemId) {
                case ITEM_REAGENT_WIDOWSWEEP_BERRIES:
                case ITEM_REAGENT_CRUSHED_ROSE_PETALS:
                case ITEM_REAGENT_VIAL_OF_TROLL_BLOOD:
                case ITEM_REAGENT_RUBY:
                case ITEM_REAGENT_DRAGONS_EYE:
                    item.itemId = ItemId.ITEM_POTION_CURE_WOUNDS;
                    break;

                case ITEM_REAGENT_PHIRNA_ROOT:
                case ITEM_REAGENT_METEORITE_FRAGMENT:
                case ITEM_REAGENT_HARPY_FEATHER:
                case ITEM_REAGENT_MOONSTONE:
                case ITEM_REAGENT_ELVISH_TOADSTOOL:
                    item.itemId = ItemId.ITEM_POTION_MAGIC;
                    break;

                case ITEM_REAGENT_POPPYSNAPS:
                case ITEM_REAGENT_FAE_DUST:
                case ITEM_REAGENT_SULFUR:
                case ITEM_REAGENT_GARNET:
                case ITEM_REAGENT_VIAL_OF_DEVIL_ICHOR:
                    item.itemId = ItemId.ITEM_POTION_CURE_WEAKNESS;
                    break;

                case ITEM_REAGENT_MUSHROOM:
                case ITEM_REAGENT_OBSIDIAN:
                case ITEM_REAGENT_VIAL_OF_OOZE_ENDOPLASM:
                case ITEM_REAGENT_MERCURY:
                case ITEM_REAGENT_PHILOSOPHERS_STONE:
                    item.itemId = ItemId.ITEM_POTION_CATALYST;
                    break;
                default:
                    break;
            }

            pParty.activeCharacter().playReaction(SpeechId.SPEECH_POTION_SUCCESS);
            pParty.takeHoldingItem();
            rightClickItemActionPerformed = true;
            return;
        }

        gameUIDrawItemInfo(entry.get());
    }

    //----- (0045828B) --------------------------------------------------------
    public static Color getSpellColor(SpellId spellId) {
        if (spellId == SpellId.SPELL_NONE)
            return colorTable.White;

        switch (magicSchoolForSpell(spellId)) {
            case MAGIC_SCHOOL_FIRE:
                return colorTable.DarkOrange;
            case MAGIC_SCHOOL_AIR:
                return colorTable.Anakiwa;
            case MAGIC_SCHOOL_WATER:
                return colorTable.AzureRadiance;
            case MAGIC_SCHOOL_EARTH:
                return colorTable.Gray;
            case MAGIC_SCHOOL_SPIRIT:
                return colorTable.Mercury;
            case MAGIC_SCHOOL_MIND:
                return colorTable.PurplePink;
            case MAGIC_SCHOOL_BODY:
                return colorTable.FlushOrange;
            case MAGIC_SCHOOL_LIGHT:
                return colorTable.PaleCanary;
            case MAGIC_SCHOOL_DARK:
                return colorTable.MoonRaker;
            default:
                assert false;
                return colorTable.White;
        }
    }

    //----- (004B46F8) --------------------------------------------------------
    public static long getExperienceRequiredForLevel(int level) {
        int effectiveLevel = 0;
        for (int i = 0; i < level; ++i)
            effectiveLevel += i + 1;
        return 1000L * effectiveLevel;
    }
}
