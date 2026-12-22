package org.jenroth.library.platform.application;

/**
 * Implement {@code PlatformApplicationAware} in your component to get access to an application instance that it was
 * installed into. Each implementing object holds one {@link Installation} and returns it from
 * {@link #platformInstallation}.
 */
public interface PlatformApplicationAware {
    /** Installation state of a component, filled in by the {@link PlatformApplication}. */
    final class Installation {
        PlatformApplication _application;
        PlatformComponentStorage _componentStorage;
    }

    Installation platformInstallation();

    default PlatformApplication application() {
        return platformInstallation()._application;
    }

    default <T> T component(Class<T> type) {
        assert application() != null; // Should be installed.
        return platformInstallation()._componentStorage.require(type);
    }

    /**
     * Called after installation into a {@code PlatformApplication}. {@link #application} returns non-null inside this
     * function.
     */
    default void installNotify() {}

    /**
     * Called before removal from a {@code PlatformApplication}. {@link #application} returns non-null inside this
     * function.
     */
    default void removeNotify() {}
}
