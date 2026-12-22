package org.jenroth.testing.game;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.jenroth.engine.EngineGlobals.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.utility.string.Format;

/**
 * Base class of the game tests. The tests run on the control thread of a running game, see {@code GameTestMain}, and are
 * skipped when there is no game to run against.
 */
public abstract class GameTest {
    private static EngineController globalEngineController = null;
    private static TestController globalTestController = null;
    private static boolean globalTerminating = false;

    protected EngineController game;
    protected TestController test;
    protected CommonTapeRecorder tapes;
    protected CharacterTapeRecorder charTapes;
    protected ActorTapeRecorder actorTapes;

    public static void init(EngineController engineController, TestController testController) {
        assert globalEngineController == null && globalTestController == null;
        assert engineController != null && testController != null;

        globalEngineController = engineController;
        globalTestController = testController;
    }

    public static void shutdown() {
        globalEngineController = null;
        globalTestController = null;
    }

    /**
     * Cancels all further tests, to be called when the game is terminating.
     */
    public static void terminate() {
        globalTerminating = true;
    }

    public static boolean isTerminating() {
        return globalTerminating;
    }

    @BeforeEach
    void setUpGameTest(TestInfo info) {
        assumeTrue(globalEngineController != null, "Game tests need a running game, see GameTestMain");
        assumeTrue(!globalTerminating, "The game is terminating");

        game = globalEngineController;
        test = globalTestController;
        test.prepareForNextTest();

        String suite = info.getTestMethod().orElseThrow().getName().startsWith("Pr") ? "Prs" : "Issues";
        String title = Format.format("{}.{}", suite, info.getTestMethod().orElseThrow().getName());
        game.runGameRoutine(() -> application.window().setTitle(title));

        tapes = new CommonTapeRecorder(test);
        charTapes = new CharacterTapeRecorder(test);
        actorTapes = new ActorTapeRecorder(test);
    }
}
