package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.QuestBit.QBIT_EVENMORN_MAP_GIVEN;
import static org.jenroth.engine.QuestBit.QBIT_INVALID;
import static org.jenroth.engine.data.HouseEnumFunctions.isBoat;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec3f;

public class GUIWindow_Transport extends GUIWindow_House {
    private Long _departureTime; // Platform tick count at which the paid party leaves.
    private int _routeId = 0; // Index into the transport schedule of the route the party paid for.

    public GUIWindow_Transport(HouseId houseId) {
        super(houseId);
    }

    /**
     * @param mapId                         Destination map.
     * @param schedule                      Which days of the week the route runs, indexed by day of month modulo 7.
     * @param travelTime                    Length of the trip, in days.
     * @param arrivalPos                    Where the party arrives.
     * @param arrivalViewYaw                Which way the party faces on arrival.
     * @param questBit                      Quest bit required for this route to be offered, or {@code QBIT_INVALID}.
     */
    private record TransportInfo(MapId mapId, int[] schedule, int travelTime, Vec3f arrivalPos, int arrivalViewYaw,
            QuestBit questBit) {
        TransportInfo(MapId mapId, int[] schedule, int travelTime, int x, int y, int z, int yaw) {
            this(mapId, schedule, travelTime, x, y, z, yaw, QBIT_INVALID);
        }

        TransportInfo(MapId mapId, int[] schedule, int travelTime, int x, int y, int z, int yaw, QuestBit questBit) {
            this(mapId, schedule, travelTime, new Vec3f(x, y, z), yaw, questBit);
        }

        boolean runsToday() {
            return schedule[pParty.uCurrentDayOfMonth % 7] != 0;
        }

        boolean isUnlocked() {
            return questBit.equals(QBIT_INVALID) || pParty._questBits.test(questBit);
        }
    }

    private static int[] days(int... days) {
        return days;
    }

