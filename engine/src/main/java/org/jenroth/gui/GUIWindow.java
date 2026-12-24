package org.jenroth.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import org.jenroth.engine.EngineCall;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.HudLayout;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.gui.ui.GUIWindowBranchlessDialogue;
import org.jenroth.gui.ui.GUIWindowChest;
import org.jenroth.gui.ui.GUIWindowGameOver;
import org.jenroth.gui.ui.GUIWindowHouse;
import org.jenroth.gui.ui.GUIWindowMessageScroll;
import org.jenroth.gui.ui.TargetedSpellUI;
import org.jenroth.gui.ui.UIPopup;
import org.jenroth.io.InputAction;
import org.jenroth.io.KeyboardInputHandler;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data.party_buff_icons;
import static org.jenroth.engine.Mm7Data.skillMaxMasteryPerClass;
import static org.jenroth.engine.Mm7Data.uGameUIFontMain;
import static org.jenroth.engine.Mm7Data.uGameUIFontShadow;
import static org.jenroth.engine.Mm7Data.uIconIdx_FlySpell;
import static org.jenroth.engine.Mm7Data.uIconIdx_WaterWalk;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.CharacterBuff.*;
import static org.jenroth.engine.objects.CharacterEnumFunctions.promotionsForClass;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.AwardTable.pAwards;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.UIMessageType.*;
import static org.jenroth.gui.ui.UIDialogue.speakingNpcId;
import static org.jenroth.gui.ui.UIHouses._591428_endcap;
import static org.jenroth.gui.ui.UICharacter.*;
import static org.jenroth.gui.ui.UIGame.*;
import static org.jenroth.gui.ui.UIPopup.*;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmTrace;

/**
 * A window of the game UI. Windows register themselves in {@link #lWindowList} on construction, and {@link #close()}
 * takes the place of the C++ destructor.
 */
public class GUIWindow implements AutoCloseable, KeyboardInputHandler.TextInputTarget {
    public static GUIWindow pPrimaryWindow;
    public static GUIWindow pGUIWindow_CurrentMenu;
    public static GUIWindowChest pGUIWindow_CurrentChest;
    public static GUIWindowHouse window_SpeakInHouse;
    public static GUIWindow pDialogueWindow;
    public static GUIWindowMessageScroll pGUIWindow_ScrollWindow; // reading a message scroll
    public static TargetedSpellUI pGUIWindow_CastTargetedSpell;
    public static GUIWindowGameOver pGameOverWindow;
    public static GUIWindowBranchlessDialogue pGUIWindow_BranchlessDialogue;

    public static WindowType current_character_screen_window = WindowType.WINDOW_CHARACTER_STATS;
    public static final LinkedList<GUIWindow> lWindowList = new LinkedList<>();
    public static final WindowManager windowManager = new WindowManager();

    public static MenuType sCurrentMenuID = MenuType.MENU_MAIN;

    public static ScreenType current_screen_type = ScreenType.SCREEN_VIDEO;
    public static ScreenType prev_screen_type = ScreenType.SCREEN_GAME;

    public static GraphicsImage ui_exit_cancel_button_background;
    public static GraphicsImage game_ui_right_panel_frame;
    public static GraphicsImage dialogue_ui_x_ok_u;
    public static GraphicsImage dialogue_ui_x_x_u;

    public static GraphicsImage ui_buttdesc2;
    public static GraphicsImage ui_buttyes2;

    public static GraphicsImage ui_btn_npc_right;
    public static GraphicsImage ui_btn_npc_left;

    public static GraphicsImage ui_ar_dn_dn;
    public static GraphicsImage ui_ar_dn_up;
    public static GraphicsImage ui_ar_up_dn;
    public static GraphicsImage ui_ar_up_up;

    public static GraphicsImage ui_leather_mm6;
    public static GraphicsImage ui_leather_mm7;

    public static Color ui_mainmenu_copyright_color = new Color();
    public static Color ui_character_tooltip_header_default_color = new Color();
    public static Color ui_character_default_text_color = new Color();
    public static Color ui_character_skill_highlight_color = new Color();
    public static Color ui_character_header_text_color = new Color();
    public static Color ui_character_bonus_text_color = new Color();
    public static Color ui_character_bonus_text_color_neg = new Color();
    public static Color ui_character_skill_upgradeable_color = new Color();
    public static Color ui_character_skill_default_color = new Color();
    public static Color ui_character_stat_default_color = new Color();
    public static Color ui_character_stat_buffed_color = new Color();
    public static Color ui_character_stat_debuffed_color = new Color();
    public static Color ui_character_skillinfo_can_learn = new Color();
    public static Color ui_character_skillinfo_can_learn_gm = new Color();
    public static Color ui_character_skillinfo_cant_learn = new Color();
    public static Color ui_character_condition_normal_color = new Color();
    public static Color ui_character_condition_light_color = new Color();
    public static Color ui_character_condition_moderate_color = new Color();
    public static Color ui_character_condition_severe_color = new Color();
    public static final Color[] ui_character_award_color = new Color[6];
    public static Color ui_game_minimap_outline_color = new Color();
    public static Color ui_game_minimap_actor_friendly_color = new Color();
    public static Color ui_game_minimap_actor_hostile_color = new Color();
    public static Color ui_game_minimap_actor_corpse_color = new Color();
    public static Color ui_game_minimap_decoration_color_1 = new Color();
    public static Color ui_game_minimap_projectile_color = new Color();
    public static Color ui_game_minimap_treasure_color = new Color();
    public static Color ui_gamemenu_video_gamma_title_color = new Color();
    public static Color ui_gamemenu_keys_action_name_color = new Color();
    public static Color ui_gamemenu_keys_key_selection_blink_color_1 = new Color();
    public static Color ui_gamemenu_keys_key_selection_blink_color_2 = new Color();
    public static Color ui_gamemenu_keys_key_default_color = new Color();
    public static Color ui_book_quests_title_color = new Color();
    public static Color ui_book_quests_text_color = new Color();
    public static Color ui_book_autonotes_title_color = new Color();
    public static Color ui_book_autonotes_text_color = new Color();
    public static Color ui_book_map_title_color = new Color();
    public static Color ui_book_map_coordinates_color = new Color();
    public static Color ui_book_calendar_title_color = new Color();
    public static Color ui_book_calendar_time_color = new Color();
    public static Color ui_book_calendar_day_color = new Color();
    public static Color ui_book_calendar_month_color = new Color();
    public static Color ui_book_calendar_year_color = new Color();
    public static Color ui_book_calendar_moon_color = new Color();
    public static Color ui_book_calendar_location_color = new Color();
    public static Color ui_book_journal_title_color = new Color();
    public static Color ui_book_journal_text_color = new Color();
    public static Color ui_book_journal_text_shadow = new Color();
    public static Color ui_game_dialogue_npc_name_color = new Color();
    public static Color ui_game_dialogue_option_highlight_color = new Color();
    public static Color ui_game_dialogue_option_normal_color = new Color();
    public static Color ui_house_player_cant_interact_color = new Color();

