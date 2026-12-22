package org.jenroth.application;

import static org.jenroth.arcomage.Arcomage.pArcomageGame;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Mm7_data.AfterEnchClickEventId;
import static org.jenroth.engine.Mm7_data.AfterEnchClickEventSecondParam;
import static org.jenroth.engine.Mm7_data.AfterEnchClickEventTimeout;
import static org.jenroth.engine.Mm7_data.IsEnchantingInProgress;
import static org.jenroth.engine.Mm7_data.ItemEnchantmentTimer;
import static org.jenroth.engine.Mm7_data.bDialogueUI_InitializeActor_NPC_ID;
import static org.jenroth.engine.Mm7_data.enchantingActiveCharacter;
import static org.jenroth.engine.Mm7_data.maxPartyAxisDistance;
import static org.jenroth.engine.Mm7_data.npcIdToDismissAfterDialogue;
import static org.jenroth.engine.Mm7_data.skills_max_level;
import static org.jenroth.engine.Mm7_data.uCurrentHouse_Animation;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.pPartyActionQueue;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.TurnBasedOverlay.turnBasedOverlay;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CastTargetedSpell;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentChest;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentMenu;
import static org.jenroth.gui.GUIWindow.pGameOverWindow;
import static org.jenroth.gui.GUIWindow.window_SpeakInHouse;
import static org.jenroth.gui.ui.UIGame.GameUI_DrawHiredNPCs;
import static org.jenroth.gui.ui.UIGame.GameUI_LoadPlayerPortraitsAndVoices;
import static org.jenroth.gui.ui.UIGame.GameUI_OnPlayerPortraitLeftClick;
import static org.jenroth.gui.ui.UIGame.GameUI_WritePointedObjectStatusString;
import static org.jenroth.io.KeyboardInputHandler.keyboardInputHandler;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.media.MPlayer.pMediaPlayer;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.Optional;

import org.jenroth.application.gamestates.GameFsmBuilder;
import org.jenroth.arcomage.ArcomageGame;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.GameState;
import org.jenroth.engine.Interaction;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Localization;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapEnumFunctions;
import org.jenroth.engine.MapId;
import org.jenroth.engine.MapStartPoint;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseEnumFunctions;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.Overlays;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellCastFlag;
import org.jenroth.engine.spells.SpellEnumFunctions;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.engine.turnengine.TurnEngineFlag;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIMessageQueue.GUIMessage;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.OnButtonClick;
import org.jenroth.gui.OnButtonClick3;
import org.jenroth.gui.OnCancel;
import org.jenroth.gui.OnCancel2;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.BookButtonAction;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.gui.ui.GUIWindow_BranchlessDialogue;
import org.jenroth.gui.ui.GUIWindow_CharacterRecord;
import org.jenroth.gui.ui.GUIWindow_GameOver;
import org.jenroth.gui.ui.GUIWindow_IndoorEntryExit;
import org.jenroth.gui.ui.GUIWindow_QuickReference;
import org.jenroth.gui.ui.GUIWindow_Rest;
import org.jenroth.gui.ui.GUIWindow_Spellbook;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.gui.ui.RestType;
import org.jenroth.gui.ui.UICharacter;
import org.jenroth.gui.ui.UIDialogue;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.gui.ui.UIHouses;
import org.jenroth.gui.ui.UIPartyCreation;
import org.jenroth.gui.ui.books.GUIWindow_AutonotesBook;
import org.jenroth.gui.ui.books.GUIWindow_CalendarBook;
import org.jenroth.gui.ui.books.GUIWindow_JournalBook;
import org.jenroth.gui.ui.books.GUIWindow_LloydsBook;
import org.jenroth.gui.ui.books.GUIWindow_MapBook;
import org.jenroth.gui.ui.books.GUIWindow_QuestBook;
import org.jenroth.gui.ui.books.GUIWindow_TownPortalBook;
import org.jenroth.library.fsm.Fsm;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.media.MPlayer;
import org.jenroth.utility.Flags;

/**
 * The main loop of the game, from the intro videos and the main menu to the in-game message processing.
 */
public final class Game {
    private static final Sizei ZERO_SIZE = new Sizei(0, 0);

    private final PlatformApplication _application;
    private final GameMenu _menu = new GameMenu();

    public Game(PlatformApplication application) {
        _application = application;
    }

    /**
     * Runs the game until the player exits it.
     *
     * @return                              Process exit code.
     */
    public int run() {
        EngineGlobals.window.activate();
        EngineGlobals.eventLoop.processMessages(EngineGlobals.eventHandler);

        String startingState = "Start";
        // TODO(captainurist): get rid of the outer loop once all the states are in the FSM.
        while (true) {
            Fsm fsm = _application.installComponent(GameFsmBuilder.buildFsm(startingState));
            try {
                while (!fsm.hasReachedExitState()) {
                    render.ClearTarget();
                    render.BeginScene2D();

                    fsm.update();

                    GUIWindow.GUI_UpdateWindows();
                    render.flushAndScale();
                    engine.drawOverlay();
                    render.swapBuffers();

                    EngineGlobals.messageLoopWithWait();
                }
            } finally {
                _application.removeComponent(Fsm.class);
            }

            uGameState = GameState.GAME_STATE_PLAYING;
            if (!loop())
                break;
            startingState = "MainMenu";
        }

        assert GUIWindow.lWindowList.size() == 1; // Only the primary window should be left.
        GUIWindow.pPrimaryWindow = GUIWindow.release(GUIWindow.pPrimaryWindow);

        return 0;
    }

    /**
     * @return                              False if the game should exit, true to go back to the main menu.
     */
    private boolean loop() {
        while (true) {
            if (uGameState == GameState.GAME_FINISHED || GUIWindow.GetCurrentMenuID() == MenuType.MENU_EXIT_GAME) {
                return false;
            } else if (GUIWindow.GetCurrentMenuID() == MenuType.MENU_LoadingProcInMainMenu) {
                uGameState = GameState.GAME_STATE_PLAYING;
                gameLoop();
                if (uGameState == GameState.GAME_STATE_NEWGAME_OUT_GAMEMENU) {
                    GUIWindow.SetCurrentMenuID(MenuType.MENU_NEWGAME);
                    uGameState = GameState.GAME_STATE_PLAYING;
                    continue;
                }
                break;
            } else if (GUIWindow.GetCurrentMenuID() == MenuType.MENU_NEWGAME) {
                Overlays.pActiveOverlayList.Reset();
                if (!UIPartyCreation.PartyCreationUI_Loop())
                    break;

                pParty.pPickedItem.itemId = ItemId.ITEM_NULL;

                engine._pendingTransition =
                        new MapDestination(MapId.MAP_EMERALD_ISLAND, MapStartPoint.MAP_START_POINT_PARTY);

                UIGame.bFlashQuestBook = true;
                pMediaPlayer.PlayFullscreenMovie("Intro Post");
                SaveLoad.saveNewGame();
                if (engine.config.debug.NoMargaret.value())
                    pParty._questBits.set(QuestBit.QBIT_EMERALD_ISLAND_MARGARET_TOUR_OFF);

                gameLoop();
                if (uGameState == GameState.GAME_STATE_NEWGAME_OUT_GAMEMENU) {
                    GUIWindow.SetCurrentMenuID(MenuType.MENU_NEWGAME);
                    uGameState = GameState.GAME_STATE_PLAYING;
                    continue;
                } else if (uGameState == GameState.GAME_STATE_GAME_QUITTING_TO_MAIN_MENU) {
                    break;
                }
                assert false : "Invalid game state";
            } else if (GUIWindow.GetCurrentMenuID() == MenuType.MENU_5) {
                uGameState = GameState.GAME_STATE_PLAYING;
                gameLoop();
            }
            if (uGameState == GameState.GAME_STATE_LOADING_GAME) {
                GUIWindow.SetCurrentMenuID(MenuType.MENU_5);
                uGameState = GameState.GAME_STATE_PLAYING;
                continue;
            }
            if (uGameState == GameState.GAME_STATE_NEWGAME_OUT_GAMEMENU) {
                GUIWindow.SetCurrentMenuID(MenuType.MENU_NEWGAME);
                uGameState = GameState.GAME_STATE_PLAYING;
                continue;
            }
            if (uGameState == GameState.GAME_STATE_GAME_QUITTING_TO_MAIN_MENU) { // From the loaded game.
                uGameState = GameState.GAME_STATE_PLAYING;
                break;
            }
        }

        return true;
    }

