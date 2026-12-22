package org.jenroth.gui.overlay;

/** An ImGui screen that is drawn on top of the game. */
public interface Overlay extends AutoCloseable {
    void update();

    @Override
    default void close() {}
}
