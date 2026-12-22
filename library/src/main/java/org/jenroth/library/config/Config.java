package org.jenroth.library.config;

import static org.jenroth.library.logger.Logger.MM_WARNING;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.utility.streams.FileInputStream;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.string.Wrap;
import org.jenroth.utility.system.OePath;

/**
 * Base class for configs. Sections register themselves on construction, so subclasses declare them as fields.
 */
public class Config {
    private final Map<String, ConfigSection> _sectionByName = new TreeMap<>();

    public void load(OePath path) {
        try (FileInputStream stream = new FileInputStream(path)) { // Will throw if file doesn't exist.
            load(stream);
        }
    }

    public void save(OePath path) {
        try (FileOutputStream stream = new FileOutputStream(path)) {
            save(stream);
        }
    }

    public void load(InputStream stream) {
        Map<String, Map<String, String>> ini = IniFile.decode(stream.readAllString()); // This can throw.

        for (Map.Entry<String, Map<String, String>> iniSection : ini.entrySet()) {
            ConfigSection section = section(iniSection.getKey());
            if (section == null)
                continue;

            for (Map.Entry<String, String> iniValue : iniSection.getValue().entrySet()) {
                AnyConfigEntry entry = section.entry(iniValue.getKey());
                if (entry == null)
                    continue;

                try {
                    entry.setString(iniValue.getValue());
                } catch (RuntimeException e) {
                    MM_WARNING("Could not load config entry '[{}]/{}': {}. Value unchanged.",
                            iniSection.getKey(), iniValue.getKey(), e.getMessage());
                }
            }
        }
    }

    public void save(OutputStream stream) {
        // ini::IniFile doesn't support comments so we just write things out ourselves.
        for (ConfigSection section : sections()) {
            stream.write(Format.format("[{}]\n", section.name()));

            for (AnyConfigEntry entry : section.entries()) {
                if (!entry.description().isEmpty())
                    for (String line : Wrap.wrapText(entry.description(), 78))
                        stream.write(Format.format("; {}\n", line));
                stream.write(Format.format("; Default is '{}'.\n", entry.defaultString()));
                stream.write(Format.format("{} = {}\n", entry.name(), entry.string()));
                stream.write("\n");
            }

            stream.write("\n");
        }
    }

    public void reset() {
        for (ConfigSection section : sections())
            for (AnyConfigEntry entry : section.entries())
                entry.reset();
    }

    public void registerSection(ConfigSection section) {
        assert section != null;
        assert !_sectionByName.containsKey(section.name());

        _sectionByName.put(section.name(), section);
    }

    public ConfigSection section(String name) {
        return _sectionByName.get(name);
    }

    public List<ConfigSection> sections() {
        return List.copyOf(_sectionByName.values());
    }
}
