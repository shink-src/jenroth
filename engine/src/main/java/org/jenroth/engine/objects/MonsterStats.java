package org.jenroth.engine.objects;

import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.utility.string.Transformations.trim;
import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.TableText;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.OeException;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Split;

public class MonsterStats {
    public static MonsterStats pMonsterStats = null;

    private static final Map<String, SpellId> monsterSpellMap = noCaseMap(Map.ofEntries(
            Map.entry("Acid Burst", SpellId.SPELL_WATER_ACID_BURST),
            Map.entry("Blades", SpellId.SPELL_EARTH_BLADES),
            Map.entry("Bless", SpellId.SPELL_SPIRIT_BLESS),
            Map.entry("Day of Protection", SpellId.SPELL_LIGHT_DAY_OF_PROTECTION),
            Map.entry("Dispel Magic", SpellId.SPELL_LIGHT_DISPEL_MAGIC),
            Map.entry("Dragon Breath", SpellId.SPELL_DARK_DRAGON_BREATH),
            Map.entry("Fate", SpellId.SPELL_SPIRIT_FATE),
            Map.entry("Fire Bolt", SpellId.SPELL_FIRE_FIRE_BOLT),
            Map.entry("Fireball", SpellId.SPELL_FIRE_FIREBALL),
            Map.entry("Hammerhands", SpellId.SPELL_BODY_HAMMERHANDS),
            Map.entry("Harm", SpellId.SPELL_BODY_HARM),
            Map.entry("Haste", SpellId.SPELL_FIRE_HASTE),
            Map.entry("Heroism", SpellId.SPELL_SPIRIT_HEROISM),
            Map.entry("Hour of Power", SpellId.SPELL_LIGHT_HOUR_OF_POWER),
            Map.entry("Ice Blast", SpellId.SPELL_WATER_ICE_BLAST),
            Map.entry("Ice Bolt", SpellId.SPELL_WATER_ICE_BOLT),
            Map.entry("Incinerate", SpellId.SPELL_FIRE_INCINERATE),
            Map.entry("Light Bolt", SpellId.SPELL_LIGHT_LIGHT_BOLT),
            Map.entry("Lightning Bolt", SpellId.SPELL_AIR_LIGHTNING_BOLT),
            Map.entry("Meteor Shower", SpellId.SPELL_FIRE_METEOR_SHOWER),
            Map.entry("Mind Blast", SpellId.SPELL_MIND_MIND_BLAST),
            Map.entry("Pain Reflection", SpellId.SPELL_DARK_PAIN_REFLECTION),
            Map.entry("Power Cure", SpellId.SPELL_BODY_POWER_CURE),
            Map.entry("Psychic Shock", SpellId.SPELL_MIND_PSYCHIC_SHOCK),
            Map.entry("Rock Blast", SpellId.SPELL_EARTH_ROCK_BLAST),
            Map.entry("Shield", SpellId.SPELL_AIR_SHIELD),
            Map.entry("Shrapmetal", SpellId.SPELL_DARK_SHARPMETAL),
            Map.entry("Sparks", SpellId.SPELL_AIR_SPARKS),
            Map.entry("Stone Skin", SpellId.SPELL_EARTH_STONESKIN),
            Map.entry("Toxic Cloud", SpellId.SPELL_DARK_TOXIC_CLOUD)));

