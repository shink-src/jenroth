package org.jenroth.gui;

import org.jenroth.utility.IntEnum;

public enum MenuType implements IntEnum {
    MENU_MAIN(0),
    MENU_NEWGAME(1),
    MENU_CREDITS(2),
    MENU_SAVELOAD(3),
    MENU_EXIT_GAME(4),
    MENU_5(5),
    MENU_CREATEPARTY(6),
    MENU_NAMEPANELESC(7),
    MENU_CREDITSPROC(8),
    MENU_LoadingProcInMainMenu(9),
    MENU_DebugBLVLevel(10), // Was used to open a debug blv level in vanilla, not used in OE.
    MENU_CREDITSCLOSE(11),
    MENU_MMT_MAIN_MENU(12),
    MENU_NONE(-1);

    private final int value;

    MenuType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MenuType of(int value) {
        return IntEnum.of(MenuType.class, value);
    }
}
