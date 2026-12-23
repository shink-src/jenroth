package org.jenroth.gui;

import org.jenroth.engine.objects.Skill;

public final class GUIDialogues {
    private GUIDialogues() {
    }

    public static boolean isSkillLearningDialogue(DialogueId type) {
        return type.value() >= DialogueId.DIALOGUE_LEARN_FIRST.value()
                && type.value() <= DialogueId.DIALOGUE_LEARN_LAST.value();
    }

    public static Skill getLearningDialogueSkill(DialogueId type) {
        assert isSkillLearningDialogue(type);
        return Skill.of(type.value() - DialogueId.DIALOGUE_LEARN_STAFF.value() + Skill.SKILL_STAFF.value());
    }
}