    // 004F09B0
    private static final TransportInfo[] transportSchedule = {
            // Stables.
            new TransportInfo(MapId.MAP_ERATHIA, days(1, 0, 1, 0, 1, 0, 0), 2, -18048, 4636, 833, 1536),
            new TransportInfo(MapId.MAP_TULAREAN_FOREST, days(0, 1, 0, 1, 0, 1, 0), 2, -2527, -6773, 1153, 896),
            new TransportInfo(MapId.MAP_TATALIA, days(1, 0, 1, 0, 1, 0, 0), 2, 4730, -10580, 320, 1024),
            new TransportInfo(MapId.MAP_HARMONDALE, days(0, 1, 0, 1, 0, 1, 0), 2, -5692, 11137, 1, 1024),
            new TransportInfo(MapId.MAP_DEYJA, days(1, 0, 0, 1, 0, 0, 0), 3, 7227, -16007, 2625, 640),
            new TransportInfo(MapId.MAP_BRACADA_DESERT, days(0, 0, 1, 0, 0, 1, 0), 3, 8923, 17191, 1, 512),
            new TransportInfo(MapId.MAP_AVLEE, days(1, 0, 1, 0, 1, 0, 0), 3, 17059, 12331, 512, 1152),
            new TransportInfo(MapId.MAP_DEYJA, days(0, 1, 0, 0, 1, 0, 1), 2, 7227, -16007, 2625, 640),
            new TransportInfo(MapId.MAP_HARMONDALE, days(0, 1, 0, 1, 0, 1, 0), 2, -5692, 11137, 1, 1024),
            new TransportInfo(MapId.MAP_ERATHIA, days(1, 0, 1, 0, 1, 0, 0), 3, -18048, 4636, 833, 1536),
            new TransportInfo(MapId.MAP_TULAREAN_FOREST, days(0, 1, 0, 1, 0, 1, 0), 2, -2527, -6773, 1153, 896),
            new TransportInfo(MapId.MAP_ERATHIA, days(1, 0, 1, 0, 1, 0, 1), 3, -18048, 4636, 833, 1536),
            new TransportInfo(MapId.MAP_HARMONDALE, days(0, 1, 0, 0, 0, 1, 0), 5, -5692, 11137, 1, 1024),
            new TransportInfo(MapId.MAP_ERATHIA, days(0, 1, 0, 1, 0, 1, 0), 2, -18048, 4636, 833, 1536),
            new TransportInfo(MapId.MAP_TULAREAN_FOREST, days(0, 1, 0, 1, 0, 1, 0), 3, -2527, -6773, 1153, 896),
            new TransportInfo(MapId.MAP_DEYJA, days(0, 0, 1, 0, 0, 0, 1), 5, 7227, -16007, 2625, 640),
            new TransportInfo(MapId.MAP_TATALIA, days(0, 1, 0, 1, 0, 1, 0), 2, -2183, -6941, 97, 0),
            new TransportInfo(MapId.MAP_AVLEE, days(1, 0, 0, 0, 1, 0, 0), 4, 7913, 9476, 193, 0),
            new TransportInfo(MapId.MAP_EVENMORN_ISLAND, days(0, 0, 0, 0, 0, 0, 1), 7, 15616, 6390, 193, 1536,
                    QBIT_EVENMORN_MAP_GIVEN),
            new TransportInfo(MapId.MAP_BRACADA_DESERT, days(0, 0, 1, 0, 0, 0, 0), 6, 19171, -19722, 193, 1024),
            new TransportInfo(MapId.MAP_AVLEE, days(0, 1, 0, 1, 0, 1, 0), 3, 7913, 9476, 193, 0),
            new TransportInfo(MapId.MAP_BRACADA_DESERT, days(1, 0, 1, 0, 0, 0, 0), 6, 19171, -19722, 193, 1024),
            new TransportInfo(MapId.MAP_TATALIA, days(1, 0, 1, 0, 1, 0, 0), 4, -2183, -6941, 97, 0),
            // Boats.
            new TransportInfo(MapId.MAP_TULAREAN_FOREST, days(0, 0, 0, 0, 0, 1, 0), 6, -709, -14087, 193, 1024),
            new TransportInfo(MapId.MAP_ERATHIA, days(0, 0, 0, 0, 0, 0, 1), 6, -10471, 13497, 193, 1536),
            new TransportInfo(MapId.MAP_EVENMORN_ISLAND, days(0, 1, 0, 1, 0, 0, 0), 1, 15616, 6390, 193, 1536,
                    QBIT_EVENMORN_MAP_GIVEN),
            new TransportInfo(MapId.MAP_BRACADA_DESERT, days(0, 1, 0, 1, 0, 0, 0), 1, 19171, -19722, 193, 1024),
            new TransportInfo(MapId.MAP_ERATHIA, days(0, 1, 0, 1, 0, 1, 0), 2, -10471, 13497, 193, 1536),
            new TransportInfo(MapId.MAP_BRACADA_DESERT, days(1, 0, 1, 0, 0, 0, 0), 4, 19171, -19722, 193, 1024),
            new TransportInfo(MapId.MAP_EVENMORN_ISLAND, days(0, 0, 0, 0, 0, 0, 1), 5, 15616, 6390, 193, 1536,
                    QBIT_EVENMORN_MAP_GIVEN),
            new TransportInfo(MapId.MAP_AVLEE, days(0, 0, 0, 0, 1, 0, 0), 5, 7913, 9476, 193, 0),
            new TransportInfo(MapId.MAP_ERATHIA, days(0, 1, 0, 0, 0, 1, 0), 4, -10471, 13497, 193, 1536),
            new TransportInfo(MapId.MAP_TULAREAN_FOREST, days(1, 0, 1, 0, 1, 0, 0), 3, -709, -14087, 193, 1024),
            new TransportInfo(MapId.MAP_TATALIA, days(0, 0, 0, 1, 0, 0, 0), 5, -2183, -6941, 97, 0),
            new TransportInfo(MapId.MAP_ARENA, days(0, 0, 0, 0, 0, 0, 1), 4, 3844, 2906, 193, 512),
    };

    private static final int NO_ROUTE = 255;

