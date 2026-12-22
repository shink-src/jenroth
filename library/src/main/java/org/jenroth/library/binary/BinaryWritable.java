package org.jenroth.library.binary;

/** Serialization of one value into a binary stream, implemented by packed structs. */
@FunctionalInterface
public interface BinaryWritable {
    void write(BinaryWriter writer);
}
