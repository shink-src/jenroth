package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum GameState implements IntEnum {
    GAME_STATE_PLAYING(0),
    GAME_FINISHED(1),
    GAME_STATE_CHANGE_LOCATION(2),
    GAME_STATE_LOADING_GAME(3),
    GAME_STATE_NEWGAME_OUT_GAMEMENU(4),
    GAME_STATE_5(5),
    GAME_STATE_STARTING_NEW_GAME(6),
    GAME_STATE_GAME_QUITTING_TO_MAIN_MENU(7),
    GAME_STATE_PARTY_DIED(8),
    GAME_STATE_FINAL_WINDOW(9),
    GAME_STATE_A(10);

    private final int value;

    GameState(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static GameState of(int value) {
        return IntEnum.of(GameState.class, value);
    }
}
