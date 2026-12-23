package org.jenroth.engine.evt;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

// TODO(Nik-RE-dev): currently exclusive for MM7, need to be independent from players number
// TODO(captainurist): rename PLAYER to CHARACTER in the values.
public enum EvtTargetCharacter implements IntEnum {
    CHOOSE_PLAYER1(0),
    CHOOSE_PLAYER2(1),
    CHOOSE_PLAYER3(2),
    CHOOSE_PLAYER4(3),

    CHOOSE_ACTIVE(4),
    CHOOSE_PARTY(5),
    CHOOSE_RANDOM(6);

    public static final EvtTargetCharacter CHOOSE_FIRST_PLAYER = CHOOSE_PLAYER1;
    public static final EvtTargetCharacter CHOOSE_LAST_PLAYER = CHOOSE_PLAYER4;

    public static final EnumSerializer<EvtTargetCharacter> SERIALIZER =
            EnumSerializer.builder(EvtTargetCharacter.class, CASE_SENSITIVE)
                .add(CHOOSE_PLAYER1, "0") // MMExtension counts the players from 0.
                .add(CHOOSE_PLAYER2, "1")
                .add(CHOOSE_PLAYER3, "2")
                .add(CHOOSE_PLAYER4, "3")
                .add(CHOOSE_ACTIVE, "Current")
                .add(CHOOSE_PARTY, "All")
                .add(CHOOSE_RANDOM, "Random")
                .register();

    private final int value;

    EvtTargetCharacter(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtTargetCharacter of(int value) {
        return IntEnum.of(EvtTargetCharacter.class, value);
    }
}
