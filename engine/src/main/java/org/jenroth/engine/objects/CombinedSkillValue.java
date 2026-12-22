package org.jenroth.engine.objects;

/**
 * Simple POD-like class for storing full skill value (level and mastery).
 */
public record CombinedSkillValue(int level, Mastery mastery) {
    /** A skill level and mastery pair that may be invalid. */
    public record LevelAndMastery(int level, Mastery mastery) {}

    public CombinedSkillValue {
        assert isValid(level, mastery);
    }

    public CombinedSkillValue() {
        this(0, Mastery.MASTERY_NONE);
    }

    /**
     * @param level                     Skill level to check.
     * @param mastery                   Skill mastery to check.
     * @return                          Whether the provided skill-mastery pair is valid. Note that
     *                                  {@code CombinedSkillValue} constructor asserts on invalid skill-mastery pairs.
     */
    public static boolean isValid(int level, Mastery mastery) {
        if (level < 0 || level > 63) // TODO(captainurist): should probably be 60, the highest level in skills_max_level.
            return false;

        if ((level == 0) == (mastery != Mastery.MASTERY_NONE))
            return false;

        return true;
    }

    public static CombinedSkillValue none() {
        return new CombinedSkillValue();
    }

    public static CombinedSkillValue novice() {
        return novice(1);
    }

    public static CombinedSkillValue novice(int level) {
        return new CombinedSkillValue(level, Mastery.MASTERY_NOVICE);
    }

    public static CombinedSkillValue increaseLevel(CombinedSkillValue current) {
        assert !current.equals(none());
        return new CombinedSkillValue(current.level() + 1, current.mastery());
    }

    public static CombinedSkillValue increaseMastery(CombinedSkillValue current, Mastery newMastery) {
        assert !current.equals(none());
        assert newMastery.value() == current.mastery().value() + 1;
        return new CombinedSkillValue(current.level(), newMastery);
    }

    public static CombinedSkillValue fromJoined(int joinedValue) {
        LevelAndMastery pair = fromJoinedUnchecked(joinedValue);
        return new CombinedSkillValue(pair.level(), pair.mastery());
    }

    public static LevelAndMastery fromJoinedUnchecked(int joinedValue) {
        // Skill encodes level and mastery where first 0x3F are for skill level and 0x1C0 bits are for skill mastery.
        // So max possible stored skill level is 63.
        int level = joinedValue & 0x3F;

        Mastery mastery;
        if ((joinedValue & 0x100) != 0) {
            mastery = Mastery.MASTERY_GRANDMASTER;
        } else if ((joinedValue & 0x80) != 0) {
            mastery = Mastery.MASTERY_MASTER;
        } else if ((joinedValue & 0x40) != 0) {
            mastery = Mastery.MASTERY_EXPERT;
        } else if (level != 0) {
            mastery = Mastery.MASTERY_NOVICE;
        } else {
            mastery = Mastery.MASTERY_NONE;
        }

        return new LevelAndMastery(level, mastery);
    }

    /**
     * @return                          Binary representation of a skill-mastery pair, as it was originally stored
     *                                  in M&amp;M data structures.
     */
    public int joined() {
        int result = level;

        if (mastery == Mastery.MASTERY_EXPERT) {
            result |= 0x40;
        } else if (mastery == Mastery.MASTERY_MASTER) {
            result |= 0x80;
        } else if (mastery == Mastery.MASTERY_GRANDMASTER) {
            result |= 0x100;
        }

        return result;
    }

    /** True for any value other than {@link #none()}. */
    public boolean exists() {
        return level > 0;
    }
}
