package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.Condition.CONDITION_ERADICATED;
import static org.jenroth.engine.objects.Condition.CONDITION_PETRIFIED;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Skill.SKILL_MERCHANT;
import static org.jenroth.engine.tables.ItemTable.pItemTable;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.NPCStats;

class PriceCalculatorTest {
    private Party _savedParty;
    private OutdoorLocation _savedOutdoor;
    private LevelType _savedLevelType;
    private OeCharacter character;

    @BeforeEach
    void setUp() {
        Engine.engine = new Engine(new GameConfig());
        _savedParty = Party.pParty;
        Party.pParty = new Party();
        NPCStats.pNPCStats = new NPCStats();
        ItemTable.pItemTable = new ItemTable();
        _savedOutdoor = OutdoorLocation.pOutdoor;
        _savedLevelType = LocationFunctions.uCurrentlyLoadedLevelType;
        OutdoorLocation.pOutdoor = new OutdoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_OUTDOOR;
        character = pParty.pCharacters[0];
    }

    @AfterEach
    void tearDown() {
        LocationFunctions.uCurrentlyLoadedLevelType = _savedLevelType;
        OutdoorLocation.pOutdoor = _savedOutdoor;
        ItemTable.pItemTable = null;
        NPCStats.pNPCStats = null;
        Party.pParty = _savedParty;
        Engine.engine = null;
    }

    @Test
    void reputationMattersMoreWithoutMerchantSkill() {
        OutdoorLocation.pOutdoor.ddm.reputation = 10; // Positive reputation is bad.
        assertEquals(-10, PriceCalculator.playerMerchant(character));

        character.setSkillValue(SKILL_MERCHANT, new CombinedSkillValue(5, MASTERY_EXPERT));
        assertEquals(2 * 5 - 10 + 7, PriceCalculator.playerMerchant(character));

        character.setSkillValue(SKILL_MERCHANT, new CombinedSkillValue(1, MASTERY_GRANDMASTER));
        assertEquals(100, PriceCalculator.playerMerchant(character));
    }

    @Test
    void merchantNeverSellsAboveOrBuysBelowValue() {
        pItemTable.items.get(ItemId.ITEM_CRUDE_LONGSWORD).baseValue = 100;
        Item sword = new Item(ItemId.ITEM_CRUDE_LONGSWORD);
        character.setSkillValue(SKILL_MERCHANT, new CombinedSkillValue(1, MASTERY_GRANDMASTER));

        assertEquals(100, PriceCalculator.itemSellingPriceForPlayer(character, sword, 2.0f));
        assertEquals(100, PriceCalculator.itemBuyingPriceForPlayer(character, 100, 2.0f));

        sword.SetBroken();
        assertEquals(1, PriceCalculator.itemSellingPriceForPlayer(character, sword, 2.0f));
    }

    @Test
    void templeChargesByHowLongTheConditionLasted() {
        pParty.playing_time = Time.fromHours(1);
        character.conditions.set(CONDITION_PETRIFIED, pParty.GetPlayingTime());
        assertEquals(5 * 3, PriceCalculator.templeHealingCostForPlayer(character, 3.0f));

        character.conditions.set(CONDITION_ERADICATED, pParty.GetPlayingTime());
        pParty.playing_time = pParty.playing_time.plus(Duration.fromDays(3));
        assertEquals(10 * 4 * 3, PriceCalculator.templeHealingCostForPlayer(character, 3.0f));
    }
}
