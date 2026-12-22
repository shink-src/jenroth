package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.gui.OnCancel3;
import org.jenroth.gui.OnSaveLoad;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.ButtonType.BUTTON_TYPE_NORMAL;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.*;
import static org.jenroth.gui.ui.UISaveLoad.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.engine.data.SoundId.SOUND_StartMainChoice02;
import static org.jenroth.engine.data.SoundId.SOUND_error;

public class GUIWindow_Load extends GUIWindow_SaveLoad {
    protected GraphicsImage main_menu_background;

    protected final GraphicsImage saveload_ui_load_up;
    protected final GraphicsImage saveload_ui_loadsave;
    protected final GraphicsImage saveload_ui_loadu;
    protected final GraphicsImage saveload_ui_x_u;

    public GUIWindow_Load(boolean ingame) {
        super(WindowType.WINDOW_LOAD, new Vec2i(0, 0), new Sizei(0, 0));
        current_screen_type = ScreenType.SCREEN_LOADGAME;

        saveload_ui_loadsave = assets.getIcon("loadsave");
        saveload_ui_load_up = assets.getIcon("load_up");
        saveload_ui_loadu = assets.getIcon("LS_loadU");
        saveload_ui_x_u = assets.getIcon("x_u");

        main_menu_background = null;
        if (!ingame) {
            main_menu_background = assets.getIcon("lsave640.pcx");
            render.DrawQuad2D(main_menu_background, new Vec2i(0, 0));
        } else {
            render.DrawQuad2D(saveload_ui_loadsave, new Vec2i(8, 8));
            render.DrawQuad2D(saveload_ui_loadu, new Vec2i(241, 302));
            render.DrawQuad2D(saveload_ui_load_up, new Vec2i(18, 139));
            render.DrawQuad2D(saveload_ui_x_u, new Vec2i(351, 302));
        }

        int rectIndex = ingame ? 1 : 0;
        this.frameRect = new Recti(saveload_dlg_xs[rectIndex], saveload_dlg_ys[rectIndex],
                saveload_dlg_zs[rectIndex], saveload_dlg_ws[rectIndex]);

        DrawText(assets.pFontSmallnum, new Vec2i(25, 199), colorTable.White, localization.str(LSTR_READING),
                this.frameRect);
        render.Present();

        _slots = loadMenuSlots();

        // Pre-select the last loaded save.
        preselectSlot(engine._lastLoadedSaveFileName);

        saveload_ui_x_d = assets.getIcon("x_d");
        saveload_ui_ls_saved = assets.getIcon("LS_loadD");
        ui_ar_up_dn = assets.getIcon("AR_UP_DN");
        ui_ar_dn_dn = assets.getIcon("AR_DN_DN");

        scrollstop = assets.getIcon("con_x");

        Sizei slotSize = new Sizei(191, 18);
        CreateButton("LoadMenu_Slot0", new Vec2i(21, 198), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 0);
        CreateButton("LoadMenu_Slot1", new Vec2i(21, 219), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 1);
        CreateButton("LoadMenu_Slot2", new Vec2i(21, 240), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 2);
        CreateButton("LoadMenu_Slot3", new Vec2i(21, 261), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 3);
        CreateButton("LoadMenu_Slot4", new Vec2i(21, 282), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 4);
        CreateButton("LoadMenu_Slot5", new Vec2i(21, 303), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 5);
        CreateButton("LoadMenu_Slot6", new Vec2i(21, 324), slotSize, BUTTON_TYPE_NORMAL, 0, UIMSG_SelectLoadSlot, 6);

        pBtnLoadSlot = CreateButton("LoadMenu_Load", new Vec2i(241, 302), new Sizei(105, 40), BUTTON_TYPE_NORMAL, 0,
                UIMSG_SaveLoadBtn, 0, InputAction.INPUT_ACTION_INVALID, "", saveload_ui_ls_saved);
        pBtnCancel = CreateButton(new Vec2i(350, 302), new Sizei(105, 40), BUTTON_TYPE_NORMAL, 0, UIMSG_Cancel, 0,
                InputAction.INPUT_ACTION_INVALID, "", saveload_ui_x_d);
        pBtnArrowUp = CreateButton(new Vec2i(215, 199), new Sizei(17, 17), BUTTON_TYPE_NORMAL, 0, UIMSG_ArrowUp, 0,
                InputAction.INPUT_ACTION_INVALID, "", ui_ar_up_dn);
        pBtnDownArrow = CreateButton(new Vec2i(215, 323), new Sizei(17, 17), BUTTON_TYPE_NORMAL, 0, UIMSG_DownArrow, 0,
                InputAction.INPUT_ACTION_INVALID, "", ui_ar_dn_dn);

        CreateButton("LoadMenu_Scroll", new Vec2i(215, 216), new Sizei(17, 107), BUTTON_TYPE_NORMAL, 0,
                UIMSG_SaveLoadScroll, 0);
    }

    @Override
    public void Update() {
        if (main_menu_background != null)
            render.DrawQuad2D(main_menu_background, new Vec2i(0, 0));
        if (GetCurrentMenuID() != MenuType.MENU_SAVELOAD && GetCurrentMenuID() != MenuType.MENU_LoadingProcInMainMenu) {
            render.DrawQuad2D(saveload_ui_loadsave, new Vec2i(8, 8));
            render.DrawQuad2D(saveload_ui_loadu, new Vec2i(241, 302));
            render.DrawQuad2D(saveload_ui_load_up, new Vec2i(18, 139));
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
            return; // Clicked below the last save.
        _selectedSlot = slot;
        if (isDoubleClick)
            engine._messageQueue.addMessageCurrentFrame(UIMSG_LoadGame, 0, 0);
    }

    public void loadButtonPressed() {
        new OnSaveLoad(new Vec2i(frameRect.x() + 241, frameRect.y() + 302), new Sizei(61, 28), pBtnLoadSlot);
    }

    public void downArrowPressed() {
        scrollDown();
        new OnButtonClick(new Vec2i(frameRect.x() + 215, frameRect.y() + 323), new Sizei(0, 0), pBtnDownArrow);
    }

    public void upArrowPressed() {
        scrollUp();
        new OnButtonClick(new Vec2i(frameRect.x() + 215, frameRect.y() + 197), new Sizei(0, 0), pBtnArrowUp);
    }

    public void cancelButtonPressed() {
        new OnCancel3(new Vec2i(frameRect.x() + 350, frameRect.y() + 302), new Sizei(61, 28), pBtnCancel);
    }

    public void quickLoad() {
        int pos = findSlot(deps.getCurrentQuickSave());
        if (pos >= 0) {
            pAudioPlayer.playUISound(SOUND_StartMainChoice02);
            _selectedSlot = pos;
            engine._messageQueue.addMessageCurrentFrame(UIMSG_LoadGame, 0, 0);
        } else {
            MM_ERROR("QuickLoadGame:: No quick save could be found!");
            pAudioPlayer.playUISound(SOUND_error);
        }
    }
}
