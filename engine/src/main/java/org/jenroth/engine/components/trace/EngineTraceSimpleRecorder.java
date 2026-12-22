package org.jenroth.engine.components.trace;

import static org.jenroth.engine.random.EngineRandom.grng;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.trace.EventTrace;
import org.jenroth.core.trace.PaintEvent;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;

/**
 * Component that can be used to record events.
 *
 * <p>Note that this component is intentionally very dumb. Calling {@code startRecording} starts recording events right
 * away, and calling {@code finishRecording} just returns everything that was recorded.
 *
 * @see EngineTraceRecorder
 */
public class EngineTraceSimpleRecorder implements ProxyOpenGLContext, PlatformEventFilter, PlatformApplicationAware {
    private final ProxyBase<PlatformOpenGLContext> _openGLContextProxy = new ProxyBase<>();
    private final Installation _installation = new Installation();
    private boolean _recording = false;
    private List<PlatformEvent> _events = new ArrayList<>();

    public void startRecording() {
        assert !isRecording();

        _recording = true;
        _events = new ArrayList<>();
    }

    /**
     * @return                              Recorded events.
     */
    public List<PlatformEvent> finishRecording() {
        assert isRecording();

        _recording = false;
        List<PlatformEvent> result = _events;
        _events = new ArrayList<>();
        return result;
    }

    public boolean isRecording() {
        return _recording;
    }

    @Override
    public ProxyBase<PlatformOpenGLContext> openGLContextProxy() {
        return _openGLContextProxy;
    }

    @Override
    public Installation platformInstallation() {
        return _installation;
    }

    @Override
    public void swapBuffers() {
        if (isRecording()) {
            PaintEvent event = new PaintEvent();
            event.tickCount = application().platform().tickCount();
            event.randomState = grng.peek(1024 * 1024);
            _events.add(event);
        }

        ProxyOpenGLContext.super.swapBuffers();
    }

    @Override
    public boolean event(PlatformEvent event) {
        if (isRecording() && EventTrace.isTraceable(event))
            _events.add(EventTrace.cloneEvent(event));
        return false;
    }
}
