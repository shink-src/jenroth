package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

/**
 * MM7 has only one weather flag, but apparently we have more in MM8.
 *
 * @see https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Scripts/Structs/01%20common%20structs.lua#L412C8-L412C15
 */
public enum MapWeatherFlag implements IntEnum {
    MAP_WEATHER_FOGGY(1);

    private final int value;

    MapWeatherFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MapWeatherFlag of(int value) {
        return IntEnum.of(MapWeatherFlag.class, value);
    }
}
