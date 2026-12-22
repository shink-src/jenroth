package org.jenroth.application;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.Mm7_data.KeyboardPageNum;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtnArrowUp;
import static org.jenroth.gui.GUIButton.pBtnCancel;
import static org.jenroth.gui.GUIButton.pBtnDownArrow;
import static org.jenroth.gui.GUIButton.pBtnLoadSlot;
import static org.jenroth.gui.GUIButton.pBtn_SliderLeft;
import static org.jenroth.gui.GUIButton.pBtn_SliderRight;
import static org.jenroth.gui.ui.UIGame.GameUI_WritePointedObjectStatusString;
import static org.jenroth.gui.ui.UIGame.curr_key_map;
import static org.jenroth.gui.ui.UIGame.currently_selected_action_for_binding;
import static org.jenroth.gui.ui.UIGame.gamma_preview_image;
import static org.jenroth.gui.ui.UIGame.key_map_conflicted;
import static org.jenroth.gui.ui.UISaveLoad.saveLoadMenu;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;
import static org.jenroth.io.KeyboardInputHandler.keyboardInputHandler;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.GUIMessageQueue.GUIMessage;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.gui.OnCancel;
import org.jenroth.gui.OnSaveLoad;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.ui.GUIWindow_GameKeyBindings;
import org.jenroth.gui.ui.GUIWindow_GameMenu;
import org.jenroth.gui.ui.GUIWindow_GameOptions;
import org.jenroth.gui.ui.GUIWindow_GameVideoOptions;
import org.jenroth.gui.ui.GUIWindow_Load;
import org.jenroth.gui.ui.GUIWindow_Save;
import org.jenroth.gui.ui.GUIWindow_SaveLoad;
import org.jenroth.io.InputAction;
import org.jenroth.io.KeybindingsQuery;
import org.jenroth.io.TextInputType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

/**
 * The in-game menu and its save, load and options screens.
 */
public final class GameMenu {
    enum ConfirmationState {
        CONFIRM_NONE,
        CONFIRM_NEW_GAME,
        CONFIRM_QUIT
    }

    static ConfirmationState confirmationState = ConfirmationState.CONFIRM_NONE;

    public static void Game_StartNewGameWhilePlaying(boolean force_start) {
        if (confirmationState == ConfirmationState.CONFIRM_NEW_GAME || force_start) {
            engine._messageQueue.clear();
            uGameState = GameState.GAME_STATE_NEWGAME_OUT_GAMEMENU;
            GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
            engine._statusBar.clearAll();
        } else {
            engine._statusBar.setEvent(LstrId.LSTR_ARE_YOU_SURE_CLICK_AGAIN_TO_START_A_NEW);
            pAudioPlayer.playUISound(SoundId.SOUND_quest);
            confirmationState = ConfirmationState.CONFIRM_NEW_GAME;
        }
    }

    public static void Game_QuitGameWhilePlaying(boolean force_quit) {
        if (confirmationState == ConfirmationState.CONFIRM_QUIT || force_quit) {
            engine._messageQueue.clear();
            GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
            pAudioPlayer.stopSounds();
            pAudioPlayer.playUISound(SoundId.SOUND_WoodDoorClosing);
            uGameState = GameState.GAME_STATE_GAME_QUITTING_TO_MAIN_MENU;
            engine._statusBar.clearAll();
        } else {
            engine._statusBar.setEvent(LstrId.LSTR_ARE_YOU_SURE_CLICK_AGAIN_TO_QUIT);
            pAudioPlayer.playUISound(SoundId.SOUND_quest);
            confirmationState = ConfirmationState.CONFIRM_QUIT;
        }
    }

    public static void Game_OpenLoadGameDialog() {
        engine._messageQueue.clear();
        engine._statusBar.clearEvent();
        GUIWindow.current_screen_type = ScreenType.SCREEN_LOADGAME;
        setCurrentMenu(new GUIWindow_Load(true));
    }

