package org.jenroth.io;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.pPartyActionQueue;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.io.InputEnumFunctions.allInputActions;
import static org.jenroth.io.InputEnumFunctions.triggerModeForInputAction;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Mm7Data;
import org.jenroth.engine.PartyFlag2;
import org.jenroth.engine.PartyAction;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.platform.PlatformKey;

/**
 * Turns the keys held on the {@link KeyboardController} into party actions and GUI messages according to the
 * {@link KeyboardActionMapping}, and collects the text typed into a window.
 */
public class KeyboardInputHandler {
    /** A window that receives the text being typed. */
    public interface TextInputTarget {
        void setKeyboardInputStatus(WindowInputStatus status);
    }

    // Delayed keyrepeat registers after 500ms.
    private static final Duration DELAY_TOGGLE_TIME_FIRST = Duration.fromRealtimeMilliseconds(500);

    // Further keyrepeats happen every 1/15th of a second.
    private static final Duration DELAY_TOGGLE_TIME_PERIOD = Duration.fromRealtimeMilliseconds(67);

    public static KeyboardInputHandler keyboardInputHandler;

    private final KeyboardController controller;
    private final KeyboardActionMapping actionMapping;
    private final KeyboardInputHandlerDeps deps;

    private PlatformKey lastKeyPressed = PlatformKey.KEY_NONE;
    private Duration keydelaytimer = new Duration();
    private int maxInputStringLen = 0;
    private final StringBuilder pressedKeysBuffer = new StringBuilder();
    private TextInputType inputType = TextInputType.TEXT_INPUT_NONE;
    private TextInputTarget window = null;

    public KeyboardInputHandler(KeyboardController controller, KeyboardActionMapping actionMapping) {
        this(controller, actionMapping, new KeyboardInputHandlerDeps() {});
    }

    public KeyboardInputHandler(KeyboardController controller, KeyboardActionMapping actionMapping,
            KeyboardInputHandlerDeps deps) {
        this.controller = controller;
        this.actionMapping = actionMapping;
        this.deps = deps;
    }

