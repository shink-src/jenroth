package org.jenroth.scripting;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import party.iroiro.luajava.Lua;

/**
 * Fills a Lua table with the properties of an item that a script asks for.
 *
 * @param <T>                               Type of the items.
 */
final class LuaItemQueryTable<T> {
    private final Map<String, BiConsumer<Lua, T>> _mapping = new HashMap<>();

    /**
     * @param key                           Property name.
     * @param query                         Pushes the property value of the item onto the stack.
     */
    void add(String key, BiConsumer<Lua, T> query) {
        _mapping.putIfAbsent(key, query);
    }

    /**
     * Pushes a table of item properties.
     *
     * @param lua                           Lua state.
     * @param item                          Item to query.
     * @param queryTable                    Names of the properties to extract, all of them when empty. Unknown names
     *                                      are skipped.
     */
    void createTable(Lua lua, T item, List<String> queryTable) {
        lua.newTable();
        for (String key : queryTable.isEmpty() ? _mapping.keySet() : queryTable) {
            BiConsumer<Lua, T> query = _mapping.get(key);
            if (query == null)
                continue;
            query.accept(lua, item);
            lua.setField(-2, key);
        }
    }
}