    private static final int[][] transportRoutes = { // Indexed by house id, starting at HOUSE_FIRST_TRANSPORT.
            {0, 1, 1, 34}, // HOUSE_STABLE_HARMONDALE
            {2, 3, 4, 5}, // HOUSE_STABLE_ERATHIA
            {6, 7, 8, 8}, // HOUSE_STABLE_TULAREAN_FOREST
            {9, 10, 10, 10}, // HOUSE_STABLE_DEYJA
            {11, 11, 12, 12}, // HOUSE_STABLE_BRACADA_DESERT
            {13, 13, 13, 13}, // HOUSE_STABLE_TATALIA
            {14, 14, 15, 15}, // HOUSE_STABLE_AVLEE
            {255, 255, 255, 255}, // HOUSE_61
            {255, 255, 255, 255}, // HOUSE_62
            {255, 255, 255, 255}, // HOUSE_BOAT_EMERALD_ISLAND
            {16, 17, 18, 19}, // HOUSE_BOAT_ERATHIA
            {18, 20, 21, 21}, // HOUSE_BOAT_TULAREAN_FOREST
            {22, 23, 24, 25}, // HOUSE_BOAT_BRACADA_DESERT
            {22, 22, 23, 23}, // HOUSE_BOAT_EVENMORN_ISLAND
            {255, 255, 255, 255}, // HOUSE_68
            {27, 28, 29, 30}, // HOUSE_BOAT_TATALIA
            {31, 32, 33, 33}, // HOUSE_BOAT_AVLEE
            {24, 24, 24, 24}, // HOUSE_71
            {255, 255, 255, 255}, // HOUSE_72
            {255, 255, 255, 255}, // HOUSE_73
    };

    private static int[] routesFor(HouseId houseId) {
        return transportRoutes[houseId.value() - HouseId.HOUSE_FIRST_TRANSPORT.value()];
    }

