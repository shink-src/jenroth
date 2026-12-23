package org.jenroth.engine.tables;

import org.jenroth.utility.IntEnum;

// TODO(Nik-RE-dev): It seems that two greet flags are used purely because it's modification is performed
//                   before greeting string is constructed. It is also ensures that NPC in multi-NPC houses
//                   always greet you with first line until you leave the house.
//                   Ideally there should be only one flag.
public enum NpcFlag implements IntEnum {
    NPC_GREETED_FIRST(0x01), // NPC has been greeted first time
    NPC_GREETED_SECOND(0x02), // NPC has been greeted second time
    NPC_HIRED(0x80); // NPC is hired

    private final int value;

    NpcFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static NpcFlag of(int value) {
        return IntEnum.of(NpcFlag.class, value);
    }
}
