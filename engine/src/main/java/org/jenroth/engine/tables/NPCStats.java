package org.jenroth.engine.tables;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jenroth.engine.MapEnumFunctions;
import org.jenroth.engine.MapId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.NPCEnumFunctions;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.Race;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.serialization.CommonSerialization;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Split;
import org.jenroth.utility.string.Transformations;

public class NPCStats {
    public static NPCTopic[] pNPCTopics = filled(new NPCTopic[789]);
    public static NPCStats pNPCStats = null;

    public static int dword_AE336C_LastMispronouncedNameFirstLetter = -1;
    public static int dword_AE3370_LastMispronouncedNameResult = -1;

    public NPCData[] pOriginalNPCData = filled(new NPCData[501]); // NPC data as read from npcdata.txt.
    public NPCData[] pNPCData = filled(new NPCData[501]); // NPC data used during the game.
    public IndexedArray<Sex, ArrayList<String>> pNPCNames =
            IndexedArray.filled(Segment.of(Sex.SEX_FIRST, Sex.SEX_LAST), ArrayList::new);
    public IndexedArray<NpcProfession, NPCProfessionData> pProfessions = IndexedArray.filled(
            Segment.of(NpcProfession.NPC_PROFESSION_FIRST, NpcProfession.NPC_PROFESSION_LAST), NPCProfessionData::new);
    public NPCData[] pAdditionalNPC = filled(new NPCData[100]);
    public String[] pCatchPhrases = emptyStrings(52);
    public String[] pNPCUnicNames = emptyStrings(501); // NPC names from npcdata.txt, 1-based like the data above.
    public IndexedArray<MapId, NPCProfessionChance> pProfessionChance =
            IndexedArray.filled(Segment.of(MapId.MAP_FIRST, MapId.MAP_LAST), NPCProfessionChance::new);
    public int field_17884 = 0;
    public int field_17888 = 0;
    public NPCGreeting[] pNPCGreetings = filled(new NPCGreeting[206]);
    public int[] pOriginalGroups = new int[51]; // NPC groups as read from npcgroup.txt.
    public int[] pGroups = new int[51]; // NPC groups used during the game.
    public int uNewlNPCBufPos = 0;
    public int uNumNewNPCs = 0;
    public int field_17FC8 = 0;
    public int uNumNPCProfessions = 0;

    //----- (00476977) --------------------------------------------------------
    public void InitializeNPCText(Blob npcText) {
        // npctext.txt table structure: index | text (localized) | dev notes | npc name (localized, not used).
        for (String line : TableText.dataLines(npcText, 1)) {
            String[] tokens = TableText.cells(line, 2);
            int i = CommonSerialization.INT.deserialize(tokens[0]) - 1; // File indices are 1-based, array is 0-based.
            pNPCTopics[i].pText = Transformations.unquote(tokens[1]);
        }
    }

    public void InitializeNPCTopics(Blob npcTopics) {
        // npctopic.txt table structure: index | topic (localized) | ??? (not used) | dev notes |
        //                               text index (not used) | npc name (not localized, not used) |
        //                               npc index (not used).
        for (String line : TableText.dataLines(npcTopics, 1)) {
            String[] tokens = TableText.cells(line, 2);
            int i = CommonSerialization.INT.deserialize(tokens[0]);
            pNPCTopics[i].pTopic = Transformations.unquote(tokens[1]);
        }
    }

    public void InitializeNPCDist(Blob npcDist) {
        // npcdist.txt table structure: profession (localized, not used) | area profession chance values...
        List<String> lines = TableText.dataLines(npcDist, 2);
        int row = 0;
        for (NpcProfession prof : NPCEnumFunctions.allNpcProfessions()) {
            if (row == lines.size())
                break;

            List<String> tokens = Split.by(lines.get(row++), '\t');
            int column = 1;
            for (MapId map : MapEnumFunctions.allMaps()) {
                if (column == tokens.size())
                    break;

                int chance = CommonSerialization.INT.deserialize(tokens.get(column++));
                pProfessionChance.get(map).chanceByProfession.set(prof, chance);
            }
        }

        for (MapId map : MapEnumFunctions.allMaps())
            for (NpcProfession prof : NPCEnumFunctions.allNpcProfessions())
                pProfessionChance.get(map).total += pProfessionChance.get(map).chanceByProfession.get(prof);
    }

