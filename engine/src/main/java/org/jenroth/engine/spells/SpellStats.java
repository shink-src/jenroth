package org.jenroth.engine.spells;

import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.spells.SpellFlag.*;
import static org.jenroth.engine.spells.SpellId.*;
import static org.jenroth.engine.spells.Spells.pSpellDatas;

import java.util.List;
import java.util.TreeMap;

import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.tables.TableText;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Transformations;

public class SpellStats {
    private static final TreeMap<String, DamageType> spellSchoolMaps = new TreeMap<>(Ascii::noCaseCompare);

    static {
        spellSchoolMaps.put("fire", DAMAGE_FIRE);
        spellSchoolMaps.put("air", DAMAGE_AIR);
        spellSchoolMaps.put("water", DAMAGE_WATER);
        spellSchoolMaps.put("earth", DAMAGE_EARTH);
        spellSchoolMaps.put("spirit", DAMAGE_SPIRIT);
        spellSchoolMaps.put("mind", DAMAGE_MIND);
        spellSchoolMaps.put("body", DAMAGE_BODY);
        spellSchoolMaps.put("light", DAMAGE_LIGHT);
        spellSchoolMaps.put("dark", DAMAGE_DARK);
        spellSchoolMaps.put("magic", DAMAGE_MAGIC);
    }

    public final IndexedArray<SpellId, SpellInfo> pInfos =
            IndexedArray.filled(Segment.of(SPELL_FIRST_REGULAR, SPELL_LAST_REGULAR), SpellInfo::new);

    //----- (0045384A) --------------------------------------------------------
    public void Initialize(Blob spells) {
        // spells.txt table structure: index | ... | name (localized) | school (not localized) | ...
        // Section header lines have an empty first column and are skipped.
        for (String line : TableText.dataLines(spells, 2)) {
            String[] tokens = TableText.cells(line, 11);
            if (tokens[0].isEmpty())
                continue; // Skip section headers.

            SpellId uSpellID = SpellId.of(Integer.parseInt(tokens[0]));
            SpellInfo info = pInfos.get(uSpellID);
            info.name = Transformations.unquote(tokens[2]);
            info.damageType = spellSchoolMaps.getOrDefault(tokens[3], DAMAGE_PHYSICAL);
            info.pShortName = Transformations.unquote(tokens[4]);
            info.pDescription = Transformations.unquote(tokens[5]);
            info.pBasicSkillDesc = Transformations.unquote(tokens[6]);
            info.pExpertSkillDesc = Transformations.unquote(tokens[7]);
            info.pMasterSkillDesc = Transformations.unquote(tokens[8]);
            info.pGrandmasterSkillDesc = Transformations.unquote(tokens[9]);

            SpellData data = pSpellDatas.get(uSpellID);
            if (tokens[10].contains("m") || tokens[10].contains("M"))
                data.flags = data.flags.with(SPELL_CASTABLE_BY_MONSTER);
            if (tokens[10].contains("e") || tokens[10].contains("E"))
                data.flags = data.flags.with(SPELL_CASTABLE_BY_EVENT);
            if (tokens[10].contains("c") || tokens[10].contains("C"))
                data.flags = data.flags.with(SPELL_SHIFT_CLICK_CASTABLE);
            if (tokens[10].contains("x") || tokens[10].contains("X"))
                data.flags = data.flags.with(SPELL_SHIFT_CLICK_CASTABLE);
        }

        // Patch SPELL_SHIFT_CLICK_CASTABLE flags that are bogus in vanilla spells.txt. See issues #1494, #1495, #1496.
        // TODO(captainurist): move these flag patches into the patched data tables instead of hardcoding them here.
        // These spells target a single actor and should be quick-castable on shift+click.
        for (SpellId spell : List.of(SPELL_WATER_POISON_SPRAY, SPELL_LIGHT_LIGHT_BOLT, SPELL_LIGHT_DESTROY_UNDEAD,
                SPELL_LIGHT_PARALYZE))
            pSpellDatas.get(spell).flags = pSpellDatas.get(spell).flags.with(SPELL_SHIFT_CLICK_CASTABLE);
        // These spells target the casting party or a party member and should NOT be quick-castable on shift+click.
        // For party-target spells the shift+click cast is also confusing because nothing visible happens at the
        // clicked actor. For character-target spells (Cure Paralysis) the player gets a target-character prompt
        // that doesn't relate to the clicked actor.
        for (SpellId spell : List.of(SPELL_MIND_CURE_PARALYSIS, SPELL_LIGHT_DAY_OF_PROTECTION,
                SPELL_LIGHT_HOUR_OF_POWER, SPELL_MIND_MASS_FEAR, SPELL_LIGHT_PRISMATIC_LIGHT, SPELL_DARK_ARMAGEDDON))
            pSpellDatas.get(spell).flags = pSpellDatas.get(spell).flags.without(SPELL_SHIFT_CLICK_CASTABLE);

        // Vanilla bug fix: Control Undead is a Dark Magic spell, but its description in spells.txt
        // states the duration scales with "Mind Magic". See issue #1698. The replacement is a no-op
        // for localizations that don't contain the English wording.
        // TODO(captainurist): these strings are translatable, move this fix into the patched data files.
        SpellInfo controlUndead = pInfos.get(SPELL_DARK_CONTROL_UNDEAD);
        controlUndead.pDescription =
                Transformations.replaceAll(controlUndead.pDescription, "Mind Magic", "Dark Magic");
        controlUndead.pBasicSkillDesc =
                Transformations.replaceAll(controlUndead.pBasicSkillDesc, "Mind Magic", "Dark Magic");
        controlUndead.pExpertSkillDesc =
                Transformations.replaceAll(controlUndead.pExpertSkillDesc, "Mind Magic", "Dark Magic");
        controlUndead.pMasterSkillDesc =
                Transformations.replaceAll(controlUndead.pMasterSkillDesc, "Mind Magic", "Dark Magic");
        controlUndead.pGrandmasterSkillDesc =
                Transformations.replaceAll(controlUndead.pGrandmasterSkillDesc, "Mind Magic", "Dark Magic");
    }
}
