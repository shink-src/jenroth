package org.jenroth.media.audio;

import java.util.HashMap;
import java.util.Map;

import org.jenroth.engine.data.SoundId;

public class SoundList {
    public static SoundList pSoundList;

    public final Map<SoundId, SoundInfo> _mapSounds = new HashMap<>(); // Filled by TableSerialization.

    /**
     * @param soundId                       Id of the sound to look up.
     * @return                              Sound with that id, or null if there is none.
     */
    public SoundInfo soundInfo(SoundId soundId) {
        return _mapSounds.get(soundId);
    }
}