    public static final IndexedArray<CharacterBuff, Color> ui_game_character_record_playerbuff_colors =
            IndexedArray.<CharacterBuff, Color>builder(Segment.of(CHARACTER_BUFF_FIRST, CHARACTER_BUFF_LAST))
                    .put(CHARACTER_BUFF_RESIST_AIR, colorTable.Anakiwa)
                    .put(CHARACTER_BUFF_BLESS, colorTable.Mercury)
                    .put(CHARACTER_BUFF_RESIST_BODY, colorTable.FlushOrange)
                    .put(CHARACTER_BUFF_RESIST_EARTH, colorTable.Gray)
                    .put(CHARACTER_BUFF_FATE, colorTable.Mercury)
                    .put(CHARACTER_BUFF_RESIST_FIRE, colorTable.DarkOrange)
                    .put(CHARACTER_BUFF_HAMMERHANDS, colorTable.FlushOrange)
                    .put(CHARACTER_BUFF_HASTE, colorTable.DarkOrange)
                    .put(CHARACTER_BUFF_HEROISM, colorTable.Mercury)
                    .put(CHARACTER_BUFF_RESIST_MIND, colorTable.PurplePink)
                    .put(CHARACTER_BUFF_PAIN_REFLECTION, colorTable.MoonRaker)
                    .put(CHARACTER_BUFF_PRESERVATION, colorTable.Mercury)
                    .put(CHARACTER_BUFF_REGENERATION, colorTable.FlushOrange)
                    .put(CHARACTER_BUFF_SHIELD, colorTable.Anakiwa)
                    .put(CHARACTER_BUFF_STONESKIN, colorTable.Gray)
                    .put(CHARACTER_BUFF_ACCURACY, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_ENDURANCE, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_INTELLIGENCE, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_LUCK, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_STRENGTH, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_PERSONALITY, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_SPEED, colorTable.PaleCanary)
                    .put(CHARACTER_BUFF_RESIST_WATER, colorTable.AzureRadiance)
                    .put(CHARACTER_BUFF_WATER_WALK, colorTable.AzureRadiance)
                    .build();

    private static final int[] possibleAddressingAwardBits = {1, 2, 3, 4, 5, 7, 32, 33, 36, 37,
        38, 40, 41, 42, 43, 45, 46, 47, 48, 49,
        50, 51, 52, 53, 54, 55, 56, 60};

    public Recti frameRect;
    public WindowType eWindowType;
    public int field_24 = 0;
    public int pNumPresenceButton = 0;
    public int pCurrentPosActiveItem = 0;
    public boolean _msgOnKeyboardSelect = true;
    public int _selectStep = 0;
    public int pStartingPosActiveItem = 0;
    public WindowInputStatus keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
    public boolean receives_keyboard_input;
    public String sHint;
    public final List<GUIButton> vButtons = new ArrayList<>();

    public GUIWindow(WindowType windowType, Vec2i position, Sizei dimensions) {
        this(windowType, position, dimensions, "");
    }

    public GUIWindow(WindowType windowType, Vec2i position, Sizei dimensions, String hint) {
        if (render != null && render.isWidescreenActive()
                && windowType != WindowType.WINDOW_GAME_UI
                && windowType != WindowType.WINDOW_PRESSED_BUTTON) {
            if (dimensions.equals(render.getRenderDimensions()))
                dimensions = render.getClassicDimensions();
            pViewport = render.getClassicViewport();
        }
        eWindowType = windowType;
        mmTrace("New window: {}", windowType);
        lWindowList.addFirst(this);
        frameRect = new Recti(position, dimensions);
        sHint = hint;
        receives_keyboard_input = false;
    }

    @Override
    public void setKeyboardInputStatus(WindowInputStatus status) {
        keyboard_input_status = status;
    }

    @Override
    public void close() {
        deleteButtons();
        lWindowList.remove(this);
        if (render != null)
            render.syncViewport();
        mmTrace("Release window: {}", eWindowType);
    }

    /**
     * Closes a window that a global refers to, like resetting a C++ {@code unique_ptr}.
     *
     * @param window                        Window to close, can be {@code null}.
     * @return                              {@code null}, to assign to the global.
     */
    public static <T extends GUIWindow> T release(T window) {
        if (window != null)
            window.close();
        return null;
    }

    /**
     * Replaces a window that a global refers to, like move-assigning a C++ {@code unique_ptr}.
     *
     * @param old                           Window being replaced, can be {@code null}.
     * @param next                          New window.
     * @return                              The new window, to assign to the global.
     */
    public static <T extends GUIWindow> T replace(T old, T next) {
        release(old);
        return next;
    }

    public void update() {}

    public void deleteButtons() {
        while (!vButtons.isEmpty())
            vButtons.get(0).release();
    }

    public GUIButton getControl(int uID) {
        if (uID >= vButtons.size())
            return null;

        return vButtons.get(uID);
    }

    /**
     * @offset 0x41D08F
     */
    public void setKeyboardControlGroup(int buttonsCount, boolean msgOnSelect, int selectStep, int initialPosition) {
        pNumPresenceButton = buttonsCount;
        _msgOnKeyboardSelect = msgOnSelect;
        _selectStep = selectStep;

        if (buttonsCount != 0) {
            pCurrentPosActiveItem = initialPosition;
            pStartingPosActiveItem = initialPosition;
            receives_keyboard_input = true;
        } else {
            pCurrentPosActiveItem = 0;
            pStartingPosActiveItem = 0;
            receives_keyboard_input = false;
        }
    }

    public GUIButton createButton(Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param) {
        return createButton(position, dimensions, uButtonType, uData, msg, msg_param, InputAction.INPUT_ACTION_INVALID);
    }

    public GUIButton createButton(Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param, InputAction action) {
        return createButton(position, dimensions, uButtonType, uData, msg, msg_param, action, "");
    }

