package org.jenroth.library.platform.nullplatform;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.library.geometry.Marginsi;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

public final class NullPlatformOptions {
    public Vec2i defaultWindowPosition = new Vec2i(0, 0);
    public Sizei defaultWindowSize = new Sizei(100, 100);
    public Marginsi defaultFrameMargins = new Marginsi(5, 5, 5, 5);
    public List<Recti> displayGeometries = new ArrayList<>(List.of(new Recti(0, 0, 1920, 1080)));

    NullPlatformOptions copy() {
        NullPlatformOptions result = new NullPlatformOptions();
        result.defaultWindowPosition = defaultWindowPosition;
        result.defaultWindowSize = defaultWindowSize;
        result.defaultFrameMargins = defaultFrameMargins;
        result.displayGeometries = new ArrayList<>(displayGeometries);
        return result;
    }
}
