package org.jenroth.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;

public class KeyboardControllerTest {
    /** Event loop that hands queued key events to the controller. */
    static final class QueueEventLoop implements PlatformEventLoop {
        private final List<PlatformKeyEvent> queue = new ArrayList<>();
        private final KeyboardController controller;
        int processed = 0;

        QueueEventLoop(KeyboardController controller) {
            this.controller = controller;
            this.controller.eventLoopProxy().setBase(this);
        }

        void push(PlatformEventType type, PlatformKey key) {
            PlatformKeyEvent event = new PlatformKeyEvent();
            event.type = type;
            event.key = key;
            queue.add(event);
        }

        @Override
        public void processMessages(PlatformEventHandler eventHandler) {
            processed++;
            queue.forEach(controller::event);
            queue.clear();
        }

        @Override
        public void exec(PlatformEventHandler eventHandler) {}

        @Override
        public void quit() {}

        @Override
        public void waitForMessages() {}
    }

    @Test
    public void pressedAndHeld() {
        KeyboardController controller = new KeyboardController();
        QueueEventLoop loop = new QueueEventLoop(controller);

        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_A);
        controller.processMessages(null);
        assertEquals(1, loop.processed);
        assertTrue(controller.isKeyPressedThisFrame(PlatformKey.KEY_A));
        assertTrue(controller.isKeyDownThisFrame(PlatformKey.KEY_A));
        assertFalse(controller.isKeyDownThisFrame(PlatformKey.KEY_B));

        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_A); // Auto repeat.
        controller.processMessages(null);
        assertFalse(controller.isKeyPressedThisFrame(PlatformKey.KEY_A));
        assertTrue(controller.isKeyDownThisFrame(PlatformKey.KEY_A));

        loop.push(PlatformEventType.EVENT_KEY_RELEASE, PlatformKey.KEY_A);
        controller.processMessages(null);
        assertFalse(controller.isKeyDownThisFrame(PlatformKey.KEY_A));
    }

    @Test
    public void tapWithinOneFrame() {
        KeyboardController controller = new KeyboardController();
        QueueEventLoop loop = new QueueEventLoop(controller);

        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_A);
        loop.push(PlatformEventType.EVENT_KEY_RELEASE, PlatformKey.KEY_A);
        controller.processMessages(null);
        assertTrue(controller.isKeyPressedThisFrame(PlatformKey.KEY_A));
        assertTrue(controller.isKeyDownThisFrame(PlatformKey.KEY_A));

        controller.processMessages(null);
        assertFalse(controller.isKeyPressedThisFrame(PlatformKey.KEY_A));
        assertFalse(controller.isKeyDownThisFrame(PlatformKey.KEY_A));
    }

    @Test
    public void reset() {
        KeyboardController controller = new KeyboardController();
        QueueEventLoop loop = new QueueEventLoop(controller);

        loop.push(PlatformEventType.EVENT_KEY_PRESS, PlatformKey.KEY_A);
        controller.processMessages(null);
        controller.reset();
        assertFalse(controller.isKeyPressedThisFrame(PlatformKey.KEY_A));
        assertFalse(controller.isKeyDownThisFrame(PlatformKey.KEY_A));
    }

    @Test
    public void noKey() {
        KeyboardController controller = new KeyboardController();
        assertFalse(controller.isKeyPressedThisFrame(PlatformKey.KEY_NONE));
        assertFalse(controller.isKeyDownThisFrame(PlatformKey.KEY_NONE));
    }
}
