package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum EngineCall implements IntEnum {
    CALL_PLAY_SOUND(0),
    CALL_DRAW_2D_TEXTURE(1),
    CALL_DRAW_MESSAGE_BOX(2),
    CALL_GUIWINDOW_DRAWTEXT(3),
    CALL_SPECIAL_ATTACK(4),
    CALL_PROCESS_UIMSG(5),
    CALL_PLAY_MOVIE(6);

    public static final EngineCall CALL_FIRST = CALL_PLAY_SOUND;
    public static final EngineCall CALL_LAST = CALL_PLAY_MOVIE;

    private final int value;

    EngineCall(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EngineCall of(int value) {
        return IntEnum.of(EngineCall.class, value);
    }
}
