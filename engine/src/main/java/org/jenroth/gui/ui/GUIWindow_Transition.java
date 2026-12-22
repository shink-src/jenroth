package org.jenroth.gui.ui;

import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.GUIButton.pBtn_YES;
import static org.jenroth.gui.ui.UIDialogue.dialogueBackground;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Ascii;

public class GUIWindow_Transition extends GUIWindow {
    /**
     * All locations which should have a special transfer message:
     * dragon caves, markham, bandit cave, haunted mansion, barrow 7, barrow 9, barrow 10, setag tower,
     * wromthrax cave, toberti, hidden tomb.
     */
    // TODO(Nik-RE-dev): use location enums here.
    private static final String[] specialTransferMessageLocationNames = {
        "mdt12.blv", "d18.blv", "mdt14.blv", "d37.blv",
        "mdk01.blv", "mdt01.blv", "mdr01.blv", "mdt10.blv",
        "mdt09.blv", "mdt15.blv", "mdt11.blv"};

    protected final GraphicsImage _dialogueBackground;
    protected GraphicsImage _transitionIcon;

    public GUIWindow_Transition(WindowType windowType, ScreenType screenType) {
        super(windowType, new Vec2i(0, 0), render.GetRenderDimensions());
        gameTimer.setPaused(true);

        _dialogueBackground = dialogueBackground(pParty.alignment);
        prev_screen_type = current_screen_type;
        current_screen_type = screenType;
    }

    /**
     * @param locationName                  Map file name.
     * @return                              1-based index of the map's special transfer message, 0 if it has none.
     */
    //----- (00444810) --------------------------------------------------------
    static int getSpecialTransferMessageIndex(String locationName) {
        for (int i = 0; i < specialTransferMessageLocationNames.length; ++i)
            if (Ascii.noCaseEquals(locationName, specialTransferMessageLocationNames[i]))
                return i + 1;
        return 0;
    }

    protected void createButtons(String okHint, String cancelHint, UIMessageType confirmMsg, UIMessageType cancelMsg) {
        this.sHint = okHint;

        pBtn_ExitCancel = CreateButton("Transition_No", new Vec2i(556, 445), new Sizei(75, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, cancelMsg, 0, InputAction.INPUT_ACTION_TRANSITION_NO, cancelHint,
                ui_buttdesc2);
        pBtn_YES = CreateButton("Transition_Yes", new Vec2i(476, 445), new Sizei(75, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, confirmMsg, 0, InputAction.INPUT_ACTION_TRANSITION_YES, okHint,
                ui_buttyes2);
        CreateButton(new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]), new Sizei(63, 73),
                ButtonType.BUTTON_TYPE_NORMAL, 0, confirmMsg, 1, InputAction.INPUT_ACTION_INTERACT, okHint);
        CreateButton(new Vec2i(8, 8), new Sizei(460, 344), ButtonType.BUTTON_TYPE_NORMAL, 0, confirmMsg, 1,
                InputAction.INPUT_ACTION_INVALID, okHint);
    }

    @Override
    public void close() {
        current_screen_type = prev_screen_type;
        super.close();
    }
}
