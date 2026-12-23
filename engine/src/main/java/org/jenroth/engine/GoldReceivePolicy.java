package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

/**
 * Controls gold receiving mechanics.
 */
public enum GoldReceivePolicy implements IntEnum {
    GOLD_RECEIVE_SHARE(0), // default behaviour: receive gold and share it with hirelings
    GOLD_RECEIVE_NOSHARE_MSG(1), // receive gold without sharing, displays status message
    GOLD_RECEIVE_NOSHARE_SILENT(2); // receive gold without sharing and status message

    private final int value;

    GoldReceivePolicy(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static GoldReceivePolicy of(int value) {
        return IntEnum.of(GoldReceivePolicy.class, value);
    }
}
