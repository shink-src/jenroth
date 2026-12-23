package org.jenroth.engine.evt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.EvtEnumFunctions.historyIndex;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Add;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Compare;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Set;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Subtract;
import static org.jenroth.engine.evt.EvtVariable.*;
import static org.jenroth.engine.evt.EvtVariables.addEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.compareEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.isEvtVariableValueValid;
import static org.jenroth.engine.evt.EvtVariables.setEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.subtractEvtVariable;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.ArenaLevel;
import org.jenroth.engine.Engine;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Party;
import org.jenroth.engine.data.FrameFlag;
import org.jenroth.engine.data.IconFrameData;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.HistoryTable;
import org.jenroth.engine.tables.IconFrameTable;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;

class EvtVariablesTest {
    private NPCStats savedNpcStats;
    private Party savedParty;
    private HistoryTable savedHistoryTable;
    private OutdoorLocation savedOutdoor;
    private LevelType savedLevelType;
    private OeCharacter character;
    private RandomEngine savedVrng;
    private IconFrameTable savedIconsFrameTable;
    private AudioPlayer savedAudioPlayer;

    @BeforeEach
    void setUp() {
        savedNpcStats = NPCStats.pNPCStats;
        savedParty = pParty;
        savedHistoryTable = HistoryTable.pHistoryTable;
        savedOutdoor = OutdoorLocation.pOutdoor;
        savedLevelType = LocationFunctions.uCurrentlyLoadedLevelType;
        savedVrng = EngineRandom.vrng;
        savedIconsFrameTable = IconFrameTable.pIconsFrameTable;
        savedAudioPlayer = AudioPlayer.pAudioPlayer;
        NPCStats.pNPCStats = new NPCStats();
        pParty = new Party();
        HistoryTable.pHistoryTable = new HistoryTable();
        OutdoorLocation.pOutdoor = new OutdoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_OUTDOOR;
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        character = pParty.pCharacters[1];
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = savedNpcStats;
        pParty = savedParty;
        HistoryTable.pHistoryTable = savedHistoryTable;
        OutdoorLocation.pOutdoor = savedOutdoor;
        LocationFunctions.uCurrentlyLoadedLevelType = savedLevelType;
        EngineRandom.vrng = savedVrng;
        IconFrameTable.pIconsFrameTable = savedIconsFrameTable;
        AudioPlayer.pAudioPlayer = savedAudioPlayer;
        Engine.engine = null;
    }

    private static IconFrameTable awardAnimations() {
        List<IconFrameData> frames = new ArrayList<>();
        for (String name : List.of("spboost1", "spboost2", "spboost3")) {
            IconFrameData frame = new IconFrameData();
            frame.animationName = name;
            frame.flags = Flags.of(FrameFlag.FRAME_FIRST);
            frames.add(frame);
        }
        IconFrameTable table = new IconFrameTable();
        table.setFrames(frames);
        return table;
    }

    @Test
    void skillComparisonIsByLevelUpTo63AndByJoinedValueAbove() {
        character.pActiveSkills.set(Skill.SKILL_STAFF, CombinedSkillValue.fromJoined(0x45)); // Expert, level 5.
        assertTrue(compareEvtVariable(character, VAR_StaffSkill, 5));
        assertFalse(compareEvtVariable(character, VAR_StaffSkill, 6));
        assertTrue(compareEvtVariable(character, VAR_StaffSkill, 0x44));
        assertFalse(compareEvtVariable(character, VAR_StaffSkill, 0x81));
    }

    @Test
    void statWritesKeepTheGameWidths() {
        Engine.engine = new Engine(new GameConfig());
        Engine.engine.config.settings.VoiceLevel.setValue(0); // Speech samples aren't loaded.
        EngineRandom.vrng = new SequentialRandomEngine();
        character.portrait = PortraitId.PORTRAIT_ERADICATED; // Doesn't react, so no portrait frames are needed.
        IconFrameTable.pIconsFrameTable = awardAnimations();
        setEvtVariable(character, VAR_BaseMight, 300);
        assertEquals(300 & 0xFF, character._stats.get(Attribute.ATTRIBUTE_MIGHT));
        addEvtVariable(character, VAR_ActualLuck, 200);
        addEvtVariable(character, VAR_LuckBonus, 200);
        assertEquals(255, character._statBonuses.get(Attribute.ATTRIBUTE_LUCK));
        subtractEvtVariable(character, VAR_FireResistanceBonus, 0x10003);
        assertEquals(-3, character.sResFireBonus);
        subtractEvtVariable(character, VAR_ACModifier, 0x102);
        assertEquals(-2, character.sACModifier);
    }

    @Test
    void counterComparisonNeedsTheHoursToHavePassed() {
        pParty.playing_time = new Time().plus(Duration.fromHours(100));
        assertFalse(compareEvtVariable(character, VAR_Counter3, 0));
        addEvtVariable(character, VAR_Counter3, 0);
        pParty.playing_time = pParty.playing_time.plus(Duration.fromHours(23));
        assertTrue(compareEvtVariable(character, VAR_Counter3, 23));
        assertFalse(compareEvtVariable(character, VAR_Counter3, 24));
    }

