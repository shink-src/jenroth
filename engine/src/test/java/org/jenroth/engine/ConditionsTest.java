package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.objects.Condition.CONDITION_DEAD;
import static org.jenroth.engine.objects.Condition.CONDITION_PETRIFIED;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.spells.SpellBuff;

class ConditionsTest {
    private Party _savedParty;

    @BeforeEach
    void setUp() {
        _savedParty = Party.pParty;
        Party.pParty = new Party();
    }

    @AfterEach
    void tearDown() {
        Party.pParty = _savedParty;
        Engine.engine = null;
    }

    @Test
    void protectionFromMagicSpendsAChargePerBlockAndNeedsGmAgainstDeath() {
        SpellBuff buff = Party.pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC);
        buff.Apply(Time.fromHours(1).plus(Duration.fromDays(1)), Mastery.MASTERY_MASTER, 1, 0, 0);

        assertFalse(Conditions.blockCondition(Party.pParty.pCharacters[0], CONDITION_DEAD));
        assertTrue(Conditions.blockCondition(Party.pParty.pCharacters[0], CONDITION_PETRIFIED));
        assertFalse(buff.Active()); // The only charge is gone.
    }

    @Test
    void importancyFollowsConfig() {
        Engine.engine = new Engine(new GameConfig());

        Engine.engine.config.gameplay.AlternativeConditionPriorities.setValue(false);
        assertEquals(CONDITION_PETRIFIED, Conditions.conditionImportancyTable().get(1));

        Engine.engine.config.gameplay.AlternativeConditionPriorities.setValue(true);
        assertEquals(CONDITION_DEAD, Conditions.conditionImportancyTable().get(1));
    }
}
