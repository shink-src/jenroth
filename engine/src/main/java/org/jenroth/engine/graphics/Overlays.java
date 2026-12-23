package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Pid;

import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.tables.OverlayTable.pOverlayTable;

// TODO(pskelton): Overlays in MM7/ MM8 are blank so most of this isnt used. MM6 does have overlays - investigate if needed
public final class Overlays {
    public static ActiveOverlayList pActiveOverlayList = new ActiveOverlayList();

    private Overlays() {}

    public static final class ActiveOverlay {
        public short indexToOverlayTable = 0;
        public short spriteFrameTime = 0;
        public short animLength = 0;
        public short screenSpaceX = 0;
        public short screenSpaceY = 0;
        public Pid pid = new Pid();
        public short projSize = 0;
        public int fpDamageMod = 0;

        //----- (004584B8) --------------------------------------------------------
        public ActiveOverlay() {
            reset();
        }

        //----- (0045855F) --------------------------------------------------------
        public void reset() {
            indexToOverlayTable = 0;
            spriteFrameTime = 0;
            animLength = 0;
            screenSpaceX = 0;
            screenSpaceY = 0;
            pid = new Pid();
            projSize = 0;
            fpDamageMod = 65536;
        }
    }

    public static final class ActiveOverlayList {
        public final ActiveOverlay[] pOverlays = new ActiveOverlay[50];

        public ActiveOverlayList() {
            for (int i = 0; i < pOverlays.length; i++)
                pOverlays[i] = new ActiveOverlay();
        }

        // inlined
        //----- (mm6c::0045BD50) --------------------------------------------------
        public void reset() {
            for (ActiveOverlay overlay : pOverlays)
                overlay.reset();
        }

        //----- (004418B6) --------------------------------------------------------
        public boolean fn4418b6(int uOverlayID, Pid pid, Duration animLength, int fpDamageMod, short projSize) {
            for (ActiveOverlay overlay : pOverlays) {
                if (overlay.animLength <= 0) {
                    overlay.screenSpaceY = 0;
                    overlay.screenSpaceX = 0;
                    overlay.pid = pid;
                    int indexer = 0;
                    for (; indexer < pOverlayTable.overlays.size(); ++indexer)
                        if (uOverlayID == pOverlayTable.overlays.get(indexer).uOverlayID)
                            break;
                    overlay.indexToOverlayTable = (short) indexer;
                    overlay.spriteFrameTime = 0;
                    Duration v11 = animLength.isNonZero()
                            ? animLength
                            : pSpriteFrameTable.pSpriteSFrames.get(
                                    pOverlayTable.overlays.get(indexer).uSpriteFramesetID).animationLength;
                    overlay.animLength = (short) v11.ticks();
                    overlay.fpDamageMod = fpDamageMod;
                    overlay.projSize = projSize;
                    return true;
                }
            }
            return false;
        }
    }
}
