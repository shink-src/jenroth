package org.jenroth.engine.graphics;

import org.jenroth.engine.MapWeatherFlag;
import org.jenroth.utility.Flags;

/**
 * Weather state of an outdoor map, rolled on visit and persisted in the save.
 */
public class MapWeather {
    public String skyTextureName = "";
    public Flags<MapWeatherFlag> flags = Flags.none();
    public int fogWeakDistance = 0;
    public int fogStrongDistance = 0;

    public MapWeather copy() {
        MapWeather result = new MapWeather();
        result.skyTextureName = skyTextureName;
        result.flags = flags;
        result.fogWeakDistance = fogWeakDistance;
        result.fogStrongDistance = fogStrongDistance;
        return result;
    }
}
