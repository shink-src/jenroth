package org.jenroth.gui.ui;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jenroth.core.time.CivilTime;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Localization;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.AtlasLayout;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVMapOutline;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.VisPidAndDepth;
import org.jenroth.engine.graphics.renderer.HudLayout;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.utility.math.TrigTableLookup;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.MapEnumFunctions.isHirelingsBlockedOnMap;
import static org.jenroth.engine.Mm7Data.*;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.evt.Processor.getEventHintString;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;
import static org.jenroth.gui.GUIWindow.current_character_screen_window;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.game_ui_right_panel_frame;
import static org.jenroth.gui.GUIWindow.lWindowList;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentMenu;
import static org.jenroth.gui.GUIWindow.pPrimaryWindow;
import static org.jenroth.gui.GUIWindow.ui_character_condition_light_color;
import static org.jenroth.gui.GUIWindow.ui_character_condition_moderate_color;
import static org.jenroth.gui.GUIWindow.ui_character_condition_normal_color;
import static org.jenroth.gui.GUIWindow.ui_character_condition_severe_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_actor_corpse_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_actor_friendly_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_actor_hostile_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_decoration_color_1;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_outline_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_projectile_color;
import static org.jenroth.gui.GUIWindow.ui_game_minimap_treasure_color;
import static org.jenroth.gui.GUIWindow.window_SpeakInHouse;
import static org.jenroth.gui.ui.GUIWindowSpellbook.spellbookSelectedSpell;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmWarning;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

public final class UIGame {
    private UIGame() {
    }

    public static final int[] pHealthBarPos = {23, 138, 251, 366}; // was 22, 137
    public static final int[] pManaBarPos = {102, 217, 331, 447};
    public static final int pHealthManaBarYPos = 402;

    public static final int[] pHiredNPCsIconsOffsetsX = {489, 559};
    public static final int[] pHiredNPCsIconsOffsetsY = {152, 152};

    public static final Vec2i[] pPartySpellbuffsUI_XYs = {
        new Vec2i(477, 247),
        new Vec2i(497, 247),
        new Vec2i(522, 247),
        new Vec2i(542, 247),
        new Vec2i(564, 247),
        new Vec2i(581, 247),
        new Vec2i(614, 247),
        new Vec2i(477, 279),
        new Vec2i(497, 279),
        new Vec2i(522, 279),
        new Vec2i(542, 279),
        new Vec2i(564, 279),
        new Vec2i(589, 279),
        new Vec2i(612, 279)
    };

    public static final int[] pPartySpellbuffsUI_smthns = {14, 1, 10, 4, 7, 2, 9, 3, 6, 15, 8, 3, 12, 0};

    public static final PartyBuff[] spellBuffsAtRightPanel = {
        PartyBuff.PARTY_BUFF_FEATHER_FALL, PartyBuff.PARTY_BUFF_RESIST_FIRE, PartyBuff.PARTY_BUFF_RESIST_AIR,
        PartyBuff.PARTY_BUFF_RESIST_WATER, PartyBuff.PARTY_BUFF_RESIST_MIND, PartyBuff.PARTY_BUFF_RESIST_EARTH,
        PartyBuff.PARTY_BUFF_RESIST_BODY, PartyBuff.PARTY_BUFF_HEROISM, PartyBuff.PARTY_BUFF_HASTE,
        PartyBuff.PARTY_BUFF_SHIELD, PartyBuff.PARTY_BUFF_STONE_SKIN, PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC,
        PartyBuff.PARTY_BUFF_IMMOLATION, PartyBuff.PARTY_BUFF_DAY_OF_GODS
    };

    public static final int[] BtnTurnCoord = {0xA4, 0x5D, 0x16, 0xB, 0x5, 0xD, 0x7, 0x3B};

    public static GraphicsImage game_ui_statusbar;
    public static GraphicsImage game_ui_rightframe;
    public static GraphicsImage game_ui_topframe;
    public static GraphicsImage game_ui_leftframe;
    public static GraphicsImage game_ui_bottomframe;

    public static GraphicsImage game_ui_monster_hp_green;
    public static GraphicsImage game_ui_monster_hp_yellow;
    public static GraphicsImage game_ui_monster_hp_red;
    public static GraphicsImage game_ui_monster_hp_background;
    public static GraphicsImage game_ui_monster_hp_border_left;
    public static GraphicsImage game_ui_monster_hp_border_right;

    public static GraphicsImage game_ui_minimap_frame; // 5079D8
    public static GraphicsImage game_ui_minimap_compass; // 5079B4
    public static final GraphicsImage[] game_ui_minimap_dirs = new GraphicsImage[8];

    public static GraphicsImage game_ui_menu_quit;
    public static GraphicsImage game_ui_menu_resume;
    public static GraphicsImage game_ui_menu_controls;
    public static GraphicsImage game_ui_menu_save;
    public static GraphicsImage game_ui_menu_load;
    public static GraphicsImage game_ui_menu_new;
    public static GraphicsImage game_ui_menu_options;

    public static GraphicsImage game_ui_tome_storyline;
    public static GraphicsImage game_ui_tome_calendar;
    public static GraphicsImage game_ui_tome_maps;
    public static GraphicsImage game_ui_tome_autonotes;
    public static GraphicsImage game_ui_tome_quests;

    public static GraphicsImage game_ui_btn_rest;
    public static GraphicsImage game_ui_btn_cast;
    public static GraphicsImage game_ui_btn_zoomin;
    public static GraphicsImage game_ui_btn_zoomout;
    public static GraphicsImage game_ui_btn_quickref;
    public static GraphicsImage game_ui_btn_settings;

    public static GraphicsImage game_ui_menu_options_video_background;
    public static GraphicsImage game_ui_menu_options_video_bloodsplats;
    public static GraphicsImage game_ui_menu_options_video_coloredlights;
    public static GraphicsImage game_ui_menu_options_video_tinting;
    public static final GraphicsImage[] game_ui_menu_options_video_gamma_positions = new GraphicsImage[10];
    public static final GraphicsImage[] game_ui_options_controls = new GraphicsImage[5];

    public static GraphicsImage game_ui_evtnpc; // 50795C

    public static final GraphicsImage[][] game_ui_player_faces = new GraphicsImage[4][56];
    public static GraphicsImage game_ui_player_face_eradicated;
    public static GraphicsImage game_ui_player_face_dead;

    public static GraphicsImage game_ui_player_selection_frame; // 50C98C
    public static GraphicsImage game_ui_player_alert_yellow; // 5079C8
    public static GraphicsImage game_ui_player_alert_red; // 5079CC
    public static GraphicsImage game_ui_player_alert_green; // 5079D0

    public static GraphicsImage game_ui_bar_red;
    public static GraphicsImage game_ui_bar_yellow;
    public static GraphicsImage game_ui_bar_green;
    public static GraphicsImage game_ui_bar_blue;

    public static GraphicsImage game_ui_playerbuff_pain_reflection;
    public static GraphicsImage game_ui_playerbuff_hammerhands;
    public static GraphicsImage game_ui_playerbuff_preservation;
    public static GraphicsImage game_ui_playerbuff_bless;

    public static int game_ui_wizardEye = -1;
    public static int game_ui_torchLight = -1;

    public static boolean bFlashHistoryBook;
    public static boolean bFlashAutonotesBook;
    public static boolean bFlashQuestBook;

    public static final OptionsMenuSkin options_menu_skin = new OptionsMenuSkin(); // 507C60

    public static InputAction currently_selected_action_for_binding = InputAction.INPUT_ACTION_INVALID; // 506E68
    public static Set<InputAction> key_map_conflicted = EnumSet.noneOf(InputAction.class); // 506E6C
    public static Map<InputAction, PlatformKey> curr_key_map = new EnumMap<>(InputAction.class);

    public static GraphicsImage gamma_preview_image; // 506E40

    private static boolean bookFlashState = false;
    private static Time bookFlashTimer = new Time();

    private static GraphicsImage GameUI_DrawMinimap_minimaptemp;

    //----- (00491CB5) --------------------------------------------------------
    public static void gameUILoadPlayerPortraitsAndVoices() {
        for (int i = 0; i < 4; ++i) {
            for (int j = 0; j < 56; ++j) {
                game_ui_player_faces[i][j] = assets.getIcon(
                        Format.format("{}{:02}", pPlayerPortraitsNames[pParty.pCharacters[i].uCurrentFace], j + 1));
            }
        }

        game_ui_player_face_eradicated = assets.getIcon("ERADCATE");
        game_ui_player_face_dead = assets.getIcon("DEAD");
    }

