package org.jenroth.library.platform.nullplatform;

import org.jenroth.library.logger.Logger;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;

public class NullEventLoop implements PlatformEventLoop {
    NullEventLoop(NullPlatformSharedState state) {
        assert state != null;
    }

    @Override
    public void exec(PlatformEventHandler eventHandler) {
        // Null platform doesn't receive messages. In theory, we should deadlock here, but this makes no sense tbh.
    }

    @Override
    public void quit() {
        // Nothing to quit from.
    }

    @Override
    public void processMessages(PlatformEventHandler eventHandler) {
        // No messages in event queue => return immediately.
    }

    @Override
    public void waitForMessages() {
        // Null platform doesn't receive messages. In theory, we should deadlock here, but this makes no sense tbh.
        Logger.MM_ERROR("Calls to NullEventLoop::waitForMessages should never happen. Null platform never waits.");
    }
}
