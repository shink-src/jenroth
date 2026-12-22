package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.trim;
import static org.jenroth.utility.string.Transformations.unquote;

import java.util.Map;
import java.util.TreeMap;

import org.jenroth.engine.MapId;
import org.jenroth.engine.MapTreasureLevel;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.MapEncounter;
import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;

public final class MapTable {
    public static MapTable pMapTable = null;

    private static final Map<String, Integer> eaxEnvMap = new TreeMap<>(Ascii.NO_CASE_LESS);

    static {
        String[] names = {
            "GENERIC", "PADDEDCELL", "ROOM", "BATHROOM", "LIVINGROOM", "STONEROOM", "AUDITORIUM", "CONCERTHALL", "CAVE",
            "ARENA", "HANGAR", "CARPETEDHALLWAY", "HALLWAY", "STONECORRIDOR", "ALLEY", "FOREST", "CITY", "MOUNTAIN",
            "QUARRY", "PLAINS", "PARKINGLOT", "SEWERPIPE", "UNDERWATER", "DRUGGED", "DIZZY", "PSYCHOTIC"
        };
        for (int i = 0; i < names.length; i++)
            eaxEnvMap.put(names[i], i);
    }

    public final IndexedArray<MapId, MapData> pInfos =
            IndexedArray.filled(Segment.of(MapId.MAP_FIRST, MapId.MAP_LAST), MapData::new);

    public void Initialize(Blob mapStats, MonsterTable monsterTable) {
        // mapstats.txt table structure: map id | name (localized) | file name | ... |
        //                               map designer (set only in mm6, not used) | dev notes | parent map (not used).
        for (String line : TableText.dataLines(mapStats, 3)) {
            String[] tokens = TableText.cells(line, 30);
            MapId mapId = MapId.of(parseInt(tokens[0]));
            MapData info = pInfos.get(mapId);
            info.name = unquote(tokens[1]);
            info.fileName = Ascii.toLower(unquote(tokens[2]));
            info.numResets = parseInt(tokens[3]);
            info.firstVisitedAt = parseInt(tokens[4]);
            info.perceptionDifficulty = parseInt(tokens[5]);
            info.respawnIntervalDays = parseInt(tokens[6]);
            info.alertDays = parseInt(tokens[7]);
            info.baseStealingFine = parseInt(tokens[8]);
            info.disarmDifficulty = (byte) parseInt(tokens[9]);
            info.trapDamageD20DiceCount = (byte) parseInt(tokens[10]);
            info.mapTreasureLevel = MapTreasureLevel.of(parseInt(tokens[11]));
            info.encounterChance = (byte) parseInt(tokens[12]);
            info.encounters[0] =
                    parseEncounter(monsterTable, info.fileName, tokens[13], tokens[16], tokens[18], tokens[19]);
            info.encounters[1] =
                    parseEncounter(monsterTable, info.fileName, tokens[14], tokens[20], tokens[22], tokens[23]);
            info.encounters[2] =
                    parseEncounter(monsterTable, info.fileName, tokens[15], tokens[24], tokens[26], tokens[27]);
            info.musicId = MusicId.of(parseInt(tokens[28]));
            info.uEAXEnv = eaxEnvMap.getOrDefault(tokens[29], 26);
        }
    }

    public MapId GetMapInfo(String fileName) {
        String mapName = Ascii.toLower(fileName);

        for (MapId i : pInfos.indices())
            if (pInfos.get(i).fileName.equals(mapName))
                return i;

        // TODO(captainurist): GUIWindow_IndoorEntryExit checks the result against MAP_INVALID, so this assert or that
        //                     check is wrong.
        assert false;
        return MapId.MAP_INVALID;
    }

    private static int parseInt(String token) {
        return CommonSerialization.INT.deserialize(token);
    }

    private static MapEncounter parseEncounter(MonsterTable monsterTable, String mapFileName, String chance,
            String monsterName, String difficulty, String countRange) {
        MapEncounter result = new MapEncounter();

        String name = unquote(monsterName);
        if (!name.equals("0")) { // mapstats.txt writes "0" for a missing encounter.
            // TODO(captainurist): MM8's mapless rows 62 to 73 and 75 and MM6's Hive name monsters their dmonlist.bin
            //                     lacks.
            result.monsterType = monsterTable.monsterTypeByName(name);
        }

        result.chance = parseInt(chance);

        result.difficulty = parseInt(difficulty);
        if (result.monsterType != MonsterType.MONSTER_TYPE_INVALID
                && (result.difficulty < 1 || result.difficulty > 5)) {
            int clamped = Math.clamp(result.difficulty, 1, 5);
            Logger.MM_WARNING("Encounter '{}' on map '{}' has difficulty {}, expected 1 to 5, using {}", name,
                    mapFileName, result.difficulty, clamped);
            result.difficulty = clamped;
        }

        // TODO(captainurist): A max below the min asserts when a spawn point rolls its count.
        parseRange(countRange, result);
        int minCount = Math.clamp(result.minCount, 0, 255);
        int maxCount = Math.clamp(result.maxCount, 0, 255);
        if (minCount != result.minCount || maxCount != result.maxCount) {
            Logger.MM_WARNING("Encounter '{}' on map '{}' has count range {}-{}, expected 0 to 255, using {}-{}", name,
                    mapFileName, result.minCount, result.maxCount, minCount, maxCount);
            result.minCount = minCount;
            result.maxCount = maxCount;
        }

        return result;
    }

    private static void parseRange(String s, MapEncounter result) {
        // Range cells can have leading whitespace (e.g. " 2-5"), so trim before each parse.
        int dash = s.indexOf('-');
        if (dash < 0) {
            result.minCount = parseInt(trim(s));
            result.maxCount = result.minCount;
        } else {
            result.minCount = parseInt(trim(s.substring(0, dash)));
            result.maxCount = parseInt(trim(s.substring(dash + 1)));
        }
    }
}
