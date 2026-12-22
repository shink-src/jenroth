package org.jenroth.engine.graphics;

public class BLVFaceExtra {
    public int faceId; // was index into pIndoor->faces
    public int additionalBitmapId; // TODO(captainurist): why is this one unused?
    public short textureDeltaU;
    public short textureDeltaV;
    public short cogNumber;
    public int eventId;
}
