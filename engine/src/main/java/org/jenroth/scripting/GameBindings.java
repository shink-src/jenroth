package org.jenroth.scripting;

import static org.jenroth.engine.Mm7_data.skillMaxMasteryPerClass;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.engine.objects.CharacterEnumFunctions.allConditions;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.ItemEnumFunctions.allSpawnableItems;
import static org.jenroth.engine.objects.ItemId.ITEM_FIRST_VALID;
import static org.jenroth.engine.objects.ItemId.ITEM_LAST_VALID;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.scripting.LuaHelpers.checkBoolean;
import static org.jenroth.scripting.LuaHelpers.checkInteger;
import static org.jenroth.scripting.LuaHelpers.checkTable;
import static org.jenroth.scripting.LuaHelpers.setEnum;
import static org.jenroth.scripting.LuaHelpers.setFunction;
import static org.jenroth.scripting.LuaHelpers.setInteger;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.utility.OeException;

import party.iroiro.luajava.Lua;

/** {@code require "bindings.game"}. */
public final class GameBindings implements IBindings {
    private static final LuaItemQueryTable<OeCharacter> CHARACTER_INFO = createCharacterInfoQueryTable();

    @Override
    public void createBindingTable(Lua lua) {
        lua.newTable();
        registerMiscBindings(lua);
        registerPartyBindings(lua);
        registerItemBindings(lua);
        registerEnums(lua);
        registerFunctions(lua);
    }

    private void registerMiscBindings(Lua lua) {
        lua.newTable();
        setFunction(lua, "goToScreen", state -> {
            GUIWindow.SetCurrentMenuID(MenuType.of((int) checkInteger(state, 1)));
            return 0;
        });
        setFunction(lua, "canClassLearn", state -> {
            CharacterClass classType = CharacterClass.of((int) checkInteger(state, 1));
            Skill skill = Skill.of((int) checkInteger(state, 2));
            state.push(skillMaxMasteryPerClass.get(classType).get(skill).value() > MASTERY_NONE.value());
            return 1;
        });
        lua.setField(-2, "misc");
    }

    private void registerPartyBindings(Lua lua) {
        lua.newTable();
        setFunction(lua, "getGold", state -> {
            state.push(pParty.GetGold());
            return 1;
        });
        setFunction(lua, "setGold", state -> {
            pParty.SetGold((int) checkInteger(state, 1));
            return 0;
        });
        setFunction(lua, "getFood", state -> {
            state.push(pParty.GetFood());
            return 1;
        });
        setFunction(lua, "setFood", state -> {
            pParty.SetFood((int) checkInteger(state, 1));
            return 0;
        });
        setFunction(lua, "getAlignment", state -> {
            state.push(pParty.alignment.value());
            return 1;
        });
        setFunction(lua, "setAlignment", state -> {
            pParty.alignment = PartyAlignment.of((int) checkInteger(state, 1));
            GUIWindow.SetUserInterface(pParty.alignment);
            return 0;
        });
        setFunction(lua, "givePartyXp", state -> {
            pParty.GivePartyExp((int) checkInteger(state, 1));
            return 0;
        });
        setFunction(lua, "getPartySize", state -> {
            state.push(pParty.pCharacters.length);
            return 1;
        });
        setFunction(lua, "getActiveCharacter", state -> {
            // Lua side counts characters from 1.
            state.push(pParty.hasActiveCharacter() ? pParty.activeCharacterIndex() + 1 : 0);
            return 1;
        });
        setFunction(lua, "getCharacterInfo", state -> {
            OeCharacter character = checkCharacter(state, 1);
            if (character != null)
                CHARACTER_INFO.createTable(state, character, toQueryTable(state, 2));
            else
                state.pushNil();
            return 1;
        });
        setFunction(lua, "setCharacterInfo", state -> {
            OeCharacter character = checkCharacter(state, 1);
            if (character != null) {
                checkTable(state, 2);
                state.pushNil();
                while (state.next(2) != 0) {
                    // toString converts number keys in place, which breaks next.
                    state.pushValue(-2);
                    String key = state.toString(-1);
                    state.pop(1);
                    setCharacterProperty(state, character, key);
                    state.pop(1);
                }
            }
            return 0;
        });
        setFunction(lua, "addItemToInventory", state -> {
            OeCharacter character = checkCharacter(state, 1);
            ItemId itemId = ItemId.of((int) checkInteger(state, 2));
            state.push(character != null && character.inventory.tryAdd(new Item(itemId)).isValid());
            return 1;
        });
        setFunction(lua, "addCustomItemToInventory", state -> {
            OeCharacter character = checkCharacter(state, 1);
            checkTable(state, 2);
            Item item = new Item();
            integerField(state, 2, "id").ifPresent(id -> item.itemId = ItemId.of(id));
            integerField(state, 2, "holder").ifPresent(holder -> item.lichJarCharacterIndex = holder - 1);
            state.push(character != null && character.inventory.tryAdd(item).isValid());
            return 1;
        });
        setFunction(lua, "playAllCharactersAwardSound", state -> {
            for (OeCharacter character : pParty.pCharacters)
                character.PlayAwardSound_Anim();
            return 0;
        });
        setFunction(lua, "playCharacterAwardSound", state -> {
            OeCharacter character = checkCharacter(state, 1);
            if (character != null)
                character.PlayAwardSound_Anim();
            return 0;
        });
        setFunction(lua, "clearCondition", state -> {
            OeCharacter character = checkCharacter(state, 1);
            if (character != null) {
                if (state.getTop() >= 2 && state.type(2) != Lua.LuaType.NIL) {
                    character.resetCondition(Condition.of((int) checkInteger(state, 2)));
                } else {
                    character.resetAllConditions();
                }
            }
            return 0;
        });
        setFunction(lua, "getQBit", state -> {
            state.push(pParty._questBits.test(QuestBit.of((int) checkInteger(state, 1))));
            return 1;
        });
        setFunction(lua, "setQBit", state -> {
            pParty._questBits.set(QuestBit.of((int) checkInteger(state, 1)), checkBoolean(state, 2));
            return 0;
        });
        lua.setField(-2, "party");
    }

