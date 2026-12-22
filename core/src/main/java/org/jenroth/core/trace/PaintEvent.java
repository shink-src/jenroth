package org.jenroth.core.trace;

import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;

public class PaintEvent extends PlatformEvent {
    /** Tick count for the next frame. */
    public long tickCount = -1;

    /** Random state at the start of the next frame, as returned by {@code grng->peek(1024)}. */
    public int randomState = -1;

    public PaintEvent() {
        type = PlatformEventType.EVENT_PAINT;
    }
}
