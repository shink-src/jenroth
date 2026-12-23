package org.jenroth.gui.overlay;

import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.library.logger.Logger.mmErrorIn;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.platform.application.PlatformApplication;

/**
 * Keeps the registered {@link Overlay}s and draws them on top of any other UI. Overlays are ImGui screens that are
 * mainly used for debugging, like the console or the render stats.
 */
public final class OverlaySystem implements AutoCloseable {
    public static final LogCategory OVERLAY_LOG_CATEGORY = new LogCategory("Overlay");

    private final Map<String, Overlay> overlays = new LinkedHashMap<>();
    private final Renderer renderer;
    private final PlatformApplication application;
    private boolean isEnabled = false;

    public OverlaySystem(Renderer renderer, PlatformApplication application) {
        this.renderer = renderer;
        this.application = application;
        this.application.installComponent(new OverlayEventHandler());
    }

    @Override
    public void close() {
        application.removeComponent(OverlayEventHandler.class);
        overlays.values().forEach(Overlay::close);
        overlays.clear();
    }

    /** Takes ownership of {@code overlay}, it's closed right away if {@code name} is taken. */
    public void addOverlay(String name, Overlay overlay) {
        if (overlays.containsKey(name)) {
            mmErrorIn(OVERLAY_LOG_CATEGORY,
                    "Can't add overlay \"{}\". Another overlay with the same name already exists.", name);
            overlay.close();
            return;
        }

        overlays.put(name, overlay);
    }

    public void removeOverlay(String name) {
        Overlay overlay = overlays.remove(name);
        if (overlay != null)
            overlay.close();
    }

    public void drawOverlays() {
        // ImGui is cycled even when the overlays are disabled, so that it consumes input events at the correct time.
        renderer.beginOverlays();
        if (isEnabled) {
            platform.setCursorShown(true);
            for (Overlay overlay : List.copyOf(overlays.values())) // Overlays can add and remove overlays.
                overlay.update();
        }
        renderer.endOverlays();
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enable) {
        isEnabled = enable;
    }
}
