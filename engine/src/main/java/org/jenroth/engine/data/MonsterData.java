package org.jenroth.engine.data;

import static org.jenroth.engine.objects.ActorAnimation.ANIM_First;
import static org.jenroth.engine.objects.ActorAnimation.ANIM_Last;
import static org.jenroth.engine.objects.ActorSound.ACTOR_SOUND_FIRST;
import static org.jenroth.engine.objects.ActorSound.ACTOR_SOUND_LAST;

import org.jenroth.engine.objects.ActorAnimation;
import org.jenroth.engine.objects.ActorSound;
import org.jenroth.library.color.Color;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

/**
 * Size, speed, tint, sounds and sprites of a monster, a row of {@code dmonlist.bin} indexed by {@code MonsterId}. Its
 * stats from {@code monsters.txt} are in {@code MonsterInfo}.
 */
public final class MonsterData {
    public int monsterHeight = 0;
    public int monsterRadius = 0;
    public int movementSpeed = 0;
    public short toHitRadius = 0;
    public Color tintColor = new Color();
    public final IndexedArray<ActorSound, SoundId> soundSampleIds =
            IndexedArray.filled(Segment.of(ACTOR_SOUND_FIRST, ACTOR_SOUND_LAST), () -> SoundId.SOUND_Invalid);
    public String internalMonsterName = ""; // Internal monster name, e.g. "Angel A".
    public final IndexedArray<ActorAnimation, String> spriteNames =
            IndexedArray.filled(Segment.of(ANIM_First, ANIM_Last), () -> "");
}
