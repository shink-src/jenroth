package org.jenroth.engine.objects;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum ChestFlag implements IntEnum {
    CHEST_TRAPPED(1),
    CHEST_ITEMS_PLACED(2),
    CHEST_OPENED(4);

    public static final EnumSerializer<ChestFlag> SERIALIZER =
            EnumSerializer.builder(ChestFlag.class, CASE_SENSITIVE)
                .add(CHEST_TRAPPED, "Trapped")
                .add(CHEST_ITEMS_PLACED, "ItemsPlaced")
                .add(CHEST_OPENED, "Identified") // TODO(captainurist): the two names disagree, find out which one is right.
                .register();

    private final int value;

    ChestFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ChestFlag of(int value) {
        return IntEnum.of(ChestFlag.class, value);
    }
}
