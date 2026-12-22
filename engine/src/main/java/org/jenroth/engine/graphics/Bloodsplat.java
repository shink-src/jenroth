package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsNone;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

// bloodsplats are created at enemy death as locations of where blood decal needs to be applied
public class Bloodsplat {
    public Vec3f pos = new Vec3f(); // Bloodsplat origin, usually 30 units above ground level where the monster
                                    // was killed.
    public float radius = 0;
    public Color color = new Color();
    public Flags<DecalFlag> blood_flags = Flags.of(DecalFlagsNone);
    public Duration fade_timer = new Duration();

    public Bloodsplat copy() {
        Bloodsplat result = new Bloodsplat();
        result.pos = pos;
        result.radius = radius;
        result.color = color;
        result.blood_flags = blood_flags;
        result.fade_timer = fade_timer;
        return result;
    }
}
