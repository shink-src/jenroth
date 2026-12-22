package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.*;

public class GUIWindow_MainMenu extends GUIWindow {
    protected GUIButton pBtnExit;
    protected GUIButton pBtnCredits;
    protected GUIButton pBtnLoad;
    protected GUIButton pBtnNew;

    protected final GraphicsImage main_menu_background;

    protected final GraphicsImage ui_mainmenu_new;
    protected final GraphicsImage ui_mainmenu_load;
    protected final GraphicsImage ui_mainmenu_credits;
    protected final GraphicsImage ui_mainmenu_exit;

    public GUIWindow_MainMenu() {
        super(WindowType.WINDOW_MAIN_MENU, new Vec2i(0, 0), render.GetRenderDimensions());
        main_menu_background = assets.getIcon("title.pcx");

        ui_mainmenu_new = assets.getIcon("title_new");
        ui_mainmenu_load = assets.getIcon("title_load");
        ui_mainmenu_credits = assets.getIcon("title_cred");
        ui_mainmenu_exit = assets.getIcon("title_exit");

        pBtnNew = CreateButton("MainMenu_NewGame", new Vec2i(495, 172), ui_mainmenu_new.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMSG_MainMenu_ShowPartyCreationWnd, 0, InputAction.INPUT_ACTION_NEW_GAME,
                "", ui_mainmenu_new);
        pBtnLoad = CreateButton("MainMenu_LoadGame", new Vec2i(495, 227), ui_mainmenu_load.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMSG_MainMenu_ShowLoadWindow, 1, InputAction.INPUT_ACTION_LOAD_GAME,
                "", ui_mainmenu_load);
        pBtnCredits = CreateButton("MainMenu_Credits", new Vec2i(495, 282), ui_mainmenu_credits.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMSG_ShowCredits, 2, InputAction.INPUT_ACTION_SHOW_CREDITS,
                "", ui_mainmenu_credits);
        pBtnExit = CreateButton("MainMenu_ExitGame", new Vec2i(495, 337), ui_mainmenu_exit.size(),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMSG_ExitToWindows, 3, InputAction.INPUT_ACTION_EXIT_GAME,
                "", ui_mainmenu_exit);
    }

    @Override
    public void close() {
        assets.evict(main_menu_background);
        super.close();
    }

    @Override
    public void Update() {
        render.DrawQuad2D(main_menu_background, new Vec2i(0, 0));

        Vec2i pt = deps.mousePosition();

        GraphicsImage pTexture = null;
        for (GUIButton pButton : vButtons) {
            if (pButton.Contains(pt.x(), pt.y())) {
                int pControlParam = pButton.msg_param;
                int pY = 0;
                switch (pControlParam) { // backlight for buttons
                    case 0 -> {
                        pTexture = assets.getIcon("title_new");
                        pY = 172;
                    }
                    case 1 -> {
                        pTexture = assets.getIcon("title_load");
                        pY = 227;
                    }
                    case 2 -> {
                        pTexture = assets.getIcon("title_cred");
                        pY = 282;
                    }
                    case 3 -> {
                        pTexture = assets.getIcon("title_exit");
                        pY = 337;
                    }
                    default -> {}
                }
                render.DrawQuad2D(pTexture, new Vec2i(495, pY));
            }
        }
    }

    public void processMessage(UIMessageType message) {
        // Play the sound and change visual connected to the related button
        switch (message) {
            case UIMSG_MainMenu_ShowPartyCreationWnd ->
                new OnButtonClick(new Vec2i(495, 172), new Sizei(0, 0), pBtnNew);
            case UIMSG_MainMenu_ShowLoadWindow ->
                new OnButtonClick(new Vec2i(495, 227), new Sizei(0, 0), pBtnLoad);
            case UIMSG_ShowCredits ->
                new OnButtonClick(new Vec2i(495, 282), new Sizei(0, 0), pBtnCredits);
            case UIMSG_ExitToWindows ->
                new OnButtonClick(new Vec2i(495, 337), new Sizei(0, 0), pBtnExit);
            default -> {}
        }
    }
}
