package org.jenroth.engine;

import static org.jenroth.engine.EngineGlobals.platform;

import org.jenroth.core.time.Duration;

public class Timer {
    /** Timer for UI animations. Keeps ticking while the game is paused. */
    public static Timer animTimer = new Timer();

    /**
     * Timer for the game simulation - events, AI, physics. Also drives in-world visuals, which freeze together
     * with the simulation when the game pauses.
     */
    public static Timer gameTimer;

    private boolean paused = false;
    private boolean turnBased = false;
    private Duration lastFrameTime = new Duration(); // "Realtime" tick count, as Duration, at the last frame.
    private Duration dt = new Duration(); // dt since last frame.
    private Duration time = new Duration(); // Total time elapsed.

    //----- (004263B7) --------------------------------------------------------
    public void tick() {
        Duration newTime = platformTime();

        // TODO(captainurist): This is needed because we roll back time in tests. We're dancing around with 32 ticks to
        //                     maintain trace compatibility. Think how to do this better.
        if (newTime.compareTo(lastFrameTime) < 0)
            lastFrameTime = Duration.fromTicks(Math.max(0, newTime.ticks() - 32));

        dt = newTime.minus(lastFrameTime);
        lastFrameTime = newTime;

        if (!paused && !turnBased)
            time = time.plus(dt);
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        if (this.paused == paused)
            return;

        this.paused = paused;

        if (!this.paused)
            lastFrameTime = platformTime();
    }

    // TODO(captainurist): isTurnBased is just a synonym for 'really-totally-paused'. Doesn't belong here, move out.

    public boolean isTurnBased() {
        return turnBased;
    }

    public void setTurnBased(boolean turnBased) {
        if (this.turnBased == turnBased)
            return;

        this.turnBased = turnBased;

        if (!this.turnBased)
            lastFrameTime = platformTime();
    }

    public Duration dt() {
        return dt;
    }

    public Duration time() {
        return time;
    }

    public Duration lastFrameTime() {
        return lastFrameTime;
    }

    /**
     * Sets the whole timer state, for loading saved games.
     *
     * @param paused                        Whether the timer is paused.
     * @param turnBased                     Whether the timer is stopped for turn-based mode.
     * @param lastFrameTime                 Realtime tick count at the last frame.
     * @param dt                            Time between the last two frames.
     * @param time                          Total time elapsed.
     */
    public void restore(boolean paused, boolean turnBased, Duration lastFrameTime, Duration dt, Duration time) {
        this.paused = paused;
        this.turnBased = turnBased;
        this.lastFrameTime = lastFrameTime;
        this.dt = dt;
        this.time = time;
    }

    public Timer copy() {
        Timer result = new Timer();
        result.restore(paused, turnBased, lastFrameTime, dt, time);
        return result;
    }

    //----- (00426317) --------------------------------------------------------
    private Duration platformTime() {
        return Duration.fromRealtimeMilliseconds(platform.tickCount());
    }
}
