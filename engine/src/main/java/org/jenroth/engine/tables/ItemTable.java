package org.jenroth.engine.tables;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allEnchantableAttributes;
import static org.jenroth.engine.objects.ItemEnchantment.ITEM_ENCHANTMENT_FIRST_VALID;
import static org.jenroth.engine.objects.ItemEnchantment.ITEM_ENCHANTMENT_LAST_VALID;
import static org.jenroth.engine.objects.ItemId.ITEM_FIRST_REAL_POTION;
import static org.jenroth.engine.objects.ItemId.ITEM_FIRST_VALID;
import static org.jenroth.engine.objects.ItemId.ITEM_LAST_REAL_POTION;
import static org.jenroth.engine.objects.ItemId.ITEM_LAST_VALID;
import static org.jenroth.engine.objects.ItemTreasureLevel.ITEM_TREASURE_LEVEL_FIRST_RANDOM;
import static org.jenroth.engine.objects.ItemTreasureLevel.ITEM_TREASURE_LEVEL_LAST_RANDOM;
import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_FIRST_NORMAL_ENCHANTABLE;
import static org.jenroth.engine.objects.ItemType.ITEM_TYPE_LAST_NORMAL_ENCHANTABLE;
import static org.jenroth.utility.string.Transformations.unquote;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.data.SpecialEnchantmentData;
import org.jenroth.engine.data.StandardEnchantmentData;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemRarity;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Split;

public final class ItemTable {
    public static ItemTable pItemTable = null;

    private static final Map<String, ItemType> equipStatMap = noCaseMap(Map.ofEntries(
            Map.entry("weapon", ItemType.ITEM_TYPE_SINGLE_HANDED),
            Map.entry("weapon2", ItemType.ITEM_TYPE_TWO_HANDED),
            Map.entry("weapon1or2", ItemType.ITEM_TYPE_SINGLE_HANDED),
            Map.entry("missile", ItemType.ITEM_TYPE_BOW),
            Map.entry("bow", ItemType.ITEM_TYPE_BOW),
            Map.entry("armor", ItemType.ITEM_TYPE_ARMOUR),
            Map.entry("shield", ItemType.ITEM_TYPE_SHIELD),
            Map.entry("helm", ItemType.ITEM_TYPE_HELMET),
            Map.entry("belt", ItemType.ITEM_TYPE_BELT),
            Map.entry("cloak", ItemType.ITEM_TYPE_CLOAK),
            Map.entry("gauntlets", ItemType.ITEM_TYPE_GAUNTLETS),
            Map.entry("boots", ItemType.ITEM_TYPE_BOOTS),
            Map.entry("ring", ItemType.ITEM_TYPE_RING),
            Map.entry("amulet", ItemType.ITEM_TYPE_AMULET),
            Map.entry("weaponw", ItemType.ITEM_TYPE_WAND),
            Map.entry("herb", ItemType.ITEM_TYPE_REAGENT),
            Map.entry("reagent", ItemType.ITEM_TYPE_REAGENT),
            Map.entry("bottle", ItemType.ITEM_TYPE_POTION),
            Map.entry("sscroll", ItemType.ITEM_TYPE_SPELL_SCROLL),
            Map.entry("book", ItemType.ITEM_TYPE_BOOK),
            Map.entry("mscroll", ItemType.ITEM_TYPE_MESSAGE_SCROLL),
            Map.entry("gold", ItemType.ITEM_TYPE_GOLD),
            Map.entry("gem", ItemType.ITEM_TYPE_GEM)));

    private static final Map<String, Skill> equipSkillMap = noCaseMap(Map.ofEntries(
            Map.entry("staff", Skill.SKILL_STAFF),
            Map.entry("sword", Skill.SKILL_SWORD),
            Map.entry("dagger", Skill.SKILL_DAGGER),
            Map.entry("axe", Skill.SKILL_AXE),
            Map.entry("spear", Skill.SKILL_SPEAR),
            Map.entry("bow", Skill.SKILL_BOW),
            Map.entry("mace", Skill.SKILL_MACE),
            Map.entry("blaster", Skill.SKILL_BLASTER),
            Map.entry("shield", Skill.SKILL_SHIELD),
            Map.entry("leather", Skill.SKILL_LEATHER),
            Map.entry("chain", Skill.SKILL_CHAIN),
            Map.entry("plate", Skill.SKILL_PLATE),
            Map.entry("club", Skill.SKILL_CLUB)));

