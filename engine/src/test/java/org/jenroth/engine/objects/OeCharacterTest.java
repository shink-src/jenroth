package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Mm7_data.skills_max_level;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_ENDURANCE;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_MIGHT;
import static org.jenroth.engine.objects.Condition.CONDITION_DEAD;
import static org.jenroth.engine.objects.Condition.CONDITION_UNCONSCIOUS;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_NOVICE;
import static org.jenroth.engine.objects.Skill.SKILL_STEALING;
import static org.jenroth.engine.objects.Skill.SKILL_SWORD;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.ItemTable.pItemTable;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.Engine;
import org.jenroth.engine.Party;
import org.jenroth.engine.data.PortraitFrameData;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.PortraitFrameTable;
import org.jenroth.io.Mouse;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.NotPortedException;

class OeCharacterTest {
    private Party _savedParty;
    private AudioPlayer _savedAudioPlayer;
    private RandomEngine _savedGrng;
    private RandomEngine _savedVrng;
    private OeCharacter character;

    @BeforeEach
    void setUp() {
        Engine.engine = new Engine(new GameConfig());
        Engine.engine.config.settings.VoiceLevel.setValue(0); // Speech samples aren't loaded.
        _savedParty = Party.pParty;
        Party.pParty = new Party();
        Party.pParty.playing_time = Time.fromHours(1); // Conditions set at time zero don't count.
        _savedAudioPlayer = AudioPlayer.pAudioPlayer;
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        _savedGrng = EngineRandom.grng;
        _savedVrng = EngineRandom.vrng;
        EngineRandom.grng = new SequentialRandomEngine();
        EngineRandom.vrng = new SequentialRandomEngine();
        NPCStats.pNPCStats = new NPCStats();
        ItemTable.pItemTable = new ItemTable();
        PortraitFrameTable.pPortraitFrameTable = allPortraits();
        character = pParty.pCharacters[0];
        Mouse.mouse = new Mouse();
    }

    @AfterEach
    void tearDown() {
        Mouse.mouse = null;
        PortraitFrameTable.pPortraitFrameTable = null;
        ItemTable.pItemTable = null;
        NPCStats.pNPCStats = null;
        EngineRandom.grng = _savedGrng;
        EngineRandom.vrng = _savedVrng;
        AudioPlayer.pAudioPlayer = _savedAudioPlayer;
        Party.pParty = _savedParty;
        Engine.engine = null;
    }

    private static PortraitFrameTable allPortraits() {
        // Index 0 means "no such animation", so it gets a dummy frame.
        PortraitFrameTable result = new PortraitFrameTable();
        result.pFrames.add(new PortraitFrameData());
        for (PortraitId portrait : PortraitId.values()) {
            PortraitFrameData frame = new PortraitFrameData();
            frame.portrait = portrait;
            frame.animationLength = Duration.fromTicks(8);
            result.pFrames.add(frame);
        }
        return result;
    }

    @Test
    void damageKnocksOutThenKillsAndBreaksArmor() {
        character._stats.set(ATTRIBUTE_ENDURANCE, 10);
        character.health = 5;
        InventoryEntry armor =
                character.inventory.equip(ItemSlot.ITEM_SLOT_ARMOUR, new Item(ItemId.ITEM_LEATHER_ARMOR));

        assertEquals(10, character.receiveDamage(10, DamageType.DAMAGE_PHYSICAL));
        assertEquals(-5, character.health);
        assertTrue(character.conditions.has(CONDITION_UNCONSCIOUS));
        assertFalse(character.conditions.has(CONDITION_DEAD));
        assertFalse(armor.get().IsBroken());

        character.receiveDamage(10, DamageType.DAMAGE_PHYSICAL);
        assertTrue(character.conditions.has(CONDITION_DEAD));
        assertTrue(armor.get().IsBroken());
    }

    @Test
    void brokenItemsAreNotWorn() {
        pItemTable.items.get(ItemId.ITEM_CRUDE_LONGSWORD).type = ItemType.ITEM_TYPE_SINGLE_HANDED;
        InventoryEntry sword =
                character.inventory.equip(ItemSlot.ITEM_SLOT_MAIN_HAND, new Item(ItemId.ITEM_CRUDE_LONGSWORD));
        assertTrue(character.wearsItem(ItemId.ITEM_CRUDE_LONGSWORD));

        sword.get().SetBroken();
        assertFalse(character.wearsItem(ItemId.ITEM_CRUDE_LONGSWORD));
    }

    @Test
    void skillsFromEventsStopAtTheCapAndKeepTheHigherMastery() {
        character.setSkillValue(SKILL_SWORD, new CombinedSkillValue(3, MASTERY_NOVICE));
        character.AddSkillByEvent(SKILL_SWORD, 100, MASTERY_EXPERT);
        assertEquals(new CombinedSkillValue(skills_max_level.get(SKILL_SWORD), MASTERY_EXPERT),
                character.getSkillValue(SKILL_SWORD));

        character.AddSkillByEvent(SKILL_SWORD, 0, MASTERY_NOVICE);
        assertEquals(MASTERY_EXPERT, character.getSkillValue(SKILL_SWORD).mastery());
    }

    @Test
    void regenerationStacksOnlyIfConfigured() {
        character.uLevel = 10;
        RegenData regen = new RegenData();
        regen.hpRegen = 1;
        regen.hpSpellRegen = 5;

        for (boolean stacking : new boolean[] {true, false}) {
            Engine.engine.config.gameplay.RegenStacking.setValue(stacking);
            character.health = 1;
            character.tickRegeneration(2, regen);
            assertEquals(stacking ? 13 : 11, character.health);
        }
    }

    @Test
    void regenerationKeepsOverflowOnlyIfConfigured() {
        RegenData regen = new RegenData();
        regen.hpRegen = 1;
        int overflow = character.GetMaxHealth() + 50;

        for (boolean keeps : new boolean[] {true, false}) {
            Engine.engine.config.gameplay.RegenKeepsOverflow.setValue(keeps);
            character.health = overflow;
            character.tickRegeneration(1, regen);
            assertEquals(keeps ? overflow : character.GetMaxHealth(), character.health);
        }
    }

    @Test
    void shopTheftSucceedsUnlessTheFineOutgrowsTheThief() {
        character.setSkillValue(SKILL_STEALING, new CombinedSkillValue(60, MASTERY_GRANDMASTER));
        pItemTable.items.get(ItemId.ITEM_CRUDE_LONGSWORD).baseValue = 1;

        for (int reputation : new int[] {0, 10000}) {
            grng.seed(10); // The first roll after this seed isn't an automatic failure.
            OeCharacter.StealFromShopResult result =
                    character.StealFromShop(new Item(ItemId.ITEM_CRUDE_LONGSWORD), 0, reputation, 0);
            assertEquals(reputation == 0 ? 2 : 0, result.result());
        }
    }

    @Test
    void purePotionsWorkOnce() {
        int might = character._stats.get(ATTRIBUTE_MIGHT);
        pItemTable.items.get(ItemId.ITEM_POTION_PURE_MIGHT).type = ItemType.ITEM_TYPE_POTION;

        for (int i = 0; i < 2; i++) {
            pParty.pPickedItem.itemId = ItemId.ITEM_POTION_PURE_MIGHT;
            character.useItem(0, false);
        }

        assertEquals(might + 50, character._stats.get(ATTRIBUTE_MIGHT));
    }
}