    protected void mainDialogue() {
        Recti travelWindow = frameRect.withX(SIDE_TEXT_BOX_POS_X).withW(SIDE_TEXT_BOX_WIDTH);

        assert pParty.hasActiveCharacter();

        if (!checkIfPlayerCanInteract())
            return;

        List<String> optionsText = new ArrayList<>();
        int price = PriceCalculator.transportCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));
        String travelCost = localization.format(LstrId.LSTR_TRAVEL_COST_D_GOLD, price);
        int startingOffset = assets.pFontArrus.CalcTextHeight(travelCost, travelWindow.w(), 0)
                + (assets.pFontArrus.GetHeight() - 3) + 146;
        int lastSchedule = NO_ROUTE;
        boolean hasActiveRoute = false;

        for (int scheduleId : routesFor(houseId())) {
            boolean routeActive = false;

            if (scheduleId != NO_ROUTE && lastSchedule != scheduleId)
                routeActive = transportSchedule[scheduleId].runsToday();

            lastSchedule = scheduleId;

            if (routeActive && transportSchedule[scheduleId].isUnlocked()) {
                int travelTime = getTravelTimeTransportDays(scheduleId);
                optionsText.add(localization.format(LstrId.LSTR_D_DAYS_TO_S, travelTime,
                        pMapTable.pInfos.get(transportSchedule[scheduleId].mapId()).name));
                hasActiveRoute = true;
            } else {
                optionsText.add("");
            }
        }

        if (hasActiveRoute) {
            DrawTitleText(assets.pFontArrus, 0, 146, colorTable.White, travelCost, 3, travelWindow);
            drawOptions(optionsText, colorTable.PaleCanary, startingOffset, true);
        } else {
            String sorry = localization.str(LstrId.LSTR_SORRY_COME_BACK_ANOTHER_DAY);
            int textHeight = assets.pFontArrus.CalcTextHeight(sorry, travelWindow.w(), 0);
            int vertMargin = (SIDE_TEXT_BOX_BODY_TEXT_HEIGHT - textHeight) / 2 + SIDE_TEXT_BOX_BODY_TEXT_OFFSET;
            DrawTitleText(assets.pFontArrus, 0, vertMargin, colorTable.White, sorry, 3, travelWindow);
        }
    }

    protected void transportDialogue() {
        if (_departureTime != null) {
            if (platform.tickCount() >= _departureTime) {
                depart();
                houseDialogueGoBackToTop();
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            }
            return;
        }

        int price = PriceCalculator.transportCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()));

        if (pParty.GetGold() < price) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRANSPORT_NOT_ENOUGH_GOLD);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }

        int choiceId = _currentDialogue.value() - DialogueId.DIALOGUE_TRANSPORT_SCHEDULE_1.value();
        int routeId = routesFor(houseId())[choiceId];
        TransportInfo travel = transportSchedule[routeId];

        if (travel.runsToday()) {
            if (engine._currentLoadedMapId != travel.mapId())
                deps.autoSave();

            pParty.TakeGold(price);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRANSPORT_TRAVEL);

            SpeechId speech = isBoat(houseId()) ? SpeechId.SPEECH_TRAVEL_BOAT : SpeechId.SPEECH_TRAVEL_HORSE;
            pParty.activeCharacter().playReaction(speech);
            _routeId = routeId;
            _departureTime = platform.tickCount()
                    + houseSoundLengthMs(houseId(), HouseSoundType.HOUSE_SOUND_TRANSPORT_TRAVEL);
            return;
        }

        pAudioPlayer.playUISound(SoundId.SOUND_error);
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
    }

    /**
     * Sends the paid party on its way: rests it for the trip and moves it to the destination.
     */
    protected void depart() {
        TransportInfo route = transportSchedule[_routeId];
        _departureTime = null;
        Party.restAndHeal(Duration.fromDays(getTravelTimeTransportDays(_routeId)));

        if (engine._currentLoadedMapId != route.mapId()) {
            engine._pendingTransition = new MapDestination(route.mapId(),
                    new PartyPlacement(route.arrivalPos(), route.arrivalViewYaw(), 0, 0));
            engineFlags = engineFlags.with(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE);
            Engine.uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
        } else {
            // TODO(captainurist): reset pCamera3D->_viewYaw too once the camera is ported.
            pParty.pos = route.arrivalPos();
            pParty.uFallStartZ = (int) pParty.pos.z();
            pParty._viewPitch = 0;
            pParty._viewYaw = route.arrivalViewYaw();
        }
    }

    @Override
    public void houseSpecificDialogue() {
        assert pParty.hasActiveCharacter();

        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_TRANSPORT_SCHEDULE_1, DIALOGUE_TRANSPORT_SCHEDULE_2, DIALOGUE_TRANSPORT_SCHEDULE_3,
                    DIALOGUE_TRANSPORT_SCHEDULE_4 -> transportDialogue();
            default -> {
            }
        }
    }

    @Override
    public void updateDialogueOnEscape() {
        if (_departureTime != null)
            return; // The party has paid and can't go back to the menu.
        super.updateDialogueOnEscape();
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        if (_currentDialogue == DialogueId.DIALOGUE_MAIN)
            return List.of(DialogueId.DIALOGUE_TRANSPORT_SCHEDULE_1, DialogueId.DIALOGUE_TRANSPORT_SCHEDULE_2,
                    DialogueId.DIALOGUE_TRANSPORT_SCHEDULE_3, DialogueId.DIALOGUE_TRANSPORT_SCHEDULE_4);
        return List.of();
    }

    /**
     * @param scheduleId                    Index into the transport schedule.
     * @return                              Number of days travel by transport will take with hireling modifiers.
     */
    private int getTravelTimeTransportDays(int scheduleId) {
        int travelTime = transportSchedule[scheduleId].travelTime();
        if (isBoat(houseId())) {
            if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_SAILOR))
                travelTime -= 2;
            if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_NAVIGATOR))
                travelTime -= 3;
            if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_PIRATE))
                travelTime -= 2;
        } else {
            if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_HORSEMAN))
                travelTime -= 2;
        }
        if (NPC.CheckHiredNPCSpeciality(NpcProfession.NPC_PROFESSION_EXPLORER))
            travelTime -= 1;
        if (travelTime < 1)
            travelTime = 1;
        return travelTime;
    }

    public static boolean isTravelAvailable(HouseId houseId) {
        for (int schedule : routesFor(houseId))
            if (schedule != NO_ROUTE && transportSchedule[schedule].runsToday()
                    && transportSchedule[schedule].isUnlocked())
                return true;
        return false;
    }
}
