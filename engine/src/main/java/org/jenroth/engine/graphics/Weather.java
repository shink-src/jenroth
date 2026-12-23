package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.library.color.ColorTable.colorTable;

/** Falling snow. */
public final class Weather {
    public static Weather pWeather = new Weather();

    public final Vec2i[] Screen_Coord = new Vec2i[1000];
    public boolean bNight = false;
    public boolean bRenderSnow = false;

    public Weather() {
        for (int i = 0; i < Screen_Coord.length; i++)
            Screen_Coord[i] = new Vec2i(0, 0);
    }

    public void drawSnow() {
        for (int i = 0; i < Screen_Coord.length; ++i) {
            int size = 1;
            int base = 3;
            if (i >= 950) {
                size = 4;
                base = 10;
            } else if (i >= 700) {
                size = 2;
                base = 5;
            }

            int x = Screen_Coord[i].x() + vrng.random(base) - base / 2;
            int y = Screen_Coord[i].y() + vrng.random(size) + size;
            if (x < pViewport.x()) {
                x = pViewport.x() + vrng.random(base);
            } else if (x >= (pViewport.x() + pViewport.w() - 1 - size)) {
                x = pViewport.x() + pViewport.w() - 1 - vrng.random(base);
            }
            if (y >= (pViewport.y() + pViewport.h() - 1 - size)) {
                y = pViewport.y();
                x = pViewport.x() + vrng.random(pViewport.w() - 1 - size);
            }
            Screen_Coord[i] = new Vec2i(x, y);

            render.fillRect(new Recti(x, y, size, size), colorTable.White);
        }
    }

    public void initialize() {
        int width = pViewport.w() - 1;
        int height = pViewport.h() - 1;
        for (int i = 0; i < Screen_Coord.length; i++) {
            int x = pViewport.x() + vrng.random(width);
            int y = pViewport.y() + vrng.random(height);
            Screen_Coord[i] = new Vec2i(x, y);
        }
    }

    public void draw() {
        if (bRenderSnow && engine.config.graphics.Snow.value())
            drawSnow();
    }

    public boolean onPlayerTurn(int dangle) {
        if (!bRenderSnow)
            return false;

        int screen_width = pViewport.w() - 1;

        for (int i = 0; i < Screen_Coord.length; i++) {
            int x = Screen_Coord[i].x() + dangle;
            if (x < pViewport.x() + pViewport.w() - 1) {
                if (x < pViewport.x())
                    x += screen_width;
            } else {
                x -= screen_width;
            }
            Screen_Coord[i] = new Vec2i(x, Screen_Coord[i].y());
        }

        return true;
    }
}
