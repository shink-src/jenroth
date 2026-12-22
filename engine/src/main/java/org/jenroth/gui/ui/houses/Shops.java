package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.io.KeyboardInputHandler.keyboardInputHandler;

import java.util.List;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.gui.DialogueId;

public final class Shops {
    public static final GraphicsImage[] shop_ui_items_in_store = new GraphicsImage[12];
    public static final int[] weaponYPos = new int[6];

    record ITEM_VARIATION(ItemTreasureLevel treasureLevel, RandomItemType[] itemClass) {}

    private Shops() {}

    static ITEM_VARIATION variation(ItemTreasureLevel treasureLevel, RandomItemType... itemClass) {
        assert itemClass.length == 4;
        return new ITEM_VARIATION(treasureLevel, itemClass);
    }

    static boolean isStealingModeActive() {
        return keyboardInputHandler.IsStealingToggled() && pParty.activeCharacter().CanSteal();
    }

    static void addUniqueItemClasses(ITEM_VARIATION variation, List<RandomItemType> set) {
        for (RandomItemType itemClass : variation.itemClass())
            if (!set.contains(itemClass))
                set.add(itemClass);
    }

    static DialogueId getSkillLearnDualogueForItemClass(RandomItemType itemClass) {
        return switch (itemClass) {
            case RANDOM_ITEM_SWORD -> DialogueId.DIALOGUE_LEARN_SWORD;
            case RANDOM_ITEM_DAGGER -> DialogueId.DIALOGUE_LEARN_DAGGER;
            case RANDOM_ITEM_AXE -> DialogueId.DIALOGUE_LEARN_AXE;
            case RANDOM_ITEM_SPEAR -> DialogueId.DIALOGUE_LEARN_SPEAR;
            case RANDOM_ITEM_BOW -> DialogueId.DIALOGUE_LEARN_BOW;
            case RANDOM_ITEM_MACE -> DialogueId.DIALOGUE_LEARN_MACE;
            case RANDOM_ITEM_STAFF -> DialogueId.DIALOGUE_LEARN_STAFF;
            case RANDOM_ITEM_LEATHER_ARMOR -> DialogueId.DIALOGUE_LEARN_LEATHER;
            case RANDOM_ITEM_CHAIN_ARMOR -> DialogueId.DIALOGUE_LEARN_CHAIN;
            case RANDOM_ITEM_PLATE_ARMOR -> DialogueId.DIALOGUE_LEARN_PLATE;
            case RANDOM_ITEM_SHIELD -> DialogueId.DIALOGUE_LEARN_SHIELD;
            default -> DialogueId.DIALOGUE_NULL;
        };
    }
}
