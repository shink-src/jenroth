package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsFade;
import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsNone;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.utility.Flags;

// decal is the created geometry to display
public class Decal {
    public int uNumVertices = 0;
    public final RenderVertexSoft[] pVertices = new RenderVertexSoft[64];
    public short DecalXPos = 0;
    public short DecalYPos = 0;
    public short DecalZPos = 0;
    public Color uColorMultiplier = new Color();
    public int DimmingLevel = 0;

    public Duration fadetime = new Duration();
    public Flags<DecalFlag> decal_flags = Flags.none();

    public Decal() {
        for (int i = 0; i < pVertices.length; i++)
            pVertices[i] = new RenderVertexSoft();
        Decal_base_ctor();
        decal_flags = Flags.of(DecalFlagsNone);
    }

    //----- (0040E4C2) --------------------------------------------------------
    public void Decal_base_ctor() {
        uNumVertices = -1;
        for (int i = 0; i < 64; ++i)
            pVertices[i].flt_2C = 0.0f;
    }

    //----- (0043B570) --------------------------------------------------------
    public float Fade_by_time() {
        // splats dont fade
        if (!decal_flags.has(DecalFlagsFade))
            return 1.0f;
        if (!engine.config.graphics.BloodSplatsFade.value())
            return 1.0f;

        // splats fade
        Duration delta = fadetime.minus(gameTimer.time());
        float result = (delta.realtimeSecondsFloat() + 30.0f) / 30.0f;
        if (result < 0.0f)
            result = 0.0f;
        return result;
    }
}
