package org.jenroth.library.platform;

public class PlatformGamepadAxisEvent extends PlatformGamepadEvent {
    public PlatformKey axis = PlatformKey.KEY_NONE; // TODO(captainurist): PlatformGamepadAxis
    public float value = 0.0f; // In [-1, 1] range.
}
