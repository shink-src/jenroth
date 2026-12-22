package org.jenroth.engine;

import static org.jenroth.engine.Mm7_data.maxPartyAxisDistance;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.ODM_GetFloorLevel;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import org.jenroth.library.geometry.Vec3f;

/**
 * Where the party ends up and which way it faces, in absolute map coordinates.
 *
 * @param yaw                           -1 keeps the current yaw. Shipped scripts use it for the in-map teleporters
 *                                      in the Erathian Sewers and the Hall under the Hill, which move the party
 *                                      without turning it.
 */
public record PartyPlacement(Vec3f pos, int yaw, int pitch, int zSpeed) {
    // TODO(captainurist): pitch is assigned even when yaw is -1, so those teleporters do level the view. Every
    //                     shipped MoveToMap record carries pitch 0, so the data can't tell us whether -1 was
    //                     meant to keep both angles. Investigate.

    public PartyPlacement() {
        this(new Vec3f(), -1, 0, 0);
    }

    /**
     * Moves the party, or leaves it where it is and logs an error if the target is unusable - indoors that means a
     * position outside every sector, outdoors one past the map bounds. An outdoor position below the floor is only
     * warned about, the next update drops the party down onto it.
     *
     * @param placement                     Where to put the party, in the currently loaded map.
     */
    public static void placeParty(PartyPlacement placement) {
        Vec3f pos = placement.pos;

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            if (pIndoor.GetSector(pos) == 0) {
                MM_ERROR("placeParty - Cannot GetSector for target position ({}, {}, {}), skipping teleport",
                        pos.x(), pos.y(), pos.z());
                return;
            }
        } else {
            float newFloorLevel = ODM_GetFloorLevel(pos).z();
            if (pos.x() < -maxPartyAxisDistance || pos.x() > maxPartyAxisDistance
                    || pos.y() < -maxPartyAxisDistance || pos.y() > maxPartyAxisDistance) {
                MM_ERROR("placeParty - Target position ({}, {}, {}) is out of bounds, skipping teleport",
                        pos.x(), pos.y(), pos.z());
                return;
            }
            // Warn about teleport height - party will be correctly z positioned on next update
            if (pos.z() < newFloorLevel)
                MM_WARNING("placeParty - Target position ({}, {}, {}) is below the floor level of {}",
                        pos.x(), pos.y(), pos.z(), newFloorLevel);
        }

        pParty.pos = pos;
        pParty.velocity = new Vec3f(0, 0, placement.zSpeed);
        pParty.uFallStartZ = (int) pos.z();
        if (placement.yaw != -1)
            pParty._viewYaw = placement.yaw;
        pParty._viewPitch = placement.pitch;
    }
}
