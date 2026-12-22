package org.jenroth.engine.data;

import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_AIR_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_BODY_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_DARK_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_EARTH_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_ELEMENTAL_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_FIRE_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_LIGHT_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_MIND_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_SELF_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_SPIRIT_GUILD;
import static org.jenroth.engine.data.AwardId.AWARD_MEMBERSHIP_WATER_GUILD;
import static org.jenroth.engine.data.GuildId.GUILD_OF_AIR;
import static org.jenroth.engine.data.GuildId.GUILD_OF_BODY;
import static org.jenroth.engine.data.GuildId.GUILD_OF_DARK;
import static org.jenroth.engine.data.GuildId.GUILD_OF_EARTH;
import static org.jenroth.engine.data.GuildId.GUILD_OF_ELEMENTS;
import static org.jenroth.engine.data.GuildId.GUILD_OF_FIRE;
import static org.jenroth.engine.data.GuildId.GUILD_OF_LIGHT;
import static org.jenroth.engine.data.GuildId.GUILD_OF_MIND;
import static org.jenroth.engine.data.GuildId.GUILD_OF_SELF;
import static org.jenroth.engine.data.GuildId.GUILD_OF_SPIRIT;
import static org.jenroth.engine.data.GuildId.GUILD_OF_WATER;
import static org.jenroth.engine.data.HouseId.HOUSE_AIR_GUILD_CELESTE;
import static org.jenroth.engine.data.HouseId.HOUSE_AIR_GUILD_EMERALD_ISLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_AIR_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_AIR_GUILD_TULAREAN_FOREST;
import static org.jenroth.engine.data.HouseId.HOUSE_BODY_GUILD_AVLEE;
import static org.jenroth.engine.data.HouseId.HOUSE_BODY_GUILD_EMERALD_ISLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_BODY_GUILD_ERATHIA;
import static org.jenroth.engine.data.HouseId.HOUSE_BODY_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_DARK_GUILD_DEYJA;
import static org.jenroth.engine.data.HouseId.HOUSE_DARK_GUILD_PIT;
import static org.jenroth.engine.data.HouseId.HOUSE_EARTH_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_EARTH_GUILD_PIT;
import static org.jenroth.engine.data.HouseId.HOUSE_EARTH_GUILD_STONE_CITY;
import static org.jenroth.engine.data.HouseId.HOUSE_EARTH_GUILD_TULAREAN_FOREST;
import static org.jenroth.engine.data.HouseId.HOUSE_FIRE_GUILD_EMERALD_ISLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_FIRE_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_FIRE_GUILD_MOUNT_NIGHON;
import static org.jenroth.engine.data.HouseId.HOUSE_FIRE_GUILD_TULAREAN_FOREST;
import static org.jenroth.engine.data.HouseId.HOUSE_LIGHT_GUILD_BRACADA_DESERT;
import static org.jenroth.engine.data.HouseId.HOUSE_LIGHT_GUILD_CELESTE;
import static org.jenroth.engine.data.HouseId.HOUSE_MIND_GUILD_AVLEE;
import static org.jenroth.engine.data.HouseId.HOUSE_MIND_GUILD_ERATHIA;
import static org.jenroth.engine.data.HouseId.HOUSE_MIND_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_MIND_GUILD_TATALIA;
import static org.jenroth.engine.data.HouseId.HOUSE_SPIRIT_GUILD_DEYJA;
import static org.jenroth.engine.data.HouseId.HOUSE_SPIRIT_GUILD_EMERALD_ISLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_SPIRIT_GUILD_ERATHIA;
import static org.jenroth.engine.data.HouseId.HOUSE_SPIRIT_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_WATER_GUILD_BRACADA_DESERT;
import static org.jenroth.engine.data.HouseId.HOUSE_WATER_GUILD_EVENMORN_ISLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_WATER_GUILD_HARMONDALE;
import static org.jenroth.engine.data.HouseId.HOUSE_WATER_GUILD_TULAREAN_FOREST;

