package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.pHouse_ExitPictures;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.TransitionTable.pTransitionStrings;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_POS_X;
import static org.jenroth.gui.ui.UIHouses.SIDE_TEXT_BOX_WIDTH;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.media.MPlayer.pMovie_Track;

import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.evt.EvtContinuation;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

public class GUIWindow_IndoorEntryExit extends GUIWindow_Transition {
    public String _mapName = "";
    public int _transitionStringId = 0;

    private final MapDestination _destination;
    private final EvtContinuation _continuation;

    //----- (00444839) --------------------------------------------------------
    public GUIWindow_IndoorEntryExit(HouseId transitionHouse, int exitPicId, MapDestination destination,
                                     String locationName, EvtContinuation continuation) {
        super(WindowType.WINDOW_INDOOR_ENTRY_EXIT, ScreenType.SCREEN_INPUT_BLV);
        _destination = destination;
        _continuation = continuation;

        String hint = "";

        _transitionStringId = transitionHouse.value(); // TODO(Nik-RE-dev): is this correct?

        _mapName = locationName;

        _transitionIcon = assets.getIcon(pHouse_ExitPictures[exitPicId]);

        // animation or special transfer message
        if (!transitionHouse.equals(HouseId.HOUSE_INVALID) || getSpecialTransferMessageIndex(locationName) != 0) {
            // TODO(Nik-RE-dev): if message is special then no video when entering indoor?
            if (getSpecialTransferMessageIndex(locationName) == 0)
                deps.openAnimatedRoomMovie(houseTable.get(transitionHouse).uAnimationID);

            String destMap = locationName;
            if (!locationName.isEmpty() && locationName.charAt(0) == '0')
                destMap = pMapTable.pInfos.get(engine._currentLoadedMapId).fileName;
            if (pMapTable.GetMapInfo(destMap) != MapId.MAP_INVALID) {
                hint = localization.format(LstrId.LSTR_ENTER_S,
                        pMapTable.pInfos.get(pMapTable.GetMapInfo(destMap)).name);
            } else {
                hint = localization.str(LstrId.LSTR_EXIT_DIALOGUE);
                playGreeting(transitionHouse);
            }
            reactToLeavingDungeon();
            if (getSpecialTransferMessageIndex(locationName) != 0)
                _transitionStringId = getSpecialTransferMessageIndex(locationName);
        } else { // transfer to outdoors - no special message
            if (engine._currentLoadedMapId != MapId.MAP_INVALID) {
                hint = localization.format(LstrId.LSTR_LEAVE_S,
                        pMapTable.pInfos.get(engine._currentLoadedMapId).name);
            } else {
                hint = localization.str(LstrId.LSTR_EXIT_DIALOGUE);
            }
            playGreeting(transitionHouse);
            reactToLeavingDungeon();
        }

        createButtons(hint, localization.str(LstrId.LSTR_CANCEL), UIMessageType.UIMSG_OnIndoorEntryExit,
                UIMessageType.UIMSG_CancelIndoorEntryExit);
    }

    /**
     * @return                              Where the party goes if the player confirms.
     */
    public MapDestination destination() {
        return _destination;
    }

    /**
     * @return                              Event paused on this dialogue, to resume if the party stays where it is.
     */
    public EvtContinuation continuation() {
        return _continuation;
    }

    @Override
    public void Update() {
        render.DrawQuad2D(_dialogueBackground, new Vec2i(477, 0));
        render.DrawQuad2D(UIGame.game_ui_evtnpc,
                new Vec2i(pNPCPortraits_x[0][0] - 4, pNPCPortraits_y[0][0] - 4));
        render.DrawQuad2D(_transitionIcon, new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]));
        render.DrawQuad2D(game_ui_right_panel_frame, new Vec2i(468, 0));
        render.DrawQuad2D(dialogue_ui_x_x_u, new Vec2i(556, 451));
        render.DrawQuad2D(dialogue_ui_x_ok_u, new Vec2i(476, 451));

        MapId mapId = engine._currentLoadedMapId;
        if (pMovie_Track != null || getSpecialTransferMessageIndex(_mapName) != 0)
            mapId = pMapTable.GetMapInfo(_mapName);

        Recti frame = pPrimaryWindow.frameRect;
        Recti titleWindow = new Recti(493, frame.y(), 126, frame.h());
        DrawTitleText(assets.pFontCreate, 0, 5, colorTable.White, pMapTable.pInfos.get(mapId).name, 3, titleWindow);
        Recti textWindow = new Recti(SIDE_TEXT_BOX_POS_X, frame.y(), SIDE_TEXT_BOX_WIDTH, frame.h());

        if (_transitionStringId != 0) {
            drawCenteredText(pTransitionStrings[_transitionStringId], textWindow);
        } else if (mapId != MapId.MAP_INVALID) {
            drawCenteredText(localization.format(LstrId.LSTR_DO_YOU_WISH_TO_LEAVE_S_2,
                    pMapTable.pInfos.get(mapId).name), textWindow);
        } else {
            MM_ERROR("Troubles in da house");
        }
    }

    private void drawCenteredText(String text, Recti window) {
        int vertMargin = (212 - assets.pFontCreate.CalcTextHeight(text, window.w(), 0)) / 2 + 101;
        DrawTitleText(assets.pFontCreate, 0, vertMargin, colorTable.White, text, 3, window);
    }

    private static void playGreeting(HouseId house) {
        if (!house.equals(HouseId.HOUSE_INVALID))
            deps.playHouseSound(house, HouseSoundType.HOUSE_SOUND_GENERAL_GREETING);
    }

    private static void reactToLeavingDungeon() {
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR && pParty.hasActiveCharacter()
                && pParty.GetRedOrYellowAlert())
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_LEAVE_DUNGEON);
    }
}
