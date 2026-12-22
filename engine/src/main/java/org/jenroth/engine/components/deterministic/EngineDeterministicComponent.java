package org.jenroth.engine.components.deterministic;

import static org.jenroth.engine.random.RandomEngineType.RANDOM_ENGINE_MERSENNE_TWISTER;

import org.jenroth.engine.components.random.EngineRandomComponent;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.application.PlatformApplicationAware;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyOpenGLContext;
import org.jenroth.library.platform.proxy.ProxyPlatform;

/**
 * This component can be used to make the engine more deterministic. It replaces the system timer with a fake one that
 * advances by a fixed number of milliseconds each frame, and also resets the global random number generator.
 *
 * <p>Note that this component is intentionally very dumb. All the methods just do exactly what you would expect right
 * away, so where you're calling them from becomes very important. E.g. calling {@code restart} from an event handler
 * would probably make little sense.
 */
public class EngineDeterministicComponent implements ProxyPlatform, ProxyOpenGLContext, PlatformApplicationAware {
    private final ProxyBase<Platform> _platformProxy = new ProxyBase<>();
    private final ProxyBase<PlatformOpenGLContext> _openGLContextProxy = new ProxyBase<>();
    private final Installation _installation = new Installation();
    private boolean _active = false;
    private long _tickCount = 0;
    private int _frameTimeMs = 0;
    private RandomEngineType _oldRandomEngineType = RANDOM_ENGINE_MERSENNE_TWISTER;

    /**
     * Starts a new deterministic segment, resetting all state - rolls the tick count back to zero, and resets
     * {@code grng}.
     *
     * <p>Why we're passing frame time in milliseconds here and not setting the target fps directly? For example, it is
     * possible to target 60fps, but since the platform API is in milliseconds, this will result in staggered frame
     * times, with every 1st and 2nd frame taking 17ms, and every 3rd one taking 16ms. This might result in some
     * non-determinism down the line. Unlikely to really affect anything, but we'd rather not find out.
     *
     * @param frameTimeMs                   Frame time to use inside the segment, in milliseconds.
     * @param rngType                       Random engine type to use inside the segment.
     */
    public void restart(int frameTimeMs, RandomEngineType rngType) {
        assert frameTimeMs >= 1;

        EngineRandomComponent random = component(EngineRandomComponent.class);
        if (!_active)
            _oldRandomEngineType = random.type();

        _active = true;
        _tickCount = 0;
        _frameTimeMs = frameTimeMs;
        random.setType(rngType);
        random.seed(0);
    }

    /**
     * Leaves deterministic mode if currently in it, does nothing otherwise.
     */
    public void finish() {
        if (!isActive())
            return;

        component(EngineRandomComponent.class).setType(_oldRandomEngineType);
        _active = false;
    }

    public boolean isActive() {
        return _active;
    }

    @Override
    public ProxyBase<Platform> platformProxy() {
        return _platformProxy;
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
    public long tickCount() {
        if (isActive()) {
            return _tickCount;
        } else {
            return ProxyPlatform.super.tickCount();
        }
    }

    @Override
    public void swapBuffers() {
        if (isActive())
            _tickCount += _frameTimeMs;

        // Tail calling is good practice - this way users can reason about the order of proxy execution.
        ProxyOpenGLContext.super.swapBuffers();
    }

    @Override
    public void removeNotify() {
        finish(); // Does nothing if already finished.
    }
}