    public GUIButton createButton(Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param, InputAction action, String label,
                                  GraphicsImage... textures) {
        GUIButton pButton = new GUIButton();

        pButton.pParent = this;

        // Original code used closed intervals [uX, uZ] where uZ = uX + uWidth, so the button covered
        // uWidth + 1 pixels. With standard half-open Rect semantics [x, x+w), we store w + 1 to match.
        pButton.rect = new Recti(position.x() + frameRect.x(), position.y() + frameRect.y(),
                dimensions.w() + 1, dimensions.h() + 1);
        pButton.uButtonType = uButtonType;
        pButton.field_2C_is_pushed = false;
        pButton.uData = uData;
        pButton.msg = msg;
        pButton.msg_param = msg_param;
        pButton.action = action;
        pButton.label = label;
        Collections.addAll(pButton.vTextures, textures);

        vButtons.add(pButton);

        return pButton;
    }

    public GUIButton createButton(String id, Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param) {
        return createButton(id, position, dimensions, uButtonType, uData, msg, msg_param,
                InputAction.INPUT_ACTION_INVALID);
    }

    public GUIButton createButton(String id, Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param, InputAction action) {
        return createButton(id, position, dimensions, uButtonType, uData, msg, msg_param, action, "");
    }

    public GUIButton createButton(String id, Vec2i position, Sizei dimensions, ButtonType uButtonType, int uData,
                                  UIMessageType msg, int msg_param, InputAction action, String label,
                                  GraphicsImage... textures) {
        GUIButton result = createButton(position, dimensions, uButtonType, uData, msg, msg_param, action, label,
                textures);
        result.id = id;
        return result;
    }

    public void createCharacterButtons() {
        ButtonType character = ButtonType.BUTTON_TYPE_CHARACTER;
        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        Sizei portraitSize = new Sizei(63, 81);
        createButton("Game_Character1", new Vec2i(29, 383), portraitSize, character, 94, UIMSG_SelectCharacter, 0,
                InputAction.INPUT_ACTION_SELECT_CHAR_1); // buttons for portraits
        createButton("Game_Character2", new Vec2i(145, 383), portraitSize, character, 94, UIMSG_SelectCharacter, 1,
                InputAction.INPUT_ACTION_SELECT_CHAR_2);
        createButton("Game_Character3", new Vec2i(260, 383), portraitSize, character, 94, UIMSG_SelectCharacter, 2,
                InputAction.INPUT_ACTION_SELECT_CHAR_3);
        createButton("Game_Character4", new Vec2i(375, 383), portraitSize, character, 94, UIMSG_SelectCharacter, 3,
                InputAction.INPUT_ACTION_SELECT_CHAR_4);

        for (int i = 0; i < 4; ++i) // buttons for HP
            createButton(new Vec2i(pHealthBarPos[i], pHealthManaBarYPos), new Sizei(5, 49), normal,
                    UIMSG_ShowStatus_ManaHP.value(), UIMSG_0, i + 1);

        for (int i = 0; i < 4; ++i) // buttons for SP
            createButton(new Vec2i(pManaBarPos[i], pHealthManaBarYPos), new Sizei(5, 49), normal,
                    UIMSG_ShowStatus_ManaHP.value(), UIMSG_0, i + 1);
    }

    public boolean contains(int x, int y) {
        return frameRect.contains(new Vec2i(x, y));
    }

    public static void initializeGUI() {
        setUserInterface(PartyAlignment.PartyAlignment_Neutral);
        mainMenuUILoadFontsAndSomeStuff();
    }

    //----- (0044CE08) --------------------------------------------------------
    public static void drawText(GUIFont font, Vec2i position, Color color, String text, Recti frameRect) {
        drawText(font, position, color, text, frameRect, 0, colorTable.Black);
    }

