package org.jenroth.engine;

/**
 * Object id packed into 16 bits as {@code (id << 3) + type}.
 */
public record Pid(int packed) {
    public static final int ID_MAX = 0xFFFF >> 3;

    public Pid {
        packed &= 0xFFFF;
    }

    public Pid() {
        this(0);
    }

    public Pid(ObjectType objectType, int id) {
        this((id << 3) + objectType.value());
        assert id >= 0 && id <= ID_MAX;
    }

    public static Pid door(int id) {
        return new Pid(ObjectType.OBJECT_Door, id);
    }

    public static Pid sprite(int id) {
        return new Pid(ObjectType.OBJECT_Sprite, id);
    }

    public static Pid actor(int id) {
        return new Pid(ObjectType.OBJECT_Actor, id);
    }

    public static Pid character(int id) {
        assert id >= 0 && id <= 5; // TODO(captainurist): Should be <= 3, but 4-5 are used for hirelings in UIMSG_OnCastTownPortal.
        return new Pid(ObjectType.OBJECT_Character, id);
    }

    public static Pid decoration(int id) {
        return new Pid(ObjectType.OBJECT_Decoration, id);
    }

    public static Pid face(int id) {
        return new Pid(ObjectType.OBJECT_Face, id);
    }

    /**
     * @return                          A dummy {@code Pid} that's valid, but doesn't represent any object.
     */
    public static Pid dummy() {
        return new Pid(ObjectType.OBJECT_Light, ID_MAX);
    }

    public static Pid fromPacked(int value) {
        return new Pid(value);
    }

    public ObjectType type() {
        return ObjectType.of(packed & 0x7);
    }

    public int id() {
        return packed >>> 3;
    }

    public boolean isValid() {
        return packed != 0;
    }
}