    //----- (00491DE7) --------------------------------------------------------
    public static void gameUIReloadPlayerPortraits(int player_id, int face_id) { // the transition from the zombies to the normal state
        for (int i = 0; i <= 55; ++i) {
            String filename = Format.format("{}{:02}", pPlayerPortraitsNames[face_id], i + 1);
            game_ui_player_faces[player_id][i] = assets.getIcon(filename);
        }
    }

    public static void gameUIOnPlayerPortraitLeftClick(int uPlayerID) {
        OeCharacter player = pParty.pCharacters[uPlayerID];
        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) {
            Optional<Vec2i> pos = player.inventory.findSpace(pParty.pPickedItem);
            if (pos.isPresent()) {
                player.inventory.add(pos.get(), pParty.takeHoldingItem());
                return;
            }

            engine._statusBar.setEvent(LSTR_PACK_IS_FULL);
            if (player.canAct()) {
                player.playReaction(SpeechId.SPEECH_NO_ROOM);
            } else {
                pAudioPlayer.playUISound(SoundId.SOUND_error);
            }
        }

        if (current_screen_type == ScreenType.SCREEN_GAME) {
            if (pParty.hasActiveCharacter()) {
                if (pParty.activeCharacterIndex() != uPlayerID) {
                    if (player.timeToRecovery.isNonZero() || !player.canAct())
                        return;

                    pParty.setActiveCharacterIndex(uPlayerID);
                    return;
                }
                pGUIWindow_CurrentMenu = GUIWindow.replace(pGUIWindow_CurrentMenu,
                        new GUIWindowCharacterRecord(ScreenType.SCREEN_CHARACTERS));
                return;
            }
            return;
        }

        if (current_screen_type == ScreenType.SCREEN_SPELL_BOOK)
            return;

        if (current_screen_type == ScreenType.SCREEN_CHEST) {
            if (pParty.activeCharacterIndex() == uPlayerID) {
                current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
                current_screen_type = ScreenType.SCREEN_CHEST_INVENTORY;
                return;
            }
            if (player.timeToRecovery.isNonZero())
                return;
            pParty.setActiveCharacterIndex(uPlayerID);
            return;
        }
        if (current_screen_type != ScreenType.SCREEN_HOUSE) {
            if (current_screen_type == ScreenType.SCREEN_SHOP_INVENTORY ||
                    current_screen_type == ScreenType.SCREEN_CHEST_INVENTORY) {
                pParty.setActiveCharacterIndex(uPlayerID);
                return;
            }
            if (current_screen_type != ScreenType.SCREEN_CHEST_INVENTORY) {
                pParty.setActiveCharacterIndex(uPlayerID);
                return;
            }
            if (pParty.activeCharacterIndex() == uPlayerID) {
                current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
                current_screen_type = ScreenType.SCREEN_CHEST_INVENTORY;
                pParty.setActiveCharacterIndex(uPlayerID);
                return;
            }
            if (player.timeToRecovery.isNonZero())
                return;
            pParty.setActiveCharacterIndex(uPlayerID);
            return;
        }
        if (window_SpeakInHouse.keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS)
            return;

        if (pParty.activeCharacterIndex() != uPlayerID) {
            pParty.setActiveCharacterIndex(uPlayerID);
            return;
        }

