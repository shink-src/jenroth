package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.Party;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.utility.Flags;

class NPCTest {
    private Party _savedParty;

    @BeforeEach
    void setUp() {
        _savedParty = Party.pParty;
        NPCStats.pNPCStats = new NPCStats();
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = null;
        Party.pParty = _savedParty;
        Engine.engine = null;
    }

    @Test
    void namedHirelingsAndHiredFollowersAreListed() {
        Engine.engine = new Engine(new GameConfig());
        Party.pParty = new Party();
        Party.pParty.pHirelings[1].name = "Bob";
        Party.pParty.pHirelings[1].profession = NpcProfession.NPC_PROFESSION_GUIDE;
        NPCData margaret = pNPCStats.pNPCData[57];
        margaret.name = "Margaret";
        margaret.profession = NpcProfession.NPC_PROFESSION_PATHFINDER;
        margaret.flags = Flags.of(NpcFlag.NPC_HIRED);
        pNPCStats.uNumNewNPCs = 100;

        FlatHirelings buf = new FlatHirelings();
        buf.Prepare();

        assertEquals(2, buf.Size());
        assertFalse(buf.IsFollower(0));
        assertSame(Party.pParty.pHirelings[1], buf.Get(0));
        assertSame(Party.pParty.pHirelingsSacrifice[1], buf.GetSacrificeStatus(0));
        assertTrue(buf.IsFollower(1));
        assertSame(margaret, buf.Get(1));
        assertNull(buf.GetSacrificeStatus(1));

        assertTrue(NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_GUIDE));
        assertTrue(NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_PATHFINDER));
        Mm7_data.uDefaultTravelTime_ByFoot = 5;
        assertEquals(1, Party.getTravelTime()); // The guide saves a day and the pathfinder three.
        Mm7_data.uDefaultTravelTime_ByFoot = 0;
        Engine.engine._currentLoadedMapId = MapId.MAP_SHOALS;
        assertFalse(NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_GUIDE));
    }

    @Test
    void idRangesSelectTheSource() {
        assertSame(pNPCStats.pNPCData[3], NPC.getNPCData(3));
        assertSame(pNPCStats.pAdditionalNPC[2], NPC.getNPCData(5002));
        assertEquals(NpcType.NPC_TYPE_QUEST, NPC.getNPCType(3));
        assertEquals(NpcType.NPC_TYPE_HIREABLE, NPC.getNPCType(5002));
    }

    @Test
    void professionsWithoutActionUseTopic407() {
        String previous = pNPCTopics[407].pTopic;
        try {
            pNPCTopics[407].pTopic = "Topic";
            pNPCStats.pProfessions.get(NpcProfession.NPC_PROFESSION_COOK).pActionText = "Cook";

            assertEquals("Cook", NPC.GetProfessionActionText(NpcProfession.NPC_PROFESSION_COOK));
            assertEquals("Topic", NPC.GetProfessionActionText(NpcProfession.NPC_PROFESSION_SAGE));
        } finally {
            pNPCTopics[407].pTopic = previous;
        }
    }
}
