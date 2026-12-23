package org.jenroth.engine.graphics.renderer;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum RendererType implements IntEnum {
    RENDERER_OPENGL(0),
    RENDERER_OPENGL_ES(1),
    RENDERER_NULL(2),
    RENDERER_VULKAN(3);

    public static final EnumSerializer<RendererType> SERIALIZER =
            EnumSerializer.builder(RendererType.class, CASE_INSENSITIVE)
                .add(RENDERER_OPENGL, "OpenGL")
                .add(RENDERER_OPENGL_ES, "OpenGLES")
                .add(RENDERER_OPENGL_ES, "OpenGL_ES")
                .add(RENDERER_NULL, "Null")
                .add(RENDERER_VULKAN, "Vulkan")
                .register();

    private final int value;

    RendererType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static RendererType of(int value) {
        return IntEnum.of(RendererType.class, value);
    }
}
