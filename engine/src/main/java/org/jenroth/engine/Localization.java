package org.jenroth.engine;

import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.PartyBuff.*;
import static org.jenroth.engine.objects.ActorBuff.*;
import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.CharacterBuff.*;
import static org.jenroth.engine.objects.CharacterClass.*;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.MonsterSpecialAbility.*;
import static org.jenroth.engine.objects.MonsterSpecialAttack.*;
import static org.jenroth.engine.objects.NpcProfession.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.spells.MagicSchool.*;

import java.util.List;
import java.util.function.Function;

import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterSpecialAbility;
import org.jenroth.engine.objects.MonsterSpecialAttack;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.TableText;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.string.Transformations;

public final class Localization {
    public static Localization localization;

    private final IndexedArray<LstrId, String> localizationStrings = strings(LSTR_FIRST, LSTR_LAST);
    private boolean hasSprintfexTokens = false;

    private final String[] mm6ItemCategories = new String[14];
    private final String[] monthNames = new String[12];
    private final String[] dayNames = new String[7];
    private final String[] moonPhaseNames = new String[5];
    private final IndexedArray<MagicSchool, String> spellSchoolNames = strings(MAGIC_SCHOOL_FIRST, MAGIC_SCHOOL_LAST);
    private final IndexedArray<PartyBuff, String> partyBuffNames = strings(PARTY_BUFF_FIRST, PARTY_BUFF_LAST);
    private final IndexedArray<CharacterBuff, String> characterBuffNames =
            strings(CHARACTER_BUFF_FIRST, CHARACTER_BUFF_LAST);
    private final IndexedArray<ActorBuff, String> actorBuffNames = strings(ACTOR_BUFF_FIRST, ACTOR_BUFF_LAST);
    private final IndexedArray<CharacterClass, String> classNames = strings(CLASS_FIRST, CLASS_LAST);
    private final IndexedArray<CharacterClass, String> classDescriptions = strings(CLASS_FIRST, CLASS_LAST);
    private final IndexedArray<Attribute, String> attributeNames = strings(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT);
    private final IndexedArray<Attribute, String> attributeDescriptions =
            strings(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT);
    private final IndexedArray<Skill, String> skillNames = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> skillDescriptions = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> skillDescriptionsNormal = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> skillDescriptionsExpert = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> skillDescriptionsMaster = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> skillDescriptionsGrand = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Condition, String> characterConditions = strings(CONDITION_FIRST, CONDITION_LAST);
    private final IndexedArray<NpcProfession, String> npcProfessionNames =
            strings(NPC_PROFESSION_FIRST, NPC_PROFESSION_LAST);
    private final IndexedArray<MonsterSpecialAttack, String> specialAttackNames =
            strings(SPECIAL_ATTACK_FIRST, SPECIAL_ATTACK_LAST);
    private final IndexedArray<MonsterSpecialAbility, String> monsterSpecialAbilityNames =
            strings(MONSTER_SPECIAL_ABILITY_FIRST, MONSTER_SPECIAL_ABILITY_LAST);
    private final IndexedArray<Mastery, String> skillValueShortTemplates = strings(MASTERY_FIRST, MASTERY_LAST);
    private String hpDescription = "";
    private String armourClassDescription = "";
    private String spDescription = "";
    private String characterConditionDescription = "";
    private String fastSpellDescription = "";
    private String ageDescription = "";
    private String levelDescription = "";
    private String expDescription = "";
    private String meleeAttackDescription = "";
    private String meleeDamageDescription = "";
    private String rangedAttackDescription = "";
    private String rangedDamageDescription = "";
    private String fireResDescription = "";
    private String airResDescription = "";
    private String waterResDescription = "";
    private String earthResDescription = "";
    private String mindResDescription = "";
    private String bodyResDescription = "";
    private String skillPointsDescription = "";

    private static <K extends Enum<K> & IntEnum> IndexedArray<K, String> strings(K first, K last) {
        return IndexedArray.filled(Segment.of(first, last), () -> "");
    }

    //----- (00452C49) --------------------------------------------------------
    public boolean initialize(ResourceManager resources) {
        return initialize(resources::eventsText);
    }