    private static final Map<String, ItemRarity> materialMap = noCaseMap(Map.of(
            "artifact", ItemRarity.RARITY_ARTIFACT,
            "relic", ItemRarity.RARITY_RELIC,
            "special", ItemRarity.RARITY_SPECIAL));

    /** Item data for all items in the game. */
    public final IndexedArray<ItemId, ItemData> items =
            IndexedArray.filled(Segment.of(ITEM_FIRST_VALID, ITEM_LAST_VALID), ItemData::new);

    /** Item sizes in inventory slots for all items in the game. */
    public final IndexedArray<ItemId, Sizei> itemSizes =
            IndexedArray.filled(Segment.of(ITEM_FIRST_VALID, ITEM_LAST_VALID), Sizei::new);

    /** Data for standard item enchantments. */
    public final IndexedArray<Attribute, StandardEnchantmentData> standardEnchantments =
            IndexedArray.filled(allEnchantableAttributes(), StandardEnchantmentData::new);

    /** Data for special item enchantments. */
    public final IndexedArray<ItemEnchantment, SpecialEnchantmentData> specialEnchantments = IndexedArray.filled(
            Segment.of(ITEM_ENCHANTMENT_FIRST_VALID, ITEM_ENCHANTMENT_LAST_VALID), SpecialEnchantmentData::new);

    /**
     * Mapping {@code potion1 x potion2 => potion3}. Alchemy recipes, basically. {@code ITEM_NULL} means "can't mix even
     * if you try", and is set for cases when {@code potion1 == potion2}. Item ids in {@code [1, 4]} denote damage level
     * from mixing.
     */
    public final IndexedArray<ItemId, IndexedArray<ItemId, ItemId>> potionCombination =
            potionMatrix(ItemId.ITEM_NULL);

    /**
     * Index of autonote bit ({@code Party._autonoteBits}) for the potion recipe. Can be zero for valid potion
     * combination when resulting potion is of lower grade than it's components, e.g. Cure Paralysis (white) + Cure
     * Wounds (red) = Cure Wounds (red).
     */
    public final IndexedArray<ItemId, IndexedArray<ItemId, Integer>> potionNotes = potionMatrix(0);

    /**
     * Items have a per-treasure level chances to be randomly generated. This array is a per-treasure level sum of these
     * chances for all items. Effectively used for weighted random sampling in item generation.
     */
    public final IndexedArray<ItemTreasureLevel, Integer> itemChanceSumByTreasureLevel = treasureLevelArray();

    /** Chance to get a standard enchantment on a non-weapon item, by treasure level. Number in {@code [0, 100]}. */
    public final IndexedArray<ItemTreasureLevel, Integer> standardEnchantmentChanceForEquipment = treasureLevelArray();

    /**
     * Chance to get an attribute enchantment OR a special enchantment on a non-weapon item, by treasure level. Number
     * in {@code [0, 100]}. This basically a cumulative chance to get some enchantment.
     */
    public final IndexedArray<ItemTreasureLevel, Integer> specialEnchantmentChanceForEquipment = treasureLevelArray();

    /** Chance to get a special enchantment on a weapon, by treasure level. Number in {@code [0, 100]}. */
    public final IndexedArray<ItemTreasureLevel, Integer> specialEnchantmentChanceForWeapons = treasureLevelArray();

    /**
     * Standard enchantments have a per-item type chance to be randomly generated. This array is a per-item type sum of
     * these chances for all standard enchantments. Effectively used for weighted random sampling in standard
     * enchantment generation.
     */
    public final IndexedArray<ItemType, Integer> standardEnchantmentChanceSumByItemType = IndexedArray.filled(
            Segment.of(ITEM_TYPE_FIRST_NORMAL_ENCHANTABLE, ITEM_TYPE_LAST_NORMAL_ENCHANTABLE), () -> 0);

    /** Ranges of standard enchantment strength by item treasure level. */
    public final IndexedArray<ItemTreasureLevel, Segment<Integer>> standardEnchantmentRangeByTreasureLevel =
            IndexedArray.filled(Segment.of(ITEM_TREASURE_LEVEL_FIRST_RANDOM, ITEM_TREASURE_LEVEL_LAST_RANDOM),
                    Segment::empty);

