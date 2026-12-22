package org.jenroth.engine.objects;

import static org.jenroth.engine.objects.PortraitId.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.spells.SpellEnumFunctions.isRegularSpell;
import static org.jenroth.engine.spells.SpellEnumFunctions.magicSchoolForSpell;

import java.util.List;

import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.utility.Segment;

public final class CharacterEnumFunctions {
    private static final List<Skill> allArmorSkills_result = List.of(
            SKILL_LEATHER, SKILL_CHAIN, SKILL_PLATE,
            SKILL_SHIELD, SKILL_DODGE);

    private static final List<Skill> allWeaponSkills_result = List.of(
            SKILL_AXE, SKILL_BOW, SKILL_DAGGER,
            SKILL_MACE, SKILL_SPEAR, SKILL_STAFF,
            SKILL_SWORD, SKILL_UNARMED, SKILL_BLASTER
            // CHARACTER_SKILL_CLUB is not displayed in skills.
    );

    private static final List<Skill> allMiscSkills_result = List.of(
            SKILL_ALCHEMY, SKILL_ARMSMASTER,
            SKILL_BODYBUILDING, SKILL_ITEM_ID,
            SKILL_MONSTER_ID, SKILL_LEARNING,
            SKILL_TRAP_DISARM, SKILL_MEDITATION,
            SKILL_MERCHANT, SKILL_PERCEPTION,
            SKILL_REPAIR, SKILL_STEALING);

    private static final List<Skill> allMagicSkills_result = List.of(
            SKILL_FIRE, SKILL_AIR, SKILL_WATER,
            SKILL_EARTH, SKILL_SPIRIT, SKILL_MIND,
            SKILL_BODY, SKILL_LIGHT, SKILL_DARK);

    private CharacterEnumFunctions() {
    }

    //
    // Condition
    //

    public static PortraitId portraitForCondition(Condition condition) {
        return switch (condition) {
            case CONDITION_CURSED -> PORTRAIT_CURSED;
            case CONDITION_WEAK -> PORTRAIT_WEAK;
            case CONDITION_SLEEP -> PORTRAIT_SLEEP;
            case CONDITION_FEAR -> PORTRAIT_FEAR;
            case CONDITION_DRUNK -> PORTRAIT_DRUNK;
            case CONDITION_INSANE -> PORTRAIT_INSANE;
            case CONDITION_POISON_WEAK, CONDITION_POISON_MEDIUM, CONDITION_POISON_SEVERE -> PORTRAIT_POISONED;
            case CONDITION_DISEASE_WEAK, CONDITION_DISEASE_MEDIUM, CONDITION_DISEASE_SEVERE -> PORTRAIT_DISEASED;
            case CONDITION_PARALYZED -> PORTRAIT_PARALYZED;
            case CONDITION_UNCONSCIOUS -> PORTRAIT_UNCONSCIOUS;
            case CONDITION_DEAD -> PORTRAIT_DEAD;
            case CONDITION_PETRIFIED -> PORTRAIT_PETRIFIED;
            case CONDITION_ERADICATED -> PORTRAIT_ERADICATED;
            default -> { // CONDITION_ZOMBIE & CONDITION_GOOD are handled externally.
                assert false;
                yield PORTRAIT_NORMAL;
            }
        };
    }

    /**
     * @return                              List of conditions that can be applied to the character.
     */
    public static Segment<Condition> allConditions() {
        return Segment.of(Condition.CONDITION_FIRST, Condition.CONDITION_LAST);
    }

    //
    // CharacterSkillMastery
    //

    public static Segment<Mastery> allSkillMasteries() {
        return Segment.of(Mastery.MASTERY_FIRST, Mastery.MASTERY_LAST);
    }

    public static int spellCountForMastery(Mastery maxMastery) {
        return switch (maxMastery) {
            case MASTERY_NOVICE -> 4;
            case MASTERY_EXPERT -> 7;
            case MASTERY_MASTER -> 10;
            case MASTERY_GRANDMASTER -> 11;
            default -> {
                assert false;
                yield 0;
            }
        };
    }

    //
    // CharacterSkillType
    //

    public static Segment<Skill> allSkills() {
        return Segment.of(SKILL_FIRST, SKILL_LAST);
    }

    /**
     * @return                              List of skills that are visible to the player and that are stored in a
     *                                      savegame.
     */
    public static Segment<Skill> allVisibleSkills() {
        return Segment.of(SKILL_FIRST_VISIBLE, SKILL_LAST_VISIBLE);
    }

    /**
     * @return                              List of skills that are drawn in the "Armor" section of the character
     *                                      screen's skills tab.
     */
    public static List<Skill> allArmorSkills() {
        return allArmorSkills_result;
    }

    /**
     * @return                              List of skills that are drawn in the "Weapons" section of the character
     *                                      screen's skills tab.
     */
    public static List<Skill> allWeaponSkills() {
        return allWeaponSkills_result;
    }

