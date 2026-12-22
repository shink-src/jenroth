package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.MonsterTable;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;

class MonsterStatsTest {
    private MonsterTable previousMonsterTable;

    @BeforeEach
    void installMonsterTable() {
        previousMonsterTable = MonsterTable.pMonsterTable;
        MonsterTable.pMonsterTable = new MonsterTable();
        MonsterTable.pMonsterTable.monsters.get(MonsterId.MONSTER_ANGEL_B).internalMonsterName = "Angel B";
    }

    @AfterEach
    void restoreMonsterTable() {
        MonsterTable.pMonsterTable = previousMonsterTable;
    }

    @Test
    void baseMonsterIdIsFirstOfItsTier() {
        assertEquals(MonsterId.MONSTER_ANGEL_A, MonsterStats.GetBaseMonsterId(MonsterId.MONSTER_ANGEL_A));
        assertEquals(MonsterId.MONSTER_ANGEL_A, MonsterStats.GetBaseMonsterId(MonsterId.MONSTER_ANGEL_C));
        assertEquals(MonsterId.MONSTER_INVALID, MonsterStats.GetBaseMonsterId(MonsterId.MONSTER_INVALID));
    }

    @Test
    void initializeParsesEveryColumn() {
        MonsterStats stats = load(
                "2\t\"Sir Angel\"\tAngel B\t10\t\" 1,300 \"\t20\t\"1 300\"\t5%5D10+L2Cape\t1\tY\tlong\twimp\t4\t200\t100"
                + "\tokc3\tPoison2x3\tPhys\t3D6+4\tArrow\t30\tEner\t12\t0\t40\t\"Lightning Bolt,M10\"\t10\tHarm,E,5"
                + "\tImm\t1\t2\t3\t4\t5\t6\t7\t8\t9\tShot x3");
        MonsterInfo info = stats.infos.get(MonsterId.MONSTER_ANGEL_B);

        assertEquals("Sir Angel", info.name);
        assertEquals("Angel B", info.internalName);
        assertEquals(10, info.level);
        assertEquals(1300, info.hp);
        assertEquals(20, info.ac);
        assertEquals(1300, info.exp);
        assertEquals(5, info.treasureDropChance);
        assertEquals(5, info.goldDiceRolls);
        assertEquals(10, info.goldDiceSides);
        assertEquals(ItemTreasureLevel.of(2), info.treasureLevel);
        assertEquals(RandomItemType.RANDOM_ITEM_CLOAK, info.treasureType);
        assertTrue(info.bloodSplatOnDeath);
        assertTrue(info.flying);
        assertEquals(MonsterMovementType.MONSTER_MOVEMENT_TYPE_LONG, info.movementType);
        assertEquals(MonsterAiType.MONSTER_AI_WIMP, info.aiType);
        assertEquals(MonsterHostility.of(4), info.hostilityType);
        assertEquals(200, info.baseSpeed);
        assertEquals(Duration.fromTicks(100), info.recoveryTime);
        assertEquals(Flags.of(MonsterAttackPreference.ATTACK_PREFERENCE_FEMALE,
                MonsterAttackPreference.ATTACK_PREFERENCE_KNIGHT, MonsterAttackPreference.ATTACK_PREFERENCE_CLERIC),
                info.attackPreferences);
        assertEquals(3, info.numCharactersAttackedPerSpecialAbility);
        assertEquals(MonsterSpecialAttack.SPECIAL_ATTACK_POISON_MEDIUM, info.specialAttackType);
        assertEquals(3, info.specialAttackLevel);
        assertEquals(DamageType.DAMAGE_PHYSICAL, info.attack1Type);
        assertEquals(3, info.attack1DamageDiceRolls);
        assertEquals(6, info.attack1DamageDiceSides);
        assertEquals(4, info.attack1DamageBonus);
        assertEquals(MonsterProjectile.MONSTER_PROJECTILE_ARROW, info.attack1MissileType);
        assertEquals(30, info.attack2Chance);
        assertEquals(DamageType.DAMAGE_EARTH, info.attack2Type);
        assertEquals(12, info.attack2DamageDiceRolls);
        assertEquals(1, info.attack2DamageDiceSides);
        assertEquals(MonsterProjectile.MONSTER_PROJECTILE_NONE, info.attack2MissileType);
        assertEquals(40, info.spell1UseChance);
        assertEquals(SpellId.SPELL_AIR_LIGHTNING_BOLT, info.spell1Id);
        assertEquals(new CombinedSkillValue(10, Mastery.MASTERY_MASTER), info.spell1SkillMastery);
        assertEquals(SpellId.SPELL_BODY_HARM, info.spell2Id);
        assertEquals(new CombinedSkillValue(5, Mastery.MASTERY_EXPERT), info.spell2SkillMastery);
        assertEquals(200, info.resFire);
        assertEquals(9, info.resPhysical);
        assertEquals(MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_MULTI_SHOT, info.specialAbilityType);
        assertEquals(3, info.specialAbilityDamageDiceBonus);
    }

    @Test
    void initializeParsesSummonAndExplodeAbilities() {
        MonsterStats stats = load(
                row(1, "300D10L5", "Summon ground Angel b"),
                row(3, "0", "\"Explode,4D6\""));

        MonsterInfo summoner = stats.infos.get(MonsterId.MONSTER_ANGEL_A);
        assertEquals(MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_SUMMON, summoner.specialAbilityType);
        assertEquals(MonsterId.MONSTER_ANGEL_A.value(), summoner.field_3C_some_special_attack);
        assertEquals(2, summoner.specialAbilityDamageDiceRolls);
        assertEquals(1, summoner.specialAbilityDamageDiceSides);
        assertEquals(100, summoner.treasureDropChance);
        assertEquals(ItemTreasureLevel.of(5), summoner.treasureLevel);
        assertEquals(RandomItemType.RANDOM_ITEM_ANY, summoner.treasureType);

        MonsterInfo exploder = stats.infos.get(MonsterId.MONSTER_ANGEL_C);
        assertEquals(MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_EXPLODE, exploder.specialAbilityType);
        assertEquals(4, exploder.specialAbilityDamageDiceRolls);
        assertEquals(6, exploder.specialAbilityDamageDiceSides);
        assertEquals(DamageType.DAMAGE_PHYSICAL.value(), exploder.field_3C_some_special_attack);
        assertEquals(0, exploder.treasureDropChance);
    }

    @Test
    void initializePlacementsReadsNamesByRowNumber() {
        MonsterStats stats = new MonsterStats();

        stats.InitializePlacements(Blob.fromString("#\tName\r\n1\tFoo\r\n\r\n2\t\"Bar, the Bold\"\r\n"));

        assertEquals("Foo", stats.uniqueNames[1]);
        assertEquals("Bar, the Bold", stats.uniqueNames[2]);
        assertEquals("", stats.uniqueNames[3]);
    }

    private static MonsterStats load(String... rows) {
        MonsterStats stats = new MonsterStats();
        stats.Initialize(Blob.fromString("h\r\nh\r\nh\r\nh\r\n" + String.join("\r\n", rows) + "\r\n"));
        return stats;
    }

    private static String row(int id, String treasure, String ability) {
        return id + "\tn\tn\t1\t1\t1\t1\t" + treasure + "\t0\tN\tfree\tnormal\t0\t1\t1\t0\t0\tPhys\t1D1\t0"
                + "\t0\tPhys\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t0\t" + ability;
    }
}
