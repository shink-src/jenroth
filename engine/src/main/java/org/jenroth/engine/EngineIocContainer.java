package org.jenroth.engine;

import org.jenroth.engine.graphics.BloodsplatContainer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.io.Mouse;

/**
 * The engine's shared instances, each created on first use.
 */
public final class EngineIocContainer {
    private static DecalBuilder decal_builder = null;
    private static SpellFxRenderer spell_fx_renderer = null;
    private static Mouse mouse = null;
    private static ParticleEngine particle_engine = null;
    private static Vis vis = null;

    private EngineIocContainer() {}

    public static DecalBuilder ResolveDecalBuilder() {
        if (decal_builder == null)
            decal_builder = new DecalBuilder();
        return decal_builder;
    }

    public static BloodsplatContainer ResolveBloodsplatContainer() {
        return ResolveDecalBuilder().bloodsplat_container;
    }

    public static SpellFxRenderer ResolveSpellFxRenderer() {
        if (spell_fx_renderer == null)
            spell_fx_renderer = new SpellFxRenderer(ResolveParticleEngine());
        return spell_fx_renderer;
    }

    public static Mouse ResolveMouse() {
        if (mouse == null)
            mouse = new Mouse();
        return mouse;
    }

    public static ParticleEngine ResolveParticleEngine() {
        if (particle_engine == null)
            particle_engine = new ParticleEngine();
        return particle_engine;
    }

    public static Vis ResolveVis() {
        if (vis == null)
            vis = new Vis();
        return vis;
    }
}