    public void loadStandardEnchantments(Blob stditems) {
        // stditems.txt has two sections.
        List<String> lines = TableText.dataLines(stditems, 4);

        // #1 Standard Bonuses by Group: attribute name (localized) | suffix (localized) | chance by item type....
        standardEnchantmentChanceSumByItemType.fill(0);
        Segment<Attribute> attributes = standardEnchantments.indices();
        for (int line = 0; line < Math.min(lines.size(), attributes.size()); line++) {
            String[] tokens = TableText.cells(lines.get(line), 11);
            StandardEnchantmentData data = standardEnchantments.get(attributes.get(line));
            data.attributeName = unquote(tokens[0]);
            data.itemSuffix = unquote(tokens[1]);

            int k = 2;
            for (ItemType equipType : data.chanceByItemType.indices()) {
                data.chanceByItemType.set(equipType, parseInt(tokens[k++]));
                standardEnchantmentChanceSumByItemType.set(equipType,
                        standardEnchantmentChanceSumByItemType.get(equipType) + data.chanceByItemType.get(equipType));
            }
        }

        // #2 Bonus range for Standard by Level: (empty) | treasure level | min | max.
        Segment<ItemTreasureLevel> levels = standardEnchantmentRangeByTreasureLevel.indices();
        int firstRangeLine = attributes.size() + 3;
        for (int i = 0; i < Math.min(lines.size() - firstRangeLine, levels.size()); i++) {
            String[] rangeTokens = TableText.cells(lines.get(firstRangeLine + i), 4);
            standardEnchantmentRangeByTreasureLevel.set(levels.get(i),
                    Segment.of(parseInt(rangeTokens[2]), parseInt(rangeTokens[3])));
        }
    }

    public void loadSpecialEnchantments(Blob spcitems) {
        // spcitems.txt table structure: description (localized) | suffix/prefix (localized) | chance by item type... |
        //                               gold value | enchantment level.
        List<String> lines = TableText.dataLines(spcitems, 4);
        Segment<ItemEnchantment> enchantments = specialEnchantments.indices();
        for (int line = 0; line < Math.min(lines.size(), enchantments.size()); line++) {
            String[] tokens = TableText.cells(lines.get(line), 17);
            SpecialEnchantmentData data = specialEnchantments.get(enchantments.get(line));
            data.description = unquote(tokens[0]);
            data.itemSuffixOrPrefix = unquote(tokens[1]);

            int k = 2;
            for (ItemType j : data.chanceByItemType.indices())
                data.chanceByItemType.set(j, (byte) parseInt(tokens[k++]));

            String token14 = tokens[14];
            boolean isMul = !token14.isEmpty() && (token14.charAt(0) == 'x' || token14.charAt(0) == 'X');
            if (isMul) {
                // "X 2" or "x2" — strip prefix, parse number.
                int start = 1;
                while (start < token14.length() && token14.charAt(start) == ' ')
                    start++;
                data.valueMul = parseInt(token14.substring(start));
            } else {
                data.valueAdd = parseInt(token14);
            }
            data.enchantmentLevel = !tokens[15].isEmpty() ? Character.toLowerCase(tokens[15].charAt(0)) - 'a' : 0;
        }
    }

