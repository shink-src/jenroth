package org.jenroth.scripting;

import party.iroiro.luajava.Lua;

/**
 * A group of functions that scripts load with {@code require "bindings.<name>"}.
 *
 * @see ScriptingSystem#addBindings
 */
public interface IBindings {
    /**
     * Pushes a table with the bound functions onto the stack of {@code lua}.
     *
     * @param lua                           Lua state to create the table in.
     */
    void createBindingTable(Lua lua);
}
