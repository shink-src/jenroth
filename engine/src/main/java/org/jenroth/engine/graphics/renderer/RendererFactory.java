package org.jenroth.engine.graphics.renderer;

import static org.jenroth.library.logger.Logger.mmInfo;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.Vis;

public final class RendererFactory {
    private RendererFactory() {}

    public static Renderer createRenderer(RendererType type, GameConfig config) {
        return createRenderer(type, config, EngineIocContainer.resolveDecalBuilder(),
                EngineIocContainer.resolveSpellFxRenderer(), EngineIocContainer.resolveVis());
    }

    public static Renderer createRenderer(RendererType type, GameConfig config, DecalBuilder decalBuilder,
            SpellFxRenderer spellFxRenderer, Vis vis) {
        switch (type) {
            case RENDERER_OPENGL:
                mmInfo("Initializing OpenGL renderer...");
                return new OpenGLRenderer(config, decalBuilder, spellFxRenderer, vis);

            case RENDERER_OPENGL_ES:
                mmInfo("Initializing OpenGL ES renderer...");
                return new OpenGLRenderer(config, decalBuilder, spellFxRenderer, vis);

            case RENDERER_VULKAN:
                mmInfo("Initializing Vulkan renderer...");
                return new VulkanRenderer(config, decalBuilder, spellFxRenderer, vis);

            default:
                assert false;
                // Fall through.

            case RENDERER_NULL:
                mmInfo("Initializing null renderer...");
                return new NullRenderer(config, decalBuilder, spellFxRenderer, vis);
        }
    }
}
