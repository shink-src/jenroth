package org.jenroth.engine.objects;

import org.jenroth.utility.Segment;

public final class NPCEnumFunctions {
    private NPCEnumFunctions() {
    }

    public static Segment<MerchantPhrase> allMerchantPhrases() {
        return Segment.of(MerchantPhrase.MERCHANT_PHRASE_NOT_ENOUGH_GOLD, MerchantPhrase.MERCAHNT_PHRASE_STOLEN_ITEM);
    }

    public static Segment<NpcProfession> allNpcProfessions() {
        return Segment.of(NpcProfession.NPC_PROFESSION_FIRST, NpcProfession.NPC_PROFESSION_LAST);
    }
}