    //----- (00476CB5) --------------------------------------------------------
    public void InitializeNPCData(Blob npcData) {
        // npcdata.txt table structure: index | name (localized) | portrait id | groups (not used) | house |
        //                              profession | greeting index | can join (y/n) | event ids 1-6 | dev notes |
        //                              map id (optional, not used).
        List<String> lines = TableText.dataLines(npcData, 2);
        for (String line : lines.subList(0, Math.min(500, lines.size()))) {
            String[] tokens = TableText.cells(line, 16);
            int i = CommonSerialization.INT.deserialize(tokens[0]); // File indices are 1-based.
            pNPCUnicNames[i] = Transformations.unquote(tokens[1]);
            pOriginalNPCData[i].name = pNPCUnicNames[i];
            pOriginalNPCData[i].portraitId = CommonSerialization.INT.deserialize(tokens[2]);
            pOriginalNPCData[i].house = HouseId.of(CommonSerialization.INT.deserialize(tokens[6]));
            pOriginalNPCData[i].profession = NpcProfession.of(CommonSerialization.INT.deserialize(tokens[7]));
            pOriginalNPCData[i].greetingIndex = CommonSerialization.INT.deserialize(tokens[8]);
            pOriginalNPCData[i].canJoin = tokens[9].startsWith("y");
            pOriginalNPCData[i].dialogue_1_evt_id = CommonSerialization.INT.deserialize(tokens[10]);
            pOriginalNPCData[i].dialogue_2_evt_id = CommonSerialization.INT.deserialize(tokens[11]);
            pOriginalNPCData[i].dialogue_3_evt_id = CommonSerialization.INT.deserialize(tokens[12]);
            pOriginalNPCData[i].dialogue_4_evt_id = CommonSerialization.INT.deserialize(tokens[13]);
            pOriginalNPCData[i].dialogue_5_evt_id = CommonSerialization.INT.deserialize(tokens[14]);
            pOriginalNPCData[i].dialogue_6_evt_id = CommonSerialization.INT.deserialize(tokens[15]);
        }
        uNumNewNPCs = 501;
    }

    public void InitializeNPCGreets(Blob npcGreets) {
        // npcgreet.txt table structure: index | greeting 1 (localized) | greeting 2 (localized) |
        //                               notes (not localized, not used) | owner (not localized, not used).
        for (String line : TableText.dataLines(npcGreets, 1)) {
            String[] tokens = TableText.cells(line, 3);
            if (tokens[0].isEmpty())
                continue; // Trailing orphan row with no index column.

            int i = CommonSerialization.INT.deserialize(tokens[0]); // File indices are 1-based.
            pNPCGreetings[i].pGreeting1 = Transformations.unquote(tokens[1]);
            pNPCGreetings[i].pGreeting2 = Transformations.unquote(tokens[2]);
        }
    }

    public void InitializeNPCGroups(Blob npcGroups) {
        // npcgroup.txt table structure: group index | news index | dev notes.
        for (String line : TableText.dataLines(npcGroups, 1)) {
            String[] tokens = TableText.cells(line, 2);
            int i = CommonSerialization.INT.deserialize(tokens[0]); // File indices are 0-based.
            pOriginalGroups[i] = CommonSerialization.INT.deserialize(tokens[1]) & 0xFFFF;
        }
    }

    public void InitializeNPCNews(Blob npcNews) {
        // npcnews.txt table structure: index | text (localized) | dev notes.
        for (String line : TableText.dataLines(npcNews, 1)) {
            String[] tokens = TableText.cells(line, 2);
            int i = CommonSerialization.INT.deserialize(tokens[0]); // File indices are 0-based.
            pCatchPhrases[i] = Transformations.unquote(tokens[1]);
        }
    }

    //----- (0047702F) --------------------------------------------------------
    public void Initialize(ResourceManager resourceManager) {
        Arrays.setAll(pOriginalNPCData, i -> new NPCData());
        InitializeNPCData(resourceManager.eventsText("npcdata.txt"));
        InitializeNPCGreets(resourceManager.eventsText("npcgreet.txt"));
        InitializeNPCGroups(resourceManager.eventsText("npcgroup.txt"));
        InitializeNPCNews(resourceManager.eventsText("npcnews.txt"));
        InitializeNPCText(resourceManager.eventsText("npctext.txt"));
        InitializeNPCTopics(resourceManager.eventsText("npctopic.txt"));
        InitializeNPCDist(resourceManager.eventsText("npcdist.txt"));
        InitializeNPCNames(resourceManager.eventsText("npcnames.txt"));
        InitializeNPCProfs(resourceManager.eventsText("npcprof.txt"));
    }

