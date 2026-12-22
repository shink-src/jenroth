package org.jenroth.engine.graphics.renderer;

import static org.jenroth.engine.graphics.Camera3D.pCamera3D;

import org.jenroth.library.geometry.Vec3f;

/**
 * The fields of {@code Camera3D} that the renderer reads.
 */
record RendererCamera(Vec3f vCameraPos, int _viewPitch, int _viewYaw, float _pitchRotationCosine,
        float _pitchRotationSine, float _yawRotationCosine, float _yawRotationSine, float aspect, float fov_y_deg,
        float ViewPlaneDistPixels, float nearClip, float farClip) {
    static RendererCamera current() {
        return new RendererCamera(pCamera3D.vCameraPos, pCamera3D._viewPitch, pCamera3D._viewYaw,
                pCamera3D._pitchRotationCosine, pCamera3D._pitchRotationSine, pCamera3D._yawRotationCosine,
                pCamera3D._yawRotationSine, pCamera3D.aspect, pCamera3D.fov_y_deg, pCamera3D.ViewPlaneDistPixels,
                pCamera3D.GetNearClip(), pCamera3D.GetFarClip());
    }
}