import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class HouseEnumFunctions {
    private static final IndexedArray<HouseId, AwardId> membershipAwardByGuildHouse =
            IndexedArray.<HouseId, AwardId>builder(
                            Segment.of(HouseId.HOUSE_FIRST_MAGIC_GUILD, HouseId.HOUSE_LAST_MAGIC_GUILD, HouseId::of))
                    .put(HOUSE_FIRE_GUILD_EMERALD_ISLAND, AWARD_MEMBERSHIP_FIRE_GUILD)
                    .put(HOUSE_FIRE_GUILD_HARMONDALE, AWARD_MEMBERSHIP_FIRE_GUILD)
                    .put(HOUSE_FIRE_GUILD_TULAREAN_FOREST, AWARD_MEMBERSHIP_FIRE_GUILD)
                    .put(HOUSE_FIRE_GUILD_MOUNT_NIGHON, AWARD_MEMBERSHIP_FIRE_GUILD)
                    .put(HOUSE_AIR_GUILD_EMERALD_ISLAND, AWARD_MEMBERSHIP_AIR_GUILD)
                    .put(HOUSE_AIR_GUILD_HARMONDALE, AWARD_MEMBERSHIP_AIR_GUILD)
                    .put(HOUSE_AIR_GUILD_TULAREAN_FOREST, AWARD_MEMBERSHIP_AIR_GUILD)
                    .put(HOUSE_AIR_GUILD_CELESTE, AWARD_MEMBERSHIP_AIR_GUILD)
                    .put(HOUSE_WATER_GUILD_HARMONDALE, AWARD_MEMBERSHIP_WATER_GUILD)
                    .put(HOUSE_WATER_GUILD_TULAREAN_FOREST, AWARD_MEMBERSHIP_WATER_GUILD)
                    .put(HOUSE_WATER_GUILD_BRACADA_DESERT, AWARD_MEMBERSHIP_WATER_GUILD)
                    .put(HOUSE_WATER_GUILD_EVENMORN_ISLAND, AWARD_MEMBERSHIP_WATER_GUILD)
                    .put(HOUSE_EARTH_GUILD_HARMONDALE, AWARD_MEMBERSHIP_EARTH_GUILD)
                    .put(HOUSE_EARTH_GUILD_TULAREAN_FOREST, AWARD_MEMBERSHIP_EARTH_GUILD)
                    .put(HOUSE_EARTH_GUILD_STONE_CITY, AWARD_MEMBERSHIP_EARTH_GUILD)
                    .put(HOUSE_EARTH_GUILD_PIT, AWARD_MEMBERSHIP_EARTH_GUILD)
                    .put(HOUSE_SPIRIT_GUILD_EMERALD_ISLAND, AWARD_MEMBERSHIP_SPIRIT_GUILD)
                    .put(HOUSE_SPIRIT_GUILD_HARMONDALE, AWARD_MEMBERSHIP_SPIRIT_GUILD)
                    .put(HOUSE_SPIRIT_GUILD_DEYJA, AWARD_MEMBERSHIP_SPIRIT_GUILD)
                    .put(HOUSE_SPIRIT_GUILD_ERATHIA, AWARD_MEMBERSHIP_SPIRIT_GUILD)
                    .put(HOUSE_MIND_GUILD_HARMONDALE, AWARD_MEMBERSHIP_MIND_GUILD)
                    .put(HOUSE_MIND_GUILD_ERATHIA, AWARD_MEMBERSHIP_MIND_GUILD)
                    .put(HOUSE_MIND_GUILD_TATALIA, AWARD_MEMBERSHIP_MIND_GUILD)
                    .put(HOUSE_MIND_GUILD_AVLEE, AWARD_MEMBERSHIP_MIND_GUILD)
                    .put(HOUSE_BODY_GUILD_EMERALD_ISLAND, AWARD_MEMBERSHIP_BODY_GUILD)
                    .put(HOUSE_BODY_GUILD_HARMONDALE, AWARD_MEMBERSHIP_BODY_GUILD)
                    .put(HOUSE_BODY_GUILD_ERATHIA, AWARD_MEMBERSHIP_BODY_GUILD)
                    .put(HOUSE_BODY_GUILD_AVLEE, AWARD_MEMBERSHIP_BODY_GUILD)
                    .put(HOUSE_LIGHT_GUILD_BRACADA_DESERT, AWARD_MEMBERSHIP_LIGHT_GUILD)
                    .put(HOUSE_LIGHT_GUILD_CELESTE, AWARD_MEMBERSHIP_LIGHT_GUILD)
                    .put(HOUSE_DARK_GUILD_DEYJA, AWARD_MEMBERSHIP_DARK_GUILD)
                    .put(HOUSE_DARK_GUILD_PIT, AWARD_MEMBERSHIP_DARK_GUILD)
                    .build();

    private static final IndexedArray<GuildId, AwardId> membershipAwardByGuildId =
            IndexedArray.<GuildId, AwardId>builder(Segment.of(GuildId.GUILD_FIRST, GuildId.GUILD_LAST))
                    .put(GUILD_OF_ELEMENTS, AWARD_MEMBERSHIP_ELEMENTAL_GUILD)
                    .put(GUILD_OF_SELF, AWARD_MEMBERSHIP_SELF_GUILD)
                    .put(GUILD_OF_AIR, AWARD_MEMBERSHIP_AIR_GUILD)
                    .put(GUILD_OF_EARTH, AWARD_MEMBERSHIP_EARTH_GUILD)
                    .put(GUILD_OF_FIRE, AWARD_MEMBERSHIP_FIRE_GUILD)
                    .put(GUILD_OF_WATER, AWARD_MEMBERSHIP_WATER_GUILD)
                    .put(GUILD_OF_BODY, AWARD_MEMBERSHIP_BODY_GUILD)
                    .put(GUILD_OF_MIND, AWARD_MEMBERSHIP_MIND_GUILD)
                    .put(GUILD_OF_SPIRIT, AWARD_MEMBERSHIP_SPIRIT_GUILD)
                    .put(GUILD_OF_LIGHT, AWARD_MEMBERSHIP_LIGHT_GUILD)
                    .put(GUILD_OF_DARK, AWARD_MEMBERSHIP_DARK_GUILD)
                    .build();

    private HouseEnumFunctions() {
    }

    public static Segment<HouseId> allTownhallHouses() {
        return Segment.of(HouseId.HOUSE_FIRST_TOWN_HALL, HouseId.HOUSE_LAST_TOWN_HALL, HouseId::of);
    }

    public static Segment<HouseId> allHouses() {
        return Segment.of(HouseId.HOUSE_FIRST, HouseId.HOUSE_LAST, HouseId::of);
    }

    public static Segment<HouseId> allArcomageTaverns() {
        return Segment.of(HouseId.HOUSE_FIRST_ARCOMAGE_TAVERN, HouseId.HOUSE_LAST_ARCOMAGE_TAVERN, HouseId::of);
    }

    public static boolean isShop(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_SHOP, HouseId.HOUSE_LAST_SHOP);
    }

    public static boolean isWeaponShop(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_WEAPON_SHOP, HouseId.HOUSE_LAST_WEAPON_SHOP);
    }

    public static boolean isArmorShop(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_ARMOR_SHOP, HouseId.HOUSE_LAST_ARMOR_SHOP);
    }

    public static boolean isMagicShop(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_MAGIC_SHOP, HouseId.HOUSE_LAST_MAGIC_SHOP);
    }

    public static boolean isAlchemyShop(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_ALCHEMY_SHOP, HouseId.HOUSE_LAST_ALCHEMY_SHOP);
    }

    public static boolean isMagicGuild(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_MAGIC_GUILD, HouseId.HOUSE_LAST_MAGIC_GUILD);
    }

    public static boolean isStable(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_STABLE, HouseId.HOUSE_LAST_STABLE);
    }

    public static boolean isBoat(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_BOAT, HouseId.HOUSE_LAST_BOAT);
    }

    public static boolean isTavern(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_TAVERN, HouseId.HOUSE_LAST_TAVERN);
    }

    public static boolean isArcomageTavern(HouseId houseId) {
        return isBetween(houseId, HouseId.HOUSE_FIRST_ARCOMAGE_TAVERN, HouseId.HOUSE_LAST_ARCOMAGE_TAVERN);
    }

    public static int arcomageTopicForTavern(HouseId houseId) {
        assert isArcomageTavern(houseId);
        return houseId.value() - HouseId.HOUSE_FIRST_ARCOMAGE_TAVERN.value() + 355;
    }

    public static AwardId membershipAwardForGuild(HouseId houseId) {
        assert isMagicGuild(houseId);
        return membershipAwardByGuildHouse.get(houseId);
    }

    public static AwardId membershipAwardForGuild(GuildId guildId) {
        return membershipAwardByGuildId.get(guildId);
    }

    private static boolean isBetween(HouseId houseId, HouseId first, HouseId last) {
        return houseId.value() >= first.value() && houseId.value() <= last.value();
    }
}