    public void loadItems(Blob itemsBlob) {
        // items.txt table structure: index | icon | name (localized) | value | type | skill | damage | mod |
        //                            material | ...
        for (String line : TableText.dataLines(itemsBlob, 2)) {
            String[] tokens = TableText.cells(line, 17);
            ItemData item = items.get(ItemId.of(parseInt(tokens[0])));
            item.iconName = unquote(tokens[1]);
            item.name = unquote(tokens[2]);
            item.baseValue = parseInt(tokens[3]);
            item.type = equipStatMap.getOrDefault(tokens[4], ItemType.ITEM_TYPE_MISC);
            item.skill = equipSkillMap.getOrDefault(tokens[5], Skill.SKILL_MISC);
            List<String> diceRollTokens = Split.by(tokens[6], 'd');
            String dice = diceRollTokens.isEmpty() ? "" : diceRollTokens.get(0);
            String roll = diceRollTokens.size() > 1 ? diceRollTokens.get(1) : "";
            char damagePrefix = dice.isEmpty() ? '\0' : Character.toLowerCase(dice.charAt(0));
            if (!roll.isEmpty()) {
                item.damageDice = parseInt(dice);
                item.damageRoll = parseInt(roll);
            } else if (damagePrefix != 's' && damagePrefix != 'm') {
                item.damageDice = parseInt(dice);
                item.damageRoll = 1;
            } else {
                item.damageDice = 0;
                item.damageRoll = 0;
            }
            item.damageMod = parseInt(tokens[7]);
            item.rarity = materialMap.getOrDefault(tokens[8], ItemRarity.RARITY_COMMON);
            item.identifyAndRepairDifficulty = parseInt(tokens[9]);
            item.unidentifiedName = unquote(tokens[10]);
            item.spriteId = SpriteId.of(parseInt(tokens[11]));

            if (item.type == ItemType.ITEM_TYPE_REAGENT) {
                item.reagentPower = item.damageDice;
                item.damageDice = 0;
                item.damageRoll = 0;
                item.damageMod = 0;
            }

            item.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_NULL;
            item.standardEnchantment = null;
            if (item.rarity == ItemRarity.RARITY_SPECIAL) {
                for (Attribute ii : allEnchantableAttributes()) {
                    // TODO(captainurist): #unicode this is not ascii
                    if (Ascii.noCaseEquals(tokens[12], standardEnchantments.get(ii).itemSuffix)) {
                        item.standardEnchantment = ii;
                        break;
                    }
                }
                if (item.standardEnchantment == null)
                    for (ItemEnchantment ii : specialEnchantments.indices())
                        // TODO(captainurist): #unicode this is not ascii
                        if (Ascii.noCaseEquals(tokens[12], specialEnchantments.get(ii).itemSuffixOrPrefix))
                            item.specialEnchantment = ii;
            }

            if (item.rarity == ItemRarity.RARITY_SPECIAL && item.standardEnchantment != null) {
                byte strength = (byte) parseInt(tokens[13]);
                item.standardEnchantmentStrength = strength != 0 ? strength : 1;
            } else {
                item.standardEnchantmentStrength = 0;
            }
            item.paperdollAnchorOffset = new Vec2i(parseInt(tokens[14]), parseInt(tokens[15]));
            item.description = unquote(tokens[16]);
        }
    }

    public void loadRandomItems(Blob rnditems) {
        // rnditems.txt has two sections.
        List<String> lines = TableText.dataLines(rnditems, 4);
        int section1Size = 618;

        // #1 Per-item chances: item index | id (e.g. "ring1", not used) | chance by treasure level 1-6.
        for (int line = 0; line < section1Size; line++) {
            String[] tokens = TableText.cells(line < lines.size() ? lines.get(line) : "", 8);
            ItemData item = items.get(ItemId.of(parseInt(tokens[0])));
            int k = 2;
            for (ItemTreasureLevel i : item.uChanceByTreasureLvl.indices())
                item.uChanceByTreasureLvl.set(i, parseInt(tokens[k++]));
        }
        itemChanceSumByTreasureLevel.fill(0);
        for (ItemTreasureLevel i : itemChanceSumByTreasureLevel.indices())
            for (ItemId j : items.indices())
                itemChanceSumByTreasureLevel.set(i,
                        itemChanceSumByTreasureLevel.get(i) + items.get(j).uChanceByTreasureLvl.get(i));

        // #2: Enchantment chances by level: line type (not localized, not used) |
        //     enchantment type (not localized, not used) | chance by treasure level 1-6.
        List<IndexedArray<ItemTreasureLevel, Integer>> chancesArray = List.of(standardEnchantmentChanceForEquipment,
                specialEnchantmentChanceForEquipment, specialEnchantmentChanceForWeapons);
        int firstChanceLine = section1Size + 1;
        for (int row = 0; row < Math.min(lines.size() - firstChanceLine, chancesArray.size()); row++) {
            String[] tokens = TableText.cells(lines.get(firstChanceLine + row), 8);
            int k = 2;
            for (ItemTreasureLevel i : chancesArray.get(row).indices())
                chancesArray.get(row).set(i, parseInt(tokens[k++]));
        }
    }

    //----- (00456D84) --------------------------------------------------------
    public void initialize(ResourceManager resourceManager) {
        loadPotions(resourceManager.eventsText("potion.txt"));
        loadPotionNotes(resourceManager.eventsText("potnotes.txt"));
        loadStandardEnchantments(resourceManager.eventsText("stditems.txt"));
        loadSpecialEnchantments(resourceManager.eventsText("spcitems.txt"));
        loadItems(resourceManager.eventsText("items.txt"));
        loadRandomItems(resourceManager.eventsText("rnditems.txt"));

        Item.populateSpecialBonusMap();
        Item.populateArtifactBonusMap();

        loadItemSizes();

        // Patch up the data - we want wetsuits to be armor.
        items.get(ItemId.ITEM_QUEST_WETSUIT).type = ItemType.ITEM_TYPE_ARMOUR;
    }

