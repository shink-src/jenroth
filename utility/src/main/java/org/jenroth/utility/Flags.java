package org.jenroth.utility;

/**
 * Immutable set of flags, the port of C++ {@code Flags<Enum>}. The values of the enum are the bits.
 *
 * @param value                             The raw bits.
 * @param <E>                               Enum of the flag bits.
 */
public record Flags<E extends IntEnum>(int value) {
    public static <E extends IntEnum> Flags<E> none() {
        return new Flags<>(0);
    }

    public static <E extends IntEnum> Flags<E> of(E flag) {
        return new Flags<>(flag.value());
    }

    @SafeVarargs
    public static <E extends IntEnum> Flags<E> of(E... flags) {
        int result = 0;
        for (E flag : flags)
            result |= flag.value();
        return new Flags<>(result);
    }

    public static <E extends IntEnum> Flags<E> fromValue(int value) {
        return new Flags<>(value);
    }

    /** {@code flags | flag}. */
    public Flags<E> with(E flag) {
        return new Flags<>(value | flag.value());
    }

    /** {@code flags | other}. */
    public Flags<E> with(Flags<E> other) {
        return new Flags<>(value | other.value);
    }

    /** {@code set ? flags | flag : flags & ~flag}. */
    public Flags<E> with(E flag, boolean set) {
        return set ? with(flag) : without(flag);
    }

    /** {@code flags & ~flag}. */
    public Flags<E> without(E flag) {
        return new Flags<>(value & ~flag.value());
    }

    /** {@code flags & ~other}. */
    public Flags<E> without(Flags<E> other) {
        return new Flags<>(value & ~other.value);
    }

    /** {@code flags & flag}. */
    public Flags<E> and(E flag) {
        return new Flags<>(value & flag.value());
    }

    /** {@code flags & other}. */
    public Flags<E> and(Flags<E> other) {
        return new Flags<>(value & other.value);
    }

    /** {@code ~flags}. */
    public Flags<E> inverted() {
        return new Flags<>(~value);
    }

    /** The truth value of {@code flags & flag}. */
    public boolean has(E flag) {
        return (value & flag.value()) != 0;
    }

    /** The truth value of {@code flags & other}. */
    public boolean hasAny(Flags<E> other) {
        return (value & other.value) != 0;
    }

    public boolean isEmpty() {
        return value == 0;
    }

    @Override
    public String toString() {
        return "0x" + Integer.toHexString(value);
    }
}
