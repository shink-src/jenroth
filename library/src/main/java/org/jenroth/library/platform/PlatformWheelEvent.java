package org.jenroth.library.platform;

import org.jenroth.library.geometry.Vec2i;

public class PlatformWheelEvent extends PlatformWindowEvent {
    public Vec2i angleDelta = new Vec2i(); // 1 unit = 1/8 degree.
}
