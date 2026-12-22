package org.jenroth.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.pPartyActionQueue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyAction;
import org.jenroth.engine.Timer;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;

public class KeyboardInputHandlerTest {
    private static final class FakeDeps implements KeyboardInputHandlerDeps {
        ScreenType screen = ScreenType.SCREEN_GAME;
        InputAction binding = InputAction.INPUT_ACTION_INVALID;
        final List<UIMessageType> messages = new ArrayList<>();

        @Override
        public ScreenType currentScreenType() {
            return screen;
        }

        @Override
        public InputAction currentlySelectedActionForBinding() {
            return binding;
        }

        @Override
        public void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
            messages.add(message);
        }

        @Override
        public TurnEngineStep turnStage() {
            return TurnEngineStep.TE_ATTACK;
        }
    }

    private final FakeDeps _deps = new FakeDeps();
    private final KeyboardController _controller = new KeyboardController();
    private final KeyboardControllerTest.QueueEventLoop _loop =
            new KeyboardControllerTest.QueueEventLoop(_controller);
    private Engine _oldEngine;
    private Party _oldParty;
    private Timer _oldTimer;
    private Mouse _oldMouse;
    private KeyboardActionMapping _mapping;
    private KeyboardInputHandler _handler;

    @BeforeEach
    public void setUp() {
        _oldEngine = Engine.engine;
        _oldParty = pParty;
        _oldTimer = Timer.gameTimer;
        _oldMouse = Mouse.mouse;

        Engine.engine = new Engine(new GameConfig());
        Engine.engine.config.settings.AlwaysRun.setValue(false);
        Party.pParty = new Party();
        pPartyActionQueue.Reset();
        Timer.gameTimer = new Timer();
        setPaused(false);
        Mouse.mouse = new Mouse(new MouseDeps() {});
        _mapping = new KeyboardActionMapping(Engine.engine.config);
        _handler = new KeyboardInputHandler(_controller, _mapping, _deps);
    }

    @AfterEach
    public void tearDown() {
        pPartyActionQueue.Reset();
        Engine.engine = _oldEngine;
        Party.pParty = _oldParty;
        Timer.gameTimer = _oldTimer;
        Mouse.mouse = _oldMouse;
    }

    private static void setPaused(boolean paused) {
        Timer.gameTimer.restore(paused, false, new Duration(), Duration.fromRealtimeMilliseconds(250),
                new Duration());
    }

    private void press(InputAction action) {
        _loop.push(PlatformEventType.EVENT_KEY_PRESS, _mapping.keyFor(action));
    }

    private void frame() {
        _controller.processMessages(null);
        _handler.GenerateInputActions();
    }

    private List<PartyAction> drainQueue() {
        List<PartyAction> result = new ArrayList<>();
        for (PartyAction action; (action = pPartyActionQueue.Next()) != PartyAction.PARTY_INVALID; )
            result.add(action);
        return result;
    }

    @Test
    public void heldMovementKeyMovesEveryFrameAndShiftRuns() {
        press(InputAction.INPUT_ACTION_MOVE_FORWARD);
        frame();
        frame();
        assertEquals(List.of(PartyAction.PARTY_WalkForward, PartyAction.PARTY_WalkForward), drainQueue());

        _loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_SHIFT);
        frame();
        assertEquals(List.of(PartyAction.PARTY_RunForward), drainQueue());

        Engine.engine.config.settings.AlwaysRun.setValue(true);
        frame();
        assertEquals(List.of(PartyAction.PARTY_WalkForward), drainQueue());
    }

    @Test
    public void noMovementOnTheMonstersTurn() {
        pParty.bTurnBasedModeOn = true;
        press(InputAction.INPUT_ACTION_MOVE_FORWARD);
        frame();
        assertEquals(List.of(), drainQueue());
    }

    @Test
    public void controlTurnsTurningIntoStrafing() {
        press(InputAction.INPUT_ACTION_TURN_LEFT);
        frame();
        _loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_CONTROL);
        frame();
        assertEquals(List.of(PartyAction.PARTY_TurnLeft, PartyAction.PARTY_StrafeLeft), drainQueue());
    }

    @Test
    public void heldKeyRepeatsAfterADelay() {
        press(InputAction.INPUT_ACTION_ATTACK);
        frame();
        assertEquals(1, _deps.messages.size());
        frame(); // 250ms held.
        assertEquals(1, _deps.messages.size());
        frame(); // 500ms held.
        frame();
        assertEquals(List.of(UIMessageType.UIMSG_Attack, UIMessageType.UIMSG_Attack, UIMessageType.UIMSG_Attack),
                _deps.messages);
    }

    @Test
    public void pausedGameOnlyTakesInteraction() {
        setPaused(true);
        press(InputAction.INPUT_ACTION_ATTACK);
        press(InputAction.INPUT_ACTION_MOVE_FORWARD);
        press(InputAction.INPUT_ACTION_INTERACT);
        frame();
        assertEquals(List.of(UIMessageType.UIMSG_Game_Action), _deps.messages);
        assertEquals(List.of(), drainQueue());
    }

    @Test
    public void textInput() {
        List<WindowInputStatus> statuses = new ArrayList<>();
        assertFalse(_handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'a'));

        _handler.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 3, statuses::add);
        _handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'a');
        _handler.ProcessTextInput(PlatformKey.KEY_SPACE, -1);
        _handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'b');
        _handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'c'); // Over the length limit.
        assertEquals("a b", _handler.GetTextInput());
        _handler.ProcessTextInput(PlatformKey.KEY_BACKSPACE, -1);
        assertTrue(_handler.ProcessTextInput(PlatformKey.KEY_RETURN, -1));
        assertEquals("a ", _handler.GetTextInput());
        assertFalse(_handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'd'));

        _handler.EndTextInput(status -> {}); // Another window.
        assertEquals("a ", _handler.GetTextInput());
        _handler.EndTextInput();
        assertEquals("", _handler.GetTextInput());
        assertEquals(List.of(WindowInputStatus.WINDOW_INPUT_IN_PROGRESS, WindowInputStatus.WINDOW_INPUT_CONFIRMED,
                WindowInputStatus.WINDOW_INPUT_NONE), statuses);
    }

    @Test
    public void numberInputTakesDigitsOnly() {
        _handler.StartTextInput(TextInputType.TEXT_INPUT_NUMBER, 10, null);
        for (char c : "1a 2".toCharArray())
            _handler.ProcessTextInput(c == ' ' ? PlatformKey.KEY_SPACE : PlatformKey.KEY_CHAR, c);
        assertEquals("12", _handler.GetTextInput());
    }

    @Test
    public void keyBindingTakesTheNextKey() {
        _deps.binding = InputAction.INPUT_ACTION_JUMP;
        assertTrue(_handler.ProcessTextInput(PlatformKey.KEY_CHAR, 'x'));
        assertEquals(PlatformKey.KEY_NONE, _handler.LastPressedKey());
        assertTrue(_handler.ProcessTextInput(PlatformKey.KEY_F5, -1));
        assertEquals(PlatformKey.KEY_F5, _handler.LastPressedKey());
    }
}
