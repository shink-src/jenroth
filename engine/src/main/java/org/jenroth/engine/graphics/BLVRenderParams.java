package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec3f;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;

public class BLVRenderParams {
    public static BLVRenderParams pBLVRenderParams = new BLVRenderParams();

    // TODO(pskelton): move to party?
    public int uPartySectorID = 0;
    public int uPartyEyeSectorID = 0;

    public Recti viewportRect = new Recti();
    public int uNumFacesRenderedThisFrame = 0;

    //----- (004407D9) --------------------------------------------------------
    public void Reset() {
        uPartySectorID = pIndoor.GetSector(pParty.pos);
        uPartyEyeSectorID = pIndoor.GetSector(pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel)));

        assert uPartySectorID != 0 : "Party is outside of all sectors";

        viewportRect = pViewport;

        uNumFacesRenderedThisFrame = 0;
    }
}
