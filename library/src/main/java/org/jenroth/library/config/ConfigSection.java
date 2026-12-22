package org.jenroth.library.config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ConfigSection {
    private final Config _config;
    private final String _name;
    private final Map<String, AnyConfigEntry> _entryByName = new TreeMap<>();

    @SuppressWarnings("this-escape")
    public ConfigSection(Config config, String name) {
        assert config != null;
        assert !name.isEmpty();

        _config = config;
        _name = name;

        config.registerSection(this);
    }

    public Config config() {
        return _config;
    }

    public String name() {
        return _name;
    }

    public void registerEntry(AnyConfigEntry entry) {
        assert entry != null;
        assert !_entryByName.containsKey(entry.name());

        _entryByName.put(entry.name(), entry);
    }

    public AnyConfigEntry entry(String name) {
        return _entryByName.get(name);
    }

    public List<AnyConfigEntry> entries() {
        return List.copyOf(_entryByName.values());
    }
}
