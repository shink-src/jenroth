package org.jenroth.gui.ui;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;

public final class ItemGrid {
    private ItemGrid() {
    }

    private static int roundIntDown(int a, int b) {
        return a - a % b;
    }

    /**
     * Calculate offsets for placing items in inventory grid.
     *
     * <p>Inventory grid have 32x32 pixels cells. Items don't exactly fit into the grid, but are slightly smaller or
     * larger. The function calculates offsets for the item to be centered. Calculations are the same for height and
     * width.
     *
     * @param dimension                     Width or height of the item.
     * @return                              Offset in pixels.
     */
    public static int itemOffset(int dimension) {
        if (dimension < 14)
            dimension = 14;

        int offset = (roundIntDown(dimension - 14, 32) + 32 - dimension) / 2;

        assert -9 <= offset && offset <= 9;
        return offset;
    }

    public static Vec2i mapToInventoryGrid(Vec2i mousePos, Vec2i inventoryTopLeft) {
        return mapToInventoryGrid(mousePos, inventoryTopLeft, null);
    }

    /**
     * @param mousePos                      Mouse position.
     * @param inventoryTopLeft              Top left position of the inventory grid.
     * @param heldItem                      The item the player is holding, can be {@code null}. If there is an item
     *                                      here, the mouse position is adjusted to snap to the center of the grid cell
     *                                      rather than the edge. It's not adjusted for {@code ITEM_NULL}.
     * @return                              Inventory grid position, in grid coordinates. Might be out of grid if the
     *                                      mouse position is out of grid.
     */
    public static Vec2i mapToInventoryGrid(Vec2i mousePos, Vec2i inventoryTopLeft, Item heldItem) {
        int x = mousePos.x();
        int y = mousePos.y();
        if (heldItem != null && heldItem.itemId != ItemId.ITEM_NULL) {
            // If holding an item, we want to snap to the center of the grid cell rather than the edge
            x += 16;
            y += 16;
            // We need to calulate the image width and height and then define the item offset from that
            GraphicsImage pTexture = assets.getIcon(heldItem.getIconName());
            x -= itemOffset(pTexture.width());
            y -= itemOffset(pTexture.height());
        }
        return new Vec2i(Math.floorDiv(x - inventoryTopLeft.x(), 32), Math.floorDiv(y - inventoryTopLeft.y(), 32));
    }

    public static Vec2i mapFromInventoryGrid(Vec2i gridPos, Vec2i inventoryTopLeft) {
        return new Vec2i(gridPos.x() * 32 + inventoryTopLeft.x(), gridPos.y() * 32 + inventoryTopLeft.y());
    }
}