    // Match the abbreviated names used in monsters.txt (e.g. "Phys", "Ener").
    private static final Map<String, DamageType> damageTypeMap = noCaseMap(Map.ofEntries(
            Map.entry("Fire", DamageType.DAMAGE_FIRE),
            Map.entry("Air", DamageType.DAMAGE_AIR),
            Map.entry("Water", DamageType.DAMAGE_WATER),
            Map.entry("Earth", DamageType.DAMAGE_EARTH),
            Map.entry("Phys", DamageType.DAMAGE_PHYSICAL),
            Map.entry("Spirit", DamageType.DAMAGE_SPIRIT),
            Map.entry("Mind", DamageType.DAMAGE_MIND),
            Map.entry("Body", DamageType.DAMAGE_BODY),
            Map.entry("Light", DamageType.DAMAGE_LIGHT),
            Map.entry("Dark", DamageType.DAMAGE_DARK),
            // TODO(captainurist): "Ener" should map to DAMAGE_ENERGY but the original parser only inspected the
            // first letter, so it collided with "Earth". Preserving the buggy mapping so existing trace tests
            // still pass. Fix-and-retrace separately.
            Map.entry("Ener", DamageType.DAMAGE_EARTH)));

    private static final Map<String, MonsterMovementType> movementMap = noCaseMap(Map.of(
            "Short", MonsterMovementType.MONSTER_MOVEMENT_TYPE_SHORT,
            "stand", MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY,
            "Long", MonsterMovementType.MONSTER_MOVEMENT_TYPE_LONG,
            "Med", MonsterMovementType.MONSTER_MOVEMENT_TYPE_MEDIUM,
            "Global", MonsterMovementType.MONSTER_MOVEMENT_TYPE_GLOBAL,
            "Free", MonsterMovementType.MONSTER_MOVEMENT_TYPE_FREE));

    private static final Map<String, MonsterAiType> aiMap = noCaseMap(Map.of(
            "Suicidal", MonsterAiType.MONSTER_AI_SUICIDE,
            "Wimp", MonsterAiType.MONSTER_AI_WIMP,
            "Normal", MonsterAiType.MONSTER_AI_NORMAL,
            "Aggress", MonsterAiType.MONSTER_AI_AGGRESSIVE));

    private static final Map<Character, MonsterAttackPreference> attackPrefMap = Map.ofEntries(
            Map.entry('a', MonsterAttackPreference.ATTACK_PREFERENCE_ARCHER),
            Map.entry('c', MonsterAttackPreference.ATTACK_PREFERENCE_CLERIC),
            Map.entry('d', MonsterAttackPreference.ATTACK_PREFERENCE_DRUID),
            Map.entry('k', MonsterAttackPreference.ATTACK_PREFERENCE_KNIGHT),
            Map.entry('m', MonsterAttackPreference.ATTACK_PREFERENCE_MONK),
            Map.entry('p', MonsterAttackPreference.ATTACK_PREFERENCE_PALADIN),
            Map.entry('r', MonsterAttackPreference.ATTACK_PREFERENCE_RANGER),
            Map.entry('s', MonsterAttackPreference.ATTACK_PREFERENCE_SORCERER),
            Map.entry('t', MonsterAttackPreference.ATTACK_PREFERENCE_THIEF),
            Map.entry('f', MonsterAttackPreference.ATTACK_PREFERENCE_FEMALE), // MM6 data uses 'f'.
            Map.entry('o', MonsterAttackPreference.ATTACK_PREFERENCE_FEMALE), // MM7 data uses 'o'.
            Map.entry('x', MonsterAttackPreference.ATTACK_PREFERENCE_MALE),
            Map.entry('h', MonsterAttackPreference.ATTACK_PREFERENCE_HUMAN),
            Map.entry('e', MonsterAttackPreference.ATTACK_PREFERENCE_ELF),
            Map.entry('w', MonsterAttackPreference.ATTACK_PREFERENCE_DWARF),
            Map.entry('g', MonsterAttackPreference.ATTACK_PREFERENCE_GOBLIN));

