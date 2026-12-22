package org.jenroth.io;

import java.util.List;

import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.filters.PlatformEventFilter;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyEventLoop;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class KeyboardController implements PlatformEventFilter, ProxyEventLoop {
    private static final Segment<PlatformKey> allKeys = Segment.of(PlatformKey.KEY_FIRST, PlatformKey.KEY_LAST);

    private final ProxyBase<PlatformEventLoop> _eventLoopProxy = new ProxyBase<>();

    /** Whether the key is currently held down. */
    private final IndexedArray<PlatformKey, Boolean> _isKeyDown = IndexedArray.filled(allKeys, () -> false);

    /** Whether the key was pressed this frame. */
    private final IndexedArray<PlatformKey, Boolean> _isKeyPressedThisFrame =
            IndexedArray.filled(allKeys, () -> false);

    /**
     * @param key                           Key to check.
     * @return                              Whether the key was pressed at least once this frame.
     */
    public boolean isKeyPressedThisFrame(PlatformKey key) {
        if (key == PlatformKey.KEY_NONE)
            return false;

        return _isKeyPressedThisFrame.get(key);
    }

    /**
     * @param key                           Key to check.
     * @return                              Whether the key is held down this frame. Key is considered held down for
     *                                      the frame if it was pressed (and potentially released) this frame, or if it
     *                                      was pressed in one of the previous frames and is still not released.
     */
    public boolean isKeyDownThisFrame(PlatformKey key) {
        if (key == PlatformKey.KEY_NONE)
            return false;

        return _isKeyDown.get(key) || _isKeyPressedThisFrame.get(key);
    }

    public void reset() {
        _isKeyDown.fill(false);
        _isKeyPressedThisFrame.fill(false);
    }

    @Override
    public List<PlatformEventType> eventTypes() {
        return List.of(PlatformEventType.EVENT_KEY_PRESS, PlatformEventType.EVENT_KEY_RELEASE);
    }

    @Override
    public boolean keyPressEvent(PlatformKeyEvent event) {
        if (_isKeyDown.get(event.key))
            return false; // Auto repeat

        _isKeyDown.set(event.key, true);
        _isKeyPressedThisFrame.set(event.key, true);
        return false;
    }

    @Override
    public boolean keyReleaseEvent(PlatformKeyEvent event) {
        _isKeyDown.set(event.key, false);
        return false;
    }

    @Override
    public ProxyBase<PlatformEventLoop> eventLoopProxy() {
        return _eventLoopProxy;
    }

    @Override
    public void processMessages(PlatformEventHandler eventHandler) {
        _isKeyPressedThisFrame.fill(false);
        ProxyEventLoop.super.processMessages(eventHandler);
    }
}
