package org.jenroth.gui.ui;

import org.jenroth.engine.objects.ItemId;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.ItemEnumFunctions.isMessageScroll;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MessageScrollTable.pMessageScrolls;
import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIWindow_MessageScroll extends GUIWindow {
    public ItemId scroll_type;

    public GUIWindow_MessageScroll(Vec2i position, Sizei dimensions, ItemId scroll_type) {
        this(position, dimensions, scroll_type, "");
    }

    public GUIWindow_MessageScroll(Vec2i position, Sizei dimensions, ItemId scroll_type, String hint) {
        super(WindowType.WINDOW_SCROLL, position, dimensions, hint);
        assert isMessageScroll(scroll_type);

        this.scroll_type = scroll_type;
        CreateCharacterButtons();
    }

    @Override
    public void Update() {
        GUIWindow_MessageScroll a1 = pGUIWindow_ScrollWindow;
        a1.sHint = "";
        int textHeight = assets.pFontSmallnum.CalcTextHeight(pMessageScrolls.get(a1.scroll_type), 468, 0);
        int height = textHeight + 2 * assets.pFontCreate.GetHeight() + 24;
        if (height + 1 > 479)
            height = 479 - 1;
        a1.frameRect = new Recti(1, 1, 468, height);
        DrawMessageBox(a1.frameRect, a1.sHint);
        a1.frameRect = new Recti(a1.frameRect.x() + 12, a1.frameRect.y() + 12, a1.frameRect.w() - 28,
                a1.frameRect.h() - 12);

        String name = pItemTable.items.get(a1.scroll_type).name;

        DrawTitleText(assets.pFontCreate, 0, 0, colorTable.White,
                Format.format("{::}{}\f00000\n", colorTable.PaleCanary.tag(), name), 3, a1.frameRect);
        DrawText(assets.pFontSmallnum, new Vec2i(1, assets.pFontCreate.GetHeight() - 3), colorTable.White,
                pMessageScrolls.get(a1.scroll_type), a1.frameRect);
    }

    /**
     * @offset 0x467F48
     */
    public static void CreateMsgScrollWindow(ItemId mscroll_id) {
        if (pGUIWindow_ScrollWindow == null && isMessageScroll(mscroll_id))
            pGUIWindow_ScrollWindow = new GUIWindow_MessageScroll(new Vec2i(0, 0), render.GetRenderDimensions(),
                    mscroll_id);
    }
}
