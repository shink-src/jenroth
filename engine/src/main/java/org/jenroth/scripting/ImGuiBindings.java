package org.jenroth.scripting;

import static org.jenroth.scripting.LuaHelpers.checkBytes;
import static org.jenroth.scripting.LuaHelpers.checkFloat;
import static org.jenroth.scripting.LuaHelpers.checkInteger;
import static org.jenroth.scripting.LuaHelpers.checkString;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.jenroth.utility.OeException;

import imgui.ImGui;
import imgui.ImGuiInputTextCallbackData;
import imgui.callback.ImGuiInputTextCallback;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiColorEditFlags;
import imgui.flag.ImGuiComboFlags;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiDir;
import imgui.flag.ImGuiDockNodeFlags;
import imgui.flag.ImGuiFocusedFlags;
import imgui.flag.ImGuiHoveredFlags;
import imgui.flag.ImGuiInputTextFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseButton;
import imgui.flag.ImGuiMouseCursor;
import imgui.flag.ImGuiPopupFlags;
import imgui.flag.ImGuiSelectableFlags;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiTabBarFlags;
import imgui.flag.ImGuiTabItemFlags;
import imgui.flag.ImGuiTreeNodeFlags;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import imgui.type.ImInt;
import imgui.type.ImString;
import party.iroiro.luajava.Lua;
import party.iroiro.luajava.LuaException;

/** The {@code imgui} table of the overlay bindings. */
final class ImGuiBindings {
    private ImGuiBindings() {}

    /**
     * Sets {@code table.imgui}, where the table is on top of the stack.
     *
     * @param lua                           Lua state.
     */
    static void init(Lua lua) {
        lua.newTable();
        initEnums(lua);
        initWindowFunctions(lua);
        initWidgetFunctions(lua);
        initLayoutFunctions(lua);
        lua.setField(-2, "imgui");
    }

    private static void initWindowFunctions(Lua lua) {
        setFunction(lua, "showDemoWindow", state -> {
            ImGui.showDemoWindow();
            return 0;
        });

        setFunction(lua, "beginWindow", state -> {
            if (state.getTop() == 1) {
                state.push(ImGui.begin(checkString(state, 1)));
                return 1;
            }
            ImBoolean isOpened = new ImBoolean(state.toBoolean(2));
            state.push(ImGui.begin(checkString(state, 1), isOpened, checkInt(state, 3)));
            state.push(isOpened.get());
            return 2;
        });
        setFunction(lua, "endWindow", state -> {
            ImGui.end();
            return 0;
        });

        setFunction(lua, "beginChild", state -> {
            state.push(ImGui.beginChild(checkString(state, 1), checkFloat(state, 2), checkFloat(state, 3),
                    state.toBoolean(4), checkInt(state, 5)));
            return 1;
        });
        setFunction(lua, "endChild", state -> {
            ImGui.endChild();
            return 0;
        });

        setFunction(lua, "isWindowHovered", state -> {
            state.push(ImGui.isWindowHovered(checkInt(state, 1)));
            return 1;
        });
        setFunction(lua, "getWindowSize", state -> {
            state.push(ImGui.getWindowSizeX());
            state.push(ImGui.getWindowSizeY());
            return 2;
        });

        setFunction(lua, "setNextWindowPos", state -> {
            if (state.getTop() == 2) {
                ImGui.setNextWindowPos(checkFloat(state, 1), checkFloat(state, 2));
            } else {
                ImGui.setNextWindowPos(checkFloat(state, 1), checkFloat(state, 2), checkInt(state, 3));
            }
            return 0;
        });
        setFunction(lua, "setNextWindowSize", state -> {
            if (state.getTop() == 2) {
                ImGui.setNextWindowSize(checkFloat(state, 1), checkFloat(state, 2));
            } else {
                ImGui.setNextWindowSize(checkFloat(state, 1), checkFloat(state, 2), checkInt(state, 3));
            }
            return 0;
        });
        setFunction(lua, "setNextWindowSizeConstraints", state -> {
            ImGui.setNextWindowSizeConstraints(checkFloat(state, 1), checkFloat(state, 2), checkFloat(state, 3),
                    checkFloat(state, 4));
            return 0;
        });

        setFunction(lua, "setScrollHereY", state -> {
            ImGui.setScrollHereY(checkFloat(state, 1));
            return 0;
        });
    }

