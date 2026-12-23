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

    private final FakeDeps deps = new FakeDeps();
    private final KeyboardController controller = new KeyboardController();
    private final KeyboardControllerTest.QueueEventLoop loop =
            new KeyboardControllerTest.QueueEventLoop(controller);
    private Engine oldEngine;
    private Party oldParty;
    private Timer oldTimer;
    private Mouse oldMouse;
    private KeyboardActionMapping mapping;
    private KeyboardInputHandler handler;

    @BeforeEach
    public void setUp() {
        oldEngine = Engine.engine;
        oldParty = pParty;
        oldTimer = Timer.gameTimer;
        oldMouse = Mouse.mouse;

        Engine.engine = new Engine(new GameConfig());
        Engine.engine.config.settings.AlwaysRun.setValue(false);
        Party.pParty = new Party();
        pPartyActionQueue.reset();
        Timer.gameTimer = new Timer();
        setPaused(false);
        Mouse.mouse = new Mouse(new MouseDeps() {});
        mapping = new KeyboardActionMapping(Engine.engine.config);
        handler = new KeyboardInputHandler(controller, mapping, deps);
    }

    @AfterEach
    public void tearDown() {
        pPartyActionQueue.reset();
        Engine.engine = oldEngine;
        Party.pParty = oldParty;
        Timer.gameTimer = oldTimer;
        Mouse.mouse = oldMouse;
    }

    private static void setPaused(boolean paused) {
        Timer.gameTimer.restore(paused, false, new Duration(), Duration.fromRealtimeMilliseconds(250),
                new Duration());
    }

    private void press(InputAction action) {
        loop.push(PlatformEventType.EVENT_KEY_PRESS, mapping.keyFor(action));
    }

    private void frame() {
        controller.processMessages(null);
        handler.generateInputActions();
    }

    private List<PartyAction> drainQueue() {
        List<PartyAction> result = new ArrayList<>();
        for (PartyAction action; (action = pPartyActionQueue.next()) != PartyAction.PARTY_INVALID; )
            result.add(action);
        return result;
    }

    @Test
    public void heldMovementKeyMovesEveryFrameAndShiftRuns() {
        press(InputAction.INPUT_ACTION_MOVE_FORWARD);
        frame();
        frame();
        assertEquals(List.of(PartyAction.PARTY_WalkForward, PartyAction.PARTY_WalkForward), drainQueue());

        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_SHIFT);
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
        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_CONTROL);
        frame();
        assertEquals(List.of(PartyAction.PARTY_TurnLeft, PartyAction.PARTY_StrafeLeft), drainQueue());
    }

    @Test
    public void heldKeyRepeatsAfterADelay() {
        press(InputAction.INPUT_ACTION_ATTACK);
        frame();
        assertEquals(1, deps.messages.size());
        frame(); // 250ms held.
        assertEquals(1, deps.messages.size());
        frame(); // 500ms held.
        frame();
        assertEquals(List.of(UIMessageType.UIMSG_Attack, UIMessageType.UIMSG_Attack, UIMessageType.UIMSG_Attack),
                deps.messages);
    }

    @Test
    public void pausedGameOnlyTakesInteraction() {
        setPaused(true);
        press(InputAction.INPUT_ACTION_ATTACK);
        press(InputAction.INPUT_ACTION_MOVE_FORWARD);
        press(InputAction.INPUT_ACTION_INTERACT);
        frame();
        assertEquals(List.of(UIMessageType.UIMSG_Game_Action), deps.messages);
        assertEquals(List.of(), drainQueue());
    }

    @Test
    public void textInput() {
        List<WindowInputStatus> statuses = new ArrayList<>();
        assertFalse(handler.processTextInput(PlatformKey.KEY_CHAR, 'a'));

        handler.startTextInput(TextInputType.TEXT_INPUT_TEXT, 3, statuses::add);
        handler.processTextInput(PlatformKey.KEY_CHAR, 'a');
        handler.processTextInput(PlatformKey.KEY_SPACE, -1);
        handler.processTextInput(PlatformKey.KEY_CHAR, 'b');
        handler.processTextInput(PlatformKey.KEY_CHAR, 'c'); // Over the length limit.
        assertEquals("a b", handler.getTextInput());
        handler.processTextInput(PlatformKey.KEY_BACKSPACE, -1);
        assertTrue(handler.processTextInput(PlatformKey.KEY_RETURN, -1));
        assertEquals("a ", handler.getTextInput());
        assertFalse(handler.processTextInput(PlatformKey.KEY_CHAR, 'd'));

        handler.endTextInput(status -> {}); // Another window.
        assertEquals("a ", handler.getTextInput());
        handler.endTextInput();
        assertEquals("", handler.getTextInput());
        assertEquals(List.of(WindowInputStatus.WINDOW_INPUT_IN_PROGRESS, WindowInputStatus.WINDOW_INPUT_CONFIRMED,
                WindowInputStatus.WINDOW_INPUT_NONE), statuses);
    }

    @Test
    public void numberInputTakesDigitsOnly() {
        handler.startTextInput(TextInputType.TEXT_INPUT_NUMBER, 10, null);
        for (char c : "1a 2".toCharArray())
            handler.processTextInput(c == ' ' ? PlatformKey.KEY_SPACE : PlatformKey.KEY_CHAR, c);
        assertEquals("12", handler.getTextInput());
    }

    @Test
    public void keyBindingTakesTheNextKey() {
        deps.binding = InputAction.INPUT_ACTION_JUMP;
        assertTrue(handler.processTextInput(PlatformKey.KEY_CHAR, 'x'));
        assertEquals(PlatformKey.KEY_NONE, handler.lastPressedKey());
        assertTrue(handler.processTextInput(PlatformKey.KEY_F5, -1));
        assertEquals(PlatformKey.KEY_F5, handler.lastPressedKey());
    }
}
