package org.jenroth.engine.objects;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.utility.Flags;

public class MonsterInfo {
    public String name = ""; // As displayed in the game, e.g. "Archangel".
    public String internalName = ""; // E.g. "Angel C".
    public int level = 0;
    public int treasureDropChance = 0; // Chance to drop an item, in [0, 100].
    public ItemTreasureLevel treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;
    public RandomItemType treasureType = RandomItemType.RANDOM_ITEM_ANY;
    public int goldDiceRolls = 0;
    public int goldDiceSides = 0;
    public boolean flying = false;
    public MonsterMovementType movementType = MonsterMovementType.MONSTER_MOVEMENT_TYPE_SHORT;
    public MonsterAiType aiType = MonsterAiType.MONSTER_AI_SUICIDE;
    public MonsterHostility hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
    public MonsterSpecialAttack specialAttackType = MonsterSpecialAttack.SPECIAL_ATTACK_NONE;
    public int specialAttackLevel = 0;
    public DamageType attack1Type = DamageType.DAMAGE_FIRE; // TODO(captainurist): that's... a weird default.
    public int attack1DamageDiceRolls = 0;
    public int attack1DamageDiceSides = 0;
    public int attack1DamageBonus = 0;
    public MonsterProjectile attack1MissileType = MonsterProjectile.MONSTER_PROJECTILE_NONE;
    public int attack2Chance = 0;
    public DamageType attack2Type = DamageType.DAMAGE_FIRE; // TODO(captainurist): and here, weird default.
    public int attack2DamageDiceRolls = 0;
    public int attack2DamageDiceSides = 0;
    public int attack2DamageBonus = 0;
    public MonsterProjectile attack2MissileType = MonsterProjectile.MONSTER_PROJECTILE_NONE;
    public int spell1UseChance = 0; // In [0, 100].
    public SpellId spell1Id = SpellId.SPELL_NONE;
    public CombinedSkillValue spell1SkillMastery = new CombinedSkillValue();
    public int spell2UseChance = 0; // In [0, 100].
    public SpellId spell2Id = SpellId.SPELL_NONE;
    public CombinedSkillValue spell2SkillMastery = new CombinedSkillValue();
    public int resFire = 0;
    public int resAir = 0;
    public int resWater = 0;
    public int resEarth = 0;
    public int resMind = 0;
    public int resSpirit = 0;
    public int resBody = 0;
    public int resLight = 0;
    public int resDark = 0;
    public int resPhysical = 0;
    public MonsterSpecialAbility specialAbilityType = MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_NONE;
    public int specialAbilityDamageDiceRolls = 0;
    public int specialAbilityDamageDiceSides = 0;
    public int specialAbilityDamageDiceBonus = 0;
    public int numCharactersAttackedPerSpecialAbility = 0;
    public MonsterId id = MonsterId.MONSTER_INVALID;
    public boolean bloodSplatOnDeath = false; // true for bloodsplat on death
    public short field_3C_some_special_attack = 0; // TODO(captainurist): MonsterId for MONSTER_SPECIAL_ABILITY_EXPLODE, DamageType for MONSTER_SPECIAL_ABILITY_EXPLODE. Split.
    public short field_3E = 0;
    public long hp = 0;
    public long ac = 0;
    public long exp = 0; // Amount of experience the party gains upon killing this monster.
    public long baseSpeed = 0;
    public Duration recoveryTime = new Duration();
    public Flags<MonsterAttackPreference> attackPreferences = Flags.none();

    public MonsterInfo copy() {
        MonsterInfo result = new MonsterInfo();
        result.name = name;
        result.internalName = internalName;
        result.level = level;
        result.treasureDropChance = treasureDropChance;
        result.treasureLevel = treasureLevel;
        result.treasureType = treasureType;
        result.goldDiceRolls = goldDiceRolls;
        result.goldDiceSides = goldDiceSides;
        result.flying = flying;
        result.movementType = movementType;
        result.aiType = aiType;
        result.hostilityType = hostilityType;
        result.specialAttackType = specialAttackType;
        result.specialAttackLevel = specialAttackLevel;
        result.attack1Type = attack1Type;
        result.attack1DamageDiceRolls = attack1DamageDiceRolls;
        result.attack1DamageDiceSides = attack1DamageDiceSides;
        result.attack1DamageBonus = attack1DamageBonus;
        result.attack1MissileType = attack1MissileType;
        result.attack2Chance = attack2Chance;
        result.attack2Type = attack2Type;
        result.attack2DamageDiceRolls = attack2DamageDiceRolls;
        result.attack2DamageDiceSides = attack2DamageDiceSides;
        result.attack2DamageBonus = attack2DamageBonus;
        result.attack2MissileType = attack2MissileType;
        result.spell1UseChance = spell1UseChance;
        result.spell1Id = spell1Id;
        result.spell1SkillMastery = spell1SkillMastery;
        result.spell2UseChance = spell2UseChance;
        result.spell2Id = spell2Id;
        result.spell2SkillMastery = spell2SkillMastery;
        result.resFire = resFire;
        result.resAir = resAir;
        result.resWater = resWater;
        result.resEarth = resEarth;
        result.resMind = resMind;
        result.resSpirit = resSpirit;
        result.resBody = resBody;
        result.resLight = resLight;
        result.resDark = resDark;
        result.resPhysical = resPhysical;
        result.specialAbilityType = specialAbilityType;
        result.specialAbilityDamageDiceRolls = specialAbilityDamageDiceRolls;
        result.specialAbilityDamageDiceSides = specialAbilityDamageDiceSides;
        result.specialAbilityDamageDiceBonus = specialAbilityDamageDiceBonus;
        result.numCharactersAttackedPerSpecialAbility = numCharactersAttackedPerSpecialAbility;
        result.id = id;
        result.bloodSplatOnDeath = bloodSplatOnDeath;
        result.field_3C_some_special_attack = field_3C_some_special_attack;
        result.field_3E = field_3E;
        result.hp = hp;
        result.ac = ac;
        result.exp = exp;
        result.baseSpeed = baseSpeed;
        result.recoveryTime = recoveryTime;
        result.attackPreferences = attackPreferences;
        return result;
    }
}
