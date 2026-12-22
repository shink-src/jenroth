package org.jenroth.engine.tables;

import org.jenroth.engine.objects.NpcProfession;

/** Hire price and dialogue texts of an {@link NpcProfession}. */
public class NPCProfessionData {
    public long uHirePrice = 0;
    public String pBenefits = "";
    public String pActionText = "";
    public String pJoinText = "";
    public String pDismissText = "";

    public NPCProfessionData copy() {
        NPCProfessionData result = new NPCProfessionData();
        result.uHirePrice = uHirePrice;
        result.pBenefits = pBenefits;
        result.pActionText = pActionText;
        result.pJoinText = pJoinText;
        result.pDismissText = pDismissText;
        return result;
    }
}
