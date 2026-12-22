package org.jenroth.scripting;

import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.scripting.LuaHelpers.checkInteger;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.utility.IntEnum;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.audio"}. */
public final class AudioBindings implements IBindings {
    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setFunction(lua, "playSound", state -> {
            SoundId soundId = new SoundId((int) checkInteger(state, 1));
            SoundPlaybackMode mode = IntEnum.of(SoundPlaybackMode.class, (int) checkInteger(state, 2));
            pAudioPlayer.playSound(soundId, mode);
            return 0;
        });
        setFunction(lua, "playMusic", state -> {
            pAudioPlayer.MusicPlayTrack(IntEnum.of(MusicId.class, (int) checkInteger(state, 1)));
            return 0;
        });
    }
}