    @Test
    void historyEventKeepsItsFirstTime() {
        Time first = new Time().plus(Duration.fromHours(1));
        pParty.playing_time = first;
        setEvtVariable(character, VAR_History_2, 0);
        pParty.playing_time = first.plus(Duration.fromHours(1));
        addEvtVariable(character, VAR_History_2, 0);
        assertEquals(first, pParty.PartyTimes.HistoryEventTimes[historyIndex(VAR_History_2)]);
        assertTrue(compareEvtVariable(character, VAR_History_2, 0));
    }

    @Test
    void subtractionFailsWhenTheBankDoesNotHoldEnough() {
        setEvtVariable(character, VAR_GoldInBank, 100);
        assertFalse(subtractEvtVariable(character, VAR_GoldInBank, 101));
        assertTrue(subtractEvtVariable(character, VAR_GoldInBank, 40));
        assertEquals(60, pParty.uNumGoldInBank);
    }

    @Test
    void countsClampAndWrap() {
        setEvtVariable(character, VAR_NumSkillPoints, 5);
        assertTrue(subtractEvtVariable(character, VAR_NumSkillPoints, 6));
        assertEquals(0, character.uSkillPoints);
        setEvtVariable(character, VAR_ArenaWinsKnight, 255);
        addEvtVariable(character, VAR_ArenaWinsKnight, 2);
        assertEquals(1, pParty.uNumArenaWins.get(ArenaLevel.ARENA_LEVEL_KNIGHT));
        setEvtVariable(character, VAR_ReputationInCurrentLocation, 20000);
        assertEquals(10000, OutdoorLocation.pOutdoor.ddm.reputation);
        subtractEvtVariable(character, VAR_ReputationInCurrentLocation, 30000);
        assertEquals(-10000, OutdoorLocation.pOutdoor.ddm.reputation);
    }

    @Test
    void playerBitsAreSetPerCharacter() {
        setEvtVariable(character, VAR_PlayerBits, 3);
        assertTrue(compareEvtVariable(character, VAR_PlayerBits, 3));
        assertFalse(compareEvtVariable(pParty.pCharacters[0], VAR_PlayerBits, 3));
        subtractEvtVariable(character, VAR_PlayerBits, 3);
        assertFalse(compareEvtVariable(character, VAR_PlayerBits, 3));
    }

    @Test
    void hiredNpcIsDismissedBySpeciality() {
        NPCData npc = NPCStats.pNPCStats.pNPCData[7];
        NPCStats.pNPCStats.uNumNewNPCs = 8;
        npc.name = "Smith";
        npc.profession = NpcProfession.NPC_PROFESSION_SMITH;
        setEvtVariable(character, VAR_NPCs2, 7);
        assertTrue(compareEvtVariable(character, VAR_NPCs2, 7));
        assertEquals(1, pParty.cNonHireFollowers);

        pParty.pHirelings[1].profession = NpcProfession.NPC_PROFESSION_SMITH;
        subtractEvtVariable(character, VAR_HiredNPCHasSpeciality, NpcProfession.NPC_PROFESSION_SMITH.value());
        assertFalse(compareEvtVariable(character, VAR_NPCs2, 7));
        assertEquals(NpcProfession.NPC_PROFESSION_NONE, pParty.pHirelings[1].profession);
        assertEquals(0, pParty.cNonHireFollowers);
    }

    @Test
    void skillValues() {
        assertTrue(isEvtVariableValueValid(EVENT_Set, VAR_StaffSkill, 0x41)); // Expert, level 1.
        assertFalse(isEvtVariableValueValid(EVENT_Set, VAR_StaffSkill, 0x40)); // Expert without a level.
        assertTrue(isEvtVariableValueValid(EVENT_Compare, VAR_StaffSkill, 0x40));
        assertTrue(isEvtVariableValueValid(EVENT_Add, VAR_StaffSkill, 0x80));
        assertFalse(isEvtVariableValueValid(EVENT_Compare, VAR_StaffSkill, 0x200));
        assertTrue(isEvtVariableValueValid(EVENT_Subtract, VAR_StaffSkill, 63));
        assertFalse(isEvtVariableValueValid(EVENT_Subtract, VAR_StaffSkill, 64));
    }

    @Test
    void ranges() {
        assertTrue(isEvtVariableValueValid(EVENT_Set, VAR_Sex, 1));
        assertFalse(isEvtVariableValueValid(EVENT_Set, VAR_Sex, 2));
        assertFalse(isEvtVariableValueValid(EVENT_Add, VAR_RandomGold, 0));
        int npcCount = NPCStats.pNPCStats.pNPCData.length;
        assertTrue(isEvtVariableValueValid(EVENT_Compare, VAR_NPCs2, npcCount - 1));
        assertFalse(isEvtVariableValueValid(EVENT_Compare, VAR_NPCs2, npcCount));
        assertTrue(isEvtVariableValueValid(EVENT_Set, VAR_AutoNotes, 208));
        assertFalse(isEvtVariableValueValid(EVENT_Set, VAR_AutoNotes, 209));
        assertFalse(isEvtVariableValueValid(EVENT_Set, VAR_AutoNotes, 0));
    }
}