    private static final Map<String, RandomItemType> itemTypeMap = noCaseMap(Map.ofEntries(
            Map.entry("WEAPON", RandomItemType.RANDOM_ITEM_WEAPON),
            Map.entry("ARMOR", RandomItemType.RANDOM_ITEM_ARMOR),
            Map.entry("MISC", RandomItemType.RANDOM_ITEM_MICS),
            Map.entry("SWORD", RandomItemType.RANDOM_ITEM_SWORD),
            Map.entry("DAGGER", RandomItemType.RANDOM_ITEM_DAGGER),
            Map.entry("AXE", RandomItemType.RANDOM_ITEM_AXE),
            Map.entry("SPEAR", RandomItemType.RANDOM_ITEM_SPEAR),
            Map.entry("BOW", RandomItemType.RANDOM_ITEM_BOW),
            Map.entry("MACE", RandomItemType.RANDOM_ITEM_MACE),
            Map.entry("CLUB", RandomItemType.RANDOM_ITEM_CLUB),
            Map.entry("STAFF", RandomItemType.RANDOM_ITEM_STAFF),
            Map.entry("LEATHER", RandomItemType.RANDOM_ITEM_LEATHER_ARMOR),
            Map.entry("CHAIN", RandomItemType.RANDOM_ITEM_CHAIN_ARMOR),
            Map.entry("PLATE", RandomItemType.RANDOM_ITEM_PLATE_ARMOR),
            Map.entry("SHIELD", RandomItemType.RANDOM_ITEM_SHIELD),
            Map.entry("HELM", RandomItemType.RANDOM_ITEM_HELMET),
            Map.entry("BELT", RandomItemType.RANDOM_ITEM_BELT),
            Map.entry("CAPE", RandomItemType.RANDOM_ITEM_CLOAK),
            Map.entry("GAUNTLETS", RandomItemType.RANDOM_ITEM_GAUNTLETS),
            Map.entry("BOOTS", RandomItemType.RANDOM_ITEM_BOOTS),
            Map.entry("RING", RandomItemType.RANDOM_ITEM_RING),
            Map.entry("AMULET", RandomItemType.RANDOM_ITEM_AMULET),
            Map.entry("WAND", RandomItemType.RANDOM_ITEM_WAND),
            Map.entry("SCROLL", RandomItemType.RANDOM_ITEM_SPELL_SCROLL),
            Map.entry("GEM", RandomItemType.RANDOM_ITEM_GEM)));

    public IndexedArray<MonsterId, MonsterInfo> infos =
            IndexedArray.filled(Segment.of(MonsterId.MONSTER_FIRST, MonsterId.MONSTER_LAST), MonsterInfo::new);
    public String[] uniqueNames = new String[31]; // Names of unique monsters, see Actor::uniqueNameIndex. Element 0 is unused.

    public MonsterStats() {
        Arrays.fill(uniqueNames, "");
    }

