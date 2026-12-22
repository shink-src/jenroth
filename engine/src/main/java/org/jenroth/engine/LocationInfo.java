package org.jenroth.engine;

// TODO(captainurist): we also have MapData, rename this into something more sane with Map- prefix.
public class LocationInfo {
    public int respawnCount = 0; // Number of times a location was respawned, including the initial spawn.
    public int lastRespawnDay = 0; // Day of the last respawn (days since GameTime zero to last respawn).
    public int reputation = 0; // Sign-flipped party reputation in this location, negative value means positive reputation.
    public boolean alertStatus = false; // Semantics is unclear.

    public LocationInfo copy() {
        LocationInfo result = new LocationInfo();
        result.respawnCount = respawnCount;
        result.lastRespawnDay = lastRespawnDay;
        result.reputation = reputation;
        result.alertStatus = alertStatus;
        return result;
    }
}