    /**
     * @return                              List of skills that are drawn in the "Misc" section of the character
     *                                      screen's skills tab.
     */
    public static List<Skill> allMiscSkills() {
        return allMiscSkills_result;
    }

    /**
     * @return                              List of skills that are drawn in the "Magic" section of the character
     *                                      screen's skills tab.
     */
    public static List<Skill> allMagicSkills() {
        return allMagicSkills_result;
    }

    public static Skill skillForMagicSchool(MagicSchool school) {
        return switch (school) {
            case MAGIC_SCHOOL_FIRE -> SKILL_FIRE;
            case MAGIC_SCHOOL_AIR -> SKILL_AIR;
            case MAGIC_SCHOOL_WATER -> SKILL_WATER;
            case MAGIC_SCHOOL_EARTH -> SKILL_EARTH;
            case MAGIC_SCHOOL_SPIRIT -> SKILL_SPIRIT;
            case MAGIC_SCHOOL_MIND -> SKILL_MIND;
            case MAGIC_SCHOOL_BODY -> SKILL_BODY;
            case MAGIC_SCHOOL_LIGHT -> SKILL_LIGHT;
            case MAGIC_SCHOOL_DARK -> SKILL_DARK;
            default -> {
                assert false;
                yield SKILL_INVALID;
            }
        };
    }

    public static Skill skillForSpell(SpellId spell) {
        if (isRegularSpell(spell)) {
            return skillForMagicSchool(magicSchoolForSpell(spell));
        } else if (spell == SpellId.SPELL_BOW_ARROW) {
            return SKILL_BOW;
        } else if (spell == SpellId.SPELL_BLASTER_PROJECTILE) {
            return SKILL_BLASTER;
        } else {
            assert false : "Unknown spell";
            return SKILL_INVALID;
        }
    }

    //
    // CharacterClass
    //

    public static CharacterClass getTier1Class(CharacterClass classType) {
        return CharacterClass.of(classType.value() & ~3);
    }

    public static CharacterClass getTier2Class(CharacterClass classType) {
        return CharacterClass.of((classType.value() & ~3) + 1);
    }

    public static CharacterClass getTier3LightClass(CharacterClass classType) {
        return CharacterClass.of((classType.value() & ~3) + 2);
    }

    public static CharacterClass getTier3DarkClass(CharacterClass classType) {
        return CharacterClass.of((classType.value() & ~3) + 3);
    }

    public static int getClassTier(CharacterClass classType) {
        int index = (classType.value() & 3);
        return index == 3 ? 3 : index + 1;
    }

    /**
     * Get promotions of higher tier class relative to given one.
     *
     * Base class is of tier 1.
     * After initial promotion class becomes tier 2.
     * Tier 2 class is promoted through light or dark path to tier 3 class.
     *
     * @param classType                     Character class.
     * @return                              All classes that the given class can be promoted to.
     */
    public static Segment<CharacterClass> promotionsForClass(CharacterClass classType) {
        int tier = getClassTier(classType);

        if (tier == 1) {
            return Segment.of(getTier2Class(classType), getTier3DarkClass(classType));
        } else if (tier == 2) {
            return Segment.of(getTier3LightClass(classType), getTier3DarkClass(classType));
        } else {
            return Segment.empty(); // tier 3 max
        }
    }

    //
    // BodyType
    //

    public static Segment<BodyType> allBodyTypes() {
        return Segment.of(BodyType.BODY_TYPE_FIRST, BodyType.BODY_TYPE_LAST);
    }

    /**
     * @param bodyType                      Body type to map.
     * @return                              Body type of a human of the same sex. Dwarves draw most belts and helms
     *                                      with these textures.
     */
    public static BodyType humanBodyType(BodyType bodyType) {
        return bodyType == BodyType.BODY_TYPE_HUMAN_MALE || bodyType == BodyType.BODY_TYPE_DWARF_MALE
                ? BodyType.BODY_TYPE_HUMAN_MALE : BodyType.BODY_TYPE_HUMAN_FEMALE;
    }

    //
    // CharacterAttributeType
    //

    /**
     * @return                              All attributes that can be improved though attribute item enchantments,
     *                                      like "of Might".
     */
    public static Segment<Attribute> allEnchantableAttributes() {
        return Segment.of(Attribute.ATTRIBUTE_FIRST_ENCHANTABLE, Attribute.ATTRIBUTE_LAST_ENCHANTABLE);
    }

    /**
     * @return                              Segment containing the 7 basic character stats (starting with might and
     *                                      ending with luck).
     */
    public static Segment<Attribute> allStatAttributes() {
        return Segment.of(Attribute.ATTRIBUTE_FIRST_STAT, Attribute.ATTRIBUTE_LAST_STAT);
    }
}
