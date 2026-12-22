package org.jenroth.engine.graphics.renderer;

import org.jenroth.library.geometry.Vec3f;

public class SkyBillboardStruct {
    public float field_0_party_dir_x = 0; // cam view transform
    public float field_4_party_dir_y = 0;
    public float field_8_party_dir_z = 0;
    public float CamVecLeft_Y = 0;
    public float CamVecLeft_X = 0;
    public float CamVecLeft_Z = 0;
    public float CamVecFront_Y = 0;
    public float CamVecFront_X = 0;
    public float CamVecFront_Z = 0;
    public float CamLeftDot = 0;
    public float CamFrontDot = 0;

    public void CalcSkyFrustumVec(int x1, int y1, int z1, int x2, int y2, int z2) {
        CalcSkyFrustumVec(RendererCamera.current(), x1, y1, z1, x2, y2, z2);
    }

    void CalcSkyFrustumVec(RendererCamera camera, int x1, int y1, int z1, int x2, int y2, int z2) {
        // 6 0 0 0 6 0

        // TODO(pskelton): clean up and move out of here

        float cosz = camera._yawRotationCosine();
        float cosx = camera._pitchRotationCosine();
        float sinz = camera._yawRotationSine();
        float sinx = camera._pitchRotationSine();
        Vec3f cameraPos = camera.vCameraPos();

        // positions all minus ?
        float v11 = cosz * -cameraPos.x() + sinz * -cameraPos.y();
        float v24 = cosz * -cameraPos.y() - sinz * -cameraPos.x();

        // cam position transform
        if (camera._viewPitch() != 0) {
            field_0_party_dir_x = (v11 * cosx) + (-cameraPos.z() * sinx);
            field_4_party_dir_y = v24;
            field_8_party_dir_z = (-cameraPos.z() * cosx) /*-*/ + (v11 * sinx);
        } else {
            field_0_party_dir_x = v11;
            field_4_party_dir_y = v24;
            field_8_party_dir_z = -cameraPos.z();
        }

        // set 1 position transfrom (6 0 0) looks like cam left vector
        if (camera._viewPitch() != 0) {
            float v17 = (x1 * cosz) + (y1 * sinz);

            CamVecLeft_Y = (v17 * cosx) + (z1 * sinx);  // dz
            CamVecLeft_X = (y1 * cosz) - (x1 * sinz);  // dx
            CamVecLeft_Z = (z1 * cosx) /*-*/ + (v17 * sinx);  // dy
        } else {
            CamVecLeft_Y = (x1 * cosz) + (y1 * sinz);  // dz
            CamVecLeft_X = (y1 * cosz) - (x1 * sinz);  // dx
            CamVecLeft_Z = z1;  // dy
        }

        // set 2 position transfrom (0 1 0) looks like cam front vector
        if (camera._viewPitch() != 0) {
            float v19 = (x2 * cosz) + (y2 * sinz);

            CamVecFront_Y = (v19 * cosx) + (z2 * sinx);  // dz
            CamVecFront_X = (y2 * cosz) - (x2 * sinz);  // dx
            CamVecFront_Z = (z2 * cosx) /*-*/ + (v19 * sinx);  // dy
        } else {
            CamVecFront_Y = (x2 * cosz) + (y2 * sinz);  // dz
            CamVecFront_X = (y2 * cosz) - (x2 * sinz);  // dx
            CamVecFront_Z = z2;  // dy
        }

        CamLeftDot =
                (CamVecLeft_X * field_0_party_dir_x) +
                (CamVecLeft_Y * field_4_party_dir_y) +
                (CamVecLeft_Z * field_8_party_dir_z);
        CamFrontDot =
                (CamVecFront_X * field_0_party_dir_x) +
                (CamVecFront_Y * field_4_party_dir_y) +
                (CamVecFront_Z * field_8_party_dir_z);
    }
}
