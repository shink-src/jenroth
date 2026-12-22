package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.debug_non_combat_recovery_mul;
import static org.jenroth.engine.Mm7_data.flt_debugrecmod3;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.Processor.onMapLeave;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIGame.game_ui_statusbar;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.spells.SpellCastFlag;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.string.Format;

public class GUIWindow_TownPortalBook extends GUIWindow_Book {
    private record TownPortalData(Vec3f pos, int viewYaw, int viewPitch, MapId mapInfoID, QuestBit qBit) {}

    private static final int TOWN_PORTAL_DESTINATION_COUNT = 6;
    private static final int TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS = 6 + 14;

    private static TownPortalData destination(float x, float y, float z, int viewYaw, MapId map, QuestBit qBit) {
        return new TownPortalData(new Vec3f(x, y, z), viewYaw, 0, map, qBit);
    }

    private static TownPortalData cheat(float x, float y, float z, int viewYaw, MapId map) {
        return destination(x, y, z, viewYaw, map, QuestBit.QBIT_INVALID);
    }

    private static final TownPortalData[] townPortalList = {
        destination(-5121, 2107, 1, 1536, MapId.MAP_CASTLE_HARMONDALE, QuestBit.QBIT_TOWN_PORTAL_TO_HARMONDALE),
        destination(-15148, -10240, 1473, 0, MapId.MAP_TULAREAN_FOREST,
                QuestBit.QBIT_TOWN_PORTAL_TO_TULAREAN_FOREST),
        destination(-10519, 5375, 753, 512, MapId.MAP_ERATHIA, QuestBit.QBIT_TOWN_PORTAL_TO_ERATHIA),
        destination(3114, -11055, 513, 0, MapId.MAP_MOUNT_NIGHON, QuestBit.QBIT_TOWN_PORTAL_TO_MOUNT_NIGHON),
        destination(-158, 7624, 1, 512, MapId.MAP_CELESTE, QuestBit.QBIT_TOWN_PORTAL_TO_CELESTE),
        destination(-1837, -4247, 65, 65, MapId.MAP_PIT, QuestBit.QBIT_TOWN_PORTAL_TO_THE_PIT),
        // cheats
        cheat(14500, 20300, 450, 1800, MapId.MAP_AVLEE),
        cheat(-2500, 3000, 2100, 1024, MapId.MAP_BARROW_DOWNS),
        cheat(10000, 18000, 50, 1024, MapId.MAP_BRACADA_DESERT),
        cheat(-17000, 18000, 50, 0, MapId.MAP_DEYJA),
        cheat(12000, -10000, 400, 1024, MapId.MAP_TATALIA), // near swamps
        // cheat(16000, 15000, 3100, 300, MapId.MAP_TATALIA), // alternative location - near mercenary guild
        cheat(-5000, 25, 600, 0, MapId.MAP_EVENMORN_ISLAND), // in a center of map :)
        // cheat(-4868, 25, 100, 0, MapId.MAP_EVENMORN_ISLAND), // alternative location - near ship
        cheat(10600, 9900, 100, 0, MapId.MAP_EMERALD_ISLAND),
        cheat(15000, 4500, 1000, 1400, MapId.MAP_LAND_OF_THE_GIANTS),
        cheat(0, 16000, 2500, 1000, MapId.MAP_SHOALS),
        cheat(-2500, 3400, 50, 0, MapId.MAP_CELESTE),
        cheat(-3642, 10830, -1550, 0, MapId.MAP_CASTLE_NAVAN),
        cheat(-5640, -253, 550, 600, MapId.MAP_CASTLE_GRYPHONHEART),
        cheat(-3492, 12500, 1121, 512, MapId.MAP_CASTLE_LAMBENT),
        cheat(-9916, -18482, -2800, 1024, MapId.MAP_CASTLE_GLOAMING),
    };

