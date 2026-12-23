package org.jenroth.engine;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum PartyAlignment implements IntEnum {
    PartyAlignment_Good(0),
    PartyAlignment_Neutral(1),
    PartyAlignment_Evil(2);

    public static final EnumSerializer<PartyAlignment> SERIALIZER =
            EnumSerializer.builder(PartyAlignment.class, CASE_INSENSITIVE)
                .add(PartyAlignment_Good, "good")
                .add(PartyAlignment_Neutral, "neutral")
                .add(PartyAlignment_Evil, "evil")
                .register();

    private final int value;

    PartyAlignment(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PartyAlignment of(int value) {
        return IntEnum.of(PartyAlignment.class, value);
    }
}
