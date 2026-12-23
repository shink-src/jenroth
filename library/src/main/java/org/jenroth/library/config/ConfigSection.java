package org.jenroth.library.config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ConfigSection {
    private final Config config;
    private final String name;
    private final Map<String, AnyConfigEntry> entryByName = new TreeMap<>();

    @SuppressWarnings("this-escape")
    public ConfigSection(Config config, String name) {
        assert config != null;
        assert !name.isEmpty();

        this.config = config;
        this.name = name;

        config.registerSection(this);
    }

    public Config config() {
        return config;
    }

    public String name() {
        return name;
    }

    public void registerEntry(AnyConfigEntry entry) {
        assert entry != null;
        assert !entryByName.containsKey(entry.name());

        entryByName.put(entry.name(), entry);
    }

    public AnyConfigEntry entry(String name) {
        return entryByName.get(name);
    }

    public List<AnyConfigEntry> entries() {
        return List.copyOf(entryByName.values());
    }
}
