package org.jenroth.engine.objects;

import org.jenroth.core.time.Time;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class CharacterConditions {
    /** Game time when condition has started. Zero means that the character doesn't have a condition. */
    private final IndexedArray<Condition, Time> times =
            IndexedArray.filled(Segment.of(Condition.CONDITION_FIRST, Condition.CONDITION_LAST), Time::new);

    public boolean has(Condition condition) {
        return times.get(condition).isValid();
    }

    public boolean hasAny(Condition... conditions) {
        for (Condition condition : conditions)
            if (has(condition))
                return true;
        return false;
    }

    public boolean hasNone(Condition... conditions) {
        return !hasAny(conditions);
    }

    public void reset(Condition condition) {
        times.set(condition, new Time());
    }

    public void resetAll() {
        times.fill(new Time());
    }

    public void set(Condition condition, Time time) {
        times.set(condition, time);
    }

    public Time get(Condition condition) {
        return times.get(condition);
    }

    public CharacterConditions copy() {
        CharacterConditions result = new CharacterConditions();
        for (Condition condition : times.indices())
            result.times.set(condition, times.get(condition));
        return result;
    }
}
