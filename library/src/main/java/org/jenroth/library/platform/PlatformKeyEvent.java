package org.jenroth.library.platform;

import org.jenroth.utility.Flags;

public class PlatformKeyEvent extends PlatformWindowEvent {
    public PlatformKey key = PlatformKey.KEY_NONE;
    public Flags<PlatformModifier> mods = Flags.none();
    public boolean isAutoRepeat = false;
}
