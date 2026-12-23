package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum VisObjectType implements IntEnum {
    VisObjectType_Any(0),
    VisObjectType_Sprite(1),
    VisObjectType_Face(2);

    private final int value;

    VisObjectType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static VisObjectType of(int value) {
        return IntEnum.of(VisObjectType.class, value);
    }
}
