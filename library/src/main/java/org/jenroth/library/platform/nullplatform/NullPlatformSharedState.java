package org.jenroth.library.platform.nullplatform;

import java.util.HashMap;
import java.util.Map;

final class NullPlatformSharedState {
    final NullPlatformOptions options;
    final Map<Thread, NullOpenGLContext> contextByThread = new HashMap<>();
    boolean cursorShown = true;

    NullPlatformSharedState(NullPlatformOptions options) {
        assert !options.displayGeometries.isEmpty();

        this.options = options.copy();
    }
}
