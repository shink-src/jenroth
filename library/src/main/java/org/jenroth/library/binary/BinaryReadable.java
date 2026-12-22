package org.jenroth.library.binary;

/** Deserialization of one value from a binary stream, usually the {@code static read} method of a packed struct. */
@FunctionalInterface
public interface BinaryReadable<T> {
    T read(BinaryReader reader);
}
