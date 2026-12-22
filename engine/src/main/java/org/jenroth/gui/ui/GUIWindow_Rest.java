package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.OutdoorLocation.rest_ui_sky_frame_current;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.gui.GUIButton.pBtn_Rest;
import static org.jenroth.gui.GUIButton.pButton_RestUI_Exit;
import static org.jenroth.gui.GUIButton.pButton_RestUI_Main;
import static org.jenroth.gui.GUIButton.pButton_RestUI_Wait1Hour;
import static org.jenroth.gui.GUIButton.pButton_RestUI_Wait5Minutes;
import static org.jenroth.gui.GUIButton.pButton_RestUI_WaitUntilDawn;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.core.time.CivilTime;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Party;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.gui.OnCancel;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class GUIWindow_Rest extends GUIWindow {
    public static int foodRequiredToRest;
    public static Duration remainingRestTime = new Duration();
    public static RestType currentRestType = RestType.REST_NONE;

    private static GraphicsImage rest_ui_btn_4;
    private static GraphicsImage rest_ui_btn_exit;
    private static GraphicsImage rest_ui_btn_3;
    private static GraphicsImage rest_ui_btn_1;
    private static GraphicsImage rest_ui_btn_2;
    private static GraphicsImage rest_ui_restmain;

    private Duration hourglassLoopTimer = new Duration();

    /**
     * @offset 0x41F6C1
     */
    public GUIWindow_Rest() {
        super(WindowType.WINDOW_REST, new Vec2i(0, 0), render.GetRenderDimensions());
        prepareToLoadRestUI();
        calculateRequiredFood();

        current_screen_type = ScreenType.SCREEN_REST;

        rest_ui_restmain = assets.getIcon("restmain");
        rest_ui_btn_1 = assets.getIcon("restb1");
        rest_ui_btn_2 = assets.getIcon("restb2");
        rest_ui_btn_3 = assets.getIcon("restb3");
        rest_ui_btn_4 = assets.getIcon("restb4");
        rest_ui_btn_exit = assets.getIcon("restexit");

        OutdoorLocation.LoadActualSkyFrame();

        pButton_RestUI_Exit = CreateButton(new Vec2i(280, 297), new Sizei(154, 37), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_ExitRest, 0, InputAction.INPUT_ACTION_INVALID, "", rest_ui_btn_exit);
        pButton_RestUI_Main = CreateButton("Rest_RestAndHeal", new Vec2i(24, 154), new Sizei(225, 37),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Rest8Hour, 0, InputAction.INPUT_ACTION_REST_HEAL,
                "", rest_ui_btn_4);
        pButton_RestUI_WaitUntilDawn = CreateButton("Rest_WaitTillDawn", new Vec2i(61, 232), new Sizei(154, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_WaitTillDawn, 0,
                InputAction.INPUT_ACTION_REST_WAIT_TILL_DAWN, "", rest_ui_btn_1);
        pButton_RestUI_Wait1Hour = CreateButton("Rest_Wait1Hour", new Vec2i(61, 264), new Sizei(154, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Wait1Hour, 0,
                InputAction.INPUT_ACTION_REST_WAIT_1_HOUR, "", rest_ui_btn_2);
        pButton_RestUI_Wait5Minutes = CreateButton(new Vec2i(61, 296), new Sizei(154, 33),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Wait5Minutes, 0,
                InputAction.INPUT_ACTION_REST_WAIT_5_MINUTES, "", rest_ui_btn_3);
    }

    private static void prepareToLoadRestUI() {
        if (current_screen_type != ScreenType.SCREEN_GAME) {
            if (pGUIWindow_CurrentMenu != null)
                pGUIWindow_CurrentMenu.close();
            pGUIWindow_CurrentMenu = null;
            current_screen_type = ScreenType.SCREEN_GAME;
        }
        gameTimer.setPaused(true);
        if (currentRestType != RestType.REST_HEAL)
            new OnButtonClick(new Vec2i(518, 450), new Sizei(0, 0), pBtn_Rest);
        remainingRestTime = new Duration();
        currentRestType = RestType.REST_NONE;
    }

    private static void calculateRequiredFood() {
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            foodRequiredToRest = pOutdoor.getNumFoodRequiredToRestInCurrentPos(pParty.pos);
        } else {
            foodRequiredToRest = 2;
        }

        if (NPC.PartyHasDragon())
            ++foodRequiredToRest;

        if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_PORTER))
            --foodRequiredToRest;
        if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_QUARTER_MASTER))
            foodRequiredToRest -= 2;
        if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_GYPSY))
            --foodRequiredToRest;
        if (foodRequiredToRest < 1)
            foodRequiredToRest = 1;
        if (engine._currentLoadedMapId == MapId.MAP_CASTLE_HARMONDALE
                && pParty._questBits.test(QuestBit.QBIT_HARMONDALE_REBUILT))
            foodRequiredToRest = 0;
    }

    /**
     * @offset 0x41FA01
     */
    @Override
    public void Update() {
        GUIButton tmp_button = new GUIButton();

        int liveCharacters = 0;
        for (OeCharacter player : pParty.pCharacters)
            if (!player.IsDead() && !player.IsEradicated() && player.health > 0)
                ++liveCharacters;

        if (liveCharacters == 0) {
            new OnCancel(pButton_RestUI_Exit.rect.topLeft(), new Sizei(0, 0), pButton_RestUI_Exit,
                    localization.str(LstrId.LSTR_EXIT_REST));
            return;
        }

        render.DrawQuad2D(rest_ui_restmain, new Vec2i(8, 8));
        render.DrawQuad2D(rest_ui_sky_frame_current, new Vec2i(16, 26));

        hourglassLoopTimer = hourglassLoopTimer.plus(gameTimer.dt());
        if (hourglassLoopTimer.ticks() >= Duration.fromRealtimeSeconds(4).ticks())
            hourglassLoopTimer = new Duration();

        int hourglass_icon_idx = (int) Math.floor(hourglassLoopTimer.ticks() / 512.0 * 120.0 + 0.5) % 256 + 1;
        if (hourglass_icon_idx >= 120)
            hourglass_icon_idx = 1;

        render.DrawQuad2D(assets.getIcon(Format.format("hglas{:03}", hourglass_icon_idx)), new Vec2i(267, 159));

        tmp_button.rect = new Recti(24, 154, 171, 37);
        tmp_button.pParent = pButton_RestUI_WaitUntilDawn.pParent;
        drawRestLabel(tmp_button, LstrId.LSTR_REST_HEAL_8_HOURS);
        tmp_button.pParent = null;

        DrawText(assets.pFontCreate, new Vec2i(0, 164), colorTable.Diesel,
                Format.format("\r408{}", foodRequiredToRest), pGUIWindow_CurrentMenu.frameRect, 0,
                colorTable.StarkWhite);

        drawRestLabel(pButton_RestUI_WaitUntilDawn, LstrId.LSTR_WAIT_UNTIL_DAWN);
        drawRestLabel(pButton_RestUI_Wait1Hour, LstrId.LSTR_WAIT_1_HOUR);
        drawRestLabel(pButton_RestUI_Wait5Minutes, LstrId.LSTR_WAIT_5_MINUTES);
        drawRestLabel(pButton_RestUI_Exit, LstrId.LSTR_EXIT_REST);
        tmp_button.rect = new Recti(45, 199, 185, 30);

        tmp_button.pParent = pButton_RestUI_WaitUntilDawn.pParent;
        drawRestLabel(tmp_button, LstrId.LSTR_WAIT_WITHOUT_HEALING);
        tmp_button.pParent = null;

        CivilTime time = pParty.GetPlayingTime().toCivilTime();

        drawClockText(new Vec2i(368, 168),
                Format.format("{}:{:02} {}", time.hourAmPm(), time.minute(), localization.amPm(time.isPm())));
        drawClockText(new Vec2i(350, 190),
                Format.format("{}\r190{}", localization.str(LstrId.LSTR_DAY_CAPITALIZED), time.day()));
        drawClockText(new Vec2i(350, 222),
                Format.format("{}\r190{}", localization.str(LstrId.LSTR_MONTH), time.month()));
        drawClockText(new Vec2i(350, 254),
                Format.format("{}\r190{}", localization.str(LstrId.LSTR_YEAR), time.year()));

        if (currentRestType != RestType.REST_NONE)
            Party.restOneFrame();
    }

    private static void drawRestLabel(GUIButton button, LstrId label) {
        button.DrawLabel(localization.str(label), assets.pFontCreate, colorTable.Diesel, colorTable.StarkWhite);
    }

    private static void drawClockText(Vec2i position, String text) {
        DrawText(assets.pFontCreate, position, colorTable.Diesel, text, pGUIWindow_CurrentMenu.frameRect, 0,
                colorTable.StarkWhite);
    }
}
