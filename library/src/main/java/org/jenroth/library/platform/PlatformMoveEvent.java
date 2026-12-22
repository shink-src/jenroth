package org.jenroth.library.platform;

import org.jenroth.library.geometry.Vec2i;

public class PlatformMoveEvent extends PlatformWindowEvent {
    public Vec2i pos = new Vec2i(); // New position of the window.
}
