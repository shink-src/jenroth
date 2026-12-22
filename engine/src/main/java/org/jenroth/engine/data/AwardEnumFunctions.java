package org.jenroth.engine.data;

import org.jenroth.utility.Segment;

public final class AwardEnumFunctions {
    private AwardEnumFunctions() {
    }

    public static Segment<AwardId> allAwards() {
        return Segment.of(AwardId.AWARD_FIRST, AwardId.AWARD_LAST, AwardId::of);
    }
}
