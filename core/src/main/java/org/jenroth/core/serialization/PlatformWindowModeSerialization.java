package org.jenroth.core.serialization;

import static org.jenroth.library.platform.PlatformWindowMode.*;

import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.library.serialization.CaseSensitivity;
import org.jenroth.library.serialization.EnumSerializer;

/**
 * Serialization of {@link PlatformWindowMode}, registered when this class is initialized. Classes that serialize window
 * modes through {@link org.jenroth.library.serialization.Serialization} call {@link #init()} from their static
 * initializer.
 */
public final class PlatformWindowModeSerialization {
    public static final EnumSerializer<PlatformWindowMode> SERIALIZER =
            EnumSerializer.builder(PlatformWindowMode.class, CaseSensitivity.CASE_INSENSITIVE)
                    .add(WINDOW_MODE_WINDOWED, "windowed")
                    .add(WINDOW_MODE_BORDERLESS, "borderless")
                    .add(WINDOW_MODE_FULLSCREEN_BORDERLESS, "fullscreen_borderless")
                    .add(WINDOW_MODE_FULLSCREEN_BORDERLESS, "borderless_fullscreen") // Alias for convenience.
                    .register();

    private PlatformWindowModeSerialization() {}

    public static void init() {}
}
