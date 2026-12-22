package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum NpcType implements IntEnum {
    NPC_TYPE_QUEST(1),
    NPC_TYPE_HIREABLE(2);

    private final int _value;

    NpcType(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static NpcType of(int value) {
        return IntEnum.of(NpcType.class, value);
    }
}
