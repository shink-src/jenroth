package org.jenroth.engine.spells;

import static org.jenroth.engine.objects.Mastery.*;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public class SpellData {
    public final IndexedArray<Mastery, Integer> mana_per_skill =
            IndexedArray.filled(Segment.of(MASTERY_FIRST, MASTERY_LAST), () -> 0);
    public final IndexedArray<Mastery, Duration> recovery_per_skill =
            IndexedArray.filled(Segment.of(MASTERY_FIRST, MASTERY_LAST), Duration::new);
    public byte baseDamage = 0;
    public byte bonusSkillDamage = 0;
    public Flags<SpellFlag> flags = Flags.none();
    public Mastery skillMastery = MASTERY_NONE;

    public SpellData() {
        this(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, Flags.none(), MASTERY_NONE);
    }

    public SpellData(int inNormalMana, int inExpertLevelMana, int inMasterLevelMana, int inMagisterLevelMana,
                     int inNormalLevelRecovery, int inExpertLevelRecovery, int inMasterLevelRecovery,
                     int inMagisterLevelRecovery, int inBaseDamage, int inBonusSkillDamage, Flags<SpellFlag> inFlags,
                     Mastery inSkillMastery) {
        mana_per_skill.set(MASTERY_NOVICE, inNormalMana);
        mana_per_skill.set(MASTERY_EXPERT, inExpertLevelMana);
        mana_per_skill.set(MASTERY_MASTER, inMasterLevelMana);
        mana_per_skill.set(MASTERY_GRANDMASTER, inMagisterLevelMana);
        recovery_per_skill.set(MASTERY_NOVICE, Duration.fromTicks(inNormalLevelRecovery));
        recovery_per_skill.set(MASTERY_EXPERT, Duration.fromTicks(inExpertLevelRecovery));
        recovery_per_skill.set(MASTERY_MASTER, Duration.fromTicks(inMasterLevelRecovery));
        recovery_per_skill.set(MASTERY_GRANDMASTER, Duration.fromTicks(inMagisterLevelRecovery));
        baseDamage = (byte) inBaseDamage;
        bonusSkillDamage = (byte) inBonusSkillDamage;
        flags = inFlags;
        skillMastery = inSkillMastery;
    }
}
