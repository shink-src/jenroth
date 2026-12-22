package org.jenroth.media.audio;

import static org.jenroth.engine.Engine.engine;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.MapId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.spells.Spells;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;

/**
 * The parts of the engine that the audio player calls into and that tests replace.
 */
interface AudioPlayerDeps {
    default GameConfig config() {
        return engine.config;
    }

    default ScreenType currentScreenType() {
        return GUIWindow.current_screen_type;
    }

    default int spellSoundId(SpellId spell) {
        return Spells.SpellSoundIds.get(spell);
    }

    default MapId currentLoadedMapId() {
        return engine._currentLoadedMapId;
    }

    default void notifyPlaySound(SoundId soundId) {
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_PLAY_SOUND, soundId);
    }
}
