package org.jenroth.gui.ui;

import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_CANCEL;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.ui.UICharacter.CharacterUI_DrawPaperdoll;
import static org.jenroth.gui.ui.UICharacter.CharacterUI_InventoryTab_Draw;
import static org.jenroth.gui.ui.UICharacter.draw_leather;

public class GUIWindow_Inventory_CastSpell extends TargetedSpellUI {
    public GUIWindow_Inventory_CastSpell(Vec2i position, Sizei dimensions, CastSpellInfo spellInfo, String hint) {
        super(WindowType.WINDOW_CAST_SPELL_IN_INVENTORY, position, dimensions, spellInfo, hint);
        pBtn_ExitCancel = CreateButton(new Vec2i(392, 318), new Sizei(75, 33), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_CANCEL),
                ui_buttdesc2);
        current_character_screen_window = WindowType.WINDOW_CHARACTER_INVENTORY;
        current_screen_type = ScreenType.SCREEN_CASTING;
    }

    @Override
    public void Update() {
        draw_leather();
        CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);
        CharacterUI_DrawPaperdoll(pParty.activeCharacter());

        render.DrawQuad2D(dialogue_ui_x_x_u, pBtn_ExitCancel.rect.topLeft());
    }
}
