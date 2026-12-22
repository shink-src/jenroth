package org.jenroth.scripting;

import static org.jenroth.scripting.LuaHelpers.checkString;
import static org.jenroth.scripting.LuaHelpers.pushFunction;
import static org.jenroth.scripting.LuaHelpers.setFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.jenroth.library.config.AnyConfigEntry;
import org.jenroth.library.config.Config;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.utility.OeException;

import party.iroiro.luajava.Lua;

/**
 * {@code require "bindings.config"}.
 *
 * <p>Config entries are exposed as objects with {@code value}, {@code default}, {@code name}, {@code section},
 * {@code description} and {@code path} properties, and {@code reset}, {@code toggle} and {@code getType} methods. Only
 * {@code value} is writable.
 */
public final class ConfigBindings implements IBindings {
    private final Config _config;

    public ConfigBindings(Config config) {
        _config = config;
    }

    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        setFunction(lua, "entry", state -> {
            if (state.getTop() == 1) {
                pushEntry(state, entry(checkString(state, 1)));
            } else {
                pushEntry(state, entry(checkString(state, 1), checkString(state, 2)));
            }
            return 1;
        });
        setFunction(lua, "list", state -> {
            List<AnyConfigEntry> entries = list(checkString(state, 1), checkString(state, 2));
            state.createTable(entries.size(), 0);
            for (int i = 0; i < entries.size(); i++) {
                pushEntry(state, entries.get(i));
                state.rawSetI(-2, i + 1);
            }
            return 1;
        });
    }

    private AnyConfigEntry entry(String entryName) {
        List<AnyConfigEntry> entries = new ArrayList<>();
        for (ConfigSection section : _config.sections()) {
            AnyConfigEntry entry = section.entry(entryName);
            if (entry != null)
                entries.add(entry);
        }

        if (entries.isEmpty())
            throw new OeException("Can't find config entry '{}'", entryName);

        if (entries.size() > 1) {
            throw new OeException("Several config entries named '{}' found ({})", entryName,
                    entries.stream().map(entry -> "'" + path(entry) + "'").collect(Collectors.joining(", ")));
        }

        return entries.getFirst();
    }

    private AnyConfigEntry entry(String sectionName, String entryName) {
        ConfigSection section = _config.section(sectionName);
        if (section == null)
            throw new OeException("Can't find config section '{}'", sectionName);

        AnyConfigEntry entry = section.entry(entryName);
        if (entry == null)
            throw new OeException("Can't find config entry '{}.{}'", sectionName, entryName);

        return entry;
    }

    private List<AnyConfigEntry> list(String sectionName, String filter) {
        Iterable<ConfigSection> sections;
        if (sectionName.isEmpty()) {
            sections = _config.sections();
        } else if (_config.section(sectionName) != null) {
            sections = List.of(_config.section(sectionName));
        } else {
            throw new OeException("Can't find config section '{}'", sectionName);
        }

        boolean filterIsDefault = filter.equals("default");
        boolean filterIsRegular = !filter.equals("default") && !filter.equals("!default");

        List<AnyConfigEntry> result = new ArrayList<>();
        for (ConfigSection section : sections) {
            for (AnyConfigEntry entry : section.entries()) {
                if (!filterIsRegular && entry.string().equals(entry.defaultString()) != filterIsDefault)
                    continue;
                if (filterIsRegular && !entry.name().contains(filter) && !entry.string().equals(filter))
                    continue;
                result.add(entry);
            }
        }
        return result;
    }

    private static void toggle(AnyConfigEntry entry) {
        if (entry.type() != Boolean.class)
            throw new OeException("Can't toggle value of a non-boolean config entry.");
        entry.setAnyValue(!(Boolean) entry.value());
    }

    private static String type(AnyConfigEntry entry) {
        Class<?> type = entry.type();
        if (type == Boolean.class)
            return "boolean";
        if (type == Float.class || type == Integer.class)
            return "number";
        return "string"; // Any other type is treated as a string.
    }

    private static String path(AnyConfigEntry entry) {
        return entry.section().name() + "." + entry.name();
    }

    private static void pushEntry(Lua lua, AnyConfigEntry entry) {
        lua.newTable(); // The entry object.
        lua.newTable(); // Its metatable.

        setFunction(lua, "__index", state -> {
            String key = checkString(state, 2);
            switch (key) {
                case "value" -> state.push(entry.string());
                case "default" -> state.push(entry.defaultString());
                case "name" -> state.push(entry.name());
                case "section" -> state.push(entry.section().name());
                case "description" -> state.push(entry.description());
                case "path" -> state.push(path(entry));
                case "reset" -> pushFunction(state, s -> {
                    entry.reset();
                    return 0;
                });
                case "toggle" -> pushFunction(state, s -> {
                    toggle(entry);
                    return 0;
                });
                case "getType" -> pushFunction(state, s -> {
                    s.push(type(entry));
                    return 1;
                });
                default -> state.pushNil();
            }
            return 1;
        });
        setFunction(lua, "__newindex", state -> {
            String key = checkString(state, 2);
            if (!key.equals("value"))
                throw new OeException("cannot write to a readonly property '{}'", key);
            entry.setString(checkString(state, 3));
            return 0;
        });

        lua.setMetatable(-2);
    }
}
