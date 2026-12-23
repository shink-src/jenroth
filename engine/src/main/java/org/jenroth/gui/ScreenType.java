package org.jenroth.gui;

import org.jenroth.utility.IntEnum;

// TODO(captainurist): check against this:
//  https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Scripts/Core/ConstAndBits.lua#L875
public enum ScreenType implements IntEnum {
    SCREEN_GAME(0),
    SCREEN_MENU(1),
    SCREEN_OPTIONS(2),
    SCREEN_BOOKS(3),
    SCREEN_NPC_DIALOGUE(4),
    SCREEN_REST(5),
    SCREEN_6(6),
    SCREEN_CHARACTERS(7),
    SCREEN_SPELL_BOOK(8),
    SCREEN_CREATORS(9),
    SCREEN_CHEST(10),
    SCREEN_SAVEGAME(11),
    SCREEN_LOADGAME(12),
    SCREEN_HOUSE(13),
    SCREEN_SHOP_INVENTORY(14),
    SCREEN_CHEST_INVENTORY(15),
    SCREEN_VIDEO(16),
    SCREEN_CHANGE_LOCATION(17),
    SCREEN_INPUT_BLV(18),
    SCREEN_BRANCHLESS_NPC_DIALOG(19),
    SCREEN_20(20),
    SCREEN_PARTY_CREATION(21),
    SCREEN_GAMEOVER_WINDOW(22),
    SCREEN_CASTING(23),
    SCREEN_24(24),
    SCREEN_19(25),
    SCREEN_KEYBOARD_OPTIONS(26),
    SCREEN_1B(27),
    SCREEN_VIDEO_OPTIONS(28),

    SCREEN_63(99),
    SCREEN_64(100),
    SCREEN_67(103),
    SCREEN_QUICK_REFERENCE(104),

    SCREEN_DEBUG(999);

    private final int value;

    ScreenType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ScreenType of(int value) {
        return IntEnum.of(ScreenType.class, value);
    }
}