    private static void initWidgetFunctions(Lua lua) {
        setFunction(lua, "pushStyleColor", state -> {
            ImGui.pushStyleColor(checkInt(state, 1), checkFloat(state, 2), checkFloat(state, 3), checkFloat(state, 4),
                    checkFloat(state, 5));
            return 0;
        });
        setFunction(lua, "popStyleColor", state -> {
            ImGui.popStyleColor();
            return 0;
        });

        setFunction(lua, "textUnformatted", state -> {
            ImGui.textUnformatted(checkString(state, 1));
            return 0;
        });
        setFunction(lua, "text", state -> {
            ImGui.text(checkString(state, 1));
            return 0;
        });
        setFunction(lua, "textWrapped", state -> {
            ImGui.textWrapped(checkString(state, 1));
            return 0;
        });

        setFunction(lua, "button", state -> {
            if (state.getTop() == 1) {
                state.push(ImGui.button(checkString(state, 1)));
            } else {
                state.push(ImGui.button(checkString(state, 1), checkFloat(state, 2), checkFloat(state, 3)));
            }
            return 1;
        });
        setFunction(lua, "checkbox", state -> {
            ImBoolean value = new ImBoolean(state.toBoolean(2));
            boolean pressed = ImGui.checkbox(checkString(state, 1), value);
            state.push(value.get());
            state.push(pressed);
            return 2;
        });

        setFunction(lua, "inputTextWithHint", ImGuiBindings::inputTextWithHint);

        setFunction(lua, "beginTable", state -> {
            ImGui.beginTable(checkString(state, 1), checkInt(state, 2));
            return 0;
        });
        setFunction(lua, "endTable", state -> {
            ImGui.endTable();
            return 0;
        });
        setFunction(lua, "tableNextRow", state -> {
            ImGui.tableNextRow();
            return 0;
        });
        setFunction(lua, "tableSetColumnIndex", state -> {
            ImGui.tableSetColumnIndex(checkInt(state, 1));
            return 0;
        });
        setFunction(lua, "tableGetColumnCount", state -> {
            state.push(ImGui.tableGetColumnCount());
            return 1;
        });

        setFunction(lua, "combo", state -> {
            ImInt currentItem = new ImInt(checkInt(state, 2) - 1); // Lua indices are one-based.
            boolean selected = ImGui.combo(checkString(state, 1), currentItem, comboItems(checkBytes(state, 3)));
            state.push(selected);
            state.push(currentItem.get() + 1);
            return 2;
        });

        setFunction(lua, "beginMenuBar", state -> {
            state.push(ImGui.beginMenuBar());
            return 1;
        });
        setFunction(lua, "beginMenu", state -> {
            if (state.getTop() == 1) {
                state.push(ImGui.beginMenu(checkString(state, 1)));
            } else {
                state.push(ImGui.beginMenu(checkString(state, 1), state.toBoolean(2)));
            }
            return 1;
        });
        setFunction(lua, "menuItem", state -> {
            if (state.getTop() == 1) {
                state.push(ImGui.menuItem(checkString(state, 1)));
            } else {
                state.push(ImGui.menuItem(checkString(state, 1), null, false, state.toBoolean(2)));
            }
            return 1;
        });
        setFunction(lua, "endMenu", state -> {
            ImGui.endMenu();
            return 0;
        });
        setFunction(lua, "endMenuBar", state -> {
            ImGui.endMenuBar();
            return 0;
        });

        setFunction(lua, "isItemFocused", state -> {
            state.push(ImGui.isItemFocused());
            return 1;
        });
        setFunction(lua, "setKeyboardFocusHere", state -> {
            ImGui.setKeyboardFocusHere(checkInt(state, 1));
            return 0;
        });
    }

