package org.jenroth.media.audio;

import org.jenroth.engine.data.SoundFlag;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundType;
import org.jenroth.media.IAudioDataSource;
import org.jenroth.utility.Flags;

public class SoundInfo {
    public String name = "";
    public SoundType type = SoundType.SOUND_TYPE_UNKNOWN;
    public SoundId soundId = SoundId.SOUND_Invalid;
    public Flags<SoundFlag> flags = Flags.none();
    public IAudioDataSource dataSource = null;

    public boolean is3D() {
        return flags.has(SoundFlag.SOUND_FLAG_3D);
    }
}
