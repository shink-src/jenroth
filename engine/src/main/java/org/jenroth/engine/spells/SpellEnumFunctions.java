package org.jenroth.engine.spells;

import org.jenroth.utility.Segment;

public final class SpellEnumFunctions {
    private SpellEnumFunctions() {
    }

    //
    // SpellId
    //

    /**
     * @return                              All regular spell types.
     */
    public static Segment<SpellId> allRegularSpells() {
        return Segment.of(SpellId.SPELL_FIRST_REGULAR, SpellId.SPELL_LAST_REGULAR);
    }

    /**
     * @return                              Whether the spell is targeting an inventory item.
     */
    public static boolean isSpellTargetsItem(SpellId uSpellID) {
        return uSpellID == SpellId.SPELL_WATER_ENCHANT_ITEM
                || uSpellID == SpellId.SPELL_FIRE_FIRE_AURA
                || uSpellID == SpellId.SPELL_DARK_VAMPIRIC_WEAPON
                || uSpellID == SpellId.SPELL_WATER_RECHARGE_ITEM;
    }

    /** Is spell ID references any regular spell? */
    public static boolean isRegularSpell(SpellId uSpellID) {
        return uSpellID.value() >= SpellId.SPELL_FIRST_REGULAR.value()
                && uSpellID.value() <= SpellId.SPELL_LAST_REGULAR.value();
    }

    //
    // MagicSchool
    //

    public static Segment<MagicSchool> allMagicSchools() {
        return Segment.of(MagicSchool.MAGIC_SCHOOL_FIRST, MagicSchool.MAGIC_SCHOOL_LAST);
    }

    public static Segment<SpellId> spellsForMagicSchool(MagicSchool school) {
        int first = 1 + school.value() * 11;
        int last = first + 10;
        return Segment.of(SpellId.of(first), SpellId.of(last));
    }

    public static MagicSchool magicSchoolForSpell(SpellId spell) {
        assert isRegularSpell(spell);

        return MagicSchool.of((spell.value() - 1) / 11);
    }

    // TODO(captainurist): I think we can drop most usages of this function.
    public static int spellIndexInMagicSchool(SpellId spell) {
        return (spell.value() - 1) % 11;
    }
}
