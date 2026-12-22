package org.jenroth.engine.snapshots;

import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class Chest_MM7 implements BinaryWritable {
    public static final int SIZE = 5324;

    public int chestTypeId; // Index into chest table to get chest size & texture, in mm7 that's a value in [0, 7].
    public int flags;
    public Item_MM7[] items = Stream.generate(Item_MM7::new).limit(140).toArray(Item_MM7[]::new);
    public short[] inventoryMatrix = new short[140];

    public static Chest_MM7 read(BinaryReader reader) {
        Chest_MM7 result = new Chest_MM7();
        result.chestTypeId = reader.u16();
        result.flags = reader.u16();
        reader.array(result.items, Item_MM7::read);
        result.inventoryMatrix = reader.i16Array(140);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u16(chestTypeId);
        writer.u16(flags);
        assert items.length == 140;
        writer.elements(items);
        assert inventoryMatrix.length == 140;
        writer.i16Array(inventoryMatrix);
    }
}
