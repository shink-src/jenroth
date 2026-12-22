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
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.PARTY_FLAG_2;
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

    private final KeyboardController _controller;
    private final KeyboardActionMapping _actionMapping;
    private final KeyboardInputHandlerDeps _deps;

    private PlatformKey _lastKeyPressed = PlatformKey.KEY_NONE;
    private Duration _keydelaytimer = new Duration();
    private int _maxInputStringLen = 0;
    private final StringBuilder _pressedKeysBuffer = new StringBuilder();
    private TextInputType _inputType = TextInputType.TEXT_INPUT_NONE;
    private TextInputTarget _window = null;

    public KeyboardInputHandler(KeyboardController controller, KeyboardActionMapping actionMapping) {
        this(controller, actionMapping, new KeyboardInputHandlerDeps() {});
    }

    public KeyboardInputHandler(KeyboardController controller, KeyboardActionMapping actionMapping,
            KeyboardInputHandlerDeps deps) {
        _controller = controller;
        _actionMapping = actionMapping;
        _deps = deps;
    }

    public boolean IsRunKeyToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean IsTurnStrafingToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL)
                || Mouse.mouse._mouseLook == Mouse.MouseLookState.Enabled;
    }

    public boolean IsStealingToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL);
    }

    public boolean IsTakeAllToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_CONTROL);
    }

    public boolean IsAdventurerBackcycleToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean IsSpellBackcycleToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public boolean IsCastOnClickToggled() {
        return _controller.isKeyDownThisFrame(PlatformKey.KEY_SHIFT);
    }

    public PlatformKey LastPressedKey() {
        return _lastKeyPressed;
    }

    //----- (0042FC4E) --------------------------------------------------------
    public void GenerateInputActions() {
        boolean running = engine.config.settings.AlwaysRun.value() != IsRunKeyToggled();
        pParty.uFlags2 = pParty.uFlags2.with(PARTY_FLAG_2.PARTY_FLAGS_2_RUNNING, running);

        generateActions(gameTimer.isPaused());
    }

    //----- (00459E5A) --------------------------------------------------------
    public void StartTextInput(TextInputType type, int maxStringLen, TextInputTarget window) {
        _pressedKeysBuffer.setLength(0);
        _inputType = type;

        _maxInputStringLen = maxStringLen;
        _window = window;

        if (window != null)
            window.setKeyboardInputStatus(WindowInputStatus.WINDOW_INPUT_IN_PROGRESS);
    }

    public void EndTextInput() {
        if (_window != null) {
            _window.setKeyboardInputStatus(WindowInputStatus.WINDOW_INPUT_NONE);
            _window = null;
        }

        _pressedKeysBuffer.setLength(0);
        _inputType = TextInputType.TEXT_INPUT_NONE;
    }

    /**
     * Ends text input, but only if it was started for the passed window. Windows that start text input call
     * this as they go away, so that the handler is never left pointing at a dead window.
     *
     * @param window                        Window that's going away.
     */
    public void EndTextInput(TextInputTarget window) {
        if (_window == window)
            EndTextInput();
    }

    //----- (00459F10) --------------------------------------------------------
    /**
     * @param key                           Pressed key, {@link PlatformKey#KEY_CHAR} for typed text.
     * @param c                             Typed character for {@link PlatformKey#KEY_CHAR}.
     * @return                              Whether the key was consumed.
     */
    public boolean ProcessTextInput(PlatformKey key, int c) {
        if (_deps.currentlySelectedActionForBinding() == InputAction.INPUT_ACTION_INVALID) {
            if (_inputType != TextInputType.TEXT_INPUT_TEXT && _inputType != TextInputType.TEXT_INPUT_NUMBER)
                return false;

            if (key == PlatformKey.KEY_BACKSPACE) {
                if (!_pressedKeysBuffer.isEmpty())
                    _pressedKeysBuffer.setLength(_pressedKeysBuffer.length() - 1);
            } else if (key == PlatformKey.KEY_RETURN) {
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_CONFIRMED);
            } else if (key == PlatformKey.KEY_ESCAPE) {
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_NONE);
            } else if (key == PlatformKey.KEY_SPACE && _pressedKeysBuffer.length() < _maxInputStringLen) {
                if (_inputType == TextInputType.TEXT_INPUT_TEXT)
                    _pressedKeysBuffer.append(' ');
            } else if (key == PlatformKey.KEY_CHAR && _pressedKeysBuffer.length() < _maxInputStringLen) {
                if (_inputType == TextInputType.TEXT_INPUT_TEXT) {
                    _pressedKeysBuffer.append((char) c);
                } else if (_inputType == TextInputType.TEXT_INPUT_NUMBER && c >= '0' && c <= '9') {
                    _pressedKeysBuffer.append((char) c);
                }
            }
        } else {
            if (key != PlatformKey.KEY_CHAR) {
                // we're setting key binding in options
                _lastKeyPressed = key;
                setWindowInputStatus(WindowInputStatus.WINDOW_INPUT_CONFIRMED);
            }
        }
        return true;
    }

    public String GetTextInput() {
        return _pressedKeysBuffer.toString();
    }

    public void SetTextInput(String text) {
        _pressedKeysBuffer.setLength(0);
        _pressedKeysBuffer.append(text);
    }

    //----- (00459ED1) --------------------------------------------------------
    private void setWindowInputStatus(WindowInputStatus status) {
        _inputType = TextInputType.TEXT_INPUT_NONE;
        if (_window != null)
            _window.setKeyboardInputStatus(status);
    }

    private void generateActions(boolean isPaused) {
        boolean resettimer = true;
        for (InputAction action : allInputActions()) {
            boolean isTriggered = false;
            for (PlatformKey key : new PlatformKey[] {_actionMapping.keyFor(action),
                    _actionMapping.gamepadKeyFor(action)}) {
                switch (triggerModeForInputAction(action)) {
                    case TRIGGER_ONCE -> isTriggered = _controller.isKeyPressedThisFrame(key);
                    case TRIGGER_CONTINUOUSLY -> isTriggered = _controller.isKeyDownThisFrame(key);
                    case TRIGGER_WITH_KEYREPEAT -> {
                        if (_controller.isKeyDownThisFrame(key)) {
                            if (_controller.isKeyPressedThisFrame(key)) {
                                isTriggered = true;
                            } else {
                                resettimer = false;
                            }
                            // Big delay after first press, then small delay for repeat.
                            if (_keydelaytimer.compareTo(DELAY_TOGGLE_TIME_FIRST) >= 0) {
                                isTriggered = true;
                                _keydelaytimer = _keydelaytimer.minus(DELAY_TOGGLE_TIME_PERIOD);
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
            _keydelaytimer = gameTimer.dt();
        } else if (_keydelaytimer.compareTo(DELAY_TOGGLE_TIME_FIRST) < 0) {
            _keydelaytimer = _keydelaytimer.plus(gameTimer.dt());
        }
    }

    private void processPausedAction(InputAction action) {
        switch (action) {
            case INPUT_ACTION_NEXT_CHAR:
                // TODO(Nik-RE-dev): why next frame?
                if (_deps.currentScreenType() != ScreenType.SCREEN_SPELL_BOOK)
                    _deps.addMessageNextFrame(UIMessageType.UIMSG_CycleCharacters, 0, 0);
                break;
            case INPUT_ACTION_INTERACT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME
                        || _deps.currentScreenType() == ScreenType.SCREEN_CHEST) {
                    _deps.addMessageCurrentFrame(UIMessageType.UIMSG_Game_Action, 0, 0);
                }
                break;
            default:
                break;
        }
    }

    private void processGameplayAction(InputAction action) {
        switch (action) {
            case INPUT_ACTION_MOVE_FORWARD:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyMove(isRunning() ? PartyAction.PARTY_RunForward : PartyAction.PARTY_WalkForward);
                break;

            case INPUT_ACTION_MOVE_BACKWARDS:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyMove(isRunning() ? PartyAction.PARTY_RunBackward : PartyAction.PARTY_WalkBackward);
                break;

            case INPUT_ACTION_STRAFE_LEFT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyStrafe(PartyAction.PARTY_StrafeLeft);
                break;

            case INPUT_ACTION_STRAFE_RIGHT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    partyStrafe(PartyAction.PARTY_StrafeRight);
                break;

            case INPUT_ACTION_TURN_LEFT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (IsTurnStrafingToggled()) {
                        if (!partyStrafe(PartyAction.PARTY_StrafeLeft))
                            break;
                    } else {
                        pPartyActionQueue.Add(isRunning()
                                ? PartyAction.PARTY_FastTurnLeft : PartyAction.PARTY_TurnLeft);
                    }

                    if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && _deps.isSnowing())
                        _deps.turnSnow(10);
                }
                break;

            case INPUT_ACTION_TURN_RIGHT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (IsTurnStrafingToggled()) {
                        if (!partyStrafe(PartyAction.PARTY_StrafeRight))
                            break;
                    } else {
                        pPartyActionQueue.Add(isRunning()
                                ? PartyAction.PARTY_FastTurnRight : PartyAction.PARTY_TurnRight);
                    }

                    if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && _deps.isSnowing())
                        _deps.turnSnow(-10);
                }
                break;

            case INPUT_ACTION_JUMP:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME && !pParty.bTurnBasedModeOn)
                    pPartyActionQueue.Add(PartyAction.PARTY_Jump);
                break;

            case INPUT_ACTION_YELL:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME && pParty.hasActiveCharacter()) {
                    pParty.yell();
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_YELL);
                }
                break;

            case INPUT_ACTION_PASS:
                if (_deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;
                if (pParty.bTurnBasedModeOn && _deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    _deps.finishTurnMovement();
                    break;
                }
                if (pParty.hasActiveCharacter()) {
                    if (!pParty.activeCharacter().timeToRecovery.isNonZero()) {
                        if (!pParty.bTurnBasedModeOn) {
                            pParty.activeCharacter().SetRecoveryTime(pParty.activeCharacter()
                                    .GetAttackRecoveryTime(false)
                                    .times(Mm7_data.debug_non_combat_recovery_mul * Mm7_data.flt_debugrecmod3));
                        }
                        _deps.cancelSpellCastInProgress();
                        _deps.applyPlayerAction();
                    }
                }
                break;

            case INPUT_ACTION_TOGGLE_TURN_BASED:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    if (pParty.bTurnBasedModeOn) {
                        if (_deps.turnStage() == TurnEngineStep.TE_MOVEMENT || _deps.isCharacterFirstInTurnQueue()) {
                            pParty.bTurnBasedModeOn = false;
                            _deps.endTurnEngine();
                        }
                    } else {
                        _deps.startTurnEngine();
                        pParty.bTurnBasedModeOn = true;
                    }
                }
                break;

            case INPUT_ACTION_QUICK_CAST:
                if (_deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;

                if (pParty.bTurnBasedModeOn && _deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    _deps.finishTurnMovement();
                    break;
                }

                if (!pParty.hasActiveCharacter())
                    break;

                if (pParty.activeCharacter().castableQuickSpell() == SpellId.SPELL_NONE || engine.IsUnderwater()) {
                    _deps.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
                } else {
                    // TODO(Nik-RE-dev): why next frame?
                    _deps.addMessageNextFrame(UIMessageType.UIMSG_CastQuickSpell, 0, 0);
                }
                break;

            case INPUT_ACTION_ATTACK:
                if (_deps.currentScreenType() != ScreenType.SCREEN_GAME)
                    break;

                if (pParty.bTurnBasedModeOn && _deps.turnStage() == TurnEngineStep.TE_MOVEMENT) {
                    _deps.finishTurnMovement();
                } else {
                    _deps.addMessageCurrentFrame(UIMessageType.UIMSG_Attack, 0, 0);
                }
                break;

            case INPUT_ACTION_INTERACT:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME) {
                    _deps.addMessageCurrentFrame(UIMessageType.UIMSG_Game_Action, 0, 0);
                    break;
                }

                if (_deps.currentScreenType() == ScreenType.SCREEN_NPC_DIALOGUE) {
                    _deps.clearMessages();
                    _deps.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
                }
                break;

            case INPUT_ACTION_NEXT_CHAR:
                // TODO(Nik-RE-dev): why next frame?
                if (_deps.currentScreenType() != ScreenType.SCREEN_SPELL_BOOK)
                    _deps.addMessageNextFrame(UIMessageType.UIMSG_CycleCharacters, 0, 0);
                break;

            case INPUT_ACTION_LOOK_UP:
                pPartyActionQueue.Add(PartyAction.PARTY_LookUp);
                break;

            case INPUT_ACTION_CENTER_VIEW:
                pPartyActionQueue.Add(PartyAction.PARTY_CenterView);
                break;

            case INPUT_ACTION_LOOK_DOWN:
                pPartyActionQueue.Add(PartyAction.PARTY_LookDown);
                break;

            case INPUT_ACTION_FLY_UP:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.Add(PartyAction.PARTY_FlyUp);
                break;

            case INPUT_ACTION_FLY_LAND:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.Add(PartyAction.PARTY_Land);
                break;

            case INPUT_ACTION_FLY_DOWN:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    pPartyActionQueue.Add(PartyAction.PARTY_FlyDown);
                break;

            case INPUT_ACTION_TOGGLE_ALWAYS_RUN:
                engine.config.settings.AlwaysRun.toggle();
                break;

            case INPUT_ACTION_OPEN_INVENTORY:
                if (_deps.currentScreenType() == ScreenType.SCREEN_GAME)
                    _deps.addMessageNextFrame(UIMessageType.UIMSG_OpenInventory, 0, 0);
                break;

            default:
                break;
        }
    }

    private static boolean isRunning() {
        return pParty.uFlags2.has(PARTY_FLAG_2.PARTY_FLAGS_2_RUNNING);
    }

    private boolean partyDoTurnBasedAwareAction(PartyAction action) {
        if (pParty.bTurnBasedModeOn) {
            if (_deps.turnStage() == TurnEngineStep.TE_WAIT
                    || _deps.turnStage() == TurnEngineStep.TE_ATTACK
                    || _deps.actionPointsLeft() <= 0) {
                return false;
            }

            _deps.spendActionPoints(26);
        }
        pPartyActionQueue.Add(action);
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
