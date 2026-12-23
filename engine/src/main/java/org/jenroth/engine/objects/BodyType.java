package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Paperdoll body shape. Elves and goblins use the human bodies.
 *
 * Values are the body number in paperdoll texture names, e.g. `pc23v1Bod`.
 */
public enum BodyType implements IntEnum {
    BODY_TYPE_HUMAN_MALE(1),
    BODY_TYPE_HUMAN_FEMALE(2),
    BODY_TYPE_DWARF_MALE(3),
    BODY_TYPE_DWARF_FEMALE(4);

    public static final BodyType BODY_TYPE_FIRST = BODY_TYPE_HUMAN_MALE;
    public static final BodyType BODY_TYPE_LAST = BODY_TYPE_DWARF_FEMALE;

    private final int value;

    BodyType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static BodyType of(int value) {
        return IntEnum.of(BodyType.class, value);
    }
}
