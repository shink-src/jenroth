package org.jenroth.application.gamestates;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Timer.gameTimer;

import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class LoadSlotState implements FsmState {
    private final GameStateDeps deps;
    private GameStateDeps.LoadWindow uiLoadSaveSlot;

    public LoadSlotState(GameStateDeps deps) {
        this.deps = deps;
    }

    @Override
    public FsmAction enter() {
        deps.setCurrentScreenType(ScreenType.SCREEN_LOADGAME);
        boolean isInGame = false;
        uiLoadSaveSlot = deps.createLoadWindow(isInGame);
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        while (deps.haveMessages()) {
            GameStateDeps.Message message = deps.popMessage();
            switch (message.type()) {
                case UIMSG_LoadGame -> {
                    if (!uiLoadSaveSlot.hasSelectedSlot())
                        break;
                    engine._pendingLoadFileName = uiLoadSaveSlot.selectedSlotFileName();
                    deps.setCurrentMenuId(MenuType.MENU_LoadingProcInMainMenu);
                    return FsmAction.transition("slotConfirmed");
                }
                case UIMSG_SelectLoadSlot -> uiLoadSaveSlot.slotClicked(message.param(), message.param2());
                case UIMSG_SaveLoadBtn -> uiLoadSaveSlot.loadButtonPressed();
                case UIMSG_DownArrow -> uiLoadSaveSlot.downArrowPressed();
                case UIMSG_ArrowUp -> uiLoadSaveSlot.upArrowPressed();
                case UIMSG_Cancel -> uiLoadSaveSlot.cancelButtonPressed();
                case UIMSG_Escape -> {
                    gameTimer.setPaused(false);
                    deps.setCurrentMenuId(MenuType.MENU_MAIN);
                    deps.setCurrentScreenType(ScreenType.SCREEN_GAME);
                    return FsmAction.transition("back");
                }
                case UIMSG_SaveLoadScroll -> uiLoadSaveSlot.scrollWithMouse(deps.mousePosition());
                case UIMSG_QuickLoad -> uiLoadSaveSlot.quickLoad();
                default -> {}
            }
        }

        return FsmAction.none();
    }

    @Override
    public void exit() {
        uiLoadSaveSlot.close();
        uiLoadSaveSlot = null;
    }
}
