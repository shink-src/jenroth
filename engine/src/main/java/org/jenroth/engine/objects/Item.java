package org.jenroth.engine.objects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jenroth.core.time.Time;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapTreasureLevel;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.data.SpecialEnchantmentData;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.utility.Flags;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.objects.Attribute.*;
import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.objects.ItemEnchantment.*;
import static org.jenroth.engine.objects.ItemId.*;
import static org.jenroth.engine.objects.ItemType.*;
import static org.jenroth.engine.objects.Skill.*;
import static org.jenroth.engine.tables.ItemTable.pItemTable;

public class Item implements Cloneable {
    private static final Map<ItemEnchantment, Map<Attribute, CEnchantment>> specialBonusMap = new TreeMap<>();
    private static final Map<ItemId, Map<Attribute, CEnchantment>> artifactBonusMap = new TreeMap<>();

    private static final Map<ItemId, ItemId> itemTextureIdByItemId = Map.ofEntries(
            Map.entry(ITEM_RELIC_HARECKS_LEATHER, ITEM_POTION_STONESKIN),
            Map.entry(ITEM_ARTIFACT_YORUBA, ITEM_POTION_HARDEN_ITEM),
            Map.entry(ITEM_ARTIFACT_GOVERNORS_ARMOR, ITEM_POTION_WATER_BREATHING),
            Map.entry(ITEM_ARTIFACT_ELVEN_CHAINMAIL, ITEM_FINE_CHAIN_MAIL),
            Map.entry(ITEM_ARTIFACT_SEVEN_LEAGUE_BOOTS, ITEM_SCROLL_FEATHER_FALL),
            Map.entry(ITEM_RELIC_TALEDONS_HELM, ITEM_POTION_CURE_INSANITY),
            Map.entry(ITEM_RELIC_SCHOLARS_CAP, ITEM_POTION_MIGHT_BOOST),
            Map.entry(ITEM_RELIC_PHYNAXIAN_CROWN, ITEM_POTION_INTELLECT_BOOST),
            Map.entry(ITEM_ARTIFACT_MINDS_EYE, ITEM_MOGRED_HELM),
            Map.entry(ITEM_SPECIAL_SHADOWS_MASK, ITEM_SCROLL_DETECT_LIFE),
            Map.entry(ITEM_RELIC_TITANS_BELT, ITEM_SCROLL_WATER_RESISTANCE),
            Map.entry(ITEM_ARTIFACT_HEROS_BELT, ITEM_GILDED_BELT),
            Map.entry(ITEM_RELIC_TWILIGHT, ITEM_SCROLL_ICE_BOLT),
            Map.entry(ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP, ITEM_SCROLL_TOWN_PORTAL),
            Map.entry(ITEM_SPECIAL_SUN_CLOAK, ITEM_SCROLL_TURN_UNDEAD),
            Map.entry(ITEM_SPECIAL_MOON_CLOAK, ITEM_SCROLL_REMOVE_CURSE),
            Map.entry(ITEM_SPECIAL_VAMPIRES_CAPE, ITEM_SCROLL_HEROISM));

    public static Item ptr_50C9A4_ItemToEnchant;

    public ItemId itemId = ITEM_NULL;
    public int potionPower = 0; // Only for potions.
    public int goldAmount = 0; // Only for gold.

    // TODO(captainurist): introduce ATTRIBUTE_NULL?
    public Attribute standardEnchantment; // Standard (attribute) enchantment, null if none.
    public int standardEnchantmentStrength = 0; // Attribute enchantment strength - bonus value for the attribute.
    public ItemEnchantment specialEnchantment = ITEM_ENCHANTMENT_NULL; // Special named enchantment, if any.
    public int numCharges = 0; // Number of wand charges, wand disappears when this gets down to 0.
    public int maxCharges = 0; // Max charges in a wand. This is used when recharging.
    public Flags<ItemFlag> flags = Flags.none(); // Item flags.
    public int lichJarCharacterIndex = -1; // Only for full lich jars. 0-based index of the character whose earthly remains are stored in it.
                                           // Or whatever it is that's in the lich jar.
    public Time enchantmentExpirationTime = new Time(); // Enchantment expiration time, if this item is temporarily
                                                        // enchanted. Note that both special and attribute enchantments
                                                        // can be temporary, but in MM7 we only have special temporary
                                                        // enchantments.

    public Item() {}

    public Item(ItemId itemId) {
        this.itemId = itemId;
    }

    /** Result of {@link #_439DF3_get_additional_damage()}. */
    public record AdditionalDamage(int damage, DamageType damageType, boolean vampiyr) {}

