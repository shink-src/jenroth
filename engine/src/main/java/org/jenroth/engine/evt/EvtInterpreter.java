package org.jenroth.engine.evt;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_STARTED;
import static org.jenroth.engine.MapId.MAP_COLONY_ZOD;
import static org.jenroth.engine.MapId.MAP_INVALID;
import static org.jenroth.engine.MapStartPoint.MAP_START_POINT_PARTY;
import static org.jenroth.engine.Mm7_data.bDialogueUI_InitializeActor_NPC_ID;
import static org.jenroth.engine.Mm7_data.branchless_dialogue_str;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Mm7_data.uCurrentHouse_Animation;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.QuestBit.QBIT_TALKED_TO_ROLAND;
import static org.jenroth.engine.data.HouseId.HOUSE_INVALID;
import static org.jenroth.engine.data.SoundId.SOUND_teleport;
import static org.jenroth.engine.data.SoundPlaybackMode.SOUND_MODE_UI;
import static org.jenroth.engine.evt.EvtEnumFunctions.isPartyVariable;
import static org.jenroth.engine.evt.EvtEnumFunctions.isSingleCharacter;
import static org.jenroth.engine.evt.EvtFlowType.EVT_FLOW_JUMP;
import static org.jenroth.engine.evt.EvtFlowType.EVT_FLOW_NEXT;
import static org.jenroth.engine.evt.EvtFlowType.EVT_FLOW_STOP;
import static org.jenroth.engine.evt.EvtFlowType.EVT_FLOW_YIELD;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_GLOBAL;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_ACTIVE;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PARTY;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_RANDOM;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_NONE;
import static org.jenroth.engine.evt.EvtVariable.VAR_PlayerItemInHands;
import static org.jenroth.engine.evt.EvtVariables.addEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.compareEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.isEvtVariableValueValid;
import static org.jenroth.engine.evt.EvtVariables.setEvtVariable;
import static org.jenroth.engine.evt.EvtVariables.subtractEvtVariable;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE;
import static org.jenroth.engine.objects.Mastery.MASTERY_NONE;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.library.logger.Logger.MM_ERROR;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.List;
import java.util.Optional;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.objects.AIDirection;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.ChestFlag;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.MonsterTier;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.spells.Spells;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.GUIProgressBar;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.ui.GUIWindow_BranchlessDialogue;
import org.jenroth.gui.ui.GUIWindow_IndoorEntryExit;
import org.jenroth.gui.ui.UIDialogue;
import org.jenroth.gui.ui.UIHouses;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.media.MPlayer;
import org.jenroth.utility.math.TrigTableLookup;
import org.jenroth.utility.string.Transformations;

// TODO(captainurist): split the state of a running event (context, instructions, step, target character, transition,
//                     topic result) from the interpretation of an instruction, and drop isValid() for
//                     EvtProgram.hasEvent().
public class EvtInterpreter {
    private EvtContext _context = new EvtContext();
    private boolean _isValid = false;
    private List<EvtInstruction> _instructions = List.of();
    private boolean _canShowTopic = true;
    private EvtTransition _transition = EVT_TRANSITION_NONE;
    private EvtTargetCharacter _who = CHOOSE_PARTY;

