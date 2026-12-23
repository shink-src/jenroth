package org.jenroth.gui.ui;

import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.LstrId.LSTR_SELECT_TARGET;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.gui.GuiDeps.deps;

public class TargetedSpellUI extends GUIWindow {
    private final CastSpellInfo spellInfo;

    public TargetedSpellUI(WindowType windowType, Vec2i position, Sizei dimensions, CastSpellInfo spellInfo) {
        this(windowType, position, dimensions, spellInfo, "");
    }

    public TargetedSpellUI(WindowType windowType, Vec2i position, Sizei dimensions, CastSpellInfo spellInfo,
                           String hint) {
        super(windowType, position, dimensions, hint);
        assert spellInfo != null;
        this.spellInfo = spellInfo;

        gameTimer.setPaused(true);
        deps.setCursorImage("MICON2");
        engine._statusBar.setEvent(LSTR_SELECT_TARGET);
    }

    public CastSpellInfo spellInfo() {
        return spellInfo;
    }

    public void createButtonsTargetCharacters() {
        // TODO(pskelton): why is position / size different to normal character buttons. These are 72 by 72 circles
        //                 where the game portraits are 64 by 82 ovals, and their centers sit 18, 16, 16 and 11 pixels
        //                 right of the portrait's left edge, where the game buttons hold a constant 27 to 28. That
        //                 offset should be the same for all four.
        Sizei size = new Sizei(71, 71);
        createButton("CastSpell_Character1", new Vec2i(16, 386), size, ButtonType.BUTTON_TYPE_CHARACTER, 0,
                UIMessageType.UIMSG_CastSpell_TargetCharacter, 0, InputAction.INPUT_ACTION_SELECT_CHAR_1);
        createButton("CastSpell_Character2", new Vec2i(129, 386), size, ButtonType.BUTTON_TYPE_CHARACTER, 0,
                UIMessageType.UIMSG_CastSpell_TargetCharacter, 1, InputAction.INPUT_ACTION_SELECT_CHAR_2);
        createButton("CastSpell_Character3", new Vec2i(244, 386), size, ButtonType.BUTTON_TYPE_CHARACTER, 0,
                UIMessageType.UIMSG_CastSpell_TargetCharacter, 2, InputAction.INPUT_ACTION_SELECT_CHAR_3);
        createButton("CastSpell_Character4", new Vec2i(354, 386), size, ButtonType.BUTTON_TYPE_CHARACTER, 0,
                UIMessageType.UIMSG_CastSpell_TargetCharacter, 3, InputAction.INPUT_ACTION_SELECT_CHAR_4);
    }

    protected void createViewportButton(UIMessageType msg) {
        createButton(pViewport.topLeft(), pViewport.size(), ButtonType.BUTTON_TYPE_NORMAL, 0, msg, 0);
    }
}
