package org.jenroth.tools.codegen;

import static org.jenroth.engine.evt.EvtOpcode.EVENT_MoveToMap;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SpeakInHouse;
import static org.jenroth.tools.codegen.CodeGenFunctions.toUpperCaseEnum;
import static org.jenroth.utility.string.Transformations.replaceAll;
import static org.jenroth.utility.string.Transformations.trim;
import static org.jenroth.utility.string.Transformations.trimRemoveQuotes;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jenroth.application.startup.GameStarter;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.components.random.EngineRandomComponent;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseEnumFunctions;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.ItemData;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.MonsterData;
import org.jenroth.engine.data.MusicId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.evt.EventTrigger;
import org.jenroth.engine.evt.EvtProgram;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemRarity;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterStats;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.engine.snapshots.TableSerialization;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.engine.tables.HouseTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.MonsterTable;
import org.jenroth.gui.ui.houses.GUIWindow_TownHall;
import org.jenroth.library.color.Color;
import org.jenroth.library.lod.LodReader;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.string.Split;

public final class CodeGen {
    // Decoration naming & numbering is very weird, and there is no sane approach to naming except just using the
    // id values as a suffix.
    private static final Pattern DECORATION_TAIL = Pattern.compile("([A-Za-z ]*)([0-9]+)([a-zA-Z]?)");

    private CodeGen() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /**
     * @param args                          Command line arguments, without the program name.
     * @return                              Process exit code.
     */
    public static int run(String[] args) {
        try {
            CodeGenOptions options = CodeGenOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            try (GameStarter starter = new GameStarter(options)) {
                ResourceManager resourceManager = new ResourceManager();
                resourceManager.open();

                PrintStream out = System.out;
                switch (options.subcommand) {
                    case SUBCOMMAND_ITEM_ID -> runItemIdCodeGen(out, resourceManager);
                    case SUBCOMMAND_MAP_ID -> runMapIdCodeGen(out, resourceManager);
                    case SUBCOMMAND_BEACON_MAPPING -> runBeaconsCodeGen(out, resourceManager);
                    case SUBCOMMAND_HOUSE_ID -> runHouseIdCodeGen(out, resourceManager);
                    case SUBCOMMAND_MONSTER_ID -> runMonsterIdCodeGen(out, resourceManager);
                    case SUBCOMMAND_MONSTER_TYPE -> runMonsterTypeCodeGen(out, resourceManager);
                    case SUBCOMMAND_BOUNTY_HUNT -> runBountyHuntCodeGen(out, starter);
                    case SUBCOMMAND_MUSIC -> runMusicCodeGen(out, resourceManager);
                    case SUBCOMMAND_DECORATIONS -> runDecorationsCodeGen(out);
                    case SUBCOMMAND_SPEECH_PORTRAITS -> runSpeechPortraitsCodeGen(out);
                    case SUBCOMMAND_LSTR_ID -> runLstrCodeGen(out, resourceManager.eventsText("global.txt"));
                    case SUBCOMMAND_NONE -> throw new AssertionError("Subcommand is required");
                }
                out.flush();
                return 0;
            }
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            return 1;
        }
    }

    private static void runItemIdCodeGen(PrintStream out, ResourceManager resourceManager) {
        ItemTable itemTable = new ItemTable();
        itemTable.Initialize(resourceManager);

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "NULL", "");

