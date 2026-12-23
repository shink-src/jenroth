package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum SoundPlaybackMode implements IntEnum {
    /** Normal sound, requires a pid. */
    SOUND_MODE_PID(0),

    /** For generic UI sounds, plays independently of other sounds. */
    SOUND_MODE_UI(1),

    /** Playing the same sound id in this mode stops the already running one. */
    SOUND_MODE_EXCLUSIVE(2),

    /** Playing the same sound id in this mode just ignores the playback request. */
    SOUND_MODE_NON_RESETTABLE(3),

    /** Only one walk sound can be playing at a time. Playing a new one stops the previous one. */
    SOUND_MODE_WALKING(4),

    /** Same as `SOUND_MODE_EXCLUSIVE`, but played back at music volume. */
    SOUND_MODE_MUSIC(5),

    /** Same as `SOUND_MODE_EXCLUSIVE`, but played back at speech volume. */
    SOUND_MODE_SPEECH(6),

    /** House door sounds, only one sound can be active at a time. */
    SOUND_MODE_HOUSE_DOOR(7),

    SOUND_MODE_HOUSE_SPEECH(8);

    private final int value;

    SoundPlaybackMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SoundPlaybackMode of(int value) {
        return IntEnum.of(SoundPlaybackMode.class, value);
    }
}