    public void InitializeNPCNames(Blob npcNames) {
        // npcnames.txt table structure: male name (localized) | female name (localized).
        // Female column runs out before the male column.
        uNewlNPCBufPos = 0;
        for (ArrayList<String> names : pNPCNames.values())
            names.clear();
        for (String line : TableText.dataLines(npcNames, 1)) {
            String[] tokens = TableText.cells(line, 2);
            if (!tokens[0].isEmpty())
                pNPCNames.get(Sex.SEX_MALE).add(Transformations.unquote(tokens[0]));
            if (!tokens[1].isEmpty())
                pNPCNames.get(Sex.SEX_FEMALE).add(Transformations.unquote(tokens[1]));
        }
    }

    public void InitializeNPCProfs(Blob npcProfs) {
        // npcprof.txt table structure: profession id | profession name (localized, not used) | hire price |
        //                              action text (localized) | benefit description (localized) |
        //                              join text (localized) | dismiss text (localized).
        for (String line : TableText.lines(npcProfs).skip(4).toList()) {
            String[] tokens = TableText.cells(line, 7);
            if (tokens[0].isEmpty())
                continue; // Trailing pure-tab orphan rows past the last entry.

            NpcProfession prof = NpcProfession.of(CommonSerialization.INT.deserialize(tokens[0]));
            pProfessions.get(prof).uHirePrice = CommonSerialization.INT.deserialize(tokens[2]);
            pProfessions.get(prof).pActionText = Transformations.unquote(tokens[3]);
            // TODO(captainurist): MM7 says Hunter increases the identify monster skill "by four", but vanilla MM7 and
            //                     OE give +6. Fix the text as a data patch.
            pProfessions.get(prof).pBenefits = Transformations.unquote(tokens[4]);
            pProfessions.get(prof).pJoinText = Transformations.unquote(tokens[5]);
            pProfessions.get(prof).pDismissText = Transformations.unquote(tokens[6]);
        }
        uNumNPCProfessions = 59;
    }

    //----- (0047732C) --------------------------------------------------------
    public void InitializeAdditionalNPCs(NPCData pNPCDataBuff, MonsterId npc_uid, HouseId uLocation2D, MapId uMapId) {
        MonsterType monsterType = MonsterEnumFunctions.monsterTypeForMonsterId(npc_uid);
        Sex uNPCSex = MonsterEnumFunctions.sexForMonsterType(monsterType);
        Race uRace = MonsterEnumFunctions.raceForMonsterType(monsterType);
        pNPCDataBuff.sex = uNPCSex;
        pNPCDataBuff.name = EngineRandom.grng.randomSample(pNPCNames.get(uNPCSex));

        int uPortretMin = 0;
        int uPortretMax = 0;
        int uGeneratedPortret;
        int gen_attempts = 0;
        boolean break_gen = false;

        do {
            switch (uRace) {
                case RACE_HUMAN -> {
                    if (uNPCSex == Sex.SEX_MALE) {
                        uPortretMin = 2;
                        uPortretMax = 100;
                    } else {
                        uPortretMin = 201;
                        uPortretMax = 250;
                    }
                }
                case RACE_ELF -> {
                    if (uNPCSex == Sex.SEX_MALE) {
                        uPortretMin = 400;
                        uPortretMax = 430;
                    } else {
                        uPortretMin = 460;
                        uPortretMax = 490;
                    }
                }
                case RACE_GOBLIN -> {
                    if (uNPCSex == Sex.SEX_MALE) {
                        uPortretMin = 500;
                        uPortretMax = 520;
                    } else {
                        uPortretMin = 530;
                        uPortretMax = 550;
                    }
                }
                case RACE_DWARF -> {
                    if (uNPCSex == Sex.SEX_MALE) {
                        uPortretMin = 300;
                        uPortretMax = 330;
                    } else {
                        uPortretMin = 360;
                        uPortretMax = 387;
                    }
                }
            }

            uGeneratedPortret = uPortretMin + EngineRandom.grng.random(uPortretMax - uPortretMin + 1);
            if (NPC.CheckPortretAgainstSex(uGeneratedPortret, uNPCSex))
                break_gen = true;
            ++gen_attempts;
            if (gen_attempts >= 4) {
                uGeneratedPortret = uPortretMin;
                break_gen = true;
            }
        } while (!break_gen);

        pNPCDataBuff.portraitId = uGeneratedPortret;
        pNPCDataBuff.flags = Flags.none();
        pNPCDataBuff.fame = 0;
        // generate reputation
        int rep_gen = EngineRandom.grng.random(100) + 1;

        if (rep_gen >= 98)
            pNPCDataBuff.rep = -600;
        else if (rep_gen >= 95)
            pNPCDataBuff.rep = 400;
        else if (rep_gen >= 90)
            pNPCDataBuff.rep = -300;
        else if (rep_gen >= 60)
            pNPCDataBuff.rep = 200;
        else
            pNPCDataBuff.rep = 0;

        int max_prof_cap = EngineRandom.grng.random(pProfessionChance.get(uMapId).total);
        int test_prof_summ = 0;
        pNPCDataBuff.profession = NpcProfession.NPC_PROFESSION_LAST;
        for (NpcProfession i : NPCEnumFunctions.allNpcProfessions()) {
            test_prof_summ += pProfessionChance.get(uMapId).chanceByProfession.get(i);
            if (test_prof_summ > max_prof_cap) {
                pNPCDataBuff.profession = i;
                break;
            }
        }
        pNPCDataBuff.house = uLocation2D;
        pNPCDataBuff.field_24 = 1;
        pNPCDataBuff.canJoin = true;
        pNPCDataBuff.dialogue_1_evt_id = 0;
        pNPCDataBuff.dialogue_2_evt_id = 0;
        pNPCDataBuff.dialogue_3_evt_id = 0;
        pNPCDataBuff.dialogue_4_evt_id = 0;
        pNPCDataBuff.dialogue_5_evt_id = 0;
        pNPCDataBuff.dialogue_6_evt_id = 0;
    }

