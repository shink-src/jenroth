package org.jenroth.gui.ui;

import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_RETURN_TO_GAME;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_SliderLeft;
import static org.jenroth.gui.GUIButton.pBtn_SliderRight;
import static org.jenroth.gui.ui.UIGame.*;

public class GUIWindow_GameOptions extends GUIWindow {
    public GUIWindow_GameOptions() {
        super(WindowType.WINDOW_GAME_OPTIONS, new Vec2i(0, 0), render.GetRenderDimensions());

        options_menu_skin.uTextureID_Background = assets.getIcon("ControlBG");
        options_menu_skin.uTextureID_TurnSpeed[2] = assets.getIcon("con_16x");
        options_menu_skin.uTextureID_TurnSpeed[1] = assets.getIcon("con_32x");
        options_menu_skin.uTextureID_TurnSpeed[0] = assets.getIcon("con_Smoo");
        options_menu_skin.uTextureID_ArrowLeft = assets.getIcon("con_ArrL");
        options_menu_skin.uTextureID_ArrowRight = assets.getIcon("con_ArrR");
        options_menu_skin.uTextureID_SoundLevels[0] = assets.getIcon("convol10");
        options_menu_skin.uTextureID_SoundLevels[1] = assets.getIcon("convol20");
        options_menu_skin.uTextureID_SoundLevels[2] = assets.getIcon("convol30");
        options_menu_skin.uTextureID_SoundLevels[3] = assets.getIcon("convol40");
        options_menu_skin.uTextureID_SoundLevels[4] = assets.getIcon("convol50");
        options_menu_skin.uTextureID_SoundLevels[5] = assets.getIcon("convol60");
        options_menu_skin.uTextureID_SoundLevels[6] = assets.getIcon("convol70");
        options_menu_skin.uTextureID_SoundLevels[7] = assets.getIcon("convol80");
        options_menu_skin.uTextureID_SoundLevels[8] = assets.getIcon("convol90");
        options_menu_skin.uTextureID_SoundLevels[9] = assets.getIcon("convol00");
        options_menu_skin.uTextureID_FlipOnExit = assets.getIcon("option04");
        options_menu_skin.uTextureID_AlwaysRun = assets.getIcon("option03");
        options_menu_skin.uTextureID_ShowDamage = assets.getIcon("option02");
        options_menu_skin.uTextureID_WalkSound = assets.getIcon("option01");

        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        CreateButton(new Vec2i(22, 270), options_menu_skin.uTextureID_TurnSpeed[2].size(), normal, 0,
                UIMessageType.UIMSG_SetTurnSpeed, 0x80);
        CreateButton(new Vec2i(93, 270), options_menu_skin.uTextureID_TurnSpeed[1].size(), normal, 0,
                UIMessageType.UIMSG_SetTurnSpeed, 0x40);
        CreateButton(new Vec2i(164, 270), options_menu_skin.uTextureID_TurnSpeed[0].size(), normal, 0,
                UIMessageType.UIMSG_SetTurnSpeed, 0);

        CreateButton(new Vec2i(20, 303), options_menu_skin.uTextureID_WalkSound.size(), normal, 0,
                UIMessageType.UIMSG_ToggleWalkSound, 0);
        CreateButton(new Vec2i(128, 303), options_menu_skin.uTextureID_ShowDamage.size(), normal, 0,
                UIMessageType.UIMSG_ToggleShowDamage, 0);
        CreateButton(new Vec2i(20, 325), options_menu_skin.uTextureID_AlwaysRun.size(), normal, 0,
                UIMessageType.UIMSG_ToggleAlwaysRun, 0);
        CreateButton(new Vec2i(128, 325), options_menu_skin.uTextureID_FlipOnExit.size(), normal, 0,
                UIMessageType.UIMSG_ToggleFlipOnExit, 0);

        Sizei arrowSize = new Sizei(16, 16);
        Sizei levelSize = new Sizei(172, 17);

        pBtn_SliderLeft = CreateButton(new Vec2i(243, 162), arrowSize, normal, 0, UIMessageType.UIMSG_ChangeSoundVolume,
                4, InputAction.INPUT_ACTION_INVALID, "", options_menu_skin.uTextureID_ArrowLeft);
        pBtn_SliderRight = CreateButton(new Vec2i(435, 162), arrowSize, normal, 0,
                UIMessageType.UIMSG_ChangeSoundVolume, 5, InputAction.INPUT_ACTION_INVALID, "",
                options_menu_skin.uTextureID_ArrowRight);
        CreateButton(new Vec2i(263, 162), levelSize, normal, 0, UIMessageType.UIMSG_ChangeSoundVolume, 0);

        pBtn_SliderLeft = CreateButton(new Vec2i(243, 216), arrowSize, normal, 0, UIMessageType.UIMSG_ChangeMusicVolume,
                4, InputAction.INPUT_ACTION_INVALID, "", options_menu_skin.uTextureID_ArrowLeft);
        pBtn_SliderRight = CreateButton(new Vec2i(435, 216), arrowSize, normal, 0,
                UIMessageType.UIMSG_ChangeMusicVolume, 5, InputAction.INPUT_ACTION_INVALID, "",
                options_menu_skin.uTextureID_ArrowRight);
        CreateButton(new Vec2i(263, 216), levelSize, normal, 0, UIMessageType.UIMSG_ChangeMusicVolume, 0);

        pBtn_SliderLeft = CreateButton(new Vec2i(243, 270), arrowSize, normal, 0, UIMessageType.UIMSG_ChangeVoiceVolume,
                4, InputAction.INPUT_ACTION_INVALID, "", options_menu_skin.uTextureID_ArrowLeft);
        pBtn_SliderRight = CreateButton(new Vec2i(435, 270), arrowSize, normal, 0,
                UIMessageType.UIMSG_ChangeVoiceVolume, 5, InputAction.INPUT_ACTION_INVALID, "",
                options_menu_skin.uTextureID_ArrowRight);
        CreateButton(new Vec2i(263, 270), levelSize, normal, 0, UIMessageType.UIMSG_ChangeVoiceVolume, 0);

        Sizei menuButtonSize = new Sizei(214, 40);
        CreateButton(new Vec2i(241, 302), menuButtonSize, normal, 0, UIMessageType.UIMSG_Escape, 0,
                InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_RETURN_TO_GAME));
        CreateButton(new Vec2i(19, 140), menuButtonSize, normal, 0, UIMessageType.UIMSG_OpenKeyMappingOptions, 0,
                InputAction.INPUT_ACTION_PASS);
        CreateButton(new Vec2i(19, 194), menuButtonSize, normal, 0, UIMessageType.UIMSG_OpenVideoOptions, 0,
                InputAction.INPUT_ACTION_OPEN_OPTIONS);
    }

    @Override
    public void Update() {
        render.DrawQuad2D(game_ui_menu_options, new Vec2i(8, 8));
        render.DrawQuad2D(options_menu_skin.uTextureID_Background, new Vec2i(8, 132));

        switch ((int) engine.config.settings.TurnSpeed.value()) {
            case 64 -> render.DrawQuad2D(options_menu_skin.uTextureID_TurnSpeed[1], new Vec2i(BtnTurnCoord[1], 270));
            case 128 -> render.DrawQuad2D(options_menu_skin.uTextureID_TurnSpeed[2], new Vec2i(BtnTurnCoord[2], 270));
            default -> render.DrawQuad2D(options_menu_skin.uTextureID_TurnSpeed[0], new Vec2i(BtnTurnCoord[0], 270));
        }

        if (engine.config.settings.WalkSound.value())
            render.DrawQuad2D(options_menu_skin.uTextureID_WalkSound, new Vec2i(20, 303));
        if (engine.config.settings.ShowHits.value())
            render.DrawQuad2D(options_menu_skin.uTextureID_ShowDamage, new Vec2i(128, 303));
        if (engine.config.settings.FlipOnExit.value())
            render.DrawQuad2D(options_menu_skin.uTextureID_FlipOnExit, new Vec2i(128, 325));
        if (engine.config.settings.AlwaysRun.value())
            render.DrawQuad2D(options_menu_skin.uTextureID_AlwaysRun, new Vec2i(20, 325));

        int soundLevel = engine.config.settings.SoundLevel.value();
        int musicLevel = engine.config.settings.MusicLevel.value();
        int voiceLevel = engine.config.settings.VoiceLevel.value();
        render.DrawQuad2D(options_menu_skin.uTextureID_SoundLevels[soundLevel], new Vec2i(265 + 17 * soundLevel, 162));
        render.DrawQuad2D(options_menu_skin.uTextureID_SoundLevels[musicLevel], new Vec2i(265 + 17 * musicLevel, 216));
        render.DrawQuad2D(options_menu_skin.uTextureID_SoundLevels[voiceLevel], new Vec2i(265 + 17 * voiceLevel, 270));
    }
}
