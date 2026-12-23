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

class EngineRegenerationTest {
    private Engine savedEngine;
    private Party savedParty;
    private NPCStats savedNpcStats;

    @BeforeEach
    void setUp() {
        savedNpcStats = NPCStats.pNPCStats;
        savedEngine = Engine.engine;
        savedParty = Party.pParty;
        Engine.engine = new Engine(new GameConfig());
        Party.pParty = new Party();
        NPCStats.pNPCStats = new NPCStats();
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = savedNpcStats;
        Party.pParty = savedParty;
        Engine.engine = savedEngine;
    }

    @Test
    void flyingDrainsOneManaPerFiveMinuteMarkPassed() {
        Time start = new Time().plus(Duration.fromMinutes(1));
        Party.pParty.last_regenerated = start;
        Party.pParty.playing_time = start.plus(Duration.fromMinutes(16));
        Party.pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY)
                .apply(start.plus(Duration.fromHours(1)), Mastery.MASTERY_MASTER, 1, 0, 2);
        Party.pParty.bFlying = 1;
        Party.pParty.pCharacters[2].mana = 10;

        Engine.regeneratePartyHealthMana();

        assertEquals(7, Party.pParty.pCharacters[2].mana); // Marks at 5, 10 and 15 minutes.
        assertEquals(Party.pParty.playing_time, Party.pParty.last_regenerated);
    }
}
