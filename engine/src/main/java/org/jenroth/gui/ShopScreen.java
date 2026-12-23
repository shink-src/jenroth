package org.jenroth.gui;

import org.jenroth.utility.IntEnum;

public enum ShopScreen implements IntEnum {
    SHOP_SCREEN_INVALID(0),
    SHOP_SCREEN_BUY(2),
    SHOP_SCREEN_SELL(3),
    SHOP_SCREEN_IDENTIFY(4),
    SHOP_SCREEN_REPAIR(5),
    SHOP_SCREEN_SELL_FOR_CHEAP(6); // Sell for half the price, was used in MM6 general store, not used in MM7.

    private final int value;

    ShopScreen(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ShopScreen of(int value) {
        return IntEnum.of(ShopScreen.class, value);
    }
}
