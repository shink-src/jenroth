package org.jenroth.engine.data;

public final class SoundEnums {
    private SoundEnums() {
    }

    public static SoundId doorClosedSound(SoundId doorSound) {
        assert switch (doorSound.value()) {
            case SoundId.Values.SOUND_wood_door0101, SoundId.Values.SOUND_wood_door0201,
                    SoundId.Values.SOUND_wood_door0301, SoundId.Values.SOUND_wood_door0401,
                    SoundId.Values.SOUND_wood_door0501, SoundId.Values.SOUND_stone_door0101,
                    SoundId.Values.SOUND_stone_door0201, SoundId.Values.SOUND_stone_door0301,
                    SoundId.Values.SOUND_stone_door0401, SoundId.Values.SOUND_stone_door0501 -> true;
            default -> false;
        };
        return SoundId.of(doorSound.value() + 1);
    }
}
