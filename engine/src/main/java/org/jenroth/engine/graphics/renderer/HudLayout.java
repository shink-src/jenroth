package org.jenroth.engine.graphics.renderer;

public record HudLayout(boolean widescreen, boolean floating, int rightShiftX, int bottomShiftX, int panelRightX) {
    public static final HudLayout CLASSIC = new HudLayout(false, false, 0, 0, 468);
}
