package org.jenroth.application;

import org.jenroth.io.InputAction;
import org.jenroth.library.config.ConfigEntry;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.library.platform.PlatformKey;

public final class KeyConfigEntry extends ConfigEntry<PlatformKey> {
    private final InputAction _inputAction;

    public KeyConfigEntry(ConfigSection section, InputAction action, String name, PlatformKey defaultValue,
                          String description) {
        super(section, name, defaultValue, description);
        _inputAction = action;
    }

    public InputAction inputAction() {
        return _inputAction;
    }
}
