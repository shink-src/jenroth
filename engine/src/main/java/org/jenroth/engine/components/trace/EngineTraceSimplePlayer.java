package org.jenroth.engine.components.trace;

import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_RANDOM_CHECKS;
import static org.jenroth.engine.components.trace.EngineTracePlaybackFlag.TRACE_PLAYBACK_SKIP_TIME_CHECKS;
import static org.jenroth.engine.random.EngineRandom.grng;

import java.util.List;

import org.jenroth.core.trace.PaintEvent;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;

/**
 * Component that can be used to play recorded events.
 *
 * <p>Note that this component is intentionally very dumb. Calling {@code playTrace} just plays all the passed events in
 * sequence.
 *
 * @see EngineTracePlayer
 */
public class EngineTraceSimplePlayer implements PlatformApplicationAware {
    private final Installation _installation = new Installation();
    private boolean _playing = false;
    private String _traceDisplayPath = "";
    private Flags<EngineTracePlaybackFlag> _flags = Flags.none();

    /**
     * @param game                          Engine controller.
     * @param events                        Events to play, consumed by this function.
     * @param traceDisplayPath              Path to trace file that the events were loaded from. Used only for error
     *                                      reporting.
     * @param flags                         Playback flags.
     * @throws OeException                  If the game desynchronizes from the trace.
     */
    public void playTrace(EngineController game, List<PlatformEvent> events, String traceDisplayPath,
                          Flags<EngineTracePlaybackFlag> flags) {
        assert !isPlaying();

        _playing = true;
        try {
            _traceDisplayPath = traceDisplayPath;
            _flags = flags;

            for (PlatformEvent event : events) {
                if (event.type == PlatformEventType.EVENT_PAINT) {
                    game.tick(1);

                    PaintEvent paintEvent = (PaintEvent) event;
                    checkTime(paintEvent);
                    checkRng(paintEvent);
                } else {
                    game.postEvent(event);
                }
            }
        } finally {
            _playing = false;
        }
    }

    public boolean isPlaying() {
        return _playing;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    private void checkTime(PaintEvent paintEvent) {
        if (_flags.has(TRACE_PLAYBACK_SKIP_TIME_CHECKS))
            return;

        long tickCount = application().platform().tickCount();
        if (tickCount != paintEvent.tickCount) {
            throw new OeException("Tick count desynchronized when playing back trace '{}': expected {}, got {}",
                    _traceDisplayPath, paintEvent.tickCount, tickCount);
        }
    }

    private void checkRng(PaintEvent paintEvent) {
        if (_flags.has(TRACE_PLAYBACK_SKIP_RANDOM_CHECKS))
            return;

        int randomState = grng.peek(1024 * 1024);
        long tickCount = application().platform().tickCount();
        if (randomState != paintEvent.randomState) {
            throw new OeException("Random state desynchronized when playing back trace '{}' at {}ms: "
                    + "expected {}, got {}", _traceDisplayPath, tickCount, paintEvent.randomState, randomState);
        }
    }
}
