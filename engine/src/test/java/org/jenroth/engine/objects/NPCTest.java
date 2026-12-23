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
import org.jenroth.engine.Mm7Data;
import org.jenroth.engine.Party;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.utility.Flags;

class NPCTest {
    private Party savedParty;

    @BeforeEach
    void setUp() {
        savedParty = Party.pParty;
        NPCStats.pNPCStats = new NPCStats();
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = null;
        Party.pParty = savedParty;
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
        buf.prepare();

        assertEquals(2, buf.size());
        assertFalse(buf.isFollower(0));
        assertSame(Party.pParty.pHirelings[1], buf.get(0));
        assertSame(Party.pParty.pHirelingsSacrifice[1], buf.getSacrificeStatus(0));
        assertTrue(buf.isFollower(1));
        assertSame(margaret, buf.get(1));
        assertNull(buf.getSacrificeStatus(1));

        assertTrue(NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_GUIDE));
        assertTrue(NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_PATHFINDER));
        Mm7Data.uDefaultTravelTime_ByFoot = 5;
        assertEquals(1, Party.getTravelTime()); // The guide saves a day and the pathfinder three.
        Mm7Data.uDefaultTravelTime_ByFoot = 0;
        Engine.engine._currentLoadedMapId = MapId.MAP_SHOALS;
        assertFalse(NPC.checkHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_GUIDE));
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

            assertEquals("Cook", NPC.getProfessionActionText(NpcProfession.NPC_PROFESSION_COOK));
            assertEquals("Topic", NPC.getProfessionActionText(NpcProfession.NPC_PROFESSION_SAGE));
        } finally {
            pNPCTopics[407].pTopic = previous;
        }
    }
}
