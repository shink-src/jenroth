package org.jenroth.library.platform.application;

import java.util.function.Function;

import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.filters.FilteringEventHandler;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyEventLoop;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;
import org.jenroth.library.platform.proxy.ProxyPlatform;
import org.jenroth.library.platform.proxy.ProxyWindow;

/**
 * This class ties together everything in platform for a particular use case of an application with a single window.
 *
 * <p>The proper way to use it is by creating components that implement the pieces of functionality that you need,
 * and then installing them into the {@code PlatformApplication}.
 *
 * <p>Supported interfaces for components are:
 * <ul>
 * <li>All kinds of platform proxies.
 * <li>{@link PlatformEventFilter}.
 * <li>{@link PlatformApplicationAware}.
 * </ul>
 *
 * <p>Components can implement several of these, this is handled automatically.
 *
 * <p>The components you install are inserted into the proxy and event filter chains exactly in the order of
 * installation. The ordering is usually important, so it makes sense to install everything in a single place. If this
 * model doesn't work for you (e.g. you have two components that implement several proxies that need to be ordered
 * differently w.r.t. each other), then you'll have to split your component into several parts.
 *
 * <p>Closing the application removes and destroys the components, then destroys the OpenGL context, the window and the
 * event loop. The platform stays open.
 */
public class PlatformApplication implements AutoCloseable {
    private final Platform _platform;
    private final PlatformEventLoop _eventLoop;
    private final PlatformWindow _window;
    private PlatformOpenGLContext _openGLContext;
    private final FilteringEventHandler _eventHandler = new FilteringEventHandler();
    private final ProxyPlatform _rootPlatform = new RootPlatform();
    private final ProxyEventLoop _rootEventLoop = ProxyEventLoop.of(null);
    private final ProxyWindow _rootWindow = new RootWindow();
    private final ProxyOpenGLContext _rootOpenGLContext = ProxyOpenGLContext.of(null);
    private final PlatformComponentStorage _components = new PlatformComponentStorage();

    private static final class RootPlatform implements ProxyPlatform {
        private final ProxyBase<Platform> _proxy = new ProxyBase<>();

        @Override
        public ProxyBase<Platform> platformProxy() {
            return _proxy;
        }

        @Override
        public PlatformWindow createWindow() {
            assert false : "use PlatformApplication.window";
            return null;
        }

        @Override
        public PlatformWindow createVulkanWindow() {
            assert false : "use PlatformApplication.window";
            return null;
        }

        @Override
        public PlatformEventLoop createEventLoop() {
            assert false : "use PlatformApplication.eventLoop";
            return null;
        }
    }

    private static final class RootWindow implements ProxyWindow {
        private final ProxyBase<PlatformWindow> _proxy = new ProxyBase<>();

        @Override
        public ProxyBase<PlatformWindow> windowProxy() {
            return _proxy;
        }

        @Override
        public PlatformOpenGLContext createOpenGLContext(PlatformOpenGLOptions options) {
            assert false : "use PlatformApplication.initializeOpenGLContext";
            return null;
        }
    }

    public PlatformApplication(Platform platform) {
        this(platform, false);
    }

    public PlatformApplication(Platform platform, boolean vulkan) {
        assert platform != null;

        _platform = platform;
        _eventLoop = _platform.createEventLoop();
        _window = vulkan ? _platform.createVulkanWindow() : _platform.createWindow();

        _rootPlatform.platformProxy().setBase(_platform);
        _rootEventLoop.eventLoopProxy().setBase(_eventLoop);
        _rootWindow.windowProxy().setBase(_window);
    }

    @Override
    public void close() {
        _components.clear();
        if (_openGLContext != null)
            _openGLContext.close();
        if (_window != null)
            _window.close();
        if (_eventLoop != null)
            _eventLoop.close();
    }

    public void initializeOpenGLContext(PlatformOpenGLOptions options) {
        initializeOpenGLContext(_window.createOpenGLContext(options));
    }

    public void initializeOpenGLContext(PlatformOpenGLContext context) {
        assert _openGLContext == null;
        assert context != null;

        _openGLContext = context;
        initProxyLeaf(_rootOpenGLContext.openGLContextProxy(), _openGLContext,
                c -> ((ProxyOpenGLContext) c).openGLContextProxy());
    }

    public Platform platform() {
        return _rootPlatform;
    }

    public PlatformEventLoop eventLoop() {
        return _rootEventLoop;
    }

    public PlatformWindow window() {
        return _rootWindow;
    }

    public PlatformOpenGLContext openGLContext() {
        return _rootOpenGLContext;
    }

    public PlatformEventHandler eventHandler() {
        return _eventHandler;
    }

