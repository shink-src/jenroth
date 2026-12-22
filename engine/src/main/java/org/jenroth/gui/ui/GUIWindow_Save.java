package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.io.TextInputType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.ButtonType.BUTTON_TYPE_NORMAL;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.*;
import static org.jenroth.gui.ui.UISaveLoad.*;

public class GUIWindow_Save extends GUIWindow_SaveLoad {
    protected final GraphicsImage saveload_ui_save_up;
    protected final GraphicsImage saveload_ui_loadsave;
    protected final GraphicsImage saveload_ui_saveu;
    protected final GraphicsImage saveload_ui_x_u;

    public GUIWindow_Save() {
        super(WindowType.WINDOW_SAVE, new Vec2i(0, 0), render.GetRenderDimensions());
        saveload_ui_loadsave = assets.getIcon("loadsave");
        saveload_ui_save_up = assets.getIcon("save_up");
        saveload_ui_saveu = assets.getIcon("LS_saveU");
        saveload_ui_x_u = assets.getIcon("x_u");

        _slots = saveMenuSlots(); // New save slot is shown first.

        // Pre-select the currently loaded save, so that just clicking the save button saves over it. There might be
        // none, e.g. when playing a new game - then the new save slot stays selected.
        preselectSlot(engine._lastLoadedSaveFileName);

        saveload_ui_x_d = assets.getIcon("x_d");
        saveload_ui_ls_saved = assets.getIcon("LS_saveD");
        ui_ar_up_dn = assets.getIcon("ar_up_dn");
        ui_ar_dn_dn = assets.getIcon("ar_dn_dn");

        scrollstop = assets.getIcon("con_x");

        Sizei slotSize = new Sizei(191, 18);
        CreateButton("SaveMenu_Slot0", new Vec2i(21, 198), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 0);
        CreateButton("SaveMenu_Slot1", new Vec2i(21, 218), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 1);
        CreateButton("SaveMenu_Slot2", new Vec2i(21, 238), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 2);
        CreateButton("SaveMenu_Slot3", new Vec2i(21, 258), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 3);
        CreateButton("SaveMenu_Slot4", new Vec2i(21, 278), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 4);
        CreateButton("SaveMenu_Slot5", new Vec2i(21, 298), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 5);
        CreateButton("SaveMenu_Slot6", new Vec2i(21, 318), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 6);

        pBtnLoadSlot = CreateButton("SaveMenu_Save", new Vec2i(241, 302), new Sizei(105, 40), BUTTON_TYPE_NORMAL, 0,
                UIMSG_SaveLoadBtn, 0, InputAction.INPUT_ACTION_INVALID, "", saveload_ui_ls_saved);
        pBtnCancel = CreateButton(new Vec2i(350, 302), new Sizei(105, 40), BUTTON_TYPE_NORMAL, 0, UIMSG_Cancel, 0,
                InputAction.INPUT_ACTION_INVALID, "", saveload_ui_x_d);
        pBtnArrowUp = CreateButton(new Vec2i(215, 199), new Sizei(17, 17), BUTTON_TYPE_NORMAL, 0, UIMSG_ArrowUp, 0,
                InputAction.INPUT_ACTION_INVALID, "", ui_ar_up_dn);
        pBtnDownArrow = CreateButton(new Vec2i(215, 323), new Sizei(17, 17), BUTTON_TYPE_NORMAL, 0, UIMSG_DownArrow, 0,
                InputAction.INPUT_ACTION_INVALID, "", ui_ar_dn_dn);

        CreateButton(new Vec2i(215, 216), new Sizei(17, 107), BUTTON_TYPE_NORMAL, 0, UIMSG_SaveLoadScroll, 0);
    }

    @Override
    public void Update() {
        if (GetCurrentMenuID() != MenuType.MENU_SAVELOAD && GetCurrentMenuID() != MenuType.MENU_LoadingProcInMainMenu) {
            render.DrawQuad2D(saveload_ui_loadsave, new Vec2i(8, 8));
            render.DrawQuad2D(saveload_ui_saveu, new Vec2i(241, 302));
            render.DrawQuad2D(saveload_ui_save_up, new Vec2i(18, 139));
            render.DrawQuad2D(saveload_ui_x_u, new Vec2i(351, 302));
        }
        drawSaveLoad();
    }

    @Override
    public void slotClicked(int slotIndex, boolean isDoubleClick) {
        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_IN_PROGRESS)
            deps.EndTextInput();
        int slot = _scrollPosition + slotIndex;
        if (slot >= _slots.size())
            return; // Clicked below the last slot.
        _selectedSlot = slot;
        if (isDoubleClick) {
            deps.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 19, this);
            if (!selectedSlot().fileName.isEmpty())
                deps.SetTextInput(selectedSlot().header.name);
        }
    }
}
