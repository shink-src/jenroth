package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class PartyTimeStruct_MM7 implements BinaryWritable {
    public static final int SIZE = 0x678;

    public long[] bountyHuntingNextGenerationTime = new long[5];
    // Only first five elements are actually used, these are always zero.
    public long[] bountyHuntingNextGenerationTimeUnused = new long[5];
    public long shopsNextGenerationTime0; // Shop generation time for house id 0 which is invalid value.
    public long[] shopsNextGenerationTime = new long[52];
    public long[] guildsNextGenerationTime = new long[32];
    public long shopBanTime0;
    public long[] shopBanTimes = new long[52];
    public long[] counterEventValues = new long[10];
    public long[] historyEventTimes = new long[29];
    public long[] someOtherTimes = new long[20];

    public static PartyTimeStruct_MM7 read(BinaryReader reader) {
        PartyTimeStruct_MM7 result = new PartyTimeStruct_MM7();
        result.bountyHuntingNextGenerationTime = reader.i64Array(5);
        result.bountyHuntingNextGenerationTimeUnused = reader.i64Array(5);
        result.shopsNextGenerationTime0 = reader.i64();
        result.shopsNextGenerationTime = reader.i64Array(52);
        result.guildsNextGenerationTime = reader.i64Array(32);
        result.shopBanTime0 = reader.i64();
        result.shopBanTimes = reader.i64Array(52);
        result.counterEventValues = reader.i64Array(10);
        result.historyEventTimes = reader.i64Array(29);
        result.someOtherTimes = reader.i64Array(20);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert bountyHuntingNextGenerationTime.length == 5;
        writer.i64Array(bountyHuntingNextGenerationTime);
        assert bountyHuntingNextGenerationTimeUnused.length == 5;
        writer.i64Array(bountyHuntingNextGenerationTimeUnused);
        writer.i64(shopsNextGenerationTime0);
        assert shopsNextGenerationTime.length == 52;
        writer.i64Array(shopsNextGenerationTime);
        assert guildsNextGenerationTime.length == 32;
        writer.i64Array(guildsNextGenerationTime);
        writer.i64(shopBanTime0);
        assert shopBanTimes.length == 52;
        writer.i64Array(shopBanTimes);
        assert counterEventValues.length == 10;
        writer.i64Array(counterEventValues);
        assert historyEventTimes.length == 29;
        writer.i64Array(historyEventTimes);
        assert someOtherTimes.length == 20;
        writer.i64Array(someOtherTimes);
    }
}