    private void registerItemBindings(Lua lua) {
        lua.newTable();
        setFunction(lua, "getItemInfo", state -> {
            long itemId = checkInteger(state, 1);
            if (itemId >= ITEM_FIRST_VALID.value() && itemId <= ITEM_LAST_VALID.value()) {
                ItemData itemDesc = pItemTable.items.get(ItemId.of((int) itemId));
                state.newTable();
                state.push(itemDesc.name);
                state.setField(-2, "name");
                setInteger(state, "level", itemDesc.identifyAndRepairDifficulty);
            } else {
                state.pushNil();
            }
            return 1;
        });
        // Keyed by item id and not by name, because item names are localized and several items share one - both lich
        // jars are called "Lich Jar".
        setFunction(lua, "allItems", state -> {
            state.newTable();
            for (ItemId itemId : pItemTable.items.indices()) {
                String name = pItemTable.items.get(itemId).name;
                if (!name.isEmpty()) {
                    state.push(name);
                    state.rawSetI(-2, itemId.value());
                }
            }
            return 1;
        });

        // getRandomItem accepts an optional filter function to exclude some items from the randomization.
        setFunction(lua, "getRandomItem", state -> {
            ItemId result;
            if (state.getTop() >= 1 && state.isFunction(1)) {
                List<ItemId> filtered = new ArrayList<>();
                for (ItemId itemId : allSpawnableItems()) {
                    state.pushValue(1);
                    state.push(itemId.value());
                    state.pCall(1, 1);
                    if (state.toBoolean(-1))
                        filtered.add(itemId);
                    state.pop(1);
                }
                result = grng.randomSample(filtered);
            } else {
                result = grng.randomSample(allSpawnableItems());
            }
            state.push(result.value());
            return 1;
        });
        lua.setField(-2, "items");
    }

