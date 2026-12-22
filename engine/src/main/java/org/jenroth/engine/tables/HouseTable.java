package org.jenroth.engine.tables;

import static org.jenroth.engine.data.HouseType.*;
import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Map;
import java.util.TreeMap;

import org.jenroth.engine.MapId;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;

public final class HouseTable {
    public static final IndexedArray<HouseId, HouseData> houseTable =
            IndexedArray.filled(Segment.of(HouseId.HOUSE_FIRST, HouseId.HOUSE_LAST, HouseId::new), HouseData::new);

    private static final Map<String, HouseType> houseTypeMap = new TreeMap<>(Ascii.NO_CASE_LESS);

    static {
        houseTypeMap.put("Weapon Shop", HOUSE_TYPE_WEAPON_SHOP);
        houseTypeMap.put("Armor Shop", HOUSE_TYPE_ARMOR_SHOP);
        houseTypeMap.put("Magic Shop", HOUSE_TYPE_MAGIC_SHOP);
        houseTypeMap.put("Alchemist", HOUSE_TYPE_ALCHEMY_SHOP);
        houseTypeMap.put("Stables", HOUSE_TYPE_STABLE);
        houseTypeMap.put("Boats", HOUSE_TYPE_BOAT);
        houseTypeMap.put("Temple", HOUSE_TYPE_TEMPLE);
        houseTypeMap.put("Training", HOUSE_TYPE_TRAINING_GROUND);
        houseTypeMap.put("Town Hall", HOUSE_TYPE_TOWN_HALL);
        houseTypeMap.put("Tavern", HOUSE_TYPE_TAVERN);
        houseTypeMap.put("Bank", HOUSE_TYPE_BANK);
        houseTypeMap.put("Jail", HOUSE_TYPE_JAIL);
        houseTypeMap.put("Fire Guild", HOUSE_TYPE_FIRE_GUILD);
        houseTypeMap.put("Air Guild", HOUSE_TYPE_AIR_GUILD);
        houseTypeMap.put("Water Guild", HOUSE_TYPE_WATER_GUILD);
        houseTypeMap.put("Earth Guild", HOUSE_TYPE_EARTH_GUILD);
        houseTypeMap.put("Spirit Guild", HOUSE_TYPE_SPIRIT_GUILD);
        houseTypeMap.put("Mind Guild", HOUSE_TYPE_MIND_GUILD);
        houseTypeMap.put("Body Guild", HOUSE_TYPE_BODY_GUILD);
        houseTypeMap.put("Light Guild", HOUSE_TYPE_LIGHT_GUILD);
        houseTypeMap.put("Dark Guild", HOUSE_TYPE_DARK_GUILD);
        houseTypeMap.put("Element Guild", HOUSE_TYPE_ELEMENTAL_GUILD); // This is MM6 only.
        houseTypeMap.put("Self Guild", HOUSE_TYPE_SELF_GUILD);
        houseTypeMap.put("Mirrored Path Guild", HOUSE_TYPE_MIRRORED_PATH_GUILD);
        houseTypeMap.put("Mercenary Guild", HOUSE_TYPE_TOWN_HALL); // This is MM6 only. TODO(captainurist): Is this right and not Merc Guild (18)?
    }

    private static int intOrZero(String token) {
        return token.isEmpty() ? 0 : CommonSerialization.INT.deserialize(token);
    }

    private static float floatOrZero(String token) {
        return token.isEmpty() ? 0.0f : CommonSerialization.FLOAT.deserialize(token);
    }

    public static void initializeHouses(Blob houses) {
        // 2devents.txt table structure (column names are the headers from the data file):
        //  0: "#"                  - house id
        //  1: "#"                  - per-type sequence number, resets at each new Type         (not used)
        //  2: "Type"               - house type                                                (not localized)
        //  3: "Map"                - map id this building lives on                             (not used)
        //  4: "Picture"            - index into `pAnimatedRooms`, for npc id, video & sound
        //  5: "Name"               - house name                                                (localized)
        //  6: "Proprietor Name"                                                                (localized)
        //  7: "Proprietor Title"                                                               (localized)
        //  8: "Picture"            - always 0                                                  (not used in MM7)
        //  9: "State"              - always 0                                                  (not used in MM7)
        // 10: "Rep"                - always 0, reputation?                                     (not used in MM7)
        // 11: "Per"                - always 0                                                  (not used in MM7)
        // 12: "Val"                - shop price multiplier, float
        // 13: "A"                  - skill/spell price multiplier, float
        // 14: "B"                  - always empty
        // 15: "C"                  - item-generation interval, days
        // 16: "Notes:"             - mostly empty, an alternative index into `pAnimatedRooms`,
        //                            points at the base entry of a race-tier triplet           (not used)
        // 17: "Notes(2):"          - max trainable level for Training houses                   (not used)
        // 18: "Open"               - opening hour, 0-24
        // 19: "Closed"             - closing hour, 0-24
        // 20: "Pic"                - exit picture id                                           (not used in MM7)
        // 21: "Map"                - exit map id                                               (not used in MM7)
        // 22: "Restrictions"       - exit gating quest bit                                     (not used in MM7)
        // 23: "Text"               - exit text                                                 (not used in MM7)
        for (String line : TableText.dataLines(houses, 2)) {
            String[] tokens = TableText.cells(line, 24); // Some lines have only ~12 cols.

            // TODO(captainurist): We don't check if int is in range. A better way would be to deal away with enums
            //                     entirely, and just use typed ids. Do this once we iron out the details of how #mm6
            //                     enums will be handled by the engine. Also apply to other table parsers.
            HouseData house = houseTable.get(new HouseId(CommonSerialization.INT.deserialize(tokens[0])));
            house.uType = tokens[2].isEmpty()
                    ? HOUSE_TYPE_INVALID
                    : houseTypeMap.getOrDefault(tokens[2], HOUSE_TYPE_MERCENARY_GUILD);
            house.uAnimationID = intOrZero(tokens[4]);
            house.name = unquote(tokens[5]);
            house.pProprieterName = unquote(tokens[6]);
            house.pProprieterTitle = unquote(tokens[7]);
            house.fPriceMultiplier = floatOrZero(tokens[12]);
            house.flt_24 = floatOrZero(tokens[13]);
            house.generation_interval_days = (short) intOrZero(tokens[15]);
            house.uOpenTime = intOrZero(tokens[18]);
            house.uCloseTime = intOrZero(tokens[19]);
            house.uExitPicID = (short) intOrZero(tokens[20]);
            MapId exitMap = IntEnum.ofOrNull(MapId.class, intOrZero(tokens[21]));
            house.uExitMapID = exitMap != null ? exitMap : MapId.MAP_INVALID;
            house._quest_bit = new QuestBit(intOrZero(tokens[22]));
        }
    }

    private HouseTable() {
    }
}
