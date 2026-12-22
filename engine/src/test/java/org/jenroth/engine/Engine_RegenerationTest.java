package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.tables.NPCStats;

class Engine_RegenerationTest {
    private Engine _savedEngine;
    private Party _savedParty;
    private NPCStats _savedNpcStats;

    @BeforeEach
    void setUp() {
        _savedNpcStats = NPCStats.pNPCStats;
        _savedEngine = Engine.engine;
        _savedParty = Party.pParty;
        Engine.engine = new Engine(new GameConfig());
        Party.pParty = new Party();
        NPCStats.pNPCStats = new NPCStats();
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = _savedNpcStats;
        Party.pParty = _savedParty;
        Engine.engine = _savedEngine;
    }

    @Test
    void flyingDrainsOneManaPerFiveMinuteMarkPassed() {
        Time start = new Time().plus(Duration.fromMinutes(1));
        Party.pParty.last_regenerated = start;
        Party.pParty.playing_time = start.plus(Duration.fromMinutes(16));
        Party.pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY)
                .Apply(start.plus(Duration.fromHours(1)), Mastery.MASTERY_MASTER, 1, 0, 2);
        Party.pParty.bFlying = 1;
        Party.pParty.pCharacters[2].mana = 10;

        Engine.RegeneratePartyHealthMana();

        assertEquals(7, Party.pParty.pCharacters[2].mana); // Marks at 5, 10 and 15 minutes.
        assertEquals(Party.pParty.playing_time, Party.pParty.last_regenerated);
    }
}
