package org.jenroth.io;

import static org.jenroth.io.InputEnumFunctions.allConfigurableInputActions;
import static org.jenroth.io.KeybindingsQuery.KEYBINDINGS_ALL;
import static org.jenroth.io.KeybindingsQuery.KEYBINDINGS_CONFIGURABLE;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

import org.jenroth.application.GameConfig;
import org.jenroth.application.KeyConfigEntry;
import org.jenroth.library.config.AnyConfigEntry;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.library.platform.PlatformKey;

public class KeyboardActionMapping {
    public static KeyboardActionMapping keyboardActionMapping;

    private final GameConfig _config;
    private final Map<InputAction, KeyConfigEntry> _keyboardEntryByInputAction = new EnumMap<>(InputAction.class);
    private final Map<InputAction, KeyConfigEntry> _gamepadEntryByInputAction = new EnumMap<>(InputAction.class);

    //----- (00459C8D) --------------------------------------------------------
    public KeyboardActionMapping(GameConfig config) {
        _config = config;

        fill(config.keybindings, _keyboardEntryByInputAction);
        fill(config.gamepad, _gamepadEntryByInputAction);
    }

    public PlatformKey keyFor(InputAction action) {
        KeyConfigEntry entry = _keyboardEntryByInputAction.get(action);
        return entry != null ? entry.value() : PlatformKey.KEY_NONE;
    }

    public PlatformKey gamepadKeyFor(InputAction action) {
        KeyConfigEntry entry = _gamepadEntryByInputAction.get(action);
        return entry != null ? entry.value() : PlatformKey.KEY_NONE;
    }

    // TODO(captainurist): maybe we need to split InputActions to sets by WindowType so guarantee of only one
    //                     InputAction per key is restored.
    public boolean isBound(InputAction action, PlatformKey key) {
        if (action == InputAction.INPUT_ACTION_INVALID || key == PlatformKey.KEY_NONE)
            return false;
        KeyConfigEntry keyboardEntry = _keyboardEntryByInputAction.get(action);
        if (keyboardEntry != null && keyboardEntry.value() == key)
            return true;
        KeyConfigEntry gamepadEntry = _gamepadEntryByInputAction.get(action);
        return gamepadEntry != null && gamepadEntry.value() == key;
    }

    /**
     * @param query                         Which input actions to include.
     * @return                              Keyboard bindings from the config.
     */
    public Map<InputAction, PlatformKey> currentKeybindings(KeybindingsQuery query) {
        return keybindings(query, KeyConfigEntry::value);
    }

    /**
     * @param query                         Which input actions to include.
     * @return                              Default keyboard bindings.
     */
    public Map<InputAction, PlatformKey> defaultKeybindings(KeybindingsQuery query) {
        return keybindings(query, KeyConfigEntry::defaultValue);
    }

    public void applyKeybindings(Map<InputAction, PlatformKey> keybindings) {
        for (Map.Entry<InputAction, PlatformKey> binding : keybindings.entrySet())
            _keyboardEntryByInputAction.get(binding.getKey()).setValue(binding.getValue());
    }

    private static void fill(ConfigSection section, Map<InputAction, KeyConfigEntry> mapping) {
        for (AnyConfigEntry anyEntry : section.entries())
            if (anyEntry instanceof KeyConfigEntry entry)
                mapping.put(entry.inputAction(), entry);
    }

    private Map<InputAction, PlatformKey> keybindings(KeybindingsQuery query,
                                                      Function<KeyConfigEntry, PlatformKey> keyGetter) {
        Map<InputAction, PlatformKey> result = new EnumMap<>(InputAction.class);
        _keyboardEntryByInputAction.forEach((action, entry) -> {
            if (query == KEYBINDINGS_ALL
                    || (query == KEYBINDINGS_CONFIGURABLE && allConfigurableInputActions().contains(action)))
                result.put(action, keyGetter.apply(entry));
        });
        return result;
    }
}
