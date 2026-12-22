package org.jenroth.tools.codegen;

import static org.jenroth.engine.data.HouseType.*;
import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.library.serialization.EnumSerializer;

public final class CodeGenEnums {
    public static final EnumSerializer<HouseType> HOUSE_TYPE_SERIALIZER =
            EnumSerializer.builder(HouseType.class, CASE_INSENSITIVE)
                    .add(HOUSE_TYPE_WEAPON_SHOP, "WEAPON_SHOP")
                    .add(HOUSE_TYPE_ARMOR_SHOP, "ARMOR_SHOP")
                    .add(HOUSE_TYPE_MAGIC_SHOP, "MAGIC_SHOP")
                    .add(HOUSE_TYPE_ALCHEMY_SHOP, "ALCHEMY_SHOP")
                    .add(HOUSE_TYPE_FIRE_GUILD, "FIRE_GUILD")
                    .add(HOUSE_TYPE_AIR_GUILD, "AIR_GUILD")
                    .add(HOUSE_TYPE_WATER_GUILD, "WATER_GUILD")
                    .add(HOUSE_TYPE_EARTH_GUILD, "EARTH_GUILD")
                    .add(HOUSE_TYPE_SPIRIT_GUILD, "SPIRIT_GUILD")
                    .add(HOUSE_TYPE_MIND_GUILD, "MIND_GUILD")
                    .add(HOUSE_TYPE_BODY_GUILD, "BODY_GUILD")
                    .add(HOUSE_TYPE_LIGHT_GUILD, "LIGHT_GUILD")
                    .add(HOUSE_TYPE_DARK_GUILD, "DARK_GUILD")
                    .add(HOUSE_TYPE_ELEMENTAL_GUILD, "ELEMENTAL_GUILD")
                    .add(HOUSE_TYPE_SELF_GUILD, "SELF_GUILD")
                    .add(HOUSE_TYPE_MIRRORED_PATH_GUILD, "MIRRORED_PATH_GUILD")
                    .add(HOUSE_TYPE_TOWN_HALL, "TOWN_HALL")
                    .add(HOUSE_TYPE_MERCENARY_GUILD, "HOUSE") // Not a mercenary guild.
                    .add(HOUSE_TYPE_TOWN_HALL_MM6, "TOWN_HALL_MM6")
                    .add(HOUSE_TYPE_THRONE_ROOM, "THRONE_ROOM")
                    .add(HOUSE_TYPE_TAVERN, "TAVERN")
                    .add(HOUSE_TYPE_BANK, "BANK")
                    .add(HOUSE_TYPE_TEMPLE, "TEMPLE")
                    .add(HOUSE_TYPE_CASTLE, "CASTLE")
                    .add(HOUSE_TYPE_DUNGEON, "DUNGEON")
                    .add(HOUSE_TYPE_SEER, "SEER")
                    .add(HOUSE_TYPE_STABLE, "STABLE")
                    .add(HOUSE_TYPE_BOAT, "BOAT")
                    .add(HOUSE_TYPE_HOUSE, "HOUSE?")
                    .add(HOUSE_TYPE_TRAINING_GROUND, "TRAINING_HALL")
                    .add(HOUSE_TYPE_JAIL, "JAIL")
                    .add(HOUSE_TYPE_CIRCUS, "CIRCUS")
                    .add(HOUSE_TYPE_GENERAL_STORE, "GENERAL_STORE")
                    .add(HOUSE_TYPE_SHADOW_GUILD, "SHADOW_GUILD")
                    .add(HOUSE_TYPE_ADVENTURERS_INN, "ADVENTURERS_INN")
                    .build();

    private CodeGenEnums() {
    }

    /**
     * @param houseId                       House id.
     * @return                              Name of the {@link HouseId} constant with the given value, or the number
     *                                      if there is none.
     */
    public static String toString(HouseId houseId) {
        for (Field field : HouseId.class.getFields()) {
            if (field.getType() != HouseId.class || !Modifier.isStatic(field.getModifiers())
                    || field.getName().contains("FIRST") || field.getName().contains("LAST"))
                continue; // FIRST and LAST constants are aliases.

            try {
                if (houseId.equals(field.get(null)))
                    return field.getName();
            } catch (IllegalAccessException e) {
                throw new AssertionError(e); // Public fields are always accessible.
            }
        }
        return Integer.toString(houseId.value());
    }
}
