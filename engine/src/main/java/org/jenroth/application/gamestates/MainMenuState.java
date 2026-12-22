package org.jenroth.application.gamestates;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.MM_DEBUG;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class MainMenuState implements FsmState, AutoCloseable {
    private final GameStateDeps _deps;
    private GameStateDeps.MainMenuWindow _mainMenuUI;

    public MainMenuState(GameStateDeps deps) {
        _deps = deps;
    }

    @Override
    public FsmAction enter() {
        pAudioPlayer.stopSounds();
        pAudioPlayer.MusicPlayTrack(MusicId.MUSIC_MAIN_MENU);

        _deps.setCurrentScreenType(ScreenType.SCREEN_GAME);

        _deps.closeBranchlessDialogue();

        _mainMenuUI = _deps.createMainMenuWindow();

        // In the future we won't need a concept of "CurrentMenuID" if all the states are managed inside an Fsm
        _deps.setCurrentMenuId(MenuType.MENU_MAIN);

        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        String transition = "";
        while (_deps.haveMessages()) {
            UIMessageType messageType = _deps.popMessage().type();

            _mainMenuUI.processMessage(messageType);

            switch (messageType) {
                case UIMSG_MainMenu_ShowPartyCreationWnd -> {
                    _deps.setCurrentMenuId(MenuType.MENU_NEWGAME);
                    transition = "newGame";
                }
                case UIMSG_MainMenu_ShowLoadWindow -> {
                    _deps.setCurrentMenuId(MenuType.MENU_SAVELOAD);
                    transition = "loadGame";
                }
                case UIMSG_ShowCredits -> {
                    _deps.setCurrentMenuId(MenuType.MENU_CREDITS);
                    transition = "credits";
                }
                case UIMSG_ExitToWindows -> {
                    _deps.setCurrentMenuId(MenuType.MENU_EXIT_GAME);
                    transition = "exitGame";
                }
                case UIMSG_QuickLoad -> {
                    String fileName = _deps.getCurrentQuickSave();
                    if (ufs.exists("saves/" + fileName)) {
                        pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                        engine._pendingLoadFileName = fileName;
                        _deps.setCurrentMenuId(MenuType.MENU_LoadingProcInMainMenu);
                        transition = "quickLoadGame";
                    } else {
                        MM_DEBUG("UIMSG_QuickLoad - No quick save could be found!");
                        pAudioPlayer.playUISound(SoundId.SOUND_error);
                    }
                }
                default -> {}
            }
        }

        if (!transition.isEmpty()) {
            // TODO(Gerark) Remove this GUI_UpdateWindows once we have a proper Retained Mode UI system.
            // Right now we're forced to call this to cause the proper removal of temporary "buttons"
            _deps.GUI_UpdateWindows();
            return FsmAction.transition(transition);
        }

        return FsmAction.none();
    }

    @Override
    public void exit() {
        close();
    }

    @Override
    public void close() {
        if (_mainMenuUI != null) {
            _mainMenuUI.close();
            _mainMenuUI = null;
        }
    }
}
