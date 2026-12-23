package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ActorSound implements IntEnum {
    ACTOR_ATTACK_SOUND(0),
    ACTOR_DEATH_SOUND(1),
    ACTOR_PAIN_SOUND(2),
    ACTOR_BORED_SOUND(3);

    public static final ActorSound ACTOR_SOUND_FIRST = ACTOR_ATTACK_SOUND;
    public static final ActorSound ACTOR_SOUND_LAST = ACTOR_BORED_SOUND;

    private final int value;

    ActorSound(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorSound of(int value) {
        return IntEnum.of(ActorSound.class, value);
    }
}
