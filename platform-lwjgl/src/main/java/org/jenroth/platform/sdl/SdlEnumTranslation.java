package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLGamepad.*;
import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLLog.*;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLVideo.*;

import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformOpenGLProfile;
import org.jenroth.library.platform.PlatformVSyncMode;
import org.jenroth.utility.Flags;

/**
 * Translations between SDL and platform values.
 */
public final class SdlEnumTranslation {
    private SdlEnumTranslation() {}

    public static PlatformKey translateSdlKey(int key) {
        return switch (key) {
            case SDLK_F1 -> PlatformKey.KEY_F1;
            case SDLK_F2 -> PlatformKey.KEY_F2;
            case SDLK_F3 -> PlatformKey.KEY_F3;
            case SDLK_F4 -> PlatformKey.KEY_F4;
            case SDLK_F5 -> PlatformKey.KEY_F5;
            case SDLK_F6 -> PlatformKey.KEY_F6;
            case SDLK_F7 -> PlatformKey.KEY_F7;
            case SDLK_F8 -> PlatformKey.KEY_F8;
            case SDLK_F9 -> PlatformKey.KEY_F9;
            case SDLK_F10 -> PlatformKey.KEY_F10;
            case SDLK_F11 -> PlatformKey.KEY_F11;
            case SDLK_F12 -> PlatformKey.KEY_F12;
            case SDLK_F13 -> PlatformKey.KEY_F13;
            case SDLK_F14 -> PlatformKey.KEY_F14;
            case SDLK_F15 -> PlatformKey.KEY_F15;
            case SDLK_F16 -> PlatformKey.KEY_F16;
            case SDLK_F17 -> PlatformKey.KEY_F17;
            case SDLK_F18 -> PlatformKey.KEY_F18;
            case SDLK_F19 -> PlatformKey.KEY_F19;
            case SDLK_F20 -> PlatformKey.KEY_F20;
            case SDLK_F21 -> PlatformKey.KEY_F21;
            case SDLK_F22 -> PlatformKey.KEY_F22;
            case SDLK_F23 -> PlatformKey.KEY_F23;
            case SDLK_F24 -> PlatformKey.KEY_F24;

            case SDLK_1 -> PlatformKey.KEY_DIGIT_1;
            case SDLK_2 -> PlatformKey.KEY_DIGIT_2;
            case SDLK_3 -> PlatformKey.KEY_DIGIT_3;
            case SDLK_4 -> PlatformKey.KEY_DIGIT_4;
            case SDLK_5 -> PlatformKey.KEY_DIGIT_5;
            case SDLK_6 -> PlatformKey.KEY_DIGIT_6;
            case SDLK_7 -> PlatformKey.KEY_DIGIT_7;
            case SDLK_8 -> PlatformKey.KEY_DIGIT_8;
            case SDLK_9 -> PlatformKey.KEY_DIGIT_9;
            case SDLK_0 -> PlatformKey.KEY_DIGIT_0;

            case SDLK_A -> PlatformKey.KEY_A;
            case SDLK_B -> PlatformKey.KEY_B;
            case SDLK_C -> PlatformKey.KEY_C;
            case SDLK_D -> PlatformKey.KEY_D;
            case SDLK_E -> PlatformKey.KEY_E;
            case SDLK_F -> PlatformKey.KEY_F;
            case SDLK_G -> PlatformKey.KEY_G;
            case SDLK_H -> PlatformKey.KEY_H;
            case SDLK_I -> PlatformKey.KEY_I;
            case SDLK_J -> PlatformKey.KEY_J;
            case SDLK_K -> PlatformKey.KEY_K;
            case SDLK_L -> PlatformKey.KEY_L;
            case SDLK_M -> PlatformKey.KEY_M;
            case SDLK_N -> PlatformKey.KEY_N;
            case SDLK_O -> PlatformKey.KEY_O;
            case SDLK_P -> PlatformKey.KEY_P;
            case SDLK_Q -> PlatformKey.KEY_Q;
            case SDLK_R -> PlatformKey.KEY_R;
            case SDLK_S -> PlatformKey.KEY_S;
            case SDLK_T -> PlatformKey.KEY_T;
            case SDLK_U -> PlatformKey.KEY_U;
            case SDLK_V -> PlatformKey.KEY_V;
            case SDLK_W -> PlatformKey.KEY_W;
            case SDLK_X -> PlatformKey.KEY_X;
            case SDLK_Y -> PlatformKey.KEY_Y;
            case SDLK_Z -> PlatformKey.KEY_Z;

            case SDLK_RETURN -> PlatformKey.KEY_RETURN;
            case SDLK_ESCAPE -> PlatformKey.KEY_ESCAPE;
            case SDLK_TAB -> PlatformKey.KEY_TAB;
            case SDLK_BACKSPACE -> PlatformKey.KEY_BACKSPACE;
            case SDLK_SPACE -> PlatformKey.KEY_SPACE;
            case SDLK_DECIMALSEPARATOR -> PlatformKey.KEY_DECIMAL;
            case SDLK_SEMICOLON -> PlatformKey.KEY_SEMICOLON;
            case SDLK_PERIOD -> PlatformKey.KEY_PERIOD;
            case SDLK_SLASH -> PlatformKey.KEY_SLASH;
            case SDLK_APOSTROPHE -> PlatformKey.KEY_SINGLEQUOTE;
            case SDLK_BACKSLASH -> PlatformKey.KEY_BACKSLASH;
            case SDLK_GRAVE -> PlatformKey.KEY_TILDE;

            case SDLK_KP_MINUS -> PlatformKey.KEY_SUBTRACT;
            case SDLK_KP_PLUS -> PlatformKey.KEY_ADD;
            case SDLK_COMMA -> PlatformKey.KEY_COMMA;
            case SDLK_LEFTBRACKET -> PlatformKey.KEY_LEFTBRACKET;
            case SDLK_RIGHTBRACKET -> PlatformKey.KEY_RIGHTBRACKET;

            case SDLK_LEFT -> PlatformKey.KEY_LEFT;
            case SDLK_RIGHT -> PlatformKey.KEY_RIGHT;
            case SDLK_UP -> PlatformKey.KEY_UP;
            case SDLK_DOWN -> PlatformKey.KEY_DOWN;

            case SDLK_PRINTSCREEN -> PlatformKey.KEY_PRINTSCREEN;

            case SDLK_INSERT -> PlatformKey.KEY_INSERT;
            case SDLK_HOME -> PlatformKey.KEY_HOME;
            case SDLK_END -> PlatformKey.KEY_END;
            case SDLK_PAGEUP -> PlatformKey.KEY_PAGEUP;
            case SDLK_PAGEDOWN -> PlatformKey.KEY_PAGEDOWN;
            case SDLK_DELETE -> PlatformKey.KEY_DELETE;
            case SDLK_SELECT -> PlatformKey.KEY_SELECT;

            case SDLK_LCTRL, SDLK_RCTRL -> PlatformKey.KEY_CONTROL;
            case SDLK_LALT, SDLK_RALT -> PlatformKey.KEY_ALT;
            case SDLK_LSHIFT, SDLK_RSHIFT -> PlatformKey.KEY_SHIFT;

            case SDLK_KP_0 -> PlatformKey.KEY_NUMPAD_0;
            case SDLK_KP_1 -> PlatformKey.KEY_NUMPAD_1;
            case SDLK_KP_2 -> PlatformKey.KEY_NUMPAD_2;
            case SDLK_KP_3 -> PlatformKey.KEY_NUMPAD_3;
            case SDLK_KP_4 -> PlatformKey.KEY_NUMPAD_4;
            case SDLK_KP_5 -> PlatformKey.KEY_NUMPAD_5;
            case SDLK_KP_6 -> PlatformKey.KEY_NUMPAD_6;
            case SDLK_KP_7 -> PlatformKey.KEY_NUMPAD_7;
            case SDLK_KP_8 -> PlatformKey.KEY_NUMPAD_8;
            case SDLK_KP_9 -> PlatformKey.KEY_NUMPAD_9;
            case SDLK_KP_ENTER -> PlatformKey.KEY_RETURN;

            default -> PlatformKey.KEY_NONE;
        };
    }