    public static void drawText(GUIFont font, Vec2i position, Color color, String text, Recti frameRect, int maxY,
                                Color shadowColor) {
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_GUIWINDOW_DRAWTEXT, text);
        font.drawText(frameRect, position, color, text, maxY, shadowColor);
    }

    //----- (0044CB4F) --------------------------------------------------------
    public int drawTextInRect(GUIFont pFont, Vec2i position, Color uColor, String text, int rect_width,
                              int reverse_text) {
        return pFont.drawTextInRect(frameRect, position, uColor, text, rect_width, reverse_text);
    }

    //----- (0044D406) --------------------------------------------------------
    public static void drawTitleText(GUIFont pFont, int horizontalMargin, int verticalMargin, Color color,
                                     String text, int lineSpacing, Recti frameRect) {
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_GUIWINDOW_DRAWTEXT, text);
        int width = frameRect.w() - horizontalMargin;
        String resString = pFont.wrapText(text, frameRect.w(), horizontalMargin);
        int x = horizontalMargin + frameRect.x();
        int y = verticalMargin + frameRect.y();
        Color lastcolor = color;
        for (int start = 0, end; start < resString.length(); start = end + 1) {
            end = resString.indexOf('\n', start);
            if (end < 0)
                end = resString.length();
            String line = resString.substring(start, end);
            int x_offset = pFont.alignTextCenter(width, line);
            lastcolor = pFont.drawTextLine(line, lastcolor, color, new Vec2i(x + x_offset, y));
            y += pFont.getHeight() - lineSpacing;
        }
    }

    public static void drawFlashingInputCursor(int uX, int uY, GUIFont a2, Recti frameRect) {
        // TODO(pskelton): check tickcount usage here
        if (platform.tickCount() % 1000 > 500)
            drawText(a2, new Vec2i(uX, uY), colorTable.White, "_", frameRect);
    }

    //----- (004B1854) --------------------------------------------------------
    public static void drawShopsNextGenerationTimeString(org.jenroth.core.time.Duration time, Recti frameRect) {
        String str = makeDateTimeString(time);
        drawTitleText(assets.pFontArrus, 0,
                (212 - assets.pFontArrus.calcTextHeight(str, frameRect.w(), 0)) / 2 + 101, colorTable.PaleCanary,
                localization.str(LSTR_PLEASE_TRY_BACK_IN) + str, 3, frameRect);
    }

    /**
     * Draws a popup box with a centered hint.
     *
     * @param frameRect                     Box position and width. The height is used only if the hint is empty.
     * @param sHint                         Text to draw in the box.
     * @return                              The box, moved so that it stays on screen.
     */
    public static Recti drawMessageBox(Recti frameRect, String sHint) {
        // TODO(pskelton): Derived Messagebox types for different kinds of popup boxes
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_MESSAGE_BOX, sHint);

        Sizei renDims = render.getUiDimensions();

        Vec2i cursor = deps.mousePosition();
        int x = frameRect.x();
        int y = frameRect.y();
        if (x >= 0) {
            if (frameRect.w() + x > renDims.w()) {
                x = renDims.w() - frameRect.w();
                y = cursor.y() + 30;
            }
        } else {
            x = 0;
            y = cursor.y() + 30;
        }

        if (y >= 0) {
            if (y + frameRect.h() > renDims.h())
                y = cursor.y() - frameRect.h() - 30;
        } else {
            y = cursor.y() + 30;
        }
        if (y < 0)
            y = 0;
        if (x < 0)
            x = 0;

        Recti result = new Recti(x, y, frameRect.w(), frameRect.h());
        Recti current_window = new Recti(x + 12, y + 12, frameRect.w() - 28, frameRect.h() - 12);
        int uBoxHeight;
        if (!sHint.isEmpty()) {
            uBoxHeight = assets.pFontLucida.calcTextHeight(sHint, current_window.w(), 0) + 24;
        } else {
            uBoxHeight = frameRect.h();
        }
        if (uBoxHeight < 64)
            uBoxHeight = 64;
        if (uBoxHeight + y > 479)
            uBoxHeight = 479 - y;
        UIPopup.drawPopupWindow(x, y, frameRect.w(), uBoxHeight);
        if (!sHint.isEmpty()) {
            drawTitleText(assets.pFontLucida, 0,
                    (uBoxHeight - assets.pFontLucida.calcTextHeight(sHint, current_window.w(), 0)) / 2 - 14,
                    colorTable.White, sHint, 3, current_window);
        }
        return result;
    }

    /**
     * Draws the dialogue panel with background, e.g. for showing Arcomage rules in a tavern. Automatically switches
     * to smaller font if text is too tall.
     *
     * @param text                          Text to display in the panel. If empty, nothing is drawn.
     */
    public void drawDialoguePanel(String text) {
        if (text.isEmpty())
            return;

        int frameWidth = render != null ? render.getClassicViewport().w() : pViewport.w();
        int indent = 12;

        GUIFont font = assets.pFontArrus;
        int textHeight = font.calcTextHeight(text, frameWidth, indent) + 7;
        if (352 - textHeight < 8) {
            font = assets.pFontCreate;
            textHeight = font.calcTextHeight(text, frameWidth, indent) + 7;
        }

        int leatherWidth = ui_leather_mm7.width();
        render.drawQuad2D(ui_leather_mm7, new Recti(0, 0, leatherWidth, textHeight),
                new Recti(8, 352 - textHeight, leatherWidth, textHeight));
        render.drawQuad2D(_591428_endcap, new Vec2i(8, 347 - textHeight));
        drawText(font, new Vec2i(indent, 354 - textHeight), colorTable.White,
                font.wrapText(text, frameWidth, indent), frameRect);
    }

    public static void setCurrentMenuID(MenuType uMenu) {
        sCurrentMenuID = uMenu;
    }

    public static MenuType getCurrentMenuID() {
        return sCurrentMenuID;
    }

    public static boolean pauseGameDrawing() {
        if (current_screen_type != ScreenType.SCREEN_GAME &&
                current_screen_type != ScreenType.SCREEN_NPC_DIALOGUE &&
                current_screen_type != ScreenType.SCREEN_CHANGE_LOCATION) {
            if (current_screen_type == ScreenType.SCREEN_INPUT_BLV)
                return false; // uCurrentHouse_Animation;
            if (current_screen_type != ScreenType.SCREEN_BRANCHLESS_NPC_DIALOG)
                return true;
        }
        return false;
    }

    public static GUIButton guiHandleHotkey(PlatformKey hotkey) {
        for (GUIWindow pWindow : lWindowList) {
            for (GUIButton result : pWindow.vButtons) {
                if (result.action != InputAction.INPUT_ACTION_INVALID
                        && keyboardActionMapping.isBound(result.action, hotkey)) {
                    engine._messageQueue.addMessageCurrentFrame(result.msg, result.msg_param, 0);
                    return result;
                }
            }

            int width = render.getPresentDimensions().w();
            // TODO(captainurist): Sus. Comparing height to width?
            if (pWindow.frameRect.x() == 0 && pWindow.frameRect.y() == 0 &&
                    pWindow.frameRect.w() == width && pWindow.frameRect.h() == width) {
                break;
            }
        }
        return null;
    }

    public static String makeDateTimeString(org.jenroth.core.time.Duration time) {
        org.jenroth.core.time.CivilDuration d = time.toCivilDuration();

        StringBuilder str = new StringBuilder();
        if (d.days() != 0) {
            String day_str = localization.str(d.days() <= 1 ? LSTR_DAY_CAPITALIZED : LSTR_DAYS);
            str.append(Format.format("{} {} ", d.days(), day_str));
        }

        if (d.hours() != 0) {
            String hour_str = localization.str(d.hours() <= 1 ? LSTR_HOUR : LSTR_HOURS);
            str.append(Format.format("{} {} ", d.hours(), hour_str));
        }

        if (d.minutes() != 0 && d.days() == 0) {
            String minute_str = localization.str(d.minutes() <= 1 ? LSTR_MINUTE : LSTR_MINUTES);
            str.append(Format.format("{} {} ", d.minutes(), minute_str));
        }

        if (d.seconds() != 0 && d.hours() == 0 && d.days() == 0) {
            String seconds_str = localization.str(d.seconds() <= 1 ? LSTR_SECOND : LSTR_SECONDS);
            str.append(Format.format("{} {} ", d.seconds(), seconds_str));
        }

        if (!str.isEmpty() && str.charAt(str.length() - 1) == ' ')
            str.setLength(str.length() - 1);

        return str.toString();
    }

    public static void dialogueEnding() {
        speakingNpcId = 0;
        pDialogueWindow = release(pDialogueWindow);
        animTimer.setPaused(false);
        gameTimer.setPaused(false);
    }

    public static void guiUpdateWindows() {
        if (getCurrentMenuID() != MenuType.MENU_CREATEPARTY)
            deps.uiOnKeyDown(PlatformKey.KEY_PAGEDOWN); // hack to highlight dialog options under mouse cursor

        // should never activate this - gameui window should always be open
        assert !lWindowList.isEmpty();

        // New windows are pushed to the front, but should be drawn last.
        List<GUIWindow> tmpWindowList = new ArrayList<>(lWindowList);
        Collections.reverse(tmpWindowList);
        for (GUIWindow pWindow : tmpWindowList)
            pWindow.update();

        if (getCurrentMenuID() == MenuType.MENU_NONE)
            gameUIDrawFoodAndGold();

        if (isHoldingMouseRightButton())
            UIPopup.uiOnMouseRightClick(deps.mousePosition());
    }

    //----- (004226EF) --------------------------------------------------------
    private static PartyAlignment SetUserInterface_intAlign;

    public static void setUserInterface(PartyAlignment align) {
        // TODO(captainurist): function-local static, the applied alignment should live next to the UI skin it caches.
        if (SetUserInterface_intAlign == align)
            return;
        SetUserInterface_intAlign = align;

        setDefaultUiSkinColors();

        if (parchment == null)
            parchment = assets.getIcon("parchment");

        String suffix;
        String hudSuffix; // Neutral skin files without the .pcx extension have no suffix for some textures.
        if (align == PartyAlignment.PartyAlignment_Evil) {
            suffix = "C";
            hudSuffix = "-c";
            game_ui_statusbar = assets.getIcon("IB-Foot-c.pcx");
            uGameUIFontMain = colorTable.MediumRed;
            uGameUIFontShadow = colorTable.Diesel;
        } else if (align == PartyAlignment.PartyAlignment_Neutral) {
            suffix = "A";
            hudSuffix = "";
            game_ui_statusbar = assets.getIcon("IB-Foot-a.pcx");
            uGameUIFontMain = colorTable.Diesel;
            uGameUIFontShadow = colorTable.StarkWhite;
        } else {
            assert align == PartyAlignment.PartyAlignment_Good;
            suffix = "B";
            hudSuffix = "-b";
            game_ui_statusbar = assets.getIcon("IB-Foot-b.pcx");
            uGameUIFontMain = colorTable.MediumBlue;
            uGameUIFontShadow = colorTable.White;
        }
        String lower = suffix.toLowerCase(java.util.Locale.ROOT);

        game_ui_rightframe = assets.getIcon("ib-r-" + suffix + ".pcx");
        game_ui_bottomframe = assets.getIcon("ib-b-" + suffix + ".pcx");
        game_ui_topframe = assets.getIcon("ib-t-" + suffix + ".pcx");
        game_ui_leftframe = assets.getIcon("ib-l-" + suffix + ".pcx");

        game_ui_right_panel_frame = assets.getIcon("ib-mb-" + suffix);
        game_ui_minimap_frame = assets.getIcon("ib-autmask-" + lower);
        game_ui_minimap_compass = assets.getIcon("IB-COMP-" + suffix);

        game_ui_player_alert_green = assets.getIcon("IB-InitG-" + lower);
        game_ui_player_alert_yellow = assets.getIcon("IB-InitY-" + lower);
        game_ui_player_alert_red = assets.getIcon("IB-InitR-" + lower);

        ui_btn_npc_left = assets.getIcon("IB-NPCLD-" + suffix);
        ui_btn_npc_right = assets.getIcon("IB-NPCRD-" + suffix);
        game_ui_btn_zoomin = assets.getIcon("ib-autout-" + suffix);
        game_ui_btn_zoomout = assets.getIcon("ib-autin-" + suffix);
        game_ui_player_selection_frame = assets.getIcon("IB-selec-" + suffix);
        game_ui_btn_cast = assets.getIcon("ib-m1d-" + lower);
        game_ui_btn_rest = assets.getIcon("ib-m2d-" + lower);
        game_ui_btn_quickref = assets.getIcon("ib-m3d-" + lower);
        game_ui_btn_settings = assets.getIcon("ib-m4d-" + lower);
        ui_exit_cancel_button_background = assets.getIcon("ib-bcu-" + lower);

        game_ui_playerbuff_bless = assets.getIcon("isg-01-" + lower);
        game_ui_playerbuff_preservation = assets.getIcon("isg-02-" + lower);
        game_ui_playerbuff_hammerhands = assets.getIcon("isg-03-" + lower);
        game_ui_playerbuff_pain_reflection = assets.getIcon("isg-04-" + lower);

        game_ui_wizardEye = pIconsFrameTable.animationId("wizeye" + suffix);
        game_ui_torchLight = pIconsFrameTable.animationId("torch" + suffix);

        game_ui_evtnpc = assets.getIcon("evtnpc" + hudSuffix);
        ui_character_inventory_background = assets.getIcon("fr_inven" + hudSuffix);

        messagebox_corner_y = assets.getIcon("cornr_ll" + hudSuffix);
        messagebox_corner_w = assets.getIcon("cornr_lr" + hudSuffix);
        messagebox_corner_x = assets.getIcon("cornr_ul" + hudSuffix);
        messagebox_corner_z = assets.getIcon("cornr_ur" + hudSuffix);
        messagebox_border_bottom = assets.getIcon("edge_btm" + hudSuffix);
        messagebox_border_left = assets.getIcon("edge_lf" + hudSuffix);
        messagebox_border_right = assets.getIcon("edge_rt" + hudSuffix);
        messagebox_border_top = assets.getIcon("edge_top" + hudSuffix);
        _591428_endcap = assets.getIcon("endcap" + hudSuffix);

        uiCreate();
    }

    public static void drawBuffRemainingTimeString(int uY, Recti window,
                                                      org.jenroth.core.time.Duration remaining_time, GUIFont font) {
        drawText(font, new Vec2i(32, uY), colorTable.White, "\r020" + makeDateTimeString(remaining_time), window);
    }

    /**
     * @offset 0x4637E0
     */
    public static boolean isHoldingMouseRightButton() {
        return holdingMouseRightButton;
    }

    /**
     * @offset 0x417AD4
     */
    public static Color getSkillColor(CharacterClass uPlayerClass, Skill uPlayerSkillType, Mastery skill_mastery) {
        if (skillMaxMasteryPerClass.get(uPlayerClass).get(uPlayerSkillType).value() >= skill_mastery.value())
            return ui_character_skillinfo_can_learn;
        for (CharacterClass promotionClass : promotionsForClass(uPlayerClass))
            if (skillMaxMasteryPerClass.get(promotionClass).get(uPlayerSkillType).value() >= skill_mastery.value())
                return ui_character_skillinfo_can_learn_gm;
        return ui_character_skillinfo_cant_learn;
    }

    /**
     * @offset 0x495461
     */
    public static String buildDialogueString(String str, int uPlayerID, NPCData npc) {
        return buildDialogueString(str, uPlayerID, npc, null, HouseId.HOUSE_INVALID, ShopScreen.SHOP_SCREEN_INVALID,
                null);
    }

    public static String buildDialogueString(String str, int uPlayerID, NPCData npc, Item item, HouseId houseId,
                                             ShopScreen shop_screen) {
        return buildDialogueString(str, uPlayerID, npc, item, houseId, shop_screen, null);
    }

    public static String buildDialogueString(String str, int uPlayerID, NPCData npc, Item item, HouseId houseId,
                                             ShopScreen shop_screen, org.jenroth.core.time.Time a6) {
        String v1 = "";
        OeCharacter pPlayer = pParty.pCharacters[uPlayerID];
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < str.length(); ++i) {
            char c = str.charAt(i); // skip through string till we find insertion point
            if (c != '%') {
                result.append(c); // add char to result string
                continue;
            }

            int mask = 10 * (str.charAt(i + 1) - '0') + str.charAt(i + 2) - '0'; // what the gap needs filling with
            i += 2;

            switch (mask) {
                case 1 -> result.append(npc.name);
                case 2 -> {
                    result.append(pPlayer.name);
                    i += 2;
                }
                case 3, 4 -> result.append(v1);
                case 5 -> {
                    int hour = pParty.getPlayingTime().toCivilTime().hour();
                    if (hour >= 11 && hour < 20) {
                        result.append(localization.str(LSTR_DAY_LOWERCASE));
                    } else if (hour >= 5 && hour < 11) {
                        result.append(localization.str(LSTR_MORNING));
                    } else {
                        result.append(localization.str(LSTR_EVENING));
                    }
                    // TODO(captainurist): ^ and what about night?
                }
                case 6 -> result.append(localization.str(
                        pPlayer.uSex == Sex.SEX_FEMALE ? LSTR_LADY_LOWERCASE : LSTR_SIR_LOWERCASE));
                case 7 -> result.append(localization.str(
                        pPlayer.uSex == Sex.SEX_FEMALE ? LSTR_LADY_CAPITALIZED : LSTR_SIR_CAPITALIZED));
                case 8 -> {
                    // #mm6 remnant, this code simply won't work in mm7, relevant bits don't look like they are related
                    // to titles.
                    assert false;
                    List<AwardId> addressingBits = new ArrayList<>();
                    for (int bit : possibleAddressingAwardBits)
                        if (pPlayer._achievedAwardsBits.test(AwardId.of(bit)))
                            addressingBits.add(AwardId.of(bit));
                    if (!addressingBits.isEmpty()) {
                        AwardId currentAddressingAwardBit = addressingBits.get(vrng.random(addressingBits.size()));
                        result.append(pAwards.get(currentAddressingAwardBit).pText);
                    } else {
                        // #mm6 remnant, in mm7 that's a dialogue text for Thieves to Rogues promotion.
                        result.append(pNPCTopics[55].pText);
                    }
                }
                case 9 -> result.append(localization.str(npc.sex == Sex.SEX_FEMALE ? LSTR_HER : LSTR_HIS));
                case 10 -> result.append(localization.str(
                        pPlayer.uSex == Sex.SEX_FEMALE ? LSTR_LADY_CAPITALIZED : LSTR_LORD));
                case 11 -> result.append(getReputationString(pParty.getPartyReputation()));
                case 12 -> result.append(getReputationString(npc.rep));
                case 13 -> result.append(
                        pNPCStats.sub495366MispronounceName(pPlayer.name.charAt(0), pPlayer.uSex));
                case 14, 16 -> result.append(localization.str(npc.sex == Sex.SEX_FEMALE ? LSTR_SISTER : LSTR_BROTHER));
                case 15 -> result.append(localization.str(LSTR_DAUGHTER));
                case 17 -> { // hired npc text
                    long pay_percentage = pNPCStats.pProfessions.get(npc.profession).uHirePrice / 100;
                    if (pay_percentage == 0)
                        pay_percentage = 1;
                    v1 = Format.format("{}", pay_percentage);
                    result.append(v1);
                }
                case 18, 19, 20, 21, 22, 26 -> {
                    v1 = buildDialogueStringNumber(str, i + 1);
                    result.append(v1);
                }
                case 23 -> {
                    if (engine._currentLoadedMapId != org.jenroth.engine.MapId.MAP_INVALID) {
                        result.append(pMapTable.pInfos.get(engine._currentLoadedMapId).name);
                    } else {
                        result.append(localization.str(LSTR_UNKNOWN));
                    }
                }
                case 24 -> { // item name
                    v1 = Format.format("{::}{}\f00000\n", colorTable.PaleCanary.tag(), item.getDisplayName());
                    result.append(v1);
                }
                case 25 -> { // base prices
                    float priceMultiplier = houseTable.get(houseId).fPriceMultiplier;
                    int v29 = switch (shop_screen) {
                        case SHOP_SCREEN_INVALID -> {
                            assert false;
                            yield deps.baseItemBuyingPrice(item.getValue(), priceMultiplier);
                        }
                        case SHOP_SCREEN_BUY -> deps.baseItemBuyingPrice(item.getValue(), priceMultiplier);
                        case SHOP_SCREEN_SELL -> deps.baseItemSellingPrice(item.getValue(), priceMultiplier);
                        case SHOP_SCREEN_IDENTIFY -> deps.baseItemIdentifyPrice(priceMultiplier);
                        case SHOP_SCREEN_REPAIR -> deps.baseItemRepairPrice(item.getValue(), priceMultiplier);
                        case SHOP_SCREEN_SELL_FOR_CHEAP ->
                                deps.baseItemSellingPrice(item.getValue(), priceMultiplier) / 2;
                    };
                    v1 = Format.format("{}", v29);
                    result.append(v1);
                }
                case 27 -> { // actual price
                    float priceMultiplier = houseTable.get(houseId).fPriceMultiplier;
                    int v29 = deps.itemBuyingPriceForPlayer(pPlayer, item.getValue(), priceMultiplier);
                    if (shop_screen == ShopScreen.SHOP_SCREEN_SELL) {
                        v29 = deps.itemSellingPriceForPlayer(pPlayer, item, priceMultiplier);
                    } else if (shop_screen == ShopScreen.SHOP_SCREEN_IDENTIFY) {
                        v29 = deps.itemIdentificationPriceForPlayer(pPlayer, priceMultiplier);
                    } else if (shop_screen == ShopScreen.SHOP_SCREEN_REPAIR) {
                        v29 = deps.itemRepairPriceForPlayer(pPlayer, item.getValue(), priceMultiplier);
                    } else if (shop_screen == ShopScreen.SHOP_SCREEN_SELL_FOR_CHEAP) {
                        // TODO(captainurist): encapsulate this logic in PriceCalculator
                        v29 = deps.itemSellingPriceForPlayer(pPlayer, item, priceMultiplier) / 2;
                        if (v29 == 0) // cannot be 0
                            v29 = 1;
                    }
                    // Identification builds the price string inline, so %03 and %04 still expand to the previous value.
                    if (shop_screen == ShopScreen.SHOP_SCREEN_IDENTIFY) {
                        result.append(v29);
                    } else {
                        v1 = Format.format("{}", v29);
                        result.append(v1);
                    }
                }
                // shop type - blacksmith etc.
                case 28 -> result.append(houseTable.get(houseId).pProprieterTitle);
                case 29 -> { // identify cost
                    v1 = Format.format("{}", deps.itemIdentificationPriceForPlayer(pPlayer,
                            houseTable.get(houseId).fPriceMultiplier));
                    result.append(v1);
                }
                case 30 -> {
                    if (a6 == null) {
                        assert false; // should never get here?
                        break;
                    }
                    appendDate(result, a6);
                }
                case 31, 32, 33, 34 -> result.append(pParty.pCharacters[mask - 31].name);
                default -> {
                    if (mask <= 50 || mask > 70) {
                        v1 = buildDialogueStringNumber(str, i + 1);
                        result.append(v1);
                    } else {
                        appendDate(result, pParty.PartyTimes._s_times[mask - 51]);
                    }
                }
            }
        }

        return result.toString();
    }

    private static String buildDialogueStringNumber(String str, int pos) {
        String result = str.substring(pos, Math.min(pos + 2, str.length()));
        if (result.startsWith("0"))
            result = result.substring(1);
        return result;
    }

    private static void appendDate(StringBuilder result, org.jenroth.core.time.Time date) {
        org.jenroth.core.time.CivilTime time = date.toCivilTime();
        result.append(localization.format(LSTR_S_D_D, localization.monthName(time.month() - 1), time.day(),
                time.year()));
    }

    public static void mainMenuUILoadFontsAndSomeStuff() {
        if (assets.pFontArrus == null)
            assets.pFontArrus = GUIFont.loadFont("arrus.fnt");
        if (assets.pFontLucida == null)
            assets.pFontLucida = GUIFont.loadFont("lucida.fnt");
        if (assets.pFontCreate == null)
            assets.pFontCreate = GUIFont.loadFont("create.fnt");
        if (assets.pFontSmallnum == null)
            assets.pFontSmallnum = GUIFont.loadFont("smallnum.fnt");
        if (assets.pFontComic == null)
            assets.pFontComic = GUIFont.loadFont("comic.fnt");
    }

    private static void loadPartyBuffIcons() {
        for (int i = 0; i < 14; ++i)
            party_buff_icons[i] = assets.getImageBuff(Format.format("isn-{:02}", i + 1));

        uIconIdx_FlySpell = pIconsFrameTable.animationId("spell21");
        uIconIdx_WaterWalk = pIconsFrameTable.animationId("spell27");
    }

    public static void uiCreate() {
        for (int i = 0; i < 8; ++i)
            game_ui_minimap_dirs[i] = assets.getIcon("MAPDIR" + (i + 1));

        game_ui_bar_blue = assets.getIcon("ib-statB");
        game_ui_bar_green = assets.getIcon("ib-statG");
        game_ui_bar_yellow = assets.getIcon("ib-statY");
        game_ui_bar_red = assets.getIcon("ib-statR");
        game_ui_monster_hp_background = assets.getIcon("mhp_bg");
        game_ui_monster_hp_border_left = assets.getIcon("mhp_capl");
        game_ui_monster_hp_border_right = assets.getIcon("mhp_capr");
        game_ui_monster_hp_green = assets.getIcon("mhp_grn");
        game_ui_monster_hp_red = assets.getIcon("mhp_red");
        game_ui_monster_hp_yellow = assets.getIcon("mhp_yel");
        ui_leather_mm7 = assets.getIcon("LEATHER");
        ui_leather_mm6 = assets.getIcon("ibground");
        dialogue_ui_x_x_u = assets.getIcon("x_x_u");
        ui_buttdesc2 = assets.getIcon("BUTTESC2");
        dialogue_ui_x_ok_u = assets.getIcon("x_ok_u");
        ui_buttyes2 = assets.getIcon("BUTTYES2");

        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        InputAction invalid = InputAction.INPUT_ACTION_INVALID;
        pPrimaryWindow = replace(pPrimaryWindow,
                new GUIWindow(WindowType.WINDOW_GAME_UI, new Vec2i(0, 0), render.getRenderDimensions()));

        pPrimaryWindow.createCharacterButtons();

        game_ui_tome_quests = assets.getIcon("ib-td1-A");
        pBtn_Quests = pPrimaryWindow.createButton(new Vec2i(491, 353), game_ui_tome_quests.size(), normal, 0,
                UIMSG_OpenQuestBook, 0, InputAction.INPUT_ACTION_OPEN_QUESTS, localization.str(LSTR_CURRENT_QUESTS),
                game_ui_tome_quests);

        game_ui_tome_autonotes = assets.getIcon("ib-td2-A");
        pBtn_Autonotes = pPrimaryWindow.createButton(new Vec2i(527, 353), game_ui_tome_autonotes.size(), normal, 0,
                UIMSG_OpenAutonotes, 0, InputAction.INPUT_ACTION_OPEN_AUTONOTES, localization.str(LSTR_AUTO_NOTES),
                game_ui_tome_autonotes);

        game_ui_tome_maps = assets.getIcon("ib-td3-A");
        pBtn_Maps = pPrimaryWindow.createButton(new Vec2i(546, 353), game_ui_tome_maps.size(), normal, 0,
                UIMSG_OpenMapBook, 0, InputAction.INPUT_ACTION_OPEN_MAP, localization.str(LSTR_MAPS),
                game_ui_tome_maps);

        game_ui_tome_calendar = assets.getIcon("ib-td4-A");
        pBtn_Calendar = pPrimaryWindow.createButton(new Vec2i(570, 353), game_ui_tome_calendar.size(), normal, 0,
                UIMSG_OpenCalendar, 0, InputAction.INPUT_ACTION_OPEN_CALENDAR, localization.str(LSTR_CALENDAR),
                game_ui_tome_calendar);

        game_ui_tome_storyline = assets.getIcon("ib-td5-A");
        pBtn_History = pPrimaryWindow.createButton(new Vec2i(600, 361), game_ui_tome_storyline.size(), normal, 0,
                UIMSG_OpenHistoryBook, 0, InputAction.INPUT_ACTION_OPEN_HISTORY, localization.str(LSTR_HISTORY),
                game_ui_tome_storyline);

        bFlashAutonotesBook = false;
        bFlashQuestBook = false;
        bFlashHistoryBook = false;

        pBtn_ZoomIn = pPrimaryWindow.createButton(new Vec2i(519, 136), game_ui_btn_zoomin.size(), normal, 0,
                UIMSG_ClickZoomInBtn, 0, InputAction.INPUT_ACTION_ZOOM_IN, localization.str(LSTR_ZOOM_IN),
                game_ui_btn_zoomin);

        pBtn_ZoomOut = pPrimaryWindow.createButton(new Vec2i(574, 136), game_ui_btn_zoomout.size(), normal, 0,
                UIMSG_ClickZoomOutBtn, 0, InputAction.INPUT_ACTION_ZOOM_OUT, localization.str(LSTR_ZOOM_OUT),
                game_ui_btn_zoomout);

        pPrimaryWindow.createButton(new Vec2i(484, 15), new Sizei(138, 116), normal,
                UIMSG_ShowStatus_DateTime.value(), UIMSG_0, 0);
        pPrimaryWindow.createButton("Game_Hireling1", new Vec2i(491, 149), new Sizei(64, 74), normal, 0,
                UIMSG_StartHireling1Dialogue, 0, InputAction.INPUT_ACTION_SELECT_NPC_1);
        pPrimaryWindow.createButton("Game_Hireling2", new Vec2i(561, 149), new Sizei(64, 74), normal, 0,
                UIMSG_StartHireling2Dialogue, 0, InputAction.INPUT_ACTION_SELECT_NPC_2);
        pPrimaryWindow.createButton(new Vec2i(476, 322), new Sizei(77, 17), normal,
                UIMSG_ShowStatus_Food.value(), UIMSG_0, 0);
        pPrimaryWindow.createButton(new Vec2i(555, 322), new Sizei(77, 17), normal,
                UIMSG_ShowStatus_Funds.value(), UIMSG_0, 0);

        pBtn_CastSpell = pPrimaryWindow.createButton("Game_CastSpell", new Vec2i(476, 450), game_ui_btn_cast.size(),
                normal, 0, UIMSG_SpellBookWindow, 0, InputAction.INPUT_ACTION_OPEN_SPELLBOOK,
                localization.str(LSTR_CAST_SPELL), game_ui_btn_cast);
        pBtn_Rest = pPrimaryWindow.createButton("Game_Rest", new Vec2i(518, 450), game_ui_btn_rest.size(), normal, 0,
                UIMSG_RestWindow, 0, InputAction.INPUT_ACTION_REST, localization.str(LSTR_REST), game_ui_btn_rest);
        pBtn_QuickReference = pPrimaryWindow.createButton(new Vec2i(560, 450), game_ui_btn_quickref.size(), normal, 0,
                UIMSG_QuickReference, 0, InputAction.INPUT_ACTION_OPEN_QUICK_REFERENCE,
                localization.str(LSTR_QUICK_REFERENCE), game_ui_btn_quickref);
        pBtn_GameSettings = pPrimaryWindow.createButton(new Vec2i(602, 450), game_ui_btn_settings.size(), normal, 0,
                UIMSG_GameMenuButton, 0, invalid, localization.str(LSTR_GAME_OPTIONS), game_ui_btn_settings);
        pBtn_NPCLeft = pPrimaryWindow.createButton(new Vec2i(469, 178), ui_btn_npc_left.size(), normal, 0,
                UIMSG_ScrollNPCPanel, 0, invalid, "", ui_btn_npc_left);
        pBtn_NPCRight = pPrimaryWindow.createButton(new Vec2i(626, 178), ui_btn_npc_right.size(), normal, 0,
                UIMSG_ScrollNPCPanel, 1, invalid, "", ui_btn_npc_right);

        // Added last so floating HUD buttons in widescreen 1b intercept clicks before the 3D viewport.
        pPrimaryWindow.createButton("Game_Viewport", new Vec2i(7, 8), new Sizei(460, 343), normal, 0,
                UIMSG_MouseLeftClickInGame, 0);

        primaryButtonAnchors.clear();
        for (GUIButton btn : pPrimaryWindow.vButtons) {
            AnchorGroup group;
            if ("Game_Viewport".equals(btn.id)) {
                group = AnchorGroup.VIEWPORT;
            } else if (btn.rect.x() >= 468) {
                group = AnchorGroup.RIGHT_PANEL;
            } else {
                group = AnchorGroup.BOTTOM_BAR;
            }
            primaryButtonAnchors.add(new PrimaryButtonAnchor(btn, btn.rect, group));
        }
        syncPrimaryWindowLayout();

        loadPartyBuffIcons();
    }

    private enum AnchorGroup {
        VIEWPORT,
        BOTTOM_BAR,
        RIGHT_PANEL
    }

    private record PrimaryButtonAnchor(GUIButton button, Recti baseRect, AnchorGroup group) {}

    private static final List<PrimaryButtonAnchor> primaryButtonAnchors = new ArrayList<>();

    public static void syncPrimaryWindowLayout() {
        if (pPrimaryWindow == null || render == null)
            return;
        HudLayout hud = render.hudLayout();
        Sizei uiDims = render.getUiDimensions();
        pPrimaryWindow.frameRect = new Recti(new Vec2i(0, 0), uiDims);
        for (PrimaryButtonAnchor anchor : primaryButtonAnchors) {
            switch (anchor.group) {
                case VIEWPORT -> {
                    if (hud.floating()) {
                        anchor.button.rect = new Recti(0, 0, uiDims.w(), uiDims.h());
                    } else if (hud.widescreen()) {
                        anchor.button.rect = new Recti(anchor.baseRect.x(), anchor.baseRect.y(),
                                anchor.baseRect.w() + hud.rightShiftX(), anchor.baseRect.h());
                    } else {
                        anchor.button.rect = anchor.baseRect;
                    }
                }
                case BOTTOM_BAR -> anchor.button.rect = new Recti(
                        anchor.baseRect.x() + hud.bottomShiftX(), anchor.baseRect.y(),
                        anchor.baseRect.w(), anchor.baseRect.h());
                case RIGHT_PANEL -> anchor.button.rect = new Recti(
                        anchor.baseRect.x() + hud.rightShiftX(), anchor.baseRect.y(),
                        anchor.baseRect.w(), anchor.baseRect.h());
            }
        }
    }
}
