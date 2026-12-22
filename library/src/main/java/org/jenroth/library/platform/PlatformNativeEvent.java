package org.jenroth.library.platform;

public class PlatformNativeEvent extends PlatformEvent {
    /** Address of a native event, in our case this is an {@code SDL_Event}. Never {@code 0}. */
    public long nativeEvent = 0;
}
