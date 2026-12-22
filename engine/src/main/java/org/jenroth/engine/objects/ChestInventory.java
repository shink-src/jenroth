package org.jenroth.engine.objects;

import org.jenroth.library.geometry.Sizei;

public class ChestInventory extends Inventory {
    // Capacity is MAX_ITEMS and not WxH, chests can be filled to the brim with stuff that doesn't fit the grid.
    public ChestInventory(Sizei size) {
        super(size, MAX_ITEMS);
    }

    public ChestInventory() {
        this(new Sizei(1, 1));
    }

    @Override
    public ChestInventory copy() {
        ChestInventory result = new ChestInventory(gridSize());
        copyContentsTo(result);
        return result;
    }
}
