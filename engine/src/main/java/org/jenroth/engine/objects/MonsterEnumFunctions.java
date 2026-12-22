package org.jenroth.engine.objects;

import static org.jenroth.engine.data.HouseId.HOUSE_FIRST_TOWN_HALL;
import static org.jenroth.engine.data.HouseId.HOUSE_LAST_TOWN_HALL;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.MonsterAttackPreference.*;
import static org.jenroth.engine.objects.MonsterSupertype.*;
import static org.jenroth.engine.objects.MonsterType.*;
import static org.jenroth.engine.objects.Race.*;
import static org.jenroth.engine.objects.Sex.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jenroth.engine.data.HouseId;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class MonsterEnumFunctions {
    private record MonsterTypeData(Sex sex, Race race, boolean appearsInArena) {
    }

    // TODO(captainurist): a bit weird that all the monsters belong to RACE_HUMAN.
    private static final IndexedArray<MonsterType, MonsterTypeData> dataByMonsterType =
            IndexedArray.<MonsterType, MonsterTypeData>builder(Segment.of(MONSTER_TYPE_FIRST, MONSTER_TYPE_LAST))
                    .put(MONSTER_TYPE_ANGEL,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ARCHER,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_BAT,                     new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_BEHEMOTH,                new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_BEHOLDER,                new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_CLERIC_MOON,             new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_CLERIC_SUN,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_DEVIL,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_DRAGON,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_DRAGONFLY,               new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_DWARF,                   new MonsterTypeData(SEX_MALE,   RACE_DWARF,  true))
                    .put(MONSTER_TYPE_ELEMENTAL_AIR,           new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ELEMENTAL_EARTH,         new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ELEMENTAL_FIRE,          new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ELEMENTAL_LIGHT,         new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ELEMENTAL_WATER,         new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ELF_ARCHER,              new MonsterTypeData(SEX_MALE,   RACE_ELF,    true))
                    .put(MONSTER_TYPE_ELF_SPEARMAN,            new MonsterTypeData(SEX_MALE,   RACE_ELF,    true))
                    .put(MONSTER_TYPE_FIGHTER_CHAIN,           new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_FIGHTER_LEATHER,         new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_FIGHTER_PLATE,           new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GARGOYLE,                new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GENIE,                   new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GHOST,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GOBLIN, // Was RACE_HUMAN in original binary.
                            new MonsterTypeData(SEX_MALE, RACE_GOBLIN, true))
                    .put(MONSTER_TYPE_GOG,                     new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GOLEM,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GRIFFIN,                 new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_HARPY,                   new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_HYDRA,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_LICH,                    new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_MAGE,                    new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_MANTICORE,               new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_MEDUSA,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_MINOTAUR,                new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_MONK,                    new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_NECROMANCER,             new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_OOZE,                    new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_A,  new MonsterTypeData(SEX_FEMALE, RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_B,  new MonsterTypeData(SEX_FEMALE, RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_C,  new MonsterTypeData(SEX_FEMALE, RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_A,    new MonsterTypeData(SEX_MALE,   RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_B,    new MonsterTypeData(SEX_MALE,   RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_C,    new MonsterTypeData(SEX_MALE,   RACE_DWARF,  false))
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_A,    new MonsterTypeData(SEX_FEMALE, RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_B,    new MonsterTypeData(SEX_FEMALE, RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_C,    new MonsterTypeData(SEX_FEMALE, RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_A,      new MonsterTypeData(SEX_MALE,   RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_B,      new MonsterTypeData(SEX_MALE,   RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_C,      new MonsterTypeData(SEX_MALE,   RACE_ELF,    false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_A, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_B, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_C, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_A,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_B,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_C,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_A,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_B,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_C,   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_A, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_B, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_C, new MonsterTypeData(SEX_FEMALE, RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_RAT,                     new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ROBOT,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ROC,                     new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_SEA_MONSTER,             new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_SKELETON_WARRIOR,        new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_SPIDER,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_SWORDSMAN,               new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_THIEF,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_TITAN,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_TROGLODYTE,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_VAMPIRE,                 new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_WARLOCK,                 new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_WIGHT,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_WYVERN,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_ZOMBIE,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_A, new MonsterTypeData(SEX_FEMALE, RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_B, new MonsterTypeData(SEX_FEMALE, RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_C, new MonsterTypeData(SEX_FEMALE, RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_A,   new MonsterTypeData(SEX_MALE,   RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_B,   new MonsterTypeData(SEX_MALE,   RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_C,   new MonsterTypeData(SEX_MALE,   RACE_GOBLIN, false))
                    .put(MONSTER_TYPE_TROLL,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_TREANT,                  new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))
                    .put(MONSTER_TYPE_GHOUL,                   new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  true))

                    // OE addition, these weren't in the original data tables:
                    .put(MONSTER_TYPE_BLASTERGUY,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_ULTRA_DRAGON,            new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_UNUSED_CAT,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_UNUSED_CHICKEN,          new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_UNUSED_DOG,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .put(MONSTER_TYPE_UNUSED_RAT,              new MonsterTypeData(SEX_MALE,   RACE_HUMAN,  false))
                    .build();

    private static final List<MonsterId> arenaMonsters = buildArenaMonsters();

    private static final HouseId HARMONDALE = HouseId.HOUSE_TOWN_HALL_HARMONDALE;
    private static final HouseId ERATHIA = HouseId.HOUSE_TOWN_HALL_ERATHIA;
    private static final HouseId TULAREAN_FOREST = HouseId.HOUSE_TOWN_HALL_TULAREAN_FOREST;
    private static final HouseId CELESTE = HouseId.HOUSE_TOWN_HALL_CELESTE;
    private static final HouseId PIT = HouseId.HOUSE_TOWN_HALL_PIT;

    // TODO(captainurist): Tbh the table still makes little sense. Why are Angels bounty-huntable in Celeste?
    /**
     * Table of monster types that can be targeted in bounty hunts in each of the game's town halls.
     *
     * This is autogenerated code. It was, however, generated from code that was subsequently deleted, and then the data
     * here was edited. Feel free to edit.
     */
    private static final IndexedArray<MonsterType, Set<HouseId>> bountyHuntableMaskByMonsterType =
            IndexedArray.<MonsterType, Set<HouseId>>builder(Segment.of(MONSTER_TYPE_FIRST, MONSTER_TYPE_LAST))
                    .put(MONSTER_TYPE_ANGEL, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ARCHER, Set.of(HARMONDALE, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_BAT, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_BEHEMOTH, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_BEHOLDER, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_CLERIC_MOON, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_CLERIC_SUN, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_DEVIL, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_DRAGON, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_DRAGONFLY, Set.of(HARMONDALE, ERATHIA, CELESTE, PIT))
                    .put(MONSTER_TYPE_DWARF, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELEMENTAL_AIR, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELEMENTAL_EARTH, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELEMENTAL_FIRE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELEMENTAL_LIGHT, Set.of())
                    .put(MONSTER_TYPE_ELEMENTAL_WATER, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELF_ARCHER, Set.of(HARMONDALE, ERATHIA, CELESTE, PIT))
                    .put(MONSTER_TYPE_ELF_SPEARMAN, Set.of(HARMONDALE, ERATHIA, CELESTE, PIT))
                    .put(MONSTER_TYPE_FIGHTER_CHAIN, Set.of(HARMONDALE, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_FIGHTER_LEATHER, Set.of(HARMONDALE, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_FIGHTER_PLATE, Set.of(HARMONDALE, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_GARGOYLE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_GENIE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_GHOST, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_GOBLIN, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_GOG, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_GOLEM, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_GRIFFIN, Set.of(HARMONDALE, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_HARPY, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_HYDRA, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_LICH, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_MAGE, Set.of(ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_MANTICORE, Set.of())
                    .put(MONSTER_TYPE_MEDUSA, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_MINOTAUR, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_MONK, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_NECROMANCER, Set.of(ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_OOZE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_DWARF_FEMALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_DWARF_MALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_FEMALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_ELF_MALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_FEMALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN1_MALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_MALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_HUMAN2_FEMALE_C, Set.of())
                    .put(MONSTER_TYPE_RAT, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ROBOT, Set.of())
                    .put(MONSTER_TYPE_ROC, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, PIT))
                    .put(MONSTER_TYPE_SEA_MONSTER, Set.of())
                    .put(MONSTER_TYPE_SKELETON_WARRIOR, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_SPIDER, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_SWORDSMAN, Set.of(TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_THIEF, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_TITAN, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_TROGLODYTE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_VAMPIRE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_WARLOCK, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_WIGHT, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_WYVERN, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_ZOMBIE, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))

                    // OE fix: in original binary female goblin peasant could become a bounty hunt target in Harmondale.
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_FEMALE_C, Set.of())
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_A, Set.of())
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_B, Set.of())
                    .put(MONSTER_TYPE_PEASANT_GOBLIN_MALE_C, Set.of())
                    .put(MONSTER_TYPE_TROLL, Set.of(ERATHIA, TULAREAN_FOREST, CELESTE, PIT))
                    .put(MONSTER_TYPE_TREANT, Set.of())
                    .put(MONSTER_TYPE_GHOUL, Set.of(HARMONDALE, ERATHIA, TULAREAN_FOREST, CELESTE))
                    .put(MONSTER_TYPE_BLASTERGUY, Set.of())
                    .put(MONSTER_TYPE_ULTRA_DRAGON, Set.of())
                    .put(MONSTER_TYPE_UNUSED_CAT, Set.of())
                    .put(MONSTER_TYPE_UNUSED_CHICKEN, Set.of())
                    .put(MONSTER_TYPE_UNUSED_DOG, Set.of())
                    .put(MONSTER_TYPE_UNUSED_RAT, Set.of())
                    .build();

    private static final List<MonsterAttackPreference> allMonsterAttackPreferences_result = List.of(
            ATTACK_PREFERENCE_KNIGHT,
            ATTACK_PREFERENCE_PALADIN,
            ATTACK_PREFERENCE_ARCHER,
            ATTACK_PREFERENCE_DRUID,
            ATTACK_PREFERENCE_CLERIC,
            ATTACK_PREFERENCE_SORCERER,
            ATTACK_PREFERENCE_RANGER,
            ATTACK_PREFERENCE_THIEF,
            ATTACK_PREFERENCE_MONK,
            ATTACK_PREFERENCE_MALE,
            ATTACK_PREFERENCE_FEMALE,
            ATTACK_PREFERENCE_HUMAN,
            ATTACK_PREFERENCE_ELF,
            ATTACK_PREFERENCE_DWARF,
            ATTACK_PREFERENCE_GOBLIN);

    private MonsterEnumFunctions() {
    }

    //
    // MonsterId
    //

    public static Segment<MonsterId> allMonsters() {
        return Segment.of(MonsterId.MONSTER_FIRST, MonsterId.MONSTER_LAST);
    }

    /**
     * @return                              All monsters that can appear in Arena.
     */
    public static List<MonsterId> allArenaMonsters() {
        return arenaMonsters;
    }

    //
    // MonsterType
    //

    public static Segment<MonsterType> allMonsterTypes() {
        return Segment.of(MONSTER_TYPE_FIRST, MONSTER_TYPE_LAST);
    }

    public static MonsterType monsterTypeForMonsterId(MonsterId monsterId) {
        if (monsterId == MonsterId.MONSTER_INVALID)
            return MONSTER_TYPE_INVALID;
        return MonsterType.of((monsterId.value() - 1) / 3 + 1);
    }

    public static Segment<MonsterId> monsterIdsForMonsterType(MonsterType monsterType) {
        if (monsterType == MONSTER_TYPE_INVALID)
            return Segment.empty();
        MonsterId first = MonsterId.of((monsterType.value() - 1) * 3 + 1);
        MonsterId last = MonsterId.of(first.value() + 2);
        return Segment.of(first, last);
    }

    public static boolean isPeasant(MonsterType monsterType) {
        return
                isBetween(monsterType, MONSTER_TYPE_FIRST_PEASANT_DWARF, MONSTER_TYPE_LAST_PEASANT_DWARF) ||
                isBetween(monsterType, MONSTER_TYPE_FIRST_PEASANT_ELF, MONSTER_TYPE_LAST_PEASANT_ELF) ||
                isBetween(monsterType, MONSTER_TYPE_FIRST_PEASANT_HUMAN, MONSTER_TYPE_LAST_PEASANT_HUMAN) ||
                isBetween(monsterType, MONSTER_TYPE_FIRST_PEASANT_GOBLIN, MONSTER_TYPE_LAST_PEASANT_GOBLIN);
    }

    public static boolean isPeasant(MonsterId monsterId) {
        return isPeasant(monsterTypeForMonsterId(monsterId));
    }

    public static Sex sexForMonsterType(MonsterType monsterType) {
        assert allMonsterTypes().contains(monsterType);
        return dataByMonsterType.get(monsterType).sex();
    }

    public static Race raceForMonsterType(MonsterType monsterType) {
        assert allMonsterTypes().contains(monsterType);
        return dataByMonsterType.get(monsterType).race();
    }

    public static boolean isBountyHuntable(MonsterType monsterType, HouseId townHall) {
        assert allMonsterTypes().contains(monsterType);
        assert townHall.value() >= HOUSE_FIRST_TOWN_HALL.value() && townHall.value() <= HOUSE_LAST_TOWN_HALL.value();
        return bountyHuntableMaskByMonsterType.get(monsterType).contains(townHall);
    }

    public static ItemId itemDropForMonsterType(MonsterType monsterType) {
        return switch (monsterType) {
            case MONSTER_TYPE_HARPY -> ITEM_REAGENT_HARPY_FEATHER;
            case MONSTER_TYPE_OOZE -> ITEM_REAGENT_VIAL_OF_OOZE_ENDOPLASM;
            case MONSTER_TYPE_TROLL -> ITEM_REAGENT_VIAL_OF_TROLL_BLOOD;
            case MONSTER_TYPE_DEVIL -> ITEM_REAGENT_VIAL_OF_DEVIL_ICHOR;
            case MONSTER_TYPE_DRAGON -> ITEM_REAGENT_DRAGONS_EYE;
            default -> ITEM_NULL;
        };
    }

    //
    // MonsterTier
    //

    public static MonsterTier monsterTierForMonsterId(MonsterId monsterId) {
        if (monsterId == MonsterId.MONSTER_INVALID)
            return MonsterTier.MONSTER_TIER_INVALID;
        return MonsterTier.of((monsterId.value() - 1) % 3 + 1);
    }

    public static MonsterId monsterIdForMonsterTypeAndTier(MonsterType monsterType, MonsterTier tier) {
        if (monsterType == MONSTER_TYPE_INVALID || tier == MonsterTier.MONSTER_TIER_INVALID)
            return MonsterId.MONSTER_INVALID;
        assert tier.value() >= MonsterTier.MONSTER_TIER_FIRST.value()
                && tier.value() <= MonsterTier.MONSTER_TIER_LAST.value();
        return MonsterId.of((monsterType.value() - 1) * 3 + tier.value());
    }

    //
    // MonsterSupertype
    //

    /**
     * @offset 0x00438BDF
     *
     * @param monsterType                   Monster type to check.
     * @return                              Supertype for the provided monster type.
     */
    public static MonsterSupertype supertypeForMonsterType(MonsterType monsterType) {
        return switch (monsterType) {
            case MONSTER_TYPE_GHOST,
                    MONSTER_TYPE_LICH,
                    MONSTER_TYPE_SKELETON_WARRIOR,
                    MONSTER_TYPE_VAMPIRE,
                    MONSTER_TYPE_WIGHT,
                    MONSTER_TYPE_ZOMBIE,
                    MONSTER_TYPE_GHOUL -> MONSTER_SUPERTYPE_UNDEAD;
            case MONSTER_TYPE_DEVIL -> MONSTER_SUPERTYPE_KREEGAN;
            case MONSTER_TYPE_PEASANT_ELF_FEMALE_A,
                    MONSTER_TYPE_PEASANT_ELF_FEMALE_B,
                    MONSTER_TYPE_PEASANT_ELF_FEMALE_C,
                    MONSTER_TYPE_PEASANT_ELF_MALE_A,
                    MONSTER_TYPE_PEASANT_ELF_MALE_B,
                    MONSTER_TYPE_PEASANT_ELF_MALE_C,
                    MONSTER_TYPE_ELF_ARCHER,
                    MONSTER_TYPE_ELF_SPEARMAN -> MONSTER_SUPERTYPE_ELF;

            case MONSTER_TYPE_DRAGON,
                    // OE addition: In vanilla "Dragon Slaying" items didn't do x2 damage vs Mega dragon.
                    MONSTER_TYPE_ULTRA_DRAGON -> MONSTER_SUPERTYPE_DRAGON;

            // TODO(captainurist): This needs some reworking it seems. Water elemental supertype is about water walking,
            //                     treant supertype is about being a tree that can't move. The rest are about
            //                     "of X slaying".
            case MONSTER_TYPE_ELEMENTAL_WATER -> MONSTER_SUPERTYPE_WATER_ELEMENTAL;
            case MONSTER_TYPE_TREANT -> MONSTER_SUPERTYPE_TREANT;
            case MONSTER_TYPE_TITAN -> MONSTER_SUPERTYPE_TITAN;
            default -> MONSTER_SUPERTYPE_NONE;
        };
    }

    public static MonsterSupertype supertypeForMonsterId(MonsterId monsterId) {
        return supertypeForMonsterType(monsterTypeForMonsterId(monsterId));
    }

    //
    // MonsterAttackPreference
    //

    public static List<MonsterAttackPreference> allMonsterAttackPreferences() {
        return allMonsterAttackPreferences_result;
    }

    //
    // MonsterProjectile
    //

    /**
     * @param projectile                    Monster projectile to get a sprite id for.
     * @return                              Sprite id to use for the given monster projectile.
     * @see SpriteEnumFunctions#isMonsterProjectileSprite
     */
    public static SpriteId spriteForMonsterProjectile(MonsterProjectile projectile) {
        return switch (projectile) {
            case MONSTER_PROJECTILE_NONE -> SpriteId.SPRITE_NULL;
            case MONSTER_PROJECTILE_ARROW -> SpriteId.SPRITE_PROJECTILE_ARROW;
            case MONSTER_PROJECTILE_FLAMING_ARROW -> SpriteId.SPRITE_PROJECTILE_FLAMING_ARROW;
            case MONSTER_PROJECTILE_FIRE_BOLT -> SpriteId.SPRITE_PROJECTILE_FIRE_BOLT;
            case MONSTER_PROJECTILE_AIR_BOLT -> SpriteId.SPRITE_PROJECTILE_AIR_BOLT;
            case MONSTER_PROJECTILE_WATER_BOLT -> SpriteId.SPRITE_PROJECTILE_WATER_BOLT;
            case MONSTER_PROJECTILE_EARTH_BOLT -> SpriteId.SPRITE_PROJECTILE_EARTH_BOLT;
            case MONSTER_PROJECTILE_SPIRIT_BOLT -> SpriteId.SPRITE_PROJECTILE_SPIRIT_BOLT;
            case MONSTER_PROJECTILE_MIND_BOLT -> SpriteId.SPRITE_PROJECTILE_MIND_BOLT;
            case MONSTER_PROJECTILE_BODY_BOLT -> SpriteId.SPRITE_PROJECTILE_BODY_BOLT;
            case MONSTER_PROJECTILE_LIGHT_BOLT -> SpriteId.SPRITE_PROJECTILE_LIGHT_BOLT;
            case MONSTER_PROJECTILE_DARK_BOLT -> SpriteId.SPRITE_PROJECTILE_DARK_BOLT;
            case MONSTER_PROJECTILE_ENERGY_BOLT -> SpriteId.SPRITE_PROJECTILE_BLASTER;
            default -> {
                assert false;
                yield SpriteId.SPRITE_NULL;
            }
        };
    }

    private static boolean isBetween(MonsterType type, MonsterType first, MonsterType last) {
        return type.value() >= first.value() && type.value() <= last.value();
    }

    private static List<MonsterId> buildArenaMonsters() {
        // Original code in `prepareArenaFight` was iterating over all monsters and checking that:
        // - AI type is not MONSTER_AI_WIMP, effectively throwing out all peasants.
        // - Supertype is not MONSTER_SUPERTYPE_NOT_ARENA (which is not set for any of the MM7 monsters).
        // - Monster id is below MONSTER_BLASTERGUY_A, e.g. it's not a special monster.
        // And in this case the monster was considered a candidate for spawning in the arena.
        //
        // In OE we have simply added a flag into the monster data table above.
        List<MonsterId> result = new ArrayList<>();
        for (MonsterType monsterType : dataByMonsterType.indices())
            if (dataByMonsterType.get(monsterType).appearsInArena())
                for (MonsterId monsterId : monsterIdsForMonsterType(monsterType))
                    result.add(monsterId);
        return List.copyOf(result);
    }
}