    //----- (00453B3C) --------------------------------------------------------
    public void loadPotions(Blob potions) {
        // potion.txt table structure: item index | name (localized) | unidentified name (localized) |
        //                             effect (not localized) | mixing matrix...
        // First rows are reagents, then real potions follow. Reagents don't have the mixing matrix values.
        // Matrix values: item ID of result, "no" for self-mixing, "E{n}" for damage level n on invalid mix.
        loadPotionMatrix(potions, potionCombination, cell -> {
            if (cell.equals("no"))
                return ItemId.ITEM_NULL;
            if (cell.startsWith("E"))
                return ItemId.of(parseInt(cell.substring(1))); // Damage level.
            return ItemId.of(parseInt(cell));
        });
    }

    //----- (00453CE5) --------------------------------------------------------
    public void loadPotionNotes(Blob notes) {
        // potnotes.txt has the same layout as potion.txt, but the mixing matrix contains autonote bit indices
        // (for recipe discovery) instead of resulting item IDs.
        loadPotionMatrix(notes, potionNotes, cell -> cell.equals("no") ? 0 : parseInt(cell));
    }

    public void loadItemSizes() {
        // Item sizes are loaded at startup directly from LOD image headers. This would have been an overkill back in
        // 1999 (think about all these random reads from your HDD) but is totally fine today. Another option would've
        // been to precalculate these and place in a json file, but why precalculate what's cheap to recalculate?
        try (LodReader reader = new LodReader(EngineFileSystem.dfs.read("data/icons.lod"))) {
            for (ItemId itemId : items.indices()) {
                String iconName = items.get(itemId).iconName;

                // Actual icon name that will be used for a missing icon is "pending", see Icon_LOD_Loader.
                Sizei iconSize = new Sizei(1, 1);
                if (reader.exists(iconName))
                    iconSize = LodFormats.decodeImageSize(reader.read(iconName));

                itemSizes.set(itemId, new Sizei(getSizeInInventorySlots(iconSize.w()),
                        getSizeInInventorySlots(iconSize.h())));
            }
        }
    }

    //----- (0041A2C1) --------------------------------------------------------
    private static int getSizeInInventorySlots(int uNumPixels) {
        if (uNumPixels < 14)
            uNumPixels = 14;

        return ((uNumPixels - 14) >> 5) + 1;
    }

