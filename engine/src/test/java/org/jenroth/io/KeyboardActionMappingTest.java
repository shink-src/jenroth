package org.jenroth.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.io.InputAction.*;
import static org.jenroth.io.KeybindingsQuery.KEYBINDINGS_ALL;
import static org.jenroth.io.KeybindingsQuery.KEYBINDINGS_CONFIGURABLE;
import static org.jenroth.library.platform.PlatformKey.*;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.library.platform.PlatformKey;

public class KeyboardActionMappingTest {
    private final GameConfig config = new GameConfig();
    private final KeyboardActionMapping mapping = new KeyboardActionMapping(config);

    @Test
    public void keyboardAndGamepadBindings() {
        config.keybindings.Forward.setValue(KEY_W);

        assertEquals(KEY_W, mapping.keyFor(INPUT_ACTION_MOVE_FORWARD));
        assertEquals(KEY_GAMEPAD_LEFTSTICK_UP, mapping.gamepadKeyFor(INPUT_ACTION_MOVE_FORWARD));
        assertTrue(mapping.isBound(INPUT_ACTION_MOVE_FORWARD, KEY_W));
        assertTrue(mapping.isBound(INPUT_ACTION_MOVE_FORWARD, KEY_GAMEPAD_LEFTSTICK_UP));
        assertFalse(mapping.isBound(INPUT_ACTION_MOVE_FORWARD, KEY_S));
        assertFalse(mapping.isBound(INPUT_ACTION_INVALID, KEY_W));
        assertFalse(mapping.isBound(INPUT_ACTION_CENTER_VIEW, KEY_NONE));
    }

    @Test
    public void currentAndDefaultBindings() {
        PlatformKey defaultKey = config.keybindings.Forward.defaultValue();
        mapping.applyKeybindings(Map.of(INPUT_ACTION_MOVE_FORWARD, KEY_W));

        assertEquals(KEY_W, config.keybindings.Forward.value());
        assertEquals(KEY_W, mapping.currentKeybindings(KEYBINDINGS_ALL).get(INPUT_ACTION_MOVE_FORWARD));
        assertEquals(defaultKey, mapping.defaultKeybindings(KEYBINDINGS_ALL).get(INPUT_ACTION_MOVE_FORWARD));
    }

    @Test
    public void configurableBindings() {
        Map<InputAction, PlatformKey> all = mapping.currentKeybindings(KEYBINDINGS_ALL);
        Map<InputAction, PlatformKey> configurable = mapping.currentKeybindings(KEYBINDINGS_CONFIGURABLE);

        assertTrue(all.containsKey(INPUT_ACTION_ESCAPE));
        assertFalse(configurable.containsKey(INPUT_ACTION_ESCAPE));
        assertTrue(configurable.containsKey(INPUT_ACTION_MOVE_FORWARD));
    }
}
