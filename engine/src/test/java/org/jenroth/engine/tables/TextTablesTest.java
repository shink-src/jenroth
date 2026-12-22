package org.jenroth.engine.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.MapId;
import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.MapEncounter;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;

class TextTablesTest {
    @Test
    void mapStatsRow() {
        // The first encounter has a count range with leading whitespace and an out of range difficulty, the second is
        // missing, and the EAX environment name is unknown.
        MonsterTable monsterTable = new MonsterTable();
        monsterTable.monsters.get(MonsterId.MONSTER_FIRST).internalMonsterName = "Goblin A";
        String row = String.join("\t", "1", "\"Emerald Island\"", "Out01.ODM", "1", "2", "3", "4", "5", "6", "7", "8",
                "1", "10", "20", "30", "40", "goblin", "", "9", " 2-5", "0", "", "1", "3", "0", "", "1", "1", "2", "?");
        MapTable table = new MapTable();

        table.Initialize(Blob.fromString("h\r\nh\r\nh\r\n" + row + "\r\n"), monsterTable);

        MapData info = table.pInfos.get(MapId.of(1));
        assertEquals("Emerald Island", info.name);
        assertEquals("out01.odm", info.fileName);
        assertEquals(MapId.of(1), table.GetMapInfo("OUT01.odm"));
        assertEquals(26, info.uEAXEnv);
        MapEncounter first = info.encounters[0];
        assertEquals(MonsterEnumFunctions.monsterTypeForMonsterId(MonsterId.MONSTER_FIRST), first.monsterType);
        assertEquals(20, first.chance);
        assertEquals(5, first.difficulty);
        assertEquals(2, first.minCount);
        assertEquals(5, first.maxCount);
        assertEquals(MonsterType.MONSTER_TYPE_INVALID, info.encounters[1].monsterType);
        assertEquals(3, info.encounters[1].minCount);
        assertEquals(3, info.encounters[1].maxCount);
    }

    @Test
    void houseRows() {
        // Rows can be shorter than the header, and unknown house types are mercenary guilds.
        HouseTable.initializeHouses(Blob.fromString(
                "h\r\nh\r\n1\t1\tweapon SHOP\t\t5\t\"The Shop\"\r\n2\t1\tSome Guild\t\t\t\t\t\t\t\t\t\t1.5\r\n"));

        HouseData shop = HouseTable.houseTable.get(new HouseId(1));
        assertEquals(HouseType.HOUSE_TYPE_WEAPON_SHOP, shop.uType);
        assertEquals("The Shop", shop.name);
        assertEquals(5, shop.uAnimationID);
        assertEquals(0, shop.uOpenTime);
        HouseData guild = HouseTable.houseTable.get(new HouseId(2));
        assertEquals(HouseType.HOUSE_TYPE_MERCENARY_GUILD, guild.uType);
        assertEquals(1.5f, guild.fPriceMultiplier);
    }

    @Test
    void npcTables() {
        NPCStats stats = new NPCStats();

        stats.InitializeNPCData(Blob.fromString("h\r\nh\r\n"
                + "1\t\"Roderick\"\t7\t\t\t\t12\t3\t2\ty\t10\t11\t12\t13\t14\t15\tnote\r\n"));
        stats.InitializeNPCGreets(Blob.fromString("h\r\n1\t\"Hi\"\tAgain\r\n\tOrphan\t\r\n"));
        stats.InitializeNPCGroups(Blob.fromString("h\r\n4\t9\r\n"));
        stats.InitializeNPCNews(Blob.fromString("h\r\n0\t\"News\"\r\n"));
        stats.InitializeNPCText(Blob.fromString("h\r\n1\t\"Some text\"\r\n"));
        stats.InitializeNPCTopics(Blob.fromString("h\r\n1\tTopic\r\n"));
        stats.InitializeNPCProfs(Blob.fromString("h\r\nh\r\nh\r\nh\r\n"
                + "1\tSmith\t200\tAct\tBenefit\tJoin\tDismiss\r\n\t\t\t\t\t\t\r\n"));

        NPCData npc = stats.pOriginalNPCData[1];
        assertEquals("Roderick", npc.name);
        assertEquals(7, npc.portraitId);
        assertEquals(HouseId.of(12), npc.house);
        assertEquals(NpcProfession.of(3), npc.profession);
        assertEquals(2, npc.greetingIndex);
        assertTrue(npc.canJoin);
        assertEquals(10, npc.dialogue_1_evt_id);
        assertEquals(15, npc.dialogue_6_evt_id);
        assertEquals("Hi", stats.pNPCGreetings[1].pGreeting1);
        assertEquals("Again", stats.pNPCGreetings[1].pGreeting2);
        assertEquals(9, stats.pOriginalGroups[4]);
        assertEquals("News", stats.pCatchPhrases[0]);
        assertEquals("Some text", NPCStats.pNPCTopics[0].pText);
        assertEquals("Topic", NPCStats.pNPCTopics[1].pTopic);
        NPCProfessionData smith = stats.pProfessions.get(NpcProfession.of(1));
        assertEquals(200, smith.uHirePrice);
        assertEquals("Benefit", smith.pBenefits);
        assertEquals("Act", smith.pActionText);
        assertEquals("Dismiss", smith.pDismissText);
    }

