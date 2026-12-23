package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum SkillAffinity implements IntEnum {
    SKILL_AFFINITY_DENIED(0),
    SKILL_AFFINITY_AVAILABLE(1),
    SKILL_AFFINITY_PRIMARY(2);

    private final int value;

    SkillAffinity(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SkillAffinity of(int value) {
        return IntEnum.of(SkillAffinity.class, value);
    }
}
