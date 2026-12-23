package org.jenroth.engine;

import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

public enum PartyFlag implements IntEnum {
    PARTY_FLAG_0002(2), // was force drawing
    PARTY_FLAG_WATER_DAMAGE(4),
    PARTY_FLAG_AIRBORNE(8),
    PARTY_FLAG_ALERT_RED(16),
    PARTY_FLAG_ALERT_YELLOW(32),
    PARTY_FLAG_STANDING_ON_WATER(128),
    // In vanilla landing flag used to control for no damage landings
    // OE now uses this as a flag for landing from flight
    PARTY_FLAG_LANDING(256),
    PARTY_FLAG_BURNING(512),

    // New to OE - flag used to negate landing damage after jumping
    PARTY_FLAG_JUMPING(1024);

    public static final Flags<PartyFlag> PARTY_FLAG_ALERT_RED_OR_YELLOW = Flags.fromValue(0x30);

    private final int value;

    PartyFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PartyFlag of(int value) {
        return IntEnum.of(PartyFlag.class, value);
    }
}