        DialogueId dialogue = GuiDeps.deps.currentDialogue(window_SpeakInHouse);
        if (dialogue == DialogueId.DIALOGUE_SHOP_BUY_STANDARD || dialogue == DialogueId.DIALOGUE_SHOP_BUY_SPECIAL) {
            current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
            pGUIWindow_CurrentMenu = GUIWindow.replace(pGUIWindow_CurrentMenu,
                    new GUIWindowCharacterRecord(ScreenType.SCREEN_SHOP_INVENTORY));
        }
    }

    public static String gameUIGetMinimapHintText() {
        String result = "";
        Vec2i mousePos = GuiDeps.deps.mousePosition();
        int rightShift = render.hudLayout().rightShiftX();
        Vec2i coord = minimapToWorld(new Vec2i(mousePos.x() - rightShift, mousePos.y()),
                viewparams.uMinimapZoom, pParty.pos);
        int global_coord_X = coord.x();
        int global_coord_Y = coord.y();
        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_OUTDOOR || pOutdoor.pBModels.isEmpty()) {
            if (engine._currentLoadedMapId == MapId.MAP_INVALID) {
                result = "No Maze Info for this maze on file!";
            } else {
                result = pMapTable.pInfos.get(engine._currentLoadedMapId).name;
            }
        } else {
            for (BSPModel model : pOutdoor.pBModels) {
                int v7 = new Vec2i((int) model.boundingCenter.x() - global_coord_X,
                        (int) model.boundingCenter.y() - global_coord_Y).length();
                if (v7 < 2 * model.boundingRadius) {
                    for (int faceId : model.faces) {
                        BLVFace face = pOutdoor.faces.get(faceId);
                        if (face.eventId != 0) {
                            if (!face.attributes.has(FaceAttribute.FACE_EVENT_IS_HINT)) {
                                String hintString = getEventHintString(face.eventId);
                                if (!hintString.isEmpty())
                                    result = hintString;
                            }
                        }
                    }
                    if (!result.isEmpty())
                        return result;
                }
            }
            if (engine._currentLoadedMapId == MapId.MAP_INVALID) {
                result = "No Maze Info for this maze on file!";
            } else {
                result = pMapTable.pInfos.get(engine._currentLoadedMapId).name;
            }
            return result;
        }
        return result;
    }

    /**
     * @param mousePos                      Screen position over the minimap.
     * @param zoom                          Minimap zoom.
     * @param partyPos                      World position that the minimap is centered on.
     * @return                              World position under the mouse.
     */
    static Vec2i minimapToWorld(Vec2i mousePos, int zoom, Vec3f partyPos) {
        double v3 = 1.0 / (float) (zoom * 0.000015258789);
        int global_coord_X = (int) (long) ((double) (mousePos.x() - 557) * v3 + (double) partyPos.x());
        int global_coord_Y = (int) (long) ((double) partyPos.y() - (double) (mousePos.y() - 74) * v3);
        return new Vec2i(global_coord_X, global_coord_Y);
    }

    //----- (0041AD6E) --------------------------------------------------------
    public static void gameUIDrawRightPanelItems() {
        if (bookFlashTimer.compareTo(pParty.getPlayingTime()) > 0)
            bookFlashTimer = new Time();

        if (pParty.getPlayingTime().minus(bookFlashTimer).compareTo(Duration.fromTicks(128)) > 0) {
            bookFlashTimer = pParty.getPlayingTime();
            bookFlashState = !bookFlashState;
        }

        int rx = render.hudLayout().rightShiftX();
        if (bookFlashState && current_screen_type != ScreenType.SCREEN_REST) {
            if (bFlashQuestBook)
                render.drawQuad2D(game_ui_tome_quests, new Vec2i(493 + rx, 355));
            if (bFlashAutonotesBook)
                render.drawQuad2D(game_ui_tome_autonotes, new Vec2i(527 + rx, 353));
            if (bFlashHistoryBook)
                render.drawQuad2D(game_ui_tome_storyline, new Vec2i(600 + rx, 361));
        }

        if (current_screen_type == ScreenType.SCREEN_BOOKS) {
            if (pGUIWindow_CurrentMenu.eWindowType == WindowType.WINDOW_QUEST_BOOK)
                render.drawQuad2D(game_ui_tome_quests, new Vec2i(493 + rx, 355));
            if (pGUIWindow_CurrentMenu.eWindowType == WindowType.WINDOW_AUTONOTES_BOOK)
                render.drawQuad2D(game_ui_tome_autonotes, new Vec2i(527 + rx, 353));
            if (pGUIWindow_CurrentMenu.eWindowType == WindowType.WINDOW_JOURNAL_BOOK)
                render.drawQuad2D(game_ui_tome_storyline, new Vec2i(600 + rx, 361));
            if (pGUIWindow_CurrentMenu.eWindowType == WindowType.WINDOW_MAPS_BOOK)
                render.drawQuad2D(game_ui_tome_maps, new Vec2i(546 + rx, 353));
            if (pGUIWindow_CurrentMenu.eWindowType == WindowType.WINDOW_CALENDAR_BOOK)
                render.drawQuad2D(game_ui_tome_calendar, new Vec2i(570 + rx, 353));
        }
    }

    public static boolean shouldAlterRightPanel() {
        return current_screen_type == ScreenType.SCREEN_NPC_DIALOGUE ||
                current_screen_type == ScreenType.SCREEN_CHARACTERS ||
                current_screen_type == ScreenType.SCREEN_HOUSE ||
                current_screen_type == ScreenType.SCREEN_SHOP_INVENTORY ||
                current_screen_type == ScreenType.SCREEN_CHANGE_LOCATION ||
                current_screen_type == ScreenType.SCREEN_INPUT_BLV ||
                current_screen_type == ScreenType.SCREEN_CASTING;
    }

    static String toCompactString(int value) {
        String result = value < 1000000 ? Format.format("{}", value) : Format.format("{:.4g}M", value * 1e-6);
        assert result.length() <= 6;
        return result;
    }

    //----- (0041AEBB) --------------------------------------------------------
    public static void gameUIDrawFoodAndGold() {
        if (uGameState != GameState.GAME_STATE_FINAL_WINDOW) {
            int text_y = shouldAlterRightPanel() ? 381 : 322;
            HudLayout hud = render.hudLayout();
            Recti alignRect = new Recti(hud.rightShiftX(), 0, 640, 480);

            GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(0, text_y), uGameUIFontMain,
                    Format.format("\r087{}", toCompactString(pParty.getFood())), alignRect, 0,
                    uGameUIFontShadow);
            GUIWindow.drawText(assets.pFontSmallnum, new Vec2i(0, text_y), uGameUIFontMain,
                    Format.format("\r028{}", toCompactString(pParty.getGold())), alignRect, 0,
                    uGameUIFontShadow);
            // Render all queued text now, so that it isn't drawn over things it shouldn't, like the item in hand.
            render.endTextNew();
        }
    }

    //----- (00495430) --------------------------------------------------------
    public static String getReputationString(int reputation) {
        if (reputation >= 25) {
            return localization.str(LSTR_REPUTATION_HATED);
        } else if (reputation >= 6) {
            return localization.str(LSTR_REPUTATION_UNFRIENDLY);
        } else if (reputation >= -5) {
            return localization.str(LSTR_REPUTATION_NEUTRAL);
        } else if (reputation >= -24) {
            return localization.str(LSTR_REPUTATION_FRIENDLY);
        } else {
            return localization.str(LSTR_REPUTATION_LIKED);
        }
    }

    //----- (0041B0C9) --------------------------------------------------------
    public static void gameUIDrawLifeManaBars() {
        int bx = render.hudLayout().bottomShiftX();
        for (int i = 0; i < pParty.pCharacters.length; ++i) {
            if (pParty.pCharacters[i].health > 0) {
                int v17 = 0;
                if (i == 2 || i == 3) v17 = 2;
                double hpFillRatio =
                        (double) pParty.pCharacters[i].health / (double) pParty.pCharacters[i].getMaxHealth();

                GraphicsImage pTextureHealth = game_ui_bar_green;
                if (hpFillRatio > 0.5) {
                    if (hpFillRatio > 1.0)
                        hpFillRatio = 1.0;
                } else if (hpFillRatio > 0.25) {
                    pTextureHealth = game_ui_bar_yellow;
                } else if (hpFillRatio > 0.0) {
                    pTextureHealth = game_ui_bar_red;
                }
                if (hpFillRatio > 0.0) {
                    int height = (int) (pTextureHealth.height() * hpFillRatio);
                    int barX = v17 + pHealthBarPos[i] + bx;
                    render.setUIClipRect(new Recti(
                            barX,
                            pTextureHealth.height() - height + pHealthManaBarYPos,
                            pTextureHealth.width(),
                            height));
                    render.drawQuad2D(pTextureHealth, new Vec2i(barX, pHealthManaBarYPos));
                    render.resetUIClipRect();
                }
            }
            if (pParty.pCharacters[i].mana > 0) {
                double mpFillRatio =
                        (double) pParty.pCharacters[i].mana / (double) pParty.pCharacters[i].getMaxMana();
                if (mpFillRatio > 1.0)
                    mpFillRatio = 1.0;
                int v17 = 0;
                if (i == 2) v17 = 1;
                int height = (int) (mpFillRatio * game_ui_bar_blue.height());
                int barX = v17 + pManaBarPos[i] + bx;
                render.setUIClipRect(new Recti(
                        barX,
                        game_ui_bar_blue.height() - height + pHealthManaBarYPos,
                        game_ui_bar_blue.width(), height));
                render.drawQuad2D(game_ui_bar_blue, new Vec2i(barX, pHealthManaBarYPos));
                render.resetUIClipRect();
            }
        }
    }

    //----- (0041B3B6) --------------------------------------------------------
    public static void gameUIDrawRightPanel() {
        render.drawQuad2D(game_ui_right_panel_frame, new Vec2i(render.hudLayout().panelRightX(), 0));
    }

    //----- (0041B3E2) --------------------------------------------------------
    public static void gameUIDrawRightPanelFrames() {
        HudLayout hud = render.hudLayout();
        if (!hud.widescreen()) {
            render.drawQuad2D(game_ui_topframe, new Vec2i(0, 0));
            render.drawQuad2D(game_ui_leftframe, new Vec2i(0, 8));
            render.drawQuad2D(game_ui_rightframe, new Vec2i(468, 0));
            render.drawQuad2D(game_ui_bottomframe, new Vec2i(0, 352));
        } else if (!hud.floating()) {
            // 1A: Anchored HUD with stretched/tiled top rail and leather bottom wings.
            int panelX = hud.panelRightX();
            int bottomX = hud.bottomShiftX();
            render.setUIClipRect(new Recti(0, 0, panelX, 8));
            int topW = Math.max(1, game_ui_topframe.width());
            for (int x = 0; x < panelX; x += topW)
                render.drawQuad2D(game_ui_topframe, new Vec2i(x, 0));
            render.resetUIClipRect();

            render.drawQuad2D(game_ui_leftframe, new Vec2i(0, 8));
            render.drawQuad2D(game_ui_rightframe, new Vec2i(panelX, 0));

            if (bottomX > 0)
                drawTiledLeatherWing(0, 352, bottomX, 128);
            int rightWingX = bottomX + 468;
            if (panelX > rightWingX)
                drawTiledLeatherWing(rightWingX, 352, panelX - rightWingX, 128);

            render.drawQuad2D(game_ui_bottomframe, new Vec2i(bottomX, 352));
        } else {
            // 1B: Floating HUD over full edge-to-edge 3D viewport with translucent backing docks.
            int panelX = hud.panelRightX();
            int bottomX = hud.bottomShiftX();
            int screenW = render.getRenderDimensions().w();
            Color rightBg = new Color(10, 12, 16, 155);
            Color bottomBg = new Color(10, 12, 16, 145);
            Color border = new Color(166, 134, 82, 195);

            render.fillRect(new Recti(panelX - 2, 0, screenW - panelX + 2, 480), rightBg);
            render.fillRect(new Recti(panelX - 2, 0, 2, 480), border);

            render.fillRect(new Recti(bottomX + 4, 376, 460, 100), bottomBg);
            render.fillRect(new Recti(bottomX + 4, 376, 460, 1), border);
            render.fillRect(new Recti(bottomX + 4, 475, 460, 1), border);
            render.fillRect(new Recti(bottomX + 4, 376, 1, 100), border);
            render.fillRect(new Recti(bottomX + 463, 376, 1, 100), border);

            Color panelTint = new Color(255, 255, 255, 215);
            if (game_ui_rightframe != null)
                render.drawQuad2D(game_ui_rightframe, new Vec2i(panelX, 0), panelTint);
            if (game_ui_bottomframe != null) {
                render.setUIClipRect(new Recti(bottomX, 376, 468, 104));
                render.drawQuad2D(game_ui_bottomframe, new Vec2i(bottomX, 352), panelTint);
                render.resetUIClipRect();
            }
        }
        gameUIDrawRightPanelItems();
    }

    private static void drawTiledLeatherWing(int x, int y, int w, int h) {
        GraphicsImage leather = GUIWindow.ui_leather_mm7 != null ? GUIWindow.ui_leather_mm7 : GUIWindow.ui_leather_mm6;
        if (leather != null) {
            render.setUIClipRect(new Recti(x, y, w, h));
            int tw = Math.max(1, leather.width());
            int th = Math.max(1, leather.height());
            for (int ty = y; ty < y + h; ty += th) {
                for (int tx = x; tx < x + w; tx += tw)
                    render.drawQuad2D(leather, new Vec2i(tx, ty));
            }
            render.resetUIClipRect();
        } else {
            render.fillRect(new Recti(x, y, w, h), new Color(34, 24, 18, 255));
        }
        if (game_ui_topframe != null) {
            render.setUIClipRect(new Recti(x, y, w, 8));
            int topW = Math.max(1, game_ui_topframe.width());
            for (int tx = x; tx < x + w; tx += topW)
                render.drawQuad2D(game_ui_topframe, new Vec2i(tx, y));
            render.resetUIClipRect();
        }
    }

    public static void gameUIWritePointedObjectStatusString() {
        Vec2i mousePos = GuiDeps.deps.mousePosition();
        int pX = mousePos.x();
        int pY = mousePos.y();
        Sizei renDims = render.getUiDimensions();
        HudLayout hud = render.hudLayout();
        if (pX < 0 || pX > renDims.w() - 1 || pY < 0 || pY > renDims.h() - 1)
            return;

        if (current_screen_type == ScreenType.SCREEN_GAME) {
            boolean inGameArea;
            if (hud.floating()) {
                boolean overRightDock = pX >= hud.panelRightX() - 2;
                boolean overBottomDock = pY >= 376 && pX >= hud.bottomShiftX() + 4 && pX < hud.bottomShiftX() + 464;
                inGameArea = !overRightDock && !overBottomDock;
            } else if (hud.widescreen()) {
                inGameArea = pViewport.contains(new Vec2i(pX, pY));
            } else {
                inGameArea = pX <= (renDims.w() - 1) * 0.73125 && pY <= (renDims.h() - 1) * 0.73125;
            }
            if (inGameArea) {
                if (!pViewport.contains(new Vec2i(pX, pY))) {
                    if (uLastPointedObjectID.isValid())
                        engine._statusBar.clearPermanent();
                    uLastPointedObjectID = new Pid();
                    return;
                }

                VisPidAndDepth pickedObject = GuiDeps.deps.pickMouseForInfo();
                int pickedObjectID = pickedObject.pid().id();
                if (pickedObject.pid().type() == ObjectType.OBJECT_Sprite) {
                    SpriteObject sprite = pSpriteObjects.get(pickedObjectID);
                    if (pObjectTable.pObjects.get(sprite.uObjectDescID).uFlags.has(ObjectDescFlag.OBJECT_DESC_UNPICKABLE)) {
                        engine._statusBar.clearPermanent();
                        uLastPointedObjectID = new Pid();
                        return;
                    }
                    if (pickedObject.depth() >= engine.config.gameplay.MouseInteractionDepth.value() ||
                            pParty.pPickedItem.itemId != ItemId.ITEM_NULL) {
                        engine._statusBar.setPermanent(sprite.containing_item.getDisplayName());
                    } else {
                        engine._statusBar.setPermanent(LSTR_GET_S, sprite.containing_item.getDisplayName());
                    } // intentional fallthrough
                } else if (pickedObject.pid().type() == ObjectType.OBJECT_Decoration) {
                    LevelDecoration decoration = pLevelDecorations.get(pickedObjectID);
                    if (decoration.uEventID == 0) {
                        String pText;
                        if (decoration.isInteractive()) {
                            // 380 is the MM7 dispatch base, see EVENT_ChangeEvent.
                            int decorVar = engine._persistentVariables.decorVars[decoration.eventVarId] & 0xFF;
                            pText = pNPCTopics[decorVar + 380].pTopic;
                        } else {
                            pText = pDecorationTable.decoration(decoration.uDecorationDescID).hint;
                        }
                        engine._statusBar.setPermanent(pText);
                    } else {
                        String hintString = getEventHintString(decoration.uEventID);
                        if (!hintString.isEmpty())
                            engine._statusBar.setPermanent(hintString);
                    } // intentional fallthrough
                } else if (pickedObject.pid().type() == ObjectType.OBJECT_Face) {
                    if (pickedObject.depth() < engine.config.gameplay.MouseInteractionDepth.value()) {
                        String newString = "";
                        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_INDOOR) {
                            BLVFace face = pOutdoor.faces.get(pickedObject.pid().id());
                            short triggeredId = (short) face.eventId;
                            if (triggeredId != 0)
                                newString = getEventHintString(face.eventId);
                        } else {
                            BLVFace pFace = pIndoor.faces.get(pickedObjectID);
                            if (pFace.attributes.hasAny(FaceAttribute.FACE_INDICATE)) {
                                int eventId = pFace.eventId & 0xFFFF;
                                if (eventId != 0)
                                    newString = getEventHintString(eventId);
                            }
                        }
                        if (!newString.isEmpty()) {
                            engine._statusBar.setPermanent(newString);
                            uLastPointedObjectID = pickedObject.pid();
                            return;
                        }
                    }
                    engine._statusBar.clearPermanent();
                    uLastPointedObjectID = new Pid();
                    return;
                } else if (pickedObject.pid().type() == ObjectType.OBJECT_Actor) {
                    engine._statusBar.setPermanent(pActors.get(pickedObjectID).getDisplayName());
                }
                if (!pickedObject.pid().isValid() && uLastPointedObjectID.isValid())
                    engine._statusBar.clearPermanent();
                uLastPointedObjectID = pickedObject.pid();
                return;
            }
        } else if (current_screen_type == ScreenType.SCREEN_CHEST) {
            if (pX <= (renDims.w() - 1) * 0.73125 &&
                    pY <= (renDims.h() - 1) * 0.73125) { // if in chest area
                if (Chest.chestUIWritePointedObjectStatusString()) {
                    return;
                } else if (uLastPointedObjectID.isValid()) { // not found so reset
                    engine._statusBar.clearPermanent();
                }
                uLastPointedObjectID = new Pid();
                return;
            }
        } else {
            if (current_screen_type == ScreenType.SCREEN_CHARACTERS) {
                if (current_character_screen_window == WindowType.WINDOW_CHARACTER_INVENTORY) {
                    if (pParty.hasActiveCharacter() && pY > 0 && pY < 350 && pX >= 13 &&
                            pX <= 462) { // inventory poitned
                        Vec2i gridPos = ItemGrid.mapToInventoryGrid(new Vec2i(pX, pY), new Vec2i(14, 17));

                        InventoryEntry pItemGen = pParty.activeCharacter().inventory.entry(gridPos);

                        int pickedObjectID = 0;
                        if (pItemGen.isValid())
                            pickedObjectID = pItemGen.get().itemId.value();
                        if (pickedObjectID == 0 || pickedObjectID == -65536 ||
                                pickedObjectID >= 5000) {
                            if (uLastPointedObjectID.isValid())
                                engine._statusBar.clearPermanent();
                            uLastPointedObjectID = new Pid();
                        } else {
                            engine._statusBar.setPermanent(pItemGen.get().getDisplayName());
                            uLastPointedObjectID = Pid.dummy();
                            return;
                        }
                    }
                }
            }

            // else if inventory

            for (GUIWindow pWindow : lWindowList) {
                if (pWindow.contains(pX, pY)) {
                    for (GUIButton pButton : pWindow.vButtons) {
                        switch (pButton.uButtonType) {
                            case BUTTON_TYPE_NORMAL: // for dialogue window
                                if (pButton.contains(pX, pY)) {
                                    if (shouldMirror(pWindow))
                                        engine._statusBar.setPermanent(pButton.label);
                                    if (pButton.uData != 0)
                                        gameUIHandleHintMessage(UIMessageType.of(pButton.uData), pButton.msg_param);

                                    uLastPointedObjectID = Pid.dummy();
                                    return;
                                }
                                break;
                            case BUTTON_TYPE_CHARACTER: // hovering over portraits
                                if (pButton.containsOval(mousePos)) {
                                    engine._statusBar.setPermanent(pButton.label); // for character name
                                    if (pButton.uData != 0)
                                        gameUIHandleHintMessage(UIMessageType.of(pButton.uData), pButton.msg_param);

                                    uLastPointedObjectID = Pid.dummy();
                                    return;
                                }
                                break;
                            case BUTTON_TYPE_SKILLS: // hovering over buttons
                                if (pButton.contains(pX, pY)) {
                                    Skill skill = Skill.of(pButton.msg_param);
                                    int skillLevel = pParty.activeCharacter().getSkillValue(skill).level();
                                    int requiredSkillpoints = skillLevel + 1;

                                    if (skills_max_level.get(skill) <= skillLevel) {
                                        engine._statusBar.setPermanent(LSTR_YOU_HAVE_ALREADY_MASTERED_THIS_SKILL);
                                    } else if (pParty.activeCharacter().uSkillPoints < requiredSkillpoints) {
                                        engine._statusBar.setPermanent(LSTR_YOU_NEED_D_MORE_SKILL_POINTS_TO_ADVANCE,
                                                requiredSkillpoints - pParty.activeCharacter().uSkillPoints);
                                    } else {
                                        engine._statusBar.setPermanent(LSTR_CLICKING_HERE_WILL_SPEND_D_SKILL_POINTS,
                                                requiredSkillpoints);
                                    }

                                    uLastPointedObjectID = Pid.dummy();
                                    return;
                                }
                                break;
                        }
                    }
                }

                // ?? if we get here nothing is curos over??
                if (uLastPointedObjectID.isValid()) // not found so reset
                    engine._statusBar.clearPermanent();
                uLastPointedObjectID = new Pid();

                if (pWindow.frameRect.h() == 480)
                    return; // A full-screen window covers the ones behind it.
            }
            // The game never gets to this point even in the original. It's also
            // bugged(neither branch displays anything).
            // TODO(_) fix these and move them up before the window check loop.
        }

        // no windows active -outside of game screen area only
        if (!lWindowList.isEmpty()) {
            GUIWindow win = lWindowList.getLast();
            if (win.contains(pX, pY)) {
                // TODO(pskelton): this looks duplicated extract
                for (GUIButton pButton : win.vButtons) {
                    switch (pButton.uButtonType) {
                        case BUTTON_TYPE_NORMAL:
                            if (pButton.contains(mousePos)) {
                                if (pButton.uData == 0) { // For books
                                    engine._statusBar.setPermanent(pButton.label);
                                } else {
                                    gameUIHandleHintMessage(UIMessageType.of(pButton.uData), pButton.msg_param);
                                }
                                uLastPointedObjectID = Pid.dummy();
                                return;
                            }
                            break;
                        case BUTTON_TYPE_CHARACTER: // hovering over portraits
                            if (pButton.containsOval(mousePos)) {
                                engine._statusBar.setPermanent(pButton.label); // for character name
                                if (pButton.uData != 0)
                                    gameUIHandleHintMessage(UIMessageType.of(pButton.uData), pButton.msg_param);
                                uLastPointedObjectID = Pid.dummy();
                                return;
                            }
                            break;
                        case BUTTON_TYPE_SKILLS:
                            // is this one needed?
                            assert false; // how does this work?
                            break;
                    }
                }
            }
        }

        if (uLastPointedObjectID.isValid())
            engine._statusBar.clearPermanent();
        uLastPointedObjectID = new Pid();
    }

    private static boolean shouldMirror(GUIWindow pWindow) {
        if (pWindow.eWindowType != WindowType.WINDOW_DIALOGUE)
            return true;
        if (current_screen_type == ScreenType.SCREEN_NPC_DIALOGUE)
            return true;
        if (current_screen_type == ScreenType.SCREEN_HOUSE)
            return GuiDeps.deps.isCurrentHouseNpcAResident();
        return false;
    }

    //----- (0044158F) --------------------------------------------------------
    public static void gameUIDrawCharacterSelectionFrame() {
        if (pParty.hasActiveCharacter())
            render.drawQuad2D(game_ui_player_selection_frame, new Vec2i(
                    pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[pParty.activeCharacterIndex()] - 9
                            + render.hudLayout().bottomShiftX(), 380));
    }

    //----- (0044162D) --------------------------------------------------------
    public static void gameUIDrawPartySpells() {
        HudLayout hud = render.hudLayout();
        int rx = hud.rightShiftX();
        int bx = hud.bottomShiftX();
        for (int i = 0; i < spellBuffsAtRightPanel.length; ++i) {
            if (pParty.pPartyBuffs.get(spellBuffsAtRightPanel[i]).active()) {
                GraphicsImage icon = party_buff_icons[i];
                AtlasLayout layout = new AtlasLayout(new Sizei(16, 8), new Sizei(icon.width() / 16, icon.height() / 8));
                int frame = (int) ((animTimer.time().realtimeMilliseconds() / 20 + 20 * pPartySpellbuffsUI_smthns[i]) % 126);
                Vec2i pos = pPartySpellbuffsUI_XYs[i];
                render.drawQuad2D(icon, layout.get(frame), new Vec2i(pos.x() + rx, pos.y()));
            }
        }

        if (current_screen_type == ScreenType.SCREEN_GAME || current_screen_type == ScreenType.SCREEN_NPC_DIALOGUE) {
            // Flight / water walk animation is purposefully slowed down compared to what's in the data files.
            Duration frameTime = animTimer.time().times(50).dividedBy(128);

            GraphicsImage spell_texture;

            if (pParty.flyActive()) {
                if (pParty.bFlying != 0) {
                    spell_texture = pIconsFrameTable.animationFrame(uIconIdx_FlySpell, frameTime);
                } else {
                    spell_texture = pIconsFrameTable.animationFrame(uIconIdx_FlySpell, new Duration());
                }
                render.drawQuad2D(spell_texture, new Vec2i(8, 8));
            }

            if (pParty.waterWalkActive()) {
                if (pParty.uFlags.has(PartyFlag.PARTY_FLAG_STANDING_ON_WATER)) {
                    spell_texture = pIconsFrameTable.animationFrame(uIconIdx_WaterWalk, frameTime);
                } else {
                    spell_texture = pIconsFrameTable.animationFrame(uIconIdx_WaterWalk, new Duration());
                }
                render.drawQuad2D(spell_texture, new Vec2i(hud.panelRightX() - 72, 8));
            }
        }

        for (int i = 0; i < pParty.pCharacters.length; ++i) {
            int x = pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[i] + 72 + bx;
            if (pParty.pCharacters[i].pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_HAMMERHANDS).active())
                render.drawQuad2D(game_ui_playerbuff_hammerhands, new Vec2i(x, 427));
            if (pParty.pCharacters[i].pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_BLESS).active())
                render.drawQuad2D(game_ui_playerbuff_bless, new Vec2i(x, 393));
            if (pParty.pCharacters[i].pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_PRESERVATION).active())
                render.drawQuad2D(game_ui_playerbuff_preservation, new Vec2i(x, 410));
            if (pParty.pCharacters[i].pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_PAIN_REFLECTION).active())
                render.drawQuad2D(game_ui_playerbuff_pain_reflection, new Vec2i(x, 444));
        }
    }

    //----- (004921C1) --------------------------------------------------------
    public static void gameUIDrawPortraits() {
        GraphicsImage pPortrait;
        int bx = render.hudLayout().bottomShiftX();

        pParty.updateDelayedReaction();

        for (int i = 0; i < pParty.pCharacters.length; ++i) {
            OeCharacter pPlayer = pParty.pCharacters[i];
            int x = pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[i] + bx;
            if (pPlayer.isEradicated()) {
                pPortrait = game_ui_player_face_eradicated;
                if (pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).active()) {
                    render.drawQuad2D(pPortrait, new Vec2i(x, 387), colorTable.MediumGrey); // was 388
                } else {
                    render.drawQuad2D(pPortrait, new Vec2i(x + 1, 387)); // was 388
                }
                continue;
            }
            if (pPlayer.isDead()) {
                pPortrait = game_ui_player_face_dead;
                if (pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).active()) {
                    render.drawQuad2D(pPortrait, new Vec2i(x, 388), colorTable.MediumGrey);
                } else {
                    render.drawQuad2D(pPortrait, new Vec2i(x + 1, 388));
                }
                continue;
            }

            int faceTextureIndex;
            if (pPlayer.portrait == PortraitId.PORTRAIT_TALK) {
                faceTextureIndex = pPlayer.talkAnimation.currentFrameIndex();
            } else {
                faceTextureIndex = pPortraitFrameTable.animationFrameIndex(
                        pPortraitFrameTable.animationId(pPlayer.portrait), pPlayer.portraitTimePassed);
            }
            pPlayer.portraitImageIndex = (short) (faceTextureIndex - 1);
            pPortrait = game_ui_player_faces[i][pPlayer.portraitImageIndex];
            if (pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).active()) {
                render.drawQuad2D(pPortrait, new Vec2i(x, 388), colorTable.MediumGrey);
            } else {
                render.drawQuad2D(pPortrait, new Vec2i(x + 1, 388));
            }
        }
        if (pParty.bTurnBasedModeOn) {
            if (GuiDeps.deps.turnStage() != TurnEngineStep.TE_WAIT) {
                List<Pid> pQueue = GuiDeps.deps.turnQueue();
                if (pQueue.get(0).type() == ObjectType.OBJECT_Character) {
                    for (int i = 0; i < pQueue.size(); ++i) {
                        if (pQueue.get(i).type() != ObjectType.OBJECT_Character)
                            break;

                        GraphicsImage alert_texture = game_ui_player_alert_green;
                        if (pParty.getRedAlert()) {
                            alert_texture = game_ui_player_alert_red;
                        } else if (pParty.getYellowAlert()) {
                            alert_texture = game_ui_player_alert_yellow;
                        }

                        render.drawQuad2D(alert_texture, new Vec2i(
                                pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[pQueue.get(i).id()] - 4 + bx, 384)); // was 385
                    }
                }
            }
        } else {
            for (int i = 0; i < pParty.pCharacters.length; ++i) {
                if (pParty.pCharacters[i].canAct() && !pParty.pCharacters[i].timeToRecovery.isNonZero()) {
                    GraphicsImage alert_texture = game_ui_player_alert_green;
                    if (pParty.getRedAlert()) {
                        alert_texture = game_ui_player_alert_red;
                    } else if (pParty.getYellowAlert()) {
                        alert_texture = game_ui_player_alert_yellow;
                    }

                    render.drawQuad2D(alert_texture, new Vec2i(
                            pPlayerPortraitsXCoords_For_PlayerBuffAnimsDrawing[i] - 4 + bx, 384)); // was 385
                }
            }
        }
    }

    //----- (00441D38) --------------------------------------------------------
    public static void gameUIDrawMinimap(Recti rect, int zoom) {
        Vec2i center = rect.center();
        render.setUIClipRect(rect);

        boolean bWizardEyeActive = pParty.wizardEyeActive();
        Mastery uWizardEyeSkillLevel = pParty.wizardEyeSkillLevel();
        if (NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_CARTOGRAPHER)) {
            bWizardEyeActive = true;
            uWizardEyeSkillLevel = uWizardEyeSkillLevel.compareTo(Mastery.MASTERY_EXPERT) > 0
                    ? uWizardEyeSkillLevel : Mastery.MASTERY_EXPERT;
        }

        if (engine.config.debug.WizardEye.value()) {
            bWizardEyeActive = true;
            uWizardEyeSkillLevel = Mastery.MASTERY_MASTER;
        }

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            // TODO(captainurist): function-local static that owns a texture, make it a member.
            // TODO(pskelton): actually check for party movement and only redraw the image when the party moved
            RgbaImage minimapImage =
                    minimapOutdoorImage(viewparams.location_minimap.rgba(), pParty.pos, rect.size(), zoom);

            // draw image
            if (GameUI_DrawMinimap_minimaptemp != null)
                GameUI_DrawMinimap_minimaptemp.close();
            GameUI_DrawMinimap_minimaptemp = GraphicsImage.create(minimapImage);
            render.drawQuad2D(GameUI_DrawMinimap_minimaptemp, rect.topLeft());
            render.beginLines2D();
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            render.fillRect(rect, colorTable.NavyBlue);
            uNumBlueFacesInBLVMinimap = 0;
            render.beginLines2D();
            for (int i = 0; i < pIndoor.mapOutlines.size(); ++i) {
                BLVMapOutline pOutline = pIndoor.mapOutlines.get(i);
                BLVFace face1 = pIndoor.faces.get(pOutline.uFace1ID);
                BLVFace face2 = pIndoor.faces.get(pOutline.uFace2ID);

                if (face1.visible() && face2.visible()) {
                    if ((pOutline.uFlags & 1) != 0 || face1.attributes.has(FaceAttribute.FACE_SeenByParty) ||
                            face2.attributes.has(FaceAttribute.FACE_SeenByParty)) {
                        pOutline.uFlags = pOutline.uFlags | 1;
                        pIndoor._visible_outlines[i >> 3] |= (byte) (1 << (7 - i % 8));

                        // Outdoor map size is 65536 x 65536, so we're normalizing the coords the same way it's done for
                        // outdoor maps.
                        Vec2f Vert1 = pIndoor.vertices.get(pOutline.uVertex1ID).minus(pParty.pos).xy()
                                .times(1.0f / 65536.0f);
                        Vec2f Vert2 = pIndoor.vertices.get(pOutline.uVertex2ID).minus(pParty.pos).xy()
                                .times(1.0f / 65536.0f);

                        // In-game VS screen-space Y are flipped.
                        Vert1 = Vert1.withY(-Vert1.y());
                        Vert2 = Vert2.withY(-Vert2.y());

                        Vec2i linea = center.plus(Vert1.times(zoom).toInt());
                        Vec2i lineb = center.plus(Vert2.times(zoom).toInt());

                        if (bWizardEyeActive && uWizardEyeSkillLevel.compareTo(Mastery.MASTERY_MASTER) >= 0 &&
                                (face1.clickable() || face2.clickable()) &&
                                (face1.eventId != 0 || face2.eventId != 0)) {
                            if (uNumBlueFacesInBLVMinimap < 49) {
                                pBlueFacesInBLVMinimapIDs[uNumBlueFacesInBLVMinimap++] = i;
                                continue;
                            }
                        }

                        int LineGreyDim = (int) (Math.abs(pOutline.sZ - pParty.pos.z()) / 8);
                        if (LineGreyDim > 100) LineGreyDim = 100;
                        render.rasterLine2D(linea, lineb, viewparams.pPalette.colors[-LineGreyDim + 200]);
                    }
                }
            }

            for (int i = 0; i < uNumBlueFacesInBLVMinimap; ++i) {
                BLVMapOutline pOutline = pIndoor.mapOutlines.get(pBlueFacesInBLVMinimapIDs[i]);
                Vec3f vertex1 = pIndoor.vertices.get(pOutline.uVertex1ID);
                Vec3f vertex2 = pIndoor.vertices.get(pOutline.uVertex2ID);
                int pX = (int) (center.x() + zoom * (vertex1.x() - pParty.pos.x()) / 65536.0f);
                int pY = (int) (center.y() - zoom * (vertex1.y() - pParty.pos.y()) / 65536.0f);
                int pZ = (int) (center.x() + zoom * (vertex2.x() - pParty.pos.x()) / 65536.0f);
                int pW = (int) (center.y() - zoom * (vertex2.y() - pParty.pos.y()) / 65536.0f);
                render.rasterLine2D(new Vec2i(pX, pY), new Vec2i(pZ, pW), ui_game_minimap_outline_color);
            }
        }

        // opengl needs slightly modified lines to show up properly
        int lineadj = 1;

        // draw objects on the minimap
        if (bWizardEyeActive) {
            if (uWizardEyeSkillLevel.compareTo(Mastery.MASTERY_EXPERT) >= 0) {
                for (SpriteObject sprite : pSpriteObjects) {
                    if (sprite.spriteId.equals(SpriteId.SPRITE_NULL) || sprite.uObjectDescID == 0)
                        continue;
                    int pPoint_X = (int) (center.x() + (sprite.vPosition.x() - pParty.pos.x()) * zoom / 65536.0f);
                    int pPoint_Y = (int) (center.y() - (sprite.vPosition.y() - pParty.pos.y()) * zoom / 65536.0f);
                    if (pObjectTable.pObjects.get(sprite.uObjectDescID).uFlags.has(ObjectDescFlag.OBJECT_DESC_UNPICKABLE)) {
                        minimapLine(pPoint_X, pPoint_Y, pPoint_X + 1, pPoint_Y + 1, ui_game_minimap_projectile_color);
                    } else if (zoom > 512) {
                        Color color = ui_game_minimap_treasure_color;
                        minimapLine(pPoint_X - 2, pPoint_Y, pPoint_X - 2, pPoint_Y + 1 + lineadj, color);
                        minimapLine(pPoint_X - 1, pPoint_Y - 1, pPoint_X - 1, pPoint_Y + 1 + lineadj, color);
                        minimapLine(pPoint_X, pPoint_Y - 2, pPoint_X, pPoint_Y + 1 + lineadj, color);
                        minimapLine(pPoint_X + 1, pPoint_Y - 1, pPoint_X + 1, pPoint_Y + 1 + lineadj, color);
                        minimapLine(pPoint_X + 2, pPoint_Y, pPoint_X + 2, pPoint_Y + 1 + lineadj, color);
                    } else {
                        Color color = ui_game_minimap_treasure_color;
                        minimapLine(pPoint_X - 1, pPoint_Y - 1, pPoint_X - 1, pPoint_Y + lineadj, color);
                        minimapLine(pPoint_X, pPoint_Y - 1, pPoint_X, pPoint_Y + lineadj, color);
                    }
                }
            }
            for (Actor actor : pActors) {
                if (actor.aiState != AIState.Removed &&
                        actor.aiState != AIState.Disabled &&
                        (actor.aiState == AIState.Dead || actor.actorNearby())) {
                    int pPoint_X = (int) (center.x() + (actor.pos.x() - pParty.pos.x()) * zoom / 65536.0f);
                    int pPoint_Y = (int) (center.y() - (actor.pos.y() - pParty.pos.y()) * zoom / 65536.0f);
                    Color pColor = ui_game_minimap_actor_friendly_color;
                    if (actor.attributes.has(ActorAttribute.ACTOR_HOSTILE))
                        pColor = ui_game_minimap_actor_hostile_color;
                    if (actor.aiState == AIState.Dead)
                        pColor = ui_game_minimap_actor_corpse_color;
                    if (zoom > 1024) {
                        minimapLine(pPoint_X - 2, pPoint_Y - 1, pPoint_X - 2, pPoint_Y + 1 + lineadj, pColor);
                        minimapLine(pPoint_X - 1, pPoint_Y - 2, pPoint_X - 1, pPoint_Y + 2 + lineadj, pColor);
                        minimapLine(pPoint_X, pPoint_Y - 2, pPoint_X, pPoint_Y + 2 + lineadj, pColor);
                        minimapLine(pPoint_X + 1, pPoint_Y - 2, pPoint_X + 1, pPoint_Y + 2 + lineadj, pColor);
                        minimapLine(pPoint_X + 2, pPoint_Y - 1, pPoint_X + 2, pPoint_Y + 1 + lineadj, pColor);
                    } else {
                        minimapLine(pPoint_X - 1, pPoint_Y - 1, pPoint_X - 1, pPoint_Y + lineadj, pColor);
                        minimapLine(pPoint_X, pPoint_Y - 1, pPoint_X, pPoint_Y + lineadj, pColor);
                    }
                }
            }
            for (LevelDecoration decoration : pLevelDecorations) {
                if (decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_VISIBLE_ON_MAP)) {
                    int pPoint_X = (int) (center.x() + (decoration.vPosition.x() - pParty.pos.x()) * zoom / 65536.0f);
                    int pPoint_Y = (int) (center.y() - (decoration.vPosition.y() - pParty.pos.y()) * zoom / 65536.0f);

                    Color color = ui_game_minimap_decoration_color_1;
                    if (zoom > 512) {
                        minimapLine(pPoint_X - 1, pPoint_Y - 1, pPoint_X - 1, pPoint_Y + 1, color);
                        minimapLine(pPoint_X, pPoint_Y - 1, pPoint_X, pPoint_Y + 1, color);
                        minimapLine(pPoint_X + 1, pPoint_Y - 1, pPoint_X + 1, pPoint_Y + 1, color);
                    } else {
                        minimapLine(pPoint_X, pPoint_Y, pPoint_X, pPoint_Y, color);
                    }
                }
            }
        }

        render.endLines2D();

        // draw arrow on the minimap(include. Ritor1)
        render.drawQuad2D(game_ui_minimap_dirs[minimapArrowIndex(pParty._viewYaw)],
                new Vec2i(center.x() - 3, center.y() - 3));

        int dx = rect.x() - 488;
        render.setUIClipRect(new Recti(541 + dx, 0, 26, 480));
        render.drawQuad2D(game_ui_minimap_compass, new Vec2i(minimapCompassX(pParty._viewYaw) + dx, 136));
        render.resetUIClipRect();
        render.drawQuad2D(game_ui_minimap_frame, new Vec2i(468 + dx, 0));
    }

    private static void minimapLine(int x1, int y1, int x2, int y2, Color color) {
        render.rasterLine2D(new Vec2i(x1, y1), new Vec2i(x2, y2), color);
    }

    /**
     * @param minimap                       Square image of the whole outdoor map.
     * @param partyPos                      World position to center on.
     * @param size                          Size of the result.
     * @param zoom                          Minimap zoom.
     * @return                              The part of the map around the party, scaled to the zoom.
     */
    static RgbaImage minimapOutdoorImage(RgbaImage minimap, Vec3f partyPos, Sizei size, int zoom) {
        int imageWidth = minimap.width(); // Assume a square image.

        // Party position in fixpoint image coordinates.
        // Map is 2^16 by 2^16 in in-game coords, but (0, 0) is in the center of the map.
        int partyx16 = (int) (partyPos.x() + 32768) * imageWidth;
        int partyy16 = (int) (32768 - partyPos.y()) * imageWidth;

        // Top-left corner position in fixpoint image coordinates.
        int startx16 = partyx16 - (size.w() << 16) / (2 * zoom) * imageWidth;
        int starty16 = partyy16 - (size.h() << 16) / (2 * zoom) * imageWidth;

        // TODO(pskelton): could stretch texture rather than rescale
        assert size.w() == 137 && size.h() == 117;

        RgbaImage result = RgbaImage.solid(new Color(), size);
        int step16 = (1 << 16) * imageWidth / zoom;
        for (int dstY = 0, srcY16 = starty16; dstY < size.h(); ++dstY, srcY16 += step16) {
            int dstLine = result.rowOffset(dstY);
            int srcLine = minimap.rowOffset(srcY16 >> 16);
            for (int dstX = 0, srcX16 = startx16; dstX < size.w(); ++dstX, srcX16 += step16)
                result.pixels()[dstLine + dstX] = minimap.pixels()[srcLine + (srcX16 >> 16)];
        }
        return result;
    }

    /**
     * @param viewYaw                       Party yaw, in TrigLUT units.
     * @return                              Index into {@link #game_ui_minimap_dirs} for the party arrow.
     */
    public static int minimapArrowIndex(int viewYaw) {
        int arrow_idx = 0;
        int rotate = viewYaw & TrigTableLookup.uDoublePiMask;
        if (rotate <= 1920) arrow_idx = 6;
        if (rotate < 1664) arrow_idx = 5;
        if (rotate <= 1408) arrow_idx = 4;
        if (rotate < 1152) arrow_idx = 3;
        if (rotate <= 896) arrow_idx = 2;
        if (rotate < 640) arrow_idx = 1;
        if (rotate <= 384) arrow_idx = 0;
        if (rotate < 128 || rotate > 1920) arrow_idx = 7;
        return arrow_idx;
    }

    /**
     * @param viewYaw                       Party yaw, in TrigLUT units.
     * @return                              Screen x of the compass strip.
     */
    static int minimapCompassX(int viewYaw) {
        return (int) ((float) Math.floor((float) ((viewYaw * 0.1171875) + 0.5f)) + 285);
    }

    //----- (00441498) --------------------------------------------------------
    public static void gameUIDrawTorchlightAndWizardEye() {
        if (current_screen_type == ScreenType.SCREEN_GAME ||
                current_screen_type == ScreenType.SCREEN_MENU ||
                current_screen_type == ScreenType.SCREEN_OPTIONS ||
                current_screen_type == ScreenType.SCREEN_REST ||
                current_screen_type == ScreenType.SCREEN_SPELL_BOOK ||
                current_screen_type == ScreenType.SCREEN_CHEST ||
                current_screen_type == ScreenType.SCREEN_SAVEGAME ||
                current_screen_type == ScreenType.SCREEN_LOADGAME ||
                current_screen_type == ScreenType.SCREEN_CHEST_INVENTORY ||
                current_screen_type == ScreenType.SCREEN_BOOKS ||
                current_screen_type == ScreenType.SCREEN_BRANCHLESS_NPC_DIALOG ||
                current_screen_type == ScreenType.SCREEN_QUICK_REFERENCE) {
            int rx = render.hudLayout().rightShiftX();
            if (pParty.torchlightActive())
                render.drawQuad2D(pIconsFrameTable.animationFrame(game_ui_torchLight, animTimer.time()),
                        new Vec2i(468 + rx, 0));
            if (pParty.wizardEyeActive())
                render.drawQuad2D(pIconsFrameTable.animationFrame(game_ui_wizardEye, animTimer.time()),
                        new Vec2i(606 + rx, 0));
        }
    }

    //----- (00491F87) --------------------------------------------------------
    public static void gameUIDrawHiredNPCs() {
        if (!isHirelingsBlockedOnMap(engine._currentLoadedMapId)) {
            FlatHirelings buf = new FlatHirelings();
            buf.prepare();

            int rx = render.hudLayout().rightShiftX();
            for (int i = pParty.hirelingScrollPosition, count = 0; i < buf.size() && count < 2; i++, count++) {
                String pContainer = Format.format("NPC{:03}", buf.get(i).portraitId);
                int npcX = pHiredNPCsIconsOffsetsX[count] + rx;
                int npcY = pHiredNPCsIconsOffsetsY[count];
                render.drawQuad2D(assets.getIcon(pContainer), new Vec2i(npcX, npcY));

                // Dark sacrifice animation.
                if (!buf.isFollower(i) && buf.getSacrificeStatus(i).inProgress) {
                    render.drawQuad2D(pIconsFrameTable.animationFrame(pIconsFrameTable.animationId("spell96"),
                            buf.getSacrificeStatus(i).elapsedTime), new Vec2i(npcX, npcY));
                }
            }
        }
    }

    //----- (004178FE) --------------------------------------------------------
    public static Color uiGetHealthManaAndOtherQualitiesStringColor(int actual_value, int base_value) {
        int R, G, B;

        if (actual_value == base_value) {
            return colorTable.White; // Default - white.
        } else if (actual_value < base_value) {
            if (100 * actual_value / base_value >= 25) { // Yellow( current_pos > 1/4 )
                R = 255;
                G = 255;
                B = 100;
            } else { // Red( current_pos < 1/4 )
                R = 255;
                G = 0;
                B = 0;
            }
        } else { // Green
            R = 0;
            G = 255;
            B = 0;
        }

        return new Color(R, G, B);
    }

    //----- (00417939) --------------------------------------------------------
    public static Color getConditionDrawColor(Condition uConditionIdx) {
        switch (uConditionIdx) {
            case CONDITION_ZOMBIE:
            case CONDITION_GOOD:
                return ui_character_condition_normal_color;

            case CONDITION_CURSED:
            case CONDITION_WEAK:
            case CONDITION_FEAR:
            case CONDITION_DRUNK:
            case CONDITION_INSANE:
            case CONDITION_POISON_WEAK:
            case CONDITION_DISEASE_WEAK:
                return ui_character_condition_light_color;

            case CONDITION_SLEEP:
            case CONDITION_POISON_MEDIUM:
            case CONDITION_DISEASE_MEDIUM:
            case CONDITION_PARALYZED:
            case CONDITION_UNCONSCIOUS:
                return ui_character_condition_moderate_color;

            case CONDITION_POISON_SEVERE:
            case CONDITION_DISEASE_SEVERE:
            case CONDITION_DEAD:
            case CONDITION_PETRIFIED:
            case CONDITION_ERADICATED:
                return ui_character_condition_severe_color;
            default:
                assert false;
                return new Color();
        }
    }

    public static void gameUIHandleHintMessage(UIMessageType type, int param) {
        switch (type) {
            case UIMSG_HintSelectRemoveQuickSpellBtn: {
                if (spellbookSelectedSpell != SpellId.SPELL_NONE &&
                        spellbookSelectedSpell != pParty.activeCharacter().uQuickSpell) {
                    engine._statusBar.setPermanent(LSTR_SET_S_AS_THE_READY_SPELL,
                            GuiDeps.deps.spellName(spellbookSelectedSpell));
                } else if (pParty.activeCharacter().uQuickSpell != SpellId.SPELL_NONE) {
                    engine._statusBar.setPermanent(LSTR_CLICK_HERE_TO_REMOVE_YOUR_QUICK_SPELL);
                } else {
                    engine._statusBar.setPermanent(LSTR_SELECT_A_SPELL_THEN_CLICK_HERE_TO_SET_A);
                }
                break;
            }

            case UIMSG_Spellbook_ShowHightlightedSpellInfo: {
                if (!pParty.hasActiveCharacter())
                    break;
                SpellId selectedSpell = SpellId.of(param);
                if (GUIWindow.isHoldingMouseRightButton())
                    dword_507B00_spell_info_to_draw_in_popup = selectedSpell;
                if (spellbookSelectedSpell == selectedSpell) {
                    engine._statusBar.setPermanent(LSTR_CAST_S, GuiDeps.deps.spellName(selectedSpell));
                } else {
                    engine._statusBar.setPermanent(LSTR_SELECT_S, GuiDeps.deps.spellName(selectedSpell));
                }
                break;
            }

            case UIMSG_ShowStatus_DateTime: {
                CivilTime time = pParty.getPlayingTime().toCivilTime();
                String status = Format.format(
                        "{}:{:02}{} {} {} {} {}",
                        time.hourAmPm(),
                        time.minute(),
                        localization.amPm(time.isPm()),
                        localization.dayName(time.dayOfWeek() - 1),
                        time.day(),
                        localization.monthName(time.month() - 1),
                        time.year());
                engine._statusBar.setPermanent(status);
                break;
            }

            case UIMSG_ShowStatus_ManaHP: {
                OeCharacter character = pParty.pCharacters[param - 1];
                engine._statusBar.setPermanent(Format.format("{} / {} {}    {} / {} {}",
                        character.getHealth(), character.getMaxHealth(), localization.str(LSTR_HIT_POINTS),
                        character.getMana(), character.getMaxMana(), localization.str(LSTR_SPELL_POINTS)));
                break;
            }

            case UIMSG_ShowStatus_Player: {
                OeCharacter character = pParty.pCharacters[param];
                engine._statusBar.setPermanent(Format.format("{}: {}",
                        Localization.nameAndTitle(character.name, character.classType),
                        localization.characterConditionName(character.getMajorConditionIdx())));
                break;
            }

            case UIMSG_ShowStatus_Food: {
                engine._statusBar.setPermanent(LSTR_YOU_HAVE_LU_FOOD, pParty.getFood());
                break;
            }

            case UIMSG_ShowStatus_Funds: {
                engine._statusBar.setPermanent(LSTR_YOU_HAVE_D_TOTAL_GOLD_D_IN_THE_BANK,
                        pParty.getGold() + pParty.uNumGoldInBank, pParty.uNumGoldInBank);
                break;
            }

            case UIMSG_HintBeaconSlot: {
                if (pGUIWindow_CurrentMenu != null)
                    GuiDeps.deps.hintBeaconSlot(pGUIWindow_CurrentMenu, param);
                break;
            }

            case UIMSG_HintTownPortal: {
                if (pGUIWindow_CurrentMenu != null)
                    GuiDeps.deps.hintTown(pGUIWindow_CurrentMenu, param);
                break;
            }

            case UIMSG_7A: {
                // unknown
                // button msg UIMSG_InventoryLeftClick
                break;
            }

            default: {
                mmWarning("GameUI_handleHintMessage - Unhandled message type: {}", type.value());
                break;
            }
        }
    }
}
