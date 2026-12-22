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
    private final NullPlatformSharedState _state;
    private String _title = "";
    private Vec2i _position;
    private Sizei _size;
    private boolean _visible = true;
    private boolean _resizable = true;
    private PlatformWindowMode _mode = PlatformWindowMode.WINDOW_MODE_WINDOWED;
    private boolean _grabsMouse = false;
    private boolean _mouseRelative = false;
    private Flags<PlatformWindowOrientation> _orientations = Flags.of(PlatformWindowOrientation.LANDSCAPE_LEFT,
            PlatformWindowOrientation.LANDSCAPE_RIGHT, PlatformWindowOrientation.PORTRAIT_UP,
            PlatformWindowOrientation.PORTRAIT_DOWN);

    NullWindow(NullPlatformSharedState state) {
        assert state != null;

        _state = state;
        _position = state.options.defaultWindowPosition;
        _size = state.options.defaultWindowSize;
    }

    @Override
    public void setTitle(String title) {
        _title = title;
    }

    @Override
    public String title() {
        return _title;
    }

    @Override
    public void setIcon(RgbaImage image) {
        // Do nothing.
    }

    @Override
    public void resize(Sizei size) {
        _size = size;
    }

    @Override
    public Sizei size() {
        return _size;
    }

    @Override
    public void setPosition(Vec2i pos) {
        _position = pos;
    }

    @Override
    public Vec2i position() {
        return _position;
    }

    @Override
    public void setVisible(boolean visible) {
        _visible = visible;
    }

    @Override
    public boolean isVisible() {
        return _visible;
    }

    @Override
    public void setResizable(boolean resizable) {
        _resizable = resizable;
    }

    @Override
    public boolean isResizable() {
        return _resizable;
    }

    @Override
    public void setWindowMode(PlatformWindowMode mode) {
        _mode = mode;
    }

    @Override
    public PlatformWindowMode windowMode() {
        return _mode;
    }

    @Override
    public void setGrabsMouse(boolean grabsMouse) {
        _grabsMouse = grabsMouse;
    }

    @Override
    public boolean grabsMouse() {
        return _grabsMouse;
    }

    @Override
    public void setOrientations(Flags<PlatformWindowOrientation> orientations) {
        _orientations = orientations;
    }

    @Override
    public Flags<PlatformWindowOrientation> orientations() {
        return _orientations;
    }

    @Override
    public void setMouseRelative(boolean mouseRelative) {
        _mouseRelative = mouseRelative;
    }

    @Override
    public boolean isMouseRelative() {
        return _mouseRelative;
    }

    @Override
    public Marginsi frameMargins() {
        if (_mode == PlatformWindowMode.WINDOW_MODE_WINDOWED) {
            return _state.options.defaultFrameMargins;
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
        return new NullOpenGLContext(_state);
    }
}