    private void registerEnums(Lua lua) {
        setEnum(lua, "PartyAlignment",
                "Good", PartyAlignment.PartyAlignment_Good,
                "Neutral", PartyAlignment.PartyAlignment_Neutral,
                "Evil", PartyAlignment.PartyAlignment_Evil);

        setEnum(lua, "CharacterCondition",
                "Cursed", CONDITION_CURSED,
                "Weak", CONDITION_WEAK,
                "Sleep", CONDITION_SLEEP,
                "Fear", CONDITION_FEAR,
                "Drunk", CONDITION_DRUNK,
                "Insane", CONDITION_INSANE,
                "Poison_weak", CONDITION_POISON_WEAK,
                "Disease_weak", CONDITION_DISEASE_WEAK,
                "Poison_medium", CONDITION_POISON_MEDIUM,
                "Disease_medium", CONDITION_DISEASE_MEDIUM,
                "Poison_severe", CONDITION_POISON_SEVERE,
                "Disease_severe", CONDITION_DISEASE_SEVERE,
                "Paralyzed", CONDITION_PARALYZED,
                "Unconscious", CONDITION_UNCONSCIOUS,
                "Dead", CONDITION_DEAD,
                "Petriefied", CONDITION_PETRIFIED,
                "Eradicated", CONDITION_ERADICATED,
                "Zombie", CONDITION_ZOMBIE,
                "Good", CONDITION_GOOD);

        setEnum(lua, "SkillType",
                "Staff", SKILL_STAFF,
                "Sword", SKILL_SWORD,
                "Dagger", SKILL_DAGGER,
                "Axe", SKILL_AXE,
                "Spear", SKILL_SPEAR,
                "Bow", SKILL_BOW,
                "Mace", SKILL_MACE,
                "Blaster", SKILL_BLASTER,
                "Shield", SKILL_SHIELD,
                "Leather", SKILL_LEATHER,
                "Chain", SKILL_CHAIN,
                "Plate", SKILL_PLATE,
                "Fire", SKILL_FIRE,
                "Air", SKILL_AIR,
                "Water", SKILL_WATER,
                "Earth", SKILL_EARTH,
                "Spirit", SKILL_SPIRIT,
                "Mind", SKILL_MIND,
                "Body", SKILL_BODY,
                "Light", SKILL_LIGHT,
                "Dark", SKILL_DARK,
                "Item_ID", SKILL_ITEM_ID,
                "Merchant", SKILL_MERCHANT,
                "Repair", SKILL_REPAIR,
                "Bodybuilding", SKILL_BODYBUILDING,
                "Meditation", SKILL_MEDITATION,
                "Perception", SKILL_PERCEPTION,
                "Diplomacy", SKILL_DIPLOMACY,
                "Thievery", SKILL_THIEVERY,
                "Trap_Disarm", SKILL_TRAP_DISARM,
                "Dodge", SKILL_DODGE,
                "Unarmed", SKILL_UNARMED,
                "Monster_ID", SKILL_MONSTER_ID,
                "Armsmaster", SKILL_ARMSMASTER,
                "Stealing", SKILL_STEALING,
                "Alchemy", SKILL_ALCHEMY,
                "Learning", SKILL_LEARNING,
                "Club", SKILL_CLUB,
                "Misc", SKILL_MISC);

        setEnum(lua, "SkillMastery",
                "None", MASTERY_NONE,
                "Novice", MASTERY_NOVICE,
                "Expert", MASTERY_EXPERT,
                "Master", MASTERY_MASTER,
                "Grandmaster", MASTERY_GRANDMASTER);

        setEnum(lua, "ClassType",
                "Knight", CLASS_KNIGHT,
                "Cavalier", CLASS_CAVALIER,
                "Champion", CLASS_CHAMPION,
                "BlackKnight", CLASS_BLACK_KNIGHT,
                "Thief", CLASS_THIEF,
                "Rogue", CLASS_ROGUE,
                "Spy", CLASS_SPY,
                "Assassin", CLASS_ASSASSIN,
                "Monk", CLASS_MONK,
                "Initiate", CLASS_INITIATE,
                "Master", CLASS_MASTER,
                "Ninja", CLASS_NINJA,
                "Paladin", CLASS_PALADIN,
                "Crusader", CLASS_CRUSADER,
                "Hero", CLASS_HERO,
                "Villain", CLASS_VILLIAN,
                "Archer", CLASS_ARCHER,
                "WarriorMage", CLASS_WARRIOR_MAGE,
                "MasterArcher", CLASS_MASTER_ARCHER,
                "Sniper", CLASS_SNIPER,
                "Ranger", CLASS_RANGER,
                "Hunter", CLASS_HUNTER,
                "RangerLord", CLASS_RANGER_LORD,
                "BountyHunter", CLASS_BOUNTY_HUNTER,
                "Cleric", CLASS_CLERIC,
                "Priest", CLASS_PRIEST,
                "PriestOfSun", CLASS_PRIEST_OF_SUN,
                "PriestOfMoon", CLASS_PRIEST_OF_MOON,
                "Druid", CLASS_DRUID,
                "GreatDruid", CLASS_GREAT_DRUID,
                "ArchDruid", CLASS_ARCH_DRUID,
                "Warlock", CLASS_WARLOCK,
                "Sorcerer", CLASS_SORCERER,
                "Wizard", CLASS_WIZARD,
                "Archmage", CLASS_ARCHAMGE,
                "Lich", CLASS_LICH);

        setEnum(lua, "QBits",
                "DarkPath", QuestBit.QBIT_DARK_PATH,
                "LightPath", QuestBit.QBIT_LIGHT_PATH);

        // Item names are localized and not unique, so they can't be used as enum keys. Scripts that need a specific
        // item go through this enum, everything else goes through `items.allItems`.
        setEnum(lua, "ItemType",
                "LichJarFull", ItemId.ITEM_QUEST_LICH_JAR_FULL);
    }

    private void registerFunctions(Lua lua) {
        setFunction(lua, "debugCallback", state -> 0); // Do nothing. You can write your code here.
    }

