package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Party.getTravelTime;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_POS_X;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_WIDTH;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

public class GUIWindow_Travel extends GUIWindow_Transition {
    public GUIWindow_Travel() {
        super(WindowType.WINDOW_TRAVEL, ScreenType.SCREEN_CHANGE_LOCATION);
        _transitionIcon = assets.getIcon("outside");

        String hint;
        if (engine._currentLoadedMapId != MapId.MAP_INVALID) {
            hint = localization.format(LstrId.LSTR_LEAVE_S, pMapTable.pInfos.get(engine._currentLoadedMapId).name);
        } else {
            hint = localization.str(LstrId.LSTR_EXIT_DIALOGUE);
        }

        createButtons(hint, localization.str(LstrId.LSTR_STAY_IN_THIS_AREA), UIMessageType.UIMSG_OnTravelByFoot,
                UIMessageType.UIMSG_CancelTravelByFoot);
    }

    @Override
    public void Update() {
        MapId destinationMap = pOutdoor.getTravelDestination((int) pParty.pos.x(), (int) pParty.pos.y()).map();

        render.DrawQuad2D(_dialogueBackground, new Vec2i(477, 0));
        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));
        render.DrawQuad2D(_transitionIcon, new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]));
        render.DrawQuad2D(dialogue_ui_x_x_u, new Vec2i(556, 451));
        render.DrawQuad2D(dialogue_ui_x_ok_u, new Vec2i(476, 451));
        if (destinationMap != MapId.MAP_INVALID) {
            String destinationName = pMapTable.pInfos.get(destinationMap).name;
            Recti frame = pPrimaryWindow.frameRect;
            Recti titleWindow = new Recti(493, frame.y(), 126, frame.h());
            DrawTitleText(assets.pFontCreate, 0, 4, colorTable.White, destinationName, 3, titleWindow);
            Recti textWindow = new Recti(SIDE_TEXT_BOX_POS_X, frame.y(), SIDE_TEXT_BOX_WIDTH, frame.h());

            String str;
            if (getTravelTime() == 1) {
                str = localization.format(LstrId.LSTR_IT_WILL_TAKE_D_DAY_TO_CROSS_TO_S, 1, destinationName);
            } else {
                str = localization.format(LstrId.LSTR_IT_WILL_TAKE_D_DAYS_TO_TRAVEL_TO_S, getTravelTime(),
                        destinationName);
            }
            str += "\n \n";
            str += localization.format(LstrId.LSTR_DO_YOU_WISH_TO_LEAVE_S_1,
                    pMapTable.pInfos.get(engine._currentLoadedMapId).name);

            DrawTitleText(assets.pFontCreate, 0,
                    (212 - assets.pFontCreate.CalcTextHeight(str, textWindow.w(), 0)) / 2 + 101, colorTable.White, str,
                    3, textWindow);
        }
    }
}
