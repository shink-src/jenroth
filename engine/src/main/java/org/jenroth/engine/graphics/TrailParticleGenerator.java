package org.jenroth.engine.graphics;

import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.random.EngineRandom.vrng;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;

public class TrailParticleGenerator { // stru167_wrap
    protected final TrailParticle[] particles = new TrailParticle[100];
    protected int num_particles = 0;
    protected int field_964 = 0;

    public TrailParticleGenerator() {
        for (int i = 0; i < particles.length; i++)
            particles[i] = new TrailParticle();
    }

    //----- (00440E91) --------------------------------------------------------
    public void generateTrailParticles(int x, int y, int z, Color color) {
        for (int i = 0, count = 5 + vrng.random(6); i < count; ++i)
            addParticle(vrng.random(33) + x - 16, vrng.random(33) + y - 16, vrng.random(33) + z, color);
    }

    //----- (00440F07) --------------------------------------------------------
    public void updateParticles() {
        for (int i = 0; i < particles.length; ++i) {
            TrailParticle particle = particles[i];
            if (particle.time_left.ticks() > 0) {
                particle.x += vrng.random(5) + 4;
                particle.y += vrng.random(5) - 2;
                particle.z = (short) (particle.z + vrng.random(5) - 2);
                particle.time_left = particle.time_left.minus(gameTimer.dt());
            }
        }
    }

    //----- (00440DF5) --------------------------------------------------------
    protected void addParticle(int x, int y, int z, Color color) {
        TrailParticle particle = particles[num_particles];
        particle.x = (short) x;
        particle.y = (short) y;
        particle.z = (short) z;
        particle.time_to_live = Duration.randomRealtimeMilliseconds(vrng, 500, 2500);
        particle.time_left = particle.time_to_live;
        particle.color = color;

        num_particles++;
        assert num_particles < 100;
    }
}
