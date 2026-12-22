package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.Vec3f;

public class BLVLight {
    public Vec3f vPosition = new Vec3f();
    public short uRadius = 0;
    public byte uRed = 0;
    public byte uGreen = 0;
    public byte uBlue = 0;
    public byte uType = 0;
    public short uAtributes = 0; // & 0x08    doesn't light faces
    public short uBrightness = 0;
}