    // TODO(captainurist): move to Engine/Tables?
    //----- (0045501E) --------------------------------------------------------
    public void Initialize(Blob monsters) {
        // monsters.txt table structure: id | name (localized) | internal name | level | hp | ac | exp | treasure |
        //                               blood splat | flying | movement | ai | hostility | speed | recovery |
        //                               attack prefs | special attack | a1 type | a1 dmg | a1 missile |
        //                               a2 chance | a2 type | a2 dmg | a2 missile |
        //                               s1 chance | s1 (skill+spell) | s2 chance | s2 (skill+spell) |
        //                               res fire/air/water/earth/mind/spirit/body/light/dark/physical |
        //                               special ability.
        for (String line : TableText.dataLines(monsters, 4)) {
            String[] tokens = TableText.cells(line, 39);

            MonsterId id = MonsterId.of(parseInt(tokens[0]));
            MonsterInfo info = infos.get(id);
            info.id = id;
            info.name = unquote(tokens[1]);
            info.internalName = unquote(tokens[2]);
            info.level = parseInt(tokens[3]) & 0xFF;
            info.hp = parseThousand(tokens[4]) & 0xFFFFFFFFL;
            info.ac = parseInt(tokens[5]) & 0xFFFFFFFFL;
            info.exp = parseThousand(tokens[6]) & 0xFFFFFFFFL;
            parseTreasure(tokens[7], info);
            info.bloodSplatOnDeath = parseInt(tokens[8]) != 0;
            info.flying = parseYesNo(tokens[9]);
            info.movementType = movementMap.getOrDefault(tokens[10], MonsterMovementType.MONSTER_MOVEMENT_TYPE_FREE);
            info.aiType = aiMap.getOrDefault(tokens[11], MonsterAiType.MONSTER_AI_AGGRESSIVE);
            info.hostilityType = MonsterHostility.of(parseInt(tokens[12]));
            info.baseSpeed = parseInt(tokens[13]) & 0xFFFFFFFFL;
            info.recoveryTime = Duration.fromTicks(parseInt(tokens[14]));

            parseAttackPrefs(tokens[15], info);
            parseSpecialAttack(tokens[16], info);

            info.attack1Type = ParseAttackType(tokens[17]);
            Damage attack1 = ParseDamage(tokens[18]);
            info.attack1DamageDiceRolls = attack1.rolls;
            info.attack1DamageDiceSides = attack1.sides;
            info.attack1DamageBonus = attack1.bonus;
            info.attack1MissileType = ParseMissleAttackType(tokens[19]);
            info.attack2Chance = parseInt(tokens[20]) & 0xFF;
            info.attack2Type = ParseAttackType(tokens[21]);
            Damage attack2 = ParseDamage(tokens[22]);
            info.attack2DamageDiceRolls = attack2.rolls;
            info.attack2DamageDiceSides = attack2.sides;
            info.attack2DamageBonus = attack2.bonus;
            info.attack2MissileType = ParseMissleAttackType(tokens[23]);
            info.spell1UseChance = parseInt(tokens[24]) & 0xFF;
            SpellEntry spell1 = parseSpellEntry(tokens[25]);
            info.spell1Id = spell1.spellId;
            info.spell1SkillMastery = spell1.mastery;
            info.spell2UseChance = parseInt(tokens[26]) & 0xFF;
            SpellEntry spell2 = parseSpellEntry(tokens[27]);
            info.spell2Id = spell2.spellId;
            info.spell2SkillMastery = spell2.mastery;
            info.resFire = parseResistance(tokens[28]);
            info.resAir = parseResistance(tokens[29]);
            info.resWater = parseResistance(tokens[30]);
            info.resEarth = parseResistance(tokens[31]);
            info.resMind = parseResistance(tokens[32]);
            info.resSpirit = parseResistance(tokens[33]);
            info.resBody = parseResistance(tokens[34]);
            info.resLight = parseResistance(tokens[35]);
            info.resDark = parseResistance(tokens[36]);
            info.resPhysical = parseResistance(tokens[37]);
            parseSpecialAbility(tokens[38], info);
        }
    }

    //----- (00454F4E) --------------------------------------------------------
    public void InitializePlacements(Blob placements) {
        // placemon.txt table structure: index | name (localized).
        for (String line : TableText.dataLines(placements, 1)) {
            String[] tokens = TableText.cells(line, 2);
            int i = parseInt(tokens[0]);
            uniqueNames[i] = unquote(tokens[1]);
        }
    }

    public static MonsterId GetBaseMonsterId(MonsterId monsterId) {
        if (monsterId == MonsterId.MONSTER_INVALID)
            return MonsterId.MONSTER_INVALID;
        // Base monster IDs are always the first in their group of 3 (e.g. MONSTER_ANGEL_A, MONSTER_ANGEL_B, MONSTER_ANGEL_C).
        return MonsterId.of(monsterId.value() - ((monsterId.value() - 1) % 3));
    }

    //----- (004548E2) --------------------------------------------------------
    private static SpellId ParseSpellType(String name) {
        SpellId result = monsterSpellMap.get(name);
        if (result != null)
            return result;
        MM_WARNING("Unknown monster spell {}", name);
        return SpellId.SPELL_NONE;
    }

