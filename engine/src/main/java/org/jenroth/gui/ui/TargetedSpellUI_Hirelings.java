package org.jenroth.gui.ui;

import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public class TargetedSpellUI_Hirelings extends TargetedSpellUI {
    public TargetedSpellUI_Hirelings(Vec2i position, Sizei dimensions, CastSpellInfo spellInfo) {
        this(position, dimensions, spellInfo, "");
    }

    public TargetedSpellUI_Hirelings(Vec2i position, Sizei dimensions, CastSpellInfo spellInfo, String hint) {
        super(WindowType.WINDOW_CAST_SPELL, position, dimensions, spellInfo, hint);
        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        CreateButton(new Vec2i(469, 178), ui_btn_npc_left.size(), normal, 0, UIMessageType.UIMSG_ScrollNPCPanel, 0,
                InputAction.INPUT_ACTION_INVALID, "", ui_btn_npc_left);
        CreateButton(new Vec2i(626, 178), ui_btn_npc_right.size(), normal, 0, UIMessageType.UIMSG_ScrollNPCPanel, 1,
                InputAction.INPUT_ACTION_INVALID, "", ui_btn_npc_right);
        CreateButton(new Vec2i(491, 149), new Sizei(64, 74), normal, 0, UIMessageType.UIMSG_CastSpell_Hireling, 0,
                InputAction.INPUT_ACTION_SELECT_NPC_1);
        CreateButton(new Vec2i(561, 149), new Sizei(64, 74), normal, 0, UIMessageType.UIMSG_CastSpell_Hireling, 1,
                InputAction.INPUT_ACTION_SELECT_NPC_2);
    }
}
