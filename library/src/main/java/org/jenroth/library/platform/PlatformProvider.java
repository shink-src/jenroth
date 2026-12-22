package org.jenroth.library.platform;

/**
 * Service provider of the platform returned by {@link Platform#createStandardPlatform()}, registered in
 * {@code META-INF/services/org.jenroth.library.platform.PlatformProvider}.
 */
public interface PlatformProvider {
    Platform createPlatform();
}
