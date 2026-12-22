package org.jenroth.engine.evt;

import static org.jenroth.engine.Engine.engine;

import org.jenroth.engine.Engine;

/**
 * The parts of the engine that the event code calls into.
 */
interface EvtDeps {
    /**
     * @return                          Events of the current map.
     */
    default EvtProgram localEventMap() {
        return engine._localEventMap;
    }

    /**
     * @return                          Events of global.evt.
     */
    default EvtProgram globalEventMap() {
        return engine._globalEventMap;
    }

    /**
     * @param index                     Index into the current map's string table.
     * @return                          The string, or an empty one if the index is out of range.
     */
    default String levelString(int index) {
        return Engine.levelString(index);
    }

    /**
     * @return                          Map variables of the current map, saved with the game.
     */
    default byte[] mapVars() {
        return engine._persistentVariables.mapVars;
    }

    /**
     * @return                          Decoration variables of the current map, saved with the game.
     */
    default byte[] decorVars() {
        return engine._persistentVariables.decorVars;
    }

    default void setStatusEvent(String text) {
        engine._statusBar.setEvent(text);
    }

    default void nothingHere() {
        engine._statusBar.nothingHere();
    }
}
