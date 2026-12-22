package org.jenroth.engine.graphics;

import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec3f;

import static org.jenroth.library.logger.Logger.MM_WARNING;

/** Lights collected for the current frame. */
public final class LightsStack {
    public static final int MAX_LIGHTS = 400;

    private LightsStack() {}

    public static final class StationaryLight {
        public Vec3f vPosition = new Vec3f(0, 0, 0);
        public short uRadius = 0;
        public Color uLightColor = new Color();
        public byte uLightType = 0;
        public int uSectorID = 0;
    }

    public static final class MobileLight {
        public Vec3f vPosition = new Vec3f(0, 0, 0);
        public short uRadius = 0;
        public Color uLightColor = new Color();
        public byte uLightType = 0;
        public short field_C = 0;
        public int uSectorID = 0;
        public short field_10 = 0;
    }

    public static final class LightsStack_StationaryLight_ {
        public final StationaryLight[] pLights = new StationaryLight[MAX_LIGHTS];
        public int uNumLightsActive = 0;

        //----- (004AD385) --------------------------------------------------------
        public LightsStack_StationaryLight_() {
            for (int i = 0; i < pLights.length; i++)
                pLights[i] = new StationaryLight();
        }

        //----- (004AD39D) --------------------------------------------------------
        public int GetNumLights() {
            return uNumLightsActive;
        }

        //----- (004AD3C8) --------------------------------------------------------
        public boolean AddLight(Vec3f pos, int sectorId, short radius, Color color, byte uLightType) {
            if (uNumLightsActive >= MAX_LIGHTS) {
                MM_WARNING("Too many stationary lights!");
                return false;
            }

            StationaryLight pLight = pLights[uNumLightsActive++];
            pLight.vPosition = pos;
            pLight.uSectorID = sectorId;
            pLight.uRadius = radius;
            pLight.uLightColor = color;
            pLight.uLightType = uLightType;
            return true;
        }
    }

    public static final class LightsStack_MobileLight_ {
        public final MobileLight[] pLights = new MobileLight[MAX_LIGHTS];
        public int uNumLightsActive = 0;

        //----- (00467D45) --------------------------------------------------------
        public LightsStack_MobileLight_() {
            for (int i = 0; i < pLights.length; i++)
                pLights[i] = new MobileLight();
        }

        //----- (00467D88) --------------------------------------------------------
        public boolean AddLight(Vec3f pos, int uSectorID, int uRadius, Color color, byte uLightType) {
            if (uNumLightsActive >= MAX_LIGHTS) {
                MM_WARNING("Too many mobile lights!");
                return false;
            }

            MobileLight pLight = pLights[uNumLightsActive++];
            pLight.vPosition = pos;
            pLight.uRadius = (short) uRadius;
            pLight.field_C = (short) ((((uRadius < 0 ? 1 : 0) - 1) & 0x3E) - 31);
            pLight.uSectorID = uSectorID;
            pLight.field_10 = (short) (uRadius * uRadius >> 5);
            pLight.uLightColor = color;
            pLight.uLightType = uLightType;
            return true;
        }
    }
}
