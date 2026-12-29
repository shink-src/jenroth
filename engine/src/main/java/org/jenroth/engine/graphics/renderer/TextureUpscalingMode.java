package org.jenroth.engine.graphics.renderer;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum TextureUpscalingMode implements IntEnum {
    TEXTURE_UPSCALING_OFF(0),
    TEXTURE_UPSCALING_GPU(1),
    TEXTURE_UPSCALING_JSCYL(2);

    public static final EnumSerializer<TextureUpscalingMode> SERIALIZER =
            EnumSerializer.builder(TextureUpscalingMode.class, CASE_INSENSITIVE)
                .add(TEXTURE_UPSCALING_OFF, "off")
                .add(TEXTURE_UPSCALING_OFF, "false")
                .add(TEXTURE_UPSCALING_OFF, "none")
                .add(TEXTURE_UPSCALING_OFF, "0")
                .add(TEXTURE_UPSCALING_GPU, "gpu")
                .add(TEXTURE_UPSCALING_GPU, "true")
                .add(TEXTURE_UPSCALING_GPU, "easu")
                .add(TEXTURE_UPSCALING_GPU, "1")
                .add(TEXTURE_UPSCALING_JSCYL, "jscyl")
                .add(TEXTURE_UPSCALING_JSCYL, "ncnn")
                .add(TEXTURE_UPSCALING_JSCYL, "ai")
                .add(TEXTURE_UPSCALING_JSCYL, "2")
                .register();

    private final int value;

    TextureUpscalingMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public boolean isGpu() {
        return this == TEXTURE_UPSCALING_GPU;
    }

    public boolean isJscyl() {
        return this == TEXTURE_UPSCALING_JSCYL;
    }

    public static TextureUpscalingMode of(int value) {
        return IntEnum.of(TextureUpscalingMode.class, value);
    }
}
