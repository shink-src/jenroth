package org.jenroth.library.random;

import java.util.List;

import org.jenroth.utility.Segment;

/**
 * Random number generator interface.
 *
 * <p>Note that the methods of this class are NOT thread-safe.
 */
public abstract class RandomEngine {
    /** @return                             Random floating point number in range {@code [0, 1)}. */
    public abstract float randomFloat();

    /**
     * @param hi                            Upper bound for the result. Must be greater than zero.
     * @return                              Random number in range {@code [0, hi)}.
     */
    public abstract int random(int hi);

    /**
     * Note that this method is mainly for debugging, implementation is not required to be efficient.
     *
     * @param hi                            Upper bound for the result. Must be greater than zero.
     * @return                              Random number that the next call to {@code random(hi)} will return.
     */
    public abstract int peek(int hi);

    /**
     * Reinitializes this random engine with the provided seed value. Passing {@code 0} should be equivalent to
     * reconstructing the object.
     *
     * @param seed                          Random seed.
     */
    public abstract void seed(int seed);

    /**
     * @param min                           Minimal result value.
     * @param max                           Maximal result value. Must be greater or equal to {@code min}.
     * @return                              Random number in closed interval {@code [min, max]}. Note that both
     *                                      {@code min} and {@code max} are included in the interval.
     */
    public final int randomInSegment(int min, int max) {
        assert max >= min;

        return min + random(max - min + 1);
    }

    /**
     * {@code offset 0x00452B2E}
     *
     * @param count                         Number of dice to throw.
     * @param faces                         Number of faces on each die.
     * @return                              Result of throwing the dice.
     */
    public final int randomDice(int count, int faces) {
        assert count >= 0 && faces >= 0;

        if (count == 0 || faces == 0)
            return 0;

        int result = 0;
        for (int i = 0; i < count; i++)
            result += 1 + random(faces);
        return result;
    }

    /** @return                             Random binary value. */
    public final boolean randomBool() {
        return random(2) != 0;
    }

    /**
     * @param range                         Random access range.
     * @return                              Random element from the provided range.
     */
    public final <T> T randomSample(List<T> range) {
        assert !range.isEmpty();

        return range.get(random(range.size()));
    }

    /** Same as {@link #randomSample(List)}, for arrays and for the elements listed as arguments. */
    @SafeVarargs
    public final <T> T randomSample(T... range) {
        assert range.length > 0;

        return range[random(range.length)];
    }

    /** Same as {@link #randomSample(List)}, for int arrays. */
    public final int randomSample(int[] range) {
        assert range.length > 0;

        return range[random(range.length)];
    }

    /** Same as {@link #randomSample(List)}, for segments. */
    public final <T> T randomSample(Segment<T> range) {
        assert !range.isEmpty();

        return range.get(random(range.size()));
    }
}
