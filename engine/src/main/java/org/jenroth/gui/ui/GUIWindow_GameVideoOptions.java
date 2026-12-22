package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_GAMMA_CONTROLS_THE_RELATIVE_BRIGHTNESS;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_SliderLeft;
import static org.jenroth.gui.GUIButton.pBtn_SliderRight;
import static org.jenroth.gui.ui.UIGame.*;

public class GUIWindow_GameVideoOptions extends GUIWindow {
    public GUIWindow_GameVideoOptions() {
        super(WindowType.WINDOW_VIDEO_OPTIONS, new Vec2i(0, 0), render.GetRenderDimensions());

        // -------------------------------------
        // GameMenuUI_OptionsVideo_Load --- part
        game_ui_menu_options_video_background = assets.getIcon("optvid");
        game_ui_menu_options_video_bloodsplats = assets.getIcon("opvdH-bs");
        game_ui_menu_options_video_coloredlights = assets.getIcon("opvdH-cl");
        game_ui_menu_options_video_tinting = assets.getIcon("opvdH-tn");

        game_ui_menu_options_video_gamma_positions[0] = assets.getIcon("convol10");
        game_ui_menu_options_video_gamma_positions[1] = assets.getIcon("convol20");
        game_ui_menu_options_video_gamma_positions[2] = assets.getIcon("convol30");
        game_ui_menu_options_video_gamma_positions[3] = assets.getIcon("convol40");
        game_ui_menu_options_video_gamma_positions[4] = assets.getIcon("convol50");
        game_ui_menu_options_video_gamma_positions[5] = assets.getIcon("convol60");
        game_ui_menu_options_video_gamma_positions[6] = assets.getIcon("convol70");
        game_ui_menu_options_video_gamma_positions[7] = assets.getIcon("convol80");
        game_ui_menu_options_video_gamma_positions[8] = assets.getIcon("convol90");
        game_ui_menu_options_video_gamma_positions[9] = assets.getIcon("convol00");

        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        CreateButton(new Vec2i(241, 302), new Sizei(214, 40), normal, 0, UIMessageType.UIMSG_Escape, 0);

        // gamma buttons
        pBtn_SliderLeft = CreateButton(new Vec2i(21, 161), new Sizei(17, 17), normal, 0,
                UIMessageType.UIMSG_ChangeGammaLevel, 4, InputAction.INPUT_ACTION_INVALID, "",
                options_menu_skin.uTextureID_ArrowLeft); // -
        CreateButton(new Vec2i(42, 160), new Sizei(170, 17), normal, 0, UIMessageType.UIMSG_ChangeGammaLevel, 0);
        pBtn_SliderRight = CreateButton(new Vec2i(213, 161), new Sizei(17, 17), normal, 0,
                UIMessageType.UIMSG_ChangeGammaLevel, 5, InputAction.INPUT_ACTION_INVALID, "",
                options_menu_skin.uTextureID_ArrowRight); // +

        // if ( render->pRenderD3D )
        {
            Sizei toggleSize = new Sizei(214, 18);
            CreateButton(new Vec2i(19, 280), toggleSize, normal, 0, UIMessageType.UIMSG_ToggleBloodsplats, 0);
            CreateButton(new Vec2i(19, 302), toggleSize, normal, 0, UIMessageType.UIMSG_ToggleColoredLights, 0);
            CreateButton(new Vec2i(19, 324), toggleSize, normal, 0, UIMessageType.UIMSG_ToggleTint, 0);
        }

        // update gamma preview
        gamma_preview_image = GraphicsImage.Create(render.MakeViewportScreenshot(155, 117));
    }

    //----- (00414D9A) --------------------------------------------------------
    @Override
    public void Update() {
        // -----------------------------------
        // 004156F0 GUI_UpdateWindows --- part
        int gammalevel = engine.config.graphics.Gamma.value();

        render.DrawQuad2D(game_ui_menu_options_video_background, new Vec2i(8, 8)); // draw base texture
        // if ( !render->bWindowMode && render->IsGammaSupported() )
        {
            render.DrawQuad2D(game_ui_menu_options_video_gamma_positions[gammalevel],
                    new Vec2i(17 * gammalevel + 42, 162));

            if (gamma_preview_image != null)
                render.DrawQuad2D(gamma_preview_image, new Vec2i(274, 169));

            Recti msg_window = new Recti(22, 190, 211, 79);
            DrawTitleText(assets.pFontSmallnum, 0, 0, ui_gamemenu_video_gamma_title_color,
                    localization.str(LSTR_GAMMA_CONTROLS_THE_RELATIVE_BRIGHTNESS), 3, msg_window);
        }

        if (engine.config.graphics.BloodSplats.value())
            render.DrawQuad2D(game_ui_menu_options_video_bloodsplats, new Vec2i(20, 281));
        if (engine.config.graphics.ColoredLights.value())
            render.DrawQuad2D(game_ui_menu_options_video_coloredlights, new Vec2i(20, 303));
        if (engine.config.graphics.Tinting.value())
            render.DrawQuad2D(game_ui_menu_options_video_tinting, new Vec2i(20, 325));
    }
}
