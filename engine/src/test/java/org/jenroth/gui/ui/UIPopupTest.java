package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.Party;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.RecordingRenderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.color.ColorTable.colorTable;

public class UIPopupTest {
    private record Quad(GraphicsImage texture, Vec2i position) {}

    private final List<Quad> drawn = new ArrayList<>();
    private final List<Recti> clips = new ArrayList<>();
    private Renderer savedRender;
    private Party savedParty;
    private GraphicsImage[] savedImages;

    @BeforeEach
    void setUp() {
        savedRender = Renderer.render;
        savedParty = Party.pParty;
        savedImages = new GraphicsImage[] {
                UIPopup.parchment,
                UIPopup.messagebox_corner_x, UIPopup.messagebox_corner_y,
                UIPopup.messagebox_corner_z, UIPopup.messagebox_corner_w,
                UIPopup.messagebox_border_top, UIPopup.messagebox_border_bottom,
                UIPopup.messagebox_border_left, UIPopup.messagebox_border_right};
        Renderer.render = new RecordingRenderer() {
            @Override
            public void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
                drawn.add(new Quad(texture, new Vec2i(dstRect.x(), dstRect.y())));
            }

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
        UIPopup.parchment = savedImages[0];
        UIPopup.messagebox_corner_x = savedImages[1];
        UIPopup.messagebox_corner_y = savedImages[2];
        UIPopup.messagebox_corner_z = savedImages[3];
        UIPopup.messagebox_corner_w = savedImages[4];
        UIPopup.messagebox_border_top = savedImages[5];
        UIPopup.messagebox_border_bottom = savedImages[6];
        UIPopup.messagebox_border_left = savedImages[7];
        UIPopup.messagebox_border_right = savedImages[8];
    }

    private static GraphicsImage image(int width, int height) {
        return GraphicsImage.Create(RgbaImage.solid(colorTable.White, width, height));
    }

    private List<Vec2i> positionsOf(GraphicsImage texture) {
        return drawn.stream().filter(quad -> quad.texture() == texture).map(Quad::position).toList();
    }

    @Test
    void popupWindowTilesParchmentAndFramesIt() {
        UIPopup.parchment = image(100, 50);
        UIPopup.messagebox_corner_x = image(10, 10);
        UIPopup.messagebox_corner_y = image(10, 10);
        UIPopup.messagebox_corner_z = image(10, 10);
        UIPopup.messagebox_corner_w = image(10, 10);
        UIPopup.messagebox_border_top = image(60, 5);
        UIPopup.messagebox_border_bottom = image(60, 5);
        UIPopup.messagebox_border_left = image(5, 30);
        UIPopup.messagebox_border_right = image(5, 30);

        UIPopup.DrawPopupWindow(10, 20, 150, 60);

        assertEquals(List.of(
                new Vec2i(10, 20), new Vec2i(110, 20), new Vec2i(210, 20),
                new Vec2i(10, 70), new Vec2i(110, 70), new Vec2i(210, 70)), positionsOf(UIPopup.parchment));
        assertEquals(List.of(new Vec2i(150, 70)), positionsOf(UIPopup.messagebox_corner_w));
        assertEquals(List.of(new Vec2i(20, 20), new Vec2i(80, 20), new Vec2i(140, 20)),
                positionsOf(UIPopup.messagebox_border_top));
        assertEquals(List.of(new Vec2i(154, 30), new Vec2i(154, 60)), positionsOf(UIPopup.messagebox_border_right));
        assertEquals(List.of(new Recti(10, 20, 150, 60), new Recti(20, 20, 130, 60), new Recti(10, 30, 150, 40)),
                clips);
    }

    @Test
    void portraitClickUsesTheHeldItemOnThatCharacter() {
        List<Integer> targets = new ArrayList<>();
        Party.pParty = new Party();
        Party.pParty.pCharacters[0] = new OeCharacter() {
            @Override
            public void useItem(int targetCharacter, boolean isPortraitClick) {
                targets.add(targetCharacter);
            }
        };
        Party.pParty.setActiveCharacterIndex(0);

        assertFalse(UIPopup.tryUseItemOnPortrait(new Vec2i(250, 400))); // Empty hand.

        Party.pParty.pPickedItem.itemId = ItemId.ITEM_POTION_BOTTLE;
        assertTrue(UIPopup.tryUseItemOnPortrait(new Vec2i(250, 400)));
        assertFalse(UIPopup.tryUseItemOnPortrait(new Vec2i(220, 400))); // Gap between two portraits.
        assertEquals(List.of(2), targets);
    }
}
