package org.jenroth.library.platform.nullplatform;

import org.jenroth.library.geometry.Marginsi;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.library.platform.PlatformWindowOrientation;
import org.jenroth.utility.Flags;

public class NullWindow implements PlatformWindow {
    private final NullPlatformSharedState state;
    private String title = "";
    private Vec2i position;
    private Sizei size;
    private boolean visible = true;
    private boolean resizable = true;
    private PlatformWindowMode mode = PlatformWindowMode.WINDOW_MODE_WINDOWED;
    private boolean grabsMouse = false;
    private boolean mouseRelative = false;
    private Flags<PlatformWindowOrientation> orientations = Flags.of(PlatformWindowOrientation.LANDSCAPE_LEFT,
            PlatformWindowOrientation.LANDSCAPE_RIGHT, PlatformWindowOrientation.PORTRAIT_UP,
            PlatformWindowOrientation.PORTRAIT_DOWN);

    NullWindow(NullPlatformSharedState state) {
        assert state != null;

        this.state = state;
        position = state.options.defaultWindowPosition;
        size = state.options.defaultWindowSize;
    }

    @Override
    public void setTitle(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public void setIcon(RgbaImage image) {
        // Do nothing.
    }

    @Override
    public void resize(Sizei size) {
        this.size = size;
    }

    @Override
    public Sizei size() {
        return size;
    }

    @Override
    public void setPosition(Vec2i pos) {
        position = pos;
    }

    @Override
    public Vec2i position() {
        return position;
    }

    @Override
    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    @Override
    public boolean isVisible() {
        return visible;
    }

    @Override
    public void setResizable(boolean resizable) {
        this.resizable = resizable;
    }

    @Override
    public boolean isResizable() {
        return resizable;
    }

    @Override
    public void setWindowMode(PlatformWindowMode mode) {
        this.mode = mode;
    }

    @Override
    public PlatformWindowMode windowMode() {
        return mode;
    }

    @Override
    public void setGrabsMouse(boolean grabsMouse) {
        this.grabsMouse = grabsMouse;
    }

    @Override
    public boolean grabsMouse() {
        return grabsMouse;
    }

    @Override
    public void setOrientations(Flags<PlatformWindowOrientation> orientations) {
        this.orientations = orientations;
    }

    @Override
    public Flags<PlatformWindowOrientation> orientations() {
        return orientations;
    }

    @Override
    public void setMouseRelative(boolean mouseRelative) {
        this.mouseRelative = mouseRelative;
    }

    @Override
    public boolean isMouseRelative() {
        return mouseRelative;
    }

    @Override
    public Marginsi frameMargins() {
        if (mode == PlatformWindowMode.WINDOW_MODE_WINDOWED) {
            return state.options.defaultFrameMargins;
        } else {
            return new Marginsi(0, 0, 0, 0);
        }
    }

    @Override
    public long nativeHandle() {
        return 0;
    }

    @Override
    public void activate() {
        // Do nothing.
    }

    @Override
    public void warpMouse(Vec2i position) {
        // Do nothing.
    }

    @Override
    public PlatformOpenGLContext createOpenGLContext(PlatformOpenGLOptions options) {
        return new NullOpenGLContext(state);
    }
}
