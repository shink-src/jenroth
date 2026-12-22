package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_GLOBAL;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;

import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.EvtOpcode;
import org.jenroth.engine.evt.Processor;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_BranchlessDialogue;

/**
 * The parts of the engine that {@link Interaction} calls into and that tests replace.
 */
interface InteractionDeps {
    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    default void setStatusEvent(LstrId id, Object... args) {
        engine._statusBar.setEvent(id, args);
    }

    default void statusNothingHere() {
        engine._statusBar.nothingHere();
    }

    default void addMessageCurrentFrame(UIMessageType message, int param, int param2) {
        engine._messageQueue.addMessageCurrentFrame(message, param, param2);
    }

    /**
     * Opens a dialogue with no speaker portrait showing {@code branchless_dialogue_str}.
     */
    default void startBranchlessDialogue() {
        GUIWindow_BranchlessDialogue.startBranchlessDialogue(EvtOpcode.EVENT_Invalid, null);
    }

    /**
     * Runs an event from the current map's script.
     */
    default void runMapEvent(int eventId, Pid pid) {
        Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, eventId, pid));
    }

    /**
     * Runs an event from the global script.
     */
    default void runGlobalEvent(int eventId, Pid pid) {
        Processor.runEvent(new EvtContext(EVT_SOURCE_GLOBAL, eventId, pid));
    }
}
