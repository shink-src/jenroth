package org.jenroth.library.platform.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;

public class PlatformApplicationTest {
    private static class Component implements ProxyOpenGLContext, PlatformEventFilter, PlatformApplicationAware,
            AutoCloseable {
        private final ProxyBase<PlatformOpenGLContext> _proxy = new ProxyBase<>();
        private final Installation _installation = new Installation();
        private final String _name;
        private final List<String> _log;

        Component(String name, List<String> log) {
            _name = name;
            _log = log;
        }

        @Override
        public ProxyBase<PlatformOpenGLContext> openGLContextProxy() {
            return _proxy;
        }

        @Override
        public Installation platformInstallation() {
            return _installation;
        }

        @Override
        public void swapBuffers() {
            _log.add("swap " + _name);
            ProxyOpenGLContext.super.swapBuffers();
        }

        @Override
        public List<PlatformEventType> eventTypes() {
            return List.of(PlatformEventType.EVENT_KEY_PRESS);
        }

        @Override
        public boolean keyPressEvent(PlatformKeyEvent event) {
            _log.add("key " + _name);
            return false;
        }

        @Override
        public void removeNotify() {
            _log.add("remove " + _name);
        }

        @Override
        public void close() {
            _log.add("close " + _name);
        }
    }

    private static final class First extends Component {
        First(List<String> log) {
            super("first", log);
        }
    }

    private static final class Second extends Component {
        Second(List<String> log) {
            super("second", log);
        }
    }

    private static List<String> run(PlatformApplication app, List<String> log) {
        log.clear();
        app.openGLContext().swapBuffers();
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.type = PlatformEventType.EVENT_KEY_PRESS;
        app.eventHandler().event(event);
        return List.copyOf(log);
    }

    @Test
    public void chainsAreNewestFirst() {
        List<String> log = new ArrayList<>();
        try (PlatformApplication app = new PlatformApplication(new NullPlatform(new NullPlatformOptions()))) {
            app.installComponent(new First(log));
            app.initializeOpenGLContext(new PlatformOpenGLOptions());
            app.installComponent(new Second(log));
            assertEquals(List.of("swap second", "swap first", "key second", "key first"), run(app, log));

            Second second = app.removeComponent(Second.class);
            assertNull(second.application());
            assertNull(second.openGLContextProxy().base());
            assertEquals(List.of("swap first", "key first"), run(app, log));
        }
    }

    @Test
    public void componentsAreRemovedThenClosedInReverseOrder() {
        List<String> log = new ArrayList<>();
        try (PlatformApplication app = new PlatformApplication(new NullPlatform(new NullPlatformOptions()))) {
            app.installComponent(new First(log));
            app.installComponent(new Second(log));
        }
        assertEquals(List.of("remove second", "remove first", "close second", "close first"), log);
    }
}