    private static final Recti[] townPortalButtonsPos = {
        new Recti(260, 206, 80, 55), // Harmondale
        new Recti(324, 84, 66, 56), // Tularean forest
        new Recti(147, 182, 68, 65), // Erathia
        new Recti(385, 239, 72, 67), // Nighon
        new Recti(390, 17, 67, 67), // Celeste
        new Recti(19, 283, 74, 59), // Pit

        new Recti(220, 17, 39, 36), // Avlee, above Tularean forest
        new Recti(260, 283, 39, 36), // Barrow downs, below Harmondale
        new Recti(147, 262, 39, 36), // Bracada, below Erathia
        new Recti(224, 104, 39, 36), // Dejya, to the left of Tularean forest
        new Recti(67, 182, 39, 36), // Tatalia, to the left of Erathia
        new Recti(10, 182, 39, 36), // Evenmourn island, to the left of Tatalia
        new Recti(19, 123, 39, 36), // Emerald island, above Pit
        new Recti(355, 159, 39, 36), // Eofol above of Nighon
        new Recti(150, 17, 39, 36), // Shoals, to the NW of Avlee
        new Recti(340, 17, 39, 36), // Celeste training
        new Recti(284, 84, 39, 36), // Navan throne room
        new Recti(147, 142, 39, 36), // Gryphonheart throne room
        new Recti(400, 87, 39, 36), // Lambent throne room
        new Recti(19, 243, 39, 36), // Gloaming throne room
    };

    private static final GraphicsImage[] ui_book_townportal_icons =
            new GraphicsImage[TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS];

    private static GraphicsImage ui_book_townportal_background;
    private static GraphicsImage ui_townportal_cheat_destination_icon;

    private final Pid _casterPid;
    private final Flags<SpellCastFlag> _castFlags;

    public GUIWindow_TownPortalBook(Pid casterPid, Flags<SpellCastFlag> castFlags) {
        super();
        _casterPid = casterPid;
        _castFlags = castFlags;
        this.eWindowType = WindowType.WINDOW_TOWN_PORTAL;

        ui_book_townportal_background = assets.getIcon("townport");

        ui_book_townportal_icons[0] = assets.getIcon("tpharmndy");
        ui_book_townportal_icons[1] = assets.getIcon("tpelf");
        ui_book_townportal_icons[2] = assets.getIcon("tpwarlock");
        ui_book_townportal_icons[3] = assets.getIcon("tpisland");
        ui_book_townportal_icons[4] = assets.getIcon("tpheaven");
        ui_book_townportal_icons[5] = assets.getIcon("tphell");

        // cheat locations
        ui_townportal_cheat_destination_icon = assets.getIcon("tab-an-2a");
        for (int i = TOWN_PORTAL_DESTINATION_COUNT; i < TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS; ++i)
            ui_book_townportal_icons[i] = assets.getIcon("tab-an-2b");

        int count = TOWN_PORTAL_DESTINATION_COUNT;
        if (engine.config.debug.TownPortal.value())
            count = TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS;
        for (int i = 0; i < count; ++i) {
            CreateButton(Format.format("TownPortalBook_Marker{}", i), townPortalButtonsPos[i].topLeft(),
                    new Sizei(townPortalButtonsPos[i].w(), townPortalButtonsPos[i].h()), ButtonType.BUTTON_TYPE_NORMAL,
                    UIMessageType.UIMSG_HintTownPortal.value(), UIMessageType.UIMSG_ClickTownInTP, i);
        }
    }

