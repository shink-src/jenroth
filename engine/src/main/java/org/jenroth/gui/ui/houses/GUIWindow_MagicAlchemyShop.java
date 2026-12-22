package org.jenroth.gui.ui.houses;

import static org.jenroth.gui.ui.houses.Shops.shop_ui_items_in_store;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

public abstract class GUIWindow_MagicAlchemyShop extends GUIWindow_Shop {
    public GUIWindow_MagicAlchemyShop(HouseId houseId) {
        super(houseId);
    }

    @Override
    protected void shopWaresDialogue(boolean isSpecial) {
        Recti dialogwin = sideTextWindow();

        render.DrawQuad2D(_shopBackground, new Vec2i(8, 8));
        Item[] items = wares(isSpecial);

        for (int i = 0; i < 12; ++i) {
            if (items[i].itemId == ItemId.ITEM_NULL)
                continue;

            int width = shop_ui_items_in_store[i].width();
            int itemx, itemy;
            if (i >= 6) {
                itemy = 308 - shop_ui_items_in_store[i].height();
                itemx = 75 * i - width / 2 + 40 - 450;
            } else {
                itemy = 152 - shop_ui_items_in_store[i].height();
                itemx = 75 * i - width / 2 + 40;
            }
            itemy = Math.max(itemy, 0);

            if ((i == 0 || i == 6) && itemx < 18)
                itemx = 18;

            if ((i == 5 || i == 11) && itemx > 457 - width)
                itemx = 457 - width;

            render.DrawQuad2D(shop_ui_items_in_store[i], new Vec2i(itemx, itemy));
        }

        if (checkIfPlayerCanInteract()) {
            drawBuyPrompt();

            if (countWares(items, 12) != 0) {
                Item item = wareAt(mouse.position(), items);
                if (item != null)
                    drawWareText(item, buildingType(), dialogwin);
            } else {
                drawNextGenerationTime(dialogwin);
            }
        }
    }

    @Override
    protected Item wareAt(Vec2i pt, Item[] items) {
        int testx = pt.x() / 75;
        if (testx < 0 || testx >= 6)
            return null;

        if (pt.y() > 152)
            testx += 6;

        if (items[testx].itemId == ItemId.ITEM_NULL)
            return null;

        int width = shop_ui_items_in_store[testx].width();
        int height = shop_ui_items_in_store[testx].height();
        int testpos = 75 * testx - width / 2 + 40;
        if (pt.y() > 152)
            testpos -= 450;

        if (pt.x() >= testpos && pt.x() <= testpos + width
                && ((pt.y() <= 308 && pt.y() >= 308 - height) || (pt.y() <= 152 && pt.y() >= 152 - height)))
            return items[testx];
        return null;
    }
}
