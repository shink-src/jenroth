package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Invalid;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

// TODO(pskelton): eliminate this one
public class Particle_sw {
    public Flags<ParticleFlag> type = Flags.of(ParticleType_Invalid);
    public float x = 0;
    public float y = 0;
    public float z = 0;
    public float shiftX = 0;
    public float shiftY = 0;
    public float shiftZ = 0;
    public Color uDiffuse = new Color();
    public Duration timeToLive = new Duration();
    public GraphicsImage texture = null;
    public int paletteID = 0;
    public float particle_size = 0;

    public Particle_sw copy() {
        Particle_sw result = new Particle_sw();
        result.type = type;
        result.x = x;
        result.y = y;
        result.z = z;
        result.shiftX = shiftX;
        result.shiftY = shiftY;
        result.shiftZ = shiftZ;
        result.uDiffuse = uDiffuse;
        result.timeToLive = timeToLive;
        result.texture = texture;
        result.paletteID = paletteID;
        result.particle_size = particle_size;
        return result;
    }
}
