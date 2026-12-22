package org.jenroth.engine;

import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.utility.Flags;

public final class EngineGlobals {
    public static Flags<EngineFlag> engineFlags = Flags.none();

    // TODO(captainurist): drop all of these, they are accessible through PlatformApplication
    public static Platform platform;
    public static PlatformWindow window;
    public static PlatformEventHandler eventHandler;
    public static PlatformEventLoop eventLoop;
    public static PlatformOpenGLContext openGLContext;

    // TODO(captainurist): this global should go, together with this class.
    public static PlatformApplication application;

    private EngineGlobals() {}

    /**
     * Pumps the platform messages, and waits for more if the application is inactive. Game loops call this once per
     * iteration and {@code continue} if it returns {@code true}, this is the C++ {@code MessageLoopWithWait} macro.
     *
     * @return                              Whether the application is inactive.
     */
    public static boolean messageLoopWithWait() {
        globalProcessMessages();
        if (engineFlags.has(EngineFlag.ENGINE_APP_INACTIVE)) {
            globalWaitForMessages();
            return true;
        }
        return false;
    }

    public static void globalProcessMessages() {
        application.processMessages();
    }

    public static void globalWaitForMessages() {
        application.waitForMessages();
    }
}