    public static PlatformKey translateSdlGamepadButton(int button) {
        return switch (button) {
            case SDL_GAMEPAD_BUTTON_SOUTH -> PlatformKey.KEY_GAMEPAD_A;
            case SDL_GAMEPAD_BUTTON_EAST -> PlatformKey.KEY_GAMEPAD_B;
            case SDL_GAMEPAD_BUTTON_WEST -> PlatformKey.KEY_GAMEPAD_X;
            case SDL_GAMEPAD_BUTTON_NORTH -> PlatformKey.KEY_GAMEPAD_Y;

            case SDL_GAMEPAD_BUTTON_DPAD_LEFT -> PlatformKey.KEY_GAMEPAD_LEFT;
            case SDL_GAMEPAD_BUTTON_DPAD_RIGHT -> PlatformKey.KEY_GAMEPAD_RIGHT;
            case SDL_GAMEPAD_BUTTON_DPAD_UP -> PlatformKey.KEY_GAMEPAD_UP;
            case SDL_GAMEPAD_BUTTON_DPAD_DOWN -> PlatformKey.KEY_GAMEPAD_DOWN;

            case SDL_GAMEPAD_BUTTON_LEFT_SHOULDER -> PlatformKey.KEY_GAMEPAD_L1;
            case SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER -> PlatformKey.KEY_GAMEPAD_R1;
            case SDL_GAMEPAD_BUTTON_LEFT_STICK -> PlatformKey.KEY_GAMEPAD_L3;
            case SDL_GAMEPAD_BUTTON_RIGHT_STICK -> PlatformKey.KEY_GAMEPAD_R3;

            case SDL_GAMEPAD_BUTTON_START -> PlatformKey.KEY_GAMEPAD_START;
            case SDL_GAMEPAD_BUTTON_BACK -> PlatformKey.KEY_GAMEPAD_BACK;

            case SDL_GAMEPAD_BUTTON_GUIDE -> PlatformKey.KEY_GAMEPAD_GUIDE;

            // On DS4 the touchpad works like a mouse by default and a tap is treated as a left mouse click, so
            // SDL_GAMEPAD_BUTTON_TOUCHPAD is not exposed.

            default -> PlatformKey.KEY_NONE;
        };
    }

