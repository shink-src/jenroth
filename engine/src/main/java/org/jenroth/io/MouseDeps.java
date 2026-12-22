package org.jenroth.io;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;

import java.util.List;

import org.jenroth.engine.Pid;
import org.jenroth.engine.evt.EvtOpcode;
import org.jenroth.engine.turnengine.TurnEngineFlag;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.UIPopup;
import org.jenroth.library.geometry.Vec2i;

/**
 * The parts of the engine that {@link Mouse} calls into and that tests replace.
 */
public interface MouseDeps {
    default Vec2i viewportCenter() {
        return pViewport.center();
    }

    default boolean viewportContains(Vec2i position) {
        return pViewport.contains(position);
    }

    default int windowCount() {
        return GUIWindow.lWindowList.size();
    }

    default boolean isOverlayOpen() {
        return engine.isOverlayOpen();
    }

    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    default MenuType currentMenuId() {
        return GUIWindow.GetCurrentMenuID();
    }

    default boolean isHoldingMouseRightButton() {
        return UIPopup.holdingMouseRightButton;
    }

    default boolean isWaitingForAnyKey() {
        return GUIWindow.pGUIWindow_BranchlessDialogue != null
                && GUIWindow.pGUIWindow_BranchlessDialogue.opcode() == EvtOpcode.EVENT_PressAnyKey;
    }

    /**
     * Advances the game over window, closing it once it's done.
     *
     * @return                              Whether there was a game over window.
     */
    default boolean clickGameOverWindow() {
        if (GUIWindow.pGameOverWindow == null)
            return false;
        if (GUIWindow.pGameOverWindow.toggleAndTestFinished())
            GUIWindow.pGameOverWindow = GUIWindow.release(GUIWindow.pGameOverWindow);
        return true;
    }

    /**
     * Presses the button of the topmost window under the cursor. Only the targeted spell window reacts while a
     * targeted spell is being cast.
     */
    default void clickGuiButtons(Vec2i position, boolean isDoubleClick) {
        List<GUIWindow> windows = GUIWindow.pGUIWindow_CastTargetedSpell != null
                ? List.of(GUIWindow.pGUIWindow_CastTargetedSpell) : GUIWindow.lWindowList;
        for (GUIWindow window : windows) {
            if (!window.Contains(position.x(), position.y()))
                continue;
            for (GUIButton button : window.vButtons) {
                boolean isHit = switch (button.uButtonType) {
                    case BUTTON_TYPE_NORMAL, BUTTON_TYPE_SKILLS -> button.Contains(position);
                    case BUTTON_TYPE_CHARACTER -> button.containsOval(position);
                    default -> false;
                };
                if (!isHit)
                    continue;
                button.field_2C_is_pushed = true;
                engine._messageQueue.clear();
                int param2 = button.uButtonType == ButtonType.BUTTON_TYPE_NORMAL && isDoubleClick ? 1 : 0;
                engine._messageQueue.addMessageCurrentFrame(button.msg, button.msg_param, param2);
                return;
            }
            return; // The topmost window under the cursor absorbs the click.
        }
    }

    default Pid pickMouseForInteraction() {
        return engine.PickMouseForInteraction().pid();
    }

    default void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
        engine._messageQueue.addMessageCurrentFrame(message, param, param2);
    }

    default TurnEngineStep turnStage() {
        return pTurnEngine.turn_stage;
    }

    /**
     * Ends the party's movement phase.
     */
    default void finishTurnMovement() {
        pTurnEngine.flags = pTurnEngine.flags.with(TurnEngineFlag.TE_FLAG_8_finished);
    }
}