    private static CombinedSkillValue ParseSkillValue(String skillString, String masteryString) {
        var skill = CommonSerialization.INT.tryDeserialize(skillString);
        if (skill.isEmpty())
            return CombinedSkillValue.none(); // TODO(captainurist): this does happen, investigate.

        Mastery mastery = switch (masteryString) {
            case "N" -> Mastery.MASTERY_NOVICE;
            case "E" -> Mastery.MASTERY_EXPERT;
            case "M" -> Mastery.MASTERY_MASTER;
            case "G" -> Mastery.MASTERY_GRANDMASTER;
            default -> throw new OeException("Invalid character skill mastery string '{}'", masteryString);
        };

        return new CombinedSkillValue(skill.get(), mastery);
    }

    //----- (00454CB4) --------------------------------------------------------
    private static DamageType ParseAttackType(String damageTypeStr) {
        return damageTypeMap.getOrDefault(damageTypeStr, DamageType.DAMAGE_PHYSICAL);
    }

    private record Damage(int rolls, int sides, int bonus) {}

    //----- (00454D7D) --------------------------------------------------------
    // Damage cell format: "<rolls>D<sides>[+<bonus>]" or just "<value>" (treated as rolls=value, sides=1).
    private static Damage ParseDamage(String damageStr) {
        int rolls = 0;
        int sides = 1;
        int bonus = 0;
        if (damageStr.isEmpty())
            return new Damage(rolls, sides, bonus);

        // Split off optional "+<bonus>" tail.
        String head = damageStr;
        int plus = damageStr.indexOf('+');
        if (plus != -1) {
            head = damageStr.substring(0, plus);
            String bonusPart = damageStr.substring(plus + 1);
            if (!bonusPart.isEmpty())
                bonus = parseInt(bonusPart) & 0xFF;
        }

        // Split head on 'D' (case-insensitive). With 'D' we have rolls D sides. Without it, head is just rolls.
        int d = indexOfEither(head, 'd', 'D');
        if (d != -1) {
            if (d > 0)
                rolls = parseInt(head.substring(0, d)) & 0xFF;
            String sidesPart = head.substring(d + 1);
            if (!sidesPart.isEmpty())
                sides = parseInt(sidesPart) & 0xFF;
        } else {
            rolls = parseInt(head) & 0xFF;
        }
        return new Damage(rolls, sides, bonus);
    }

    //----- (00454E3A) --------------------------------------------------------
    private static MonsterProjectile ParseMissleAttackType(String missleAttackStr) {
        // TODO(captainurist): this is broken, we get "FireAr" for flaming arrow here.
        return switch (Ascii.toLower(missleAttackStr)) {
            case "arrow" -> MonsterProjectile.MONSTER_PROJECTILE_ARROW;
            case "arrowf" -> MonsterProjectile.MONSTER_PROJECTILE_FLAMING_ARROW;
            case "fire" -> MonsterProjectile.MONSTER_PROJECTILE_FIRE_BOLT;
            case "air" -> MonsterProjectile.MONSTER_PROJECTILE_AIR_BOLT;
            case "water" -> MonsterProjectile.MONSTER_PROJECTILE_WATER_BOLT;
            case "earth" -> MonsterProjectile.MONSTER_PROJECTILE_EARTH_BOLT;
            case "spirit" -> MonsterProjectile.MONSTER_PROJECTILE_SPIRIT_BOLT;
            case "mind" -> MonsterProjectile.MONSTER_PROJECTILE_MIND_BOLT;
            case "body" -> MonsterProjectile.MONSTER_PROJECTILE_BODY_BOLT;
            case "light" -> MonsterProjectile.MONSTER_PROJECTILE_LIGHT_BOLT;
            case "dark" -> MonsterProjectile.MONSTER_PROJECTILE_DARK_BOLT;
            case "ener" -> MonsterProjectile.MONSTER_PROJECTILE_ENERGY_BOLT;
            default -> MonsterProjectile.MONSTER_PROJECTILE_NONE;
        };
    }