    @Override
    public void Update() {
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        Vec2i cursorPos = deps.mousePosition();
        boolean townPortalCheats = engine.config.debug.TownPortal.value();
        int count = townPortalCheats ? TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS : TOWN_PORTAL_DESTINATION_COUNT;

        render.DrawQuad2D(ui_book_townportal_background, new Vec2i(8, 8));
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        if (townPortalCheats) {
            // draw grey icons for cheat locations
            // ordinary locations are in the background image already
            for (int i = TOWN_PORTAL_DESTINATION_COUNT; i < TOWN_PORTAL_DESTINATION_COUNT_WITH_CHEATS; ++i)
                render.DrawQuad2D(ui_townportal_cheat_destination_icon, townPortalButtonsPos[i].topLeft());
        }

        // highlight the covered location
        for (int i = 0; i < count; ++i) {
            if ((townPortalCheats || pParty._questBits.test(townPortalList[i].qBit()))
                    && townPortalButtonsPos[i].contains(cursorPos)) {
                render.DrawQuad2D(ui_book_townportal_icons[i], townPortalButtonsPos[i].topLeft());
            }
        }

        DrawTitleText(assets.pFontBookTitle, 0, 22, colorTable.White, localization.str(LstrId.LSTR_TOWN_PORTAL), 3,
                pViewport);
    }

    public void clickTown(int townId) {
        // check if tp location is unlocked
        if (!engine.config.debug.TownPortal.value() && !pParty._questBits.test(townPortalList[townId].qBit()))
            return;

        // begin TP
        deps.autoSave();
        // if in current map
        // TODO(Nik-RE-dev): need separate function for teleportation to other maps
        TownPortalData town = townPortalList[townId];
        if (engine._currentLoadedMapId == town.mapInfoID()) {
            pParty.pos = town.pos();
            pParty.uFallStartZ = (int) pParty.pos.z();
            pParty._viewYaw = town.viewYaw();
            pParty._viewPitch = town.viewPitch();
        } else { // if change map
            onMapLeave();
            engineFlags = engineFlags.with(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE);
            Engine.uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
            engine._pendingTransition = new MapDestination(town.mapInfoID(),
                    new PartyPlacement(town.pos(), town.viewYaw(), town.viewPitch(), 0));
            Actor.InitializeActors();
        }

        assert _casterPid.type() == ObjectType.OBJECT_Character;

        int casterId = _casterPid.id();
        if (casterId < pParty.pCharacters.length) {
            // Town portal cast by character
            Mastery mastery;
            OeCharacter character = pParty.pCharacters[casterId];
            if (engine.config.debug.AllMagic.value()) {
                mastery = Mastery.MASTERY_GRANDMASTER;
            } else if (_castFlags.has(SpellCastFlag.ON_CAST_CastViaScroll)) {
                // Cast from scroll
                mastery = GUIWindow_LloydsBook.SCROLL_OR_NPC_SPELL_SKILL_VALUE.mastery();
            } else {
                mastery = character.getActualSkillValue(Skill.SKILL_WATER).mastery();
                character.SpendMana(deps.spellManaCost(SpellId.SPELL_WATER_TOWN_PORTAL, mastery));
            }

            Duration sRecoveryTime = deps.spellRecoveryTime(SpellId.SPELL_WATER_TOWN_PORTAL, mastery);
            if (pParty.bTurnBasedModeOn) {
                pParty.pTurnBasedCharacterRecoveryTimes[casterId] = sRecoveryTime;
                character.SetRecoveryTime(sRecoveryTime);
                deps.TurnEngine_ApplyPlayerAction();
            } else {
                character.SetRecoveryTime(sRecoveryTime.times(debug_non_combat_recovery_mul * flt_debugrecmod3));
            }
        } else {
            // Town portal cast by hireling
            pParty.pHirelings[casterId - pParty.pCharacters.length].hasUsedAbility = 1;
        }

        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    public void hintTown(int townId) {
        if (!engine.config.debug.TownPortal.value() && !pParty._questBits.test(townPortalList[townId].qBit())) {
            // TODO(captainurist): engine->_statusBar->smthSmth()???
            render.DrawQuad2D(game_ui_statusbar, new Vec2i(0, 352));
            return;
        }

        engine._statusBar.setPermanent(LstrId.LSTR_TOWN_PORTAL_TO_S,
                pMapTable.pInfos.get(townPortalList[townId].mapInfoID()).name);
    }
}
