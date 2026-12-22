package org.jenroth.library.platform.proxy;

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

/**
 * A {@link PlatformWindow} that forwards to another one. Override a method and call
 * {@code ProxyWindow.super.method()} to forward from there.
 */
public interface ProxyWindow extends PlatformWindow {
    ProxyBase<PlatformWindow> windowProxy();

    static ProxyWindow of(PlatformWindow base) {
        ProxyBase<PlatformWindow> proxy = new ProxyBase<>(base);
        return () -> proxy;
    }

    @Override
    default void setTitle(String title) {
        windowProxy().nonNullBase().setTitle(title);
    }

    @Override
    default String title() {
        return windowProxy().nonNullBase().title();
    }

    @Override
    default void setIcon(RgbaImage image) {
        windowProxy().nonNullBase().setIcon(image);
    }

    @Override
    default void resize(Sizei size) {
        windowProxy().nonNullBase().resize(size);
    }

    @Override
    default Sizei size() {
        return windowProxy().nonNullBase().size();
    }

    @Override
    default void setPosition(Vec2i pos) {
        windowProxy().nonNullBase().setPosition(pos);
    }

    @Override
    default Vec2i position() {
        return windowProxy().nonNullBase().position();
    }

    @Override
    default void setVisible(boolean visible) {
        windowProxy().nonNullBase().setVisible(visible);
    }

    @Override
    default boolean isVisible() {
        return windowProxy().nonNullBase().isVisible();
    }

    @Override
    default void setResizable(boolean resizable) {
        windowProxy().nonNullBase().setResizable(resizable);
    }

    @Override
    default boolean isResizable() {
        return windowProxy().nonNullBase().isResizable();
    }

    @Override
    default void setWindowMode(PlatformWindowMode mode) {
        windowProxy().nonNullBase().setWindowMode(mode);
    }

    @Override
    default PlatformWindowMode windowMode() {
        return windowProxy().nonNullBase().windowMode();
    }

    @Override
    default void setOrientations(Flags<PlatformWindowOrientation> orientations) {
        windowProxy().nonNullBase().setOrientations(orientations);
    }

    @Override
    default Flags<PlatformWindowOrientation> orientations() {
        return windowProxy().nonNullBase().orientations();
    }

    @Override
    default void setGrabsMouse(boolean grabsMouse) {
        windowProxy().nonNullBase().setGrabsMouse(grabsMouse);
    }

    @Override
    default boolean grabsMouse() {
        return windowProxy().nonNullBase().grabsMouse();
    }

    @Override
    default void setMouseRelative(boolean mouseRelative) {
        windowProxy().nonNullBase().setMouseRelative(mouseRelative);
    }

    @Override
    default boolean isMouseRelative() {
        return windowProxy().nonNullBase().isMouseRelative();
    }

    @Override
    default Marginsi frameMargins() {
        return windowProxy().nonNullBase().frameMargins();
    }

    @Override
    default long nativeHandle() {
        return windowProxy().nonNullBase().nativeHandle();
    }

    @Override
    default void activate() {
        windowProxy().nonNullBase().activate();
    }

    @Override
    default void warpMouse(Vec2i position) {
        windowProxy().nonNullBase().warpMouse(position);
    }

    @Override
    default void setTextInputEnabled(boolean enabled) {
        windowProxy().nonNullBase().setTextInputEnabled(enabled);
    }

    @Override
    default PlatformOpenGLContext createOpenGLContext(PlatformOpenGLOptions options) {
        return windowProxy().nonNullBase().createOpenGLContext(options);
    }
}
