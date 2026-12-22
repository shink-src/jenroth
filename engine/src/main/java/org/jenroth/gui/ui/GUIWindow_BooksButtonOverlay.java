package org.jenroth.gui.ui;

import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.graphics.renderer.Renderer.render;

public class GUIWindow_BooksButtonOverlay extends GUIWindow {
    private final GUIButton _button;

    public GUIWindow_BooksButtonOverlay(Vec2i position, Sizei dimensions, GUIButton button) {
        this(position, dimensions, button, "");
    }

    public GUIWindow_BooksButtonOverlay(Vec2i position, Sizei dimensions, GUIButton button, String hint) {
        super(WindowType.WINDOW_BOOKS_BUTTON_OVERLAY, position, dimensions, hint);
        _button = button;
    }

    @Override
    public void Update() {
        render.DrawQuad2D(_button.vTextures.get(0), frameRect.topLeft());
    }
}
