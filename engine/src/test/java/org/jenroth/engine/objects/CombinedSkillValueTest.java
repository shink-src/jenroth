package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CombinedSkillValueTest {
    @Test
    void joinedRoundTrip() {
        for (Mastery mastery : new Mastery[] {Mastery.MASTERY_NOVICE, Mastery.MASTERY_EXPERT, Mastery.MASTERY_MASTER,
                Mastery.MASTERY_GRANDMASTER}) {
            CombinedSkillValue value = new CombinedSkillValue(63, mastery);
            assertEquals(value, CombinedSkillValue.fromJoined(value.joined()));
        }
        assertEquals(CombinedSkillValue.none(), CombinedSkillValue.fromJoined(0));
        assertEquals(0x105, new CombinedSkillValue(5, Mastery.MASTERY_GRANDMASTER).joined());
    }
}
