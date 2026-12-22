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

    private final IndexedArray<LstrId, String> _localizationStrings = strings(LSTR_FIRST, LSTR_LAST);
    private boolean _hasSprintfexTokens = false;

    private final String[] _mm6ItemCategories = new String[14];
    private final String[] _monthNames = new String[12];
    private final String[] _dayNames = new String[7];
    private final String[] _moonPhaseNames = new String[5];
    private final IndexedArray<MagicSchool, String> _spellSchoolNames = strings(MAGIC_SCHOOL_FIRST, MAGIC_SCHOOL_LAST);
    private final IndexedArray<PartyBuff, String> _partyBuffNames = strings(PARTY_BUFF_FIRST, PARTY_BUFF_LAST);
    private final IndexedArray<CharacterBuff, String> _characterBuffNames =
            strings(CHARACTER_BUFF_FIRST, CHARACTER_BUFF_LAST);
    private final IndexedArray<ActorBuff, String> _actorBuffNames = strings(ACTOR_BUFF_FIRST, ACTOR_BUFF_LAST);
    private final IndexedArray<CharacterClass, String> _classNames = strings(CLASS_FIRST, CLASS_LAST);
    private final IndexedArray<CharacterClass, String> _classDescriptions = strings(CLASS_FIRST, CLASS_LAST);
    private final IndexedArray<Attribute, String> _attributeNames = strings(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT);
    private final IndexedArray<Attribute, String> _attributeDescriptions =
            strings(ATTRIBUTE_FIRST_STAT, ATTRIBUTE_LAST_STAT);
    private final IndexedArray<Skill, String> _skillNames = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> _skillDescriptions = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> _skillDescriptionsNormal = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> _skillDescriptionsExpert = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> _skillDescriptionsMaster = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Skill, String> _skillDescriptionsGrand = strings(SKILL_INVALID, SKILL_LAST_VISIBLE);
    private final IndexedArray<Condition, String> _characterConditions = strings(CONDITION_FIRST, CONDITION_LAST);
    private final IndexedArray<NpcProfession, String> _npcProfessionNames =
            strings(NPC_PROFESSION_FIRST, NPC_PROFESSION_LAST);
    private final IndexedArray<MonsterSpecialAttack, String> _specialAttackNames =
            strings(SPECIAL_ATTACK_FIRST, SPECIAL_ATTACK_LAST);
    private final IndexedArray<MonsterSpecialAbility, String> _monsterSpecialAbilityNames =
            strings(MONSTER_SPECIAL_ABILITY_FIRST, MONSTER_SPECIAL_ABILITY_LAST);
    private final IndexedArray<Mastery, String> _skillValueShortTemplates = strings(MASTERY_FIRST, MASTERY_LAST);
    private String _hpDescription = "";
    private String _armourClassDescription = "";
    private String _spDescription = "";
    private String _characterConditionDescription = "";
    private String _fastSpellDescription = "";
    private String _ageDescription = "";
    private String _levelDescription = "";
    private String _expDescription = "";
    private String _meleeAttackDescription = "";
    private String _meleeDamageDescription = "";
    private String _rangedAttackDescription = "";
    private String _rangedDamageDescription = "";
    private String _fireResDescription = "";
    private String _airResDescription = "";
    private String _waterResDescription = "";
    private String _earthResDescription = "";
    private String _mindResDescription = "";
    private String _bodyResDescription = "";
    private String _skillPointsDescription = "";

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
            _localizationStrings.set(i, Transformations.unquote(tokens[1]));
        }

        // Only the Russian (Buka) localization uses `^`-tokens, see `sprintfex` in Mm7text_ru.
        _hasSprintfexTokens = _localizationStrings.values().stream().anyMatch(s -> s.indexOf('^') >= 0);

        // TODO(captainurist): should be moved to localization files eventually
        _localizationStrings.set(LSTR_FMT_S_STOLE_D_ITEM, "%s stole %s!");
        _localizationStrings.set(LSTR_FMT_RECOVERY_TIME_D, "Recovery time: %d");
        _localizationStrings.set(LSTR_FMT_S_U_OUT_OF_U, "%s: %lu out of %lu");
        _localizationStrings.set(LSTR_NOBODY_IS_IN_CONDITION, "Nobody is in a condition to do anything!");
        _localizationStrings.set(LSTR_KEY_CONFLICT, "Please resolve all key conflicts!");
        _localizationStrings.set(LSTR_RECOVERY_TIME_NA, "Recovery time: N/A");
        _localizationStrings.set(LSTR_WAND_ALREADY_CHARGED, "Wand already charged!");
        _localizationStrings.set(LSTR_ENERGY, "Energy");
        _localizationStrings.set(LSTR_IMMOLATION_DAMAGE, "Immolation deals %d damage to %d target(s)");
        _localizationStrings.set(LSTR_REMAINING_POWER, "Remaining power: %d");
        // TODO(captainurist): make it "%s is still recovering" with the character's name.
        _localizationStrings.set(LSTR_PLAYER_IS_NOT_ACTIVE, "That player is not active");
        _localizationStrings.set(LSTR_NEW_SAVE, "[New Save]");
        _localizationStrings.set(LSTR_QUICKSAVE, "Quicksave");
        _localizationStrings.set(LSTR_ARMOR_HALVED, "Armor Halved");
        _localizationStrings.set(LSTR_S_HALVES_ARMOR_OF_S, "%s halves armor of %s");
        _localizationStrings.set(LSTR_THE_CHEST_IS_FULL, "The chest is full!");

        _specialAttackNames.set(SPECIAL_ATTACK_CURSE, "Curse");
        _specialAttackNames.set(SPECIAL_ATTACK_WEAK, "Weaken");
        _specialAttackNames.set(SPECIAL_ATTACK_SLEEP, "Sleep");
        _specialAttackNames.set(SPECIAL_ATTACK_DRUNK, "Drunk"); // "Inebriate"?
        _specialAttackNames.set(SPECIAL_ATTACK_INSANE, "Insanity");
        _specialAttackNames.set(SPECIAL_ATTACK_POISON_WEAK, "Poison");
        _specialAttackNames.set(SPECIAL_ATTACK_POISON_MEDIUM, "Poison");
        _specialAttackNames.set(SPECIAL_ATTACK_POISON_SEVERE, "Poison");
        _specialAttackNames.set(SPECIAL_ATTACK_DISEASE_WEAK, "Disease");
        _specialAttackNames.set(SPECIAL_ATTACK_DISEASE_MEDIUM, "Disease");
        _specialAttackNames.set(SPECIAL_ATTACK_DISEASE_SEVERE, "Disease");
        _specialAttackNames.set(SPECIAL_ATTACK_PARALYZED, "Paralyze");
        _specialAttackNames.set(SPECIAL_ATTACK_UNCONSCIOUS, "Knockout");
        _specialAttackNames.set(SPECIAL_ATTACK_DEAD, "Death");
        _specialAttackNames.set(SPECIAL_ATTACK_PETRIFIED, "Petrify");
        _specialAttackNames.set(SPECIAL_ATTACK_ERADICATED, "Eradicate");
        _specialAttackNames.set(SPECIAL_ATTACK_BREAK_ANY, "Break Item");
        _specialAttackNames.set(SPECIAL_ATTACK_BREAK_ARMOR, "Break Armor");
        _specialAttackNames.set(SPECIAL_ATTACK_BREAK_WEAPON, "Break Weapon");
        _specialAttackNames.set(SPECIAL_ATTACK_STEAL, "Steal");
        _specialAttackNames.set(SPECIAL_ATTACK_AGING, "Aging");
        _specialAttackNames.set(SPECIAL_ATTACK_MANA_DRAIN, "SP Drain");
        _specialAttackNames.set(SPECIAL_ATTACK_FEAR, "Fear");

        _monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_MULTI_SHOT, "Multi-shot");
        _monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_SUMMON, "Summoner");
        _monsterSpecialAbilityNames.set(MONSTER_SPECIAL_ABILITY_EXPLODE, "Explodes");

        _skillValueShortTemplates.set(MASTERY_NOVICE, "%d");
        _skillValueShortTemplates.set(MASTERY_EXPERT, "%dE");
        _skillValueShortTemplates.set(MASTERY_MASTER, "%dM");
        _skillValueShortTemplates.set(MASTERY_GRANDMASTER, "%dG");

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
        return _localizationStrings.get(index);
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
        if (_hasSprintfexTokens && str.indexOf('^') >= 0)
            return Mm7text_ru.sprintfex(str);
        return str;
    }

    public String format(LstrId index, Object... args) {
        // TODO(captainurist): what if fmt throws?
        return expand(Format.sprintf(str(index), args));
    }

    public String dayName(int index) {
        return _dayNames[index];
    }

    public String monthName(int index) {
        return _monthNames[index];
    }

    public String moonPhaseName(int index) {
        return _moonPhaseNames[index];
    }

    public String spellSchoolName(MagicSchool index) {
        return _spellSchoolNames.get(index);
    }

    public String partyBuffName(PartyBuff index) {
        return _partyBuffNames.get(index);
    }

    public String characterBuffName(CharacterBuff index) {
        return _characterBuffNames.get(index);
    }

    public String actorBuffName(ActorBuff index) {
        return _actorBuffNames.get(index);
    }

    public String className(CharacterClass index) {
        return _classNames.get(index);
    }

    public String classDescription(CharacterClass index) {
        return _classDescriptions.get(index);
    }

    public String attributeName(Attribute index) {
        return _attributeNames.get(index);
    }

    public String attributeDescription(Attribute index) {
        return _attributeDescriptions.get(index);
    }

    public String skillName(Skill index) {
        return _skillNames.get(index);
    }

    public String skillValueShortString(CombinedSkillValue skillValue) {
        if (skillValue.mastery() == MASTERY_NONE)
            return "";

        return Format.sprintf(_skillValueShortTemplates.get(skillValue.mastery()), skillValue.level());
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
        return _skillDescriptions.get(index);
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
        return _skillDescriptionsNormal.get(index);
    }

    public String skillDescriptionExpert(Skill index) {
        return _skillDescriptionsExpert.get(index);
    }

    public String skillDescriptionMaster(Skill index) {
        return _skillDescriptionsMaster.get(index);
    }

    public String skillDescriptionGrand(Skill index) {
        return _skillDescriptionsGrand.get(index);
    }

    public String characterConditionName(Condition index) {
        return _characterConditions.get(index);
    }

    public String amPm(boolean isPm) {
        return str(isPm ? LSTR_PM : LSTR_AM);
    }

    public String npcProfessionName(NpcProfession prof) {
        return _npcProfessionNames.get(prof);
    }

    public String specialAttackName(MonsterSpecialAttack index) {
        return _specialAttackNames.get(index);
    }

    public String monsterSpecialAbilityName(MonsterSpecialAbility index) {
        return _monsterSpecialAbilityNames.get(index);
    }

    public String hpDescription() {
        return _hpDescription;
    }

    public String armourClassDescription() {
        return _armourClassDescription;
    }

    public String spDescription() {
        return _spDescription;
    }

    public String characterConditionDescription() {
        return _characterConditionDescription;
    }

    public String fastSpellDescription() {
        return _fastSpellDescription;
    }

    public String ageDescription() {
        return _ageDescription;
    }

    public String levelDescription() {
        return _levelDescription;
    }

    public String expDescription() {
        return _expDescription;
    }

    public String meleeAttackDescription() {
        return _meleeAttackDescription;
    }

    public String meleeDamageDescription() {
        return _meleeDamageDescription;
    }

    public String rangedAttackDescription() {
        return _rangedAttackDescription;
    }

    public String rangedDamageDescription() {
        return _rangedDamageDescription;
    }

    public String fireResistanceDescription() {
        return _fireResDescription;
    }

    public String airResistanceDescription() {
        return _airResDescription;
    }

    public String waterResistanceDescription() {
        return _waterResDescription;
    }

    public String earthResistanceDescription() {
        return _earthResDescription;
    }

    public String mindResistanceDescription() {
        return _mindResDescription;
    }

    public String bodyResistanceDescription() {
        return _bodyResDescription;
    }

    public String skillPointsDescription() {
        return _skillPointsDescription;
    }

    private void initializeSpellNames() {
        _partyBuffNames.set(PARTY_BUFF_RESIST_AIR, str(LSTR_AIR_RES));
        _partyBuffNames.set(PARTY_BUFF_RESIST_BODY, str(LSTR_BODY_RES));
        _partyBuffNames.set(PARTY_BUFF_DAY_OF_GODS, str(LSTR_DAY_OF_THE_GODS));
        _partyBuffNames.set(PARTY_BUFF_DETECT_LIFE, str(LSTR_DETECT_LIFE));
        _partyBuffNames.set(PARTY_BUFF_RESIST_EARTH, str(LSTR_EARTH_RES));
        _partyBuffNames.set(PARTY_BUFF_FEATHER_FALL, str(LSTR_FEATHER_FALL));
        _partyBuffNames.set(PARTY_BUFF_RESIST_FIRE, str(LSTR_FIRE_RES));
        _partyBuffNames.set(PARTY_BUFF_FLY, str(LSTR_FLY));
        _partyBuffNames.set(PARTY_BUFF_HASTE, str(LSTR_HASTE));
        _partyBuffNames.set(PARTY_BUFF_HEROISM, str(LSTR_HEROISM));
        _partyBuffNames.set(PARTY_BUFF_IMMOLATION, str(LSTR_IMMOLATION));
        _partyBuffNames.set(PARTY_BUFF_INVISIBILITY, str(LSTR_INVISIBILITY));
        _partyBuffNames.set(PARTY_BUFF_RESIST_MIND, str(LSTR_MIND_RES));
        _partyBuffNames.set(PARTY_BUFF_PROTECTION_FROM_MAGIC, str(LSTR_PROT_MAGIC));
        _partyBuffNames.set(PARTY_BUFF_SHIELD, str(LSTR_SHIELD));
        _partyBuffNames.set(PARTY_BUFF_STONE_SKIN, str(LSTR_STONESKIN));
        _partyBuffNames.set(PARTY_BUFF_TORCHLIGHT, str(LSTR_TORCH_LIGHT));
        _partyBuffNames.set(PARTY_BUFF_RESIST_WATER, str(LSTR_WATER_RES));
        _partyBuffNames.set(PARTY_BUFF_WATER_WALK, str(LSTR_WATER_WALK));
        _partyBuffNames.set(PARTY_BUFF_WIZARD_EYE, str(LSTR_WIZARD_EYE));

        _characterBuffNames.set(CHARACTER_BUFF_RESIST_AIR, str(LSTR_AIR_RES));
        _characterBuffNames.set(CHARACTER_BUFF_BLESS, str(LSTR_BLESS));
        _characterBuffNames.set(CHARACTER_BUFF_RESIST_BODY, str(LSTR_BODY_RES));
        _characterBuffNames.set(CHARACTER_BUFF_RESIST_EARTH, str(LSTR_EARTH_RES));
        _characterBuffNames.set(CHARACTER_BUFF_FATE, str(LSTR_FATE));
        _characterBuffNames.set(CHARACTER_BUFF_RESIST_FIRE, str(LSTR_FIRE_RES));
        _characterBuffNames.set(CHARACTER_BUFF_HAMMERHANDS, str(LSTR_HAMMERHANDS));
        _characterBuffNames.set(CHARACTER_BUFF_HASTE, str(LSTR_HASTE));
        _characterBuffNames.set(CHARACTER_BUFF_HEROISM, str(LSTR_HEROISM));
        _characterBuffNames.set(CHARACTER_BUFF_RESIST_MIND, str(LSTR_MIND_RES));
        _characterBuffNames.set(CHARACTER_BUFF_PAIN_REFLECTION, str(LSTR_PAIN_REFLECTION));
        _characterBuffNames.set(CHARACTER_BUFF_PRESERVATION, str(LSTR_PRESERVATION));
        _characterBuffNames.set(CHARACTER_BUFF_REGENERATION, str(LSTR_REGENERATION));
        _characterBuffNames.set(CHARACTER_BUFF_SHIELD, str(LSTR_SHIELD));
        _characterBuffNames.set(CHARACTER_BUFF_STONESKIN, str(LSTR_STONESKIN));
        _characterBuffNames.set(CHARACTER_BUFF_ACCURACY, str(LSTR_TEMP_ACCURACY));
        _characterBuffNames.set(CHARACTER_BUFF_ENDURANCE, str(LSTR_TEMP_ENDURANCE));
        _characterBuffNames.set(CHARACTER_BUFF_INTELLIGENCE, str(LSTR_TEMP_INTELLIGENCE));
        _characterBuffNames.set(CHARACTER_BUFF_LUCK, str(LSTR_TEMP_LUCK));
        _characterBuffNames.set(CHARACTER_BUFF_STRENGTH, str(LSTR_TEMP_MIGHT));
        _characterBuffNames.set(CHARACTER_BUFF_PERSONALITY, str(LSTR_TEMP_PERSONALITY));
        _characterBuffNames.set(CHARACTER_BUFF_SPEED, str(LSTR_TEMP_SPEED));
        _characterBuffNames.set(CHARACTER_BUFF_RESIST_WATER, str(LSTR_WATER_RES));
        _characterBuffNames.set(CHARACTER_BUFF_WATER_WALK, str(LSTR_WATER_BREATHING));

        _actorBuffNames.set(ACTOR_BUFF_CHARM, str(LSTR_CHARMED));
        _actorBuffNames.set(ACTOR_BUFF_SUMMONED, str(LSTR_SUMMONED));
        _actorBuffNames.set(ACTOR_BUFF_SHRINK, str(LSTR_SHRUNK));
        _actorBuffNames.set(ACTOR_BUFF_AFRAID, str(LSTR_AFRAID));
        _actorBuffNames.set(ACTOR_BUFF_STONED, str(LSTR_STONED));
        _actorBuffNames.set(ACTOR_BUFF_PARALYZED, str(LSTR_PARALYZED));
        _actorBuffNames.set(ACTOR_BUFF_SLOWED, str(LSTR_SLOWED));
        _actorBuffNames.set(ACTOR_BUFF_BERSERK, str(LSTR_BERSERK));
        _actorBuffNames.set(ACTOR_BUFF_HALVED_ARMOR, str(LSTR_ARMOR_HALVED));
        _actorBuffNames.set(ACTOR_BUFF_MASS_DISTORTION, "");
        _actorBuffNames.set(ACTOR_BUFF_FATE, str(LSTR_FATE));
        _actorBuffNames.set(ACTOR_BUFF_ENSLAVED, str(LSTR_ENSLAVED));
        _actorBuffNames.set(ACTOR_BUFF_DAY_OF_PROTECTION, str(LSTR_DAY_OF_PROTECTION));
        _actorBuffNames.set(ACTOR_BUFF_HOUR_OF_POWER, str(LSTR_HOUR_OF_POWER));
        _actorBuffNames.set(ACTOR_BUFF_SHIELD, str(LSTR_SHIELD));
        _actorBuffNames.set(ACTOR_BUFF_STONESKIN, str(LSTR_STONESKIN));
        _actorBuffNames.set(ACTOR_BUFF_BLESS, str(LSTR_BLESS));
        _actorBuffNames.set(ACTOR_BUFF_HEROISM, str(LSTR_HEROISM));
        _actorBuffNames.set(ACTOR_BUFF_HASTE, str(LSTR_HASTE));
        _actorBuffNames.set(ACTOR_BUFF_PAIN_REFLECTION, str(LSTR_PAIN_REFLECTION));
        _actorBuffNames.set(ACTOR_BUFF_HAMMERHANDS, str(LSTR_HAMMERHANDS));
    }

    private void initializeNpcProfessionNames() {
        _npcProfessionNames.set(NPC_PROFESSION_SMITH, str(LSTR_SMITH));
        _npcProfessionNames.set(NPC_PROFESSION_ARMORER, str(LSTR_ARMORER));
        _npcProfessionNames.set(NPC_PROFESSION_ALCHEMIST, str(LSTR_ALCHEMIST));
        _npcProfessionNames.set(NPC_PROFESSION_SCHOLAR, str(LSTR_SCHOLAR));
        _npcProfessionNames.set(NPC_PROFESSION_GUIDE, str(LSTR_GUIDE));
        _npcProfessionNames.set(NPC_PROFESSION_TRACKER, str(LSTR_TRACKER));
        _npcProfessionNames.set(NPC_PROFESSION_PATHFINDER, str(LSTR_PATHFINDER));
        _npcProfessionNames.set(NPC_PROFESSION_SAILOR, str(LSTR_SAILOR));
        _npcProfessionNames.set(NPC_PROFESSION_NAVIGATOR, str(LSTR_NAVIGATOR));
        _npcProfessionNames.set(NPC_PROFESSION_HEALER, str(LSTR_HEALER));
        _npcProfessionNames.set(NPC_PROFESSION_EXPERT_HEALER, str(LSTR_EXPERT_HEALER));
        _npcProfessionNames.set(NPC_PROFESSION_MASTER_HEALER, str(LSTR_MASTER_HEALER));
        _npcProfessionNames.set(NPC_PROFESSION_TEACHER, str(LSTR_TEACHER));
        _npcProfessionNames.set(NPC_PROFESSION_INSTRUCTOR, str(LSTR_INSTRUCTOR));
        _npcProfessionNames.set(NPC_PROFESSION_ARMS_MASTER, str(LSTR_ARMS_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_WEAPONS_MASTER, str(LSTR_WEAPONS_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_APPRENTICE, str(LSTR_APPRENTICE));
        _npcProfessionNames.set(NPC_PROFESSION_MYSTIC, str(LSTR_MYSTIC));
        _npcProfessionNames.set(NPC_PROFESSION_SPELL_MASTER, str(LSTR_SPELL_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_TRADER, str(LSTR_TRADER));
        _npcProfessionNames.set(NPC_PROFESSION_MERCHANT, str(LSTR_MERCHANT));
        _npcProfessionNames.set(NPC_PROFESSION_SCOUT, str(LSTR_SCOUT));
        _npcProfessionNames.set(NPC_PROFESSION_HERBALIST, str(LSTR_HERBALIST));
        _npcProfessionNames.set(NPC_PROFESSION_APOTHECARY, str(LSTR_APOTHECARY));
        _npcProfessionNames.set(NPC_PROFESSION_TINKER, str(LSTR_TINKER));
        _npcProfessionNames.set(NPC_PROFESSION_LOCKSMITH, str(LSTR_LOCKSMITH));
        _npcProfessionNames.set(NPC_PROFESSION_FOOL, str(LSTR_FOOL));
        _npcProfessionNames.set(NPC_PROFESSION_CHIMNEY_SWEEP, str(LSTR_CHIMNEY_SWEEP));
        _npcProfessionNames.set(NPC_PROFESSION_PORTER, str(LSTR_PORTER));
        _npcProfessionNames.set(NPC_PROFESSION_QUARTER_MASTER, str(LSTR_QUARTER_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_FACTOR, str(LSTR_FACTOR));
        _npcProfessionNames.set(NPC_PROFESSION_BANKER, str(LSTR_BANKER));
        _npcProfessionNames.set(NPC_PROFESSION_COOK, str(LSTR_COOK));
        _npcProfessionNames.set(NPC_PROFESSION_CHEF, str(LSTR_CHEF));
        _npcProfessionNames.set(NPC_PROFESSION_HORSEMAN, str(LSTR_HORSEMAN));
        _npcProfessionNames.set(NPC_PROFESSION_BARD, str(LSTR_BARD));
        _npcProfessionNames.set(NPC_PROFESSION_ENCHANTER, str(LSTR_ENCHANTER));
        _npcProfessionNames.set(NPC_PROFESSION_CARTOGRAPHER, str(LSTR_CARTOGRAPHER));
        _npcProfessionNames.set(NPC_PROFESSION_WIND_MASTER, str(LSTR_WIND_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_WATER_MASTER, str(LSTR_WATER_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_GATE_MASTER, str(LSTR_GATE_MASTER));
        _npcProfessionNames.set(NPC_PROFESSION_CHAPLAIN, str(LSTR_CHAPLAIN));
        _npcProfessionNames.set(NPC_PROFESSION_PIPER, str(LSTR_PIPER));
        _npcProfessionNames.set(NPC_PROFESSION_EXPLORER, str(LSTR_EXPLORER));
        _npcProfessionNames.set(NPC_PROFESSION_PIRATE, str(LSTR_PIRATE));
        _npcProfessionNames.set(NPC_PROFESSION_SQUIRE, str(LSTR_SQUIRE));
        _npcProfessionNames.set(NPC_PROFESSION_PSYCHIC, str(LSTR_PSYCHIC));
        _npcProfessionNames.set(NPC_PROFESSION_GYPSY, str(LSTR_GYPSY));
        _npcProfessionNames.set(NPC_PROFESSION_DIPLOMAT, str(LSTR_DIPLOMAT));
        _npcProfessionNames.set(NPC_PROFESSION_DUPER, str(LSTR_DUPER));
        _npcProfessionNames.set(NPC_PROFESSION_BURGLAR, str(LSTR_BURGLAR));
        _npcProfessionNames.set(NPC_PROFESSION_FALLEN_WIZARD, str(LSTR_FALLEN_WIZARD));
        _npcProfessionNames.set(NPC_PROFESSION_ACOLYTE, str(LSTR_ACOLYTE));
        _npcProfessionNames.set(NPC_PROFESSION_INITIATE, str(LSTR_INITIATE));
        _npcProfessionNames.set(NPC_PROFESSION_PRELATE, str(LSTR_PRELATE));
        _npcProfessionNames.set(NPC_PROFESSION_MONK, str(LSTR_MONK));
        _npcProfessionNames.set(NPC_PROFESSION_SAGE, str(LSTR_SAGE));
        _npcProfessionNames.set(NPC_PROFESSION_HUNTER, str(LSTR_HUNTER));
    }

    private void initializeCharacterConditionNames() {
        _characterConditions.set(CONDITION_CURSED, str(LSTR_CURSED));
        _characterConditions.set(CONDITION_WEAK, str(LSTR_WEAK));
        _characterConditions.set(CONDITION_SLEEP, str(LSTR_ASLEEP));
        _characterConditions.set(CONDITION_FEAR, str(LSTR_AFRAID));
        _characterConditions.set(CONDITION_DRUNK, str(LSTR_DRUNK));
        _characterConditions.set(CONDITION_INSANE, str(LSTR_INSANE));
        _characterConditions.set(CONDITION_POISON_WEAK, str(LSTR_POISON));
        _characterConditions.set(CONDITION_DISEASE_WEAK, str(LSTR_DISEASED));
        _characterConditions.set(CONDITION_POISON_MEDIUM, str(LSTR_POISON));
        _characterConditions.set(CONDITION_DISEASE_MEDIUM, str(LSTR_DISEASED));
        _characterConditions.set(CONDITION_POISON_SEVERE, str(LSTR_POISON));
        _characterConditions.set(CONDITION_DISEASE_SEVERE, str(LSTR_DISEASED));
        _characterConditions.set(CONDITION_PARALYZED, str(LSTR_PARALYZED));
        _characterConditions.set(CONDITION_UNCONSCIOUS, str(LSTR_UNCONSCIOUS));
        _characterConditions.set(CONDITION_DEAD, str(LSTR_DEAD));
        _characterConditions.set(CONDITION_PETRIFIED, str(LSTR_STONED));
        _characterConditions.set(CONDITION_ERADICATED, str(LSTR_ERADICATED));
        _characterConditions.set(CONDITION_ZOMBIE, str(LSTR_ZOMBIE));
        _characterConditions.set(CONDITION_GOOD, str(LSTR_GOOD));
    }

    private void initializeSkillNames(Function<String, Blob> eventsText) {
        _skillNames.set(SKILL_STAFF, str(LSTR_STAFF));
        _skillNames.set(SKILL_SWORD, str(LSTR_SWORD));
        _skillNames.set(SKILL_DAGGER, str(LSTR_DAGGER));
        _skillNames.set(SKILL_AXE, str(LSTR_AXE));
        _skillNames.set(SKILL_SPEAR, str(LSTR_SPEAR));
        _skillNames.set(SKILL_BOW, str(LSTR_BOW));
        _skillNames.set(SKILL_MACE, str(LSTR_MACE));
        _skillNames.set(SKILL_BLASTER, str(LSTR_BLASTER));
        _skillNames.set(SKILL_SHIELD, str(LSTR_SHIELD));
        _skillNames.set(SKILL_LEATHER, str(LSTR_LEATHER));
        _skillNames.set(SKILL_CHAIN, str(LSTR_CHAIN));
        _skillNames.set(SKILL_PLATE, str(LSTR_PLATE));
        _skillNames.set(SKILL_FIRE, str(LSTR_FIRE_MAGIC));
        _skillNames.set(SKILL_AIR, str(LSTR_AIR_MAGIC));
        _skillNames.set(SKILL_WATER, str(LSTR_WATER_MAGIC));
        _skillNames.set(SKILL_EARTH, str(LSTR_EARTH_MAGIC));
        _skillNames.set(SKILL_SPIRIT, str(LSTR_SPIRIT_MAGIC));
        _skillNames.set(SKILL_MIND, str(LSTR_MIND_MAGIC));
        _skillNames.set(SKILL_BODY, str(LSTR_BODY_MAGIC));
        _skillNames.set(SKILL_LIGHT, str(LSTR_LIGHT_MAGIC));
        _skillNames.set(SKILL_DARK, str(LSTR_DARK_MAGIC));
        _skillNames.set(SKILL_ITEM_ID, str(LSTR_IDENTIFY_ITEM));
        _skillNames.set(SKILL_MERCHANT, str(LSTR_MERCHANT));
        _skillNames.set(SKILL_REPAIR, str(LSTR_REPAIR_ITEM));
        _skillNames.set(SKILL_BODYBUILDING, str(LSTR_BODY_BUILDING));
        _skillNames.set(SKILL_MEDITATION, str(LSTR_MEDITATION));
        _skillNames.set(SKILL_PERCEPTION, str(LSTR_PERCEPTION));
        _skillNames.set(SKILL_DIPLOMACY, str(LSTR_DIPLOMACY));
        _skillNames.set(SKILL_THIEVERY, str(LSTR_THIEVERY));
        _skillNames.set(SKILL_TRAP_DISARM, str(LSTR_DISARM_TRAP));
        _skillNames.set(SKILL_DODGE, str(LSTR_DODGING));
        _skillNames.set(SKILL_UNARMED, str(LSTR_UNARMED));
        _skillNames.set(SKILL_MONSTER_ID, str(LSTR_IDENTIFY_MONSTER));
        _skillNames.set(SKILL_ARMSMASTER, str(LSTR_ARMSMASTER));
        _skillNames.set(SKILL_STEALING, str(LSTR_STEALING));
        _skillNames.set(SKILL_ALCHEMY, str(LSTR_ALCHEMY));
        _skillNames.set(SKILL_LEARNING, str(LSTR_LEARNING));
        _skillNames.set(SKILL_INVALID, str(LSTR_NONE)); // "None", used during character creation.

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
            _skillDescriptions.set(i, Transformations.unquote(tokens[1]));
            _skillDescriptionsNormal.set(i, Transformations.unquote(tokens[2]));
            _skillDescriptionsExpert.set(i, Transformations.unquote(tokens[3]));
            _skillDescriptionsMaster.set(i, Transformations.unquote(tokens[4]));
            _skillDescriptionsGrand.set(i, Transformations.unquote(tokens[5]));
        }
    }

    private void initializeClassNames(Function<String, Blob> eventsText) {
        _classNames.set(CLASS_KNIGHT, str(LSTR_KNIGHT));
        _classNames.set(CLASS_CAVALIER, str(LSTR_CAVALIER));
        _classNames.set(CLASS_CHAMPION, str(LSTR_CHAMPION));
        _classNames.set(CLASS_BLACK_KNIGHT, str(LSTR_BLACK_KNIGHT));

        _classNames.set(CLASS_THIEF, str(LSTR_THIEF));
        _classNames.set(CLASS_ROGUE, str(LSTR_ROGUE));
        _classNames.set(CLASS_SPY, str(LSTR_SPY));
        _classNames.set(CLASS_ASSASSIN, str(LSTR_ASSASSIN));

        _classNames.set(CLASS_MONK, str(LSTR_MONK));
        _classNames.set(CLASS_INITIATE, str(LSTR_INITIATE));
        _classNames.set(CLASS_MASTER, str(LSTR_MASTER));
        _classNames.set(CLASS_NINJA, str(LSTR_NINJA));

        _classNames.set(CLASS_PALADIN, str(LSTR_PALADIN));
        _classNames.set(CLASS_CRUSADER, str(LSTR_CRUSADER));
        _classNames.set(CLASS_HERO, str(LSTR_HERO));
        _classNames.set(CLASS_VILLIAN, str(LSTR_VILLAIN));

        _classNames.set(CLASS_ARCHER, str(LSTR_ARCHER));
        _classNames.set(CLASS_WARRIOR_MAGE, str(LSTR_WARRIOR_MAGE));
        _classNames.set(CLASS_MASTER_ARCHER, str(LSTR_MASTER_ARCHER));
        _classNames.set(CLASS_SNIPER, str(LSTR_SNIPER));

        _classNames.set(CLASS_RANGER, str(LSTR_RANGER));
        _classNames.set(CLASS_HUNTER, str(LSTR_HUNTER));
        _classNames.set(CLASS_RANGER_LORD, str(LSTR_RANGER_LORD));
        _classNames.set(CLASS_BOUNTY_HUNTER, str(LSTR_BOUNTY_HUNTER));

        _classNames.set(CLASS_CLERIC, str(LSTR_CLERIC));
        _classNames.set(CLASS_PRIEST, str(LSTR_PRIEST));
        _classNames.set(CLASS_PRIEST_OF_SUN, str(LSTR_PRIEST_OF_LIGHT));
        _classNames.set(CLASS_PRIEST_OF_MOON, str(LSTR_PRIEST_OF_DARK));

        _classNames.set(CLASS_DRUID, str(LSTR_DRUID));
        _classNames.set(CLASS_GREAT_DRUID, str(LSTR_GREATER_DRUID));
        _classNames.set(CLASS_ARCH_DRUID, str(LSTR_ARCH_DRUID));
        _classNames.set(CLASS_WARLOCK, str(LSTR_WARLOCK));

        _classNames.set(CLASS_SORCERER, str(LSTR_SORCERER));
        _classNames.set(CLASS_WIZARD, str(LSTR_WIZARD));
        _classNames.set(CLASS_ARCHAMGE, str(LSTR_ARCHMAGE));
        _classNames.set(CLASS_LICH, str(LSTR_LICH));

        // class.txt table structure: name (localized) | description (localized) | base class name (not localized, not
        // used).
        List<String> lines = TableText.dataLines(eventsText.apply("class.txt"), 1);
        Segment<CharacterClass> classes = _classDescriptions.indices();
        for (int row = 0; row < Math.min(lines.size(), classes.size()); row++)
            _classDescriptions.set(classes.get(row), Transformations.unquote(TableText.cells(lines.get(row), 3)[1]));
    }

    //----- (00452B95) --------------------------------------------------------
    private void initializeMm6ItemCategories() {
        _mm6ItemCategories[0] = str(LSTR_CLUB);
        _mm6ItemCategories[1] = str(LSTR_STAFF);
        _mm6ItemCategories[2] = str(LSTR_SWORD);
        _mm6ItemCategories[3] = str(LSTR_DAGGER);
        _mm6ItemCategories[4] = str(LSTR_AXE);
        _mm6ItemCategories[5] = str(LSTR_SPEAR);
        _mm6ItemCategories[6] = str(LSTR_BOW);
        _mm6ItemCategories[7] = str(LSTR_MACE);
        _mm6ItemCategories[8] = str(LSTR_BLASTER);
        _mm6ItemCategories[9] = str(LSTR_SHIELD);
        _mm6ItemCategories[10] = str(LSTR_LEATHER);
        _mm6ItemCategories[11] = str(LSTR_CHAIN);
        _mm6ItemCategories[12] = str(LSTR_PLATE);
        _mm6ItemCategories[13] = str(LSTR_MISC);
    }

    //----- (00413FF1) --------------------------------------------------------
    private void initializeMonthNames() {
        _monthNames[0] = str(LSTR_JANUARY);
        _monthNames[1] = str(LSTR_FEBRUARY);
        _monthNames[2] = str(LSTR_MARCH);
        _monthNames[3] = str(LSTR_APRIL);
        _monthNames[4] = str(LSTR_MAY);
        _monthNames[5] = str(LSTR_JUNE);
        _monthNames[6] = str(LSTR_JULY);
        _monthNames[7] = str(LSTR_AUGUST);
        _monthNames[8] = str(LSTR_SEPTEMBER);
        _monthNames[9] = str(LSTR_OCTOBER);
        _monthNames[10] = str(LSTR_NOVEMBER);
        _monthNames[11] = str(LSTR_DECEMBER);
    }

    //----- (0041406F) --------------------------------------------------------
    private void initializeDayNames() {
        _dayNames[0] = str(LSTR_MONDAY);
        _dayNames[1] = str(LSTR_TUESDAY);
        _dayNames[2] = str(LSTR_WEDNESDAY);
        _dayNames[3] = str(LSTR_THURSDAY);
        _dayNames[4] = str(LSTR_FRIDAY);
        _dayNames[5] = str(LSTR_SATURDAY);
        _dayNames[6] = str(LSTR_SUNDAY);
    }

    //----- (004140BB) --------------------------------------------------------
    private void initializeSpellSchoolNames() {
        _spellSchoolNames.set(MAGIC_SCHOOL_FIRE, str(LSTR_FIRE));
        _spellSchoolNames.set(MAGIC_SCHOOL_AIR, str(LSTR_AIR));
        _spellSchoolNames.set(MAGIC_SCHOOL_WATER, str(LSTR_WATER));
        _spellSchoolNames.set(MAGIC_SCHOOL_EARTH, str(LSTR_EARTH));
        _spellSchoolNames.set(MAGIC_SCHOOL_SPIRIT, str(LSTR_SPIRIT));
        _spellSchoolNames.set(MAGIC_SCHOOL_MIND, str(LSTR_MIND));
        _spellSchoolNames.set(MAGIC_SCHOOL_BODY, str(LSTR_BODY));
        _spellSchoolNames.set(MAGIC_SCHOOL_LIGHT, str(LSTR_LIGHT));
        _spellSchoolNames.set(MAGIC_SCHOOL_DARK, str(LSTR_DARK));
    }

    //----- (0041411B) --------------------------------------------------------
    private void initializeAttributeNames(Function<String, Blob> eventsText) {
        _attributeNames.set(ATTRIBUTE_MIGHT, str(LSTR_MIGHT));
        _attributeNames.set(ATTRIBUTE_INTELLIGENCE, str(LSTR_INTELLECT));
        _attributeNames.set(ATTRIBUTE_PERSONALITY, str(LSTR_PERSONALITY));
        _attributeNames.set(ATTRIBUTE_ENDURANCE, str(LSTR_ENDURANCE));
        _attributeNames.set(ATTRIBUTE_ACCURACY, str(LSTR_ACCURACY));
        _attributeNames.set(ATTRIBUTE_SPEED, str(LSTR_SPEED));
        _attributeNames.set(ATTRIBUTE_LUCK, str(LSTR_LUCK));

        // stats.txt table structure: name | description (all fields localized).
        List<String> lines = TableText.dataLines(eventsText.apply("stats.txt"), 1);
        String[] statsDescs = new String[26];
        for (int row = 0; row < statsDescs.length; row++)
            statsDescs[row] = row < lines.size() ? Transformations.unquote(TableText.cells(lines.get(row), 2)[1]) : "";
        for (Attribute i : _attributeDescriptions.indices())
            _attributeDescriptions.set(i, statsDescs[i.value()]);
        _hpDescription = statsDescs[7];
        _armourClassDescription = statsDescs[8];
        _spDescription = statsDescs[9];
        _characterConditionDescription = statsDescs[10];
        _fastSpellDescription = statsDescs[11];
        _ageDescription = statsDescs[12];
        _levelDescription = statsDescs[13];
        _expDescription = statsDescs[14];
        _meleeAttackDescription = statsDescs[15];
        _meleeDamageDescription = statsDescs[16];
        _rangedAttackDescription = statsDescs[17];
        _rangedDamageDescription = statsDescs[18];
        _fireResDescription = statsDescs[19];
        _airResDescription = statsDescs[20];
        _waterResDescription = statsDescs[21];
        _earthResDescription = statsDescs[22];
        _mindResDescription = statsDescs[23];
        _bodyResDescription = statsDescs[24];
        _skillPointsDescription = statsDescs[25];
    }

    //----- (00410AF5) --------------------------------------------------------
    private void initializeMoonPhaseNames() {
        _moonPhaseNames[0] = str(LSTR_NEW);
        _moonPhaseNames[1] = str(LSTR_QUARTER);
        _moonPhaseNames[2] = str(LSTR_HALF);
        _moonPhaseNames[3] = str(LSTR_THREE_QUARTER);
        _moonPhaseNames[4] = str(LSTR_FULL);
    }

    public static String NameAndTitle(String name, String title) {
        return localization.format(LSTR_S_THE_S, name, title);
    }

    public static String NameAndTitle(String name, CharacterClass class_type) {
        return NameAndTitle(name, localization.className(class_type));
    }

    public static String NameAndTitle(String name, NpcProfession profession) {
        return NameAndTitle(name, localization.npcProfessionName(profession));
    }

    public static String NameAndTitle(NPCData npc) {
        if (!npc.name.isEmpty()) {
            if (npc.profession != NPC_PROFESSION_NONE)
                return NameAndTitle(npc.name, npc.profession);

            return npc.name;
        }

        return "";
    }
}