    public boolean isRunKeyToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean isTurnStrafingToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL)
                || Mouse.mouse._mouseLook == Mouse.MouseLookState.Enabled;
    }

    public boolean isStealingToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL);
    }

    public boolean isTakeAllToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL);
    }

    public boolean isAdventurerBackcycleToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean isSpellBackcycleToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean isCastOnClickToggled() {
        return controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public PlatformKey lastPressedKey() {
        return lastKeyPressed;
    }

    //----- (0042FC4E) --------------------------------------------------------
    public void generateInputActions() {
        boolean running = engine.config.settings.AlwaysRun.value() != isRunKeyToggled();
        pParty.uFlags2 = pParty.uFlags2.with(PartyFlag2.PARTY_FLAGS_2_RUNNING, running);

        generateActions(gameTimer.isPaused());
    }

    //----- (00459E5A) --------------------------------------------------------
    public void startTextInput(TextInputType type, int maxStringLen, TextInputTarget window) {
        pressedKeysBuffer.setLength(0);
        inputType = type;

        maxInputStringLen = maxStringLen;
        this.window = window;

        if (window != null)
            window.setKeyboardInputStatus(WindowInputStatus.WINDOW_INPUT_IN_PROGRESS);
    }

    public void endTextInput() {
        if (window != null) {
            window.setKeyboardInputStatus(WindowInputStatus.WINDOW_INPUT_NONE);
            window = null;
        }

        pressedKeysBuffer.setLength(0);
        inputType = TextInputType.TEXT_INPUT_NONE;
    }

    /**
     * Ends text input, but only if it was started for the passed window. Windows that start text input call
     * this as they go away, so that the handler is never left pointing at a dead window.
     *
     * @param window                        Window that's going away.
     */
    public void endTextInput(TextInputTarget window) {
        if (this.window == window)
            endTextInput();
    }

    //----- (00459F10) --------------------------------------------------------
    /**
     * @param key                           Pressed key, {@link PlatformKey#KEY_CHAR} for typed text.
     * @param c                             Typed character for {@link PlatformKey#KEY_CHAR}.
     * @return                              Whether the key was consumed.
     */
    public boolean processTextInput(PlatformKey key, int c) {
        if (deps.currentlySelectedActionForBinding() == InputAction.INPUT_ACTION_INVALID) {
            if (inputType != TextInputType.TEXT_INPUT_TEXT && inputType != TextInputType.TEXT_INPUT_NUMBER)
                return false;

            if (key == PlatformKey.KEY_BACKSPACE) {
                if (!pressedKeysBuffer.isEmpty())
                    pressedKeysBuffer.setLength(pressedKeysBuffer.length() - 1);
            } else if (key == PlatformKey.KEY_RETURN) {
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_CONFIRMED);
            } else if (key == PlatformKey.KEY_ESCAPE) {
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_NONE);
            } else if (key == PlatformKey.KEY_SPACE && pressedKeysBuffer.length() < maxInputStringLen) {
                if (inputType == TextInputType.TEXT_INPUT_TEXT)
                    pressedKeysBuffer.append(' ');
            } else if (key == PlatformKey.KEY_CHAR && pressedKeysBuffer.length() < maxInputStringLen) {
                if (inputType == TextInputType.TEXT_INPUT_TEXT) {
                    pressedKeysBuffer.append((char) c);
                } else if (inputType == TextInputType.TEXT_INPUT_NUMBER && c >= '0' && c <= '9') {
                    pressedKeysBuffer.append((char) c);
                }
            }
        } else {
            if (key != PlatformKey.KEY_CHAR) {
                // we're setting key binding in options
                lastKeyPressed = key;
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_CONFIRMED);
            }
        }
        return true;
    }

    public String getTextInput() {
        return pressedKeysBuffer.toString();
    }

    public void setTextInput(String text) {
        pressedKeysBuffer.setLength(0);
        pressedKeysBuffer.append(text);
    }

    //----- (00459ED1) --------------------------------------------------------
    private void setWindowInputStatus(WindowInputStatus status) {
        inputType = TextInputType.TEXT_INPUT_NONE;
        if (window != null)
            window.setKeyboardInputStatus(status);
    }

    private void generateActions(boolean isPaused) {
        boolean resettimer = true;
        for (InputAction action : allInputActions()) {
            boolean isTriggered = false;
            for (PlatformKey key : new PlatformKey[] {actionMapping.keyFor(action),
                    actionMapping.gamepadKeyFor(action)}) {
                switch (triggerModeForInputAction(action)) {
                    case TRIGGER_ONCE -> isTriggered = controller.isKeyPressedThisFrame(key);
                    case TRIGGER_CONTINUOUSLY -> isTriggered = controller.isKeyDownThisFrame(key);
                    case TRIGGER_WITH_KEYREPEAT -> {
                        if (controller.isKeyDownThisFrame(key)) {
                            if (controller.isKeyPressedThisFrame(key)) {
                                isTriggered = true;
                            } else {
                                resettimer = false;
                            }
                            // Big delay after first press, then small delay for repeat.
                            if (keydelaytimer.compareTo(DELAY_TOGGLE_TIME_FIRST) >= 0) {
                                isTriggered = true;
                                keydelaytimer = keydelaytimer.minus(DELAY_TOGGLE_TIME_PERIOD);
                            }
                        }
                    }
                }

                if (isTriggered)
                    break;
            }

            if (isTriggered) {
                if (isPaused) {
                    processPausedAction(action);
                } else {
                    processGameplayAction(action);
                }
            }
        }

        if (resettimer) {
            keydelaytimer = gameTimer.dt();
        } else if (keydelaytimer.compareTo(DELAY_TOGGLE_TIME_FIRST) < 0) {
            keydelaytimer = keydelaytimer.plus(gameTimer.dt());
        }
    }

    private void processPausedAction(InputAction action) {
        switch (action) {
            case INPUT_ACTION_NEXT_CHAR:
                // TODO(Nik-RE-dev): why next frame?
                if (deps.currentScreenType() != ScreenType.SCREEN_SPELL_BOOK)
                    deps.addMessageNextFrame(UIMessageType.UIMSG_CycleCharacters, 0, 0);
                break;
            case INPUT_ACTION_INTERACT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME
                        || deps.currentScreenType() == ScreenType.SCREEN_CHEST) {
                    deps.addMessageCurrentFrame(UIMessageType.UIMSG_Game_Action, 0, 0);
                }
                break;
            default:
                break;
        }
    }

    private void processGameplayAction(InputAction action) {
        switch (action) {
            case INPUT_ACTION_MOVE_FORWARD:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyMove(isRunning() ? PartyAction.PARTY_RunForward : PartyAction.PARTY_WalkForward);
                break;

            case INPUT_ACTION_MOVE_BACKWARDS:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyMove(isRunning() ? PartyAction.PARTY_RunBackward : PartyAction.PARTY_WalkBackward);
                break;

            case INPUT_ACTION_STRAFE_LEFT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyStrafe(PartyAction.PARTY_StrafeLeft);
                break;

            case INPUT_ACTION_STRAFE_RIGHT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyStrafe(PartyAction.PARTY_StrafeRight);
                break;

            case INPUT_ACTION_TURN_LEFT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (isTurnStrafingToggled()) {
                        if (!partyStrafe(PartyAction.PARTY_StrafeLeft))
                            break;
                    } else {
                        pPartyActionQueue.add(isRunning()
                                ? PartyAction.PARTY_FastTurnLeft : PartyAction.PARTY_TurnLeft);
                    }

                    if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && deps.isSnowing())
                        deps.turnSnow(10);
                }
                break;

            case INPUT_ACTION_TURN_RIGHT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (isTurnStrafingToggled()) {
                        if (!partyStrafe(PartyAction.PARTY_StrafeRight))
                            break;
                    } else {
                        pPartyActionQueue.add(isRunning()
                                ? PartyAction.PARTY_FastTurnRight : PartyAction.PARTY_TurnRight);
                    }

                    if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && deps.isSnowing())
                        deps.turnSnow(-10);
                }
                break;

            case INPUT_ACTION_JUMP:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME && !pParty.bTurnBasedModeOn)
                    pPartyActionQueue.add(PartyAction.PARTY_Jump);
                break;

            case INPUT_ACTION_YELL:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME && pParty.hasActiveCharacter()) {
                    pParty.yell();
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_YELL);
                }
                break;

            case INPUT_ACTION_PASS:
                if (deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;
                if (pParty.bTurnBasedModeOn && deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    deps.finishTurnMovement();
                    break;
                }
                if (pParty.hasActiveCharacter()) {
                    if (!pParty.activeCharacter().timeToRecovery.isNonZero()) {
                        if (!pParty.bTurnBasedModeOn) {
                            pParty.activeCharacter().setRecoveryTime(pParty.activeCharacter()
                                    .getAttackRecoveryTime(false)
                                    .times(Mm7Data.debug_non_combat_recovery_mul * Mm7Data.flt_debugrecmod3));
                        }
                        deps.cancelSpellCastInProgress();
                        deps.applyPlayerAction();
                    }
                }
                break;

            case INPUT_ACTION_TOGGLE_TURN_BASED:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (pParty.bTurnBasedModeOn) {
                        if (deps.turnStage() == TurnEngineStep.TE_MOVEMENT || deps.isCharacterFirstInTurnQueue()) {
                            pParty.bTurnBasedModeOn = false;
                            deps.endTurnEngine();
                        }
                    } else {
                        deps.startTurnEngine();
                        pParty.bTurnBasedModeOn = true;
                    }
                }
                break;

            case INPUT_ACTION_QUICK_CAST:
                if (deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;

                if (pParty.bTurnBasedModeOn && deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    deps.finishTurnMovement();
                    break;
                }

                if (!pParty.hasActiveCharacter())
                    break;

                if (pParty.activeCharacter().castableQuickSpell() == SpellId.SPELL_NONE || engine.isUnderwater()) {
                    deps.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
                } else {
                    // TODO(Nik-RE-dev): why next frame?
                    deps.addMessageNextFrame(UIMessageType.UIMSG_CastQuickSpell, 0, 0);
                }
                break;

            case INPUT_ACTION_ATTACK:
                if (deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;

                if (pParty.bTurnBasedModeOn && deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    deps.finishTurnMovement();
                } else {
                    deps.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
                }
                break;

            case INPUT_ACTION_INTERACT:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    deps.addMessageCurrentFrame(UIMessageType.UIMSG_Game_Action, 0, 0);
                    break;
                }

                if (deps.currentScreenType() == ScreenType.SCREEN_NPC_DIALOGUE) {
                    deps.clearMessages();
                    deps.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
                }
                break;

            case INPUT_ACTION_NEXT_CHAR:
                // TODO(Nik-RE-dev): why next frame?
                if (deps.currentScreenType() != ScreenType.SCREEN_SPELL_BOOK)
                    deps.addMessageNextFrame(UIMessageType.UIMSG_CycleCharacters, 0, 0);
                break;

            case INPUT_ACTION_LOOK_UP:
                pPartyActionQueue.add(PartyAction.PARTY_LookUp);
                break;

            case INPUT_ACTION_CENTER_VIEW:
                pPartyActionQueue.add(PartyAction.PARTY_CenterView);
                break;

            case INPUT_ACTION_LOOK_DOWN:
                pPartyActionQueue.add(PartyAction.PARTY_LookDown);
                break;

            case INPUT_ACTION_FLY_UP:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.add(PartyAction.PARTY_FlyUp);
                break;

            case INPUT_ACTION_FLY_LAND:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.add(PartyAction.PARTY_Land);
                break;

            case INPUT_ACTION_FLY_DOWN:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.add(PartyAction.PARTY_FlyDown);
                break;

            case INPUT_ACTION_TOGGLE_ALWAYS_RUN:
                engine.config.settings.AlwaysRun.toggle();
                break;

            case INPUT_ACTION_OPEN_INVENTORY:
                if (deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    deps.addMessageNextFrame(UIMessageType.UIMSG_OpenInventory, 0, 0);
                break;

            default:
                break;
        }
    }

    private static boolean isRunning() {
        return pParty.uFlags2.has(PartyFlag2.PARTY_FLAGS_2_RUNNING);
    }

    private boolean partyDoTurnBasedAwareAction(PartyAction action) {
        if (pParty.bTurnBasedModeOn) {
            if (deps.turnStage() == TurnEngineStep.TE_WAIT
                    || deps.turnStage() == TurnEngineStep.TE_ATTACK
                    || deps.actionPointsLeft() <= 0) {
                return false;
            }

            deps.spendActionPoints(26);
        }
        pPartyActionQueue.add(action);
        return true;
    }

    private boolean partyStrafe(PartyAction direction) {
        if (direction != PartyAction.PARTY_StrafeLeft && direction != PartyAction.PARTY_StrafeRight)
            return false;

        return partyDoTurnBasedAwareAction(direction);
    }

    private boolean partyMove(PartyAction direction) {
        if (direction != PartyAction.PARTY_WalkForward && direction != PartyAction.PARTY_RunForward
                && direction != PartyAction.PARTY_WalkBackward && direction != PartyAction.PARTY_RunBackward) {
            return false;
        }

        return partyDoTurnBasedAwareAction(direction);
    }
}
