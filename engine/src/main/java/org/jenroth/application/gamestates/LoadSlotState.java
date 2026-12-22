package org.jenroth.application.gamestates;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Timer.gameTimer;

import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class LoadSlotState implements FsmState {
    private final GameStateDeps _deps;
    private GameStateDeps.LoadWindow _uiLoadSaveSlot;

    public LoadSlotState(GameStateDeps deps) {
        _deps = deps;
    }

    @Override
    public FsmAction enter() {
        _deps.setCurrentScreenType(ScreenType.SCREEN_LOADGAME);
        boolean isInGame = false;
        _uiLoadSaveSlot = _deps.createLoadWindow(isInGame);
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        while (_deps.haveMessages()) {
            GameStateDeps.Message message = _deps.popMessage();
            switch (message.type()) {
                case UIMSG_LoadGame -> {
                    if (!_uiLoadSaveSlot.hasSelectedSlot())
                        break;
                    engine._pendingLoadFileName = _uiLoadSaveSlot.selectedSlotFileName();
                    _deps.setCurrentMenuId(MenuType.MENU_LoadingProcInMainMenu);
                    return FsmAction.transition("slotConfirmed");
                }
                case UIMSG_SelectLoadSlot -> _uiLoadSaveSlot.slotClicked(message.param(), message.param2());
                case UIMSG_SaveLoadBtn -> _uiLoadSaveSlot.loadButtonPressed();
                case UIMSG_DownArrow -> _uiLoadSaveSlot.downArrowPressed();
                case UIMSG_ArrowUp -> _uiLoadSaveSlot.upArrowPressed();
                case UIMSG_Cancel -> _uiLoadSaveSlot.cancelButtonPressed();
                case UIMSG_Escape -> {
                    gameTimer.setPaused(false);
                    _deps.setCurrentMenuId(MenuType.MENU_MAIN);
                    _deps.setCurrentScreenType(ScreenType.SCREEN_GAME);
                    return FsmAction.transition("back");
                }
                case UIMSG_SaveLoadScroll -> _uiLoadSaveSlot.scrollWithMouse(_deps.mousePosition());
                case UIMSG_QuickLoad -> _uiLoadSaveSlot.quickLoad();
                default -> {}
            }
        }

        return FsmAction.none();
    }

    @Override
    public void exit() {
        _uiLoadSaveSlot.close();
        _uiLoadSaveSlot = null;
    }
}
