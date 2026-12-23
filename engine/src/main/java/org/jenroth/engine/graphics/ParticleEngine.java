package org.jenroth.engine.graphics;

import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Ascending;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Bitmap;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Diffuse;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Dropping;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Invalid;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Line;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Rotating;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Sprite;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.vrng;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.math.TrigTableLookup;

public class ParticleEngine {
    public static final int PARTICLES_ARRAY_SIZE = 5000;

    public static final TrailParticleGenerator trail_particle_generator = new TrailParticleGenerator(); // 005118E8

    public static class LineList {
        public int uNumLines = 0;
        public final RenderVertexD3D3[] pLineVertices = new RenderVertexD3D3[48];
        public final byte[] field_604 = new byte[60];

        public LineList() {
            for (int i = 0; i < pLineVertices.length; i++)
                pLineVertices[i] = new RenderVertexD3D3();
        }
    }

    public final Particle[] pParticles = new Particle[PARTICLES_ARRAY_SIZE];
    public final LineList pLines = new LineList();
    public final byte[] field_D160 = new byte[4800]; // unused
    public float field_E420 = 0; // unused
    public int uStartParticle = 0;
    public int uEndParticle = 0;
    public Duration uTimeElapsed = new Duration();

    //----- (0048AAC5) --------------------------------------------------------
    public ParticleEngine() {
        resetParticles();
    }

    /**
     * Remove all active particles if any and initialize/reinitialize then particles engine.
     */
    //----- (0048AAF6) --------------------------------------------------------
    public void resetParticles() {
        for (int i = 0; i < pParticles.length; i++)
            pParticles[i] = new Particle();
        uStartParticle = PARTICLES_ARRAY_SIZE;
        uEndParticle = 0;
        uTimeElapsed = new Duration();
    }

    /**
     * Add particle to engine.
     */
    //----- (0048AB23) --------------------------------------------------------
    public void addParticle(ParticleSw particle) {
        if (animTimer.isPaused())
            return;

        Particle freeParticle = null;
        for (int i = 0; i < pParticles.length; i++) {
            if (pParticles[i].type.isEmpty()) { // ParticleType_Invalid
                if (i < this.uStartParticle)
                    this.uStartParticle = i;
                if (i > this.uEndParticle)
                    this.uEndParticle = i;
                freeParticle = pParticles[i];
                break;
            }
        }

        if (freeParticle == null)
            return;

        freeParticle.type = particle.type;
        freeParticle.x = particle.x;
        freeParticle.y = particle.y;
        freeParticle.z = particle.z;
        freeParticle._x = particle.x;
        freeParticle._y = particle.y;
        freeParticle._z = particle.z;
        freeParticle.shift_x = particle.shiftX;
        freeParticle.shift_y = particle.shiftY;
        freeParticle.shift_z = particle.shiftZ;
        freeParticle.uParticleColor = particle.uDiffuse;
        freeParticle.fadedColor = particle.uDiffuse;
        freeParticle.timeToLive = particle.timeToLive;
        freeParticle.texture = particle.texture;
        freeParticle.paletteID = particle.paletteID;
        freeParticle.particle_size = particle.particle_size;
        if (freeParticle.type.has(ParticleType_Rotating)) {
            freeParticle.rotation_speed = vrng.random(256) - 128;
            freeParticle.angle = vrng.random(TrigTableLookup.uIntegerDoublePi);
        } else {
            freeParticle.rotation_speed = 0;
            freeParticle.angle = 0;
        }
    }

    /**
     * Draw all active particles.
     */
    //----- (0048ABF3) --------------------------------------------------------
    public void draw() {
        uTimeElapsed = uTimeElapsed.plus(gameTimer.dt());
        pLines.uNumLines = 0;

        drawParticlesBlv();
        if (pLines.uNumLines != 0) {
            render.beginLines2D();
            for (int i = 0; i < pLines.uNumLines; i++) {
                RenderVertexD3D3 begin = pLines.pLineVertices[i * 2];
                RenderVertexD3D3 end = pLines.pLineVertices[i * 2 + 1];
                render.rasterLine2D(begin.pos.xy().toInt(), end.pos.xy().toInt(), begin.diffuse, end.diffuse);
            }
            render.endLines2D();
        }
    }