        for (ItemId i : itemTable.items.indices()) {
            ItemData desc = itemTable.items.get(i);
            String icon = desc.iconName;
            String name = desc.name;
            String description = desc.description;

            if (icon.isEmpty() || icon.equals("null")) {
                map.insert(i, "", "Unused.");
                continue;
            }

            String enumName = toUpperCaseEnum(name);

            if (enumName.equals("EMPTY_MESSAGE_SCROLL") || enumName.equals("NAME_OF_MESSAGE")) {
                map.insert(i, "", "Empty scroll placeholder, unused.");
                continue;
            }

            if (enumName.equals("NEWNAME_KEY")) {
                map.insert(i, "", "Key placeholder, unused.");
                continue;
            }

            if (enumName.contains("PLACEHOLDER") || enumName.contains("SEALED_LETTER")) {
                map.insert(i, "", name + ", unused.");
                continue;
            }

            if (enumName.contains("ORDERS_FROM_SNERGLE")) {
                map.insert(i, "", name + ", unused remnant from MM6.");
                continue;
            }

            if (enumName.equals("LICH_JAR"))
                enumName += description.contains("Empty") ? "_EMPTY" : "_FULL";

            // Both altar pieces have the same name and description. 676 lies in the Temple of the Light, 677 in the
            // Temple of the Dark.
            if (enumName.equals("ALTAR_PIECE"))
                enumName += i.value() == 676 ? "_LIGHT" : "_DARK";

            if (enumName.equals("THE_PERFECT_BOW") && !description.contains("off-balance"))
                enumName += "_FIXED";

            // Shorten enum names for letters.
            if (enumName.startsWith("LETTER_FROM") && enumName.contains("_TO_"))
                enumName = enumName.substring(0, enumName.indexOf("_TO_"));

            if (desc.type == ItemType.ITEM_TYPE_REAGENT) {
                enumName = "REAGENT_" + enumName;
            } else if (desc.type == ItemType.ITEM_TYPE_POTION) {
                if (!enumName.startsWith("POTION_"))
                    enumName = "POTION_" + enumName;
                if (enumName.endsWith("_POTION"))
                    enumName = enumName.substring(0, enumName.length() - 7);
            } else if (desc.type == ItemType.ITEM_TYPE_SPELL_SCROLL) {
                enumName = "SCROLL_" + enumName;
            } else if (desc.type == ItemType.ITEM_TYPE_BOOK) {
                enumName = "SPELLBOOK_" + enumName;
            } else if (desc.type == ItemType.ITEM_TYPE_MESSAGE_SCROLL) {
                if (enumName.endsWith("_RECIPE")) {
                    enumName = "RECIPE_" + enumName.substring(0, enumName.length() - 7);
                } else if (!enumName.startsWith("MESSAGE_")) {
                    enumName = "MESSAGE_" + enumName;
                }
            } else if (desc.type == ItemType.ITEM_TYPE_GOLD) {
                enumName = switch (description) {
                    case "A small pile of gold coins." -> "GOLD_SMALL";
                    case "A pile of gold coins." -> "GOLD_MEDIUM";
                    case "A large pile of gold coins." -> "GOLD_LARGE";
                    default -> throw new OeException("Unrecognized gold pile description '{}'", description);
                };
            } else if (desc.type == ItemType.ITEM_TYPE_GEM) {
                enumName = "GEM_" + enumName;
            }

            if (desc.rarity == ItemRarity.RARITY_ARTIFACT) {
                enumName = "ARTIFACT_" + enumName;
            } else if (desc.rarity == ItemRarity.RARITY_RELIC) {
                enumName = "RELIC_" + enumName;
            } else if (desc.rarity == ItemRarity.RARITY_SPECIAL) {
                enumName = "SPECIAL_" + enumName;
            } else if (description.startsWith("Quest")) {
                enumName = "QUEST_" + enumName;
            }

            map.insert(i, enumName, "");
        }