    private void gameLoop() {
        boolean loading = GUIWindow.GetCurrentMenuID() == MenuType.MENU_LoadingProcInMainMenu;
        GUIWindow.SetCurrentMenuID(MenuType.MENU_NONE);
        if (loading) {
            uGameState = GameState.GAME_STATE_PLAYING;
            assert !engine._pendingLoadFileName.isEmpty();
            String fileName = engine._pendingLoadFileName;
            engine._pendingLoadFileName = "";
            SaveLoad.loadGame(fileName);
        }

        GameUI_LoadPlayerPortraitsAndVoices();
        engine.spell_fx_renedrer.resetPlayerBuffAnims();

        while (true) {
            engine._messageQueue.clear();

            pPartyActionQueue.uNumActions = 0;

            pTurnEngine.End(false);
            pParty.bTurnBasedModeOn = false; // Make sure the turn engine and the party flag are in sync.

            Engine.DoPrepareWorld(loading, 1);
            gameTimer.setPaused(false);
            engineFlags = engineFlags.with(EngineFlag.ENGINE_SKIP_NEXT_USER_INPUT);
            current_screen_type = ScreenType.SCREEN_GAME;

            runLevel();

            gameTimer.setPaused(true);
            engine.ResetCursor_Palettes_LODs_Level_Audio_SFT_Windows();
            if (uGameState == GameState.GAME_STATE_LOADING_GAME) {
                GameUI_LoadPlayerPortraitsAndVoices();
                uGameState = GameState.GAME_STATE_PLAYING;
                loading = true;
                continue;
            }
            break;
        }
        current_screen_type = ScreenType.SCREEN_VIDEO;
    }

    /**
     * Runs frames until the game state requires leaving the game loop.
     */
    private void runLevel() {
        while (true) {
            EngineGlobals.messageLoopWithWait();

            engine.particle_engine.UpdateParticles();
            engine.decal_builder.bloodsplat_container.uNumBloodsplats = 0;

            keyboardInputHandler.GenerateInputActions();
            processQueuedMessages();
            if (pArcomageGame._gameInProgress) {
                ArcomageGame.Loop();
                render.Present();
                continue;
            }

            pMediaPlayer.HouseMovieLoop();

            gameTimer.tick();
            animTimer.tick();

            if (animTimer.isPaused() && !gameTimer.isPaused())
                animTimer.setPaused(false);
            if (gameTimer.isTurnBased() && !pParty.bTurnBasedModeOn)
                gameTimer.setTurnBased(false);
            if (!gameTimer.isPaused() && uGameState == GameState.GAME_STATE_PLAYING)
                updateWorld();

            pAudioPlayer.UpdateSounds();

            GameUI_WritePointedObjectStatusString();
            engine._statusBar.update();
            turnBasedOverlay.update(animTimer.dt(), pTurnEngine.turn_stage);

            switch (uGameState) {
                case GAME_STATE_CHANGE_LOCATION -> {
                    pAudioPlayer.stopSounds();
                    Engine.PrepareWorld(0);
                    uGameState = GameState.GAME_STATE_PLAYING;
                }
                case GAME_STATE_LOADING_GAME, GAME_STATE_NEWGAME_OUT_GAMEMENU, GAME_STATE_5,
                        GAME_STATE_GAME_QUITTING_TO_MAIN_MENU, GAME_FINISHED -> {
                    return;
                }
                case GAME_STATE_FINAL_WINDOW -> {
                    render.BeginScene2D();
                    GUIWindow.GUI_UpdateWindows();
                    render.Present();
                }
                case GAME_STATE_PARTY_DIED -> partyDied();
                default -> engine.Draw();
            }
        }
    }

    private void updateWorld() {
        Processor.onTimer();

        if (!gameTimer.isTurnBased()) {
            Engine._494035_timed_effects__water_walking_damage__etc(gameTimer.dt());
        } else {
            // Party death still has to be processed in turn-based mode.
            Engine.maybeWakeSoloSurvivor();
            Engine.updatePartyDeathState();
            if (engine.config.gameplay.TurnBasedFocusSkipsIncapacitated.value())
                Engine.dropFocusFromIncapacitatedCharacter();
        }

        if (engineFlags.has(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE)) {
            engineFlags = engineFlags.without(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE);
        } else {
            Actor.UpdateActorAI();
            Engine.UpdateUserInput_and_MapSpecificStuff();
        }
    }