    public void generateItem(ItemTreasureLevel treasureLevel, RandomItemType uTreasureType, Item outItem) {
        assert ItemEnumFunctions.isRandomTreasureLevel(treasureLevel);

        List<ItemId> possibleItems = new ArrayList<>();
        List<ItemEnchantment> possibleEnchantments = new ArrayList<>();
        List<Integer> cumulativeWeights = new ArrayList<>();
        int weightSum = 0;

        outItem.assign(new Item());

        if (uTreasureType != RandomItemType.RANDOM_ITEM_ANY) { // generate known treasure type
            ItemEnumFunctions.ItemTypeOrSkill requested =
                    ItemEnumFunctions.itemTypeOrSkillForRandomItemType(uTreasureType);
            for (ItemId itemId : ItemEnumFunctions.allSpawnableItems()) {
                ItemData item = items.get(itemId);
                if ((requested.itemType() == ItemType.ITEM_TYPE_INVALID || item.type == requested.itemType())
                        && (requested.skill() == Skill.SKILL_INVALID || item.skill == requested.skill())) {
                    if (item.uChanceByTreasureLvl.get(treasureLevel) != 0) {
                        weightSum += item.uChanceByTreasureLvl.get(treasureLevel);
                        possibleItems.add(itemId);
                        cumulativeWeights.add(weightSum);
                    }
                }
            }

            if (weightSum != 0) {
                int pickedWeight = EngineRandom.grng.random(weightSum) + 1;
                outItem.itemId = possibleItems.get(lowerBound(cumulativeWeights, pickedWeight));
            } else {
                outItem.itemId = ItemId.ITEM_CRUDE_LONGSWORD;
            }
        } else {
            // Try to generate an artifact.
            if (treasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_6) {
                int artifactsGenerated = 0;
                ItemId artifactRandomId =
                        EngineRandom.grng.randomSample(ItemEnumFunctions.allSpawnableArtifacts());
                for (ItemId i : ItemEnumFunctions.allSpawnableArtifacts())
                    artifactsGenerated += pParty.isArtifactGenerated.get(i) ? 1 : 0;
                boolean artifactLimitReached = artifactLimit() != 0 && artifactsGenerated >= artifactLimit();
                if (EngineRandom.grng.random(100) < 5 && !pParty.isArtifactGenerated.get(artifactRandomId)
                        && !artifactLimitReached) {
                    pParty.isArtifactGenerated.set(artifactRandomId, true);
                    outItem.flags = Flags.none();
                    outItem.itemId = artifactRandomId;
                    return;
                }
            }

            // Otherwise try to spawn any random item.
            int randomWeight = EngineRandom.grng.random(itemChanceSumByTreasureLevel.get(treasureLevel)) + 1;
            for (ItemId itemId : ItemEnumFunctions.allSpawnableItems()) {
                weightSum += items.get(itemId).uChanceByTreasureLvl.get(treasureLevel);
                if (weightSum >= randomWeight) {
                    outItem.itemId = itemId;
                    break;
                }
            }
        }

        ItemData picked = items.get(outItem.itemId);
        boolean isPotion = picked.type == ItemType.ITEM_TYPE_POTION;
        if (isPotion && outItem.itemId != ItemId.ITEM_POTION_BOTTLE) // if it potion set potion spec
            outItem.potionPower = EngineRandom.grng.randomDice(2, 4) * treasureLevel.value();

        if (outItem.itemId == ItemId.ITEM_SPELLBOOK_DIVINE_INTERVENTION
                && !pParty._questBits.test(QuestBit.QBIT_DIVINE_INTERVENTION_RETRIEVED)) {
            outItem.itemId = ItemId.ITEM_SPELLBOOK_SUNRAY;
            picked = items.get(outItem.itemId);
        }
        if (picked.identifyAndRepairDifficulty != 0) {
            outItem.flags = Flags.none();
        } else {
            outItem.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
        }

        if (!isPotion) {
            outItem.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_NULL;
            outItem.standardEnchantment = null;
        }
        // try get special enchantment
        switch (picked.type) {
            case ITEM_TYPE_SINGLE_HANDED, ITEM_TYPE_TWO_HANDED, ITEM_TYPE_BOW -> {
                if (specialEnchantmentChanceForWeapons.get(treasureLevel) == 0
                        || EngineRandom.grng.random(100) >= specialEnchantmentChanceForWeapons.get(treasureLevel))
                    return;
            }
            case ITEM_TYPE_ARMOUR, ITEM_TYPE_SHIELD, ITEM_TYPE_HELMET, ITEM_TYPE_BELT, ITEM_TYPE_CLOAK,
                    ITEM_TYPE_GAUNTLETS, ITEM_TYPE_BOOTS, ITEM_TYPE_RING, ITEM_TYPE_AMULET -> {
                if (standardEnchantmentChanceForEquipment.get(treasureLevel) == 0)
                    return;
                int bonusChanceRoll = EngineRandom.grng.random(100);
                if (bonusChanceRoll < standardEnchantmentChanceForEquipment.get(treasureLevel)) {
                    int enchantmentChanceSumRoll =
                            EngineRandom.grng.random(standardEnchantmentChanceSumByItemType.get(picked.type)) + 1;
                    int currentEnchantmentChancesSum = 0;
                    for (Attribute attr : allEnchantableAttributes()) {
                        if (currentEnchantmentChancesSum >= enchantmentChanceSumRoll)
                            break;

                        currentEnchantmentChancesSum += standardEnchantments.get(attr).chanceByItemType.get(picked.type);
                        outItem.standardEnchantment = attr;
                    }
                    assert outItem.standardEnchantment != null;

                    outItem.standardEnchantmentStrength = EngineRandom.grng.randomSample(
                            standardEnchantmentRangeByTreasureLevel.get(treasureLevel));
                    Attribute standardEnchantmentAttributeSkill = outItem.standardEnchantment;
                    if (standardEnchantmentAttributeSkill == Attribute.ATTRIBUTE_SKILL_ARMSMASTER
                            || standardEnchantmentAttributeSkill == Attribute.ATTRIBUTE_SKILL_DODGE
                            || standardEnchantmentAttributeSkill == Attribute.ATTRIBUTE_SKILL_UNARMED) {
                        outItem.standardEnchantmentStrength /= 2;
                    }
                    // if enchantment generated, it needs to actually have an effect
                    if (outItem.standardEnchantmentStrength <= 0)
                        outItem.standardEnchantmentStrength = 1;
                    return;
                } else if (bonusChanceRoll >= standardEnchantmentChanceForEquipment.get(treasureLevel)
                        + specialEnchantmentChanceForEquipment.get(treasureLevel)) {
                    return;
                }
            }
            case ITEM_TYPE_WAND -> {
                outItem.numCharges = EngineRandom.grng.random(6) + picked.damageMod + 1;
                outItem.maxCharges = outItem.numCharges;
                return;
            }
            default -> {
                return;
            }
        }

        cumulativeWeights.clear();
        weightSum = 0;
        for (ItemEnchantment ench : specialEnchantments.indices()) {
            int tr_lv = specialEnchantments.get(ench).enchantmentLevel;

            // tr_lv  0 = treasure level 3/4
            // tr_lv  1 = treasure level 3/4/5
            // tr_lv  2 = treasure level 4/5
            // tr_lv  3 = treasure level 5/6

            if ((treasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_3 && (tr_lv == 1 || tr_lv == 0))
                    || (treasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_4
                            && (tr_lv == 2 || tr_lv == 1 || tr_lv == 0))
                    || (treasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_5
                            && (tr_lv == 3 || tr_lv == 2 || tr_lv == 1))
                    || (treasureLevel == ItemTreasureLevel.ITEM_TREASURE_LEVEL_6 && tr_lv == 3)) {
                int spc = specialEnchantments.get(ench).chanceByItemType.get(picked.type);
                if (spc != 0) {
                    weightSum += spc;
                    possibleEnchantments.add(ench);
                    cumulativeWeights.add(weightSum);
                }
            }
        }

        int pickedWeight = EngineRandom.grng.random(weightSum) + 1;
        outItem.specialEnchantment = possibleEnchantments.get(lowerBound(cumulativeWeights, pickedWeight));
    }