    /**
     * Returns a random NPC name of the given gender starting with the same letter as {@code firstLetter}. Backs the
     * {@code %13} placeholder in {@code BuildDialogueString} - NPC dialogue templates that address the player by a
     * similar-sounding (mispronounced) name, e.g. "O Ho! %13! Er, %13. I think. Whatever...".
     *
     * <p>The picked name is cached per {@code firstLetter}, so within a session an NPC mispronounces the player's
     * name the same way every time, and consecutive {@code %13} substitutions in the same template are consistent.
     *
     * <p>Note: {@code %13} is only used by MM6's {@code npcbtb.txt}. MM7 has no templates that invoke this function.
     *
     * @param firstLetter               First letter of the player's name (case-insensitive).
     * @param gender                    Player's gender. Determines which name pool to draw from.
     * @return                          A name from {@code pNPCNames[gender]} that starts with {@code firstLetter},
     *                                  or any random name from that pool if no name with that letter exists.
     */
    //----- (00495366) --------------------------------------------------------
    public String sub_495366_MispronounceName(char firstLetter, Sex gender) {
        int pickedName;

        // TODO(captainurist): Caching in kinda wrong? Revisit when working on #mm6.
        //                     See "O Ho! %13! Er, %13. I think. Whatever..."

        if (firstLetter == dword_AE336C_LastMispronouncedNameFirstLetter) {
            pickedName = dword_AE3370_LastMispronouncedNameResult;
        } else {
            dword_AE336C_LastMispronouncedNameFirstLetter = firstLetter;
            List<String> names = pNPCNames.get(gender);

            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < names.size(); ++i)
                if (!names.get(i).isEmpty() && Ascii.toLower(names.get(i).charAt(0)) == Ascii.toLower(firstLetter))
                    matches.add(i);

            if (!matches.isEmpty()) {
                pickedName = EngineRandom.vrng.randomSample(matches);
            } else {
                pickedName = EngineRandom.vrng.random(names.size()); // No name with this letter - pick any.
            }
        }
        dword_AE3370_LastMispronouncedNameResult = pickedName;
        return pNPCNames.get(gender).get(pickedName);
    }

    private static NPCData[] filled(NPCData[] array) {
        Arrays.setAll(array, i -> new NPCData());
        return array;
    }

    private static NPCTopic[] filled(NPCTopic[] array) {
        Arrays.setAll(array, i -> new NPCTopic());
        return array;
    }

    private static NPCGreeting[] filled(NPCGreeting[] array) {
        Arrays.setAll(array, i -> new NPCGreeting());
        return array;
    }

    private static String[] emptyStrings(int size) {
        String[] result = new String[size];
        Arrays.fill(result, "");
        return result;
    }
}
