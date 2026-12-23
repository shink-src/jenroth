package org.jenroth.gui.ui;

import org.jenroth.utility.IntEnum;

public enum HouseSoundType implements IntEnum {
    HOUSE_SOUND_GENERAL_GREETING(1),
    HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD(2),

    HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY(3),
    HOUSE_SOUND_SHOP_GOODBYE_POLITE(4);

    public static final HouseSoundType HOUSE_SOUND_SHOP_GOODBYE_RUDE = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_ALCHEMY_SHOP_GOODBYE_REGULAR = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_ALCHEMY_SHOP_GOODBYE_BOUGHT = HOUSE_SOUND_SHOP_GOODBYE_POLITE;
    public static final HouseSoundType HOUSE_SOUND_TEMPLE_GOODBYE = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_BANK_GOODBYE = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_TAVERN_RENT_ROOM = HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD;
    public static final HouseSoundType HOUSE_SOUND_TAVERN_BUY_FOOD = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_TAVERN_NOT_ENOUGH_GOLD = HOUSE_SOUND_SHOP_GOODBYE_POLITE;
    public static final HouseSoundType HOUSE_SOUND_TRAINING_TRAIN = HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD;
    public static final HouseSoundType HOUSE_SOUND_TRAINING_CANT_TRAIN = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;
    public static final HouseSoundType HOUSE_SOUND_TRAINING_NOT_ENOUGH_GOLD = HOUSE_SOUND_SHOP_GOODBYE_POLITE;
    public static final HouseSoundType HOUSE_SOUND_TRANSPORT_TRAVEL = HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD;
    public static final HouseSoundType HOUSE_SOUND_TRANSPORT_NOT_ENOUGH_GOLD = HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY;

    private final int value;

    HouseSoundType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static HouseSoundType of(int value) {
        return IntEnum.of(HouseSoundType.class, value);
    }
}