    public Item copy() {
        try {
            return (Item) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    /** Copies all fields of {@code other} into this item. */
    public void assign(Item other) {
        itemId = other.itemId;
        potionPower = other.potionPower;
        goldAmount = other.goldAmount;
        standardEnchantment = other.standardEnchantment;
        standardEnchantmentStrength = other.standardEnchantmentStrength;
        specialEnchantment = other.specialEnchantment;
        numCharges = other.numCharges;
        maxCharges = other.maxCharges;
        flags = other.flags;
        lichJarCharacterIndex = other.lichJarCharacterIndex;
        enchantmentExpirationTime = other.enchantmentExpirationTime;
    }

    public static void PopulateSpecialBonusMap() {
        // of Protection, +10 to all Resistances (description in txt says all 4, need to verify!)
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_AIR, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_BODY, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_EARTH, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_FIRE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_MIND, 10);
        //AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_SPIRIT, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PROTECTION, ATTRIBUTE_RESIST_WATER, 10);

        // of The Gods, +10 to all Seven Statistics
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_ACCURACY, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_INTELLIGENCE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_ENDURANCE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_LUCK, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_SPEED, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_MIGHT, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GODS, ATTRIBUTE_PERSONALITY, 10);

        // of Air Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_AIR_MAGIC, ATTRIBUTE_SKILL_AIR, 0, SKILL_AIR);

        // of Body Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_BODY_MAGIC, ATTRIBUTE_SKILL_BODY, 0, SKILL_BODY);

        // of Dark Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DARK_MAGIC, ATTRIBUTE_SKILL_DARK, 0, SKILL_DARK);

        // of Earth Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_EARTH_MAGIC, ATTRIBUTE_SKILL_EARTH, 0, SKILL_EARTH);

        // of Fire Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_FIRE_MAGIC, ATTRIBUTE_SKILL_FIRE, 0, SKILL_FIRE);

        // of Light Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_LIGHT_MAGIC, ATTRIBUTE_SKILL_LIGHT, 0, SKILL_LIGHT);

        // of Mind Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_MIND_MAGIC, ATTRIBUTE_SKILL_MIND, 0, SKILL_MIND);

        // of Spirit Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SPIRIT_MAGIC, ATTRIBUTE_SKILL_SPIRIT, 0, SKILL_SPIRIT);

        // of Water Magic
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_WATER_MAGIC, ATTRIBUTE_SKILL_WATER, 0, SKILL_WATER);

