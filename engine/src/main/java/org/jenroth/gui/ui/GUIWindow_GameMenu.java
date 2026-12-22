package org.jenroth.gui.ui;

import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.*;
import static org.jenroth.gui.ui.UIGame.*;

public class GUIWindow_GameMenu extends GUIWindow {
    public GUIWindow_GameMenu() {
        super(WindowType.WINDOW_GAME_MENU, new Vec2i(0, 0), render.GetRenderDimensions());

        game_ui_menu_options = assets.getIcon("options");
        game_ui_menu_new = assets.getIcon("new1");
        game_ui_menu_load = assets.getIcon("load1");
        game_ui_menu_save = assets.getIcon("save1");
        game_ui_menu_controls = assets.getIcon("controls1");
        game_ui_menu_resume = assets.getIcon("resume1");
        game_ui_menu_quit = assets.getIcon("quit1");

        Sizei size = new Sizei(214, 40);
        pBtn_NewGame = CreateButton(new Vec2i(19, 155), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_StartNewGame, 0, InputAction.INPUT_ACTION_NEW_GAME,
                localization.str(LSTR_NEW_GAME), game_ui_menu_new);
        pBtn_SaveGame = CreateButton("GameMenu_SaveGame", new Vec2i(19, 209), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Game_OpenSaveGameDialog, 0, InputAction.INPUT_ACTION_SAVE_GAME,
                localization.str(LSTR_SAVE_GAME), game_ui_menu_save);
        pBtn_LoadGame = CreateButton("GameMenu_LoadGame", new Vec2i(19, 263), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Game_OpenLoadGameDialog, 0, InputAction.INPUT_ACTION_LOAD_GAME,
                localization.str(LSTR_LOAD_GAME), game_ui_menu_load);
        pBtn_GameControls = CreateButton(new Vec2i(241, 155), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Game_OpenOptionsDialog, 0, InputAction.INPUT_ACTION_OPEN_OPTIONS,
                localization.str(LSTR_SOUND_KEYBOARD_GAME_OPTIONS), game_ui_menu_controls);
        pBtn_QuitGame = CreateButton("GameMenu_Quit", new Vec2i(241, 209), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Quit, 0, InputAction.INPUT_ACTION_EXIT_GAME,
                localization.str(LSTR_QUIT), game_ui_menu_quit);
        pBtn_Resume = CreateButton(new Vec2i(241, 263), size, ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_GameMenu_ReturnToGame, 0, InputAction.INPUT_ACTION_BACK_TO_GAME,
                localization.str(LSTR_RETURN_TO_GAME), game_ui_menu_resume);

        setKeyboardControlGroup(6, false, 0, 0);
    }

    @Override
    public void Update() {
        // -----------------------------------
        // 004156F0 GUI_UpdateWindows --- part
        render.DrawQuad2D(game_ui_menu_options, pViewport.topLeft());
    }
}
