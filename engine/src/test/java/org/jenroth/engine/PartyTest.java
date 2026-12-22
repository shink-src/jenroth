package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.PartyAction.PARTY_INVALID;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_SPEED;
import static org.jenroth.engine.objects.Condition.CONDITION_DEAD;
import static org.jenroth.engine.objects.Condition.CONDITION_POISON_WEAK;
import static org.jenroth.engine.objects.Condition.CONDITION_UNCONSCIOUS;
import static org.jenroth.engine.objects.ItemId.ITEM_NULL;
import static org.jenroth.engine.objects.ItemId.ITEM_RED_APPLE;
import static org.jenroth.engine.objects.NpcProfession.NPC_PROFESSION_FACTOR;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.PortraitFrameTable;
import org.jenroth.io.Mouse;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.media.audio.AudioPlayer;

class PartyTest {
    private Party _savedParty;
    private AudioPlayer _savedAudioPlayer;
    private RandomEngine _savedVrng;

    @BeforeEach
    void setUp() {
        _savedParty = Party.pParty;
        Party.pParty = new Party();
        _savedAudioPlayer = AudioPlayer.pAudioPlayer;
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        _savedVrng = EngineRandom.vrng;
        EngineRandom.vrng = new SequentialRandomEngine();
    }

    @AfterEach
    void tearDown() {
        ItemTable.pItemTable = null;
        NPCStats.pNPCStats = null;
        PortraitFrameTable.pPortraitFrameTable = null;
        Localization.localization = null;
        Engine.engine = null;
        Mouse.mouse = null;
        EngineRandom.vrng = _savedVrng;
        AudioPlayer.pAudioPlayer = _savedAudioPlayer;
        Party.pParty = _savedParty;
    }

    @Test
    void actionQueueIsFirstInFirstOutAndDropsOverflow() {
        ActionQueue queue = new ActionQueue();
        PartyAction first = PartyAction.of(1);
        PartyAction second = PartyAction.of(2);
        queue.Add(first);
        for (int i = 0; i < 40; i++)
            queue.Add(second);

        assertEquals(30, queue.uNumActions);
        assertEquals(first, queue.Next());
        assertEquals(second, queue.Next());
        queue.Reset();
        assertEquals(PARTY_INVALID, queue.Next());
    }

    @Test
    void nextActiveCharacterIsTheOneThatCanActAndHasRecovered() {
        Party party = Party.pParty;
        party.pCharacters[2]._statBonuses.set(ATTRIBUTE_SPEED, 10);

        party.switchToNextActiveCharacter();
        assertEquals(2, party.activeCharacterIndex()); // Fastest one goes first.

        party.pCharacters[2].timeToRecovery = Duration.fromTicks(100);
        party.switchToNextActiveCharacter();
        assertEquals(1, party.activeCharacterIndex());

        party.switchToNextActiveCharacter();
        assertEquals(1, party.activeCharacterIndex()); // Still able to act, so it stays.

        for (int i = 0; i < 4; i++)
            party.pCharacters[i].conditions.set(CONDITION_DEAD, Time.fromHours(1));
        party.switchToNextActiveCharacter();
        assertFalse(party.hasActiveCharacter());
    }

    @Test
    void restingWakesAndHealsEveryoneButTheDead() {
        Engine.engine = new Engine(new GameConfig());
        NPCStats.pNPCStats = new NPCStats();
        PortraitFrameTable.pPortraitFrameTable = new PortraitFrameTable();
        Party party = Party.pParty;
        party.pCharacters[0].conditions.set(CONDITION_DEAD, Time.fromHours(1));
        party.pCharacters[1].conditions.set(CONDITION_UNCONSCIOUS, Time.fromHours(1));
        party.pCharacters[2].conditions.set(CONDITION_POISON_WEAK, Time.fromHours(1));
        for (OeCharacter character : party.pCharacters)
            character.health = 1;

        party.restAndHeal();

        assertEquals(1, party.pCharacters[0].health);
        assertFalse(party.pCharacters[1].conditions.has(CONDITION_UNCONSCIOUS));
        assertEquals(party.pCharacters[1].GetMaxHealth(), party.pCharacters[1].health);
        assertEquals(party.pCharacters[2].GetMaxHealth() / 2, party.pCharacters[2].health);
    }

    @Test
    void newItemsGoToTheActiveCharacterFirstAndWrapAround() {
        ItemTable.pItemTable = new ItemTable();
        pItemTable.items.get(ITEM_RED_APPLE).iconName = "apple";
        pItemTable.itemSizes.set(ITEM_RED_APPLE, new Sizei(14, 9)); // One apple fills the whole backpack.
        Party party = Party.pParty;
        party.setActiveCharacterIndex(3);

        for (int expected : new int[] {3, 0, 1, 2}) {
            assertTrue(party.addItemToParty(new Item(ITEM_RED_APPLE), true));
            assertEquals(1, party.pCharacters[expected].inventory.size());
        }
        assertFalse(party.addItemToParty(new Item(ITEM_RED_APPLE), true));
    }

    @Test
    void takingTheHeldItemEmptiesTheCursor() {
        Mouse.mouse = new Mouse();
        Mouse.mouse.pickedItemOffset = new Vec2i(-32, -64);
        Party party = Party.pParty;
        party.pPickedItem.itemId = ITEM_RED_APPLE;

        assertEquals(ITEM_RED_APPLE, party.takeHoldingItem().itemId);

        assertEquals(ITEM_NULL, party.pPickedItem.itemId);
        assertEquals(new Vec2i(), Mouse.mouse.pickedItemOffset);
    }

    @Test
    void factorRaisesFoundGoldAndTakesHisCut() {
        Engine.engine = new Engine(new GameConfig());
        NPCStats.pNPCStats = new NPCStats();
        Localization.localization = new Localization();
        pNPCStats.pProfessions.get(NPC_PROFESSION_FACTOR).uHirePrice = 1000;
        Party party = Party.pParty;
        party.pHirelings[0].name = "Bob";
        party.pHirelings[0].profession = NPC_PROFESSION_FACTOR;

        party.partyFindsGold(1000, GoldReceivePolicy.GOLD_RECEIVE_SHARE);

        assertEquals(1100 - 110, party.GetGold()); // 10% on top, of which a tenth goes to the factor.
    }
}
