package org.jenroth.engine.graphics;

import org.jenroth.engine.LevelType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.Palette;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;

public final class Viewport {
    /** The area of the screen that the game world is drawn into. */
    public static Recti pViewport = new Recti(0, 0, 0, 0);

    public static ViewingParams viewparams = new ViewingParams();

    private Viewport() {}

    public static final class ViewingParams {
        public int uMinimapZoom = 0;
        public int uMapBookMapZoom = 0;
        public int sViewCenterX = 0;
        public int sViewCenterY = 0;
        public short indoor_center_x = 0;
        public short indoor_center_y = 0;
        public GraphicsImage location_minimap;
        public int draw_sw_outlines = 0;
        public int draw_d3d_outlines = 0;
        public Palette pPalette = new Palette();

        //----- (00443219) --------------------------------------------------------
        public void mapViewUp() {
            sViewCenterY += 512;
            clampMapViewPosition();
        }

        //----- (00443225) --------------------------------------------------------
        public void mapViewLeft() {
            sViewCenterX -= 512;
            clampMapViewPosition();
        }

        //----- (00443231) --------------------------------------------------------
        public void mapViewDown() {
            sViewCenterY -= 512;
            clampMapViewPosition();
        }

        //----- (0044323D) --------------------------------------------------------
        public void mapViewRight() {
            sViewCenterX += 512;
            clampMapViewPosition();
        }

        //----- (00443249) --------------------------------------------------------
        public void centerOnPartyZoomOut() {
            uMapBookMapZoom /= 2;
            if (uMapBookMapZoom < 384)
                uMapBookMapZoom = 384;

            sViewCenterX = (int) pParty.pos.x();
            sViewCenterY = (int) pParty.pos.y();
            clampMapViewPosition();
        }

        //----- (00443291) --------------------------------------------------------
        public void centerOnPartyZoomIn() {
            int MaxZoom;

            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                MaxZoom = 1536;
            } else {
                assert uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR;
                MaxZoom = 3072;
            }

            uMapBookMapZoom *= 2;
            if (uMapBookMapZoom > MaxZoom)
                uMapBookMapZoom = MaxZoom;

            sViewCenterX = (int) pParty.pos.x();
            sViewCenterY = (int) pParty.pos.y();
            clampMapViewPosition();
        }

        //----- (004432E7) --------------------------------------------------------
        public void clampMapViewPosition() {
            Sizei x = getMapViewMinMaxX();
            Sizei y = getMapViewMinMaxY();
            sViewCenterX = Math.clamp(sViewCenterX, x.w(), x.h());
            sViewCenterY = Math.clamp(sViewCenterY, y.w(), y.h());
        }

        public Sizei getMapViewMinMaxOffset() {
            int mapScale = 88 >> (uMapBookMapZoom / 384);
            int minOffset = (mapScale - 44) * 512;
            int maxOffset = (44 - mapScale) * 512;
            return new Sizei(minOffset, maxOffset);
        }

        public Sizei getMapViewMinMaxX() {
            Sizei offset = getMapViewMinMaxOffset();
            return new Sizei(indoor_center_x + offset.w(), indoor_center_x + offset.h());
        }

        public Sizei getMapViewMinMaxY() {
            Sizei offset = getMapViewMinMaxOffset();
            return new Sizei(indoor_center_y + offset.w(), indoor_center_y + offset.h());
        }

        //----- (00443343) --------------------------------------------------------
        public void initGrayPalette() {
            pPalette = Palette.grayscale();
        }

        /** Sets the indoor center and the minimap zoom based on the level type. */
        //----- (00443365) --------------------------------------------------------
        public void fn443365() {
            initGrayPalette();
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                int minimum_x = 0x40000000;
                int minimum_y = 0x40000000;

                int maximum_x = -0x40000000;
                int maximum_y = -0x40000000;
                for (int i = 0; i < pIndoor.mapOutlines.size(); ++i) {
                    // Vanilla mixes up x and y here.
                    Vec3f v3 = pIndoor.vertices.get(pIndoor.mapOutlines.get(i).uVertex1ID);

                    if (v3.x() < minimum_x) minimum_x = (int) v3.x();
                    if (v3.x() > maximum_x) maximum_x = (int) v3.x();
                    if (v3.y() < minimum_y) minimum_y = (int) v3.x();
                    if (v3.y() > maximum_y) maximum_y = (int) v3.x();

                    Vec3f v6 = pIndoor.vertices.get(pIndoor.mapOutlines.get(i).uVertex2ID);

                    if (v6.x() < minimum_x) minimum_x = (int) v3.x();
                    if (v6.x() > maximum_x) maximum_x = (int) v3.x();

                    if (v6.y() < minimum_y) minimum_y = (int) v3.y();
                    if (v6.y() > maximum_y) maximum_y = (int) v3.y();
                }

                uMinimapZoom = engine.config.settings.MinimapZoomIndoor.value();
                indoor_center_x = (short) ((minimum_x + maximum_x) / 2);
                indoor_center_y = (short) ((minimum_y + maximum_y) / 2);
            } else {
                indoor_center_x = 0;
                indoor_center_y = 0;
                uMinimapZoom = engine.config.settings.MinimapZoomOutdoor.value();
            }
            uMapBookMapZoom = 384;
        }
    }
}
