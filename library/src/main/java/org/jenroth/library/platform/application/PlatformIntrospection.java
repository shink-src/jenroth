package org.jenroth.library.platform.application;

import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.proxy.ProxyEventLoop;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;
import org.jenroth.library.platform.proxy.ProxyPlatform;
import org.jenroth.library.platform.proxy.ProxyWindow;

public final class PlatformIntrospection {
    /** The supported component interfaces. */
    public interface Visitor {
        void visit(ProxyPlatform platform);

        void visit(ProxyEventLoop eventLoop);

        void visit(ProxyWindow window);

        void visit(ProxyOpenGLContext openGLContext);

        void visit(PlatformEventFilter eventFilter);

        void visit(PlatformApplicationAware aware);
    }

    private PlatformIntrospection() {}

    /**
     * Calls the visitor once for each supported interface that the component implements, always in the order that the
     * {@link Visitor} methods are declared in.
     *
     * @param component                     Component, implementing at least one of the supported interfaces.
     * @param visitor                       Visitor to call.
     */
    public static void visit(Object component, Visitor visitor) {
        int count = 0;
        if (component instanceof ProxyPlatform platform) {
            visitor.visit(platform);
            count++;
        }
        if (component instanceof ProxyEventLoop eventLoop) {
            visitor.visit(eventLoop);
            count++;
        }
        if (component instanceof ProxyWindow window) {
            visitor.visit(window);
            count++;
        }
        if (component instanceof ProxyOpenGLContext openGLContext) {
            visitor.visit(openGLContext);
            count++;
        }
        if (component instanceof PlatformEventFilter eventFilter) {
            visitor.visit(eventFilter);
            count++;
        }
        if (component instanceof PlatformApplicationAware aware) {
            visitor.visit(aware);
            count++;
        }
        assert count > 0; // Must implement at least one of the supported interfaces.
    }
}