    private static MonsterSpecialAttack ParseSpecialAttack(String specAttStr) {
        String tmp = Ascii.toLower(specAttStr);

        if (tmp.startsWith("curse")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_CURSE;
        } else if (tmp.startsWith("weak")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_WEAK;
        } else if (tmp.startsWith("asleep")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_SLEEP;
        } else if (tmp.startsWith("afraid")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_FEAR;
        } else if (tmp.startsWith("drunk")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_DRUNK;
        } else if (tmp.startsWith("insane")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_INSANE;
        } else if (tmp.startsWith("poison weak") || tmp.startsWith("poison1")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_POISON_WEAK;
        } else if (tmp.startsWith("poison medium") || tmp.startsWith("poison2")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_POISON_MEDIUM;
        } else if (tmp.startsWith("poison severe") || tmp.startsWith("poison3")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_POISON_SEVERE;
        } else if (tmp.startsWith("disease weak") || tmp.startsWith("disease1")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_DISEASE_WEAK;
        } else if (tmp.startsWith("disease medium") || tmp.startsWith("disease2")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_DISEASE_MEDIUM;
        } else if (tmp.startsWith("disease severe") || tmp.startsWith("disease3")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_DISEASE_SEVERE;
        } else if (tmp.startsWith("paralyze")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_PARALYZED;
        } else if (tmp.startsWith("uncon")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_UNCONSCIOUS;
        } else if (tmp.startsWith("dead")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_DEAD;
        } else if (tmp.startsWith("stone")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_PETRIFIED;
        } else if (tmp.startsWith("errad")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_ERADICATED;
        } else if (tmp.startsWith("brkitem")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_BREAK_ANY;
        } else if (tmp.startsWith("brkarmor")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_BREAK_ARMOR;
        } else if (tmp.startsWith("brkweapon")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_BREAK_WEAPON;
        } else if (tmp.startsWith("steal")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_STEAL;
        } else if (tmp.startsWith("age")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_AGING;
        } else if (tmp.startsWith("drainsp")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_MANA_DRAIN;
        } else if (tmp.startsWith("none") || tmp.startsWith("0")) {
            return MonsterSpecialAttack.SPECIAL_ATTACK_NONE;
        } else {
            MM_WARNING("ParseSpecialAttack:: Unknown monster special attack '{}'", tmp);
        }

        return MonsterSpecialAttack.SPECIAL_ATTACK_NONE;
    }

    // "Imm" in any of the resistance columns means full immunity, encoded as 200.
    private static int parseResistance(String s) {
        return Ascii.noCaseEquals(s, "Imm") ? 200 : parseInt(s) & 0xFF;
    }

    private static boolean parseYesNo(String s) {
        if (Ascii.noCaseEquals(s, "Y"))
            return true;
        if (Ascii.noCaseEquals(s, "N"))
            return false;
        throw new OeException("Expected 'Y' or 'N', got '{}'", s);
    }

    // Parse a string of single-char flags. Letters set ATTACK_PREFERENCE_* class flags, digits 2-4 set
    // numCharactersAttackedPerSpecialAbility.
    private static void parseAttackPrefs(String cell, MonsterInfo info) {
        info.attackPreferences = Flags.none();
        info.numCharactersAttackedPerSpecialAbility = 0;
        for (int i = 0; i < cell.length(); i++) {
            char lc = Ascii.toLower(cell.charAt(i));
            if (lc >= '2' && lc <= '4') {
                info.numCharactersAttackedPerSpecialAbility = lc - '0';
            } else if (attackPrefMap.containsKey(lc)) {
                info.attackPreferences = info.attackPreferences.with(attackPrefMap.get(lc));
            }
        }
    }

