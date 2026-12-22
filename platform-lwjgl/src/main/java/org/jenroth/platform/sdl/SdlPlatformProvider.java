package org.jenroth.platform.sdl;

import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformProvider;

public final class SdlPlatformProvider implements PlatformProvider {
    @Override
    public Platform createPlatform() {
        return new SdlPlatform();
    }
}
