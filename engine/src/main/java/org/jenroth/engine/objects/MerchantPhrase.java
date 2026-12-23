package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Phrase IDs for phrases displayed in shops when hovering over items.
 *
 * IDs work for selling, buying, repairing and identifying items.
 */
public enum MerchantPhrase implements IntEnum {
    MERCHANT_PHRASE_NOT_ENOUGH_GOLD(0), // Not used at the moment.
    MERCHANT_PHRASE_PRICE(1), // When hovering over an item w/o a merchant skill.
    MERCHANT_PHRASE_PRICE_HAGGLE(2), // When hovering over an item while having a merchant skill.
    MERCHANT_PHRASE_PRICE_HAGGLE_TO_ACTUAL_PRICE(3), // When hovering over an item while having a merchant skill
    // that reduces the price of an item to its actual price.
    MERCHANT_PHRASE_INCOMPATIBLE_ITEM(4), // When hovering over an incompatible item, e.g. a weapon at an armor shop.
    MERCHANT_PHRASE_INVALID_ACTION(5), // When hovering over an item that you cannot perform any action on,
    // e.g. repairing a non-broken item, or selling a quest item.
    MERCAHNT_PHRASE_STOLEN_ITEM(6); // When hovering over a stolen item.

    public static final MerchantPhrase MERCHANT_PHRASE_FIRST = MERCHANT_PHRASE_NOT_ENOUGH_GOLD;
    public static final MerchantPhrase MERCHANT_PHRASE_LAST = MERCAHNT_PHRASE_STOLEN_ITEM;

    private final int value;

    MerchantPhrase(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MerchantPhrase of(int value) {
        return IntEnum.of(MerchantPhrase.class, value);
    }
}
