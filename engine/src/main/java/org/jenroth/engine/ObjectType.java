package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): rename according to codestyle
public enum ObjectType implements IntEnum {
    OBJECT_None(0x0),
    OBJECT_Door(0x1), // Pid id is index in pIndoor.pDoors.
    OBJECT_Sprite(0x2), // Pid id is index in pSpriteObjects array.
    OBJECT_Actor(0x3), // Pid id is index in pActors array.
    OBJECT_Character(0x4), // Pid id is character index in [0..3].
    OBJECT_Decoration(0x5), // Pid id is index in pLevelDecorations array.
    OBJECT_Face(0x6), // Pid id is the face index in the current location.
    OBJECT_Light(0x7);

    private final int value;

    ObjectType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ObjectType of(int value) {
        return IntEnum.of(ObjectType.class, value);
    }
}
