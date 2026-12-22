package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class CharacterConditions_MM7 implements BinaryWritable {
    public static final int SIZE = 0xA0;

    public long[] times = new long[19];
    public long unused; // Conditions array was originally 20 elements long, but there's only 19 conditions in the game.

    public static CharacterConditions_MM7 read(BinaryReader reader) {
        CharacterConditions_MM7 result = new CharacterConditions_MM7();
        result.times = reader.i64Array(19);
        result.unused = reader.i64();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert times.length == 19;
        writer.i64Array(times);
        writer.i64(unused);
    }
}
