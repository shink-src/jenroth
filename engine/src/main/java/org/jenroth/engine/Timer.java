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

    private boolean _paused = false;
    private boolean _turnBased = false;
    private Duration _lastFrameTime = new Duration(); // "Realtime" tick count, as Duration, at the last frame.
    private Duration _dt = new Duration(); // dt since last frame.
    private Duration _time = new Duration(); // Total time elapsed.

    //----- (004263B7) --------------------------------------------------------
    public void tick() {
        Duration newTime = platformTime();

        // TODO(captainurist): This is needed because we roll back time in tests. We're dancing around with 32 ticks to
        //                     maintain trace compatibility. Think how to do this better.
        if (newTime.compareTo(_lastFrameTime) < 0)
            _lastFrameTime = Duration.fromTicks(Math.max(0, newTime.ticks() - 32));

        _dt = newTime.minus(_lastFrameTime);
        _lastFrameTime = newTime;

        if (!_paused && !_turnBased)
            _time = _time.plus(_dt);
    }

    public boolean isPaused() {
        return _paused;
    }

    public void setPaused(boolean paused) {
        if (_paused == paused)
            return;

        _paused = paused;

        if (!_paused)
            _lastFrameTime = platformTime();
    }

    // TODO(captainurist): isTurnBased is just a synonym for 'really-totally-paused'. Doesn't belong here, move out.

    public boolean isTurnBased() {
        return _turnBased;
    }

    public void setTurnBased(boolean turnBased) {
        if (_turnBased == turnBased)
            return;

        _turnBased = turnBased;

        if (!_turnBased)
            _lastFrameTime = platformTime();
    }

    public Duration dt() {
        return _dt;
    }

    public Duration time() {
        return _time;
    }

    public Duration lastFrameTime() {
        return _lastFrameTime;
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
        _paused = paused;
        _turnBased = turnBased;
        _lastFrameTime = lastFrameTime;
        _dt = dt;
        _time = time;
    }

    public Timer copy() {
        Timer result = new Timer();
        result.restore(_paused, _turnBased, _lastFrameTime, _dt, _time);
        return result;
    }

    //----- (00426317) --------------------------------------------------------
    private Duration platformTime() {
        return Duration.fromRealtimeMilliseconds(platform.tickCount());
    }
}
