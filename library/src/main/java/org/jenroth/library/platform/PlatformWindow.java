package org.jenroth.library.platform;

import org.jenroth.library.geometry.Marginsi;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

/**
 * Abstraction for accessing platform-specific window API.
 *
 * <p>This class is essentially an API handle and doesn't hold any state. Windows users can think about it as a thin
 * wrapper atop of {@code HWND}.
 *
 * <p>Event processing & state storage can be done by subclassing {@link PlatformEventHandler} and then using it when
 * calling into {@link PlatformEventLoop}.
 */
public interface PlatformWindow extends PlatformHandle {
    void setTitle(String title);

    String title();

    /**
     * @param image                         Window icon. Implementations copy it if they need to keep it.
     */
    void setIcon(RgbaImage image);
    // No getter, sorry.

    void resize(Sizei size);

    Sizei size();

    void setPosition(Vec2i pos);

    Vec2i position();

    void setVisible(boolean visible);

    boolean isVisible();

    void setResizable(boolean resizable);

    boolean isResizable();

    void setWindowMode(PlatformWindowMode mode);

    PlatformWindowMode windowMode();

    void setGrabsMouse(boolean grabsMouse);

    boolean grabsMouse();

    void setOrientations(Flags<PlatformWindowOrientation> orientations);

    Flags<PlatformWindowOrientation> orientations();

    /**
     * Setter for the relative mouse motion mode. When enabled for a given window, the cursor is hidden for that window
     * while it has focus, and relative mouse motion is properly handled (w/o window edge clamping).
     *
     * @param mouseRelative                 Whether relative mouse motion mode should be enabled for this window.
     */
    void setMouseRelative(boolean mouseRelative);

    boolean isMouseRelative();

    Marginsi frameMargins();

    /**
     * @return                              Pointer to the native window, e.g. {@code SDL_Window} on SDL.
     */
    long nativeHandle();

    void activate();

    /**
     * Moves the mouse pointer inside this window.
     *
     * <p>Note that this function has no corresponding getter, and this is intentional. Mouse pointer coords are passed
     * in mouse events, and it's the only place to get them from.
     *
     * <p>Also note that this call might generate an {@code EVENT_MOUSE_MOVE} event.
     *
     * @param position                      Position in window coordinates to move mouse pointer to.
     */
    void warpMouse(Vec2i position);

    /**
     * Turns text input events on or off. They are off for a new window.
     *
     * @param enabled                       Whether this window should receive text input events.
     */
    default void setTextInputEnabled(boolean enabled) {}

    /**
     * @param options                       Attributes of the context.
     * @return                              Newly created context, or {@code null} on error.
     */
    PlatformOpenGLContext createOpenGLContext(PlatformOpenGLOptions options);
}
