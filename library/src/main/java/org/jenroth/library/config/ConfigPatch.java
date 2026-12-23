package org.jenroth.library.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import org.jenroth.utility.OeException;

/**
 * Config patch, can be used to dump config state & restore it later.
 *
 * <p>Note that values are stored as strings and not as objects. This makes it easy to implement patch serialization,
 * and also means that we don't need to think what happens if the types in config patch and in the config don't match
 * (deserialization will throw if they don't).
 */
public final class ConfigPatch {
    private final List<ConfigPatchEntry> entries;

    public ConfigPatch() {
        this(List.of());
    }

    private ConfigPatch(List<ConfigPatchEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    public static ConfigPatch fromConfig(Config config) {
        return fromConfig(config, (section, entry) -> true);
    }

    public static ConfigPatch fromConfig(Config config, BiPredicate<ConfigSection, AnyConfigEntry> filter) {
        List<ConfigPatchEntry> result = new ArrayList<>();
        for (ConfigSection section : config.sections())
            for (AnyConfigEntry entry : section.entries())
                if (filter.test(section, entry))
                    result.add(new ConfigPatchEntry(section.name(), entry.name(), entry.string()));
        return new ConfigPatch(result);
    }

    public static ConfigPatch fromEntries(List<ConfigPatchEntry> entries) {
        return new ConfigPatch(entries);
    }

    public List<ConfigPatchEntry> entries() {
        return entries;
    }

    /**
     * Applies this config patch.
     *
     * @param config                        Config to apply this patch to.
     * @throws OeException                  If non-existent keys were found in the patch, and on value deserialization
     *                                      errors.
     */
    public void apply(Config config) {
        for (ConfigPatchEntry line : entries) {
            ConfigSection section = config.section(line.section());
            if (section == null)
                throw new OeException("Config section '{}' doesn't exist", line.section());

            AnyConfigEntry entry = section.entry(line.key());
            if (entry == null)
                throw new OeException("Config entry '{}.{}' doesn't exist", line.section(), line.key());

            entry.setString(line.value());
        }
    }
}
