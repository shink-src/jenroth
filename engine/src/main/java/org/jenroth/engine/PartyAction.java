package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum PartyAction implements IntEnum {
    PARTY_INVALID(0),
    PARTY_TurnLeft(1),
    PARTY_TurnRight(2),
    PARTY_StrafeLeft(3),
    PARTY_StrafeRight(4),
    PARTY_WalkForward(5),
    PARTY_WalkBackward(6),
    PARTY_LookUp(7),
    PARTY_LookDown(8),
    PARTY_CenterView(9),
    PARTY_unkA(10),
    PARTY_unkB(11),
    PARTY_Jump(12),
    PARTY_FlyUp(13),
    PARTY_FlyDown(14),
    PARTY_Land(15),
    PARTY_RunForward(16),
    PARTY_RunBackward(17),
    PARTY_FastTurnLeft(18),
    PARTY_FastTurnRight(19),
    PARTY_UNUSED(20), // was MouseLook

    PARTY_dword(0xffffffff);

    private final int value;

    PartyAction(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PartyAction of(int value) {
        return IntEnum.of(PartyAction.class, value);
    }
}
