package org.jenroth.library.platform.proxy;

import java.util.List;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformGamepad;
import org.jenroth.library.platform.PlatformWindow;

/**
 * A {@link Platform} that forwards to another one. Override a method and call {@code ProxyPlatform.super.method()} to
 * forward from there.
 */
public interface ProxyPlatform extends Platform {
    ProxyBase<Platform> platformProxy();

    static ProxyPlatform of(Platform base) {
        ProxyBase<Platform> proxy = new ProxyBase<>(base);
        return () -> proxy;
    }

    @Override
    default PlatformWindow createWindow() {
        return platformProxy().nonNullBase().createWindow();
    }

    @Override
    default PlatformWindow createVulkanWindow() {
        return platformProxy().nonNullBase().createVulkanWindow();
    }

    @Override
    default List<String> vulkanInstanceExtensions() {
        return platformProxy().nonNullBase().vulkanInstanceExtensions();
    }

    @Override
    default long createVulkanSurface(long nativeWindow, long vkInstanceHandle) {
        return platformProxy().nonNullBase().createVulkanSurface(nativeWindow, vkInstanceHandle);
    }

    @Override
    default void destroyVulkanSurface(long vkInstanceHandle, long surfaceHandle) {
        platformProxy().nonNullBase().destroyVulkanSurface(vkInstanceHandle, surfaceHandle);
    }

    @Override
    default PlatformEventLoop createEventLoop() {
        return platformProxy().nonNullBase().createEventLoop();
    }

    @Override
    default List<PlatformGamepad> gamepads() {
        return platformProxy().nonNullBase().gamepads();
    }

    @Override
    default void setCursorShown(boolean cursorShown) {
        platformProxy().nonNullBase().setCursorShown(cursorShown);
    }

    @Override
    default boolean isCursorShown() {
        return platformProxy().nonNullBase().isCursorShown();
    }

    @Override
    default List<Recti> displayGeometries() {
        return platformProxy().nonNullBase().displayGeometries();
    }

    @Override
    default void showMessageBox(String title, String message) {
        platformProxy().nonNullBase().showMessageBox(title, message);
    }

    @Override
    default long tickCount() {
        return platformProxy().nonNullBase().tickCount();
    }
}
