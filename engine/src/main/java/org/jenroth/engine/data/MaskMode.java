package org.jenroth.engine.data;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

/**
 * How the transparent pixels of a game image are picked.
 */
public enum MaskMode implements IntEnum {
    MASK_DEFAULT(0), // Palette entry #0 is transparent if the image's `zeroIsTransparent` flag says so.
    MASK_NONE(1), // Opaque, whatever the flag says.
    MASK_ZERO(2), // Palette entry #0 is transparent, whatever the flag says.
    MASK_COLOR(3); // Pixels of the mask color are transparent.

    public static final EnumSerializer<MaskMode> SERIALIZER =
            EnumSerializer.builder(MaskMode.class, CASE_INSENSITIVE)
                .add(MASK_DEFAULT, "default")
                .add(MASK_NONE, "none")
                .add(MASK_ZERO, "zero")
                .add(MASK_COLOR, "color")
                .register();

    private final int value;

    MaskMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
