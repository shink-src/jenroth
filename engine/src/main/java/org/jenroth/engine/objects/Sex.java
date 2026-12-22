package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum Sex implements IntEnum {
    SEX_MALE(0),
    SEX_FEMALE(1);

    public static final Sex SEX_FIRST = SEX_MALE;
    public static final Sex SEX_LAST = SEX_FEMALE;

    private final int _value;

    Sex(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static Sex of(int value) {
        return IntEnum.of(Sex.class, value);
    }
}
