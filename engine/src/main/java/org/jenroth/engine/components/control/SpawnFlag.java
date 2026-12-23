package org.jenroth.engine.components.control;

import org.jenroth.utility.IntEnum;

/** Post-spawn tweaks of {@link EngineController#spawnMonster}, {@code SpawnFlags} is {@code Flags<SpawnFlag>}. */
public enum SpawnFlag implements IntEnum {
    SPAWN_STATIONARY(0x1), // Set moveSpeed to 1 so that the monster stays in place.
    SPAWN_NO_RESISTANCES(0x2), // Zero out all resistances. Note that you might also want to set SPAWN_LEVEL_1.
    SPAWN_LEVEL_1(0x4), // Set level to 1. Level is used in to-hit, resistance and special attack rolls.
    SPAWN_FRIENDLY(0x8), // Make the monster friendly to the party, whatever the hostility table says about its type.

    // A predictable stationary target for damage-related tests.
    SPAWN_DUMMY(0x1 | 0x2 | 0x4);

    private final int value;

    SpawnFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
