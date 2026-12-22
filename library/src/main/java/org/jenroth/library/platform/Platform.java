package org.jenroth.library.platform;

import java.util.List;
import java.util.ServiceLoader;

import org.jenroth.library.geometry.Recti;
import org.jenroth.utility.OeException;

/**
 * Platform abstraction layer.
 *
 * <p>Platform classes can be broadly divided into three categories:
 * <ul>
 * <li>API handles. These classes don't hold any state and cannot be subclassed in user code.
 * <li>Extension points. These classes can hold state and can be subclassed in user code.
 * <li>Value types.
 * </ul>
 *
 * <p>API handles exposed by the platform are:
 * <ul>
 * <li>{@code Platform}, which also works as a factory for other API handles.
 * <li>{@link PlatformWindow}, an API handle for a GUI window.
 * <li>{@link PlatformEventLoop}, an API handle for running an event loop.
 * <li>{@link PlatformOpenGLContext}, an API handle for accessing OpenGL API for a window.
 * </ul>
 *
 * <p>Then there are the following extension points:
 * <ul>
 * <li>{@link PlatformEventHandler}, which should be subclassed in user code to handle platform events. An instance is
 * passed to {@link PlatformEventLoop} methods, so this is where the calls back into the user code happen.
 * </ul>
 *
 * <p>That's it, there is only one extension point. If you want fancy event handler chains, you can use
 * {@code FilteringEventHandler}.
 *
 * <p>And then there are value types:
 * <ul>
 * <li>All kinds of enums for keyboard keys, mouse keys, and modifiers.
 * <li>{@link PlatformEvent} and subclasses for delivering events to {@link PlatformEventHandler}.
 * </ul>
 *
 * <p>All platform classes don't throw but write errors to log instead. See per-method docs for details on how errors
 * are reported by each method.
 *
 * <p>The program's {@code main} takes the role of the C++ {@code platformMain}.
 *
 * <p>Some guidelines on adding new functionality to platform classes:
 * <ul>
 * <li>If something can be done at the next abstraction layer, then it <i>should</i> be done at the next abstraction
 * layer. Don't clutter platform API.
 * <li>Platform API should be reasonably minimal, and methods should be orthogonal. You can think of orthogonality in
 * terms of information content, "is this method returning bits that can also be accessed through another method?" E.g.
 * compare {@code position} + {@code setPosition} + {@code framePosition} + {@code setFramePosition} for a window class,
 * vs {@code position} + {@code setPosition} + {@code frameMargins}. The latter set of methods is orthogonal, the former
 * is not.
 * <li>The points above mean that platform API handles shouldn't expose non-virtual methods.
 * <li>Platform API should be getter/setter symmetric as long as the underlying OS API is symmetric. E.g. in the example
 * above there is no {@code setFrameMargins} method because this is not how window frames work.
 * <li>Platform API handles shouldn't hold state. Don't expose APIs that take ownership of user-allocated data, and
 * don't cache values returned by the OS (if needed, caching should be implemented at the next abstraction layer). Again,
 * you can think about this in terms of information content, "platform API handle doesn't expose any bits of state
 * through its API that cannot be accessed through the underlying OS API".
 * </ul>
 */
public interface Platform extends PlatformHandle {
    /**
     * Creates a standard platform, provided by the {@link PlatformProvider} service on the class path.
     *
     * @return                              A newly created {@code Platform}.
     * @throws OeException                  If there's no {@link PlatformProvider} on the class path.
     */
    static Platform createStandardPlatform() {
        return ServiceLoader.load(PlatformProvider.class).findFirst()
                .orElseThrow(() -> new OeException("No standard platform implementation on the class path"))
                .createPlatform();
    }

    /**
     * Creates a new platform window.
     *
     * @return                              Newly created window, or {@code null} on error.
     */
    PlatformWindow createWindow();

    /**
     * Creates a new platform window suitable for a Vulkan surface.
     *
     * @return                              Newly created window, or {@code null} on error.
     */
    default PlatformWindow createVulkanWindow() {
        return createWindow();
    }

    /**
     * @return                              Required Vulkan instance extension names for creating surfaces.
     */
    default List<String> vulkanInstanceExtensions() {
        return List.of();
    }

    /**
     * Creates a Vulkan surface for a native window handle.
     *
     * @param nativeWindow                  Native window handle ({@link PlatformWindow#nativeHandle()}).
     * @param vkInstanceHandle              Native {@code VkInstance} handle.
     * @return                              Native {@code VkSurfaceKHR} handle, or {@code 0} on failure.
     */
    default long createVulkanSurface(long nativeWindow, long vkInstanceHandle) {
        return 0L;
    }

    /**
     * Destroys a Vulkan surface previously created by {@link #createVulkanSurface}.
     *
     * @param vkInstanceHandle              Native {@code VkInstance} handle.
     * @param surfaceHandle                 Native {@code VkSurfaceKHR} handle.
     */
    default void destroyVulkanSurface(long vkInstanceHandle, long surfaceHandle) {}

    /**
     * Creates a new event loop.
     *
     * @return                              Newly created event loop, or {@code null} on error.
     */
    PlatformEventLoop createEventLoop();

    /**
     * This function lists the gamepads currently connected to the system. The gamepad objects themselves are owned
     * by the platform and are destroyed automatically when disconnected. If you're caching them in your code, then
     * make sure to subscribe to {@code EVENT_GAMEPAD_DISCONNECTED}, it is guaranteed to fire before the gamepad object
     * is destroyed.
     *
     * @return                              All gamepads connected to the system.
     */
    List<PlatformGamepad> gamepads();

    /**
     * Shows / hides system cursor (on top of all windows created by this platform).
     *
     * @param cursorShown                   Whether to show the system cursor.
     */
    void setCursorShown(boolean cursorShown);

    /**
     * Getter for {@link #setCursorShown}.
     *
     * @return                              Whether the system cursor is currently shown on top of windows created by
     *                                      this platform.
     */
    boolean isCursorShown();

    /**
     * @return                              Geometries of all monitors on current system, or an empty list in case of an
     *                                      error.
     */
    List<Recti> displayGeometries();

    /**
     * Shows a modal message box.
     *
     * @param title                         Title of the message box window.
     * @param message                       Message to display.
     */
    void showMessageBox(String title, String message);

    /**
     * @return                              Current value of a monotonic clock in milliseconds.
     */
    long tickCount();
}
