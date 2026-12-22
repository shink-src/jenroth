package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.objects.CharacterClass.CLASS_KNIGHT;
import static org.jenroth.engine.objects.CharacterClass.CLASS_LICH;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_MASTER;
import static org.jenroth.engine.objects.PortraitId.PORTRAIT_47;
import static org.jenroth.engine.objects.PortraitId.PORTRAIT_53;
import static org.jenroth.engine.objects.PortraitId.PORTRAIT_INVALID;
import static org.jenroth.engine.objects.Skill.SKILL_DARK;
import static org.jenroth.engine.objects.Skill.SKILL_SWORD;
import static org.jenroth.engine.objects.SpeechId.SPEECH_KILL_STRONG_ENEMY;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.objects.PortraitId;

class Mm7_dataTest {
    @Test
    void tablesAreComplete() {
        // The tables check on class initialization that every key is given exactly once.
        assertEquals(MASTERY_MASTER, Mm7_data.skillMaxMasteryPerClass.get(CLASS_KNIGHT).get(SKILL_SWORD));
        assertEquals(MASTERY_GRANDMASTER, Mm7_data.skillMaxMasteryPerClass.get(CLASS_LICH).get(SKILL_DARK));
        assertArrayEquals(
                new PortraitId[] {PORTRAIT_47, PORTRAIT_53, PORTRAIT_INVALID, PORTRAIT_INVALID, PORTRAIT_INVALID},
                Mm7_data.portraitVariants.get(SPEECH_KILL_STRONG_ENEMY));
    }
}
