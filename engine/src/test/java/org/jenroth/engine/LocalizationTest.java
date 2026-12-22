package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.LstrId.LSTR_GRAND_1;
import static org.jenroth.engine.LstrId.LSTR_KNIGHT;
import static org.jenroth.engine.LstrId.LSTR_S_THE_S;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_LUCK;
import static org.jenroth.engine.objects.CharacterClass.CLASS_KNIGHT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Skill.SKILL_STAFF;
import static org.jenroth.engine.objects.Skill.SKILL_SWORD;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.utility.memory.Blob;

class LocalizationTest {
    @Test
    void stringsComeFromTheTextTables() {
        Map<String, String> files = Map.of(
                "global.txt", "header\r\nheader\r\n" + LSTR_KNIGHT.value() + "\tKnight\r\n\r\n"
                        + LSTR_GRAND_1.value() + "\t\"Grand \"\"Master\"\"\"\r\n"
                        + LSTR_S_THE_S.value() + "\t%s the %s\r\n",
                "class.txt", "header\r\nKnight\tFights.\tKnight\r\n",
                "stats.txt", "header\r\n" + "Name\tText\r\n".repeat(6) + "Luck\tLucky.\r\nHit Points\tHealth.\r\n",
                "skilldes.txt", "header\r\nStaff\tA staff.\tn\te\tm\tg\r\nSword\tA sword.\tn2\te2\tm2\tg2\r\n");

        Localization localization = new Localization();
        localization.initialize(filename -> Blob.fromString(files.get(filename)));

        assertEquals("Knight", localization.className(CLASS_KNIGHT));
        assertEquals("Fights.", localization.classDescription(CLASS_KNIGHT));
        assertEquals("Grand \"Master\"", localization.masteryName(MASTERY_GRANDMASTER));
        assertEquals("Lucky.", localization.attributeDescription(ATTRIBUTE_LUCK));
        assertEquals("Health.", localization.hpDescription());
        assertEquals("A staff.", localization.skillDescription(SKILL_STAFF));
        assertEquals("g2", localization.skillDescription(SKILL_SWORD, MASTERY_GRANDMASTER));
        assertEquals("Roderick the Knight", localization.format(LSTR_S_THE_S, "Roderick", "Knight"));
        assertEquals("7M", localization.skillValueShortString(new CombinedSkillValue(7, Mastery.MASTERY_MASTER)));
        assertEquals("", localization.skillValueShortString(CombinedSkillValue.none()));
    }
}
