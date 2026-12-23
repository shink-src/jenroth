package org.jenroth.engine.evt;

import org.jenroth.utility.IntEnum;

/**
 * How an evt timer fires, and what its `duration` means.
 */
public enum EvtTimerType implements IntEnum {
    EVT_TIMER_INTERVAL(0), // Fires every `duration` that the party spends on the map, counted from the map load.
    EVT_TIMER_DAILY(1), // Fires every day, `duration` past midnight.
    EVT_TIMER_WEEKLY(2), // Fires every 7 days, counted from the last visit to the map. Has no `duration`.
    EVT_TIMER_MONTHLY(3), // Fires every 28 days, counted from the last visit to the map. Has no `duration`.
    EVT_TIMER_YEARLY(4); // Fires every year, counted from the last visit to the map. Has no `duration`.

    private final int value;

    EvtTimerType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtTimerType of(int value) {
        return IntEnum.of(EvtTimerType.class, value);
    }
}
