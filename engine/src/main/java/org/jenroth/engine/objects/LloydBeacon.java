package org.jenroth.engine.objects;

import org.jenroth.core.time.Time;
import org.jenroth.engine.MapId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Vec3f;

public class LloydBeacon {
    public Time uBeaconTime = new Time();
    public Vec3f _partyPos = new Vec3f();
    public short _partyViewYaw = 0;
    public short _partyViewPitch = 0;
    public int unknown = 0;
    public MapId mapId = MapId.MAP_INVALID;
    // TODO(captainurist): shouldn't be shared, it is only because createSaveData() copies the whole Party to serialize
    //                     it. Redo serialization.
    public GraphicsImage image = null;

    public LloydBeacon copy() {
        LloydBeacon result = new LloydBeacon();
        result.uBeaconTime = uBeaconTime;
        result._partyPos = _partyPos;
        result._partyViewYaw = _partyViewYaw;
        result._partyViewPitch = _partyViewPitch;
        result.unknown = unknown;
        result.mapId = mapId;
        result.image = image;
        return result;
    }
}
