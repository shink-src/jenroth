package org.jenroth.scripting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.QuestBit.QBIT_DARK_PATH;
import static org.jenroth.engine.objects.Condition.CONDITION_WEAK;
import static org.jenroth.engine.objects.ItemEnumFunctions.allSpawnableItems;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Skill.SKILL_SWORD;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Time;
import org.jenroth.engine.Party;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.library.random.MersenneTwisterRandomEngine;

class GameBindingsTest {
    private final Party _previousParty = Party.pParty;
    private final ItemTable _previousItemTable = ItemTable.pItemTable;
    private ScriptingFixture _fixture;

    @BeforeEach
    public void setUp() {
        Party.pParty = new Party();
        _fixture = ScriptingFixture.empty();
        _fixture.scripting.addBindings("game", new GameBindings());
        _fixture.run("Game = require 'bindings.game'");
    }

    @AfterEach
    public void tearDown() {
        _fixture.close();
        Party.pParty = _previousParty;
        ItemTable.pItemTable = _previousItemTable;
    }

    @Test
    public void randomItemsRespectTheFilter() {
        List<ItemId> spawnable = new ArrayList<>();
        allSpawnableItems().forEach(spawnable::add);
        ItemId wanted = spawnable.getLast();
        EngineRandom.grng = new MersenneTwisterRandomEngine();

        assertEquals(String.valueOf(wanted.value()),
                _fixture.eval("Game.items.getRandomItem(function (id) return id == " + wanted.value() + " end)"));
        assertEquals("true", _fixture.eval(
                "(function () local id = Game.items.getRandomItem() return id >= " + spawnable.getFirst().value()
                        + " and id <= " + wanted.value() + " end)()"));
    }

    @Test
    public void characterInfoRoundTrips() {
        Party.pParty.pCharacters[1].name = "Roderick";
        Party.pParty.setActiveCharacterIndex(1);

        _fixture.run("Game.party.setCharacterInfo(2, {xp = 100, sp = 3, hp = 10, mana = 5, "
                + "class = Game.ClassType.Lich})");

        assertEquals("4", _fixture.eval("Game.party.getPartySize()"));
        assertEquals("2", _fixture.eval("Game.party.getActiveCharacter()"));
        assertEquals("Roderick 100 3 10 5 true", _fixture.eval(
                "(function () local i = Game.party.getCharacterInfo(2, {'name', 'xp', 'sp', 'hp', 'mana', 'class'}) "
                        + "return table.concat({i.name, i.xp, i.sp, i.hp, i.mana, "
                        + "tostring(i.class == Game.ClassType.Lich)}, ' ') end)()"));
        assertEquals("nil", _fixture.eval("Game.party.getCharacterInfo(5, {'name'})"));
    }

    @Test
    public void conditionsCanBeReadAndCleared() {
        Party.pParty.pCharacters[0].conditions.set(CONDITION_WEAK, Time.fromHours(1));
        String isWeak = "Game.party.getCharacterInfo(1, {'condition'}).condition[Game.CharacterCondition.Weak]";

        assertEquals("true", _fixture.eval(isWeak));
        _fixture.run("Game.party.clearCondition(1, Game.CharacterCondition.Cursed)");
        assertEquals("true", _fixture.eval(isWeak));
        _fixture.run("Game.party.clearCondition(1)");
        assertEquals("nil", _fixture.eval(isWeak));
    }

    @Test
    public void skillsAreSetWhenTheLevelAndMasteryAgree() {
        _fixture.run("Game.party.setCharacterInfo(1, "
                + "{skill = {id = Game.SkillType.Sword, level = 4, mastery = Game.SkillMastery.Expert}})");

        assertEquals("false", _fixture.eval("pcall(Game.party.setCharacterInfo, 1, "
                + "{skill = {id = Game.SkillType.Sword, level = 0, mastery = Game.SkillMastery.Master}})"));
        assertEquals(new CombinedSkillValue(4, MASTERY_EXPERT),
                Party.pParty.pCharacters[0].pActiveSkills.get(SKILL_SWORD));
    }

    @Test
    public void goToScreenSwitchesTheMenu() {
        MenuType saved = GUIWindow.GetCurrentMenuID();
        try {
            _fixture.run("Game.misc.goToScreen(" + MenuType.MENU_CREDITS.value() + ")");
            assertEquals(MenuType.MENU_CREDITS, GUIWindow.GetCurrentMenuID());
        } finally {
            GUIWindow.SetCurrentMenuID(saved);
        }
    }

    @Test
    public void questBitsAreSetAndRead() {
        _fixture.run("Game.party.setQBit(Game.QBits.DarkPath, true)");

        assertTrue(Party.pParty._questBits.test(QBIT_DARK_PATH));
        assertEquals("true", _fixture.eval("Game.party.getQBit(Game.QBits.DarkPath)"));
        assertEquals("false", _fixture.eval("Game.party.getQBit(Game.QBits.LightPath)"));

        _fixture.run("Game.party.setQBit(Game.QBits.DarkPath, false)");

        assertFalse(Party.pParty._questBits.test(QBIT_DARK_PATH));
    }

    @Test
    public void itemsAreListedByIdFromTheItemTable() {
        ItemTable.pItemTable = new ItemTable();
        ItemTable.pItemTable.items.get(ItemId.ITEM_FIRST_VALID).name = "Crude Longsword";
        ItemTable.pItemTable.items.get(ItemId.ITEM_FIRST_VALID).identifyAndRepairDifficulty = 2;
        int first = ItemId.ITEM_FIRST_VALID.value();

        assertEquals("Crude Longsword 2", _fixture.eval(
                "(function () local i = Game.items.getItemInfo(" + first + ") return i.name .. ' ' .. i.level end)()"));
        assertEquals("nil", _fixture.eval("Game.items.getItemInfo(0)"));
        assertEquals("Crude Longsword nil", _fixture.eval(
                "(function () local all = Game.items.allItems() return all[" + first + "] .. ' ' .. tostring(all["
                        + (first + 1) + "]) end)()"));
    }

    @Test
    public void classesLearnOnlyTheirSkills() {
        assertEquals("true", _fixture.eval(
                "Game.misc.canClassLearn(Game.ClassType.Knight, Game.SkillType.Sword)"));
        assertEquals("false", _fixture.eval(
                "Game.misc.canClassLearn(Game.ClassType.Knight, Game.SkillType.Fire)"));
    }
}
