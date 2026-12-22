package org.jenroth.gui.ui;

import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public class TargetedSpellUI_ActorOrCharacter extends TargetedSpellUI {
    public TargetedSpellUI_ActorOrCharacter(Vec2i position, Sizei dimensions, CastSpellInfo spellInfo) {
        this(position, dimensions, spellInfo, "");
    }

    public TargetedSpellUI_ActorOrCharacter(Vec2i position, Sizei dimensions, CastSpellInfo spellInfo, String hint) {
        super(WindowType.WINDOW_CAST_SPELL, position, dimensions, spellInfo, hint);
        CreateButtonsTargetCharacters();
        createViewportButton(UIMessageType.UIMSG_CastSpell_TargetActorBuff);
    }
}
