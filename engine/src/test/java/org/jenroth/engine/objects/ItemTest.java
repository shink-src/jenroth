package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.ItemId.ITEM_CRUDE_LONGSWORD;
import static org.jenroth.engine.objects.ItemId.ITEM_NULL;
import static org.jenroth.engine.tables.ItemTable.pItemTable;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.data.SpecialEnchantmentData;
import org.jenroth.engine.tables.HouseTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.utility.Flags;

class ItemTest {
    private ItemData sword;

    @BeforeEach
    void setUp() {
        Engine.engine = new Engine(new GameConfig());
        ItemTable.pItemTable = new ItemTable();
        sword = pItemTable.items.get(ITEM_CRUDE_LONGSWORD);
        sword.name = "Longsword";
        sword.unidentifiedName = "Sword";
        sword.type = ItemType.ITEM_TYPE_SINGLE_HANDED;
        sword.skill = Skill.SKILL_SWORD;
        sword.baseValue = 50;
    }

    @AfterEach
    void tearDown() {
        ItemTable.pItemTable = null;
        Engine.engine = null;
    }

    private static Item identified(ItemId itemId) {
        Item item = new Item(itemId);
        item.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
        return item;
    }

    @Test
    void displayName() {
        pItemTable.standardEnchantments.get(Attribute.ATTRIBUTE_MIGHT).itemSuffix = "of Might";
        pItemTable.specialEnchantments.get(ItemEnchantment.ITEM_ENCHANTMENT_VAMPIRIC).itemSuffixOrPrefix = "Vampiric";
        pItemTable.specialEnchantments.get(ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE).itemSuffixOrPrefix =
                "of Carnage";

        Item item = identified(ITEM_CRUDE_LONGSWORD);
        assertEquals("Longsword", item.getDisplayName());

        item.standardEnchantment = Attribute.ATTRIBUTE_MIGHT;
        assertEquals("Longsword of Might", item.getDisplayName());

        item.standardEnchantment = null;
        item.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE;
        assertEquals("Longsword of Carnage", item.getDisplayName());

        item.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_VAMPIRIC;
        assertEquals("Vampiric Longsword", item.getDisplayName());

        item.flags = Flags.none();
        assertEquals("Sword", item.getDisplayName());
    }

    @Test
    void value() {
        SpecialEnchantmentData carnage =
                pItemTable.specialEnchantments.get(ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE);
        carnage.valueMul = 3;
        carnage.valueAdd = 7;

        Item item = identified(ITEM_CRUDE_LONGSWORD);
        assertEquals(50, item.getValue());

        item.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE;
        assertEquals(157, item.getValue());

        item.standardEnchantment = Attribute.ATTRIBUTE_MIGHT;
        item.standardEnchantmentStrength = 4;
        assertEquals(450, item.getValue());

        item.flags = Flags.of(ItemFlag.ITEM_TEMP_BONUS);
        assertEquals(50, item.getValue());

        item.flags = Flags.none();
        sword.rarity = ItemRarity.RARITY_ARTIFACT;
        assertEquals(50, item.getValue());
    }

    @Test
    void specialItemsTakeTableEnchantments() {
        sword.rarity = ItemRarity.RARITY_SPECIAL;
        sword.standardEnchantment = Attribute.ATTRIBUTE_MIGHT;
        sword.standardEnchantmentStrength = 12;

        Item item = new Item(ITEM_CRUDE_LONGSWORD);
        item.postGenerate(ItemSource.ITEM_SOURCE_SCRIPT);
        assertEquals(Attribute.ATTRIBUTE_MIGHT, item.standardEnchantment);
        assertEquals(12, item.standardEnchantmentStrength);
    }

    @Test
    void clubSkillFollowsConfig() {
        sword.skill = Skill.SKILL_CLUB;
        Item item = new Item(ITEM_CRUDE_LONGSWORD);

        Engine.engine.config.gameplay.TreatClubAsMace.setValue(true);
        assertEquals(Skill.SKILL_MACE, item.skill());

        Engine.engine.config.gameplay.TreatClubAsMace.setValue(false);
        assertEquals(Skill.SKILL_CLUB, item.skill());
    }

    @Test
    void shopsBuyTheirOwnGoods() {
        HouseType previous = HouseTable.houseTable.get(HouseId.HOUSE_FIRST).uType;
        try {
            Item item = identified(ITEM_CRUDE_LONGSWORD);
            HouseTable.houseTable.get(HouseId.HOUSE_FIRST).uType = HouseType.HOUSE_TYPE_WEAPON_SHOP;
            assertTrue(item.canSellRepairIdentifyAt(HouseId.HOUSE_FIRST));

            HouseTable.houseTable.get(HouseId.HOUSE_FIRST).uType = HouseType.HOUSE_TYPE_ARMOR_SHOP;
            assertFalse(item.canSellRepairIdentifyAt(HouseId.HOUSE_FIRST));
        } finally {
            HouseTable.houseTable.get(HouseId.HOUSE_FIRST).uType = previous;
        }
    }

    @Test
    void emptyItem() {
        Item item = new Item(ITEM_NULL);
        assertEquals(ItemType.ITEM_TYPE_INVALID, item.type());
        assertEquals(ItemRarity.RARITY_COMMON, item.rarity());
    }
}
