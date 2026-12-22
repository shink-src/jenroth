package org.jenroth.engine;

import java.util.stream.Stream;

import org.jenroth.core.time.Time;
import org.jenroth.engine.data.HouseId;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class PartyTimeStruct {
    public IndexedArray<HouseId, Time> bountyHuntNextGenTime = times(
            HouseId.HOUSE_FIRST_TOWN_HALL, HouseId.HOUSE_LAST_TOWN_HALL); // Size was 10 originally.
    public IndexedArray<HouseId, Time> shopNextRefreshTime = times(
            HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP);
    public IndexedArray<HouseId, Time> guildNextRefreshTime = times(
            HouseId.HOUSE_FIRST_MAGIC_GUILD, HouseId.HOUSE_LAST_MAGIC_GUILD);
    public IndexedArray<HouseId, Time> shopBanTimes = times(HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP);
    public Time[] CounterEventValues = times(10); // (0xACD314h in Silvo's binary)
    public Time[] HistoryEventTimes = times(29); // (0xACD364h in Silvo's binary)
    public Time[] _s_times = times(20); // 5d8 440h+8*51     //(0xACD44Ch in Silvo's binary)

    private static IndexedArray<HouseId, Time> times(HouseId first, HouseId last) {
        return IndexedArray.filled(Segment.of(first, last, HouseId::of), Time::new);
    }

    private static Time[] times(int size) {
        return Stream.generate(Time::new).limit(size).toArray(Time[]::new);
    }
}