    private static void initLayoutFunctions(Lua lua) {
        setFunction(lua, "sameLine", state -> {
            ImGui.sameLine();
            return 0;
        });
        setFunction(lua, "getFrameHeightWithSpacing", state -> {
            state.push(ImGui.getFrameHeightWithSpacing());
            return 1;
        });
        setFunction(lua, "alignTextToFramePadding", state -> {
            ImGui.alignTextToFramePadding();
            return 0;
        });
        setFunction(lua, "dummy", state -> {
            ImGui.dummy(checkFloat(state, 1), checkFloat(state, 2));
            return 0;
        });
        setFunction(lua, "isMouseHoveringRect", state -> {
            state.push(ImGui.isMouseHoveringRect(checkFloat(state, 1), checkFloat(state, 2), checkFloat(state, 3),
                    checkFloat(state, 4)));
            return 1;
        });
        setFunction(lua, "separator", state -> {
            ImGui.separator();
            return 0;
        });
    }

    /**
     * {@code inputTextWithHint(label, hint, text, flags[, callback])} returns the new text and whether the widget was
     * activated. The callback takes the event flag and the history step, and returns the text to put into the field.
     */
    private static int inputTextWithHint(Lua lua) {
        String label = checkString(lua, 1);
        String hint = checkString(lua, 2);
        ImString text = new ImString(checkString(lua, 3));
        text.inputData.isResizable = true;
        int flags = checkInt(lua, 4);

        boolean selected;
        if (lua.getTop() >= 5 && lua.isFunction(5)) {
            HistoryCallback callback = new HistoryCallback(lua);
            selected = ImGui.inputTextWithHint(label, hint, text, flags, callback);
            if (callback.error != null)
                throw callback.error;
        } else {
            selected = ImGui.inputTextWithHint(label, hint, text, flags);
        }

        lua.push(text.get());
        lua.push(selected);
        return 2;
    }

    private static final class HistoryCallback extends ImGuiInputTextCallback {
        private final Lua _lua;
        private RuntimeException error; // Exceptions can't pass through the native caller.

        HistoryCallback(Lua lua) {
            _lua = lua;
        }

        @Override
        public void accept(ImGuiInputTextCallbackData data) {
            if (data.getEventFlag() != ImGuiInputTextFlags.CallbackHistory)
                return;

            int key = data.getEventKey();
            int step = key == ImGuiKey.UpArrow ? -1 : key == ImGuiKey.DownArrow ? 1 : 0;

            try {
                _lua.pushValue(5);
                _lua.push(data.getEventFlag());
                _lua.push(step);
                _lua.pCall(2, 1);
                String text = checkString(_lua, -1);
                _lua.pop(1);

                data.deleteChars(0, data.getBufTextLen());
                data.insertChars(0, text);
            } catch (LuaException | OeException e) {
                error = e;
            }
        }
    }

