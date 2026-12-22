package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Diffuse;
import static org.jenroth.engine.graphics.ParticleFlag.ParticleType_Dropping;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Timer;
import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

class ParticleEngineTest {
    private static final Duration HALF_SECOND = Duration.fromTicks(64);

    private Timer gameTimer;
    private Timer animTimer;

    @BeforeEach
    void runTimers() {
        gameTimer = Timer.gameTimer;
        animTimer = Timer.animTimer;
        Timer.gameTimer = new Timer();
        Timer.gameTimer.restore(false, false, new Duration(), HALF_SECOND, new Duration());
        Timer.animTimer = new Timer();
    }

    @AfterEach
    void restoreTimers() {
        Timer.gameTimer = gameTimer;
        Timer.animTimer = animTimer;
    }

    private static Particle_sw fallingParticle() {
        Particle_sw result = new Particle_sw();
        result.type = Flags.of(ParticleType_Diffuse, ParticleType_Dropping);
        result.shiftX = 100;
        result.uDiffuse = new Color(255, 255, 255);
        result.timeToLive = Duration.fromTicks(128);
        return result;
    }

    @Test
    void particleMovesFallsFadesAndExpires() {
        ParticleEngine engine = new ParticleEngine();
        engine.AddParticle(fallingParticle());
        Particle particle = engine.pParticles[0];

        engine.UpdateParticles();

        assertEquals(50, particle.x);
        assertEquals(-160, particle.z);
        assertEquals(new Color(128, 128, 128), particle.fadedColor);

        engine.UpdateParticles();

        assertTrue(particle.type.isEmpty());
    }

    @Test
    void noParticlesAreAddedWhileAnimationIsPaused() {
        Timer.animTimer.restore(true, false, new Duration(), new Duration(), new Duration());

        ParticleEngine engine = new ParticleEngine();
        engine.AddParticle(fallingParticle());

        assertTrue(engine.pParticles[0].type.isEmpty());
    }
}