    /**
     * @param lua                           Lua state.
     * @param index                         Stack index of the 1-based character index.
     * @return                              The character, or {@code null}, with a warning, if the index is out of
     *                                      range.
     */
    private static OeCharacter checkCharacter(Lua lua, int index) {
        long characterIndex = checkInteger(lua, index) - 1;
        if (characterIndex >= 0 && characterIndex < pParty.pCharacters.length)
            return pParty.pCharacters[(int) characterIndex];

        MM_WARNING("Invalid character index. Asked for: {} but the party size is: {}", characterIndex,
                pParty.pCharacters.length);
        return null;
    }

    private static List<String> toQueryTable(Lua lua, int index) {
        List<String> result = new ArrayList<>();
        if (lua.isTable(index)) {
            int length = lua.rawLength(index);
            for (int i = 1; i <= length; i++) {
                lua.rawGetI(index, i);
                result.add(lua.toString(-1));
                lua.pop(1);
            }
        }
        return result;
    }

    /**
     * @param lua                           Lua state.
     * @param table                         Stack index of the table.
     * @param name                          Name of the field.
     * @return                              The field, or an empty value if it's not a number.
     */
    private static OptionalInt integerField(Lua lua, int table, String name) {
        lua.getField(table, name);
        OptionalInt result = lua.type(-1) == Lua.LuaType.NUMBER
                ? OptionalInt.of((int) lua.toNumber(-1))
                : OptionalInt.empty();
        lua.pop(1);
        return result;
    }

    /** Sets the property {@code key} of the character to the value on top of the stack. */
    private static void setCharacterProperty(Lua lua, OeCharacter character, String key) {
        int value = lua.getTop();
        switch (key) {
            case "xp" -> character.experience = (int) checkInteger(lua, value);
            case "sp" -> character.uSkillPoints = (int) checkInteger(lua, value);
            case "hp" -> character.health = (int) checkInteger(lua, value);
            case "mana" -> character.mana = (int) checkInteger(lua, value);
            case "class" -> character.classType = CharacterClass.of((int) checkInteger(lua, value));
            case "condition" -> {
                Condition condition = Condition.of((int) checkInteger(lua, value));
                if (condition != CONDITION_ZOMBIE || character.classType != CLASS_LICH)
                    character.SetCondition(condition, 0);
            }
            case "skill" -> setCharacterSkill(lua, character, value);
            default -> throw new OeException("Invalid key for set_character_info. Used key: {}", key);
        }
    }

    private static void setCharacterSkill(Lua lua, OeCharacter character, int table) {
        checkTable(lua, table);
        Skill skill = Skill.of(integerField(lua, table, "id")
                .orElseThrow(() -> new OeException("Skill id is missing")));
        OptionalInt level = integerField(lua, table, "level");
        OptionalInt mastery = integerField(lua, table, "mastery");

        int newLevel = level.isPresent() ? level.getAsInt() : character.getActualSkillValue(skill).level();
        Mastery newMastery = mastery.isPresent()
                ? Mastery.of(mastery.getAsInt())
                : character.getActualSkillValue(skill).mastery();

        if (!CombinedSkillValue.isValid(newLevel, newMastery))
            throw new OeException("Invalid skill-mastery pair '{} {}'", newLevel, newMastery.value());

        character.setSkillValue(skill, new CombinedSkillValue(newLevel, newMastery));
    }

    private static LuaItemQueryTable<OeCharacter> createCharacterInfoQueryTable() {
        LuaItemQueryTable<OeCharacter> result = new LuaItemQueryTable<>();
        result.add("name", (lua, character) -> lua.push(character.name));
        result.add("xp", (lua, character) -> lua.push(character.experience));
        result.add("sp", (lua, character) -> lua.push(character.uSkillPoints));
        result.add("mana", (lua, character) -> lua.push(character.GetMana()));
        result.add("maxMana", (lua, character) -> lua.push(character.GetMaxMana()));
        result.add("hp", (lua, character) -> lua.push(character.GetHealth()));
        result.add("maxHp", (lua, character) -> lua.push(character.GetMaxHealth()));
        result.add("condition", GameBindings::pushConditionTable);
        result.add("skills", GameBindings::pushSkillsTable);
        result.add("class", (lua, character) -> lua.push(character.classType.value()));
        return result;
    }

    private static void pushConditionTable(Lua lua, OeCharacter character) {
        lua.newTable();
        for (Condition condition : allConditions()) {
            if (character.conditions.has(condition)) {
                lua.push(true);
                lua.rawSetI(-2, condition.value());
            }
        }
    }

    private static void pushSkillsTable(Lua lua, OeCharacter character) {
        lua.newTable();
        for (Skill skill : character.pActiveSkills.indices()) {
            if (character.HasSkill(skill)) {
                CombinedSkillValue value = character.getActualSkillValue(skill);
                lua.newTable();
                setInteger(lua, "level", value.level());
                setInteger(lua, "mastery", value.mastery().value());
                lua.rawSetI(-2, skill.value());
            }
        }
    }
}
