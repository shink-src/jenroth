package org.jenroth.engine.tables;

import static org.jenroth.utility.string.Transformations.unquote;

import java.util.List;

import org.jenroth.engine.objects.MerchantPhrase;
import org.jenroth.engine.objects.NPCEnumFunctions;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.memory.Blob;

public final class MerchantTable {
    public static final IndexedArray<MerchantPhrase, String> pMerchantsBuyPhrases = phrases();
    public static final IndexedArray<MerchantPhrase, String> pMerchantsSellPhrases = phrases();
    public static final IndexedArray<MerchantPhrase, String> pMerchantsRepairPhrases = phrases();
    public static final IndexedArray<MerchantPhrase, String> pMerchantsIdentifyPhrases = phrases();

    private static IndexedArray<MerchantPhrase, String> phrases() {
        return IndexedArray.filled(
                Segment.of(MerchantPhrase.MERCHANT_PHRASE_FIRST, MerchantPhrase.MERCHANT_PHRASE_LAST), () -> "");
    }

    /**
     * @offset 0x476590
     */
    public static void initializeMerchants(Blob merchants) {
        // merchant.txt table structure: phrase (localized, not used) | buy (localized) | sell (localized) |
        //                               repair (localized) | identify (localized).
        List<String> lines = TableText.dataLines(merchants, 1);
        Segment<MerchantPhrase> phrases = NPCEnumFunctions.allMerchantPhrases();
        for (int line = 0; line < Math.min(lines.size(), phrases.size()); line++) {
            String[] tokens = TableText.cells(lines.get(line), 5);
            MerchantPhrase i = phrases.get(line);
            pMerchantsBuyPhrases.set(i, unquote(tokens[1]));
            pMerchantsSellPhrases.set(i, unquote(tokens[2]));
            pMerchantsRepairPhrases.set(i, unquote(tokens[3]));
            pMerchantsIdentifyPhrases.set(i, unquote(tokens[4]));
        }
    }

    private MerchantTable() {
    }
}
