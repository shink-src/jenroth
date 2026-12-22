package org.jenroth.engine.objects;

public record CEnchantment(int statBonus, Skill skillType) {
    public CEnchantment() {
        this(0, Skill.SKILL_INVALID);
    }

    public CEnchantment(int statBonus) {
        this(statBonus, Skill.SKILL_INVALID);
    }
}