    /**
     * Spawns monsters of one of the current map's encounters at {@code pos}, turned to face the party. Spawns nothing
     * while {@code GetAlertStatus()} is true.
     *
     * @param encounterIndex                Index into the current map's {@code MapData.encounters}.
     * @param tier                          Tier of the monsters, {@code MONSTER_TIER_INVALID} to roll a tier for each
     *                                      monster.
     * @param countOverride                 Number of monsters before {@code spawn_count_multiplier} applies, -1 for no
     *                                      override.
     * @param pos                           Where to spawn the monsters.
     * @param group                         Actor group of the monsters.
     * @param uniqueNameIndex               Index into {@code MonsterStats.uniqueNames}, 0 for the monsters' own name.
     */
    //----- (00448CF4) --------------------------------------------------------
    public static void spawnMonsters(int encounterIndex, MonsterTier tier, int countOverride, Vec3f pos, int group,
            int uniqueNameIndex) {
        if (engine._currentLoadedMapId == MAP_INVALID || engine.config.debug.NoActors.value())
            return;

        SpawnPoint spawn = new SpawnPoint();
        spawn.position = pos;
        spawn.group = group;
        spawn.type = ObjectType.OBJECT_Actor;
        // TODO(captainurist): Unchecked, a bad encounter or tier spawns another encounter or tier, or nothing.
        spawn.monsterIndex = 1 + encounterIndex + 3 * tier.value();

        int oldNumActors = pActors.size();
        Actor.SpawnEncounter(pMapTable.pInfos.get(engine._currentLoadedMapId), spawn, countOverride);

        AIDirection direction = Actor.GetDirectionInfo(pos, pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel)));
        // TODO(captainurist): Monsters that AllocateActor puts into removed slots at the actor limit don't get the yaw
        //                     or the name.
        for (int i = oldNumActors; i < pActors.size(); ++i) {
            pActors.get(i).yawAngle = direction.uYawAngle;
            pActors.get(i).uniqueNameIndex = uniqueNameIndex;
        }
    }

    /**
     * @param season                        Season to check.
     * @param month                         Month of the year, counted from 0.
     * @param dayOfMonth                    Day of the month, counted from 0.
     * @return                              Whether the date is in the season.
     */
    //----- (004465DF) --------------------------------------------------------
    static boolean isInSeason(Season season, int month, int dayOfMonth) {
        int monthPlusOne = month + 1;
        int daysPlusOne = dayOfMonth + 1;

        return switch (season) {
            case SEASON_WINTER -> monthPlusOne == 12 && daysPlusOne >= 21
                    || monthPlusOne == 1 || monthPlusOne == 2
                    || monthPlusOne == 3 && daysPlusOne <= 20;
            case SEASON_AUTUMN -> monthPlusOne == 9 && daysPlusOne >= 21
                    || monthPlusOne == 10 || monthPlusOne == 11
                    || monthPlusOne == 12 && daysPlusOne <= 20;
            case SEASON_SUMMER -> monthPlusOne == 6 && daysPlusOne >= 21
                    || monthPlusOne == 7 || monthPlusOne == 8
                    || monthPlusOne == 9 && daysPlusOne <= 20;
            case SEASON_SPRING -> monthPlusOne == 3 && daysPlusOne >= 21
                    || monthPlusOne == 4 || monthPlusOne == 5
                    || monthPlusOne == 6 && daysPlusOne <= 20;
        };
    }

    /**
     * @param context                       Event to run, and what it runs for.
     * @param program                       Events of the evt file that {@code context.source()} names.
     */
    public void prepare(EvtContext context, EvtProgram program) {
        _context = context;

        program.dump(context.eventId(), context.source());

        _isValid = program.hasEvent(context.eventId());
        _instructions = _isValid ? List.copyOf(program.function(context.eventId())) : List.of();
    }

    /**
     * @param startStep                     Step to start from.
     * @return                              Whether the event started a map transition. If it did, the caller has to
     *                                      run the map's leave events.
     */
    public EvtTransition execute(int startStep) {
        assert startStep >= 0;

        if (_context.eventId() == 0 || _instructions.isEmpty())
            return EVT_TRANSITION_NONE;

        int step = startStep;

        _who = !pParty.hasActiveCharacter() ? CHOOSE_RANDOM : CHOOSE_ACTIVE;

        while (step != -1)
            step = executeStep(step);

        return _transition;
    }

    /**
     * Runs only the commands that decide whether an NPC's scripted topic is listed, {@code OnCanShowDialogItemCmp},
     * {@code SetCanShowDialogItem} and {@code EndCanShowDialogItem}, and skips the rest.
     *
     * @return                              Whether the topic is listed. A script that never decides lists it.
     */
    public boolean canShowTopic() {
        if (_context.eventId() == 0)
            return false;

        int step = 0;
        while (step != -1)
            step = checkTopicStep(step);

        return _canShowTopic;
    }

    /**
     * @return                              Whether the event exists, even if it has no instructions.
     */
    public boolean isValid() {
        return _isValid;
    }

    /**
     * @param ir                            Instruction to run.
     * @return                              Where the event goes after this instruction.
     */
    public EvtFlow executeInstruction(EvtInstruction ir) {
        switch (ir.opcode) {
            case EVENT_Exit:
                return new EvtFlow(EVT_FLOW_STOP);
            case EVENT_MouseOver, EVENT_LocationName:
                assert false; // EvtProgram keeps these out of the instructions of an event.
                break;
            case EVENT_OpenChest:
                if (!Chest.open(ir.data.chest_id, _context.objectPid()))
                    return new EvtFlow(EVT_FLOW_STOP);
                break;
            case EVENT_SetSnow:
                if (!ir.data.snow_descr.is_nop)
                    pWeather.bRenderSnow = ir.data.snow_descr.is_enable;
                break;
            case EVENT_ShowMovie:
                showMovie(ir);
                break;
            case EVENT_ShowFace:
                for (OeCharacter character : iterateCharacters(ir.who(), vrng))
                    character.playEmotion(ir.data.portrait_id(), new Duration());
                break;
            case EVENT_ReceiveDamage:
                for (OeCharacter character : iterateCharacters(ir.who(), grng))
                    character.receiveDamage(ir.data.damage_descr.damage, ir.data.damage_descr.damage_type());
                break;
            case EVENT_CharacterAnimation:
                for (OeCharacter character : iterateCharacters(ir.who(), vrng))
                    character.playReaction(ir.data.speech_id());
                break;
            case EVENT_Compare:
                if (!validateVariableValue(ir))
                    break;
                for (OeCharacter character : iterateCharacters(_who, ir.data.variable_descr.type(), grng))
                    if (compareEvtVariable(character, ir.data.variable_descr.type(), ir.data.variable_descr.value))
                        return new EvtFlow(EVT_FLOW_JUMP, ir.target_step);
                break;
            case EVENT_Add:
                if (!validateVariableValue(ir))
                    break;
                // TODO(captainurist): move this workaround into patched event data, and add the OnMapReload step
                //                     from GrayFace's d27.evt that re-applies the empty cage sprite once the quest
                //                     bit is set. The sprite isn't saved, so after a reload the cage shows Roland
                //                     until the next click.
                if (_context.eventId() == 376 && ir.data.variable_descr.type() == VAR_PlayerItemInHands
                        && pParty._questBits.test(QBIT_TALKED_TO_ROLAND) && isInMap(MAP_COLONY_ZOD))
                    break; // Roland's cage script adds the key on every click, it never checks the quest bit.
                for (OeCharacter character : iterateCharacters(_who, ir.data.variable_descr.type(), grng))
                    addEvtVariable(character, ir.data.variable_descr.type(), ir.data.variable_descr.value);
                break;
            case EVENT_Subtract:
                if (!validateVariableValue(ir))
                    break;
                if (!subtractVariable(ir.data.variable_descr.type(), ir.data.variable_descr.value))
                    return new EvtFlow(EVT_FLOW_STOP);
                break;
            case EVENT_Set:
                if (!validateVariableValue(ir))
                    break;
                for (OeCharacter character : iterateCharacters(_who, ir.data.variable_descr.type(), grng))
                    setEvtVariable(character, ir.data.variable_descr.type(), ir.data.variable_descr.value);
                break;
            case EVENT_RandomGoTo: {
                int index = grng.random(ir.data.random_goto_descr.random_goto_len);
                return new EvtFlow(EVT_FLOW_JUMP, ir.data.random_goto_descr.random_goto[index]);
            }
            case EVENT_InputString:
                // TODO(Nik-RE-dev): this event is not used in MM7. In GrayFace's data it's called "Question" and must
                //                   have additional arguments that control where events executions must be continued
                //                   on correct/incorrect input.
                assert false;
                return new EvtFlow(EVT_FLOW_STOP);
            case EVENT_OnTimer, EVENT_OnMapReload, EVENT_OnLongTimer, EVENT_OnMapLeave:
                // Trigger, must be skipped but can be encountered in vanilla
                return new EvtFlow(EVT_FLOW_STOP);
            case EVENT_ForPartyMember:
                _who = ir.who();
                break;
            case EVENT_Jmp:
                return new EvtFlow(EVT_FLOW_JUMP, ir.target_step);
            case EVENT_SetNPCTopic: {
                NPCData npc = pNPCStats.pNPCData[ir.data.npc_topic_descr.npc_id];
                int eventId = ir.data.npc_topic_descr.event_id;
                switch (ir.data.npc_topic_descr.index) {
                    case 0 -> npc.dialogue_1_evt_id = eventId;
                    case 1 -> npc.dialogue_2_evt_id = eventId;
                    case 2 -> npc.dialogue_3_evt_id = eventId;
                    case 3 -> npc.dialogue_4_evt_id = eventId;
                    case 4 -> npc.dialogue_5_evt_id = eventId;
                    case 5 -> npc.dialogue_6_evt_id = eventId;
                    default -> {}
                }
                if (ir.data.npc_topic_descr.npc_id == 8 && eventId == 78) {
                    UIHouses.houseDialogueGoBack();
                    GUIWindow.window_SpeakInHouse = GUIWindow.release(GUIWindow.window_SpeakInHouse);
                    if (UIHouses.enterHouse(HouseId.HOUSE_DARK_GUILD_PIT)) {
                        UIHouses.createHouseUI(HouseId.HOUSE_DARK_GUILD_PIT);
                        current_npc_text = pNPCTopics[90].pText;
                    }
                }
                break;
            }
            case EVENT_MoveNPC:
                pNPCStats.pNPCData[ir.data.npc_move_descr.npc_id].house = ir.data.npc_move_descr.location_id;
                break;
            case EVENT_ChangeEvent: {
                // The operand is the absolute id of the global event to run on the next click, and the byte in
                // decorVars stores it relative to the dispatch base of 380. The -124 is -380 folded through the
                // mod-256 store, so the round trip only works for ids in [380, 635], and all shipped MM6 and MM7
                // records fit - every non-zero operand in both games' evt files is in [383, 443]. MM8 data doesn't fit.
                // Its global.evt uses ids 268-289 and 531-570, and its engine maps them piecewise - states 0-21 are
                // events 268-289, states 23-62 are events 531-570, everything else passes through unchanged. Read out of
                // the PS2 SLPS_250.31 binary at 0xa33e0 and 0xa3418, the PC MM8.exe is presumed to match.
                // TODO(captainurist): make the state<->event mapping per-game before feeding MM8 data through here, and
                //                     spell the MM7 store as -380 while at it.
                if (_context.objectPid().type() != ObjectType.OBJECT_Decoration) {
                    MM_ERROR("Skipping step {} of evt event {}, ChangeEvent ran without a decoration", ir.step,
                            _context.eventId());
                    break;
                }
                LevelDecoration decoration = pLevelDecorations.get(_context.objectPid().id());
                if (ir.data.event_id != 0) {
                    Processor.deps.decorVars()[decoration.eventVarId] = (byte) (ir.data.event_id - 124);
                } else {
                    Processor.deps.decorVars()[decoration.eventVarId] = 0;
                    decoration.uFlags = decoration.uFlags.with(LEVEL_DECORATION_INVISIBLE);
                }
                break;
            }
            case EVENT_SetNPCGroupNews:
                pNPCStats.pGroups[ir.data.npc_groups_descr.groups_id] = ir.data.npc_groups_descr.group;
                break;
            case EVENT_SetNPCGreeting: {
                NPCData npc = pNPCStats.pNPCData[ir.data.npc_descr.npc_id];
                npc.flags = npc.flags.without(NpcFlag.NPC_GREETED_FIRST).without(NpcFlag.NPC_GREETED_SECOND);
                npc.greetingIndex = ir.data.npc_descr.greeting;
                break;
            }
            case EVENT_ToggleChestFlag:
                for (ChestFlag flag : ChestFlag.values())
                    if (ir.data.chest_flag_descr.flag.has(flag))
                        Chest.toggleFlag(ir.data.chest_flag_descr.chest_id, flag, ir.data.chest_flag_descr.is_set);
                break;
            case EVENT_SetActorGroup, EVENT_ChangeGroup, EVENT_ChangeGroupAlly:
                // TODO: enconunter and process
                assert false;
                break;
            // None of these appear in MM7 data.
            case EVENT_OnDateTimer, EVENT_EnableDateTimer, EVENT_StopAnimation, EVENT_CheckItemsCount,
                    EVENT_RemoveItems, EVENT_SpecialJump, EVENT_IsTotalBountyHuntingAwardInRange, EVENT_IsNPCInParty:
                assert false;
                break;
            case EVENT_SpeakInHouse:
                if (UIHouses.enterHouse(ir.data.house_id)) {
                    pAudioPlayer.playHouseSound(SoundId.SOUND_enter, false);
                    HouseId houseId = HouseId.HOUSE_JAIL;
                    if (uCurrentHouse_Animation != 167) // TODO: magic number
                        houseId = ir.data.house_id;
                    UIHouses.createHouseUI(houseId);
                }
                break;
            case EVENT_PressAnyKey:
                GUIWindow_BranchlessDialogue.startBranchlessDialogue(ir.opcode, continuation(ir.step + 1));
                return new EvtFlow(EVT_FLOW_YIELD);
            case EVENT_StatusText:
                if (_context.source() == EVT_SOURCE_GLOBAL) {
                    // TODO(captainurist): log an error on an out of range topic id here and in ShowMessage, the
                    //                     pNPCTopics lookups don't check at all.
                    if (!_context.objectPid().isValid()) // An NPC topic.
                        current_npc_text = pNPCTopics[ir.data.text_id - 1].pText;
                    if (!_context.duringMapLoad())
                        Processor.deps.setStatusEvent(pNPCTopics[ir.data.text_id - 1].pText);
                } else if (!_context.duringMapLoad()) {
                    Processor.deps.setStatusEvent(Processor.deps.levelString(ir.data.text_id));
                }
                break;
            case EVENT_ShowMessage:
                branchless_dialogue_str = "";
                if (_context.source() == EVT_SOURCE_GLOBAL)
                    current_npc_text = pNPCTopics[ir.data.text_id - 1].pText;
                else
                    branchless_dialogue_str = Processor.deps.levelString(ir.data.text_id);
                break;
            case EVENT_PlaySound:
                // TODO(captainurist): ir.data.sound_descr.x, ir.data.sound_descr.y used to be passed in.
                pAudioPlayer.playSound(ir.data.sound_descr.sound_id, SOUND_MODE_UI);
                break;
            case EVENT_MoveToMap: {
                var descr = ir.data.move_map_descr;
                if (!descr.house_id.equals(HOUSE_INVALID) || descr.exit_pic_id != 0) {
                    // TODO(pskelton): Fix #1890 this should be a data mod
                    if (pIndoor.filename.equals("d20.blv") && _context.eventId() == 501)
                        descr.z = 3088;

                    GUIWindow.pDialogueWindow = new GUIWindow_IndoorEntryExit(descr.house_id, descr.exit_pic_id,
                            moveToMapDestination(ir, ir.str), ir.str, continuation(ir.step + 1));
                    return new EvtFlow(EVT_FLOW_YIELD);
                }

                // TODO(pskelton): Fix #2117 this should be a data mod
                String mapName = pIndoor.filename.equals("d25.blv") && _context.eventId() == 451 && ir.step == 1
                        ? "out06.odm" : ir.str;

                // TODO(pskelton): Fix #2117 this should be a data mod - the RandomGoTo targets fall through into
                //                 each other, only the first one should run.
                if (pIndoor.filename.equals("d25.blv") && _context.eventId() == 451
                        && engine._pendingTransition != null)
                    break;

                MapDestination destination = moveToMapDestination(ir, mapName);
                if (destination.map() == MAP_INVALID) { // Teleport within the map.
                    Optional<PartyPlacement> placement = destination.resolvePlacement();
                    if (placement.isPresent()) {
                        PartyPlacement.placeParty(placement.get());
                        pAudioPlayer.playUISound(SOUND_teleport);
                    }
                    break;
                }

                GUIProgressBar.pGameLoadingUI_ProgressBar.Initialize(_context.source() == EVT_SOURCE_GLOBAL
                        ? GUIProgressBar.Type.TYPE_Fullscreen : GUIProgressBar.Type.TYPE_Box);
                Engine.startMapTransition(destination);

                // TODO(captainurist): this should be a data mod. The Emerald Island ship sails to Harmondale for a
                //                     week, and the week passes after the autosave that startMapTransition writes.
                if (engine._currentLoadedMapId == MapId.MAP_EMERALD_ISLAND
                        && destination.map() == MapId.MAP_HARMONDALE) {
                    Party.Rest(Duration.fromDays(7));
                    pParty.restAndHeal();
                    pParty.days_played_without_rest = 0;
                }

                _transition = EVT_TRANSITION_STARTED;
                if (GUIWindow.current_screen_type == ScreenType.SCREEN_HOUSE) {
                    if (uGameState == GameState.GAME_STATE_CHANGE_LOCATION) {
                        UIHouses.houseDialogueGoBackToTop();
                        MPlayer.pMediaPlayer.Unload();
                        GUIWindow.window_SpeakInHouse = GUIWindow.release(GUIWindow.window_SpeakInHouse);
                        engine._messageQueue.clear();
                        GUIWindow.current_screen_type = ScreenType.SCREEN_GAME;
                        GUIWindow.pDialogueWindow = GUIWindow.release(GUIWindow.pDialogueWindow);
                    }
                    return new EvtFlow(EVT_FLOW_STOP);
                }
                break;
            }
            case EVENT_CheckSkill: {
                assert _who != CHOOSE_PARTY; // TODO(Nik-RE-dev): original code for this option is dubious
                var check = ir.data.check_skill_descr;
                for (OeCharacter character : iterateCharacters(_who, grng)) {
                    CombinedSkillValue val = character.getSkillValue(check.skill_type());
                    // TODO(captainurist): == for mastery is wrong, a grandmaster should pass a check for master.
                    //                     Vanilla compares masteries exactly too, and shipped scripts only ever check
                    //                     for grandmaster.
                    if (val.level() >= check.skill_level
                            && (check.skill_mastery() == MASTERY_NONE || val.mastery() == check.skill_mastery()))
                        return new EvtFlow(EVT_FLOW_JUMP, ir.target_step);
                }
                break;
            }
            case EVENT_CheckSeason:
                if (isInSeason(ir.data.season(), pParty.uCurrentMonth, pParty.uCurrentDayOfMonth))
                    return new EvtFlow(EVT_FLOW_JUMP, ir.target_step);
                break;
            case EVENT_GiveItem: {
                var give = ir.data.give_item_descr;
                Item item = new Item();
                pItemTable.generateItem(give.treasure_level(), give.treasure_type(), item);
                if (give.item_id() != ItemId.ITEM_NULL)
                    item.itemId = give.item_id();
                pParty.setHoldingItem(item);
                break;
            }
            case EVENT_ChangeDoorState:
                IndoorLocation.switchDoorAnimation(ir.data.door_descr.door_id, ir.data.door_descr.door_action());
                break;
            case EVENT_ToggleIndoorLight:
                pIndoor.toggleLight(ir.data.light_descr.light_id, ir.data.light_descr.is_enable ? 1 : 0);
                break;
            case EVENT_SetTexture:
                Engine.setTexture(ir.data.sprite_texture_descr.cog, ir.str);
                break;
            case EVENT_SetFacesBit:
                Engine.setFacesBit(ir.data.faces_bit_descr.cog, ir.data.faces_bit_descr.face_bit,
                        ir.data.faces_bit_descr.is_on);
                break;
            case EVENT_SetSprite:
                Engine.setDecorationSprite(ir.data.sprite_texture_descr.cog, ir.data.sprite_texture_descr.is_visible,
                        ir.str);
                break;
            case EVENT_SummonMonsters: {
                var summon = ir.data.monster_descr;
                int countOverride = summon.count > 0 ? summon.count : -1;
                spawnMonsters(summon.encounter - 1, summon.tier(), countOverride,
                        new Vec3f(summon.x, summon.y, summon.z), summon.group, summon.uniqueNameIndex);
                break;
            }
            case EVENT_SummonItem: {
                var summon = ir.data.summon_item_descr;
                SpriteObject.dropItemAt(summon.sprite, new Vec3f(summon.x, summon.y, summon.z), summon.speed,
                        summon.count, summon.random_rotate);
                break;
            }
            case EVENT_CastSpell: {
                var cast = ir.data.spell_descr;
                Spells.eventCastSpell(cast.spell_id(), cast.spell_mastery(), cast.spell_level,
                        new Vec3f(cast.fromx, cast.fromy, cast.fromz), new Vec3f(cast.tox, cast.toy, cast.toz));
                break;
            }
            case EVENT_SpeakNPC:
                if (!_context.duringMapLoad()) {
                    // TODO(pskeltonm): Fix #2223 stop tutorial message spam - should be data mod
                    if (engine._currentLoadedMapId == MapId.MAP_EMERALD_ISLAND && _context.eventId() >= 200
                            && _context.eventId() <= 218) {
                        if (engine._OE_transientVariables[_context.eventId() - 200] != 0)
                            break;
                        engine._OE_transientVariables[_context.eventId() - 200] = 1;
                    }

                    UIDialogue.initializeNPCDialogue(ir.data.npc_descr.npc_id, false);
                } else {
                    bDialogueUI_InitializeActor_NPC_ID = ir.data.npc_descr.npc_id;
                }
                break;
            case EVENT_ToggleActorFlag:
                for (ActorAttribute flag : ActorAttribute.values())
                    if (ir.data.actor_flag_descr.attr.has(flag))
                        Actor.toggleFlag(ir.data.actor_flag_descr.id, flag, ir.data.actor_flag_descr.is_set);
                break;
            case EVENT_ToggleActorGroupFlag:
                for (ActorAttribute flag : ActorAttribute.values())
                    if (ir.data.actor_flag_descr.attr.has(flag))
                        Actor.toggleActorGroupFlag(ir.data.actor_flag_descr.id, flag, ir.data.actor_flag_descr.is_set);
                break;
            case EVENT_NPCSetItem: {
                var item = ir.data.npc_item_descr;
                Actor.npcSetItem(item.id, item.item(), item.is_give ? 1 : 0);
                break;
            }
            case EVENT_SetActorItem: {
                var item = ir.data.npc_item_descr;
                Actor.giveItem(item.id, item.item(), item.is_give ? 1 : 0);
                break;
            }
            case EVENT_IsActorKilled:
                if (Actor.isActorKilled(ir.data.actor_descr.policy(), ir.data.actor_descr.param,
                        ir.data.actor_descr.num))
                    return new EvtFlow(EVT_FLOW_JUMP, ir.target_step);
                break;
            default:
                break;
        }

        return new EvtFlow(EVT_FLOW_NEXT);
    }

    private static void showMovie(EvtInstruction ir) {
        String movieName = Transformations.trimRemoveQuotes(ir.str);
        if (movieName.isEmpty())
            return;
        if (MPlayer.pMediaPlayer.IsMoviePlaying())
            MPlayer.pMediaPlayer.Unload();

        // Restore the screen type after the movie has played in case we are already in a house.
        ScreenType saveScreenType = GUIWindow.current_screen_type;
        MPlayer.pMediaPlayer.PlayFullscreenMovie(movieName);
        GUIWindow.current_screen_type = saveScreenType;

        if (movieName.equals("arbiter good")) {
            pParty.alignment = PartyAlignment.PartyAlignment_Good;
            GUIWindow.SetUserInterface(pParty.alignment);
        } else if (movieName.equals("arbiter evil")) {
            pParty.alignment = PartyAlignment.PartyAlignment_Evil;
            GUIWindow.SetUserInterface(pParty.alignment);
        }

        // Is this block needed anymore?
        if (!ir.data.movie_unknown_field || GUIWindow.current_screen_type == ScreenType.SCREEN_BOOKS) {
            if (GUIWindow.current_screen_type == ScreenType.SCREEN_BOOKS)
                GUIProgressBar.pGameLoadingUI_ProgressBar.Initialize(GUIProgressBar.Type.TYPE_Fullscreen);

            if (GUIWindow.current_screen_type == ScreenType.SCREEN_HOUSE)
                GuiDeps.deps.openAnimatedRoomMovie(uCurrentHouse_Animation);
        }
    }

    /**
     * @param step                          Step the event resumes from.
     * @return                              This event, paused until a dialogue closes.
     */
    private EvtContinuation continuation(int step) {
        // The loading screen is gone by the time the dialogue closes.
        return new EvtContinuation(
                new EvtContext(_context.source(), _context.eventId(), _context.objectPid(), false), step);
    }

    /**
     * @param step                          Step to run.
     * @return                              Step to run next, or -1 when the event is done.
     */
    private int executeStep(int step) {
        EvtInstruction ir = instructionAt(step);
        if (ir == null)
            return -1;

        EvtFlow flow = executeInstruction(ir);
        return switch (flow.type()) {
            case EVT_FLOW_STOP, EVT_FLOW_YIELD -> -1; // The dialogue the instruction opened holds the rest of the event.
            case EVT_FLOW_NEXT -> step + 1;
            case EVT_FLOW_JUMP -> flow.target();
        };
    }

    /**
     * @param step                          Step to check.
     * @return                              Step to check next, or -1 once the script has decided.
     */
    private int checkTopicStep(int step) {
        EvtInstruction ir = instructionAt(step);
        if (ir == null)
            return -1;

        switch (ir.opcode) {
            case EVENT_Exit, EVENT_EndCanShowDialogItem:
                return -1;
            case EVENT_OnCanShowDialogItemCmp:
                if (!validateVariableValue(ir))
                    break;
                for (OeCharacter player : pParty.pCharacters)
                    if (compareEvtVariable(player, ir.data.variable_descr.type(), ir.data.variable_descr.value))
                        return ir.target_step;
                break;
            case EVENT_SetCanShowDialogItem:
                _canShowTopic = ir.data.can_show_npc_dialogue;
                break;
            case EVENT_CanShowTopic_IsActorKilled:
                // TODO: enconunter and process
                assert false;
                break;
            default:
                break;
        }
        return step + 1;
    }

    /**
     * @param ir                            MoveToMap instruction.
     * @param mapName                       Map it names, empty or starting with a zero for the current map.
     * @return                              Where it sends the party. An all-zero position means the script isn't
     *                                      placing the party itself - on the current map it stays put, which is how the
     *                                      MM6 castle doors open their throne rooms without a teleport, and on another
     *                                      map it arrives at Party Start. Yaw, pitch and speed are ignored in that
     *                                      case, and every shipped record with a zero position has them at zero anyway.
     */
    static MapDestination moveToMapDestination(EvtInstruction ir, String mapName) {
        var descr = ir.data.move_map_descr;

        MapId map = !mapName.startsWith("0") && !mapName.isEmpty() ? pMapTable.GetMapInfo(mapName) : MAP_INVALID;
        if (descr.x != 0 || descr.y != 0 || descr.z != 0)
            return new MapDestination(map, new PartyPlacement(new Vec3f(descr.x, descr.y, descr.z),
                    descr.yaw != -1 ? descr.yaw & TrigTableLookup.uDoublePiMask : -1, descr.pitch, descr.zspeed));
        if (map != MAP_INVALID)
            return new MapDestination(map, MAP_START_POINT_PARTY); // Shipped MM6 doors name the map and nothing else.
        return new MapDestination();
    }

    /**
     * @param who                           Characters that a command targets.
     * @param rng                           Random engine for a random pick.
     * @return                              The targeted characters.
     */
    private static List<OeCharacter> iterateCharacters(EvtTargetCharacter who, RandomEngine rng) {
        if (isSingleCharacter(who))
            return List.of(pParty.pCharacters[who.value()]);
        if (who == CHOOSE_ACTIVE) {
            if (pParty.hasActiveCharacter())
                return List.of(pParty.activeCharacter());
            return List.of(pParty.pCharacters[rng.random(4)]); // Nobody is active while all four characters recover.
        }
        if (who == CHOOSE_PARTY)
            return List.of(pParty.pCharacters);
        assert who == CHOOSE_RANDOM;
        return List.of(pParty.pCharacters[rng.random(4)]);
    }

    /**
     * @param who                           Characters that a variable command targets.
     * @param variable                      Variable of the command.
     * @param rng                           Random engine for a random pick.
     * @return                              Characters to run the command for. For a party variable this is just the
     *                                      first targeted character, since the whole party shares one value.
     */
    private static List<OeCharacter> iterateCharacters(EvtTargetCharacter who, EvtVariable variable,
            RandomEngine rng) {
        List<OeCharacter> characters = iterateCharacters(who, rng);
        return isPartyVariable(variable) ? characters.subList(0, 1) : characters;
    }

    /**
     * @param variable                      Variable of a subtract command.
     * @param value                         Value of the command.
     * @return                              Whether the party had as much as the command asked for, which it may not
     *                                      for gold.
     */
    private boolean subtractVariable(EvtVariable variable, int value) {
        boolean result = true;

        // We had a couple issues with quest items not being removed from inventory, and the reason was that the
        // character target wasn't properly set in the script. Thus, we don't even check `_who` here and just try
        // to take the item from all characters. See issues #1808 and #1912.
        if (variable == VAR_PlayerItemInHands) {
            ItemId itemId = ItemId.of(value);
            for (OeCharacter character : pParty.pCharacters) {
                if (pParty.pPickedItem.itemId == itemId || character.inventory.find(itemId).isValid()) {
                    result = subtractEvtVariable(character, variable, value);
                    break; // Only take one item.
                }
            }
        } else {
            for (OeCharacter character : iterateCharacters(_who, variable, grng))
                if (!subtractEvtVariable(character, variable, value))
                    result = false;
        }

        return result;
    }

    /**
     * @param mapId                         Map to check for.
     * @return                              Whether that map is the loaded one. Only works for indoor maps.
     */
    private static boolean isInMap(MapId mapId) {
        return uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR
                && pIndoor.filename.equals(pMapTable.pInfos.get(mapId).fileName);
    }

    /**
     * Logs an error naming the event and step when the command's value is out of range for its variable.
     *
     * @param ir                            A compare, set, add or subtract command.
     * @return                              Whether the value is in range.
     */
    private boolean validateVariableValue(EvtInstruction ir) {
        if (isEvtVariableValueValid(ir.opcode, ir.data.variable_descr.type(), ir.data.variable_descr.value))
            return true;

        MM_ERROR("Skipping step {} of evt event {}, value {} is out of range for evt variable {}",
                ir.step, _context.eventId(), ir.data.variable_descr.value, ir.data.variable_descr.type);
        return false;
    }

    /**
     * @param step                          Step to look up.
     * @return                              Instruction at that step, or {@code null} if the event has none.
     */
    private EvtInstruction instructionAt(int step) {
        for (EvtInstruction ir : _instructions)
            if (ir.step == step)
                return ir;
        return null;
    }
}
