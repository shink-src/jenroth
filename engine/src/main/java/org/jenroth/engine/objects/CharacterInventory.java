package org.jenroth.engine.objects;

import org.jenroth.library.geometry.Sizei;

public class CharacterInventory extends Inventory {
    public CharacterInventory() {
        super(new Sizei(14, 9), 14 * 9);
    }

    @Override
    public CharacterInventory copy() {
        CharacterInventory result = new CharacterInventory();
        copyContentsTo(result);
        return result;
    }
}
