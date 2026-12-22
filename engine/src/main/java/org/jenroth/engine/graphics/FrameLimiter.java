package org.jenroth.engine.graphics;

import java.util.concurrent.locks.LockSupport;

public final class FrameLimiter {
    private long _lastFrameTimeNs = 0;

    public FrameLimiter() {
        reset();
    }

    public void reset() {
        _lastFrameTimeNs = System.nanoTime(); // Actual clock time, not platform's "simulation time".
    }

    public void tick(int targetFps) {
        // This code is somewhat inspired by https://blog.bearcats.nl/perfect-sleep-function/, read the article for
        // details on what we're doing here.
        final long spinTimeNs = 1_500_000; // 1.5ms.
        long targetTimeNs = _lastFrameTimeNs + 1_000_000_000L / targetFps;
        long currentTimeNs = System.nanoTime();
        long waitTimeNs = targetTimeNs - currentTimeNs;

        // Try to sleep first.
        if (waitTimeNs > spinTimeNs) {
            sleepNs(waitTimeNs - spinTimeNs);
            currentTimeNs = System.nanoTime();
        }

        // Then spin.
        while (currentTimeNs - targetTimeNs < 0)
            currentTimeNs = System.nanoTime();

        _lastFrameTimeNs = currentTimeNs;
    }

    private static void sleepNs(long ns) {
        long endNs = System.nanoTime() + ns;
        for (long remainingNs = ns; remainingNs > 0; remainingNs = endNs - System.nanoTime()) {
            LockSupport.parkNanos(remainingNs);
            if (Thread.currentThread().isInterrupted())
                return;
        }
    }
}
