package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum ParticleFlag implements IntEnum {
    ParticleType_Invalid(0),
    ParticleType_Dropping(0x0001), // particle drops with time
    ParticleType_Rotating(0x0004), // particle rotates with time
    ParticleType_Ascending(0x0008), // particle ascends with time
    ParticleType_Diffuse(0x0100), // colored plane
    ParticleType_Line(0x0200), // line
    ParticleType_Bitmap(0x0400), // textured planed
    ParticleType_Sprite(0x0800);

    private final int value;
    ParticleFlag(int value) { this.value = value; }
    @Override public int value() { return value; }

    public static ParticleFlag of(int value) { return IntEnum.of(ParticleFlag.class, value); }
}
