package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Invalid;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

public class Particle {
    public Flags<ParticleFlag> type = Flags.of(ParticleType_Invalid);
    public float x = 0;
    public float y = 0;
    public float z = 0;
    public float shift_x = 0;
    public float shift_y = 0;
    public float shift_z = 0;
    public Color uParticleColor = new Color();
    public Duration timeToLive = new Duration();
    public GraphicsImage texture = null; // bitmap IDirect3DTexture idx or sprite idx depending on type
    public int paletteID = 0;
    public float particle_size = 0; // field_28
    public float _x = 0;
    public float _y = 0;
    public float _z = 0;
    public int rotation_speed = 0;
    public int angle = 0;
    public int uScreenSpaceX = 0;
    public int uScreenSpaceY = 0;
    public int uScreenSpaceZ = 0; // line end x
    public int uScreenSpaceW = 0; // line end y
    public short view_space_z = 0;
    public float view_space_L2 = 0.0f;
    public int view_space_z_lineEnd = 0; // line end z
    public float screenspace_scale = 1.0f;
    public float fov_x = 0;
    /**
     * Color the particle is drawn with, {@code uParticleColor} dimmed to black over the last 128 ticks of
     * {@code timeToLive}. Particle billboards are drawn with additive blending, so black is invisible.
     */
    public Color fadedColor = new Color();

    public Particle copy() {
        Particle result = new Particle();
        result.type = type;
        result.x = x;
        result.y = y;
        result.z = z;
        result.shift_x = shift_x;
        result.shift_y = shift_y;
        result.shift_z = shift_z;
        result.uParticleColor = uParticleColor;
        result.timeToLive = timeToLive;
        result.texture = texture;
        result.paletteID = paletteID;
        result.particle_size = particle_size;
        result._x = _x;
        result._y = _y;
        result._z = _z;
        result.rotation_speed = rotation_speed;
        result.angle = angle;
        result.uScreenSpaceX = uScreenSpaceX;
        result.uScreenSpaceY = uScreenSpaceY;
        result.uScreenSpaceZ = uScreenSpaceZ;
        result.uScreenSpaceW = uScreenSpaceW;
        result.view_space_z = view_space_z;
        result.view_space_L2 = view_space_L2;
        result.view_space_z_lineEnd = view_space_z_lineEnd;
        result.screenspace_scale = screenspace_scale;
        result.fov_x = fov_x;
        result.fadedColor = fadedColor;
        return result;
    }
}