    /**
     * Installs a component under its runtime class.
     *
     * @param component                     Component, see the class description.
     * @return                              The component.
     */
    @SuppressWarnings("unchecked")
    public <T> T installComponent(T component) {
        return installComponent((Class<T>) component.getClass(), component);
    }

    /**
     * @param type                          Type to look the component up by.
     * @param component                     Component, see the class description.
     * @return                              The component.
     */
    public <T> T installComponent(Class<T> type, T component) {
        PlatformIntrospection.visit(component, new Installer());
        return _components.insert(type, component, () -> PlatformIntrospection.visit(component, new Remover()));
    }

    /**
     * @param type                          Type the component was installed as.
     * @return                              The removed component, which the caller now owns.
     */
    public <T> T removeComponent(Class<T> type) {
        return _components.remove(type);
    }

    public PlatformComponentStorage components() {
        return _components;
    }

    public <T> T component(Class<T> type) {
        return _components.require(type);
    }

    public void processMessages() {
        eventLoop().processMessages(eventHandler());
    }

    public void waitForMessages() {
        eventLoop().waitForMessages();
    }

    private final class Installer implements PlatformIntrospection.Visitor {
        @Override
        public void visit(ProxyPlatform platform) {
            installTypedProxy(_rootPlatform.platformProxy(), platform, platform.platformProxy());
        }

        @Override
        public void visit(ProxyEventLoop eventLoop) {
            installTypedProxy(_rootEventLoop.eventLoopProxy(), eventLoop, eventLoop.eventLoopProxy());
        }

        @Override
        public void visit(ProxyWindow window) {
            installTypedProxy(_rootWindow.windowProxy(), window, window.windowProxy());
        }

        @Override
        public void visit(ProxyOpenGLContext openGLContext) {
            installTypedProxy(_rootOpenGLContext.openGLContextProxy(), openGLContext,
                    openGLContext.openGLContextProxy());
        }

        @Override
        public void visit(PlatformEventFilter eventFilter) {
            _eventHandler.installEventFilter(eventFilter);
        }

        @Override
        public void visit(PlatformApplicationAware aware) {
            assert aware.application() == null;
            aware.platformInstallation()._application = PlatformApplication.this;
            aware.platformInstallation()._componentStorage = _components;
            aware.installNotify();
        }
    }

    private final class Remover implements PlatformIntrospection.Visitor {
        @Override
        public void visit(ProxyPlatform platform) {
            removeTypedProxy(_rootPlatform.platformProxy(), platform, _platform,
                    p -> ((ProxyPlatform) p).platformProxy());
        }

        @Override
        public void visit(ProxyEventLoop eventLoop) {
            removeTypedProxy(_rootEventLoop.eventLoopProxy(), eventLoop, _eventLoop,
                    l -> ((ProxyEventLoop) l).eventLoopProxy());
        }

        @Override
        public void visit(ProxyWindow window) {
            removeTypedProxy(_rootWindow.windowProxy(), window, _window, w -> ((ProxyWindow) w).windowProxy());
        }

        @Override
        public void visit(ProxyOpenGLContext openGLContext) {
            removeTypedProxy(_rootOpenGLContext.openGLContextProxy(), openGLContext, _openGLContext,
                    c -> ((ProxyOpenGLContext) c).openGLContextProxy());
        }

        @Override
        public void visit(PlatformEventFilter eventFilter) {
            _eventHandler.removeEventFilter(eventFilter);
        }

        @Override
        public void visit(PlatformApplicationAware aware) {
            if (aware.application() == null)
                return; // All remove methods allow double-removal.

            assert aware.application() == PlatformApplication.this;
            aware.removeNotify();
            aware.platformInstallation()._application = null;
            aware.platformInstallation()._componentStorage = null;
        }
    }

    private static <T> void installTypedProxy(ProxyBase<T> root, T proxy, ProxyBase<T> proxyLink) {
        T tmp = root.base();
        root.setBase(proxy);
        proxyLink.setBase(tmp);
    }

    private static <T> void removeTypedProxy(ProxyBase<T> root, T proxy, T leaf, Function<T, ProxyBase<T>> linkOf) {
        while (true) {
            assert root != null; // Can only trigger this if passing invalid leaf

            if (root.base() == leaf)
                return;

            T next = root.base();
            if (proxy == next) {
                ProxyBase<T> link = linkOf.apply(proxy);
                root.setBase(link.base());
                link.setBase(null);
                return;
            }

            root = linkOf.apply(next);
        }
    }

    private static <T> void initProxyLeaf(ProxyBase<T> root, T leaf, Function<T, ProxyBase<T>> linkOf) {
        while (root.base() != null)
            root = linkOf.apply(root.base());
        root.setBase(leaf);
    }
}
