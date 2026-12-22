package org.jenroth.engine.spells;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.spells.SpellId.*;
import static org.jenroth.engine.spells.Spells.CalcSpellDamage;
import static org.jenroth.engine.spells.Spells.IsSpellQuickCastableOnShiftClick;
import static org.jenroth.engine.spells.Spells.SpellSoundIds;
import static org.jenroth.engine.spells.Spells.pSpellDatas;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.library.random.MersenneTwisterRandomEngine;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;

class SpellsTest {
    private RandomEngine _savedGrng;
    private final List<Flags<SpellFlag>> _savedFlags = new ArrayList<>();

    @BeforeEach
    void setUp() {
        _savedGrng = EngineRandom.grng;
        EngineRandom.grng = new MersenneTwisterRandomEngine();
        _savedFlags.clear();
        for (SpellData data : pSpellDatas)
            _savedFlags.add(data.flags);
    }

    @AfterEach
    void tearDown() {
        EngineRandom.grng = _savedGrng;
        int i = 0;
        for (SpellData data : pSpellDatas)
            data.flags = _savedFlags.get(i++);
    }

    @Test
    void spellDamageStaysInFormulaRange() {
        // Damage formulas of MM7 v1.1, see issue #2055.
        for (int i = 0; i < 100; i++) {
            assertInRange(20, 50, CalcSpellDamage(SPELL_SPIRIT_SPIRIT_LASH, 5, MASTERY_NOVICE, 0));
            assertInRange(5, 40, CalcSpellDamage(SPELL_FIRE_METEOR_SHOWER, 5, MASTERY_MASTER, 0));
            assertInRange(17, 72, CalcSpellDamage(SPELL_MIND_PSYCHIC_SHOCK, 5, MASTERY_NOVICE, 0));
            assertInRange(5, 30, CalcSpellDamage(SPELL_FIRE_FIRE_SPIKE, 5, MASTERY_EXPERT, 0));
        }
    }

    @Test
    void deterministicSpellDamage() {
        assertEquals(30, CalcSpellDamage(SPELL_EARTH_DEATH_BLOSSOM, 5, MASTERY_GRANDMASTER, 0));
        assertEquals(40, CalcSpellDamage(SPELL_EARTH_DEATH_BLOSSOM, 10, MASTERY_GRANDMASTER, 0));
        assertEquals(22, CalcSpellDamage(SPELL_EARTH_DEATH_BLOSSOM, 1, MASTERY_GRANDMASTER, 0));
        assertEquals(350, CalcSpellDamage(SPELL_EARTH_MASS_DISTORTION, 5, MASTERY_GRANDMASTER, 1000));
    }

    @Test
    void soundIdsFollowSchoolAndIndex() {
        assertEquals(10000, SpellSoundIds.get(SPELL_FIRE_TORCH_LIGHT));
        assertEquals(12100, SpellSoundIds.get(SPELL_WATER_LLOYDS_BEACON));
        assertEquals(18100, SpellSoundIds.get(SPELL_DARK_SOULDRINKER));
        assertEquals(1, SpellSoundIds.get(SPELL_BOW_ARROW));
        assertEquals(0, SpellSoundIds.get(SPELL_BLASTER_PROJECTILE));
    }

    @Test
    void initializeReadsSpellsTable() {
        SpellStats stats = new SpellStats();
        stats.Initialize(Blob.fromString("Spells\r\nheader\r\n"
                + "\tFire Magic\r\n"
                + line(SPELL_FIRE_TORCH_LIGHT, "\"Torch Light\"", "FIRE", "Short", "Desc", "")
                + "\r\n"
                + line(SPELL_DARK_CONTROL_UNDEAD, "Control Undead", "nonsense", "Ctl", "Mind Magic lasts", "m")));

        assertEquals("Torch Light", stats.pInfos.get(SPELL_FIRE_TORCH_LIGHT).name);
        assertEquals(DAMAGE_FIRE, stats.pInfos.get(SPELL_FIRE_TORCH_LIGHT).damageType);
        assertEquals("Dark Magic lasts", stats.pInfos.get(SPELL_DARK_CONTROL_UNDEAD).pDescription);
        assertEquals("Grand", stats.pInfos.get(SPELL_DARK_CONTROL_UNDEAD).pGrandmasterSkillDesc);
        assertEquals(DAMAGE_PHYSICAL, stats.pInfos.get(SPELL_DARK_CONTROL_UNDEAD).damageType);
        assertTrue(pSpellDatas.get(SPELL_DARK_CONTROL_UNDEAD).flags.has(SpellFlag.SPELL_CASTABLE_BY_MONSTER));
    }

    @Test
    void shiftClickCastableFlagsArePatched() {
        // Vanilla spells.txt has bogus shift+click flags, see issues #1494, #1495 and #1496.
        List<SpellId> notCastable = List.of(SPELL_MIND_CURE_PARALYSIS, SPELL_LIGHT_DAY_OF_PROTECTION,
                SPELL_LIGHT_HOUR_OF_POWER, SPELL_MIND_MASS_FEAR, SPELL_LIGHT_PRISMATIC_LIGHT, SPELL_DARK_ARMAGEDDON);
        StringBuilder table = new StringBuilder("Spells\r\nheader\r\n");
        for (SpellId spell : notCastable)
            table.append(line(spell, "name", "magic", "short", "desc", "x"));
        new SpellStats().Initialize(Blob.fromString(table.toString()));

        for (SpellId spell : List.of(SPELL_WATER_POISON_SPRAY, SPELL_LIGHT_LIGHT_BOLT, SPELL_LIGHT_DESTROY_UNDEAD,
                SPELL_LIGHT_PARALYZE))
            assertTrue(IsSpellQuickCastableOnShiftClick(spell), spell.name());
        for (SpellId spell : notCastable)
            assertFalse(IsSpellQuickCastableOnShiftClick(spell), spell.name());
    }

    private static String line(SpellId spell, String name, String school, String shortName, String description,
                               String flags) {
        return spell.value() + "\t\t" + name + "\t" + school + "\t" + shortName + "\t" + description
                + "\tBasic\tExpert\tMaster\tGrand\t" + flags + "\r\n";
    }

    private static void assertInRange(int min, int max, int value) {
        assertTrue(value >= min && value <= max, () -> value + " not in [" + min + ", " + max + "]");
    }
}
