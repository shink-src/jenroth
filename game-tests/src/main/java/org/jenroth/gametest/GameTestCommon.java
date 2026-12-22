package org.jenroth.gametest;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;

import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.MapId;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Race;
import org.jenroth.engine.objects.Skill;
import org.jenroth.library.geometry.Vec3f;

public final class GameTestCommon {
    public record CharacterPreset(CharacterClass classType, Race race) {}

    private GameTestCommon() {}

    public static void prepareForBattleTest() {
        prepareForBattleTest(List.of(new CharacterPreset(CharacterClass.CLASS_KNIGHT, Race.RACE_GOBLIN)));
    }

    /**
     * Sets up a battle test on Emerald Island:
     * <ul>
     * <li>Moves the party in front of the bridge.
     * <li>Applies wizard's eye.
     * <li>Configures one character per preset (class and race), killing off the rest.
     * <li>Chonks each configured character (level, endurance, bodybuilding) so they don't die in combat.
     * <li>Zeroes out luck on each configured character so that luck rolls don't bump damage dealt to them.
     * </ul>
     *
     * @param presets                       Classes and races of the characters that are going to fight.
     */
    public static void prepareForBattleTest(List<CharacterPreset> presets) {
        assert !presets.isEmpty() && presets.size() <= pParty.pCharacters.length;
        assert engine._currentLoadedMapId == MapId.MAP_EMERALD_ISLAND;

        // Move party in front of the bridge.
        pParty.pos = new Vec3f(12552, 2000, 1);

        // Wizard's eye is handy for debugging.
        Time tomorrow = pParty.GetPlayingTime().plus(Duration.fromDays(1));
        pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_WIZARD_EYE).Apply(tomorrow, Mastery.MASTERY_GRANDMASTER, 30, 0, 0);

        // Apply class & race to the configured chars, portrait & voice follow the race.
        for (int i = 0; i < presets.size(); i++) {
            OeCharacter c = pParty.pCharacters[i];
            c.ChangeClass(presets.get(i).classType());
            c.uCurrentFace = faceForRace(presets.get(i).race());
            c.uPrevFace = c.uCurrentFace;
            c.uVoiceID = c.uCurrentFace;
            c.uPrevVoiceID = c.uCurrentFace;
            c.uSex = c.GetSexByVoice();
        }

        // Kill off characters past the configured set.
        for (int i = presets.size(); i < pParty.pCharacters.length; i++)
            pParty.pCharacters[i].SetCondDeadWithBlockCheck(0);

        // Chonk each configured character so they survive incoming attacks.
        for (int i = 0; i < presets.size(); i++) {
            OeCharacter c = pParty.pCharacters[i];
            c.sLevelModifier = 5000;
            c._stats.set(Attribute.ATTRIBUTE_ENDURANCE, 500);
            c.setSkillValue(Skill.SKILL_BODYBUILDING, new CombinedSkillValue(63, Mastery.MASTERY_GRANDMASTER));
            c.health = c.GetMaxHealth();
            c._stats.set(Attribute.ATTRIBUTE_LUCK, 0); // We don't want luck rolls that decrease damage dealt.
        }
    }

    private static int faceForRace(Race race) {
        return switch (race) {
            case RACE_HUMAN -> 0;
            case RACE_ELF -> 8;
            case RACE_DWARF -> 12;
            case RACE_GOBLIN -> 17; // Default char0 face - keep voice & portrait stable for the no-arg case.
            default -> throw new AssertionError(race);
        };
    }
}