    public static PlatformKey translateSdlGamepadAxis(int axis) {
        return switch (axis) {
            case SDL_GAMEPAD_AXIS_LEFTX -> PlatformKey.KEY_GAMEPAD_LEFTSTICK_RIGHT;
            case SDL_GAMEPAD_AXIS_LEFTY -> PlatformKey.KEY_GAMEPAD_LEFTSTICK_DOWN;
            case SDL_GAMEPAD_AXIS_RIGHTX -> PlatformKey.KEY_GAMEPAD_RIGHTSTICK_RIGHT;
            case SDL_GAMEPAD_AXIS_RIGHTY -> PlatformKey.KEY_GAMEPAD_RIGHTSTICK_DOWN;
            case SDL_GAMEPAD_AXIS_LEFT_TRIGGER -> PlatformKey.KEY_GAMEPAD_L2;
            case SDL_GAMEPAD_AXIS_RIGHT_TRIGGER -> PlatformKey.KEY_GAMEPAD_R2;
            default -> PlatformKey.KEY_NONE;
        };
    }

    public static Flags<PlatformModifier> translateSdlMods(int mods) {
        Flags<PlatformModifier> result = Flags.none();
        if (((mods & SDL_KMOD_SHIFT) != 0) ^ ((mods & SDL_KMOD_CAPS) != 0))
            result = result.with(PlatformModifier.MOD_SHIFT);
        if ((mods & SDL_KMOD_CTRL) != 0)
            result = result.with(PlatformModifier.MOD_CTRL);
        if ((mods & SDL_KMOD_ALT) != 0)
            result = result.with(PlatformModifier.MOD_ALT);
        if ((mods & SDL_KMOD_GUI) != 0)
            result = result.with(PlatformModifier.MOD_META);
        if ((mods & SDL_KMOD_NUM) != 0)
            result = result.with(PlatformModifier.MOD_NUM);
        return result;
    }

