package org.jenroth.gui.ui;

import org.jenroth.engine.evt.EvtContinuation;
import org.jenroth.engine.evt.EvtOpcode;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.TextInputType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Mm7Data.branchless_dialogue_str;
import static org.jenroth.engine.Mm7Data.current_npc_text;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.evt.Processor.runEvent;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIGame.game_ui_statusbar;

public class GUIWindowBranchlessDialogue extends GUIWindow {
    private final EvtOpcode opcode;
    private final EvtContinuation continuation;

    /**
     * @param opcode                        Command that opens the dialogue.
     * @param continuation                  Event paused on the dialogue, can be {@code null}.
     */
    public GUIWindowBranchlessDialogue(EvtOpcode opcode, EvtContinuation continuation) {
        super(WindowType.WINDOW_GREETING_NPC, new Vec2i(0, 0), render.getRenderDimensions());
        this.opcode = opcode;
        this.continuation = continuation;
        prev_screen_type = current_screen_type;
        deps.startTextInput(TextInputType.TEXT_INPUT_TEXT, 15, this);
        current_screen_type = ScreenType.SCREEN_BRANCHLESS_NPC_DIALOG;

        createCharacterButtons();
    }

    public EvtOpcode opcode() {
        return opcode;
    }

    public EvtContinuation continuation() {
        return continuation;
    }

    @Override
    public void close() {
        current_screen_type = prev_screen_type;
        deps.endTextInput(this);
        super.close();
    }

    @Override
    public void update() {
        if (!current_npc_text.isEmpty() && branchless_dialogue_str.isEmpty())
            branchless_dialogue_str = current_npc_text;

        pGUIWindow_BranchlessDialogue.drawDialoguePanel(branchless_dialogue_str);
        render.drawQuad2D(game_ui_statusbar, new Vec2i(0, 352));

        // TODO(Nik-RE-dev): the text input that MM6/MM8 use here isn't implemented, revisit this when it's time to
        //                   support them.

        // Close branchless dialog on any keypress
        if (!deps.getTextInput().isEmpty()) {
            deps.endTextInput();
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            return;
        }

        // Also close branchless dialog on enter
        if (pGUIWindow_BranchlessDialogue.keyboard_input_status != WindowInputStatus.WINDOW_INPUT_IN_PROGRESS)
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
    }

    /**
     * @param opcode                        Command that opens the dialogue, {@code EVENT_PressAnyKey} or
     *                                      {@code EVENT_InputString}, or {@code EVENT_Invalid} for an NPC's
     *                                      catchphrase.
     * @param continuation                  Event paused on the dialogue, {@code null} for a catchphrase.
     */
    public static void startBranchlessDialogue(EvtOpcode opcode, EvtContinuation continuation) {
        if (pGUIWindow_BranchlessDialogue == null) {
            animTimer.setPaused(true);
            gameTimer.setPaused(true);
            pGUIWindow_BranchlessDialogue = new GUIWindowBranchlessDialogue(opcode, continuation);
        }
    }

    /** Closes the dialogue, returns to the game screen and resumes the event paused on the dialogue, if any. */
    public static void releaseBranchlessDialogue() {
        assert pGUIWindow_BranchlessDialogue != null;
        EvtContinuation continuation = pGUIWindow_BranchlessDialogue.continuation();
        pGUIWindow_BranchlessDialogue = release(pGUIWindow_BranchlessDialogue);
        dialogueEnding();
        current_screen_type = ScreenType.SCREEN_GAME;
        if (continuation != null)
            runEvent(continuation.context(), continuation.step()); // Can open another dialogue, so nothing may run after it.
    }
}
