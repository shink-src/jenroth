package org.jenroth.engine.graphics.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;

class BaseRendererTest {
    @Test
    void mouseCoordinatesFollowTheLetterboxedFrame() {
        NullRenderer renderer = new NullRenderer(new GameConfig(), new DecalBuilder(),
                new SpellFxRenderer(new ParticleEngine()), new Vis());
        renderer.outputRender = new Sizei(640, 480);
        renderer.outputPresent = new Sizei(1280, 720);

        assertEquals(new Vec2i(160, 0), renderer.MapToPresent(new Vec2i(0, 0)));
        assertEquals(new Vec2i(1120, 720), renderer.MapToPresent(new Vec2i(640, 480)));
        assertEquals(new Vec2i(320, 240), renderer.MapToRender(new Vec2i(640, 360)));
        assertEquals(new Vec2i(-107, 0), renderer.MapToRender(new Vec2i(0, 0)));

        renderer.outputPresent = new Sizei(1280, 960);
        assertEquals(new Vec2i(0, 0), renderer.MapToPresent(new Vec2i(0, 0)));
        assertEquals(new Vec2i(1280, 960), renderer.MapToPresent(new Vec2i(640, 480)));

        renderer.outputPresent = new Sizei(1920, 1080);
        assertEquals(new Vec2i(240, 0), renderer.MapToPresent(new Vec2i(0, 0)));
        assertEquals(new Vec2i(1680, 1080), renderer.MapToPresent(new Vec2i(640, 480)));
        assertEquals(new Vec2i(320, 240), renderer.MapToRender(new Vec2i(960, 540)));
    }

    @Test
    void enchantmentGlowPulsesOverTheItemOnly() {
        RgbaImage item = RgbaImage.solid(new Color(), 2, 1);
        item.set(1, 0, new Color(10, 10, 10));
        RgbaImage mask = RgbaImage.solid(new Color(0, 0, 100), 64, 64);
        mask.set(12, 42, new Color(0, 0, 200)); // The pixel the glow takes its brightest color from.

        RgbaImage start = OpenGLRenderer.blendEnchantmentMask(item, mask, 0);
        assertEquals(new Color(), start.get(0, 0));
        assertEquals(new Color(0, 0, 100), start.get(1, 0));
        assertEquals(new Color(0, 0, 150), OpenGLRenderer.blendEnchantmentMask(item, mask, 50).get(1, 0));
        assertEquals(new Color(0, 0, 200), OpenGLRenderer.blendEnchantmentMask(item, mask, 128).get(1, 0));
    }

    @Test
    void framebufferScalesToFull4By3Resolution() {
        Sizei render = new Sizei(640, 480);

        assertEquals(new Recti(0, 0, 1280, 960), OpenGLRenderer.presentRect(new Sizei(1280, 960), render));
        assertEquals(new Sizei(1280, 960), OpenGLRenderer.framebufferSize(new Sizei(1280, 960), render));

        assertEquals(new Recti(240, 0, 1440, 1080), OpenGLRenderer.presentRect(new Sizei(1920, 1080), render));
        assertEquals(new Sizei(1440, 1080), OpenGLRenderer.framebufferSize(new Sizei(1920, 1080), render));

        assertEquals(new Recti(320, 0, 1920, 1440), OpenGLRenderer.presentRect(new Sizei(2560, 1440), render));
        assertEquals(new Sizei(1920, 1440), OpenGLRenderer.framebufferSize(new Sizei(2560, 1440), render));

        assertEquals(new Sizei(640, 480), OpenGLRenderer.framebufferSize(new Sizei(100, 100), render));

        assertEquals(new Recti(16, 254, 922, 690),
                OpenGLRenderer.scaleToFramebuffer(new Recti(8, 8, 461, 345), render, new Sizei(1280, 960)));
        assertEquals(new Recti(18, 286, 1037, 776),
                OpenGLRenderer.scaleToFramebuffer(new Recti(8, 8, 461, 345), render, new Sizei(1440, 1080)));
    }
}