        map.dump(out, "ITEM_");
    }

    private static String mapIdEnumName(MapData mapData) {
        String result = toUpperCaseEnum(mapData.name);
        if (result.startsWith("THE_"))
            result = result.substring(4);
        return result;
    }

    private static MapTable loadMapTable(ResourceManager resourceManager) {
        MonsterTable monsterTable = new MonsterTable();
        TableSerialization.deserialize(resourceManager.eventsData("dmonlist.bin"), monsterTable);

        MapTable result = new MapTable();
        result.Initialize(resourceManager.eventsText("MapStats.txt"), monsterTable);
        return result;
    }

    private static void runMapIdCodeGen(PrintStream out, ResourceManager resourceManager) {
        MapTable mapTable = loadMapTable(resourceManager);

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "INVALID", "");

        for (MapId i : mapTable.pInfos.indices())
            map.insert(i, mapIdEnumName(mapTable.pInfos.get(i)), "");

        map.dump(out, "MAP_");
    }

    private static MapData mapInfoByFileName(MapTable mapTable, String fileName) {
        for (MapData mapData : mapTable.pInfos.values())
            if (Ascii.noCaseEquals(mapData.fileName, fileName))
                return mapData;
        throw new OeException("Unrecognized map '{}'", fileName);
    }

    private static List<String> levelFileNames() {
        return new LodReader(EngineFileSystem.dfs.read("data/games.lod")).ls();
    }

    private static boolean isLevelFileName(String fileName) {
        return fileName.endsWith(".odm") || fileName.endsWith(".blv");
    }

    private static void runBeaconsCodeGen(PrintStream out, ResourceManager resourceManager) {
        MapTable mapTable = loadMapTable(resourceManager);

        List<String> fileNames = levelFileNames();
        for (int i = 0; i < fileNames.size(); i++) {
            String fileName = fileNames.get(i);
            if (!isLevelFileName(fileName))
                continue;

            out.println(Format.format("    Map.entry(MAP_{}, {}),",
                    mapIdEnumName(mapInfoByFileName(mapTable, fileName)), i));
        }
    }

    private static void runHouseIdCodeGen(PrintStream out, ResourceManager resourceManager) {
        MapTable mapTable = loadMapTable(resourceManager);

        HouseTable.initializeHouses(resourceManager.eventsText("2dEvents.txt"));

        Map<HouseId, Set<String>> mapNamesByHouseId = new HashMap<>(); // Only arbiter exists on two maps.

        for (String fileName : levelFileNames()) {
            if (!isLevelFileName(fileName))
                continue;

            String mapName = mapIdEnumName(mapInfoByFileName(mapTable, fileName));
            EvtProgram eventMap = EvtProgram.load(
                    resourceManager.eventsData(fileName.substring(0, fileName.length() - 4) + ".evt"));

            for (EventTrigger trigger : eventMap.enumerateTriggers(EVENT_SpeakInHouse)) {
                HouseId houseId = eventMap.instruction(trigger.eventId(), trigger.eventStep()).data.house_id;
                if (houseId.value() == 0)
                    throw new OeException("Invalid house id encountered in house event");
                mapNamesByHouseId.computeIfAbsent(houseId, key -> new TreeSet<>()).add(mapName);
            }

            for (EventTrigger trigger : eventMap.enumerateTriggers(EVENT_MoveToMap)) {
                HouseId houseId =
                        eventMap.instruction(trigger.eventId(), trigger.eventStep()).data.move_map_descr.house_id;
                if (houseId.value() != 0)
                    mapNamesByHouseId.computeIfAbsent(houseId, key -> new TreeSet<>()).add(mapName);
            }
        }

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "INVALID", "");

        for (HouseId i : HouseTable.houseTable.indices()) {
            HouseData desc = HouseTable.houseTable.get(i);
            boolean hasMap = mapNamesByHouseId.containsKey(i);
            String mapName = hasMap ? String.join("_", mapNamesByHouseId.get(i)) : "";

            if (i.value() == 187) {
                map.insert(i.value(), "JAIL", "");
            } else if (desc.uType == HouseType.HOUSE_TYPE_INVALID && hasMap) {
                map.insert(i.value(), "", Format.format("Used in MAP_{} but invalid, hmm...", mapName));
            } else if (desc.uType == HouseType.HOUSE_TYPE_INVALID) {
                map.insert(i.value(), "", "Unused.");
            } else if (!hasMap && !desc.name.isEmpty()) {
                map.insert(i.value(), "", Format.format("Unused {} named \"{}\".",
                        CodeGenEnums.HOUSE_TYPE_SERIALIZER.serialize(desc.uType), desc.name));
            } else if (!hasMap) {
                map.insert(i.value(), "", "Unused.");
            } else if (toUpperCaseEnum(desc.name).equals("HOUSE_" + i.value())) {
                map.insert(i.value(), "", Format.format(
                        "Used in MAP_{}, named \"{}\", looks totally like a placeholder...", mapName, desc.name));
            } else if (desc.uType == HouseType.HOUSE_TYPE_HOUSE
                    || desc.uType == HouseType.HOUSE_TYPE_MERCENARY_GUILD) {
                String houseName = toUpperCaseEnum(desc.name);
                map.insert(i.value(), houseName.isEmpty() ? mapName : mapName + "_" + houseName, "");
            } else {
                map.insert(i.value(),
                        CodeGenEnums.HOUSE_TYPE_SERIALIZER.serialize(desc.uType) + "_" + mapName,
                        Format.format("\"{}\".", trim(desc.name)));
            }
        }

        map.dumpConstants(out, "HOUSE_");
    }

    private static MonsterStats loadMonsterStats(ResourceManager resourceManager) {
        Blob dmon = resourceManager.eventsData("dmonlist.bin");

        MonsterTable.pMonsterTable = new MonsterTable();
        TableSerialization.deserialize(dmon, MonsterTable.pMonsterTable);

        MonsterStats result = new MonsterStats();
        result.Initialize(resourceManager.eventsText("monsters.txt"));
        return result;
    }

    static String cleanupMonsterIdEnumName(String enumName) {
        for (String prefix : new String[] {"ZBLASTERGUY", "ZULTRA_DRAGON"})
            if (enumName.startsWith(prefix))
                enumName = enumName.substring(1);

        for (String prefix : new String[] {"ZCAT", "ZCHICKEN", "ZDOG", "ZRAT"})
            if (enumName.startsWith(prefix))
                enumName = "UNUSED_" + enumName.substring(1);

        enumName = replaceAll(enumName, "MALEA", "MALE_A");
        enumName = replaceAll(enumName, "MALEB", "MALE_B");
        enumName = replaceAll(enumName, "MALEC", "MALE_C");

        return enumName;
    }

    private static void runMonsterIdCodeGen(PrintStream out, ResourceManager resourceManager) {
        MonsterStats monsterStats = loadMonsterStats(resourceManager);

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "INVALID", "");

        for (MonsterId i : MonsterEnumFunctions.allMonsters()) {
            MonsterData data = MonsterTable.pMonsterTable.monsters.get(i);
            String enumName = cleanupMonsterIdEnumName(toUpperCaseEnum(data.internalMonsterName));

            String comment = monsterStats.infos.get(i).name;
            if (comment.equals("peasant"))
                comment = "Peasant";
            if (!comment.isEmpty())
                comment = Format.format("\"{}\".", trim(comment));

            map.insert(i, enumName, comment);
        }

        map.dump(out, "MONSTER_");
    }

    static String cleanupMonsterTypeEnumName(String enumName) {
        enumName = cleanupMonsterIdEnumName(enumName);

        if (enumName.endsWith("_A"))
            return enumName.substring(0, enumName.length() - 2);
        if (!enumName.isEmpty())
            throw new OeException("Invalid monster id name");
        return enumName;
    }

    private static void runMonsterTypeCodeGen(PrintStream out, ResourceManager resourceManager) {
        loadMonsterStats(resourceManager);

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "INVALID", "");

        int counter = 0;
        for (MonsterId i : MonsterEnumFunctions.allMonsters()) {
            if (++counter % 3 != 1)
                continue;

            MonsterData data = MonsterTable.pMonsterTable.monsters.get(i);
            String enumName = cleanupMonsterTypeEnumName(toUpperCaseEnum(data.internalMonsterName));

            map.insert(MonsterEnumFunctions.monsterTypeForMonsterId(i), enumName, "");
        }

        map.dump(out, "MONSTER_TYPE_");
    }

    private static void runBountyHuntCodeGen(PrintStream out, GameStarter starter) {
        // Fill bounty hunt map.
        starter.application().component(EngineRandomComponent.class)
                .setType(RandomEngineType.RANDOM_ENGINE_SEQUENTIAL);

        Map<HouseId, Set<MonsterId>> monstersByTownHall = new HashMap<>();
        for (HouseId townHall : HouseEnumFunctions.allTownhallHouses()) {
            Set<MonsterId> monsters = new HashSet<>();
            monstersByTownHall.put(townHall, monsters);

            EngineRandom.grng.seed(0);
            while (monsters.add(GUIWindow_TownHall.randomMonsterForHunting(townHall))) {
                // Collect until the sequential engine wraps around.
            }
        }

        // Invert the map.
        Map<MonsterId, Set<HouseId>> townHallsByMonster = new HashMap<>();
        for (HouseId townHall : HouseEnumFunctions.allTownhallHouses())
            for (MonsterId monsterId : monstersByTownHall.get(townHall))
                townHallsByMonster.computeIfAbsent(monsterId, key -> new HashSet<>()).add(townHall);

        // Reduce the map to monster types & check that it's actually reducible.
        Map<MonsterType, Set<HouseId>> townHallsByMonsterType = new HashMap<>();
        for (MonsterId monsterId : MonsterEnumFunctions.allMonsters()) {
            MonsterType monsterType = MonsterEnumFunctions.monsterTypeForMonsterId(monsterId);
            Set<HouseId> townHalls = townHallsByMonster.getOrDefault(monsterId, Set.of());
            Set<HouseId> previous = townHallsByMonsterType.put(monsterType, townHalls);
            if (previous != null && !previous.equals(townHalls))
                throw new OeException("Invalid bounty hunt record");
        }

        // Prepare output table.
        int firstTownHall = HouseId.HOUSE_FIRST_TOWN_HALL.value();
        int townHallCount = HouseId.HOUSE_LAST_TOWN_HALL.value() - firstTownHall + 1;

        List<String[]> table = new ArrayList<>();
        for (MonsterType monsterType : MonsterEnumFunctions.allMonsterTypes()) {
            String[] line = emptyLine(townHallCount + 3);
            table.add(line);
            line[0] = Format.format(".put({}, ", monsterType.name());
            line[1] = "Set.of(";
            for (HouseId townHall : townHallsByMonsterType.getOrDefault(monsterType, Set.of()))
                line[2 + townHall.value() - firstTownHall] = CodeGenEnums.toString(townHall) + ", ";
            for (int i = line.length - 2; i >= 2; i--) {
                if (!line[i].isEmpty()) {
                    line[i] = line[i].substring(0, line[i].length() - 2); // Drop the last ", ".
                    break;
                }
            }
            line[line.length - 1] = "))";
        }

        CodeGenFunctions.dumpAligned(out, "    ", table);
    }

    private static String[] emptyLine(int size) {
        String[] result = new String[size];
        for (int i = 0; i < size; i++)
            result[i] = "";
        return result;
    }

    private static void runMusicCodeGen(PrintStream out, ResourceManager resourceManager) {
        MapTable mapTable = loadMapTable(resourceManager);

        Map<MusicId, List<String>> mapNamesByMusicId = new TreeMap<>();
        Map<MusicId, List<String>> mapEnumNamesByMusicId = new TreeMap<>();
        for (MapData info : mapTable.pInfos.values()) {
            mapNamesByMusicId.computeIfAbsent(info.musicId, key -> new ArrayList<>()).add(info.name);
            mapEnumNamesByMusicId.computeIfAbsent(info.musicId, key -> new ArrayList<>()).add(mapIdEnumName(info));
        }

        CodeGenMap map = new CodeGenMap();
        map.insert(0, "INVALID", "");

        mapEnumNamesByMusicId.forEach((musicId, mapEnumNames) -> {
            if (mapEnumNames.size() <= 3) {
                map.insert(musicId, String.join("_", mapEnumNames), "");
            } else if (musicId.value() == 3) {
                map.insert(musicId, "DUNGEON", "Most of the game dungeons.");
            } else if (musicId.value() == 5) {
                map.insert(musicId, "BARROWS", "Barrows I-XV & Zokarr's Tomb.");
            } else {
                String comment = String.join(", ", mapNamesByMusicId.get(musicId)) + ".";

                String name = switch (musicId.value()) {
                    case 19 -> "CASTLE_HARMONDALE";
                    case 13 -> "TEMPLES";
                    case 16 -> "ENDGAME_DUNGEON";
                    default -> throw new OeException("Unhandled music id value.");
                };
                map.insert(musicId, name, comment);
            }
        });

        map.dump(out, "MUSIC_");
    }

    private static void runDecorationsCodeGen(PrintStream out) {
        CodeGenMap map = new CodeGenMap();
        map.insert(0, "NULL", "");

        List<DecorationData> decorations = DecorationTable.pDecorationTable.decorations;
        for (int index = 1; index < decorations.size(); index++) {
            DecorationData dd = decorations.get(index);

            if (dd.internalName.isEmpty()) {
                map.insert(index, "", "Unused.");
                continue;
            }

            String enumName;
            if (dd.internalName.equals("fount1")) {
                enumName = "FOUNTAIN";
            } else if (dd.internalName.startsWith("dec")) {
                enumName = dd.hint;
            } else {
                enumName = dd.internalName;
            }
            Matcher match = DECORATION_TAIL.matcher(enumName);
            if (match.matches())
                enumName = match.group(1);
            enumName = enumName + "_" + index;

            StringBuilder description = new StringBuilder(dd.internalName).append(", ").append(dd.hint);
            if (dd.uLightRadius != 0)
                description.append(", light_r=").append(dd.uLightRadius);
            Color light = dd.uColoredLight;
            if (light.r() + light.g() + light.b() > 0)
                description.append(String.format(", light_c=#%02x%02x%02x", light.r(), light.g(), light.b()));
            if (dd.uSoundID != SoundId.SOUND_Invalid)
                description.append(", snd=").append(dd.uSoundID.value());

            map.insert(index, toUpperCaseEnum(enumName), description.toString());
        }
        map.dump(out, "DECORATION_");
    }

    static void runSpeechPortraitsCodeGen(PrintStream out) {
        List<String[]> table = new ArrayList<>();
        for (SpeechId speech : Mm7_data.portraitVariants.indices()) {
            PortraitId[] portraits = Mm7_data.portraitVariants.get(speech);
            String[] line = emptyLine(portraits.length + 3);
            table.add(line);
            line[0] = Format.format(".put({}, ", speech.name());
            line[1] = "portraits(";
            for (int i = 0; i < portraits.length; i++)
                line[2 + i] = portraits[i].name() + (i + 1 < portraits.length ? ", " : "");
            line[line.length - 1] = "))";
        }

        CodeGenFunctions.dumpAligned(out, "    ", table);
    }

    /**
     * @param out                           Stream to print to.
     * @param globalTxt                     Contents of {@code global.txt}.
     */
    static void runLstrCodeGen(PrintStream out, Blob globalTxt) {
        CodeGenMap map = new CodeGenMap();

        // One char per byte, so that lengths and positions are counted in bytes.
        String txt = new String(globalTxt.toByteArray(), StandardCharsets.ISO_8859_1);

        List<String> lines = Split.by(txt, "\r\n");
        for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
            if (line.isEmpty())
                continue;

            List<String> chunks = Split.by(line, '\t');
            if (chunks.size() != 2)
                throw new OeException("Invalid localization file");

            int id = Integer.parseInt(chunks.get(0));
            String text = trimRemoveQuotes(chunks.get(1));

            String enumName = toUpperCaseEnum(text);
            if (enumName.length() > 40) {
                int pos = enumName.lastIndexOf('_', 40);
                if (pos != -1)
                    enumName = enumName.substring(0, pos);
            }

            if (id == 72) {
                enumName = "EMPTY_SAVE";
            } else if (id == 79) {
                enumName = "EXIT_DIALOGUE";
            } else if (id == 99 || id == 101 || id == 103 || id == 106) {
                enumName = "RACE_" + enumName;
            } else if (id == 379 || id == 392 || id == 399 || id == 402 || id == 434) {
                enumName = "REPUTATION_" + enumName;
            } else if (id >= 506 && id <= 509) {
                enumName = "NAME_" + enumName;
            } else if (id >= 578 && id <= 581) {
                enumName = "ARENA_DIFFICULTY_" + enumName;
            } else if (id == 630) {
                enumName = "UNKNOWN_VALUE";
            } else if (id == 675) {
                enumName = "GOOD_ENDING";
            } else if (id == 676) {
                enumName = "EVIL_ENDING";
            } else if (enumName.equals("DAY") || enumName.equals("SIR") || enumName.equals("LADY")) {
                enumName += Ascii.isUpper(text.charAt(0)) ? "_CAPITALIZED" : "_LOWERCASE";
            }

            if (text.length() > 80) {
                int pos = 80;
                while (pos >= 0 && ",. ".indexOf(text.charAt(pos)) == -1)
                    pos--;
                if (pos >= 0)
                    text = text.substring(0, pos) + "...";
            }

            map.insert(id, enumName, "\"" + text.replaceAll("[^\\x00-\\x7f]", " ") + "\"");
        }

        map.dump(out, "LSTR_");
    }
}
