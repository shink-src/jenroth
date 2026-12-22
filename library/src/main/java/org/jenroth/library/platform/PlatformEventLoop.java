package org.jenroth.library.platform;

/**
 * Abstraction around a platform-specific event loop.
 */
public interface PlatformEventLoop extends PlatformHandle {
    /**
     * Starts this event loop.
     *
     * <p>This function blocks until either {@link #quit} is called from inside the event handler code, or an
     * application is closed by the user (e.g. after the last window is closed, or {@code Command+Q} is pressed on Mac).
     *
     * @param eventHandler                  Callback for event processing.
     */
    void exec(PlatformEventHandler eventHandler);

    /**
     * Tells this event loop to exit. Does nothing if the event loop is not running.
     */
    void quit();

    /**
     * Processes the messages that are currently in the message queue, and returns. Returns immediately if there are
     * no messages in the message queue.
     *
     * @param eventHandler                  Callback for event processing.
     */
    void processMessages(PlatformEventHandler eventHandler);

    // TODO(captainurist): this should be dropped.
    /**
     * Blocks until at least one message is delivered to the queue, and returns.
     */
    void waitForMessages();
}
