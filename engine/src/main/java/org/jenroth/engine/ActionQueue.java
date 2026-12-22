package org.jenroth.engine;

import static org.jenroth.engine.PartyAction.PARTY_INVALID;

import java.util.Arrays;

public class ActionQueue {
    public int uNumActions = 0;
    public PartyAction[] pActions = new PartyAction[30];

    public ActionQueue() {
        Arrays.fill(pActions, PARTY_INVALID);
    }

    //----- (004760C1) --------------------------------------------------------
    public void Add(PartyAction action) {
        if (uNumActions < 30)
            pActions[uNumActions++] = action;
    }

    // inlined
    //----- (mm6c::0045BE90) --------------------------------------------------
    public void Reset() {
        uNumActions = 0;
    }

    //----- (004760D5) --------------------------------------------------------
    public PartyAction Next() {
        if (uNumActions == 0)
            return PARTY_INVALID;

        PartyAction result = pActions[0];
        for (int i = 0; i < uNumActions - 1; ++i)
            pActions[i] = pActions[i + 1];
        --uNumActions;

        return result;
    }
}
