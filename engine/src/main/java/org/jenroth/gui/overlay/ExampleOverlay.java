package org.jenroth.gui.overlay;

import imgui.ImGui;

public final class ExampleOverlay implements Overlay {
    @Override
    public void update() {
        ImGui.showDemoWindow();
    }
}