    @Test
    void additionalNpcs() {
        EngineRandom.grng = new SequentialRandomEngine();
        EngineRandom.vrng = new SequentialRandomEngine();
        NPCStats stats = new NPCStats();
        stats.InitializeNPCNames(Blob.fromString("h\r\nBob\tAnn\r\nAlf\t\r\n"));
        stats.InitializeNPCDist(Blob.fromString("h\r\nh\r\nSmith\t3\t1\r\nArmorer\t5\t1\r\n"));
        assertEquals(List.of("Ann"), stats.pNPCNames.get(Sex.SEX_FEMALE));
        assertEquals(8, stats.pProfessionChance.get(MapId.of(1)).total);

        NPCData npc = new NPCData();
        stats.InitializeAdditionalNPCs(npc, MonsterId.MONSTER_FIRST, HouseId.of(12), MapId.of(1));

        assertEquals("Alf", npc.name);
        assertEquals(4, npc.portraitId);
        assertEquals(0, npc.rep);
        assertEquals(NpcProfession.of(2), npc.profession);
        assertEquals(HouseId.of(12), npc.house);
        NPCStats.dword_AE336C_LastMispronouncedNameFirstLetter = -1;
        assertEquals("Bob", stats.sub_495366_MispronounceName('b', Sex.SEX_MALE));
        assertEquals("Alf", stats.sub_495366_MispronounceName('A', Sex.SEX_MALE));
    }

    @Test
    void generatedItems() {
        EngineRandom.grng = new SequentialRandomEngine();
        ItemTable table = new ItemTable();
        ItemData first = table.items.get(ItemId.ITEM_CRUDE_LONGSWORD);
        first.type = ItemType.ITEM_TYPE_SINGLE_HANDED;
        first.skill = Skill.SKILL_SWORD;
        first.uChanceByTreasureLvl.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 10);
        ItemData second = table.items.get(ItemId.of(2));
        second.type = ItemType.ITEM_TYPE_SINGLE_HANDED;
        second.skill = Skill.SKILL_SWORD;
        second.identifyAndRepairDifficulty = 1;
        second.uChanceByTreasureLvl.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 30);
        ItemData wand = table.items.get(ItemId.of(3));
        wand.type = ItemType.ITEM_TYPE_WAND;
        wand.damageMod = 10;
        wand.uChanceByTreasureLvl.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 1);
        ItemData armor = table.items.get(ItemId.of(4));
        armor.type = ItemType.ITEM_TYPE_ARMOUR;
        armor.uChanceByTreasureLvl.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 1);
        Item item = new Item();

        // The pick is weighted, and an unidentifiable item comes out identified.
        table.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, RandomItemType.RANDOM_ITEM_SWORD, item);
        assertEquals(ItemId.ITEM_CRUDE_LONGSWORD, item.itemId);
        assertTrue(item.flags.has(ItemFlag.ITEM_IDENTIFIED));
        EngineRandom.grng.seed(10);
        table.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, RandomItemType.RANDOM_ITEM_SWORD, item);
        assertEquals(ItemId.of(2), item.itemId);
        assertFalse(item.flags.has(ItemFlag.ITEM_IDENTIFIED));

        EngineRandom.grng.seed(0);
        table.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, RandomItemType.RANDOM_ITEM_WAND, item);
        assertEquals(ItemId.of(3), item.itemId);
        assertEquals(13, item.numCharges);
        assertEquals(13, item.maxCharges);

        // Special enchantments of a higher level don't show up at a lower treasure level.
        table.specialEnchantmentChanceForWeapons.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 100);
        table.specialEnchantments.get(ItemEnchantment.of(1)).enchantmentLevel = 3;
        table.specialEnchantments.get(ItemEnchantment.of(1)).chanceByItemType
                .set(ItemType.ITEM_TYPE_SINGLE_HANDED, (byte) 100);
        table.specialEnchantments.get(ItemEnchantment.of(2)).chanceByItemType
                .set(ItemType.ITEM_TYPE_SINGLE_HANDED, (byte) 5);
        table.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, RandomItemType.RANDOM_ITEM_SWORD, item);
        assertEquals(ItemEnchantment.of(2), item.specialEnchantment);

        // Skill enchantments of armsmaster, dodge and unarmed come at half strength.
        table.standardEnchantmentChanceForEquipment.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, 100);
        table.standardEnchantmentChanceSumByItemType.set(ItemType.ITEM_TYPE_ARMOUR, 5);
        table.standardEnchantments.get(Attribute.ATTRIBUTE_SKILL_DODGE).chanceByItemType
                .set(ItemType.ITEM_TYPE_ARMOUR, 5);
        table.standardEnchantmentRangeByTreasureLevel.set(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, Segment.of(5, 5));
        table.generateItem(ItemTreasureLevel.ITEM_TREASURE_LEVEL_3, RandomItemType.RANDOM_ITEM_ARMOR, item);
        assertEquals(Attribute.ATTRIBUTE_SKILL_DODGE, item.standardEnchantment);
        assertEquals(2, item.standardEnchantmentStrength);
    }
}
