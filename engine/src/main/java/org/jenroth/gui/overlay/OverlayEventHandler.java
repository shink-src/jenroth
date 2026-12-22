package org.jenroth.gui.overlay;

import static org.jenroth.engine.Engine.engine;

import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformTextInputEvent;
import org.jenroth.library.platform.PlatformWheelEvent;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.library.platform.filters.PlatformEventFilter;

import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseButton;

/** Feeds the input events to ImGui and consumes the ones that ImGui wants to capture. */
public final class OverlayEventHandler implements PlatformEventFilter {
    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        return keyEvent(event, true);
    }

    @Override
    public boolean keyReleaseEvent(PlatformKeyEvent event) {
        return keyEvent(event, false);
    }

    @Override
    public boolean mouseMoveEvent(PlatformMouseEvent event) {
        if (hasContext())
            ImGui.getIO().addMousePosEvent(event.pos.x(), event.pos.y());
        return false;
    }

    @Override
    public boolean mousePressEvent(PlatformMouseEvent event) {
        return mouseEvent(event, true);
    }

    @Override
    public boolean mouseReleaseEvent(PlatformMouseEvent event) {
        return mouseEvent(event, false);
    }

    @Override
    public boolean wheelEvent(PlatformWheelEvent event) {
        if (!hasContext())
            return false;

        ImGuiIO io = ImGui.getIO();
        io.addMouseWheelEvent(-event.angleDelta.x(), event.angleDelta.y()); // ImGui scrolls left on positive x.
        return io.getWantCaptureMouse();
    }

    @Override
    public boolean textInputEvent(PlatformTextInputEvent event) {
        if (hasContext())
            ImGui.getIO().addInputCharactersUTF8(event.text);
        return false;
    }

    @Override
    public boolean activationEvent(PlatformWindowEvent event) {
        if (hasContext())
            ImGui.getIO().addFocusEvent(event.type == PlatformEventType.EVENT_WINDOW_ACTIVATE);
        return false;
    }

    static int imGuiButton(PlatformMouseButton button) {
        return switch (button) {
            case BUTTON_LEFT -> ImGuiMouseButton.Left;
            case BUTTON_RIGHT -> ImGuiMouseButton.Right;
            case BUTTON_MIDDLE -> ImGuiMouseButton.Middle;
            case BUTTON_NONE -> -1;
        };
    }

    /** Gamepad keys aren't passed to ImGui, its gamepad navigation isn't enabled. */
    static int imGuiKey(PlatformKey key) {
        if (key.compareTo(PlatformKey.KEY_F1) >= 0 && key.compareTo(PlatformKey.KEY_F24) <= 0)
            return ImGuiKey.F1 + (key.value() - PlatformKey.KEY_F1.value());
        if (key.compareTo(PlatformKey.KEY_DIGIT_0) >= 0 && key.compareTo(PlatformKey.KEY_DIGIT_9) <= 0)
            return ImGuiKey._0 + (key.value() - PlatformKey.KEY_DIGIT_0.value());
        if (key.compareTo(PlatformKey.KEY_A) >= 0 && key.compareTo(PlatformKey.KEY_Z) <= 0)
            return ImGuiKey.A + (key.value() - PlatformKey.KEY_A.value());
        if (key.compareTo(PlatformKey.KEY_NUMPAD_0) >= 0 && key.compareTo(PlatformKey.KEY_NUMPAD_9) <= 0)
            return ImGuiKey.Keypad0 + (key.value() - PlatformKey.KEY_NUMPAD_0.value());

        return switch (key) {
            case KEY_RETURN -> ImGuiKey.Enter;
            case KEY_ESCAPE -> ImGuiKey.Escape;
            case KEY_TAB -> ImGuiKey.Tab;
            case KEY_BACKSPACE -> ImGuiKey.Backspace;
            case KEY_SPACE -> ImGuiKey.Space;
            case KEY_ADD -> ImGuiKey.KeypadAdd;
            case KEY_SUBTRACT -> ImGuiKey.KeypadSubtract;
            case KEY_COMMA -> ImGuiKey.Comma;
            case KEY_LEFTBRACKET -> ImGuiKey.LeftBracket;
            case KEY_RIGHTBRACKET -> ImGuiKey.RightBracket;
            case KEY_DECIMAL -> ImGuiKey.KeypadDecimal;
            case KEY_SEMICOLON -> ImGuiKey.Semicolon;
            case KEY_PERIOD -> ImGuiKey.Period;
            case KEY_SLASH -> ImGuiKey.Slash;
            case KEY_SINGLEQUOTE -> ImGuiKey.Apostrophe;
            case KEY_BACKSLASH -> ImGuiKey.Backslash;
            case KEY_TILDE -> ImGuiKey.GraveAccent;
            case KEY_LEFT -> ImGuiKey.LeftArrow;
            case KEY_RIGHT -> ImGuiKey.RightArrow;
            case KEY_UP -> ImGuiKey.UpArrow;
            case KEY_DOWN -> ImGuiKey.DownArrow;
            case KEY_PRINTSCREEN -> ImGuiKey.PrintScreen;
            case KEY_INSERT -> ImGuiKey.Insert;
            case KEY_HOME -> ImGuiKey.Home;
            case KEY_END -> ImGuiKey.End;
            case KEY_PAGEUP -> ImGuiKey.PageUp;
            case KEY_PAGEDOWN -> ImGuiKey.PageDown;
            case KEY_DELETE -> ImGuiKey.Delete;
            case KEY_CONTROL -> ImGuiKey.LeftCtrl;
            case KEY_ALT -> ImGuiKey.LeftAlt;
            case KEY_SHIFT -> ImGuiKey.LeftShift;
            default -> ImGuiKey.None;
        };
    }

    private static boolean hasContext() {
        return ImGui.getCurrentContext().isValidPtr();
    }

    private static boolean keyEvent(PlatformKeyEvent event, boolean down) {
        if (!hasContext())
            return false;

        ImGuiIO io = ImGui.getIO();
        io.addKeyEvent(ImGuiKey.ImGuiMod_Ctrl, event.mods.has(PlatformModifier.MOD_CTRL));
        io.addKeyEvent(ImGuiKey.ImGuiMod_Shift, event.mods.has(PlatformModifier.MOD_SHIFT));
        io.addKeyEvent(ImGuiKey.ImGuiMod_Alt, event.mods.has(PlatformModifier.MOD_ALT));
        io.addKeyEvent(ImGuiKey.ImGuiMod_Super, event.mods.has(PlatformModifier.MOD_META));
        int key = imGuiKey(event.key);
        if (key != ImGuiKey.None)
            io.addKeyEvent(key, down);

        if (event.key == engine.config.keybindings.Console.value() || event.key == engine.config.gamepad.Console.value())
            return false; // Pass close console keys to the game to handle.

        return io.getWantCaptureKeyboard();
    }

    private static boolean mouseEvent(PlatformMouseEvent event, boolean down) {
        if (!hasContext())
            return false;

        ImGuiIO io = ImGui.getIO();
        io.addMousePosEvent(event.pos.x(), event.pos.y());
        int button = imGuiButton(event.button);
        if (button >= 0)
            io.addMouseButtonEvent(button, down);
        return io.getWantCaptureMouse();
    }
}
