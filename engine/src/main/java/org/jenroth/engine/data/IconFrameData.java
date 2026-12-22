package org.jenroth.engine.data;

import org.jenroth.core.time.Duration;
import org.jenroth.utility.Flags;

public final class IconFrameData {
    public String textureName = ""; // Texture name for this frame, to be looked up in icons.lod.
    public Flags<FrameFlag> flags = Flags.none();
    public String animationName = ""; // Animation name (e.g. "turnstart"), set only on the 1st frame.
    public Duration animationLength = new Duration(); // Set on the 1st frame, total animation length.
    public Duration frameLength = new Duration(); // Length of this frame in the animation.
}
