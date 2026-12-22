package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;

public class BLVDoor {
    public Flags<DoorAttribute> attributes = Flags.none();
    public int doorId;
    public Duration timeSinceTriggered = new Duration();
    public Vec3f direction = new Vec3f(); // Float direction vector
    public int moveLength;
    public int openSpeed; // In map units per real-time second.
    public int closeSpeed; // In map units per real-time second.
    // The five buffers below are slices of IndoorLocation.doorsData.
    public ShortBuffer pVertexIDs = ShortBuffer.allocate(0);
    public ShortBuffer pFaceIDs = ShortBuffer.allocate(0);
    public ShortBuffer pSectorIDs = ShortBuffer.allocate(0);
    public ShortBuffer pDeltaUs = ShortBuffer.allocate(0);
    public ShortBuffer pDeltaVs = ShortBuffer.allocate(0);
    public List<Vec3f> offsets = new ArrayList<>();
    public int numVertices;
    public int numFaces;
    public int numSectors;
    public int numOffsets;
    public DoorState state = DoorState.DOOR_OPEN;
}