        // of Doom, +1 to Seven Stats, HP, SP, Armor, Resistances (in txt it says 4, need to check!)
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_ACCURACY, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_INTELLIGENCE, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_ENDURANCE, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_LUCK, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_SPEED, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_MIGHT, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_PERSONALITY, 1);

        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_AIR, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_BODY, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_EARTH, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_FIRE, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_MIND, 1);
        //AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_SPIRIT, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_RESIST_WATER, 1);

        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_AC_BONUS, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_HEALTH, 1);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DOOM, ATTRIBUTE_MANA, 1);

        // of Earth
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_EARTH, ATTRIBUTE_AC_BONUS, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_EARTH, ATTRIBUTE_ENDURANCE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_EARTH, ATTRIBUTE_HEALTH, 10);

        // of Life
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_LIFE, ATTRIBUTE_HEALTH, 10);

        // Rogues
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_ROGUES, ATTRIBUTE_ACCURACY, 5);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_ROGUES, ATTRIBUTE_SPEED, 5);

        // of The Dragon
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_DRAGON, ATTRIBUTE_MIGHT, 25);

        // of The Eclipse
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_ECLIPSE, ATTRIBUTE_MANA, 10);

        // of The Golem
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GOLEM, ATTRIBUTE_AC_BONUS, 5);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_GOLEM, ATTRIBUTE_ENDURANCE, 15);

        // of The Moon
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_MOON, ATTRIBUTE_INTELLIGENCE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_MOON, ATTRIBUTE_LUCK, 10);

        // of The Phoenix
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_PHOENIX, ATTRIBUTE_RESIST_FIRE, 30);

        // of The Sky
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SKY, ATTRIBUTE_INTELLIGENCE, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SKY, ATTRIBUTE_MANA, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SKY, ATTRIBUTE_SPEED, 10);

        // of The Stars
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_STARS, ATTRIBUTE_ACCURACY, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_STARS, ATTRIBUTE_ENDURANCE, 10);

        // of The Sun
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SUN, ATTRIBUTE_MIGHT, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_SUN, ATTRIBUTE_PERSONALITY, 10);

        // of The Troll
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_TROLL, ATTRIBUTE_ENDURANCE, 15);

        // of The Unicorn
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_UNICORN, ATTRIBUTE_LUCK, 15);

        // Warriors
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_WARRIORS, ATTRIBUTE_ENDURANCE, 5);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_WARRIORS, ATTRIBUTE_MIGHT, 5);

        // Wizards
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_WIZARDS, ATTRIBUTE_INTELLIGENCE, 5);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_WIZARDS, ATTRIBUTE_PERSONALITY, 5);

        // Monks
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_MONKS, ATTRIBUTE_SKILL_DODGE, 3, SKILL_DODGE);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_MONKS, ATTRIBUTE_SKILL_UNARMED, 3, SKILL_UNARMED);

        // Thieves
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_THIEVES, ATTRIBUTE_SKILL_STEALING, 3, SKILL_STEALING);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_THIEVES, ATTRIBUTE_SKILL_TRAP_DISARM, 3, SKILL_TRAP_DISARM);

        // of Identifying
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_IDENTIFYING, ATTRIBUTE_SKILL_ITEM_ID, 3, SKILL_ITEM_ID);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_IDENTIFYING, ATTRIBUTE_SKILL_MONSTER_ID, 3, SKILL_MONSTER_ID);

        // Assassins
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_ASSASINS, ATTRIBUTE_SKILL_TRAP_DISARM, 2, SKILL_TRAP_DISARM);

        // Barbarians
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_BARBARIANS, ATTRIBUTE_AC_BONUS, 5);

        // of the Storm
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_STORM, ATTRIBUTE_RESIST_AIR, 20);

        // of the Ocean
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_OCEAN, ATTRIBUTE_RESIST_WATER, 10);
        AddToMap(specialBonusMap, ITEM_ENCHANTMENT_OF_OCEAN, ATTRIBUTE_SKILL_ALCHEMY, 2, SKILL_ALCHEMY);
    }

    public static void PopulateArtifactBonusMap() {
        // Puck
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_PUCK, ATTRIBUTE_SPEED, 40);

        // Iron Feather
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_IRON_FEATHER, ATTRIBUTE_MIGHT, 40);

        // Wallace
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_WALLACE, ATTRIBUTE_SKILL_ARMSMASTER, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_WALLACE, ATTRIBUTE_PERSONALITY, 40);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_CORSAIR, ATTRIBUTE_LUCK, 40);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_CORSAIR, ATTRIBUTE_SKILL_TRAP_DISARM, 5);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_CORSAIR, ATTRIBUTE_SKILL_STEALING, 5);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_MIGHT, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_INTELLIGENCE, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_PERSONALITY, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_ENDURANCE, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_ACCURACY, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_SPEED, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_GOVERNORS_ARMOR, ATTRIBUTE_LUCK, 10);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_YORUBA, ATTRIBUTE_ENDURANCE, 25);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_SPLITTER, ATTRIBUTE_RESIST_FIRE, 50);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_ULLYSES, ATTRIBUTE_ACCURACY, 50);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HANDS_OF_THE_MASTER, ATTRIBUTE_SKILL_DODGE, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HANDS_OF_THE_MASTER, ATTRIBUTE_SKILL_UNARMED, 10);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_SEVEN_LEAGUE_BOOTS, ATTRIBUTE_SPEED, 40);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_SEVEN_LEAGUE_BOOTS, ATTRIBUTE_SKILL_WATER, 0, SKILL_WATER);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_RULERS_RING, ATTRIBUTE_SKILL_MIND, 0, SKILL_MIND);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_RULERS_RING, ATTRIBUTE_SKILL_DARK, 0, SKILL_DARK);

        AddToMap(artifactBonusMap, ITEM_RELIC_MASH, ATTRIBUTE_MIGHT, 150);
        AddToMap(artifactBonusMap, ITEM_RELIC_MASH, ATTRIBUTE_INTELLIGENCE, -40);
        AddToMap(artifactBonusMap, ITEM_RELIC_MASH, ATTRIBUTE_PERSONALITY, -40);
        AddToMap(artifactBonusMap, ITEM_RELIC_MASH, ATTRIBUTE_SPEED, -40);

        AddToMap(artifactBonusMap, ITEM_RELIC_ETHRICS_STAFF, ATTRIBUTE_SKILL_DARK, 0, SKILL_DARK);
        AddToMap(artifactBonusMap, ITEM_RELIC_ETHRICS_STAFF, ATTRIBUTE_SKILL_MEDITATION, 15);

        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_SKILL_TRAP_DISARM, 5);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_SKILL_STEALING, 5);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_LUCK, 50);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_FIRE, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_WATER, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_AIR, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_EARTH, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_MIND, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_HARECKS_LEATHER, ATTRIBUTE_RESIST_BODY, -10);

        AddToMap(artifactBonusMap, ITEM_RELIC_OLD_NICK, ATTRIBUTE_SKILL_TRAP_DISARM, 5);

        AddToMap(artifactBonusMap, ITEM_RELIC_AMUCK, ATTRIBUTE_MIGHT, 100);
        AddToMap(artifactBonusMap, ITEM_RELIC_AMUCK, ATTRIBUTE_ENDURANCE, 100);
        AddToMap(artifactBonusMap, ITEM_RELIC_AMUCK, ATTRIBUTE_AC_BONUS, -15);

        AddToMap(artifactBonusMap, ITEM_RELIC_GLORY_SHIELD, ATTRIBUTE_SKILL_SPIRIT, 0, SKILL_SPIRIT);
        AddToMap(artifactBonusMap, ITEM_RELIC_GLORY_SHIELD, ATTRIBUTE_SKILL_SHIELD, 5);
        AddToMap(artifactBonusMap, ITEM_RELIC_GLORY_SHIELD, ATTRIBUTE_RESIST_MIND, -10);
        AddToMap(artifactBonusMap, ITEM_RELIC_GLORY_SHIELD, ATTRIBUTE_RESIST_BODY, -10);

        AddToMap(artifactBonusMap, ITEM_RELIC_KELEBRIM, ATTRIBUTE_ENDURANCE, 50);
        AddToMap(artifactBonusMap, ITEM_RELIC_KELEBRIM, ATTRIBUTE_RESIST_EARTH, -30);

        AddToMap(artifactBonusMap, ITEM_RELIC_TALEDONS_HELM, ATTRIBUTE_SKILL_LIGHT, 0, SKILL_LIGHT);
        AddToMap(artifactBonusMap, ITEM_RELIC_TALEDONS_HELM, ATTRIBUTE_PERSONALITY, 15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TALEDONS_HELM, ATTRIBUTE_MIGHT, 15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TALEDONS_HELM, ATTRIBUTE_LUCK, -40);

        AddToMap(artifactBonusMap, ITEM_RELIC_SCHOLARS_CAP, ATTRIBUTE_SKILL_LEARNING, +15);
        AddToMap(artifactBonusMap, ITEM_RELIC_SCHOLARS_CAP, ATTRIBUTE_ENDURANCE, -50);

        AddToMap(artifactBonusMap, ITEM_RELIC_PHYNAXIAN_CROWN, ATTRIBUTE_SKILL_FIRE, 0, SKILL_FIRE);
        AddToMap(artifactBonusMap, ITEM_RELIC_PHYNAXIAN_CROWN, ATTRIBUTE_RESIST_WATER, +50);
        AddToMap(artifactBonusMap, ITEM_RELIC_PHYNAXIAN_CROWN, ATTRIBUTE_PERSONALITY, 30);
        AddToMap(artifactBonusMap, ITEM_RELIC_PHYNAXIAN_CROWN, ATTRIBUTE_AC_BONUS, -20);

        AddToMap(artifactBonusMap, ITEM_RELIC_TITANS_BELT, ATTRIBUTE_MIGHT, 75);
        AddToMap(artifactBonusMap, ITEM_RELIC_TITANS_BELT, ATTRIBUTE_SPEED, -40);

        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_SPEED, 50);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_LUCK, 50);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_FIRE, -15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_WATER, -15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_AIR, -15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_EARTH, -15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_MIND, -15);
        AddToMap(artifactBonusMap, ITEM_RELIC_TWILIGHT, ATTRIBUTE_RESIST_BODY, -15);

        AddToMap(artifactBonusMap, ITEM_RELIC_ANIA_SELVING, ATTRIBUTE_ACCURACY, 150);
        AddToMap(artifactBonusMap, ITEM_RELIC_ANIA_SELVING, ATTRIBUTE_SKILL_BOW, 5);
        AddToMap(artifactBonusMap, ITEM_RELIC_ANIA_SELVING, ATTRIBUTE_AC_BONUS, -25);

        AddToMap(artifactBonusMap, ITEM_RELIC_JUSTICE, ATTRIBUTE_SKILL_MIND, 0, SKILL_MIND);
        AddToMap(artifactBonusMap, ITEM_RELIC_JUSTICE, ATTRIBUTE_SKILL_BODY, 0, SKILL_BODY);
        AddToMap(artifactBonusMap, ITEM_RELIC_JUSTICE, ATTRIBUTE_SPEED, -40);

        AddToMap(artifactBonusMap, ITEM_RELIC_MEKORIGS_HAMMER, ATTRIBUTE_SKILL_SPIRIT, 0, SKILL_SPIRIT);
        AddToMap(artifactBonusMap, ITEM_RELIC_MEKORIGS_HAMMER, ATTRIBUTE_MIGHT, 75);
        AddToMap(artifactBonusMap, ITEM_RELIC_MEKORIGS_HAMMER, ATTRIBUTE_RESIST_AIR, -50);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HERMES_SANDALS, ATTRIBUTE_SPEED, 100);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HERMES_SANDALS, ATTRIBUTE_ACCURACY, 50);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HERMES_SANDALS, ATTRIBUTE_RESIST_AIR, 50);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP, ATTRIBUTE_PERSONALITY, -20);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP, ATTRIBUTE_INTELLIGENCE, -20);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_MINDS_EYE, ATTRIBUTE_PERSONALITY, 15);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_MINDS_EYE, ATTRIBUTE_INTELLIGENCE, 15);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_ELVEN_CHAINMAIL, ATTRIBUTE_SPEED, 15);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_ELVEN_CHAINMAIL, ATTRIBUTE_ACCURACY, 15);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_FORGE_GAUNTLETS, ATTRIBUTE_MIGHT, 15);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_FORGE_GAUNTLETS, ATTRIBUTE_ENDURANCE, 15);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_FORGE_GAUNTLETS, ATTRIBUTE_RESIST_FIRE, 30);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HEROS_BELT, ATTRIBUTE_MIGHT, 15);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_HEROS_BELT, ATTRIBUTE_SKILL_ARMSMASTER, 5);

        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_FIRE, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_AIR, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_WATER, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_EARTH, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_MIND, 10);
        AddToMap(artifactBonusMap, ITEM_ARTIFACT_LADYS_ESCORT, ATTRIBUTE_RESIST_BODY, 10);
    }

    public void ResetEnchantAnimation() {
        flags = flags.without(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK);
    }

    public boolean ItemEnchanted() {
        return flags.hasAny(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK);
    }

    public boolean AuraEffectRed() {
        return flags.and(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK).equals(Flags.of(ItemFlag.ITEM_AURA_EFFECT_RED));
    }

    public boolean AuraEffectBlue() {
        return flags.and(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK).equals(Flags.of(ItemFlag.ITEM_AURA_EFFECT_BLUE));
    }

    public boolean AuraEffectGreen() {
        return flags.and(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK).equals(Flags.of(ItemFlag.ITEM_AURA_EFFECT_GREEN));
    }

    public boolean AuraEffectPurple() {
        return flags.and(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK).equals(Flags.of(ItemFlag.ITEM_AURA_EFFECT_PURPLE));
    }

    public boolean IsBroken() {
        return flags.has(ItemFlag.ITEM_BROKEN);
    }

    public void SetBroken() {
        flags = flags.with(ItemFlag.ITEM_BROKEN);
    }

    public void SetRepaired() {
        flags = flags.without(ItemFlag.ITEM_BROKEN);
    }

    public boolean IsIdentified() {
        return flags.has(ItemFlag.ITEM_IDENTIFIED);
    }

    public void SetIdentified() {
        flags = flags.with(ItemFlag.ITEM_IDENTIFIED);
    }

    public boolean IsStolen() {
        return flags.has(ItemFlag.ITEM_STOLEN);
    }

    public void SetStolen() {
        flags = flags.with(ItemFlag.ITEM_STOLEN);
    }

    //----- (004505CC) --------------------------------------------------------
    public boolean GenerateArtifact() {
        List<ItemId> artifacts_list = new ArrayList<>();
        for (ItemId i : ItemEnumFunctions.allSpawnableArtifacts())
            if (!pParty.isArtifactGenerated.get(i))
                artifacts_list.add(i);

        Reset();
        if (!artifacts_list.isEmpty()) {
            itemId = artifacts_list.get(EngineRandom.grng.random(artifacts_list.size()));
            return true;
        } else {
            return false;
        }
    }

    public void generateGold(ItemTreasureLevel treasureLevel) {
        assert ItemEnumFunctions.isRandomTreasureLevel(treasureLevel);

        Reset();
        SetIdentified();

        switch (treasureLevel) {
            case ITEM_TREASURE_LEVEL_1 -> {
                goldAmount = EngineRandom.grng.random(51) + 50;
                itemId = ITEM_GOLD_SMALL;
            }
            case ITEM_TREASURE_LEVEL_2 -> {
                goldAmount = EngineRandom.grng.random(101) + 100;
                itemId = ITEM_GOLD_SMALL;
            }
            case ITEM_TREASURE_LEVEL_3 -> {
                goldAmount = EngineRandom.grng.random(301) + 200;
                itemId = ITEM_GOLD_MEDIUM;
            }
            case ITEM_TREASURE_LEVEL_4 -> {
                goldAmount = EngineRandom.grng.random(501) + 500;
                itemId = ITEM_GOLD_MEDIUM;
            }
            case ITEM_TREASURE_LEVEL_5 -> {
                goldAmount = EngineRandom.grng.random(1001) + 1000;
                itemId = ITEM_GOLD_LARGE;
            }
            case ITEM_TREASURE_LEVEL_6 -> {
                goldAmount = EngineRandom.grng.random(3001) + 2000;
                itemId = ITEM_GOLD_LARGE;
            }
            default -> {
                assert false;
            }
        }
    }

    //----- (00456442) --------------------------------------------------------
    public int GetValue() {
        int uBaseValue = pItemTable.items.get(itemId).baseValue;
        if (flags.has(ItemFlag.ITEM_TEMP_BONUS) || rarity() != ItemRarity.RARITY_COMMON)
            return uBaseValue;
        if (potionPower != 0 || standardEnchantment != null) // TODO(captainurist): can drop potionPower?
            return uBaseValue + 100 * standardEnchantmentStrength;

        if (specialEnchantment != ITEM_ENCHANTMENT_NULL) {
            SpecialEnchantmentData data = pItemTable.specialEnchantments.get(specialEnchantment);
            return uBaseValue * data.valueMul + data.valueAdd;
        }
        return uBaseValue;
    }

    //----- (00456499) --------------------------------------------------------
    public String GetDisplayName() {
        if (IsIdentified()) {
            return GetIdentifiedName();
        } else {
            return pItemTable.items.get(itemId).unidentifiedName;
        }
    }

    //----- (004564B3) --------------------------------------------------------
    public String GetIdentifiedName() {
        ItemType equip_type = type();
        if (equip_type == ITEM_TYPE_REAGENT || equip_type == ITEM_TYPE_POTION || equip_type == ITEM_TYPE_GOLD)
            return pItemTable.items.get(itemId).name;

        if (itemId == ITEM_QUEST_LICH_JAR_FULL) { // Lich Jar
            if (lichJarCharacterIndex >= 0 && lichJarCharacterIndex < pParty.pCharacters.length) {
                String player_name = pParty.pCharacters[lichJarCharacterIndex].name;
                if (player_name.endsWith("s")) {
                    return localization.format(LstrId.LSTR_S_JAR, player_name);
                } else {
                    return localization.format(LstrId.LSTR_SS_JAR, player_name);
                }
            }
        }

        if (rarity() == ItemRarity.RARITY_COMMON) {
            if (standardEnchantment != null) {
                return pItemTable.items.get(itemId).name + " "
                        + pItemTable.standardEnchantments.get(standardEnchantment).itemSuffix;
            } else if (specialEnchantment == ITEM_ENCHANTMENT_NULL) {
                return pItemTable.items.get(itemId).name;
            }

            return switch (specialEnchantment) {
                // Enchantment and name positions inverted!
                case ITEM_ENCHANTMENT_VAMPIRIC, ITEM_ENCHANTMENT_DEMON_SLAYING, ITEM_ENCHANTMENT_DRAGON_SLAYING,
                        ITEM_ENCHANTMENT_ROGUES, ITEM_ENCHANTMENT_WARRIORS, ITEM_ENCHANTMENT_WIZARDS,
                        ITEM_ENCHANTMENT_ANTIQUE, ITEM_ENCHANTMENT_MONKS, ITEM_ENCHANTMENT_THIEVES,
                        ITEM_ENCHANTMENT_SWIFT, ITEM_ENCHANTMENT_ELF_SLAYING, ITEM_ENCHANTMENT_UNDEAD_SLAYING,
                        ITEM_ENCHANTMENT_ASSASINS, ITEM_ENCHANTMENT_BARBARIANS ->
                        pItemTable.specialEnchantments.get(specialEnchantment).itemSuffixOrPrefix + " "
                                + pItemTable.items.get(itemId).name;
                default -> pItemTable.items.get(itemId).name + " "
                        + pItemTable.specialEnchantments.get(specialEnchantment).itemSuffixOrPrefix;
            };
        }

        return pItemTable.items.get(itemId).name;
    }

    //----- (00458260) --------------------------------------------------------
    public void UpdateTempBonus(Time time) {
        if (flags.has(ItemFlag.ITEM_TEMP_BONUS)) {
            if (time.compareTo(enchantmentExpirationTime) > 0) {
                standardEnchantment = null;
                specialEnchantment = ITEM_ENCHANTMENT_NULL;
                flags = flags.without(ItemFlag.ITEM_TEMP_BONUS);
            }
        }
    }

    //----- (00402F07) --------------------------------------------------------
    public void Reset() {
        assign(new Item());
    }

    //----- (00439DF3) --------------------------------------------------------
    public AdditionalDamage _439DF3_get_additional_damage() {
        if (itemId == ITEM_NULL)
            return new AdditionalDamage(0, DAMAGE_FIRE, false);

        UpdateTempBonus(pParty.GetPlayingTime());
        if (itemId == ITEM_ARTIFACT_IRON_FEATHER)
            return new AdditionalDamage(EngineRandom.grng.random(10) + 6, DAMAGE_AIR, false);
        if (itemId == ITEM_ARTIFACT_GHOULSBANE)
            return new AdditionalDamage(EngineRandom.grng.random(16) + 3, DAMAGE_FIRE, false);
        if (itemId == ITEM_ARTIFACT_ULLYSES)
            return new AdditionalDamage(EngineRandom.grng.random(4) + 9, DAMAGE_WATER, false);
        if (itemId == ITEM_RELIC_OLD_NICK)
            return new AdditionalDamage(8, DAMAGE_BODY, false);

        return switch (specialEnchantment) {
            case ITEM_ENCHANTMENT_OF_COLD -> new AdditionalDamage(EngineRandom.grng.random(2) + 3, DAMAGE_WATER, false);
            case ITEM_ENCHANTMENT_OF_FROST -> new AdditionalDamage(EngineRandom.grng.random(3) + 6, DAMAGE_WATER, false);
            case ITEM_ENCHANTMENT_OF_ICE -> new AdditionalDamage(EngineRandom.grng.random(4) + 9, DAMAGE_WATER, false);
            case ITEM_ENCHANTMENT_OF_SPARKS -> new AdditionalDamage(EngineRandom.grng.random(4) + 2, DAMAGE_AIR, false);
            case ITEM_ENCHANTMENT_OF_LIGHTNING ->
                    new AdditionalDamage(EngineRandom.grng.random(7) + 4, DAMAGE_AIR, false);
            case ITEM_ENCHANTMENT_OF_THUNDERBOLTS ->
                    new AdditionalDamage(EngineRandom.grng.random(10) + 6, DAMAGE_AIR, false);
            case ITEM_ENCHANTMENT_OF_FIRE ->
                    new AdditionalDamage(EngineRandom.grng.randomDice(1, 6), DAMAGE_FIRE, false);
            case ITEM_ENCHANTMENT_OF_FLAME ->
                    new AdditionalDamage(EngineRandom.grng.randomDice(2, 6), DAMAGE_FIRE, false);
            case ITEM_ENCHANTMENT_OF_INFERNOS ->
                    new AdditionalDamage(EngineRandom.grng.randomDice(3, 6), DAMAGE_FIRE, false);
            case ITEM_ENCHANTMENT_OF_POISON -> new AdditionalDamage(5, DAMAGE_BODY, false);
            case ITEM_ENCHANTMENT_OF_VENOM -> new AdditionalDamage(8, DAMAGE_BODY, false);
            case ITEM_ENCHANTMENT_OF_ACID -> new AdditionalDamage(12, DAMAGE_BODY, false);
            case ITEM_ENCHANTMENT_VAMPIRIC, ITEM_ENCHANTMENT_OF_DARKNESS ->
                    new AdditionalDamage(0, DAMAGE_DARK, true);
            case ITEM_ENCHANTMENT_OF_DRAGON ->
                    new AdditionalDamage(EngineRandom.grng.random(11) + 10, DAMAGE_FIRE, false);
            default -> new AdditionalDamage(0, DAMAGE_FIRE, false);
        };
    }

    /**
     * Applies this item's special enchantment to an attribute of its owner.
     *
     * @param owner                     Character wearing the item.
     * @param attrToGet                 Attribute being calculated.
     * @param additiveBonus             In-out bonus total, one element.
     * @param halfSkillBonus            In-out bonus of half a skill level, one element.
     */
    public void GetItemBonusSpecialEnchantment(OeCharacter owner, Attribute attrToGet, int[] additiveBonus,
                                               int[] halfSkillBonus) {
        Map<Attribute, CEnchantment> pos = specialBonusMap.get(specialEnchantment);
        if (pos == null)
            return;

        CEnchantment currBonus = pos.get(attrToGet);
        if (currBonus == null)
            return;

        if (currBonus.skillType() != SKILL_INVALID) {
            if (currBonus.statBonus() == 0) {
                halfSkillBonus[0] = owner.pActiveSkills.get(currBonus.skillType()).level() / 2;
            } else if (additiveBonus[0] < currBonus.statBonus()) {
                additiveBonus[0] = currBonus.statBonus();
            }
        } else {
            additiveBonus[0] += currBonus.statBonus();
        }
    }

    /**
     * Applies this artifact's or relic's bonus to an attribute of its owner.
     *
     * @param owner                     Character wearing the item.
     * @param attrToGet                 Attribute being calculated.
     * @param bonusSum                  In-out bonus total, one element.
     */
    public void GetItemBonusArtifact(OeCharacter owner, Attribute attrToGet, int[] bonusSum) {
        Map<Attribute, CEnchantment> pos = artifactBonusMap.get(itemId);
        if (pos == null)
            return;

        CEnchantment currBonus = pos.get(attrToGet);
        if (currBonus == null)
            return;

        if (currBonus.skillType() != SKILL_INVALID) {
            bonusSum[0] = owner.pActiveSkills.get(currBonus.skillType()).level() / 2;
        } else {
            bonusSum[0] += currBonus.statBonus();
        }
    }

    /**
     * @return                          Character skill needed to wear this item. Will return {@code SKILL_MISC}
     *                                  for items that are not worn or don't have an associated skill (scrolls, gems,
     *                                  boots, potions, reagents, etc).
     */
    public Skill skill() {
        Skill result = pItemTable.items.get(itemId).skill;
        if (result == SKILL_CLUB && engine.config.gameplay.TreatClubAsMace.value())
            result = SKILL_MACE; // Club skill isn't used, but some items have it.
        return result;
    }

    public String GetIconName() {
        return pItemTable.items.get(itemId).iconName;
    }

    public int GetDamageDice() {
        return pItemTable.items.get(itemId).damageDice;
    }

    public int GetDamageRoll() {
        return pItemTable.items.get(itemId).damageRoll;
    }

    public int GetDamageMod() {
        return pItemTable.items.get(itemId).damageMod;
    }

    public int GetReagentPower() {
        return pItemTable.items.get(itemId).reagentPower;
    }

    //----- (004BDAAF) --------------------------------------------------------
    public boolean canSellRepairIdentifyAt(HouseId houseId) {
        if (IsStolen())
            return false;

        if (ItemEnumFunctions.isQuestItem(itemId))
            return false; // Can't sell quest items.

        if (ItemEnumFunctions.isArtifact(itemId) && !ItemEnumFunctions.isSpawnableArtifact(itemId))
            return false; // Can't sell quest artifacts, e.g. Hermes Sandals.

        if (ItemEnumFunctions.isMessageScroll(itemId) && !ItemEnumFunctions.isRecipe(itemId))
            return false; // Can't sell message scrolls. Recipes are sellable at alchemy shops.

        return switch (houseTable.get(houseId).uType) {
            case HOUSE_TYPE_WEAPON_SHOP -> isWeapon();
            case HOUSE_TYPE_ARMOR_SHOP -> isArmor();
            case HOUSE_TYPE_MAGIC_SHOP -> (skill() == SKILL_MISC && !ItemEnumFunctions.isRecipe(itemId)) || isBook();
            case HOUSE_TYPE_ALCHEMY_SHOP ->
                    isReagent() || isPotion() || (isMessageScroll() && ItemEnumFunctions.isRecipe(itemId));
            default -> false;
        };
    }

    public boolean isGold() {
        return type() == ITEM_TYPE_GOLD;
    }

    public boolean isShield() {
        return type() == ITEM_TYPE_SHIELD;
    }

    public boolean isWand() {
        return type() == ITEM_TYPE_WAND;
    }

    public boolean isPotion() {
        return type() == ITEM_TYPE_POTION;
    }

    public boolean isBook() {
        return type() == ITEM_TYPE_BOOK;
    }

    public boolean isReagent() {
        return type() == ITEM_TYPE_REAGENT;
    }

    public boolean isSpellScroll() {
        return type() == ITEM_TYPE_SPELL_SCROLL;
    }

    public boolean isMessageScroll() {
        return type() == ITEM_TYPE_MESSAGE_SCROLL;
    }

    public boolean isMeleeWeapon() {
        return type() == ITEM_TYPE_SINGLE_HANDED || type() == ITEM_TYPE_TWO_HANDED;
    }

    public boolean isWeapon() {
        return ItemEnumFunctions.isWeapon(type());
    }

    public boolean isArmor() {
        return ItemEnumFunctions.isArmor(type());
    }

    public boolean isPassiveEquipment() {
        return ItemEnumFunctions.isPassiveEquipment(type());
    }

    public ItemType type() {
        return itemId == ITEM_NULL ? ITEM_TYPE_INVALID : pItemTable.items.get(itemId).type;
    }

    public ItemRarity rarity() {
        return itemId == ITEM_NULL ? ItemRarity.RARITY_COMMON : pItemTable.items.get(itemId).rarity;
    }

    /**
     * @return                          This item's size in inventory slots.
     */
    public Sizei inventorySize() {
        return itemId == ITEM_NULL ? new Sizei() : pItemTable.itemSizes.get(itemId);
    }

    /**
     * Does post-processing for items, filling in special enchantments for items that should have them, and potion power
     * and wand charges if those are not set.
     *
     * @param source                    Where the item is coming from. MM7 used different item generation code for items
     *                                  in chests / lying on the floor / carried by monsters.
     */
    public void postGenerate(ItemSource source) {
        if (itemId == ITEM_NULL)
            return;

        if (rarity() == ItemRarity.RARITY_SPECIAL) {
            ItemData data = pItemTable.items.get(itemId);
            standardEnchantment = data.standardEnchantment;
            specialEnchantment = data.specialEnchantment;
            standardEnchantmentStrength = data.standardEnchantmentStrength;
        }

        if (type() == ITEM_TYPE_POTION && itemId != ITEM_POTION_BOTTLE && potionPower == 0) {
            if (source == ItemSource.ITEM_SOURCE_MAP || source == ItemSource.ITEM_SOURCE_CHEST
                    || source == ItemSource.ITEM_SOURCE_SCRIPT) {
                potionPower = EngineRandom.grng.random(15) + 5;
            } else if (source == ItemSource.ITEM_SOURCE_MONSTER) {
                potionPower = 2 * EngineRandom.grng.random(4) + 2; // TODO(captainurist): change to 2d4+2.
            }

            assert potionPower > 0;
        }

        if (type() == ITEM_TYPE_WAND && maxCharges == 0) {
            if (source == ItemSource.ITEM_SOURCE_MONSTER || source == ItemSource.ITEM_SOURCE_SCRIPT
                    || source == ItemSource.ITEM_SOURCE_MAP) {
                numCharges = maxCharges = EngineRandom.grng.random(6) + GetDamageMod() + 1;
            } else if (source == ItemSource.ITEM_SOURCE_CHEST) {
                numCharges = maxCharges = EngineRandom.grng.random(21) + 10;
            }

            assert maxCharges > 0;
        }
    }

    /**
     * @return                          Whether the item will work if equipped. Must not be broken, and must have
     *                                  charges if it's a wand.
     */
    public boolean isFunctional() {
        return !IsBroken() && (!isWand() || numCharges > 0);
    }

    //----- (0043C91D) --------------------------------------------------------
    public static String GetItemTextureFilename(ItemId item_id, int index, int shoulder) {
        // For some reason artifact textures are stored using different ids,
        // and textures under original ids simply don't exist.
        int texture_id = itemTextureIdByItemId.getOrDefault(item_id, item_id).value();

        return switch (pItemTable.items.get(item_id).type) {
            case ITEM_TYPE_ARMOUR -> {
                if (shoulder == 0) {
                    yield Format.format("item{:03}v{}", texture_id, index);
                } else if (shoulder == 1) {
                    yield Format.format("item{:03}v{}a1", texture_id, index);
                } else { // shoulder == 2
                    yield Format.format("item{:03}v{}a2", texture_id, index);
                }
            }
            case ITEM_TYPE_CLOAK -> {
                if (shoulder == 0) {
                    yield Format.format("item{:03}v{}", texture_id, index);
                } else { // shoulder == 1
                    yield Format.format("item{:03}v{}a1", texture_id, index);
                }
            }
            default -> Format.format("item{:03}v{}", texture_id, index);
        };
    }

    public static Segment<ItemTreasureLevel> RemapTreasureLevel(ItemTreasureLevel itemTreasureLevel,
                                                                MapTreasureLevel mapTreasureLevel) {
        // Mapping [item_level][map_level] -> [actual_level_min, actual_level_max].
        // Rows are item treasure levels, columns are map treasure levels.
        // Original offset was 0x004E8168.
        int[][][] mapping = {
                {{1, 1}, {1, 1}, {1, 1}, {1, 1}, {1, 1}, {1, 1}, {1, 1}},
                {{1, 1}, {1, 2}, {2, 2}, {2, 2}, {2, 2}, {2, 2}, {2, 2}},
                {{1, 2}, {2, 2}, {2, 3}, {3, 3}, {3, 3}, {3, 3}, {3, 3}},
                {{2, 2}, {2, 2}, {3, 3}, {3, 4}, {4, 4}, {4, 4}, {4, 4}},
                {{2, 2}, {2, 2}, {3, 4}, {4, 4}, {4, 5}, {5, 5}, {5, 5}},
                {{2, 2}, {2, 2}, {4, 4}, {4, 5}, {5, 5}, {5, 6}, {6, 6}},
                {{2, 2}, {2, 2}, {7, 7}, {7, 7}, {7, 7}, {7, 7}, {7, 7}}
        };

        assert itemTreasureLevel.value() >= ItemTreasureLevel.ITEM_TREASURE_LEVEL_1.value()
                && itemTreasureLevel.value() <= ItemTreasureLevel.ITEM_TREASURE_LEVEL_7.value();

        int itemIdx = itemTreasureLevel.value() - ItemTreasureLevel.ITEM_TREASURE_LEVEL_1.value();
        int mapIdx = mapTreasureLevel.value() - MapTreasureLevel.MAP_TREASURE_LEVEL_1.value();
        int[] result = mapping[itemIdx][mapIdx];
        return Segment.of(ItemTreasureLevel.of(result[0]), ItemTreasureLevel.of(result[1]));
    }

    private static <K> void AddToMap(Map<K, Map<Attribute, CEnchantment>> map, K key, Attribute subkey,
                                     int bonusValue) {
        AddToMap(map, key, subkey, bonusValue, SKILL_INVALID);
    }

    private static <K> void AddToMap(Map<K, Map<Attribute, CEnchantment>> map, K key, Attribute subkey,
                                     int bonusValue, Skill skill) {
        CEnchantment old = map.computeIfAbsent(key, k -> new TreeMap<>())
                .put(subkey, new CEnchantment(bonusValue, skill));
        assert old == null;
    }
}