    private static void setCurrentMenu(GUIWindow window) {
        GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.replace(GUIWindow.pGUIWindow_CurrentMenu, window);
    }

    public void EventLoop() {
        while (engine._messageQueue.haveMessages()) {
            GUIMessage message = engine._messageQueue.popMessage();
            int param = message.param();
            int param2 = message.param2();

            switch (message.type()) {
                case UIMSG_StartNewGame -> Game_StartNewGameWhilePlaying(param != 0);
                case UIMSG_Quit -> Game_QuitGameWhilePlaying(param != 0);
                case UIMSG_Game_OpenLoadGameDialog -> Game_OpenLoadGameDialog();

                case UIMSG_ArrowUp -> {
                    saveLoadMenu().scrollUp();
                    new OnButtonClick(new Vec2i(215, 199), new Sizei(17, 17), pBtnArrowUp);
                }
                case UIMSG_DownArrow -> {
                    saveLoadMenu().scrollDown();
                    new OnButtonClick(new Vec2i(215, 323), new Sizei(17, 17), pBtnDownArrow);
                }
                case UIMSG_Cancel -> new OnCancel(new Vec2i(350, 302), new Sizei(106, 42), pBtnCancel);
                case UIMSG_SaveLoadBtn -> new OnSaveLoad(new Vec2i(241, 302), new Sizei(106, 42), pBtnLoadSlot);
                case UIMSG_SelectLoadSlot -> saveLoadMenu().slotClicked(param, param2 != 0);
                case UIMSG_LoadGame -> {
                    if (saveLoadMenu().hasSelectedSlot()) {
                        SaveLoad.loadGame(saveLoadMenu().selectedSlot().fileName);
                        uGameState = GameState.GAME_STATE_LOADING_GAME;
                    }
                }
                case UIMSG_SaveGame -> saveSelectedSlot();
                case UIMSG_Game_OpenSaveGameDialog -> {
                    if (engine._currentLoadedMapId == MapId.MAP_ARENA) {
                        engine._statusBar.setEvent(LstrId.LSTR_NO_SAVING_IN_THE_ARENA);
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                    } else {
                        engine._statusBar.clearEvent();
                        GUIWindow.current_screen_type = ScreenType.SCREEN_SAVEGAME;
                        setCurrentMenu(new GUIWindow_Save());
                    }
                }
                case UIMSG_SaveLoadScroll -> saveLoadMenu().scrollWithMouse(mouse.position());
                case UIMSG_Game_OpenOptionsDialog -> {
                    engine._messageQueue.clear();
                    setCurrentMenu(new GUIWindow_GameOptions());
                    GUIWindow.current_screen_type = ScreenType.SCREEN_OPTIONS;
                }
                case UIMSG_OpenKeyMappingOptions -> {
                    engine._messageQueue.clear();
                    setCurrentMenu(new GUIWindow_GameKeyBindings());
                    GUIWindow.current_screen_type = ScreenType.SCREEN_KEYBOARD_OPTIONS;
                }
                case UIMSG_ChangeKeyButton -> {
                    if (currently_selected_action_for_binding != InputAction.INPUT_ACTION_INVALID) {
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                    } else {
                        int action = KeyboardPageNum != 1 ? param + 14 : param;
                        currently_selected_action_for_binding = InputAction.of(action);
                        keyboardInputHandler.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 1,
                                GUIWindow.pGUIWindow_CurrentMenu);
                    }
                }
                case UIMSG_ResetKeyMapping -> {
                    curr_key_map = keyboardActionMapping.defaultKeybindings(KeybindingsQuery.KEYBINDINGS_CONFIGURABLE);
                    keyboardActionMapping.applyKeybindings(curr_key_map);
                    key_map_conflicted.clear();
                    pAudioPlayer.playUISound(SoundId.SOUND_chimes);
                }
                case UIMSG_SelectKeyPage1 -> KeyboardPageNum = 1;
                case UIMSG_SelectKeyPage2 -> KeyboardPageNum = 2;
                case UIMSG_OpenVideoOptions -> {
                    engine._messageQueue.clear();
                    setCurrentMenu(new GUIWindow_GameVideoOptions());
                    GUIWindow.current_screen_type = ScreenType.SCREEN_VIDEO_OPTIONS;
                }
                case UIMSG_ChangeGammaLevel -> {
                    int level = slider(param, engine.config.graphics.Gamma.value(), 21, 213, 161, 42);
                    engine.config.graphics.Gamma.setValue(level);
                    pAudioPlayer.playUISound(SoundId.SOUND_ClickMovingSelector);
                    makeGammaPreview();
                }
                case UIMSG_ToggleBloodsplats -> engine.config.graphics.BloodSplats.toggle();
                case UIMSG_ToggleColoredLights -> engine.config.graphics.ColoredLights.toggle();
                case UIMSG_ToggleTint -> engine.config.graphics.Tinting.toggle();
                case UIMSG_ChangeMusicVolume -> {
                    int level = slider(param, engine.config.settings.MusicLevel.value(), 243, 435, 216, 263);
                    engine.config.settings.MusicLevel.setValue(level);
                    pAudioPlayer.SetMusicVolume(engine.config.settings.MusicLevel.value());
                    pAudioPlayer.playSound(SoundId.SOUND_hurp, SoundPlaybackMode.SOUND_MODE_MUSIC);
                }
                case UIMSG_ChangeSoundVolume -> {
                    int level = slider(param, engine.config.settings.SoundLevel.value(), 243, 435, 162, 263);
                    engine.config.settings.SoundLevel.setValue(level);
                    pAudioPlayer.SetMasterVolume(engine.config.settings.SoundLevel.value());
                    pAudioPlayer.playExclusiveSound(SoundId.SOUND_church);
                }
                case UIMSG_ToggleFlipOnExit -> engine.config.settings.FlipOnExit.toggle();
                case UIMSG_ToggleAlwaysRun -> engine.config.settings.AlwaysRun.toggle();
                case UIMSG_ToggleWalkSound -> engine.config.settings.WalkSound.toggle();
                case UIMSG_ToggleShowDamage -> engine.config.settings.ShowHits.toggle();
                case UIMSG_ChangeVoiceVolume -> {
                    int level = slider(param, engine.config.settings.VoiceLevel.value(), 243, 435, 270, 263);
                    engine.config.settings.VoiceLevel.setValue(level);
                    pAudioPlayer.SetVoiceVolume(engine.config.settings.VoiceLevel.value());
                    if (engine.config.settings.VoiceLevel.value() > 0) {
                        pAudioPlayer.playSound(SoundId.SOUND_hf445a, SoundPlaybackMode.SOUND_MODE_SPEECH);
                    }
                }
                case UIMSG_SetTurnSpeed -> {
                    if (param != 0)
                        pParty._viewYaw = param * pParty._viewYaw / param;
                    engine.config.settings.TurnSpeed.setValue(param);
                }
                case UIMSG_SetGraphicsMode -> throw new AssertionError("Graphics mode was removed");
                case UIMSG_GameMenu_ReturnToGame -> {
                    gameTimer.setPaused(false);
                    GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
                }
                case UIMSG_Escape -> onEscape();
                case UIMSG_QuickLoad -> SaveLoad.quickLoadGame();
                default -> {}
            }
        }
    }

    private void onEscape() {
        confirmationState = ConfirmationState.CONFIRM_NONE;

        switch (GUIWindow.current_screen_type) {
            case SCREEN_MENU -> {
                gameTimer.setPaused(false);
                GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
                return;
            }
            case SCREEN_SAVEGAME, SCREEN_LOADGAME, SCREEN_OPTIONS, SCREEN_VIDEO_OPTIONS -> {}
            case SCREEN_KEYBOARD_OPTIONS -> {
                if (!key_map_conflicted.isEmpty()) {
                    pAudioPlayer.playUISound(SoundId.SOUND_error);
                    return; // All key conflicts must be solved before leaving.
                }
                keyboardActionMapping.applyKeybindings(curr_key_map);
            }
            default -> {
                return;
            }
        }
        GUIWindow.current_screen_type = ScreenType.SCREEN_MENU;
        setCurrentMenu(new GUIWindow_GameMenu());
    }

    private void saveSelectedSlot() {
        pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        GUIWindow_SaveLoad menu = saveLoadMenu();
        if (GUIWindow.pGUIWindow_CurrentMenu.keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS) {
            if (keyboardInputHandler.GetTextInput().isEmpty())
                return; // Saves need a name, keep the input open.
            menu.setSelectedSlotName(keyboardInputHandler.GetTextInput());
            keyboardInputHandler.EndTextInput();
        } else if (menu.selectedSlot().fileName.isEmpty() && menu.selectedSlot().header.name.isEmpty()) {
            // Don't just save into the new save slot, ask for the save name first.
            keyboardInputHandler.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 19, GUIWindow.pGUIWindow_CurrentMenu);
            return;
        }
        SaveLoad.doSavegame(menu.selectedSlot().fileName, menu.selectedSlot().header.name);
    }

    /**
     * @param param                         4 for the left arrow, 5 for the right one, anything else for a click on
     *                                      the slider itself.
     * @param level                         Current level.
     * @param leftX                         X coordinate of the left arrow.
     * @param rightX                        X coordinate of the right arrow.
     * @param y                             Y coordinate of the arrows.
     * @param trackX                        X coordinate where the slider starts.
     * @return                              New level.
     */
    private static int slider(int param, int level, int leftX, int rightX, int y, int trackX) {
        if (param == 4) {
            new OnButtonClick(new Vec2i(leftX, y), new Sizei(0, 0), pBtn_SliderLeft, "", false);
            return level - 1;
        }
        if (param == 5) {
            new OnButtonClick(new Vec2i(rightX, y), new Sizei(0, 0), pBtn_SliderRight, "", false);
            return level + 1;
        }
        return (mouse.position().x() - trackX) / 17;
    }

    public void MenuLoop() {
        gameTimer.setPaused(true);
        GUIWindow.current_screen_type = ScreenType.SCREEN_MENU;

        setCurrentMenu(new GUIWindow_GameMenu());
        confirmationState = ConfirmationState.CONFIRM_NONE;

        makeGammaPreview();

        pParty.resetCharacterEmotions();

        while (uGameState == GameState.GAME_STATE_PLAYING && isMenuScreen(GUIWindow.current_screen_type)) {
            EngineGlobals.messageLoopWithWait();

            GameUI_WritePointedObjectStatusString();
            render.BeginScene2D();
            engine.DrawGUI();
            GUIWindow.GUI_UpdateWindows();
            engine._statusBar.draw();
            mouse.DrawCursor();
            render.Present();

            EventLoop();
        }

        GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);

        releaseGammaPreview();
    }

    private static void makeGammaPreview() {
        releaseGammaPreview();
        gamma_preview_image = GraphicsImage.Create(render.MakeViewportScreenshot(155, 117));
    }

    private static void releaseGammaPreview() {
        if (gamma_preview_image != null) {
            gamma_preview_image.close();
            gamma_preview_image = null;
        }
    }

    private static boolean isMenuScreen(ScreenType screen) {
        return switch (screen) {
            case SCREEN_MENU, SCREEN_SAVEGAME, SCREEN_LOADGAME, SCREEN_OPTIONS, SCREEN_VIDEO_OPTIONS,
                    SCREEN_KEYBOARD_OPTIONS -> true;
            default -> false;
        };
    }
}
