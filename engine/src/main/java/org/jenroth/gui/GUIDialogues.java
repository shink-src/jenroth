package org.jenroth.gui;

import org.jenroth.engine.objects.Skill;

public final class GUIDialogues {
    private GUIDialogues() {
    }

    public static boolean IsSkillLearningDialogue(DialogueId type) {
        return type.value() >= DialogueId.DIALOGUE_LEARN_FIRST.value()
                && type.value() <= DialogueId.DIALOGUE_LEARN_LAST.value();
    }

    public static Skill GetLearningDialogueSkill(DialogueId type) {
        assert IsSkillLearningDialogue(type);
        return Skill.of(type.value() - DialogueId.DIALOGUE_LEARN_STAFF.value() + Skill.SKILL_STAFF.value());
    }
}