    // Special-attack cell: "<name>[x<level>]", default level 1, e.g. "BrkArmor", "Diseasex2".
    private static void parseSpecialAttack(String cell, MonsterInfo info) {
        info.specialAttackLevel = 1;
        info.specialAttackType = MonsterSpecialAttack.SPECIAL_ATTACK_NONE;
        if (cell.length() <= 1)
            return;
        String name = cell;
        int x = 0;
        while (x < name.length() && Ascii.toLower(name.charAt(x)) != 'x') x++;
        if (x < name.length()) {
            info.specialAttackLevel = parseInt(name.substring(x + 1)) & 0xFF;
            name = name.substring(0, x);
        }
        info.specialAttackType = ParseSpecialAttack(name);
    }

    private record SpellEntry(SpellId spellId, CombinedSkillValue mastery) {}

    // Spell cells. Format: "<spell name>,<mastery>[,]<skill>".
    // Spell names may contain spaces. Efreet's spell cell is "Lightning Bolt,M10", so the second comma is optional.
    private static SpellEntry parseSpellEntry(String cell) {
        SpellEntry none = new SpellEntry(SpellId.SPELL_NONE, CombinedSkillValue.none());
        if (cell.length() < 2)
            return none;
        List<String> parts = Split.by(unquote(cell), ',');
        String name = parts.get(0);
        if (name.isEmpty())
            return none;
        SpellId spellId = ParseSpellType(name);
        String mastery = parts.size() > 1 ? parts.get(1) : "";
        String skill = parts.size() > 2 ? parts.get(2) : "";
        if (skill.isEmpty() && mastery.length() > 1) {
            skill = mastery.substring(1);
            mastery = mastery.substring(0, 1);
        }
        return new SpellEntry(spellId, skill.isEmpty() ? CombinedSkillValue.none() : ParseSkillValue(skill, mastery));
    }

    // Special-ability cell. Format is one of:
    //   "Shot Nx"            - multi-shot, N extra shots.
    //   "Summon <where> <name> [a|b|c|...]" - summon a monster, group letter at end picks monster A/B/C subtype.
    //   "Explode <dmg>"      - explode-on-death, damage parsed via ParseDamage.
    private static void parseSpecialAbility(String cell, MonsterInfo info) {
        info.specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_NONE;
        info.specialAbilityDamageDiceBonus = 0;
        String normalized = unquote(cell).replace(',', ' ').replace('\t', ' ');
        List<String> props = Split.by(normalized, ' ').stream().filter(prop -> !prop.isEmpty()).toList();
        if (props.isEmpty() || props.size() >= 10)
            return;

        if (Ascii.noCaseEquals(props.get(0), "shot")) {
            info.specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_MULTI_SHOT;
            // props[1] is "xN" (e.g. "x2", "x3"), skip the leading 'x'.
            info.specialAbilityDamageDiceBonus = parseInt(props.get(1).substring(1)) & 0xFF;
        } else if (Ascii.noCaseEquals(props.get(0), "summon")) {
            info.specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_SUMMON;
            // Format: "Summon <where> <name...> [a|b|c]"
            assert props.size() >= 4 : "Malformed summon ability";
            String summonName = String.join(" ", props.subList(2, props.size()));
            info.specialAbilityDamageDiceRolls = switch (Ascii.toLower(props.getLast().charAt(0))) {
                case 'a' -> 1;
                case 'b' -> 2;
                case 'c' -> 3;
                default -> 0;
            };
            info.field_3C_some_special_attack =
                    (short) GetBaseMonsterId(pMonsterTable.GetMonsterIDByName(summonName)).value();
            // TODO(captainurist): do a honest parse of air/ground.
            info.specialAbilityDamageDiceSides = Ascii.noCaseEquals(props.get(1), "ground") ? 1 : 0;
            if (info.field_3C_some_special_attack == MonsterId.MONSTER_INVALID.value())
                info.specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_NONE;
        } else if (Ascii.noCaseEquals(props.get(0), "explode")) {
            info.specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_EXPLODE;
            Damage damage = ParseDamage(props.get(1));
            info.specialAbilityDamageDiceRolls = damage.rolls;
            info.specialAbilityDamageDiceSides = damage.sides;
            info.specialAbilityDamageDiceBonus = damage.bonus;
            // TODO(captainurist): makes no sense.
            info.field_3C_some_special_attack = (short) ParseAttackType(props.get(0)).value();
        }
    }

