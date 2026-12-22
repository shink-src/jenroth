package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.Party;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.RecordingRenderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.library.color.ColorTable.colorTable;

public class UIGameTest {
    private final List<Recti> clips = new ArrayList<>();
    private Renderer savedRender;
    private Party savedParty;
    private GraphicsImage[] savedBars;

    @BeforeEach
    void setUp() {
        savedRender = Renderer.render;
        savedParty = Party.pParty;
        savedBars = new GraphicsImage[] {
                UIGame.game_ui_bar_green, UIGame.game_ui_bar_yellow, UIGame.game_ui_bar_red, UIGame.game_ui_bar_blue};
        Renderer.render = new RecordingRenderer() {
            @Override
            public void SetUIClipRect(Recti rect) {
                clips.add(rect);
            }

            @Override
            public void ResetUIClipRect() {}
        };
    }

    @AfterEach
    void tearDown() {
        Renderer.render = savedRender;
        Party.pParty = savedParty;
        UIGame.game_ui_bar_green = savedBars[0];
        UIGame.game_ui_bar_yellow = savedBars[1];
        UIGame.game_ui_bar_red = savedBars[2];
        UIGame.game_ui_bar_blue = savedBars[3];
    }

    private static OeCharacter character(int health, int maxHealth, int mana, int maxMana) {
        OeCharacter result = new OeCharacter() {
            @Override
            public int GetMaxHealth() {
                return maxHealth;
            }

            @Override
            public int GetMaxMana() {
                return maxMana;
            }
        };
        result.health = health;
        result.mana = mana;
        return result;
    }

    private static GraphicsImage bar(int width) {
        return GraphicsImage.Create(RgbaImage.solid(colorTable.White, width, 20));
    }

    @Test
    void lifeAndManaBarsAreClippedToTheFillRatio() {
        // The bar widths tell the green, yellow, red and blue textures apart.
        UIGame.game_ui_bar_green = bar(3);
        UIGame.game_ui_bar_yellow = bar(4);
        UIGame.game_ui_bar_red = bar(5);
        UIGame.game_ui_bar_blue = bar(6);
        Party.pParty = new Party();
        Party.pParty.pCharacters[0] = character(50, 100, 0, 100);
        Party.pParty.pCharacters[1] = character(200, 100, 100, 50);
        Party.pParty.pCharacters[2] = character(10, 100, 30, 60);
        Party.pParty.pCharacters[3] = character(0, 100, 0, 100);

        UIGame.GameUI_DrawLifeManaBars();

        assertEquals(List.of(
                new Recti(23, 412, 4, 10),
                new Recti(138, 402, 3, 20),
                new Recti(217, 402, 6, 20),
                new Recti(253, 420, 5, 2),
                new Recti(332, 412, 6, 10)), clips);
    }

    @Test
    void largeFoodAndGoldAreShownInMillions() {
        assertEquals("999999", UIGame.toCompactString(999999));
        assertEquals("1M", UIGame.toCompactString(1000000));
        assertEquals("12.35M", UIGame.toCompactString(12345678));
    }

    @Test
    void statColorShowsHowFarTheValueIsFromItsBase() {
        assertEquals(colorTable.White, UIGame.UI_GetHealthManaAndOtherQualitiesStringColor(100, 100));
        assertEquals(new Color(0, 255, 0), UIGame.UI_GetHealthManaAndOtherQualitiesStringColor(101, 100));
        assertEquals(new Color(255, 255, 100), UIGame.UI_GetHealthManaAndOtherQualitiesStringColor(25, 100));
        assertEquals(new Color(255, 0, 0), UIGame.UI_GetHealthManaAndOtherQualitiesStringColor(24, 100));
    }

    @Test
    void minimapArrowFollowsTheYawSector() {
        int[] yaws = {0, 127, 128, 384, 385, 640, 896, 1152, 1408, 1664, 1920, 1921, 2048 + 512};
        int[] expected = {7, 7, 0, 0, 1, 2, 2, 4, 4, 6, 6, 7, 1};
        for (int i = 0; i < yaws.length; i++)
            assertEquals(expected[i], UIGame.minimapArrowIndex(yaws[i]), "yaw " + yaws[i]);
    }

    @Test
    void minimapCompassScrollsWithTheYaw() {
        assertEquals(285, UIGame.minimapCompassX(4));
        assertEquals(286, UIGame.minimapCompassX(5));
        assertEquals(345, UIGame.minimapCompassX(512));
    }

    @Test
    void minimapMouseCoordinatesAreRelativeToTheParty() {
        Vec3f party = new Vec3f(100, 200, 0);

        assertEquals(new Vec2i(100, 200), UIGame.minimapToWorld(new Vec2i(557, 74), 512, party));
        assertEquals(new Vec2i(1380, 1480), UIGame.minimapToWorld(new Vec2i(567, 64), 512, party));
    }

    @Test
    void minimapImageIsCenteredOnThePartyAndScaledByZoom() {
        RgbaImage map = RgbaImage.uninitialized(256, 256);
        for (int y = 0; y < 256; y++)
            for (int x = 0; x < 256; x++)
                map.set(x, y, new Color(x, y, 0));
        Sizei size = new Sizei(137, 117);

        RgbaImage centered = UIGame.minimapOutdoorImage(map, new Vec3f(0, 0, 0), size, 256);
        assertEquals(new Color(59, 69, 0), centered.get(0, 0));
        assertEquals(new Color(195, 185, 0), centered.get(136, 116));

        // Ten map pixels to the east and to the north.
        RgbaImage moved = UIGame.minimapOutdoorImage(map, new Vec3f(2560, 2560, 0), size, 256);
        assertEquals(new Color(69, 59, 0), moved.get(0, 0));

        RgbaImage zoomed = UIGame.minimapOutdoorImage(map, new Vec3f(0, 0, 0), size, 512);
        assertEquals(new Color(93, 98, 0), zoomed.get(0, 0));
        assertEquals(new Color(94, 99, 0), zoomed.get(1, 1));
    }
}