    private void partyDied() {
        pAudioPlayer.stopSounds();
        pParty.pHirelings[0] = new NPCData();
        pParty.pHirelings[1] = new NPCData();
        for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i)
            if (pNPCStats.pNPCData[i].field_24 != 0)
                pNPCStats.pNPCData[i].flags = pNPCStats.pNPCData[i].flags.without(NpcFlag.NPC_HIRED);
        pMediaPlayer.PlayFullscreenMovie("losegame");
        if (MPlayer.pMovie_Track != null)
            pMediaPlayer.Unload();
        ++pParty.uNumDeaths;
        for (OeCharacter character : pParty.pCharacters)
            character.giveAward(AwardId.AWARD_DEATHS);
        pParty.days_played_without_rest = 0;
        pParty.playing_time = pParty.playing_time.plus(Duration.fromDays(7));
        pParty.last_regenerated = pParty.GetPlayingTime(); // No regeneration over the skipped week.
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_WATER_DAMAGE)
                .without(PartyFlag.PARTY_FLAG_BURNING);
        pParty.SetGold(0);
        Overlays.pActiveOverlayList.Reset();
        for (SpellBuff buff : pParty.pPartyBuffs)
            buff.Reset();

        if (pParty.bTurnBasedModeOn) {
            pTurnEngine.End(true);
            pParty.bTurnBasedModeOn = false;
        }
        for (OeCharacter character : pParty.pCharacters) {
            character.resetAllConditions();
            for (SpellBuff buff : character.pCharacterBuffs)
                buff.Reset();
            character.health = 1; // TODO(captainurist): MM8 respawns with full HP and SP, implement that for MM8.
        }
        pParty.setActiveCharacterIndex(0);

        MapId mapId;
        if (pParty._questBits.test(QuestBit.QBIT_ESCAPED_EMERALD_ISLE)) {
            pParty.pos = new Vec3f(-17331, 12547, 465); // Respawn in Harmondale.
            pParty._viewYaw = 0;
            mapId = MapId.MAP_HARMONDALE;
        } else {
            pParty.pos = new Vec3f(12552, 1816, 193); // Respawn on Emerald Island.
            pParty._viewYaw = 512;
            mapId = MapId.MAP_EMERALD_ISLAND;
        }
        pParty.uFallStartZ = (int) pParty.pos.z();
        pParty._viewPitch = 0;
        pParty.velocity = new Vec3f();
        if (engine._currentLoadedMapId != mapId) {
            engine._pendingTransition = new MapDestination(mapId,
                    new PartyPlacement(pParty.pos, pParty._viewYaw, pParty._viewPitch, 0));
            Engine.PrepareWorld(1);
        }
        animTimer.setPaused(false);
        gameTimer.setPaused(false);

        Actor.InitializeActors();

        int playerId = pParty.getRandomActiveCharacterId(vrng);
        if (playerId != -1)
            pParty.pCharacters[playerId].playReaction(SpeechId.SPEECH_CHEATED_DEATH);

        engine._statusBar.setEvent(LstrId.LSTR_ONCE_AGAIN_YOUVE_CHEATED_DEATH);
        uGameState = GameState.GAME_STATE_PLAYING;
    }

    static void Game_StartDialogue(int actorId) {
        if (pParty.hasActiveCharacter()) {
            engine._messageQueue.clear();

            Actor actor = Actor.pActors.get(actorId);
            UIDialogue.initializeNPCDialogue(actor.npcId, true, actor);
        }
    }

    static void Game_StartHirelingDialogue(int hirelingId) {
        assert hirelingId == 0 || hirelingId == 1;

        if (MapEnumFunctions.isHirelingsBlockedOnMap(engine._currentLoadedMapId)
                || current_screen_type != ScreenType.SCREEN_GAME)
            return;

        engine._messageQueue.clear();

        FlatHirelings buf = new FlatHirelings();
        buf.Prepare();

        int index = hirelingId + pParty.hirelingScrollPosition;
        if (index < buf.Size()) {
            if (buf.GetSacrificeStatus(index) != null && buf.GetSacrificeStatus(index).inProgress)
                return; // Hireling is being dark sacrificed.

            UIDialogue.initializeNPCDialogue(-1 - pParty.hirelingScrollPosition - hirelingId, true);
        }
    }

    private void closeTargetedSpellWindow() {
        if (pGUIWindow_CastTargetedSpell != null) {
            if (current_screen_type == ScreenType.SCREEN_CHARACTERS) {
                mouse.SetCursorImage("MICON2");
            } else {
                cancelTargetedSpell();
            }
        }
    }

    private static void cancelTargetedSpell() {
        pGUIWindow_CastTargetedSpell = GUIWindow.release(pGUIWindow_CastTargetedSpell);
        mouse.SetCursorImage("MICON1");
        engine._statusBar.clearEvent();
        IsEnchantingInProgress = false;
        Engine.back_to_game();
    }

    private void onEscape() {
        closeTargetedSpellWindow();

        pParty.switchToNextActiveCharacter(); // Could otherwise leave shops with characters who couldn't act.

        window_SpeakInHouse = GUIWindow.release(window_SpeakInHouse);
        closeCurrentMenu();

        gameTimer.setPaused(false);
        current_screen_type = ScreenType.SCREEN_GAME;
    }

    static boolean IsWindowSwitchable() {
        return current_screen_type != ScreenType.SCREEN_NPC_DIALOGUE
                && current_screen_type != ScreenType.SCREEN_HOUSE
                && current_screen_type != ScreenType.SCREEN_INPUT_BLV
                && current_screen_type != ScreenType.SCREEN_CHANGE_LOCATION;
    }

    private static void setCurrentMenu(GUIWindow window) {
        pGUIWindow_CurrentMenu = GUIWindow.replace(pGUIWindow_CurrentMenu, window);
    }

    private static void closeCurrentMenu() {
        pGUIWindow_CurrentMenu = GUIWindow.release(pGUIWindow_CurrentMenu);
    }

    private static void error(LstrId message) {
        engine._statusBar.setEvent(message);
        pAudioPlayer.playUISound(SoundId.SOUND_error);
    }

    /**
     * Prepares for opening a full screen window from the game UI, or closes it if it is already open.
     *
     * @param isOpen                        Whether the window is currently open.
     * @return                              Whether the caller should create the window.
     */
    private boolean toggleWindow(boolean isOpen) {
        engine._messageQueue.clear();
        if (isOpen) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            return false;
        }
        if (!IsWindowSwitchable()) // Talking, in a shop or in a map transition.
            return false;
        Engine.back_to_game();
        onEscape();
        engine._statusBar.clearAll();
        return true;
    }

    private static boolean isBookOpen(WindowType book) {
        return current_screen_type == ScreenType.SCREEN_BOOKS && pGUIWindow_CurrentMenu.eWindowType == book;
    }

    private static void dismissPendingNpc() {
        if (npcIdToDismissAfterDialogue != 0) {
            pParty.hirelingScrollPosition = 0;
            NPCData data = pNPCStats.pNPCData[npcIdToDismissAfterDialogue];
            data.flags = data.flags.without(NpcFlag.NPC_HIRED);
            pParty.CountHirelings();
            npcIdToDismissAfterDialogue = 0;
        }
    }

    private static void clampPartyToMap() {
        pParty.pos = new Vec3f(
                Math.clamp(pParty.pos.x(), -maxPartyAxisDistance, maxPartyAxisDistance),
                Math.clamp(pParty.pos.y(), -maxPartyAxisDistance, maxPartyAxisDistance),
                pParty.pos.z());
    }

    private static void makePartyWeak() {
        for (OeCharacter character : pParty.pCharacters)
            character.SetCondition(Condition.CONDITION_WEAK, 0);
        ++pParty.days_played_without_rest;
    }

    private static void putPartyToSleep(Time time) {
        for (OeCharacter character : pParty.pCharacters)
            character.conditions.set(Condition.CONDITION_SLEEP, time);
    }

    private static void startHealingRest() {
        GUIWindow_Rest.currentRestType = RestType.REST_HEAL;
        pParty.restAndHeal();
        pParty.days_played_without_rest = 0;
        putPartyToSleep(Time.fromTicks(1));
    }

    private static void startWaiting(GUIButton button, LstrId hint, Duration duration) {
        if (GUIWindow_Rest.currentRestType == RestType.REST_HEAL) {
            error(LstrId.LSTR_YOU_ARE_ALREADY_RESTING);
            return;
        }
        new OnButtonClick(button.rect.topLeft(), ZERO_SIZE, button, Localization.localization.str(hint));
        GUIWindow_Rest.currentRestType = RestType.REST_WAIT;
        GUIWindow_Rest.remainingRestTime = duration;
    }

    private void processQueuedMessages() {
        boolean[] playButtonSoundOnEscape = {true};

        if (bDialogueUI_InitializeActor_NPC_ID != 0) {
            UIDialogue.initializeNPCDialogue(bDialogueUI_InitializeActor_NPC_ID, false);
            bDialogueUI_InitializeActor_NPC_ID = 0;
        }

        while (engine._messageQueue.haveMessages()) {
            GUIMessage message = engine._messageQueue.popMessage();
            if (engine.callObserver != null)
                engine.callObserver.notify(EngineCall.CALL_PROCESS_UIMSG, message.type());
            processMessage(message.type(), message.param(), message.param2(), playButtonSoundOnEscape);
        }

        engine._messageQueue.swapFrames();

        if (AfterEnchClickEventId != UIMessageType.UIMSG_0) {
            Duration remaining = AfterEnchClickEventTimeout.minus(gameTimer.dt());
            AfterEnchClickEventTimeout = remaining.ticks() > 0 ? remaining : new Duration();
            if (AfterEnchClickEventTimeout.ticks() == 0) {
                engine._messageQueue.addMessageCurrentFrame(AfterEnchClickEventId, AfterEnchClickEventSecondParam, 0);
                AfterEnchClickEventId = UIMessageType.UIMSG_0;
                AfterEnchClickEventSecondParam = 0;
            }
        }
        CastSpellInfoHelpers.castSpell();
    }

    private void processMessage(UIMessageType type, int param, int param2, boolean[] playButtonSoundOnEscape) {
        switch (type) {
            case UIMSG_ChangeGameState -> uGameState = GameState.GAME_FINISHED;
            case UIMSG_PlayArcomage -> {
                UIHouses.BackToHouseMenu();
                pArcomageGame._gameInProgress = true;
                ArcomageGame.PrepareArcomage();
            }
            case UIMSG_StartNPCDialogue -> Game_StartDialogue(param);
            case UIMSG_StartHireling1Dialogue -> Game_StartHirelingDialogue(0);
            case UIMSG_StartHireling2Dialogue -> Game_StartHirelingDialogue(1);
            case UIMSG_HouseScreenClick -> {
                if (window_SpeakInHouse != null)
                    window_SpeakInHouse.houseScreenClick();
            }
            case UIMSG_SelectHouseNPCDialogueOption -> UIHouses.selectHouseNPCDialogueOption(DialogueId.of(param));
            case UIMSG_SelectProprietorDialogueOption -> UIHouses.selectProprietorDialogueOption(DialogueId.of(param));
            case UIMSG_SelectNPCDialogueOption -> UIDialogue.selectNPCDialogueOption(DialogueId.of(param));
            case UIMSG_CloseDialogueWindow -> pDialogueWindow = GUIWindow.release(pDialogueWindow);
            case UIMSG_ClickHouseNPCPortrait -> UIHouses.updateHouseNPCTopics(param);
            case UIMSG_Cancel -> new OnCancel(new Vec2i(350, 302), new Sizei(106, 42), GUIButton.pBtnCancel);
            case UIMSG_OpenQuestBook -> {
                if (toggleWindow(isBookOpen(WindowType.WINDOW_QUEST_BOOK)))
                    setCurrentMenu(new GUIWindow_QuestBook());
            }
            case UIMSG_OpenAutonotes -> {
                if (toggleWindow(isBookOpen(WindowType.WINDOW_AUTONOTES_BOOK)))
                    setCurrentMenu(new GUIWindow_AutonotesBook());
            }
            case UIMSG_OpenMapBook -> {
                if (toggleWindow(isBookOpen(WindowType.WINDOW_MAPS_BOOK)))
                    setCurrentMenu(new GUIWindow_MapBook());
            }
            case UIMSG_OpenCalendar -> {
                if (toggleWindow(isBookOpen(WindowType.WINDOW_CALENDAR_BOOK)))
                    setCurrentMenu(new GUIWindow_CalendarBook());
            }
            case UIMSG_OpenHistoryBook -> {
                if (toggleWindow(isBookOpen(WindowType.WINDOW_JOURNAL_BOOK)))
                    setCurrentMenu(new GUIWindow_JournalBook());
            }
            case UIMSG_Escape -> escapePressed(playButtonSoundOnEscape[0]);
            case UIMSG_ScrollNPCPanel -> scrollNpcPanel(param != 0);
            case UIMSG_OnIndoorEntryExit -> {
                playButtonSoundOnEscape[0] = false;
                enterOrExitIndoor();
            }
            case UIMSG_CancelIndoorEntryExit -> {
                Engine.PlayButtonClickSound();
                pMediaPlayer.Unload();
                GUIWindow.DialogueEnding();
                Engine.back_to_game();
                onEscape();
            }
            case UIMSG_CycleCharacters -> {
                if (pParty.hasActiveCharacter())
                    pParty.setActiveCharacterIndex(
                            OeCharacter.cycleCharacter(keyboardInputHandler.IsAdventurerBackcycleToggled()));
            }
            case UIMSG_OnTravelByFoot -> {
                playButtonSoundOnEscape[0] = false;
                travelByFoot();
            }
            case UIMSG_CancelTravelByFoot -> {
                Engine.PlayButtonClickSound();
                clampPartyToMap();
                GUIWindow.DialogueEnding();
                current_screen_type = ScreenType.SCREEN_GAME;
            }
            case UIMSG_CastSpell_Telekinesis -> castTelekinesis();
            case UIMSG_CastSpell_Hireling -> {
                FlatHirelings buf = new FlatHirelings();
                buf.Prepare();
                if (pParty.hirelingScrollPosition + param >= buf.Size())
                    return; // Can't cast sacrifice on an empty slot.

                engine._messageQueue.clear();
                CastSpellInfo.spellTargetPicked(new Pid(), param);
                closeTargetedSpellWindow();
            }
            case UIMSG_CastSpell_TargetCharacter -> {
                engine._messageQueue.clear();
                if (IsEnchantingInProgress) {
                    // TODO(Nik-RE-dev): changing the character while enchanting needs a separate message type.
                    pParty.setActiveCharacterIndex(param);
                } else {
                    CastSpellInfo.spellTargetPicked(new Pid(), param);
                    closeTargetedSpellWindow();
                }
            }
            case UIMSG_HouseTransitionConfirmation, UIMSG_DD, UIMSG_1C ->
                    throw new AssertionError("Unexpected message " + type);
            case UIMSG_OnCastTownPortal -> setCurrentMenu(
                    new GUIWindow_TownPortalBook(Pid.fromPacked(param), Flags.<SpellCastFlag>fromValue(param2)));
            case UIMSG_OnCastLloydsBeacon -> setCurrentMenu(
                    new GUIWindow_LloydsBook(Pid.fromPacked(param), Flags.<SpellCastFlag>fromValue(param2)));
            case UIMSG_LloydBookFlipButton -> {
                if (pGUIWindow_CurrentMenu != null)
                    ((GUIWindow_LloydsBook) pGUIWindow_CurrentMenu).flipButtonClicked(param != 0);
            }
            case UIMSG_CloseAfterInstallBeacon -> {
                playButtonSoundOnEscape[0] = false;
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            }
            case UIMSG_InstallOrRecallBeacon -> {
                if (pGUIWindow_CurrentMenu != null)
                    ((GUIWindow_LloydsBook) pGUIWindow_CurrentMenu).installOrRecallBeacon(param);
            }
            case UIMSG_ClickTownInTP -> {
                if (pGUIWindow_CurrentMenu != null)
                    ((GUIWindow_TownPortalBook) pGUIWindow_CurrentMenu).clickTown(param);
            }
            case UIMSG_ShowGameOverWindow -> {
                pGameOverWindow = GUIWindow.replace(pGameOverWindow, new GUIWindow_GameOver());
                uGameState = GameState.GAME_STATE_FINAL_WINDOW;
            }
            case UIMSG_OnGameOverWindowClose -> continueAfterGameOver();
            case UIMSG_CastQuickSpell, UIMSG_CastQuickSpellAtActor -> {
                if (engine.IsUnderwater()) {
                    error(LstrId.LSTR_YOU_CAN_NOT_DO_THAT_WHILE_YOU_ARE);
                    return;
                }
                if (!pParty.hasActiveCharacter() || pParty.activeCharacter().timeToRecovery.ticks() != 0)
                    return;
                Pid target = type == UIMessageType.UIMSG_CastQuickSpellAtActor
                        ? new Pid(ObjectType.OBJECT_Actor, param) : new Pid();
                CastSpellInfo.pushSpellOrRangedAttack(pParty.activeCharacter().uQuickSpell,
                        pParty.activeCharacterIndex(), CombinedSkillValue.none(),
                        Flags.of(SpellCastFlag.ON_CAST_CastViaQuickSpell), target);
            }
            case UIMSG_CastSpell_TargetActorBuff, UIMSG_CastSpell_TargetActor -> {
                Pid pid = engine.PickMouseForTargeting().pid();
                if (pid.type() == ObjectType.OBJECT_Actor) {
                    CastSpellInfo.spellTargetPicked(pid, -1);
                    closeTargetedSpellWindow();
                }
            }
            case UIMSG_STEALFROMACTOR -> {
                if (!pParty.hasActiveCharacter() || !canActNow())
                    return;
                Actor actor = Actor.pActors.get(param);
                if (actor.aiState == AIState.Dead)
                    actor.LootActor();
                else
                    Actor.StealFrom(param);
            }
            case UIMSG_Attack -> {
                if (pParty.hasActiveCharacter() && canActNow())
                    OeCharacter._42ECB5_CharacterAttacksActor();
            }
            case UIMSG_ExitRest -> new OnCancel(GUIButton.pButton_RestUI_Exit.rect.topLeft(), ZERO_SIZE,
                    GUIButton.pButton_RestUI_Exit, Localization.localization.str(LstrId.LSTR_EXIT_REST));
            case UIMSG_Wait5Minutes -> startWaiting(GUIButton.pButton_RestUI_Wait5Minutes,
                    LstrId.LSTR_WAIT_5_MINUTES, Duration.fromMinutes(5));
            case UIMSG_Wait1Hour -> startWaiting(GUIButton.pButton_RestUI_Wait1Hour,
                    LstrId.LSTR_WAIT_1_HOUR, Duration.fromHours(1));
            case UIMSG_WaitTillDawn -> startWaiting(GUIButton.pButton_RestUI_WaitUntilDawn,
                    LstrId.LSTR_WAIT_UNTIL_DAWN, Engine.timeUntilDawn());
            case UIMSG_RentRoom -> rentRoom(HouseId.of(param));
            case UIMSG_RestWindow -> openRestWindow();
            case UIMSG_Rest8Hour -> rest8Hours();
            case UIMSG_ClickInstallRemoveQuickSpellBtn -> setQuickSpell();
            case UIMSG_SpellBook_PressTab -> cycleSpellbookPage();
            case UIMSG_OpenSpellbookPage -> {
                MagicSchool page = MagicSchool.of(param);
                if (isMovementTurn() || !pParty.hasActiveCharacter()
                        || page == pParty.activeCharacter().lastOpenedSpellbookPage)
                    return;
                ((GUIWindow_Spellbook) pGUIWindow_CurrentMenu).openSpellbookPage(page);
            }
            case UIMSG_SelectSpell -> selectSpell(SpellId.of(param));
            case UIMSG_CastSpellFromBook -> {
                if (!isMovementTurn())
                    CastSpellInfo.pushSpellOrRangedAttack(SpellId.of(param), param2, CombinedSkillValue.none(),
                            Flags.none());
            }
            case UIMSG_SpellScrollUse -> {
                if (!isMovementTurn())
                    CastSpellInfo.pushScrollSpell(SpellId.of(param), param2);
            }
            case UIMSG_SpellBookWindow -> {
                if (!isMovementTurn())
                    openSpellbook();
            }
            case UIMSG_QuickReference -> {
                if (toggleWindow(current_screen_type == ScreenType.SCREEN_QUICK_REFERENCE)) {
                    new OnButtonClick(new Vec2i(560, 450), ZERO_SIZE, GUIButton.pBtn_QuickReference);
                    setCurrentMenu(new GUIWindow_QuickReference());
                }
            }
            case UIMSG_GameMenuButton -> {
                if (current_screen_type != ScreenType.SCREEN_GAME) {
                    closeCurrentMenu();
                    gameTimer.setPaused(false);
                    current_screen_type = ScreenType.SCREEN_GAME;
                }
                new OnButtonClick(new Vec2i(602, 450), ZERO_SIZE, GUIButton.pBtn_GameSettings);
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            }
            case UIMSG_ClickAwardScrollBar -> {
                characterRecord().clickAwardsScroll(mouse.position().y());
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
            }
            case UIMSG_ClickAwardsUpBtn -> {
                new OnButtonClick3(WindowType.WINDOW_CHARACTER_AWARDS, GUIButton.pBtn_Up.rect.topLeft(), ZERO_SIZE,
                        GUIButton.pBtn_Up);
                characterRecord().clickAwardsUp();
            }
            case UIMSG_ClickAwardsDownBtn -> {
                new OnButtonClick3(WindowType.WINDOW_CHARACTER_AWARDS, GUIButton.pBtn_Down.rect.topLeft(), ZERO_SIZE,
                        GUIButton.pBtn_Down);
                characterRecord().clickAwardsDown();
            }
            case UIMSG_ChangeDetaliz -> characterRecord().ToggleRingsOverlay();
            case UIMSG_ClickPaperdoll -> UICharacter.OnPaperdollLeftClick();
            case UIMSG_SkillUp -> skillUp(Skill.of(param));
            case UIMSG_ClickStatsBtn -> characterRecord().ShowStatsTab();
            case UIMSG_ClickSkillsBtn -> characterRecord().ShowSkillsTab();
            case UIMSG_ClickInventoryBtn -> characterRecord().ShowInventoryTab();
            case UIMSG_ClickAwardsBtn -> characterRecord().ShowAwardsTab();
            case UIMSG_ClickExitCharacterWindowBtn -> new OnCancel2(
                    GUIButton.pCharacterScreen_ExitBtn.rect.topLeft(), ZERO_SIZE, GUIButton.pCharacterScreen_ExitBtn);
            case UIMSG_ClickBooksBtn ->
                    ((GUIWindow_Book) pGUIWindow_CurrentMenu).bookButtonClicked(BookButtonAction.values()[param]);
            case UIMSG_SelectCharacter -> {
                engine._messageQueue.clear();
                GameUI_OnPlayerPortraitLeftClick(param);
            }
            case UIMSG_CHEST_ClickItem -> {
                if (current_screen_type == ScreenType.SCREEN_CHEST_INVENTORY)
                    pParty.activeCharacter().OnInventoryLeftClick();
                else
                    Chest.OnChestLeftClick();
            }
            case UIMSG_InventoryLeftClick -> pParty.activeCharacter().OnInventoryLeftClick();
            case UIMSG_MouseLeftClickInGame -> {
                engine._messageQueue.clear();
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_MouseLeftClickInScreen, 0, 0);
            }
            case UIMSG_MouseLeftClickInScreen -> {
                engine._messageQueue.clear();
                engine.onGameViewportClick();
            }
            case UIMSG_Game_Action -> {
                engine._messageQueue.clear();
                if (current_screen_type == ScreenType.SCREEN_CHEST)
                    Chest.GrabItem(keyboardInputHandler.IsTakeAllToggled());
                else
                    onPressSpace();
            }
            case UIMSG_ClickZoomInBtn -> {
                if (current_screen_type == ScreenType.SCREEN_GAME) {
                    new OnButtonClick(new Vec2i(519, 136), ZERO_SIZE, GUIButton.pBtn_ZoomIn);
                    setMinimapZoom(viewparams.uMinimapZoom * 2);
                }
            }
            case UIMSG_ClickZoomOutBtn -> {
                if (current_screen_type == ScreenType.SCREEN_GAME) {
                    new OnButtonClick(new Vec2i(574, 136), ZERO_SIZE, GUIButton.pBtn_ZoomOut);
                    setMinimapZoom(viewparams.uMinimapZoom / 2);
                }
            }
            case UIMSG_OpenInventory -> {
                if (pParty.hasActiveCharacter()) {
                    setCurrentMenu(new GUIWindow_CharacterRecord(ScreenType.SCREEN_CHARACTERS));
                    characterRecord().ShowInventoryTab();
                }
            }
            case UIMSG_QuickSave -> {
                if (engine._currentLoadedMapId == MapId.MAP_ARENA)
                    error(LstrId.LSTR_NO_SAVING_IN_THE_ARENA);
                else
                    SaveLoad.quickSaveGame();
            }
            case UIMSG_QuickLoad -> SaveLoad.quickLoadGame();
            default -> MM_WARNING("Game::processQueuedMessages - Unhandled message type: {}", type);
        }
    }

    private static GUIWindow_CharacterRecord characterRecord() {
        return (GUIWindow_CharacterRecord) pGUIWindow_CurrentMenu;
    }

    private static boolean isMovementTurn() {
        return pTurnEngine.turn_stage == TurnEngineStep.TE_MOVEMENT;
    }

    /**
     * @return                              Whether the turn-based mode allows the active character to act now.
     */
    private static boolean canActNow() {
        if (!pParty.bTurnBasedModeOn)
            return true;
        return pTurnEngine.turn_stage != TurnEngineStep.TE_WAIT && !isMovementTurn()
                && !pTurnEngine.flags.has(TurnEngineFlag.TE_HAVE_PENDING_ACTIONS);
    }

    private void escapePressed(boolean playButtonSound) {
        Engine.back_to_game();
        engine._messageQueue.clear();
        switch (current_screen_type) {
            case SCREEN_SHOP_INVENTORY, SCREEN_NPC_DIALOGUE, SCREEN_CHEST, SCREEN_CHEST_INVENTORY,
                    SCREEN_CHANGE_LOCATION, SCREEN_INPUT_BLV, SCREEN_QUICK_REFERENCE, SCREEN_HOUSE -> {
                if (playButtonSound)
                    Engine.PlayButtonClickSound();
            }
            default -> {}
        }

        if (pGameOverWindow != null) {
            if (pGameOverWindow.toggleAndTestFinished())
                pGameOverWindow = GUIWindow.release(pGameOverWindow);
            return;
        }

        switch (current_screen_type) {
            case SCREEN_GAME -> {
                if (pGUIWindow_CastTargetedSpell == null) {
                    new OnButtonClick(new Vec2i(602, 450), ZERO_SIZE, GUIButton.pBtn_GameSettings, "", false);
                    engine._messageQueue.clear();
                    _menu.MenuLoop();
                } else {
                    cancelTargetedSpell();
                }
            }
            case SCREEN_MENU, SCREEN_SAVEGAME, SCREEN_LOADGAME, SCREEN_OPTIONS, SCREEN_VIDEO_OPTIONS,
                    SCREEN_KEYBOARD_OPTIONS -> {} // Handled by the menu loop.
            case SCREEN_CASTING -> {
                finishEnchanting();
                onEscape();
            }
            case SCREEN_BOOKS -> {
                gameTimer.setPaused(false);
                onEscape();
            }
            case SCREEN_CHEST_INVENTORY -> current_screen_type = ScreenType.SCREEN_CHEST;
            case SCREEN_CHEST -> {
                pGUIWindow_CurrentChest = GUIWindow.release(pGUIWindow_CurrentChest);
                current_screen_type = ScreenType.SCREEN_GAME;
                gameTimer.setPaused(false);
            }
            case SCREEN_REST -> {
                closeRestScreen();
                onEscape();
            }
            case SCREEN_SHOP_INVENTORY -> {
                closeCurrentMenu();
                current_screen_type = ScreenType.SCREEN_HOUSE;
            }
            case SCREEN_HOUSE -> leaveHouse();
            case SCREEN_INPUT_BLV -> {
                // TODO(Nik-RE-dev): what is this? 153 is HOUSE_EARTH_GUILD_STONE_CITY.
                if (uCurrentHouse_Animation == 153)
                    UIHouses.playHouseSound(HouseId.HOUSE_EARTH_GUILD_STONE_CITY,
                            HouseSoundType.HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY);
                pMediaPlayer.Unload();
                dismissPendingNpc();
                GUIWindow.DialogueEnding();
                current_screen_type = ScreenType.SCREEN_GAME;
            }
            case SCREEN_NPC_DIALOGUE -> {
                dismissPendingNpc();
                GUIWindow.DialogueEnding();
                current_screen_type = ScreenType.SCREEN_GAME;
            }
            case SCREEN_BRANCHLESS_NPC_DIALOG -> {
                engine._statusBar.clearEvent();
                GUIWindow_BranchlessDialogue.releaseBranchlessDialogue();
            }
            case SCREEN_CHANGE_LOCATION -> {
                clampPartyToMap();
                pMediaPlayer.Unload();
                GUIWindow.DialogueEnding();
                onEscape();
            }
            case SCREEN_VIDEO -> pMediaPlayer.Unload();
            case SCREEN_CHARACTERS -> {
                UICharacter.CharacterUI_ReleaseButtons();
                characterRecord().releaseAwardsScrollBar();
                onEscape();
            }
            case SCREEN_SPELL_BOOK, SCREEN_QUICK_REFERENCE, SCREEN_DEBUG -> onEscape();
            default -> {
                assert false : "Unexpected screen " + current_screen_type;
                onEscape();
            }
        }
    }

    private static void finishEnchanting() {
        if (enchantingActiveCharacter != -1) {
            pParty.setActiveCharacterIndex(enchantingActiveCharacter);
            pParty.switchToNextActiveCharacter();
            enchantingActiveCharacter = -1;
            if (pParty.bTurnBasedModeOn)
                pTurnEngine.ApplyPlayerAction();
            AfterEnchClickEventId = UIMessageType.UIMSG_0;
            AfterEnchClickEventSecondParam = 0;
            AfterEnchClickEventTimeout = new Duration();
        }
        Item item = Item.ptr_50C9A4_ItemToEnchant;
        if (item != null && item.itemId != ItemId.ITEM_NULL) {
            item.flags = item.flags.without(ItemFlag.ITEM_ENCHANT_ANIMATION_MASK);
            ItemEnchantmentTimer = new Duration();
            Item.ptr_50C9A4_ItemToEnchant = null;
        }
    }

    private static void closeRestScreen() {
        if (GUIWindow_Rest.currentRestType != RestType.REST_NONE) {
            Party.Rest(GUIWindow_Rest.remainingRestTime);
            for (OeCharacter character : pParty.pCharacters)
                character.conditions.reset(Condition.CONDITION_SLEEP);
        }
        var sky = OutdoorLocation.rest_ui_sky_frame_current;
        if (sky != null) {
            assets.evict(sky);
            OutdoorLocation.rest_ui_sky_frame_current = null;
        }

        if (LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            OutdoorLocation.pOutdoor.UpdateSunlightVectors();
            OutdoorLocation.pOutdoor.UpdateFog();
        }
        GUIWindow_Rest.remainingRestTime = new Duration();
        GUIWindow_Rest.currentRestType = RestType.REST_NONE;
    }

    private void leaveHouse() {
        if (uGameState == GameState.GAME_STATE_CHANGE_LOCATION) {
            UIHouses.houseDialogueGoBackToTop();
        } else if (UIHouses.houseDialogueGoBack()) {
            return;
        }
        window_SpeakInHouse.playHouseGoodbyeSpeech();
        pAudioPlayer.playHouseSound(SoundId.SOUND_WoodDoorClosing, false);
        pMediaPlayer.Unload();

        onEscape();
    }

    private static void scrollNpcPanel(boolean right) {
        if (right) {
            int y = 179 + (pParty.alignment == PartyAlignment.PartyAlignment_Evil ? 2 : 0);
            new OnButtonClick(new Vec2i(626, y), ZERO_SIZE, GUIButton.pBtn_NPCRight);
            int maxScrollPosition = (pParty.pHirelings[0].name.isEmpty() ? 0 : 1)
                    + (pParty.pHirelings[1].name.isEmpty() ? 0 : 1)
                    + Byte.toUnsignedInt(pParty.cNonHireFollowers) - 2;
            if (pParty.hirelingScrollPosition < maxScrollPosition)
                ++pParty.hirelingScrollPosition;
        } else {
            new OnButtonClick(new Vec2i(469, 179), ZERO_SIZE, GUIButton.pBtn_NPCLeft);
            if (pParty.hirelingScrollPosition > 0)
                --pParty.hirelingScrollPosition;
        }
        GameUI_DrawHiredNPCs();
    }

    private void enterOrExitIndoor() {
        assert pDialogueWindow != null && pDialogueWindow.eWindowType == WindowType.WINDOW_INDOOR_ENTRY_EXIT;
        var window = (GUIWindow_IndoorEntryExit) pDialogueWindow;
        MapDestination destination = window.destination();
        var continuation = window.continuation();

        engine._messageQueue.clear();
        pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);

        if (MPlayer.pMovie_Track != null)
            pMediaPlayer.Unload();
        GUIWindow.DialogueEnding();

        boolean stayingPut = false;
        if (destination.map() != MapId.MAP_INVALID) {
            boolean leavingArena = engine._currentLoadedMapId == MapId.MAP_ARENA;
            Processor.onMapLeave();
            Engine.startMapTransition(destination);
            if (leavingArena)
                pParty.playing_time = pParty.playing_time.plus(Duration.fromDays(4));
        } else {
            Optional<PartyPlacement> placement = destination.resolvePlacement();
            if (placement.isPresent())
                PartyPlacement.placeParty(placement.get());
            else
                stayingPut = true;
        }

        Engine.PlayButtonClickSound();
        GUIWindow.DialogueEnding();
        Engine.back_to_game();
        onEscape();
        if (stayingPut)
            Processor.runEvent(continuation.context(), continuation.step()); // Can open another dialogue.
    }

    private static void travelByFoot() {
        engine._messageQueue.clear();

        pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
        MapDestination destination = OutdoorLocation.pOutdoor
                .getTravelDestination((int) pParty.pos.x(), (int) pParty.pos.y());
        if (!engine.IsUnderwater() && pParty.bFlying != 0 || destination.map() == MapId.MAP_INVALID) {
            Engine.PlayButtonClickSound();
            clampPartyToMap();
            GUIWindow.DialogueEnding();
            current_screen_type = ScreenType.SCREEN_GAME;
            return;
        }

        GUIWindow.DialogueEnding();
        pAudioPlayer.stopSounds();
        gameTimer.setPaused(true);
        SaveLoad.autoSave();
        uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
        engine._pendingTransition = destination;
        // TODO(Nik-RE-dev): the party rests and heals even if it has no food.
        Party.restAndHeal(Duration.fromDays(Party.getTravelTime()));
        if (pParty.GetFood() > 0) {
            pParty.restAndHeal();
            if (pParty.GetFood() < Party.getTravelTime())
                makePartyWeak();
            pParty.TakeFood(Party.getTravelTime());
        } else {
            makePartyWeak();
        }
    }

    private void castTelekinesis() {
        engine._messageQueue.clear();
        Pid pid = engine.PickMouseForTargeting().pid();
        int id = pid.id();
        boolean interactionPossible = switch (pid.type()) {
            case OBJECT_Actor -> Actor.pActors.get(id).aiState == AIState.Dead;
            case OBJECT_Sprite -> !SpriteObject.pSpriteObjects.get(id).IsUnpickable();
            case OBJECT_Decoration -> {
                var decoration = LevelDecoration.pLevelDecorations.get(id);
                yield decoration.uEventID != 0 || decoration.IsInteractive();
            }
            case OBJECT_Face -> {
                var face = LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR
                        ? OutdoorLocation.pOutdoor.face(pid) : IndoorLocation.pIndoor.faces.get(id);
                yield face.Clickable() && face.eventId != 0;
            }
            default -> false;
        };
        if (interactionPossible) {
            CastSpellInfo.spellTargetPicked(pid, -1);
            closeTargetedSpellWindow();
        }
    }

    private static void continueAfterGameOver() {
        pAudioPlayer.stopSounds();
        SaveLoad.autoSave();

        pParty.pos = new Vec3f(-17331, 12547, 465); // Respawn point in Harmondale.
        pParty.velocity = new Vec3f();
        pParty._viewYaw = 0;
        pParty.uFallStartZ = (int) pParty.pos.z();
        pParty._viewPitch = 0;

        engine._pendingTransition = new MapDestination(MapId.MAP_HARMONDALE,
                new PartyPlacement(pParty.pos, pParty._viewYaw, pParty._viewPitch, 0));
        Engine.PrepareWorld(1);
        Actor.InitializeActors();

        uGameState = GameState.GAME_STATE_PLAYING;

        for (OeCharacter character : pParty.pCharacters)
            character.playEmotion(PortraitId.PORTRAIT_WIDE_SMILE, new Duration());
    }

    private static void rentRoom(HouseId tavern) {
        assert HouseEnumFunctions.isTavern(tavern);

        window_SpeakInHouse = GUIWindow.release(window_SpeakInHouse);
        setCurrentMenu(new GUIWindow_Rest());

        Duration restTime = Engine.timeUntilDawn().plus(Duration.fromHours(1));
        if (tavern == HouseId.HOUSE_TAVERN_DEYJA || tavern == HouseId.HOUSE_TAVERN_PIT
                || tavern == HouseId.HOUSE_TAVERN_MOUNT_NIGHON)
            restTime = restTime.plus(Duration.fromHours(12));
        GUIWindow_Rest.remainingRestTime = restTime;
        startHealingRest();
    }

    private void openRestWindow() {
        engine._messageQueue.clear();
        if (current_screen_type != ScreenType.SCREEN_GAME)
            return;
        closeTargetedSpellWindow();

        boolean hostilesNear = Actor.CheckActors_proximity();
        if (pParty.bTurnBasedModeOn) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_CANT_REST_IN_TURN_BASED_MODE);
            return;
        }

        boolean airborne = pParty.uFlags.has(PartyFlag.PARTY_FLAG_AIRBORNE);
        boolean onWater = pParty.uFlags.has(PartyFlag.PARTY_FLAG_STANDING_ON_WATER);
        if (!hostilesNear) {
            if (!airborne && !onWater) {
                setCurrentMenu(new GUIWindow_Rest());
                return;
            }
            if (airborne)
                MM_TRACE("Party is airborne");
            if (onWater)
                MM_TRACE("Party on water");
        }

        engine._statusBar.setEvent(airborne || onWater
                ? LstrId.LSTR_YOU_CANT_REST_HERE : LstrId.LSTR_THERE_ARE_HOSTILE_ENEMIES_NEAR);
        if (pParty.hasActiveCharacter())
            pParty.activeCharacter().playReaction(SpeechId.SPEECH_CANT_REST_HERE);
    }

    private static void rest8Hours() {
        if (GUIWindow_Rest.currentRestType != RestType.REST_NONE) {
            error(LstrId.LSTR_YOU_ARE_ALREADY_RESTING);
            return;
        }
        int food = GUIWindow_Rest.foodRequiredToRest;
        if (pParty.GetFood() < food) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_FOOD_TO_REST);
            if (pParty.hasActiveCharacter() && pParty.activeCharacter().CanAct())
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_NOT_ENOUGH_FOOD);
            return;
        }

        putPartyToSleep(pParty.GetPlayingTime());
        assert engine._currentLoadedMapId != MapId.MAP_INVALID;
        var mapData = MapTable.pMapTable.pInfos.get(engine._currentLoadedMapId);

        // Encounters when resting.
        if (grng.random(100) + 1 <= mapData.encounterChance && !engine.config.debug.NoActors.value()) {
            int roll = grng.random(100) + 1;
            int encounterIndex;
            if (roll <= mapData.encounters[0].chance)
                encounterIndex = 0;
            else if (roll <= mapData.encounters[0].chance + mapData.encounters[1].chance)
                encounterIndex = 1;
            else
                encounterIndex = 2;

            if (IndoorLocation.SpawnEncounterMonsters(mapData, encounterIndex)) {
                pParty.pCharacters[grng.random(pParty.pCharacters.length)].conditions
                        .reset(Condition.CONDITION_SLEEP);
                Party.Rest(Duration.fromHours(1).plus(Duration.fromMinutes(grng.random(6))));
                GUIWindow_Rest.remainingRestTime = new Duration();
                GUIWindow_Rest.currentRestType = RestType.REST_NONE;

                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
                engine._statusBar.setEvent(LstrId.LSTR_ENCOUNTER);
                pAudioPlayer.playUISound(SoundId.SOUND_encounter);
                return;
            }
        }

        pParty.TakeFood(food);
        GUIWindow_Rest.remainingRestTime = Duration.fromHours(8);
        startHealingRest();
    }

    private static void setQuickSpell() {
        GUIButton button = GUIButton.pBtn_InstallRemoveSpell;
        new OnButtonClick(button.rect.topLeft(), ZERO_SIZE, button);
        if (!pParty.hasActiveCharacter())
            return;
        OeCharacter character = pParty.activeCharacter();
        SpellId selected = GUIWindow_Spellbook.spellbookSelectedSpell;
        if (selected == SpellId.SPELL_NONE || selected == character.uQuickSpell) {
            character.uQuickSpell = SpellId.SPELL_NONE;
            GUIWindow_Spellbook.spellbookSelectedSpell = SpellId.SPELL_NONE;
            pAudioPlayer.playUISound(SoundId.SOUND_fizzle);
            return;
        }
        character.uQuickSpell = selected;
        character.playReaction(SpeechId.SPEECH_SET_QUICK_SPELL);
    }

    private static void cycleSpellbookPage() {
        if (!pParty.hasActiveCharacter())
            return;
        OeCharacter character = pParty.activeCharacter();
        var pages = new ArrayList<MagicSchool>();
        int current = 0;
        for (MagicSchool page : SpellEnumFunctions.allMagicSchools()) {
            var skill = CharacterEnumFunctions.skillForMagicSchool(page);
            if (character.pActiveSkills.get(skill).exists() || engine.config.debug.AllMagic.value()) {
                if (character.lastOpenedSpellbookPage == page)
                    current = pages.size();
                pages.add(page);
            }
        }
        if (pages.isEmpty()) {
            pAudioPlayer.playUISound(vrng.randomBool() ? SoundId.SOUND_TurnPage2 : SoundId.SOUND_TurnPage1);
            return;
        }
        int step = keyboardInputHandler.IsSpellBackcycleToggled() ? -1 : 1;
        ((GUIWindow_Spellbook) pGUIWindow_CurrentMenu)
                .openSpellbookPage(pages.get(Math.floorMod(current + step, pages.size())));
    }

    private static void selectSpell(SpellId spell) {
        if (isMovementTurn() || !pParty.hasActiveCharacter())
            return;

        OeCharacter character = pParty.activeCharacter();
        if (!character.bHaveSpell.get(spell) && !engine.config.debug.AllMagic.value())
            return;

        if (GUIWindow_Spellbook.spellbookSelectedSpell == spell) {
            closeCurrentMenu();
            gameTimer.setPaused(false);
            current_screen_type = ScreenType.SCREEN_GAME;
            // The cast has to happen on the next frame, once the spell book is gone from the list of drawn objects
            // that some spells use to count actors.
            engine._messageQueue.addMessageNextFrame(UIMessageType.UIMSG_CastSpellFromBook, spell.value(),
                    pParty.activeCharacterIndex());
        } else {
            GUIWindow_Spellbook.spellbookSelectedSpell = spell;
        }
    }

    private void openSpellbook() {
        if (engine.IsUnderwater()) {
            error(LstrId.LSTR_YOU_CAN_NOT_DO_THAT_WHILE_YOU_ARE);
            return;
        }
        engine._messageQueue.clear();
        if (!pParty.hasActiveCharacter() || pParty.activeCharacter().timeToRecovery.ticks() != 0)
            return;
        if (toggleWindow(current_screen_type == ScreenType.SCREEN_SPELL_BOOK)) {
            new OnButtonClick(new Vec2i(476, 450), ZERO_SIZE, GUIButton.pBtn_CastSpell);
            setCurrentMenu(new GUIWindow_Spellbook());
        }
    }

    private static void skillUp(Skill skill) {
        OeCharacter character = pParty.activeCharacter();
        CombinedSkillValue skillValue = character.getSkillValue(skill);
        int cost = skillValue.level() + 1;

        if (character.uSkillPoints < cost) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_SKILL_POINTS);
        } else if (skillValue.level() < skills_max_level.get(skill)) {
            character.setSkillValue(skill, CombinedSkillValue.increaseLevel(skillValue));
            character.uSkillPoints -= cost;
            character.playReaction(SpeechId.SPEECH_SKILL_INCREASE);
            pAudioPlayer.playUISound(SoundId.SOUND_quest);
        } else {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_HAVE_ALREADY_MASTERED_THIS_SKILL);
        }
    }

    private void onPressSpace() {
        Pid pid = engine.PickKeyboard(engine.config.gameplay.KeyboardInteractionDepth.value(),
                Vis.vis_decoration_noevent_filter, Vis.vis_door_filter).pid();
        if (pid.packed() != 0)
            Interaction.DoInteractionWithTopmostZObject(pid);
    }

    /**
     * Stores the zoom in the config entry for the current level type and applies it.
     *
     * @param zoom                          New zoom, gets clamped to the limits of the current level type.
     */
    static void setMinimapZoom(int zoom) {
        if (LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            zoom = Math.clamp(zoom, 256, 4096);
            engine.config.settings.MinimapZoomIndoor.setValue(zoom);
        } else {
            zoom = Math.clamp(zoom, 512, 2048);
            engine.config.settings.MinimapZoomOutdoor.setValue(zoom);
        }
        viewparams.uMinimapZoom = zoom;
    }
}