    // Treasure cell format: "[NN%][MdS][+][Llvl[ItemType]]"
    // - NN%       — drop chance (0..100). If dice or level are present without %, chance defaults to 100.
    // - MdS       — gold roll: M dice of S sides each.
    // - +         — optional separator between dice and level, both `5%5D10+L2Cape` and `300D10L5` occur.
    // - Llvl      — treasure level digit (1..7).
    // - ItemType  — item-type name (e.g. "Amulet"), looked up in itemTypeMap.
    private static void parseTreasure(String s, MonsterInfo info) {
        info.treasureDropChance = 0;
        info.goldDiceRolls = 0;
        info.goldDiceSides = 0;
        info.treasureType = RandomItemType.RANDOM_ITEM_ANY;
        info.treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;

        // Edge case: 37 monsters have a literal "0" cell - they drop nothing, leave fields at default.
        if (s.equals("0"))
            return;

        // Step 1: split off the "<chance>%" prefix.
        String rest = s;
        int pct = s.indexOf('%');
        if (pct != -1) {
            info.treasureDropChance = parseInt(s.substring(0, pct)) & 0xFF;
            rest = s.substring(pct + 1);
        } else {
            info.treasureDropChance = 100; // No %, but other flags present.
        }

        // Step 2: split the rest on the first 'L' (case-insensitive) into a dice part and a level/item part.
        String dicePart;
        String levelPart = "";
        int l = indexOfEither(rest, 'l', 'L');
        if (l != -1) {
            dicePart = rest.substring(0, l);
            levelPart = rest.substring(l);
        } else {
            dicePart = rest;
        }

        // Step 3: trim trailing '+' from dice part and parse "<rolls>D<sides>".
        if (dicePart.endsWith("+"))
            dicePart = dicePart.substring(0, dicePart.length() - 1);
        int d = indexOfEither(dicePart, 'd', 'D');
        if (d != -1) {
            info.goldDiceRolls = parseInt(dicePart.substring(0, d)) & 0xFF;
            info.goldDiceSides = parseInt(dicePart.substring(d + 1)) & 0xFF;
        }

        // Step 4: level part is "L<digit>[ItemType]".
        if (!levelPart.isEmpty()) {
            levelPart = levelPart.substring(1); // drop the 'L'
            if (!levelPart.isEmpty() && levelPart.charAt(0) >= '0' && levelPart.charAt(0) <= '9') {
                info.treasureLevel = ItemTreasureLevel.of(levelPart.charAt(0) - '0');
                String itemName = levelPart.substring(1);
                if (!itemName.isEmpty())
                    info.treasureType = itemTypeMap.getOrDefault(itemName, RandomItemType.RANDOM_ITEM_ANY);
            }
        }
    }

    // HP and EXP cells are mostly plain numbers, but a couple of monsters use a quoted thousand-separated
    // format like `" 1,300 "` (English) or `"1 300"` (German). Strip surrounding quotes/whitespace and any
    // thousand-separator commas or spaces, then parse as int.
    private static int parseThousand(String s) {
        return parseInt(trim(unquote(s)).replace(",", "").replace(" ", ""));
    }

    private static int parseInt(String s) {
        return CommonSerialization.INT.deserialize(s);
    }

    private static int indexOfEither(String s, char a, char b) {
        for (int i = 0; i < s.length(); i++)
            if (s.charAt(i) == a || s.charAt(i) == b)
                return i;
        return -1;
    }

    private static <T> Map<String, T> noCaseMap(Map<String, T> entries) {
        TreeMap<String, T> result = new TreeMap<>(Ascii.NO_CASE_LESS);
        result.putAll(entries);
        return result;
    }
}
