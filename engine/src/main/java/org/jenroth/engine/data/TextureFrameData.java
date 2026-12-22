package org.jenroth.engine.data;

import org.jenroth.core.time.Duration;
import org.jenroth.utility.Flags;

public final class TextureFrameData {
    public String textureName = ""; // Texture name, to be looked up in bitmaps.lod.
    public Duration frameLength = new Duration(); // Duration of this frame.
    public Duration animationLength = new Duration(); // Total animation duration. Set only for the first frame in a sequence.
    public Flags<FrameFlag> flags = Flags.none();
}