    /**
     * Update all active particles based on time elapsed since previous tick.
     * Transform particles if needed and remove them if particle live time expired.
     */
    //----- (0048AC65) --------------------------------------------------------
    public void updateParticles() {
        int uCurrentEnd = 0;
        int uCurrentBegin = PARTICLES_ARRAY_SIZE;

        // TODO(captainurist): checking animTimer->isPaused(), then using gameTimer->uTimeElapsed?
        Duration time = !animTimer.isPaused() ? gameTimer.dt() : new Duration();

        if (!time.isNonZero())
            return;

        for (int i = uStartParticle; i <= uEndParticle; ++i) {
            Particle p = pParticles[i];

            if (p.type.isEmpty())
                continue;

            if (p.timeToLive.compareTo(time) <= 0) {
                p.timeToLive = new Duration();
                p.type = Flags.of(ParticleType_Invalid);
                continue;
            }

            p.timeToLive = p.timeToLive.minus(time);

            // Line particle type appear unused
            if (p.type.has(ParticleType_Line)) {
                p._x = p.x;
                p._y = p.y;
                p._z = p.z;
            }

            // Dropping particles drop downward with acceleration
            if (p.type.has(ParticleType_Dropping))
                p.shift_z = (float) (p.shift_z - time.ticks() * 5.0);

            // Ascending particles slowly float upward
            if (p.type.has(ParticleType_Ascending)) {
                p.x = (float) (p.x + (vrng.random(5) - 2) * time.ticks() / 16.0);
                p.y = (float) (p.y + (vrng.random(5) - 2) * time.ticks() / 16.0);
                p.z = (float) (p.z + (vrng.random(5) + 4) * time.ticks() / 16.0);
            }

            // Particle shift with time
            double shift = time.ticks() / 128.0f;
            p.x = (float) (p.x + shift * p.shift_x);
            p.y = (float) (p.y + shift * p.shift_y);
            p.z = (float) (p.z + shift * p.shift_z);

            p.angle = (int) (p.angle + time.ticks() * p.rotation_speed / 16);

            // Particle billboards use additive blending, so fading to black fades them out without touching alpha.
            int dissipate_value = (int) Math.min(2 * p.timeToLive.ticks(), 255);
            float dissipate_factor = dissipate_value / 255.0f;
            p.fadedColor = new Color(dim(p.uParticleColor.r(), dissipate_factor),
                    dim(p.uParticleColor.g(), dissipate_factor), dim(p.uParticleColor.b(), dissipate_factor));

            if (i < uCurrentBegin)
                uCurrentBegin = i;
            if (i > uCurrentEnd)
                uCurrentEnd = i;
        }

        uEndParticle = uCurrentEnd;
        uStartParticle = uCurrentBegin;
    }

    private static int dim(int channel, float factor) {
        return (int) Math.floor((float) (channel * factor + 0.5));
    }

    //----- (0048AE74) --------------------------------------------------------
    public boolean viewProjectTrueIfStillVisibleBlv(int uParticleID) {
        Particle pParticle = this.pParticles[uParticleID];
        if (pParticle.type.isEmpty())
            return false;

        Vec3f viewSpace = pCamera3D.viewClip(new Vec3f(pParticle.x, pParticle.y, pParticle.z));
        if (viewSpace == null)
            return false;
        Vec2f projected = pCamera3D.project(viewSpace);
        pParticle.uScreenSpaceX = (int) projected.x();
        pParticle.uScreenSpaceY = (int) projected.y();
        pParticle.fov_x = pCamera3D.ViewPlaneDistPixels;
        pParticle.screenspace_scale = pParticle.particle_size * pParticle.fov_x / viewSpace.x();
        pParticle.view_space_z = (short) viewSpace.x();
        pParticle.view_space_L2 = viewSpace.length();

        return true;
    }

    //----- (0048BBA6) --------------------------------------------------------
    public void drawParticlesBlv() {
        for (int i = uStartParticle; i <= uEndParticle; ++i) {
            Particle p = pParticles[i];

            if (p.type.isEmpty())
                continue;
            if (!viewProjectTrueIfStillVisibleBlv(i))
                continue;

            if (p.type.has(ParticleType_Bitmap) || p.type.has(ParticleType_Sprite)
                    || p.type.has(ParticleType_Diffuse)) {
                render.makeParticleBillboardAndPush(p);
            } else if (p.type.has(ParticleType_Line)) { // type doesnt appear to be used
                if (pLines.uNumLines < pLines.pLineVertices.length / 2) {
                    setLineVertex(pLines.pLineVertices[2 * pLines.uNumLines], p.uScreenSpaceX, p.uScreenSpaceY,
                            p.view_space_z, p.fadedColor);
                    setLineVertex(pLines.pLineVertices[2 * pLines.uNumLines + 1], p.uScreenSpaceZ, // where is this set?
                            p.uScreenSpaceW, (short) p.view_space_z_lineEnd, p.fadedColor);
                    pLines.uNumLines++;
                }
            }
        }
    }

    private static void setLineVertex(RenderVertexD3D3 vertex, int x, int y, short view_space_z, Color color) {
        vertex.pos = new Vec3f(x, y, (float) (1.0 - 1.0 / (view_space_z * 0.061758894)));
        vertex.rhw = 1.0f;
        vertex.diffuse = color;
        vertex.texcoord = new Vec2f(0.0f, 0.0f);
    }
}
