package org.jenroth.engine.data;

import static org.jenroth.engine.objects.ItemTreasureLevel.ITEM_TREASURE_LEVEL_FIRST_RANDOM;
import static org.jenroth.engine.objects.ItemTreasureLevel.ITEM_TREASURE_LEVEL_LAST_RANDOM;

import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemRarity;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class ItemData {
    public String iconName = ""; // Item's icon as shown in character inventory, stored in icons.lod.
    public String name = ""; // Item's base name, w/o any enchantments.
    public String unidentifiedName = ""; // Unidentified name.
    public String description = ""; // Item description that's shown on right click.
    public int baseValue = 0; // Item's base value in gold coins.
    public SpriteId spriteId = SpriteId.SPRITE_NULL; // Sprite id that's used when item is dropped.
    // Paperdoll offset for the item sprite when equipped, relative to the item type-specific anchor point.
    public Vec2i paperdollAnchorOffset = new Vec2i();
    public ItemType type = ItemType.ITEM_TYPE_INVALID; // Never `ITEM_TYPE_INVALID` for items in the game.
    public Skill skill = Skill.SKILL_INVALID; // Never `SKILL_INVALID` for items in the game.
    public int damageDice = 0; // Damage dice, base AC for armor.
    public int damageRoll = 0; // Always 1 for armor.
    public int damageMod = 0; // Also base charges for wands. Additional AC for armor, effective AC = damageDice+damageMod.
    public int reagentPower = 0; // Reagent power, only for reagents. Originally was stored in `damageDice`.
    public ItemRarity rarity = ItemRarity.RARITY_COMMON; // Item rarity.
    // Special enchantment, applied only to `RARITY_SPECIAL` items.
    public ItemEnchantment specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_NULL;
    public Attribute standardEnchantment = null; // Attribute enchantment, applied only to `RARITY_SPECIAL` items.
    public int standardEnchantmentStrength = 0; // Strength of the standard enchantment above.
    // Weights for seeing this item in random loot by treasure level.
    public final IndexedArray<ItemTreasureLevel, Integer> uChanceByTreasureLvl = IndexedArray.filled(
            Segment.of(ITEM_TREASURE_LEVEL_FIRST_RANDOM, ITEM_TREASURE_LEVEL_LAST_RANDOM), () -> 0);
    // Value that the id item skill is checked against, 0 means always identified. Also used for item repair checks.
    public int identifyAndRepairDifficulty = 0;
}
