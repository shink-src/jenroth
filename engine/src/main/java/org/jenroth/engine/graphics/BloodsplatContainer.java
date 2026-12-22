package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.DecalFlag.DecalFlagsNone;

import org.jenroth.core.time.Duration;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

// store for all the bloodsplats to be applied
public class BloodsplatContainer {
    public final Bloodsplat[] pBloodsplats_to_apply = new Bloodsplat[64];
    public int uNumBloodsplats = 0; // this loops round so old bloodsplats are replaced

    public BloodsplatContainer() {
        for (int i = 0; i < pBloodsplats_to_apply.length; i++)
            pBloodsplats_to_apply[i] = new Bloodsplat();
    }

    //----- (0043B6EF) --------------------------------------------------------
    public void AddBloodsplat(Vec3f pos, float radius, Color color) {
        // this adds to store of bloodsplats to apply
        Bloodsplat splat = pBloodsplats_to_apply[uNumBloodsplats];
        splat.pos = pos;
        splat.radius = radius;
        splat.color = color;
        splat.blood_flags = Flags.of(DecalFlagsNone);
        splat.fade_timer = new Duration();

        uNumBloodsplats = (uNumBloodsplats + 1) % 64;
    }
}
