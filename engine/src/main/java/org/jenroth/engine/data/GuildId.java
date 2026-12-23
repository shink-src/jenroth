package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum GuildId implements IntEnum {
    GUILD_OF_ELEMENTS(0),
    GUILD_OF_SELF(1),
    GUILD_OF_AIR(2),
    GUILD_OF_EARTH(3),
    GUILD_OF_FIRE(4),
    GUILD_OF_WATER(5),
    GUILD_OF_BODY(6),
    GUILD_OF_MIND(7),
    GUILD_OF_SPIRIT(8),
    GUILD_OF_LIGHT(9),
    GUILD_OF_DARK(10);

    public static final GuildId GUILD_FIRST = GUILD_OF_ELEMENTS;
    public static final GuildId GUILD_LAST = GUILD_OF_DARK;

    private final int value;

    GuildId(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static GuildId of(int value) {
        return IntEnum.of(GuildId.class, value);
    }
}
