package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyPlatform;

class TimerTest {
    private static final class ClockPlatform implements ProxyPlatform {
        private final ProxyBase<Platform> _proxy = new ProxyBase<>(new NullPlatform(new NullPlatformOptions()));
        long tickCount = 0;

        @Override
        public ProxyBase<Platform> platformProxy() {
            return _proxy;
        }

        @Override
        public long tickCount() {
            return tickCount;
        }
    }

    private final ClockPlatform _platform = new ClockPlatform();

    @AfterEach
    void tearDown() {
        EngineGlobals.platform = null;
    }

    @Test
    void timeDoesNotAdvanceWhilePaused() {
        EngineGlobals.platform = _platform;
        Timer timer = new Timer();

        _platform.tickCount = 1000;
        timer.tick();
        Duration time = timer.time();

        timer.setPaused(true);
        _platform.tickCount = 3000;
        timer.tick();
        assertEquals(time, timer.time());

        _platform.tickCount = 5000;
        timer.setPaused(false);
        _platform.tickCount = 6000;
        timer.tick();
        assertEquals(Duration.fromRealtimeMilliseconds(1000), timer.dt());
        assertEquals(time.plus(timer.dt()), timer.time());
    }

    @Test
    void clockRolledBackGivesSmallDt() {
        EngineGlobals.platform = _platform;
        Timer timer = new Timer();

        _platform.tickCount = 100000;
        timer.tick();
        _platform.tickCount = 1000;
        timer.tick();

        assertEquals(Duration.fromTicks(32), timer.dt());
    }
}
