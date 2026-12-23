package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

/**
 * Engine and application state bits, see `engineFlags`. Values are the bits of the same flag word at 0x6BE364 in
 * vanilla MM7.
 */
public enum EngineFlag implements IntEnum {
    ENGINE_SKIP_NEXT_WORLD_UPDATE(1), // Set on map change and on load, the next frame skips actor AI and input.
    ENGINE_DESKTOP_NOT_16BPP(2), // Vanilla MM7 refuses windowed mode then. Unused in OE.
    ENGINE_NO_MOVIES(4), // Vanilla MM7 nointro ini key, skips all fullscreen movies. Unused in OE.
    ENGINE_NO_LOGO(8), // Vanilla MM7 nologo ini key, never read. Unused in OE.
    ENGINE_NO_SOUND(16), // Vanilla MM7 -nosound switch and nosound ini key. Unused in OE.
    ENGINE_NO_WALK_SOUND(32), // Vanilla MM7 nowalksound ini key, never read. Unused in OE.
    ENGINE_NO_ANIM(64), // Vanilla MM7 -noanim switch, skips all fullscreen movies. Unused in OE.
    ENGINE_SKIP_NEXT_USER_INPUT(128), // Set after a level is prepared, the next input pass is dropped.
    ENGINE_APP_INACTIVE(256), // The window lost focus.
    ENGINE_GAME_TIMER_PAUSED_BEFORE_DEACTIVATE(512), // Don't resume the game timer when focus comes back.
    ENGINE_ANIM_TIMER_PAUSED_BEFORE_DEACTIVATE(1024), // Don't resume the animation timer when focus comes back.
    ENGINE_GAME_TIMER_PAUSED_BEFORE_MODE_SWITCH(2048), // The same around a fullscreen switch in vanilla MM7. Unused in OE.
    ENGINE_ANIM_TIMER_PAUSED_BEFORE_MODE_SWITCH(4096), // The same around a fullscreen switch in vanilla MM7. Unused in OE.
    ENGINE_LOADING_SAVEGAME(8192), // The map being loaded comes from a save, don't respawn or reinitialize it.
    ENGINE_ESCAPE_ENABLED(16384); // Escape can leave party creation. Vanilla MM7 also gates skipping movies on it.

    private final int value;

    EngineFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EngineFlag of(int value) {
        return IntEnum.of(EngineFlag.class, value);
    }
}
