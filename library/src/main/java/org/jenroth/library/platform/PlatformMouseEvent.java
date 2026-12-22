package org.jenroth.library.platform;

import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.Flags;

public class PlatformMouseEvent extends PlatformWindowEvent {
    /** Button that caused this event, or {@code BUTTON_NONE} for move events. */
    public PlatformMouseButton button = PlatformMouseButton.BUTTON_NONE;
    public Flags<PlatformMouseButton> buttons = Flags.none(); // Currently pressed mouse buttons.
    public Vec2i pos = new Vec2i(); // Window-relative cursor position.
    public Vec2i rel = new Vec2i(); // Mouse motion since the last mouse event.
    public boolean isDoubleClick = false;
}
