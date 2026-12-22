package org.jenroth.gui.ui;

import java.util.Map;

import org.jenroth.core.serialization.PlatformKeySerialization;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.io.InputEnumFunctions;
import org.jenroth.io.KeybindingsQuery;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.LstrId.LSTR_KEY_CONFLICT;
import static org.jenroth.engine.Mm7_data.KeyboardPageNum;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.ui.UIGame.*;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;

public class GUIWindow_GameKeyBindings extends GUIWindow {
    public GUIWindow_GameKeyBindings() {
        super(WindowType.WINDOW_KEY_MAPPING_OPTIONS, new Vec2i(0, 0), render.GetPresentDimensions());

        game_ui_options_controls[0] = assets.getIcon("optkb");
        game_ui_options_controls[1] = assets.getIcon("optkb_h");
        game_ui_options_controls[2] = assets.getIcon("resume1");
        game_ui_options_controls[3] = assets.getIcon("optkb_1");
        game_ui_options_controls[4] = assets.getIcon("optkb_2");

        ButtonType normal = ButtonType.BUTTON_TYPE_NORMAL;
        CreateButton(new Vec2i(241, 302), new Sizei(214, 40), normal, 0, UIMessageType.UIMSG_Escape, 0);

        Sizei pageSize = new Sizei(108, 20);
        CreateButton(new Vec2i(19, 302), pageSize, normal, 0, UIMessageType.UIMSG_SelectKeyPage1, 0);
        CreateButton(new Vec2i(127, 302), pageSize, normal, 0, UIMessageType.UIMSG_SelectKeyPage2, 0);
        CreateButton("KeyBinding_Default", new Vec2i(127, 324), pageSize, normal, 0,
                UIMessageType.UIMSG_ResetKeyMapping, 0);
        CreateButton(new Vec2i(19, 324), pageSize, normal, 0, UIMessageType.UIMSG_Game_OpenOptionsDialog, 0);

        Sizei keySize = new Sizei(70, 19);
        for (int i = 0; i < 7; ++i)
            CreateButton(new Vec2i(129, 148 + 19 * i), keySize, normal, 0, UIMessageType.UIMSG_ChangeKeyButton, i);
        for (int i = 0; i < 7; ++i)
            CreateButton(new Vec2i(350, 148 + 19 * i), keySize, normal, 0, UIMessageType.UIMSG_ChangeKeyButton, 7 + i);

        currently_selected_action_for_binding = InputAction.INPUT_ACTION_INVALID;
        KeyboardPageNum = 1;

        key_map_conflicted.clear();
        curr_key_map = keyboardActionMapping.currentKeybindings(KeybindingsQuery.KEYBINDINGS_CONFIGURABLE);
    }

    //----- (004142D3) --------------------------------------------------------
    @Override
    public void Update() {
        if (pGUIWindow_CurrentMenu.keyboard_input_status == WindowInputStatus.WINDOW_INPUT_CONFIRMED) {
            InputAction action = currently_selected_action_for_binding;
            PlatformKey newKey = GuiDeps.deps.LastPressedKey();
            curr_key_map.put(action, newKey);

            engine._statusBar.clearAll();

            key_map_conflicted.clear();

            boolean anyConflicts = false;
            for (Map.Entry<InputAction, PlatformKey> x : curr_key_map.entrySet()) {
                for (Map.Entry<InputAction, PlatformKey> y : curr_key_map.entrySet()) {
                    if (x.getKey() != y.getKey() && x.getValue() == y.getValue()) {
                        key_map_conflicted.add(x.getKey());
                        key_map_conflicted.add(y.getKey());
                        anyConflicts = true;
                    }
                }
            }

            if (anyConflicts) {
                engine._statusBar.setEvent(LSTR_KEY_CONFLICT);
            } else {
                engine._statusBar.clearAll();
            }

            GuiDeps.deps.EndTextInput();
            currently_selected_action_for_binding = InputAction.INPUT_ACTION_INVALID;
        }
        render.DrawQuad2D(game_ui_options_controls[0], new Vec2i(8, 8)); // draw base texture

        int base_controls_offset = 0;
        if (KeyboardPageNum == 1) {
            render.DrawQuad2D(game_ui_options_controls[3], new Vec2i(19, 302));
        } else {
            base_controls_offset = 14;
            render.DrawQuad2D(game_ui_options_controls[4], new Vec2i(127, 302));
        }

        for (int i = 0; i < 7; ++i) {
            InputAction action1 = InputAction.of(base_controls_offset + i);
            DrawText(assets.pFontLucida, new Vec2i(23, 142 + i * 21), ui_gamemenu_keys_action_name_color,
                    InputEnumFunctions.GetDisplayName(action1), pGUIWindow_CurrentMenu.frameRect);
            DrawText(assets.pFontLucida, new Vec2i(127, 142 + i * 21), GameMenuUI_GetKeyBindingColor(action1),
                    PlatformKeySerialization.getDisplayName(curr_key_map.get(action1)),
                    pGUIWindow_CurrentMenu.frameRect);

            int j = i + 7;
            InputAction action2 = InputAction.of(base_controls_offset + j);
            DrawText(assets.pFontLucida, new Vec2i(247, 142 + i * 21), ui_gamemenu_keys_action_name_color,
                    InputEnumFunctions.GetDisplayName(action2), pGUIWindow_CurrentMenu.frameRect);
            DrawText(assets.pFontLucida, new Vec2i(350, 142 + i * 21), GameMenuUI_GetKeyBindingColor(action2),
                    PlatformKeySerialization.getDisplayName(curr_key_map.get(action2)),
                    pGUIWindow_CurrentMenu.frameRect);
        }
    }

    //----- (00414D24) --------------------------------------------------------
    private static Color GameMenuUI_GetKeyBindingColor(InputAction action) {
        if (currently_selected_action_for_binding == action) {
            // TODO(pskelton): #time check tickcount usage here
            if (platform.tickCount() % 1000 < 500) {
                return ui_gamemenu_keys_key_selection_blink_color_1;
            } else {
                return ui_gamemenu_keys_key_selection_blink_color_2;
            }
        } else if (key_map_conflicted.contains(action)) {
            int intensity;

            int time = (int) (platform.tickCount() % 800);
            if (time < 400) {
                intensity = -70 + 70 * time / 400;
            } else {
                intensity = +70 - 70 * time / 800;
            }

            return new Color(185 + intensity, 40 + intensity / 4, 40 + intensity / 4);
        }

        return ui_gamemenu_keys_key_default_color;
    }
}
