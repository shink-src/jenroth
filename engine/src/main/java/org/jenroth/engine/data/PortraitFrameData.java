package org.jenroth.engine.data;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.utility.Flags;

public final class PortraitFrameData {
    public PortraitId portrait = PortraitId.PORTRAIT_INVALID; // Set on the 1st frame only.
    // Index of the face texture to look up, actual file name in icons.lod will be smth like "pcXX-YY", where YY is this
    // index.
    public int textureIndex = 0;
    public Duration frameLength = new Duration(); // Length of this frame in the animation.
    public Duration animationLength = new Duration(); // Set on the 1st frame, total animation length.
    public Flags<FrameFlag> flags = Flags.none();
}
