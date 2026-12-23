package org.jenroth.engine.objects;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum Mastery implements IntEnum {
    MASTERY_NONE(0),
    MASTERY_NOVICE(1),
    MASTERY_EXPERT(2),
    MASTERY_MASTER(3),
    MASTERY_GRANDMASTER(4);

    public static final Mastery MASTERY_FIRST = MASTERY_NOVICE;
    public static final Mastery MASTERY_LAST = MASTERY_GRANDMASTER;

    public static final EnumSerializer<Mastery> SERIALIZER =
            EnumSerializer.builder(Mastery.class, CASE_SENSITIVE)
                .add(MASTERY_NOVICE, "Novice")
                .add(MASTERY_EXPERT, "Expert")
                .add(MASTERY_MASTER, "Master")
                .add(MASTERY_GRANDMASTER, "GM")
                .register();

    private final int value;

    Mastery(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Mastery of(int value) {
        return IntEnum.of(Mastery.class, value);
    }
}