    public static PlatformMouseButton translateSdlMouseButton(int mouseButton) {
        return switch (mouseButton) {
            case SDL_BUTTON_LEFT -> PlatformMouseButton.BUTTON_LEFT;
            case SDL_BUTTON_MIDDLE -> PlatformMouseButton.BUTTON_MIDDLE;
            case SDL_BUTTON_RIGHT -> PlatformMouseButton.BUTTON_RIGHT;
            default -> PlatformMouseButton.BUTTON_NONE;
        };
    }

    public static Flags<PlatformMouseButton> translateSdlMouseButtons(int mouseButtons) {
        Flags<PlatformMouseButton> result = Flags.none();
        if ((mouseButtons & SDL_BUTTON_LMASK) != 0)
            result = result.with(PlatformMouseButton.BUTTON_LEFT);
        if ((mouseButtons & SDL_BUTTON_MMASK) != 0)
            result = result.with(PlatformMouseButton.BUTTON_MIDDLE);
        if ((mouseButtons & SDL_BUTTON_RMASK) != 0)
            result = result.with(PlatformMouseButton.BUTTON_RIGHT);
        return result;
    }

    public static int translatePlatformVSyncMode(PlatformVSyncMode vsyncMode) {
        return switch (vsyncMode) {
            case GL_VSYNC_NONE -> 0;
            case GL_VSYNC_ADAPTIVE -> -1;
            case GL_VSYNC_NORMAL -> 1;
        };
    }

    public static int translatePlatformOpenGLProfile(PlatformOpenGLProfile profile) {
        return switch (profile) {
            case GL_PROFILE_CORE -> SDL_GL_CONTEXT_PROFILE_CORE;
            case GL_PROFILE_COMPATIBILITY -> SDL_GL_CONTEXT_PROFILE_COMPATIBILITY;
            case GL_PROFILE_ES -> SDL_GL_CONTEXT_PROFILE_ES;
        };
    }

    public static int translatePlatformLogLevel(LogLevel logLevel) {
        return switch (logLevel) {
            case LOG_TRACE -> SDL_LOG_PRIORITY_VERBOSE;
            case LOG_DEBUG -> SDL_LOG_PRIORITY_DEBUG;
            case LOG_INFO -> SDL_LOG_PRIORITY_INFO;
            case LOG_WARNING -> SDL_LOG_PRIORITY_WARN;
            case LOG_ERROR -> SDL_LOG_PRIORITY_ERROR;
            case LOG_CRITICAL, LOG_NONE -> SDL_LOG_PRIORITY_CRITICAL; // SDL has nothing above critical.
        };
    }

    public static LogLevel translateSdlLogLevel(int logLevel) {
        return switch (logLevel) {
            case SDL_LOG_PRIORITY_VERBOSE -> LogLevel.LOG_TRACE;
            case SDL_LOG_PRIORITY_DEBUG -> LogLevel.LOG_DEBUG;
            case SDL_LOG_PRIORITY_INFO -> LogLevel.LOG_INFO;
            case SDL_LOG_PRIORITY_WARN -> LogLevel.LOG_WARNING;
            case SDL_LOG_PRIORITY_ERROR -> LogLevel.LOG_ERROR;
            case SDL_LOG_PRIORITY_CRITICAL -> LogLevel.LOG_CRITICAL;
            default -> {
                assert false;
                yield LogLevel.LOG_TRACE;
            }
        };
    }
}
