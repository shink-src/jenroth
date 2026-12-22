package org.jenroth.gui.ui;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.Party;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UIPartyCreationTest {
    // Party creation is complete once every character has four skills, and attributes are bought from a shared pool.

    private Party savedParty;

    @BeforeEach
    void setUp() {
        savedParty = Party.pParty;
        Party.pParty = new Party();
    }

    @AfterEach
    void tearDown() {
        Party.pParty = savedParty;
    }

    @Test
    void everyCharacterNeedsExactlyFourSkills() {
        for (OeCharacter character : Party.pParty.pCharacters) {
            character.pActiveSkills.fill(CombinedSkillValue.none());
            for (Skill skill : List.of(Skill.SKILL_STAFF, Skill.SKILL_SWORD, Skill.SKILL_DAGGER, Skill.SKILL_AXE))
                character.pActiveSkills.set(skill, CombinedSkillValue.novice());
        }
        assertTrue(UIPartyCreation.PlayerCreation_Choose4Skills());

        OeCharacter last = Party.pParty.pCharacters[3];
        last.pActiveSkills.set(Skill.SKILL_BOW, CombinedSkillValue.novice());
        assertFalse(UIPartyCreation.PlayerCreation_Choose4Skills());

        last.pActiveSkills.set(Skill.SKILL_BOW, CombinedSkillValue.none());
        last.pActiveSkills.set(Skill.SKILL_AXE, CombinedSkillValue.none());
        assertFalse(UIPartyCreation.PlayerCreation_Choose4Skills());
    }

    @Test
    void attributePointsComeFromASharedPool() {
        OeCharacter human = Party.pParty.pCharacters[0];
        OeCharacter dwarf = Party.pParty.pCharacters[1];
        dwarf.uCurrentFace = 12;
        for (OeCharacter character : Party.pParty.pCharacters)
            character.SetInitialStats();
        assertEquals(50, OeCharacter.CharacterCreation_GetUnspentAttributePointCount());

        human.IncreaseAttribute(Attribute.ATTRIBUTE_MIGHT);
        assertEquals(49, OeCharacter.CharacterCreation_GetUnspentAttributePointCount());

        dwarf.IncreaseAttribute(Attribute.ATTRIBUTE_SPEED); // Costs double for dwarves.
        assertEquals(47, OeCharacter.CharacterCreation_GetUnspentAttributePointCount());

        human.DecreaseAttribute(Attribute.ATTRIBUTE_MIGHT);
        human.DecreaseAttribute(Attribute.ATTRIBUTE_MIGHT);
        assertEquals(49, OeCharacter.CharacterCreation_GetUnspentAttributePointCount());
    }
}