    boolean initialize(Function<String, Blob> eventsText) {
        // global.txt table structure: index | text (localized).
        for (String line : TableText.dataLines(eventsText.apply("global.txt"), 2)) {
            String[] tokens = TableText.cells(line, 2);
            LstrId i = LstrId.of(CommonSerialization.INT.deserialize(tokens[0]));
            localizationStrings.set(i, Transformations.unquote(tokens[1]));
        }

        // Only the Russian (Buka) localization uses `^`-tokens, see `sprintfex` in Mm7text_ru.
        hasSprintfexTokens = localizationStrings.values().stream().anyMatch(s -> s.indexOf('^') >= 0);

        // TODO(captainurist): should be moved to localization files eventually
        localizationStrings.set(LSTR_FMT_S_STOLE_D_ITEM, "%s stole %s!");
        localizationStrings.set(LSTR_FMT_RECOVERY_TIME_D, "Recovery time: %d");
        localizationStrings.set(LSTR_FMT_S_U_OUT_OF_U, "%s: %lu out of %lu");
        localizationStrings.set(LSTR_NOBODY_IS_IN_CONDITION, "Nobody is in a condition to do anything!");
        localizationStrings.set(LSTR_KEY_CONFLICT, "Please resolve all key conflicts!");
        localizationStrings.set(LSTR_RECOVERY_TIME_NA, "Recovery time: N/A");
        localizationStrings.set(LSTR_WAND_ALREADY_CHARGED, "Wand already charged!");
        localizationStrings.set(LSTR_ENERGY, "Energy");
        localizationStrings.set(LSTR_IMMOLATION_DAMAGE, "Immolation deals %d damage to %d target(s)");
        localizationStrings.set(LSTR_REMAINING_POWER, "Remaining power: %d");
        // TODO(captainurist): make it "%s is still recovering" with the character's name.
        localizationStrings.set(LSTR_PLAYER_IS_NOT_ACTIVE, "That player is not active");
        localizationStrings.set(LSTR_NEW_SAVE, "[New Save]");
        localizationStrings.set(LSTR_QUICKSAVE, "Quicksave");
        localizationStrings.set(LSTR_ARMOR_HALVED, "Armor Halved");
        localizationStrings.set(LSTR_S_HALVES_ARMOR_OF_S, "%s halves armor of %s");
        localizationStrings.set(LSTR_THE_CHEST_IS_FULL, "The chest is full!");

        specialAttackNames.set(SPECIAL_ATTACK_CURSE, "Curse");
        specialAttackNames.set(SPECIAL_ATTACK_WEAK, "Weaken");
        specialAttackNames.set(SPECIAL_ATTACK_SLEEP, "Sleep");
        specialAttackNames.set(SPECIAL_ATTACK_DRUNK, "Drunk"); // "Inebriate"?
        specialAttackNames.set(SPECIAL_ATTACK_INSANE, "Insanity");
        specialAttackNames.set(SPECIAL_ATTACK_POISON_WEAK, "Poison");
        specialAttackNames.set(SPECIAL_ATTACK_POISON_MEDIUM, "Poison");
        specialAttackNames.set(SPECIAL_ATTACK_POISON_SEVERE, "Poison");
        specialAttackNames.set(SPECIAL_ATTACK_DISEASE_WEAK, "Disease");
        specialAttackNames.set(SPECIAL_ATTACK_DISEASE_MEDIUM, "Disease");
        specialAttackNames.set(SPECIAL_ATTACK_DISEASE_SEVERE, "Disease");
        specialAttackNames.set(SPECIAL_ATTACK_PARALYZED, "Paralyze");
        specialAttackNames.set(SPECIAL_ATTACK_UNCONSCIOUS, "Knockout");
        specialAttackNames.set(SPECIAL_ATTACK_DEAD, "Death");
        specialAttackNames.set(SPECIAL_ATTACK_PETRIFIED, "Petrify");
        specialAttackNames.set(SPECIAL_ATTACK_ERADICATED, "Eradicate");
        specialAttackNames.set(SPECIAL_ATTACK_BREAK_ANY, "Break Item");
        specialAttackNames.set(SPECIAL_ATTACK_BREAK_ARMOR, "Break Armor");
        specialAttackNames.set(SPECIAL_ATTACK_BREAK_WEAPON, "Break Weapon");
        specialAttackNames.set(SPECIAL_ATTACK_STEAL, "Steal");
        specialAttackNames.set(SPECIAL_ATTACK_AGING, "Aging");
        specialAttackNames.set(SPECIAL_ATTACK_MANA_DRAIN, "SP Drain");
        specialAttackNames.set(SPECIAL_ATTACK_FEAR, "Fear");

        monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_MULTI_SHOT, "Multi-shot");
        monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_SUMMON, "Summoner");
        monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_EXPLODE, "Explodes");

        skillValueShortTemplates.set(MASTERY_NOVICE, "%d");
        skillValueShortTemplates.set(MASTERY_EXPERT, "%dE");
        skillValueShortTemplates.set(MASTERY_MASTER, "%dM");
        skillValueShortTemplates.set(MASTERY_GRANDMASTER, "%dG");

        initializeMm6ItemCategories();

        initializeMonthNames();
        initializeDayNames();
        initializeMoonPhaseNames();

        initializeClassNames(eventsText);
        initializeAttributeNames(eventsText);
        initializeSkillNames(eventsText);
        initializeCharacterConditionNames();

        initializeSpellSchoolNames();
        initializeSpellNames();

        initializeNpcProfessionNames();

        return true;
    }

    public String str(LstrId index) {
        return localizationStrings.get(index);
    }

    /**
     * Expands Buka-style `^`-tokens, see `sprintfex` in Mm7text_ru. A no-op for non-Buka localizations.
     *
     * `format` calls this internally, so most code never needs it. Call it directly only when displaying a string that
     * carries tokens without formatting it first - e.g. `className()` drawn standalone, where the gendered ending
     * falls back to masculine.
     *
     * @param str                       String to expand.
     * @return                          String with all `^`-tokens expanded.
     */
    public String expand(String str) {
        if (hasSprintfexTokens && str.indexOf('^') >= 0)
            return Mm7TextRu.sprintfex(str);
        return str;
    }

    public String format(LstrId index, Object... args) {
        // TODO(captainurist): what if fmt throws?
        return expand(Format.sprintf(str(index), args));
    }

    public String dayName(int index) {
        return dayNames[index];
    }

    public String monthName(int index) {
        return monthNames[index];
    }

    public String moonPhaseName(int index) {
        return moonPhaseNames[index];
    }

    public String spellSchoolName(MagicSchool index) {
        return spellSchoolNames.get(index);
    }

    public String partyBuffName(PartyBuff index) {
        return partyBuffNames.get(index);
    }

    public String characterBuffName(CharacterBuff index) {
        return characterBuffNames.get(index);
    }

    public String actorBuffName(ActorBuff index) {
        return actorBuffNames.get(index);
    }

    public String className(CharacterClass index) {
        return classNames.get(index);
    }

    public String classDescription(CharacterClass index) {
        return classDescriptions.get(index);
    }

    public String attributeName(Attribute index) {
        return attributeNames.get(index);
    }

    public String attributeDescription(Attribute index) {
        return attributeDescriptions.get(index);
    }

    public String skillName(Skill index) {
        return skillNames.get(index);
    }

    public String skillValueShortString(CombinedSkillValue skillValue) {
        if (skillValue.mastery() == MASTERY_NONE)
            return "";

        return Format.sprintf(skillValueShortTemplates.get(skillValue.mastery()), skillValue.level());
    }

    public String masteryName(Mastery mastery) {
        return switch (mastery) {
            case MASTERY_NOVICE -> str(LSTR_NORMAL);
            case MASTERY_EXPERT -> str(LSTR_EXPERT);
            case MASTERY_MASTER -> str(LSTR_MASTER);
            case MASTERY_GRANDMASTER -> str(LSTR_GRAND_1);
            default -> {
                assert false;
                yield "";
            }
        };
    }

    public String masteryNameLong(Mastery mastery) {
        return mastery == MASTERY_GRANDMASTER ? str(LSTR_GRANDMASTER) : masteryName(mastery);
    }

    public String skillDescription(Skill index) {
        return skillDescriptions.get(index);
    }

    public String skillDescription(Skill index, Mastery mastery) {
        return switch (mastery) {
            case MASTERY_NOVICE -> skillDescriptionNormal(index);
            case MASTERY_EXPERT -> skillDescriptionExpert(index);
            case MASTERY_MASTER -> skillDescriptionMaster(index);
            case MASTERY_GRANDMASTER -> skillDescriptionGrand(index);
            default -> {
                assert false;
                yield "";
            }
        };
    }

    public String skillDescriptionNormal(Skill index) {
        return skillDescriptionsNormal.get(index);
    }

    public String skillDescriptionExpert(Skill index) {
        return skillDescriptionsExpert.get(index);
    }

    public String skillDescriptionMaster(Skill index) {
        return skillDescriptionsMaster.get(index);
    }

    public String skillDescriptionGrand(Skill index) {
        return skillDescriptionsGrand.get(index);
    }

    public String characterConditionName(Condition index) {
        return characterConditions.get(index);
    }

    public String amPm(boolean isPm) {
        return str(isPm ? LSTR_PM : LSTR_AM);
    }

    public String npcProfessionName(NpcProfession prof) {
        return npcProfessionNames.get(prof);
    }

    public String specialAttackName(MonsterSpecialAttack index) {
        return specialAttackNames.get(index);
    }

    public String monsterSpecialAbilityName(MonsterSpecialAbility index) {
        return monsterSpecialAbilityNames.get(index);
    }

    public String hpDescription() {
        return hpDescription;
    }

    public String armourClassDescription() {
        return armourClassDescription;
    }

    public String spDescription() {
        return spDescription;
    }

    public String characterConditionDescription() {
        return characterConditionDescription;
    }

    public String fastSpellDescription() {
        return fastSpellDescription;
    }

    public String ageDescription() {
        return ageDescription;
    }

    public String levelDescription() {
        return levelDescription;
    }

    public String expDescription() {
        return expDescription;
    }

    public String meleeAttackDescription() {
        return meleeAttackDescription;
    }

    public String meleeDamageDescription() {
        return meleeDamageDescription;
    }

    public String rangedAttackDescription() {
        return rangedAttackDescription;
    }

    public String rangedDamageDescription() {
        return rangedDamageDescription;
    }

    public String fireResistanceDescription() {
        return fireResDescription;
    }

    public String airResistanceDescription() {
        return airResDescription;
    }

    public String waterResistanceDescription() {
        return waterResDescription;
    }

    public String earthResistanceDescription() {
        return earthResDescription;
    }

    public String mindResistanceDescription() {
        return mindResDescription;
    }

    public String bodyResistanceDescription() {
        return bodyResDescription;
    }

    public String skillPointsDescription() {
        return skillPointsDescription;
    }

    private void initializeSpellNames() {
        partyBuffNames.set(PARTY_BUFF_RESIST_AIR, str(LSTR_AIR_RES));
        partyBuffNames.set(PARTY_BUFF_RESIST_BODY, str(LSTR_BODY_RES));
        partyBuffNames.set(PARTY_BUFF_DAY_OF_GODS, str(LSTR_DAY_OF_THE_GODS));
        partyBuffNames.set(PARTY_BUFF_DETECT_LIFE, str(LSTR_DETECT_LIFE));
        partyBuffNames.set(PARTY_BUFF_RESIST_EARTH, str(LSTR_EARTH_RES));
        partyBuffNames.set(PARTY_BUFF_FEATHER_FALL, str(LSTR_FEATHER_FALL));
        partyBuffNames.set(PARTY_BUFF_RESIST_FIRE, str(LSTR_FIRE_RES));
        partyBuffNames.set(PARTY_BUFF_FLY, str(LSTR_FLY));
        partyBuffNames.set(PARTY_BUFF_HASTE, str(LSTR_HASTE));
        partyBuffNames.set(PARTY_BUFF_HEROISM, str(LSTR_HEROISM));
        partyBuffNames.set(PARTY_BUFF_IMMOLATION, str(LSTR_IMMOLATION));
        partyBuffNames.set(PARTY_BUFF_INVISIBILITY, str(LSTR_INVISIBILITY));
        partyBuffNames.set(PARTY_BUFF_RESIST_MIND, str(LSTR_MIND_RES));
        partyBuffNames.set(PARTY_BUFF_PROTECTION_FROM_MAGIC, str(LSTR_PROT_MAGIC));
        partyBuffNames.set(PARTY_BUFF_SHIELD, str(LSTR_SHIELD));
        partyBuffNames.set(PARTY_BUFF_STONE_SKIN, str(LSTR_STONESKIN));
        partyBuffNames.set(PARTY_BUFF_TORCHLIGHT, str(LSTR_TORCH_LIGHT));
        partyBuffNames.set(PARTY_BUFF_RESIST_WATER, str(LSTR_WATER_RES));
        partyBuffNames.set(PARTY_BUFF_WATER_WALK, str(LSTR_WATER_WALK));
        partyBuffNames.set(PARTY_BUFF_WIZARD_EYE, str(LSTR_WIZARD_EYE));

        characterBuffNames.set(CHARACTER_BUFF_RESIST_AIR, str(LSTR_AIR_RES));
        characterBuffNames.set(CHARACTER_BUFF_BLESS, str(LSTR_BLESS));
        characterBuffNames.set(CHARACTER_BUFF_RESIST_BODY, str(LSTR_BODY_RES));
        characterBuffNames.set(CHARACTER_BUFF_RESIST_EARTH, str(LSTR_EARTH_RES));
        characterBuffNames.set(CHARACTER_BUFF_FATE, str(LSTR_FATE));
        characterBuffNames.set(CHARACTER_BUFF_RESIST_FIRE, str(LSTR_FIRE_RES));
        characterBuffNames.set(CHARACTER_BUFF_HAMMERHANDS, str(LSTR_HAMMERHANDS));
        characterBuffNames.set(CHARACTER_BUFF_HASTE, str(LSTR_HASTE));
        characterBuffNames.set(CHARACTER_BUFF_HEROISM, str(LSTR_HEROISM));
        characterBuffNames.set(CHARACTER_BUFF_RESIST_MIND, str(LSTR_MIND_RES));
        characterBuffNames.set(CHARACTER_BUFF_PAIN_REFLECTION, str(LSTR_PAIN_REFLECTION));
        characterBuffNames.set(CHARACTER_BUFF_PRESERVATION, str(LSTR_PRESERVATION));
        characterBuffNames.set(CHARACTER_BUFF_REGENERATION, str(LSTR_REGENERATION));
        characterBuffNames.set(CHARACTER_BUFF_SHIELD, str(LSTR_SHIELD));
        characterBuffNames.set(CHARACTER_BUFF_STONESKIN, str(LSTR_STONESKIN));
        characterBuffNames.set(CHARACTER_BUFF_ACCURACY, str(LSTR_TEMP_ACCURACY));
        characterBuffNames.set(CHARACTER_BUFF_ENDURANCE, str(LSTR_TEMP_ENDURANCE));
        characterBuffNames.set(CHARACTER_BUFF_INTELLIGENCE, str(LSTR_TEMP_INTELLIGENCE));
        characterBuffNames.set(CHARACTER_BUFF_LUCK, str(LSTR_TEMP_LUCK));
        characterBuffNames.set(CHARACTER_BUFF_STRENGTH, str(LSTR_TEMP_MIGHT));
        characterBuffNames.set(CHARACTER_BUFF_PERSONALITY, str(LSTR_TEMP_PERSONALITY));
        characterBuffNames.set(CHARACTER_BUFF_SPEED, str(LSTR_TEMP_SPEED));
        characterBuffNames.set(CHARACTER_BUFF_RESIST_WATER, str(LSTR_WATER_RES));
        characterBuffNames.set(CHARACTER_BUFF_WATER_WALK, str(LSTR_WATER_BREATHING));

        actorBuffNames.set(ACTOR_BUFF_CHARM, str(LSTR_CHARMED));
        actorBuffNames.set(ACTOR_BUFF_SUMMONED, str(LSTR_SUMMONED));
        actorBuffNames.set(ACTOR_BUFF_SHRINK, str(LSTR_SHRUNK));
        actorBuffNames.set(ACTOR_BUFF_AFRAID, str(LSTR_AFRAID));
        actorBuffNames.set(ACTOR_BUFF_STONED, str(LSTR_STONED));
        actorBuffNames.set(ACTOR_BUFF_PARALYZED, str(LSTR_PARALYZED));
        actorBuffNames.set(ACTOR_BUFF_SLOWED, str(LSTR_SLOWED));
        actorBuffNames.set(ACTOR_BUFF_BERSERK, str(LSTR_BERSERK));
        actorBuffNames.set(ACTOR_BUFF_HALVED_ARMOR, str(LSTR_ARMOR_HALVED));
        actorBuffNames.set(ACTOR_BUFF_MASS_DISTORTION, "");
        actorBuffNames.set(ACTOR_BUFF_FATE, str(LSTR_FATE));
        actorBuffNames.set(ACTOR_BUFF_ENSLAVED, str(LSTR_ENSLAVED));
        actorBuffNames.set(ACTOR_BUFF_DAY_OF_PROTECTION, str(LSTR_DAY_OF_PROTECTION));
        actorBuffNames.set(ACTOR_BUFF_HOUR_OF_POWER, str(LSTR_HOUR_OF_POWER));
        actorBuffNames.set(ACTOR_BUFF_SHIELD, str(LSTR_SHIELD));
        actorBuffNames.set(ACTOR_BUFF_STONESKIN, str(LSTR_STONESKIN));
        actorBuffNames.set(ACTOR_BUFF_BLESS, str(LSTR_BLESS));
        actorBuffNames.set(ACTOR_BUFF_HEROISM, str(LSTR_HEROISM));
        actorBuffNames.set(ACTOR_BUFF_HASTE, str(LSTR_HASTE));
        actorBuffNames.set(ACTOR_BUFF_PAIN_REFLECTION, str(LSTR_PAIN_REFLECTION));
        actorBuffNames.set(ACTOR_BUFF_HAMMERHANDS, str(LSTR_HAMMERHANDS));
    }

    private void initializeNpcProfessionNames() {
        npcProfessionNames.set(NPC_PROFESSION_SMITH, str(LSTR_SMITH));
        npcProfessionNames.set(NPC_PROFESSION_ARMORER, str(LSTR_ARMORER));
        npcProfessionNames.set(NPC_PROFESSION_ALCHEMIST, str(LSTR_ALCHEMIST));
        npcProfessionNames.set(NPC_PROFESSION_SCHOLAR, str(LSTR_SCHOLAR));
        npcProfessionNames.set(NPC_PROFESSION_GUIDE, str(LSTR_GUIDE));
        npcProfessionNames.set(NPC_PROFESSION_TRACKER, str(LSTR_TRACKER));
        npcProfessionNames.set(NPC_PROFESSION_PATHFINDER, str(LSTR_PATHFINDER));
        npcProfessionNames.set(NPC_PROFESSION_SAILOR, str(LSTR_SAILOR));
        npcProfessionNames.set(NPC_PROFESSION_NAVIGATOR, str(LSTR_NAVIGATOR));
        npcProfessionNames.set(NPC_PROFESSION_HEALER, str(LSTR_HEALER));
        npcProfessionNames.set(NPC_PROFESSION_EXPERT_HEALER, str(LSTR_EXPERT_HEALER));
        npcProfessionNames.set(NPC_PROFESSION_MASTER_HEALER, str(LSTR_MASTER_HEALER));
        npcProfessionNames.set(NPC_PROFESSION_TEACHER, str(LSTR_TEACHER));
        npcProfessionNames.set(NPC_PROFESSION_INSTRUCTOR, str(LSTR_INSTRUCTOR));
        npcProfessionNames.set(NPC_PROFESSION_ARMS_MASTER, str(LSTR_ARMS_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_WEAPONS_MASTER, str(LSTR_WEAPONS_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_APPRENTICE, str(LSTR_APPRENTICE));
        npcProfessionNames.set(NPC_PROFESSION_MYSTIC, str(LSTR_MYSTIC));
        npcProfessionNames.set(NPC_PROFESSION_SPELL_MASTER, str(LSTR_SPELL_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_TRADER, str(LSTR_TRADER));
        npcProfessionNames.set(NPC_PROFESSION_MERCHANT, str(LSTR_MERCHANT));
        npcProfessionNames.set(NPC_PROFESSION_SCOUT, str(LSTR_SCOUT));
        npcProfessionNames.set(NPC_PROFESSION_HERBALIST, str(LSTR_HERBALIST));
        npcProfessionNames.set(NPC_PROFESSION_APOTHECARY, str(LSTR_APOTHECARY));
        npcProfessionNames.set(NPC_PROFESSION_TINKER, str(LSTR_TINKER));
        npcProfessionNames.set(NPC_PROFESSION_LOCKSMITH, str(LSTR_LOCKSMITH));
        npcProfessionNames.set(NPC_PROFESSION_FOOL, str(LSTR_FOOL));
        npcProfessionNames.set(NPC_PROFESSION_CHIMNEY_SWEEP, str(LSTR_CHIMNEY_SWEEP));
        npcProfessionNames.set(NPC_PROFESSION_PORTER, str(LSTR_PORTER));
        npcProfessionNames.set(NPC_PROFESSION_QUARTER_MASTER, str(LSTR_QUARTER_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_FACTOR, str(LSTR_FACTOR));
        npcProfessionNames.set(NPC_PROFESSION_BANKER, str(LSTR_BANKER));
        npcProfessionNames.set(NPC_PROFESSION_COOK, str(LSTR_COOK));
        npcProfessionNames.set(NPC_PROFESSION_CHEF, str(LSTR_CHEF));
        npcProfessionNames.set(NPC_PROFESSION_HORSEMAN, str(LSTR_HORSEMAN));
        npcProfessionNames.set(NPC_PROFESSION_BARD, str(LSTR_BARD));
        npcProfessionNames.set(NPC_PROFESSION_ENCHANTER, str(LSTR_ENCHANTER));
        npcProfessionNames.set(NPC_PROFESSION_CARTOGRAPHER, str(LSTR_CARTOGRAPHER));
        npcProfessionNames.set(NPC_PROFESSION_WIND_MASTER, str(LSTR_WIND_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_WATER_MASTER, str(LSTR_WATER_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_GATE_MASTER, str(LSTR_GATE_MASTER));
        npcProfessionNames.set(NPC_PROFESSION_CHAPLAIN, str(LSTR_CHAPLAIN));
        npcProfessionNames.set(NPC_PROFESSION_PIPER, str(LSTR_PIPER));
        npcProfessionNames.set(NPC_PROFESSION_EXPLORER, str(LSTR_EXPLORER));
        npcProfessionNames.set(NPC_PROFESSION_PIRATE, str(LSTR_PIRATE));
        npcProfessionNames.set(NPC_PROFESSION_SQUIRE, str(LSTR_SQUIRE));
        npcProfessionNames.set(NPC_PROFESSION_PSYCHIC, str(LSTR_PSYCHIC));
        npcProfessionNames.set(NPC_PROFESSION_GYPSY, str(LSTR_GYPSY));
        npcProfessionNames.set(NPC_PROFESSION_DIPLOMAT, str(LSTR_DIPLOMAT));
        npcProfessionNames.set(NPC_PROFESSION_DUPER, str(LSTR_DUPER));
        npcProfessionNames.set(NPC_PROFESSION_BURGLAR, str(LSTR_BURGLAR));
        npcProfessionNames.set(NPC_PROFESSION_FALLEN_WIZARD, str(LSTR_FALLEN_WIZARD));
        npcProfessionNames.set(NPC_PROFESSION_ACOLYTE, str(LSTR_ACOLYTE));
        npcProfessionNames.set(NPC_PROFESSION_INITIATE, str(LSTR_INITIATE));
        npcProfessionNames.set(NPC_PROFESSION_PRELATE, str(LSTR_PRELATE));
        npcProfessionNames.set(NPC_PROFESSION_MONK, str(LSTR_MONK));
        npcProfessionNames.set(NPC_PROFESSION_SAGE, str(LSTR_SAGE));
        npcProfessionNames.set(NPC_PROFESSION_HUNTER, str(LSTR_HUNTER));
    }

    private void initializeCharacterConditionNames() {
        characterConditions.set(CONDITION_CURSED, str(LSTR_CURSED));
        characterConditions.set(CONDITION_WEAK, str(LSTR_WEAK));
        characterConditions.set(CONDITION_SLEEP, str(LSTR_ASLEEP));
        characterConditions.set(CONDITION_FEAR, str(LSTR_AFRAID));
        characterConditions.set(CONDITION_DRUNK, str(LSTR_DRUNK));
        characterConditions.set(CONDITION_INSANE, str(LSTR_INSANE));
        characterConditions.set(CONDITION_POISON_WEAK, str(LSTR_POISON));
        characterConditions.set(CONDITION_DISEASE_WEAK, str(LSTR_DISEASED));
        characterConditions.set(CONDITION_POISON_MEDIUM, str(LSTR_POISON));
        characterConditions.set(CONDITION_DISEASE_MEDIUM, str(LSTR_DISEASED));
        characterConditions.set(CONDITION_POISON_SEVERE, str(LSTR_POISON));
        characterConditions.set(CONDITION_DISEASE_SEVERE, str(LSTR_DISEASED));
        characterConditions.set(CONDITION_PARALYZED, str(LSTR_PARALYZED));
        characterConditions.set(CONDITION_UNCONSCIOUS, str(LSTR_UNCONSCIOUS));
        characterConditions.set(CONDITION_DEAD, str(LSTR_DEAD));
        characterConditions.set(CONDITION_PETRIFIED, str(LSTR_STONED));
        characterConditions.set(CONDITION_ERADICATED, str(LSTR_ERADICATED));
        characterConditions.set(CONDITION_ZOMBIE, str(LSTR_ZOMBIE));
        characterConditions.set(CONDITION_GOOD, str(LSTR_GOOD));
    }

    private void initializeSkillNames(Function<String, Blob> eventsText) {
        skillNames.set(SKILL_STAFF, str(LSTR_STAFF));
        skillNames.set(SKILL_SWORD, str(LSTR_SWORD));
        skillNames.set(SKILL_DAGGER, str(LSTR_DAGGER));
        skillNames.set(SKILL_AXE, str(LSTR_AXE));
        skillNames.set(SKILL_SPEAR, str(LSTR_SPEAR));
        skillNames.set(SKILL_BOW, str(LSTR_BOW));
        skillNames.set(SKILL_MACE, str(LSTR_MACE));
        skillNames.set(SKILL_BLASTER, str(LSTR_BLASTER));
        skillNames.set(SKILL_SHIELD, str(LSTR_SHIELD));
        skillNames.set(SKILL_LEATHER, str(LSTR_LEATHER));
        skillNames.set(SKILL_CHAIN, str(LSTR_CHAIN));
        skillNames.set(SKILL_PLATE, str(LSTR_PLATE));
        skillNames.set(SKILL_FIRE, str(LSTR_FIRE_MAGIC));
        skillNames.set(SKILL_AIR, str(LSTR_AIR_MAGIC));
        skillNames.set(SKILL_WATER, str(LSTR_WATER_MAGIC));
        skillNames.set(SKILL_EARTH, str(LSTR_EARTH_MAGIC));
        skillNames.set(SKILL_SPIRIT, str(LSTR_SPIRIT_MAGIC));
        skillNames.set(SKILL_MIND, str(LSTR_MIND_MAGIC));
        skillNames.set(SKILL_BODY, str(LSTR_BODY_MAGIC));
        skillNames.set(SKILL_LIGHT, str(LSTR_LIGHT_MAGIC));
        skillNames.set(SKILL_DARK, str(LSTR_DARK_MAGIC));
        skillNames.set(SKILL_ITEM_ID, str(LSTR_IDENTIFY_ITEM));
        skillNames.set(SKILL_MERCHANT, str(LSTR_MERCHANT));
        skillNames.set(SKILL_REPAIR, str(LSTR_REPAIR_ITEM));
        skillNames.set(SKILL_BODYBUILDING, str(LSTR_BODY_BUILDING));
        skillNames.set(SKILL_MEDITATION, str(LSTR_MEDITATION));
        skillNames.set(SKILL_PERCEPTION, str(LSTR_PERCEPTION));
        skillNames.set(SKILL_DIPLOMACY, str(LSTR_DIPLOMACY));
        skillNames.set(SKILL_THIEVERY, str(LSTR_THIEVERY));
        skillNames.set(SKILL_TRAP_DISARM, str(LSTR_DISARM_TRAP));
        skillNames.set(SKILL_DODGE, str(LSTR_DODGING));
        skillNames.set(SKILL_UNARMED, str(LSTR_UNARMED));
        skillNames.set(SKILL_MONSTER_ID, str(LSTR_IDENTIFY_MONSTER));
        skillNames.set(SKILL_ARMSMASTER, str(LSTR_ARMSMASTER));
        skillNames.set(SKILL_STEALING, str(LSTR_STEALING));
        skillNames.set(SKILL_ALCHEMY, str(LSTR_ALCHEMY));
        skillNames.set(SKILL_LEARNING, str(LSTR_LEARNING));
        skillNames.set(SKILL_INVALID, str(LSTR_NONE)); // "None", used during character creation.

        // TODO(captainurist): Not currently used anywhere
        // _skillNames.set(SKILL_CLUB, str(LSTR_CLUB));
        // _skillDescriptions.set(SKILL_CLUB, "Everyone is able to wield a club without any prior training and bonk "
        //         + "anything with it. But there is not much room to improve finesse or mastery for such a rudimentary "
        //         + "weapon though. So don't expect to become thwonking killer and devastating anyone beyond weaklings.");

        // skilldes.txt table structure: name | description | normal | expert | master | grandmaster (all fields
        // localized).
        List<String> lines = TableText.dataLines(eventsText.apply("skilldes.txt"), 1);
        Segment<Skill> skills = CharacterEnumFunctions.allVisibleSkills();
        for (int row = 0; row < Math.min(lines.size(), skills.size()); row++) {
            Skill i = skills.get(row);
            String[] tokens = TableText.cells(lines.get(row), 6);
            skillDescriptions.set(i, Transformations.unquote(tokens[1]));
            skillDescriptionsNormal.set(i, Transformations.unquote(tokens[2]));
            skillDescriptionsExpert.set(i, Transformations.unquote(tokens[3]));
            skillDescriptionsMaster.set(i, Transformations.unquote(tokens[4]));
            skillDescriptionsGrand.set(i, Transformations.unquote(tokens[5]));
        }
    }

    private void initializeClassNames(Function<String, Blob> eventsText) {
        classNames.set(CLASS_KNIGHT, str(LSTR_KNIGHT));
        classNames.set(CLASS_CAVALIER, str(LSTR_CAVALIER));
        classNames.set(CLASS_CHAMPION, str(LSTR_CHAMPION));
        classNames.set(CLASS_BLACK_KNIGHT, str(LSTR_BLACK_KNIGHT));

        classNames.set(CLASS_THIEF, str(LSTR_THIEF));
        classNames.set(CLASS_ROGUE, str(LSTR_ROGUE));
        classNames.set(CLASS_SPY, str(LSTR_SPY));
        classNames.set(CLASS_ASSASSIN, str(LSTR_ASSASSIN));

        classNames.set(CLASS_MONK, str(LSTR_MONK));
        classNames.set(CLASS_INITIATE, str(LSTR_INITIATE));
        classNames.set(CLASS_MASTER, str(LSTR_MASTER));
        classNames.set(CLASS_NINJA, str(LSTR_NINJA));

        classNames.set(CLASS_PALADIN, str(LSTR_PALADIN));
        classNames.set(CLASS_CRUSADER, str(LSTR_CRUSADER));
        classNames.set(CLASS_HERO, str(LSTR_HERO));
        classNames.set(CLASS_VILLIAN, str(LSTR_VILLAIN));

        classNames.set(CLASS_ARCHER, str(LSTR_ARCHER));
        classNames.set(CLASS_WARRIOR_MAGE, str(LSTR_WARRIOR_MAGE));
        classNames.set(CLASS_MASTER_ARCHER, str(LSTR_MASTER_ARCHER));
        classNames.set(CLASS_SNIPER, str(LSTR_SNIPER));

        classNames.set(CLASS_RANGER, str(LSTR_RANGER));
        classNames.set(CLASS_HUNTER, str(LSTR_HUNTER));
        classNames.set(CLASS_RANGER_LORD, str(LSTR_RANGER_LORD));
        classNames.set(CLASS_BOUNTY_HUNTER, str(LSTR_BOUNTY_HUNTER));

        classNames.set(CLASS_CLERIC, str(LSTR_CLERIC));
        classNames.set(CLASS_PRIEST, str(LSTR_PRIEST));
        classNames.set(CLASS_PRIEST_OF_SUN, str(LSTR_PRIEST_OF_LIGHT));
        classNames.set(CLASS_PRIEST_OF_MOON, str(LSTR_PRIEST_OF_DARK));

        classNames.set(CLASS_DRUID, str(LSTR_DRUID));
        classNames.set(CLASS_GREAT_DRUID, str(LSTR_GREATER_DRUID));
        classNames.set(CLASS_ARCH_DRUID, str(LSTR_ARCH_DRUID));
        classNames.set(CLASS_WARLOCK, str(LSTR_WARLOCK));

        classNames.set(CLASS_SORCERER, str(LSTR_SORCERER));
        classNames.set(CLASS_WIZARD, str(LSTR_WIZARD));
        classNames.set(CLASS_ARCHAMGE, str(LSTR_ARCHMAGE));
        classNames.set(CLASS_LICH, str(LSTR_LICH));

        // class.txt table structure: name (localized) | description (localized) | base class name (not localized, not
        // used).
        List<String> lines = TableText.dataLines(eventsText.apply("class.txt"), 1);
        Segment<CharacterClass> classes = classDescriptions.indices();
        for (int row = 0; row < Math.min(lines.size(), classes.size()); row++)
            classDescriptions.set(classes.get(row), Transformations.unquote(TableText.cells(lines.get(row), 3)[1]));
    }

    //----- (00452B95) --------------------------------------------------------
    private void initializeMm6ItemCategories() {
        mm6ItemCategories[0] = str(LSTR_CLUB);
        mm6ItemCategories[1] = str(LSTR_STAFF);
        mm6ItemCategories[2] = str(LSTR_SWORD);
        mm6ItemCategories[3] = str(LSTR_DAGGER);
        mm6ItemCategories[4] = str(LSTR_AXE);
        mm6ItemCategories[5] = str(LSTR_SPEAR);
        mm6ItemCategories[6] = str(LSTR_BOW);
        mm6ItemCategories[7] = str(LSTR_MACE);
        mm6ItemCategories[8] = str(LSTR_BLASTER);
        mm6ItemCategories[9] = str(LSTR_SHIELD);
        mm6ItemCategories[10] = str(LSTR_LEATHER);
        mm6ItemCategories[11] = str(LSTR_CHAIN);
        mm6ItemCategories[12] = str(LSTR_PLATE);
        mm6ItemCategories[13] = str(LSTR_MISC);
    }

    //----- (00413FF1) --------------------------------------------------------
    private void initializeMonthNames() {
        monthNames[0] = str(LSTR_JANUARY);
        monthNames[1] = str(LSTR_FEBRUARY);
        monthNames[2] = str(LSTR_MARCH);
        monthNames[3] = str(LSTR_APRIL);
        monthNames[4] = str(LSTR_MAY);
        monthNames[5] = str(LSTR_JUNE);
        monthNames[6] = str(LSTR_JULY);
        monthNames[7] = str(LSTR_AUGUST);
        monthNames[8] = str(LSTR_SEPTEMBER);
        monthNames[9] = str(LSTR_OCTOBER);
        monthNames[10] = str(LSTR_NOVEMBER);
        monthNames[11] = str(LSTR_DECEMBER);
    }

    //----- (0041406F) --------------------------------------------------------
    private void initializeDayNames() {
        dayNames[0] = str(LSTR_MONDAY);
        dayNames[1] = str(LSTR_TUESDAY);
        dayNames[2] = str(LSTR_WEDNESDAY);
        dayNames[3] = str(LSTR_THURSDAY);
        dayNames[4] = str(LSTR_FRIDAY);
        dayNames[5] = str(LSTR_SATURDAY);
        dayNames[6] = str(LSTR_SUNDAY);
    }

    //----- (004140BB) --------------------------------------------------------
    private void initializeSpellSchoolNames() {
        spellSchoolNames.set(MAGIC_SCHOOL_FIRE, str(LSTR_FIRE));
        spellSchoolNames.set(MAGIC_SCHOOL_AIR, str(LSTR_AIR));
        spellSchoolNames.set(MAGIC_SCHOOL_WATER, str(LSTR_WATER));
        spellSchoolNames.set(MAGIC_SCHOOL_EARTH, str(LSTR_EARTH));
        spellSchoolNames.set(MAGIC_SCHOOL_SPIRIT, str(LSTR_SPIRIT));
        spellSchoolNames.set(MAGIC_SCHOOL_MIND, str(LSTR_MIND));
        spellSchoolNames.set(MAGIC_SCHOOL_BODY, str(LSTR_BODY));
        spellSchoolNames.set(MAGIC_SCHOOL_LIGHT, str(LSTR_LIGHT));
        spellSchoolNames.set(MAGIC_SCHOOL_DARK, str(LSTR_DARK));
    }

    //----- (0041411B) --------------------------------------------------------
    private void initializeAttributeNames(Function<String, Blob> eventsText) {
        attributeNames.set(ATTRIBUTE_MIGHT, str(LSTR_MIGHT));
        attributeNames.set(ATTRIBUTE_INTELLIGENCE, str(LSTR_INTELLECT));
        attributeNames.set(ATTRIBUTE_PERSONALITY, str(LSTR_PERSONALITY));
        attributeNames.set(ATTRIBUTE_ENDURANCE, str(LSTR_ENDURANCE));
        attributeNames.set(ATTRIBUTE_ACCURACY, str(LSTR_ACCURACY));
        attributeNames.set(ATTRIBUTE_SPEED, str(LSTR_SPEED));
        attributeNames.set(ATTRIBUTE_LUCK, str(LSTR_LUCK));

        // stats.txt table structure: name | description (all fields localized).
        List<String> lines = TableText.dataLines(eventsText.apply("stats.txt"), 1);
        String[] statsDescs = new String[26];
        for (int row = 0; row < statsDescs.length; row++)
            statsDescs[row] = row < lines.size() ? Transformations.unquote(TableText.cells(lines.get(row), 2)[1]) : "";
        for (Attribute i : attributeDescriptions.indices())
            attributeDescriptions.set(i, statsDescs[i.value()]);
        hpDescription = statsDescs[7];
        armourClassDescription = statsDescs[8];
        spDescription = statsDescs[9];
        characterConditionDescription = statsDescs[10];
        fastSpellDescription = statsDescs[11];
        ageDescription = statsDescs[12];
        levelDescription = statsDescs[13];
        expDescription = statsDescs[14];
        meleeAttackDescription = statsDescs[15];
        meleeDamageDescription = statsDescs[16];
        rangedAttackDescription = statsDescs[17];
        rangedDamageDescription = statsDescs[18];
        fireResDescription = statsDescs[19];
        airResDescription = statsDescs[20];
        waterResDescription = statsDescs[21];
        earthResDescription = statsDescs[22];
        mindResDescription = statsDescs[23];
        bodyResDescription = statsDescs[24];
        skillPointsDescription = statsDescs[25];
    }

    //----- (00410AF5) --------------------------------------------------------
    private void initializeMoonPhaseNames() {
        moonPhaseNames[0] = str(LSTR_NEW);
        moonPhaseNames[1] = str(LSTR_QUARTER);
        moonPhaseNames[2] = str(LSTR_HALF);
        moonPhaseNames[3] = str(LSTR_THREE_QUARTER);
        moonPhaseNames[4] = str(LSTR_FULL);
    }

    public static String nameAndTitle(String name, String title) {
        return localization.format(LSTR_S_THE_S, name, title);
    }

    public static String nameAndTitle(String name, CharacterClass class_type) {
        return nameAndTitle(name, localization.className(class_type));
    }

    public static String nameAndTitle(String name, NpcProfession profession) {
        return nameAndTitle(name, localization.npcProfessionName(profession));
    }

    public static String nameAndTitle(NPCData npc) {
        if (!npc.name.isEmpty()) {
            if (npc.profession != NPC_PROFESSION_NONE)
                return nameAndTitle(npc.name, npc.profession);

            return npc.name;
        }

        return "";
    }
}
