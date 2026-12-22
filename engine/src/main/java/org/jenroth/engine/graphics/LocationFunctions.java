package org.jenroth.engine.graphics;

import org.jenroth.engine.LevelType;
import org.jenroth.engine.LocationInfo;
import org.jenroth.library.config.ConfigEntry;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;

// TODO(captainurist): move to Engine/ and drop the Location- prefix, should be MapSmth.
public final class LocationFunctions {
    public static LevelType uCurrentlyLoadedLevelType = LevelType.LEVEL_NULL;

    /** Overrides the {@code debug.FloorChecksEps} entry of {@code engine->config} when set. */
    public static ConfigEntry<Integer> FloorChecksEps;

    private LocationFunctions() {}

    static int floorChecksEps() {
        if (FloorChecksEps != null)
            return FloorChecksEps.value();
        return engine.config.debug.FloorChecksEps.value();
    }

    //----- (00450DA3) --------------------------------------------------------
    public static boolean GetAlertStatus() {
        // TODO(captainurist): indoor & outdoor messed up, is this a bug? Vanilla MM7 does the same, while evt's
        //                     VAR_AlertStatus reads the current location's.
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            return pOutdoor.ddm.alertStatus;
        return uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && pIndoor.dlv.alertStatus;
    }

    public static LocationInfo currentLocationInfo() {
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            return pIndoor.dlv;
        } else {
            assert uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
            return pOutdoor.ddm;
        }
    }
}
