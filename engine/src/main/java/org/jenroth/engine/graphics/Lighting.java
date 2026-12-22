package org.jenroth.engine.graphics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.engine.LevelType;
import org.jenroth.engine.graphics.LightsStack.LightsStack_MobileLight_;
import org.jenroth.engine.graphics.LightsStack.LightsStack_StationaryLight_;
import org.jenroth.engine.graphics.LightsStack.MobileLight;
import org.jenroth.engine.graphics.LightsStack.StationaryLight;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;

public final class Lighting {
    private static final int SHADING_DISTANCE = 2048;

    public static LightsStack_StationaryLight_ pStationaryLightsStack = new LightsStack_StationaryLight_();
    public static LightsStack_MobileLight_ pMobileLightsStack = new LightsStack_MobileLight_();

    private Lighting() {}

    // TODO(pskelton): this needs reworking if we want lights to be outlined
    //----- (0045D698) --------------------------------------------------------
    public static void DrawLightsDebugOutlines(int bit_one_for_list1__bit_two_for_list2) {}

    /**
     * @param max_dimm                      Maximum dimming level allowed (0-31). 31 * 8 ~ 255.
     * @param min_dimm                      Minimum dimming level allowed (0-31).
     * @param distance                      Depth distance to billboard.
     * @param bNoLight                      No light dimming.
     * @param pBillboard                    Billboard to test against, or null.
     * @return                              Tint color.
     */
    public static Color GetActorTintColor(int max_dimm, int min_dimm, float distance, int bNoLight,
            RenderBillboard pBillboard) {
        int dimminglevel = 0;

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            return new Color(8 * (31 - max_dimm), 8 * (31 - max_dimm), 8 * (31 - max_dimm));

        if (pParty.armageddon_timer.isNonZero())
            return colorTable.Red;

        boolean isNight = pWeather.bNight;
        if (engine.IsUnderwater())
            isNight = false;

        if (isNight) {
            dimminglevel = 216;
            if (pBillboard != null)
                dimminglevel = 8 * _43F55F_get_billboard_light_level(pBillboard, dimminglevel >> 3);
            dimminglevel = Math.clamp(dimminglevel, 0, 216);
            return new Color(255 - dimminglevel, 255 - dimminglevel, 255 - dimminglevel);
        }

        // daytime
        if (Math.abs(distance) < 1.0e-6f)
            return colorTable.White;

        // dim in measured in 8-steps
        int rangewidth = 8 * (max_dimm - min_dimm);
        rangewidth = Math.clamp(rangewidth, 0, 216);

        float fog_density_mult = 216.0f;
        if (bNoLight != 0)
            fog_density_mult += distance / SHADING_DISTANCE * 32.0f;

        dimminglevel = (int) (rangewidth + (float) Math.floor(pOutdoor.fFogDensity * fog_density_mult + 0.5f));

        if (pBillboard != null)
            dimminglevel = 8 * _43F55F_get_billboard_light_level(pBillboard, dimminglevel >> 3);
        dimminglevel = Math.clamp(dimminglevel, rangewidth, 216);
        if (dimminglevel > 8 * pOutdoor.max_terrain_dimming_level)
            dimminglevel = 8 * pOutdoor.max_terrain_dimming_level;

        if (!engine.IsUnderwater()) {
            return new Color(255 - dimminglevel, 255 - dimminglevel, 255 - dimminglevel);
        } else {
            Color sea = colorTable.Topaz;
            float col = (255 - dimminglevel) * 0.0039215689f;
            int red = (int) Math.floor(col * sea.r() + 0.5f);
            int grn = (int) Math.floor(col * sea.g() + 0.5f);
            int blue = (int) Math.floor(col * sea.b() + 0.5f);
            return new Color(red, grn, blue);
        }
    }

    /**
     * @offset 0x0043F5C8.
     *
     * @param uBaseLightLevel               Starting dimming level at point (0-31).
     * @param uSectorID                     Sector ID if indoors or 0.
     * @return                              Dimming level (0-31) with lights effect added.
     */
    public static int GetLightLevelAtPoint(int uBaseLightLevel, int uSectorID, float x, float y, float z) {
        int lightlevel = uBaseLightLevel;

        // mobile lights
        for (int i = 0; i < pMobileLightsStack.uNumLightsActive; ++i) {
            MobileLight p = pMobileLightsStack.pLights[i];
            lightlevel += lightContribution(p.vPosition, p.uRadius, x, y, z);
        }

        // sector lights
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            BLVSector pSector = pIndoor.sectors.get(uSectorID);

            for (int i = 0; i < pSector.lightIds.limit(); i++) {
                BLVLight this_light = pIndoor.lights.get(pSector.lightIds.get(i));

                if ((~this_light.uAtributes & 8) != 0)
                    lightlevel += lightContribution(this_light.vPosition, this_light.uRadius, x, y, z);
            }
        }

        // stationary lights
        for (int i = 0; i < pStationaryLightsStack.uNumLightsActive; ++i) {
            StationaryLight p = pStationaryLightsStack.pLights[i];
            lightlevel += lightContribution(p.vPosition, p.uRadius, x, y, z);
        }

        lightlevel = Math.clamp(lightlevel, 0, 31);
        return lightlevel;
    }

    /**
     * @return                              Change in the dimming level that a light causes at a point, zero or less.
     */
    private static int lightContribution(Vec3f lightPos, float light_radius, float x, float y, float z) {
        float distX = Math.abs(lightPos.x() - x);
        if (distX <= light_radius) {
            float distY = Math.abs(lightPos.y() - y);
            if (distY <= light_radius) {
                float distZ = Math.abs(lightPos.z() - z);
                if (distZ <= light_radius) {
                    int approx_distance = new Vec3i((int) distX, (int) distY, (int) distZ).length();
                    if (approx_distance < light_radius)
                        return (int) (30 * approx_distance / light_radius) - 30;
                }
            }
        }
        return 0;
    }

    /**
     * @offset 0x0043F55F.
     *
     * @param a1                            Billboard to check.
     * @param uBaseLightLevel               Base light dimming value (0-31), or -1 to use the billboard's one.
     * @return                              Billboard dimming value (0-31) with lights applied.
     */
    public static int _43F55F_get_billboard_light_level(RenderBillboard a1, int uBaseLightLevel) {
        int v3 = 0;

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            v3 = pIndoor.sectors.get(a1.uIndoorSectorID).minAmbientLightLevel;
        } else {
            if (uBaseLightLevel == -1) {
                v3 = a1.dimming_level;
            } else {
                v3 = uBaseLightLevel;
            }
        }

        return GetLightLevelAtPoint(v3, a1.uIndoorSectorID, a1.worldPos.x(), a1.worldPos.y(), a1.worldPos.z());
    }
}
