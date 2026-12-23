package org.jenroth.engine.random;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum RandomEngineType implements IntEnum {
    RANDOM_ENGINE_MERSENNE_TWISTER(0),
    RANDOM_ENGINE_SEQUENTIAL(1);

    public static final RandomEngineType RANDOM_ENGINE_FIRST = RANDOM_ENGINE_MERSENNE_TWISTER;
    public static final RandomEngineType RANDOM_ENGINE_LAST = RANDOM_ENGINE_SEQUENTIAL;

    public static final EnumSerializer<RandomEngineType> SERIALIZER =
            EnumSerializer.builder(RandomEngineType.class, CASE_INSENSITIVE)
                .add(RANDOM_ENGINE_MERSENNE_TWISTER, "mersenne_twister")
                .add(RANDOM_ENGINE_SEQUENTIAL, "sequential")
                .register();

    private final int value;

    RandomEngineType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static RandomEngineType of(int value) {
        return IntEnum.of(RandomEngineType.class, value);
    }
}
