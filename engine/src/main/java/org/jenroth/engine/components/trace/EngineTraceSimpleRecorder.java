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
    private final ProxyBase<PlatformOpenGLContext> openGLContextProxy = new ProxyBase<>();
    private final Installation installation = new Installation();
    private boolean recording = false;
    private List<PlatformEvent> events = new ArrayList<>();

    public void startRecording() {
        assert !isRecording();

        recording = true;
        events = new ArrayList<>();
    }

    /**
     * @return                              Recorded events.
     */
    public List<PlatformEvent> finishRecording() {
        assert isRecording();

        recording = false;
        List<PlatformEvent> result = events;
        events = new ArrayList<>();
        return result;
    }

    public boolean isRecording() {
        return recording;
    }

    @Override
    public ProxyBase<PlatformOpenGLContext> openGLContextProxy() {
        return openGLContextProxy;
    }

    @Override
    public Installation platformInstallation() {
        return installation;
    }

    @Override
    public void swapBuffers() {
        if (isRecording()) {
            PaintEvent event = new PaintEvent();
            event.tickCount = application().platform().tickCount();
            event.randomState = grng.peek(1024 * 1024);
            events.add(event);
        }

        ProxyOpenGLContext.super.swapBuffers();
    }

    @Override
    public boolean event(PlatformEvent event) {
        if (isRecording() && EventTrace.isTraceable(event))
            events.add(EventTrace.cloneEvent(event));
        return false;
    }
}