    /**
     * @param items                         Zero-separated list of items, ending at the first empty one.
     * @return                              The items.
     */
    static String[] comboItems(byte[] items) {
        List<String> result = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= items.length; i++) {
            if (i < items.length && items[i] != 0)
                continue;
            if (i == start)
                break;
            result.add(new String(items, start, i - start, StandardCharsets.UTF_8));
            start = i + 1;
        }
        return result.toArray(String[]::new);
    }

    private static int checkInt(Lua lua, int index) {
        return (int) checkInteger(lua, index);
    }

    private static void initEnums(Lua lua) {
        setEnum(lua, ImGuiWindowFlags.class,
                "None", "NoTitleBar", "NoResize", "NoMove", "NoScrollbar", "NoScrollWithMouse", "NoCollapse",
                "AlwaysAutoResize", "NoBackground", "NoSavedSettings", "NoMouseInputs", "MenuBar",
                "HorizontalScrollbar", "NoFocusOnAppearing", "NoBringToFrontOnFocus", "AlwaysVerticalScrollbar",
                "AlwaysHorizontalScrollbar", "NoNavInputs", "NoNavFocus", "UnsavedDocument", "NoDocking", "NoNav",
                "NoDecoration", "NoInputs", "ChildWindow", "Tooltip", "Popup", "Modal", "ChildMenu", "DockNodeHost");

        setEnum(lua, ImGuiFocusedFlags.class,
                "None", "ChildWindows", "RootWindow", "AnyWindow", "RootAndChildWindows");

        setEnum(lua, ImGuiHoveredFlags.class,
                "None", "ChildWindows", "RootWindow", "AnyWindow", "AllowWhenBlockedByPopup",
                "AllowWhenBlockedByActiveItem", "AllowWhenOverlapped", "AllowWhenDisabled", "RectOnly",
                "RootAndChildWindows");

        setEnum(lua, ImGuiCond.class,
                "None", "Always", "Once", "FirstUseEver", "Appearing");

        setEnum(lua, ImGuiCol.class,
                "Text", "TextDisabled", "WindowBg", "ChildBg", "PopupBg", "Border", "BorderShadow", "FrameBg",
                "FrameBgHovered", "FrameBgActive", "TitleBg", "TitleBgActive", "TitleBgCollapsed", "MenuBarBg",
                "ScrollbarBg", "ScrollbarGrab", "ScrollbarGrabHovered", "ScrollbarGrabActive", "CheckMark",
                "SliderGrab", "SliderGrabActive", "Button", "ButtonHovered", "ButtonActive", "Header",
                "HeaderHovered", "HeaderActive", "Separator", "SeparatorHovered", "SeparatorActive", "ResizeGrip",
                "ResizeGripHovered", "ResizeGripActive", "Tab", "TabHovered", "TabActive", "TabUnfocused",
                "TabUnfocusedActive", "DockingPreview", "DockingEmptyBg", "PlotLines", "PlotLinesHovered",
                "PlotHistogram", "PlotHistogramHovered", "TableHeaderBg", "TableBorderStrong", "TableBorderLight",
                "TableRowBg", "TableRowBgAlt", "TextSelectedBg", "DragDropTarget", "NavHighlight",
                "NavWindowingHighlight", "NavWindowingDimBg", "ModalWindowDimBg");

        setEnum(lua, ImGuiStyleVar.class,
                "Alpha", "WindowPadding", "WindowRounding", "WindowBorderSize", "WindowMinSize", "WindowTitleAlign",
                "ChildRounding", "ChildBorderSize", "PopupRounding", "PopupBorderSize", "FramePadding",
                "FrameRounding", "FrameBorderSize", "ItemSpacing", "ItemInnerSpacing", "IndentSpacing",
                "ScrollbarSize", "ScrollbarRounding", "GrabMinSize", "GrabRounding", "TabRounding",
                "SelectableTextAlign", "ButtonTextAlign", "COUNT");

        setEnum(lua, ImGuiDir.class,
                "None", "Left", "Right", "Up", "Down", "COUNT");

        setEnum(lua, ImGuiComboFlags.class,
                "None", "PopupAlignLeft", "HeightSmall", "HeightRegular", "HeightLarge", "HeightLargest",
                "NoArrowButton", "NoPreview", "HeightMask");

        setEnum(lua, ImGuiInputTextFlags.class,
                "None", "CharsDecimal", "CharsHexadecimal", "CharsUppercase", "CharsNoBlank", "AutoSelectAll",
                "EnterReturnsTrue", "CallbackCompletion", "CallbackHistory", "CallbackAlways", "CallbackCharFilter",
                "AllowTabInput", "CtrlEnterForNewLine", "NoHorizontalScroll", "AlwaysOverwrite", "ReadOnly",
                "Password", "NoUndoRedo", "CharsScientific", "CallbackResize");

        setEnum(lua, ImGuiColorEditFlags.class,
                "None", "NoAlpha", "NoPicker", "NoOptions", "NoSmallPreview", "NoInputs", "NoTooltip", "NoLabel",
                "NoSidePreview", "NoDragDrop", "NoBorder", "AlphaBar", "AlphaPreview", "AlphaPreviewHalf", "HDR",
                "DisplayRGB", "DisplayHSV", "DisplayHex", "Uint8", "Float", "PickerHueBar", "PickerHueWheel",
                "InputRGB", "InputHSV");

        setEnum(lua, ImGuiTreeNodeFlags.class,
                "None", "Selected", "Framed", "NoTreePushOnOpen", "NoAutoOpenOnLog", "DefaultOpen",
                "OpenOnDoubleClick", "OpenOnArrow", "Leaf", "Bullet", "FramePadding", "SpanAvailWidth",
                "SpanFullWidth", "NavLeftJumpsBackHere", "CollapsingHeader");

        setEnum(lua, ImGuiSelectableFlags.class,
                "None", "DontClosePopups", "SpanAllColumns", "AllowDoubleClick", "Disabled");

        setEnum(lua, ImGuiPopupFlags.class,
                "None", "MouseButtonLeft", "MouseButtonRight", "MouseButtonMiddle", "MouseButtonMask_",
                "NoOpenOverExistingPopup", "NoOpenOverItems", "AnyPopupId", "AnyPopupLevel", "AnyPopup");

        setEnum(lua, ImGuiTabBarFlags.class,
                "None", "Reorderable", "AutoSelectNewTabs", "TabListPopupButton", "NoCloseWithMiddleMouseButton",
                "NoTabListScrollingButtons", "NoTooltip", "FittingPolicyResizeDown", "FittingPolicyScroll",
                "FittingPolicyMask_", "FittingPolicyDefault_");

        setEnum(lua, ImGuiTabItemFlags.class,
                "None", "UnsavedDocument", "SetSelected", "NoCloseWithMiddleMouseButton", "NoPushId", "NoTooltip");

        setEnum(lua, ImGuiDockNodeFlags.class,
                "None", "KeepAliveOnly", "NoDockingInCentralNode", "PassthruCentralNode", "NoSplit", "NoResize",
                "AutoHideTabBar");

        setEnum(lua, ImGuiMouseButton.class,
                "ImGuiMouseButton_Left", "ImGuiMouseButton_Right", "ImGuiMouseButton_Middle",
                "ImGuiMouseButton_COUNT");

        setEnum(lua, ImGuiKey.class,
                "Tab", "LeftArrow", "RightArrow", "UpArrow", "DownArrow", "PageUp", "PageDown", "Home", "End",
                "Insert", "Delete", "Backspace", "Space", "Enter", "Escape", "A", "C", "V", "X", "Y", "Z", "COUNT");

        setEnum(lua, ImGuiMouseCursor.class,
                "None", "Arrow", "TextInput", "ResizeAll", "ResizeNS", "ResizeEW", "ResizeNESW", "ResizeNWSE", "Hand",
                "NotAllowed", "COUNT");
    }

    /**
     * Sets {@code table[name]} to a read-only enum table, where the table is on top of the stack.
     *
     * @param lua                           Lua state.
     * @param flags                         ImGui constants class, the table gets its name.
     * @param keys                          Keys of the table.
     */
    private static void setEnum(Lua lua, Class<?> flags, String... keys) {
        Object[] entries = new Object[keys.length * 2];
        for (int i = 0; i < keys.length; i++) {
            entries[2 * i] = keys[i];
            entries[2 * i + 1] = LuaHelpers.constant(flags, constantName(keys[i]));
        }
        LuaHelpers.setReadOnlyEnum(lua, flags.getSimpleName(), entries);
    }

    private static String constantName(String key) {
        if (key.equals("HeightMask"))
            return "HeightMask_";
        return key.replace("ImGuiMouseButton_", "");
    }
}
