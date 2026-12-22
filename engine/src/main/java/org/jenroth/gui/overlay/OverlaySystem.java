package org.jenroth.gui.overlay;

import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.library.logger.Logger.MM_ERROR_IN;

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

    private final Map<String, Overlay> _overlays = new LinkedHashMap<>();
    private final Renderer _renderer;
    private final PlatformApplication _application;
    private boolean _isEnabled = false;

    public OverlaySystem(Renderer renderer, PlatformApplication application) {
        _renderer = renderer;
        _application = application;
        _application.installComponent(new OverlayEventHandler());
    }

    @Override
    public void close() {
        _application.removeComponent(OverlayEventHandler.class);
        _overlays.values().forEach(Overlay::close);
        _overlays.clear();
    }

    /** Takes ownership of {@code overlay}, it's closed right away if {@code name} is taken. */
    public void addOverlay(String name, Overlay overlay) {
        if (_overlays.containsKey(name)) {
            MM_ERROR_IN(OVERLAY_LOG_CATEGORY,
                    "Can't add overlay \"{}\". Another overlay with the same name already exists.", name);
            overlay.close();
            return;
        }

        _overlays.put(name, overlay);
    }

    public void removeOverlay(String name) {
        Overlay overlay = _overlays.remove(name);
        if (overlay != null)
            overlay.close();
    }

    public void drawOverlays() {
        // ImGui is cycled even when the overlays are disabled, so that it consumes input events at the correct time.
        _renderer.beginOverlays();
        if (_isEnabled) {
            platform.setCursorShown(true);
            for (Overlay overlay : List.copyOf(_overlays.values())) // Overlays can add and remove overlays.
                overlay.update();
        }
        _renderer.endOverlays();
    }

    public boolean isEnabled() {
        return _isEnabled;
    }

    public void setEnabled(boolean enable) {
        _isEnabled = enable;
    }
}
