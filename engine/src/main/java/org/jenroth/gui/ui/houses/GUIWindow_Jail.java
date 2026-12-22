package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.library.geometry.Recti;

public class GUIWindow_Jail extends GUIWindow_House {
    public GUIWindow_Jail(HouseId houseId) {
        super(houseId);
    }

    @Override
    public void houseSpecificDialogue() {
        Recti jail_window = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);
        String text = localization.str(LstrId.LSTR_FOR_YOUR_NUMEROUS_CRIMES_AND_EVIL_DEEDS);
        int vertMargin = (310 - assets.pFontArrus.CalcTextHeight(text, jail_window.w(), 0)) / 2 + 18;
        DrawTitleText(assets.pFontArrus, 0, vertMargin, colorTable.PaleCanary, text, 3, jail_window);
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
    }
}
