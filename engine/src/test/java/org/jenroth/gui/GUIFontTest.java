package org.jenroth.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.library.lodformats.LodFont;
import org.jenroth.library.lodformats.LodFontAtlas;
import org.jenroth.library.lodformats.LodFontHeader;
import org.jenroth.library.lodformats.LodFontMetrics;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.utility.memory.Blob;

class GUIFontTest {
    // Every glyph of the test font is 5 pixels wide with no spacing, and lines are 10 pixels high.

    private Renderer savedRender;
    private GUIFont font;

    @BeforeEach
    void setUp() {
        savedRender = Renderer.render;
        Renderer.render = new RecordingRenderer();

        LodFontAtlas atlas = new LodFontAtlas();
        for (int c = ' '; c <= 255; c++)
            atlas.metrics[c] = new LodFontMetrics(0, 5, 0);
        font = new GUIFont(new LodFont(new LodFontHeader(' ', 255, 10), atlas, Blob.copy(new byte[50])));
    }

    @AfterEach
    void tearDown() {
        font.close();
        Renderer.render = savedRender;
    }

    @Test
    void lineWidthStopsAtALineBreakAndSkipsColorTags() {
        assertEquals(15, font.GetLineWidth("abc\ndefg"));
        assertEquals(10, font.GetLineWidth("a\f00000b"));
        assertEquals(new GUIFont.LimitedText(2, 15), font.GetTextLenLimitedByWidth("aaaaa", 12));
    }

    @Test
    void textWrapsAtTheLastSpaceThatFits() {
        assertEquals("aaa\nbbb", font.WrapText("aaa bbb", 30, 0));
        assertEquals("aaaaa\naa", font.WrapText("aaaaaaa", 30, 0));
        assertEquals(11, font.CalcTextHeight("aaa bbb", 30, 0));
    }
}