    private static int lowerBound(List<Integer> cumulativeWeights, int weight) {
        int index = Collections.binarySearch(cumulativeWeights, weight);
        return index >= 0 ? index : -index - 1;
    }

    private static int artifactLimit() {
        return engine.config.gameplay.ArtifactLimit.value();
    }

    private static <T> void loadPotionMatrix(Blob blob, IndexedArray<ItemId, IndexedArray<ItemId, T>> matrix,
            java.util.function.Function<String, T> parseCell) {
        List<String> lines = Split.by(TableText.decode(blob), "\r\n").stream().filter(s -> !s.isEmpty()).skip(1)
                .toList();
        for (String line : lines) {
            String[] tokens = TableText.cells(line, 57); // 7 header cells + 50 mixing-matrix cells.
            if (tokens[0].isEmpty())
                continue; // Skip tab-only lines.

            ItemId row = ItemId.of(parseInt(tokens[0]));
            if (row.compareTo(ITEM_FIRST_REAL_POTION) < 0 || row.compareTo(ITEM_LAST_REAL_POTION) > 0)
                continue; // Skip reagents, catalyst, etc.

            int flatPotionId = 0;
            for (ItemId column : matrix.get(row).indices())
                matrix.get(row).set(column, parseCell.apply(tokens[flatPotionId++ + 7]));
        }
    }

    private static <T> IndexedArray<ItemId, IndexedArray<ItemId, T>> potionMatrix(T fill) {
        Segment<ItemId> potions = Segment.of(ITEM_FIRST_REAL_POTION, ITEM_LAST_REAL_POTION);
        return IndexedArray.filled(potions, () -> IndexedArray.filled(potions, () -> fill));
    }

    private static IndexedArray<ItemTreasureLevel, Integer> treasureLevelArray() {
        return IndexedArray.filled(Segment.of(ITEM_TREASURE_LEVEL_FIRST_RANDOM, ITEM_TREASURE_LEVEL_LAST_RANDOM),
                () -> 0);
    }

    private static <T> Map<String, T> noCaseMap(Map<String, T> map) {
        Map<String, T> result = new TreeMap<>(Ascii.NO_CASE_LESS);
        result.putAll(map);
        return result;
    }

    private static int parseInt(String token) {
        return CommonSerialization.INT.deserialize(token);
    }
}
