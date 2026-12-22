package org.jenroth.io;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;

import org.jenroth.engine.ObjectType;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.turnengine.TurnEngineFlag;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.UIGame;

/**
 * The parts of the engine that {@link KeyboardInputHandler} calls into and that tests replace.
 */
public interface KeyboardInputHandlerDeps {
    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    default void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
        engine._messageQueue.addMessageCurrentFrame(message, param, param2);
    }

    default void addMessageNextFrame(UIMessageType message, int param, int param2) {
        engine._messageQueue.addMessageNextFrame(message, param, param2);
    }

    default void clearMessages() {
        engine._messageQueue.clear();
    }

    /**
     * @return                              Action the options screen is binding a key to, or
     *                                      {@link InputAction#INPUT_ACTION_INVALID}.
     */
    default InputAction currentlySelectedActionForBinding() {
        return UIGame.currently_selected_action_for_binding;
    }

    default TurnEngineStep turnStage() {
        return pTurnEngine.turn_stage;
    }

    default int actionPointsLeft() {
        return pTurnEngine.uActionPointsLeft;
    }

    default void spendActionPoints(int points) {
        pTurnEngine.uActionPointsLeft -= points;
    }

    /**
     * Ends the party's movement phase.
     */
    default void finishTurnMovement() {
        pTurnEngine.flags = pTurnEngine.flags.with(TurnEngineFlag.TE_FLAG_8_finished);
    }

    default void applyPlayerAction() {
        pTurnEngine.ApplyPlayerAction();
    }

    default boolean isCharacterFirstInTurnQueue() {
        return pTurnEngine.pQueue.get(0).uPackedID.type() == ObjectType.OBJECT_Character;
    }

    default void startTurnEngine() {
        pTurnEngine.Start();
    }

    default void endTurnEngine() {
        pTurnEngine.End(true);
    }

    default void cancelSpellCastInProgress() {
        CastSpellInfoHelpers.cancelSpellCastInProgress();
    }

    default boolean isSnowing() {
        return pWeather.bRenderSnow;
    }

    default void turnSnow(int delta) {
        pWeather.OnPlayerTurn(delta);
    }
}
