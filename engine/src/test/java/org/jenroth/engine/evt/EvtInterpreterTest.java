package org.jenroth.engine.evt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Mm7_data.bDialogueUI_InitializeActor_NPC_ID;
import static org.jenroth.engine.Mm7_data.branchless_dialogue_str;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.EvtOpcode.*;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PARTY;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PLAYER1;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PLAYER3;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_NONE;
import static org.jenroth.engine.evt.Season.SEASON_AUTUMN;
import static org.jenroth.engine.evt.Season.SEASON_SPRING;
import static org.jenroth.engine.evt.Season.SEASON_SUMMER;
import static org.jenroth.engine.evt.Season.SEASON_WINTER;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.BLVLight;
import org.jenroth.engine.graphics.DoorAction;
import org.jenroth.engine.graphics.DoorState;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.GuiDeps;
import org.jenroth.gui.ScreenType;
import org.jenroth.io.TextInputType;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.random.RandomEngine;
import org.jenroth.library.random.SequentialRandomEngine;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.NotPortedException;

class EvtInterpreterTest {
    private NPCStats savedNpcStats;
    private RandomEngine savedGrng;
    private Party savedParty;
    private IndoorLocation savedIndoor;
    private LevelType savedLevelType;
    private MapTable savedMapTable;
    private ArrayList<Actor> savedActors;
    private String savedNpcText;
    private String savedTopicText;
    private int savedSpeakingNpc;
    private AudioPlayer savedAudioPlayer;
    private final FakeEvtDeps deps = new FakeEvtDeps();
    private EvtDeps savedDeps;
    private ArrayList<LevelDecoration> savedDecorations;
    private String savedDialogueText;

    @BeforeEach
    void setUp() {
        savedDeps = Processor.deps;
        savedDecorations = LevelDecoration.pLevelDecorations;
        savedDialogueText = branchless_dialogue_str;
        Processor.deps = deps;
        savedNpcStats = NPCStats.pNPCStats;
        savedGrng = EngineRandom.grng;
        savedParty = pParty;
        savedIndoor = pIndoor;
        savedLevelType = LocationFunctions.uCurrentlyLoadedLevelType;
        savedMapTable = pMapTable;
        savedActors = Actor.pActors;
        savedNpcText = current_npc_text;
        savedTopicText = pNPCTopics[4].pText;
        savedSpeakingNpc = bDialogueUI_InitializeActor_NPC_ID;
        savedAudioPlayer = pAudioPlayer;
        NPCStats.pNPCStats = new NPCStats();
        EngineRandom.grng = new SequentialRandomEngine();
        pParty = new Party();
        for (OeCharacter character : pParty.pCharacters)
            character.uSex = Sex.SEX_MALE;
        pParty.setActiveCharacterIndex(0);
    }

    @AfterEach
    void tearDown() {
        NPCStats.pNPCStats = savedNpcStats;
        EngineRandom.grng = savedGrng;
        pParty = savedParty;
        pIndoor = savedIndoor;
        LocationFunctions.uCurrentlyLoadedLevelType = savedLevelType;
        pMapTable = savedMapTable;
        Actor.pActors = savedActors;
        current_npc_text = savedNpcText;
        pNPCTopics[4].pText = savedTopicText;
        bDialogueUI_InitializeActor_NPC_ID = savedSpeakingNpc;
        pAudioPlayer = savedAudioPlayer;
        Processor.deps = savedDeps;
        LevelDecoration.pLevelDecorations = savedDecorations;
        branchless_dialogue_str = savedDialogueText;
        Engine.engine = null;
    }

    @Test
    void pressAnyKeyPausesTheEventOnADialogue() {
        Renderer savedRender = Renderer.render;
        GuiDeps savedGuiDeps = GuiDeps.deps;
        ScreenType savedScreen = GUIWindow.current_screen_type;
        Timer savedGameTimer = Timer.gameTimer;
        Timer savedAnimTimer = Timer.animTimer;
        Timer.gameTimer = new Timer();
        Timer.animTimer = new Timer();
        Renderer.render = new RecordingRenderer();
        GuiDeps.deps = new GuiDeps() {
            @Override
            public void StartTextInput(TextInputType type, int maxLength, GUIWindow window) {}

            @Override
            public void EndTextInput(GUIWindow window) {}
        };
        try {
            EvtInterpreter interpreter = new EvtInterpreter();
            interpreter.prepare(new EvtContext(EVT_SOURCE_MAP, 1, new Pid(), true),
                    program(instruction(EVENT_PressAnyKey, 0)));

            interpreter.execute(0);

            assertEquals(new EvtContinuation(new EvtContext(EVT_SOURCE_MAP, 1), 1),
                    GUIWindow.pGUIWindow_BranchlessDialogue.continuation());
        } finally {
            if (GUIWindow.pGUIWindow_BranchlessDialogue != null)
                GUIWindow.pGUIWindow_BranchlessDialogue = GUIWindow.release(GUIWindow.pGUIWindow_BranchlessDialogue);
            GUIWindow.current_screen_type = savedScreen;
            GuiDeps.deps = savedGuiDeps;
            Renderer.render = savedRender;
            Timer.gameTimer = savedGameTimer;
            Timer.animTimer = savedAnimTimer;
        }
    }

    private static EvtInstruction instruction(EvtOpcode opcode, int step) {
        EvtInstruction result = new EvtInstruction(opcode);
        result.step = step;
        return result;
    }

    // EvtProgram.add copies the instruction, so it has to be complete before it's added.
    private static EvtProgram program(EvtInstruction... instructions) {
        EvtProgram result = new EvtProgram();
        for (EvtInstruction instruction : instructions)
            result.add(1, instruction);
        return result;
    }

    private static EvtInterpreter prepared(EvtProgram program) {
        EvtInterpreter result = new EvtInterpreter();
        result.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 1), program);
        return result;
    }

    @Test
    void Jumps() {
        // A Jmp should skip to its target step, so the greeting in between doesn't change.
        EvtInstruction jmp = instruction(EVENT_Jmp, 0);
        jmp.target_step = 2;
        EvtProgram program = program(jmp, greeting(1, 0, 10), instruction(EVENT_Exit, 2));

        assertEquals(EVT_TRANSITION_NONE, prepared(program).execute(0));
        assertEquals(0, NPCStats.pNPCStats.pNPCData[0].greetingIndex);

        prepared(program).execute(1);
        assertEquals(10, NPCStats.pNPCStats.pNPCData[0].greetingIndex);
    }

    private static EvtInstruction greeting(int step, int npcId, int greetingIndex) {
        EvtInstruction result = instruction(EVENT_SetNPCGreeting, step);
        result.data.npc_descr.npc_id = npcId;
        result.data.npc_descr.greeting = greetingIndex;
        return result;
    }

    @Test
    void RandomGoTo() {
        EvtInstruction random = instruction(EVENT_RandomGoTo, 0);
        random.data.random_goto_descr.random_goto_len = 2;
        random.data.random_goto_descr.random_goto[0] = 1;
        random.data.random_goto_descr.random_goto[1] = 3;
        EvtProgram program = program(random, greeting(1, 0, 10), instruction(EVENT_Exit, 2), greeting(3, 0, 20));
        NPCData npc = NPCStats.pNPCStats.pNPCData[0];

        prepared(program).execute(0);
        assertEquals(20, npc.greetingIndex);

        prepared(program).execute(0);
        assertEquals(10, npc.greetingIndex);
    }

    @Test
    void NpcCommands() {
        EvtInstruction topic = instruction(EVENT_SetNPCTopic, 0);
        topic.data.npc_topic_descr.npc_id = 3;
        topic.data.npc_topic_descr.index = 2;
        topic.data.npc_topic_descr.event_id = 100;
        EvtInstruction move = instruction(EVENT_MoveNPC, 1);
        move.data.npc_move_descr.npc_id = 3;
        move.data.npc_move_descr.location_id = new HouseId(7);
        EvtInstruction news = instruction(EVENT_SetNPCGroupNews, 2);
        news.data.npc_groups_descr.groups_id = 4;
        news.data.npc_groups_descr.group = 9;
        EvtProgram program = program(topic, move, news, greeting(3, 3, 5));
        NPCData npc = NPCStats.pNPCStats.pNPCData[3];
        npc.flags = Flags.of(NpcFlag.NPC_GREETED_FIRST, NpcFlag.NPC_GREETED_SECOND, NpcFlag.NPC_HIRED);

        prepared(program).execute(0);

        assertEquals(100, npc.dialogue_3_evt_id);
        assertEquals(0, npc.dialogue_1_evt_id);
        assertEquals(new HouseId(7), npc.house);
        assertEquals(9, NPCStats.pNPCStats.pGroups[4]);
        assertEquals(5, npc.greetingIndex);
        assertEquals(Flags.of(NpcFlag.NPC_HIRED), npc.flags);
    }

    private static EvtInstruction variableCommand(EvtOpcode opcode, int step, EvtVariable variable, int value) {
        EvtInstruction result = instruction(opcode, step);
        result.data.variable_descr.type = variable.value();
        result.data.variable_descr.value = value;
        return result;
    }

    private static EvtInstruction forPartyMember(int step, EvtTargetCharacter who) {
        EvtInstruction result = instruction(EVENT_ForPartyMember, step);
        result.who = who.value();
        return result;
    }

    // Runs `before` and then the condition, and returns whether the condition jumped.
    private static boolean jumps(EvtInstruction condition, EvtInstruction... before) {
        int step = before.length;
        condition.step = step;
        condition.target_step = step + 2;
        EvtProgram program = program(before);
        program.add(1, condition);
        program.add(1, instruction(EVENT_Exit, step + 1));
        program.add(1, greeting(step + 2, 1, 1));
        NPCData npc = NPCStats.pNPCStats.pNPCData[1];
        npc.greetingIndex = 0;

        prepared(program).execute(0);

        return npc.greetingIndex == 1;
    }

    private static EvtInstruction isFemale() {
        return variableCommand(EVENT_Compare, 0, EvtVariable.VAR_Sex, Sex.SEX_FEMALE.value());
    }

    @Test
    void CompareJumpsIfAnyTargetedCharacterMatches() {
        pParty.pCharacters[2].uSex = Sex.SEX_FEMALE;

        assertFalse(jumps(isFemale(), forPartyMember(0, CHOOSE_PLAYER1)));
        assertTrue(jumps(isFemale(), forPartyMember(0, CHOOSE_PLAYER3)));
        assertTrue(jumps(isFemale(), forPartyMember(0, CHOOSE_PARTY)));
    }

    @Test
    void ActiveCharacterIsTheDefaultTarget() {
        // With nobody active a random character is picked, and the sequential engine picks the second one.
        pParty.pCharacters[1].uSex = Sex.SEX_FEMALE;

        assertFalse(jumps(isFemale()));
        pParty.setActiveCharacterIndex(1);
        assertTrue(jumps(isFemale()));
        pParty.setActiveCharacterIndex(-1);
        assertTrue(jumps(isFemale()));
    }

    @Test
    void PartyVariablesAreWrittenOnce() {
        pParty.uNumGoldInBank = 100;
        EvtProgram program = program(forPartyMember(0, CHOOSE_PARTY),
                variableCommand(EVENT_Add, 1, EvtVariable.VAR_NumSkillPoints, 5),
                variableCommand(EVENT_Add, 2, EvtVariable.VAR_GoldInBank, 5));

        prepared(program).execute(0);

        for (OeCharacter character : pParty.pCharacters)
            assertEquals(5, character.uSkillPoints);
        assertEquals(105, pParty.uNumGoldInBank);
    }

    @Test
    void SubtractStopsTheEventWhenThePartyIsShort() {
        pParty.uNumGoldInBank = 100;
        EvtProgram program = program(forPartyMember(0, CHOOSE_PARTY),
                variableCommand(EVENT_Subtract, 1, EvtVariable.VAR_GoldInBank, 30), greeting(2, 1, 1),
                variableCommand(EVENT_Subtract, 3, EvtVariable.VAR_GoldInBank, 80), greeting(4, 2, 1));

        prepared(program).execute(0);

        assertEquals(70, pParty.uNumGoldInBank);
        assertEquals(1, NPCStats.pNPCStats.pNPCData[1].greetingIndex);
        assertEquals(0, NPCStats.pNPCStats.pNPCData[2].greetingIndex);
    }

    @Test
    void SubtractTakesOneQuestItemFromWhoeverHasIt() {
        // Quest items stayed in the inventory when the script targeted a character that didn't carry them.
        ItemId itemId = ItemId.ITEM_FIRST_VALID;
        Item item = new Item();
        item.itemId = itemId;
        pParty.pCharacters[2].inventory.stash(item);
        pParty.pCharacters[3].inventory.stash(item);
        EvtProgram program = program(forPartyMember(0, CHOOSE_PLAYER1),
                variableCommand(EVENT_Subtract, 1, EvtVariable.VAR_PlayerItemInHands, itemId.value()));

        prepared(program).execute(0);

        assertFalse(pParty.pCharacters[2].inventory.find(itemId).isValid());
        assertTrue(pParty.pCharacters[3].inventory.find(itemId).isValid());
    }

    @Test
    void RolandsCageGivesNoSecondKey() {
        // Roland's cage in MM7's Colony Zod added the key on every click, even after the party had talked to him.
        pIndoor = new IndoorLocation();
        pIndoor.filename = "d27.blv";
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        pMapTable = new MapTable();
        pMapTable.pInfos.get(MapId.MAP_COLONY_ZOD).fileName = "d27.blv";
        pParty._questBits.set(QuestBit.QBIT_TALKED_TO_ROLAND);
        EvtProgram program = new EvtProgram();
        program.add(376, variableCommand(EVENT_Add, 0, EvtVariable.VAR_PlayerItemInHands,
                ItemId.ITEM_FIRST_VALID.value()));
        program.add(376, greeting(1, 1, 1));
        EvtInterpreter interpreter = new EvtInterpreter();
        interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 376), program);

        interpreter.execute(0);

        assertEquals(ItemId.ITEM_NULL, pParty.pPickedItem.itemId);
        assertEquals(1, NPCStats.pNPCStats.pNPCData[1].greetingIndex);
    }

    private static EvtInstruction checkSkill(int level, Mastery mastery) {
        EvtInstruction result = instruction(EVENT_CheckSkill, 0);
        result.data.check_skill_descr.skill_type = Skill.SKILL_STAFF.value();
        result.data.check_skill_descr.skill_level = level;
        result.data.check_skill_descr.skill_mastery = mastery.value();
        return result;
    }

    @Test
    void CheckSkill() {
        // Masteries have to match exactly, unless the check names none.
        pParty.pCharacters[0].pActiveSkills.set(Skill.SKILL_STAFF, CombinedSkillValue.fromJoined(0x45)); // Expert, 5.

        assertTrue(jumps(checkSkill(5, Mastery.MASTERY_EXPERT)));
        assertTrue(jumps(checkSkill(5, Mastery.MASTERY_NONE)));
        assertFalse(jumps(checkSkill(6, Mastery.MASTERY_EXPERT)));
        assertFalse(jumps(checkSkill(1, Mastery.MASTERY_NOVICE)));
    }

    @Test
    void CheckSeason() {
        pParty.uCurrentMonth = 5;
        pParty.uCurrentDayOfMonth = 20; // June 21st.

        for (Season season : new Season[] {SEASON_SPRING, SEASON_SUMMER}) {
            EvtInstruction check = instruction(EVENT_CheckSeason, 0);
            check.data.season = season.value();
            assertEquals(season == SEASON_SUMMER, jumps(check));
        }
    }

    @Test
    void DoorsAndLights() {
        pIndoor = new IndoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        BLVDoor door = new BLVDoor();
        door.doorId = 5;
        door.state = DoorState.DOOR_CLOSED;
        pIndoor.doors.add(door);
        BLVLight light = new BLVLight();
        light.uAtributes = 8; // Off.
        pIndoor.lights.add(light);
        EvtInstruction openDoor = instruction(EVENT_ChangeDoorState, 0);
        openDoor.data.door_descr.door_id = 5;
        openDoor.data.door_descr.door_action = DoorAction.DOOR_ACTION_OPEN.value();
        EvtInstruction lightOn = instruction(EVENT_ToggleIndoorLight, 1);
        lightOn.data.light_descr.light_id = 0;
        lightOn.data.light_descr.is_enable = true;

        prepared(program(openDoor, lightOn)).execute(0);

        assertEquals(DoorState.DOOR_OPENING, door.state);
        assertEquals(0, light.uAtributes);
    }

    @Test
    void ActorCommands() {
        Actor actor = new Actor();
        actor.npcId = 4;
        actor.group = 2;
        Actor.pActors = new ArrayList<>(List.of(actor));
        EvtInstruction hostile = instruction(EVENT_ToggleActorFlag, 0);
        hostile.data.actor_flag_descr.id = 0;
        hostile.data.actor_flag_descr.attr = Flags.of(ActorAttribute.ACTOR_HOSTILE);
        hostile.data.actor_flag_descr.is_set = true;
        EvtInstruction aggressor = instruction(EVENT_ToggleActorGroupFlag, 1);
        aggressor.data.actor_flag_descr.id = 2;
        aggressor.data.actor_flag_descr.attr = Flags.of(ActorAttribute.ACTOR_AGGRESSOR);
        aggressor.data.actor_flag_descr.is_set = true;
        EvtInstruction byIndex = instruction(EVENT_SetActorItem, 2);
        byIndex.data.npc_item_descr.id = 0;
        byIndex.data.npc_item_descr.item = 10;
        byIndex.data.npc_item_descr.is_give = true;
        EvtInstruction byNpc = instruction(EVENT_NPCSetItem, 3);
        byNpc.data.npc_item_descr.id = 4;
        byNpc.data.npc_item_descr.item = 11;
        byNpc.data.npc_item_descr.is_give = true;

        prepared(program(hostile, aggressor, byIndex, byNpc)).execute(0);

        assertEquals(Flags.of(ActorAttribute.ACTOR_HOSTILE, ActorAttribute.ACTOR_AGGRESSOR), actor.attributes);
        assertEquals(ItemId.of(10), actor.carriedItemId);
        assertEquals(ItemId.of(11), actor.items[0].itemId);
    }

    @Test
    void MoveToMapDestination() {
        pMapTable = new MapTable();
        pMapTable.pInfos.get(MapId.MAP_HARMONDALE).fileName = "out02.odm";
        EvtInstruction move = instruction(EVENT_MoveToMap, 0);

        MapDestination stay = EvtInterpreter.moveToMapDestination(move, "0");
        assertEquals(MapId.MAP_INVALID, stay.map());
        assertTrue(stay.resolvePlacement().isEmpty());

        MapDestination start = EvtInterpreter.moveToMapDestination(move, "Out02.odm");
        assertEquals(MapId.MAP_HARMONDALE, start.map());
        Engine.engine = new Engine(new GameConfig()); // Harmondale isn't the loaded map.
        assertThrows(AssertionError.class, start::resolvePlacement); // Party Start is read from the loaded map.

        move.data.move_map_descr.x = 1;
        move.data.move_map_descr.yaw = 2048 + 5;
        MapDestination teleport = EvtInterpreter.moveToMapDestination(move, "0");
        assertEquals(MapId.MAP_INVALID, teleport.map());
        assertEquals(new PartyPlacement(new Vec3f(1, 0, 0), 5, 0, 0), teleport.resolvePlacement().orElseThrow());

        move.data.move_map_descr.yaw = -1;
        assertEquals(-1, EvtInterpreter.moveToMapDestination(move, "0").resolvePlacement().orElseThrow().yaw());
    }

    @Test
    void PlaySoundPlaysItAsAUiSound() {
        List<String> played = new ArrayList<>();
        pAudioPlayer = new AudioPlayer() {
            @Override
            public void playSound(SoundId id, SoundPlaybackMode mode, Pid pid) {
                played.add(id.value() + " " + mode);
            }
        };
        EvtInstruction sound = instruction(EVENT_PlaySound, 0);
        sound.data.sound_descr.sound_id = SoundId.of(100);
        EvtInterpreter interpreter = new EvtInterpreter();
        interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 1), program(sound));

        interpreter.execute(0);

        assertEquals(List.of("100 SOUND_MODE_UI"), played);
    }

    @Test
    void GlobalMessagesSetTheNpcText() {
        pNPCTopics[4].pText = "Hello";
        EvtInstruction status = instruction(EVENT_StatusText, 0);
        status.data.text_id = 5;
        EvtInstruction message = instruction(EVENT_ShowMessage, 0);
        message.data.text_id = 5;

        for (EvtInstruction instruction : new EvtInstruction[] {status, message}) {
            current_npc_text = "";
            EvtInterpreter interpreter = new EvtInterpreter();
            interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_GLOBAL, 1, new Pid(), true), program(instruction));

            interpreter.execute(0);

            assertEquals("Hello", current_npc_text);
        }
    }

    @Test
    void StatusBarAndDialogueMessages() {
        // A map script takes its strings from the level, a global one from the NPC topics.
        pNPCTopics[4].pText = "Hello";
        EvtInstruction status = instruction(EVENT_StatusText, 0);
        status.data.text_id = 5;
        EvtInstruction message = instruction(EVENT_ShowMessage, 1);
        message.data.text_id = 6;

        prepared(program(status, message)).execute(0);

        assertEquals(List.of("string 5"), deps.statusEvents);
        assertEquals("string 6", branchless_dialogue_str);

        EvtInterpreter global = new EvtInterpreter();
        global.prepare(new EvtContext(EvtSource.EVT_SOURCE_GLOBAL, 1), program(status));
        global.execute(0);

        assertEquals(List.of("string 5", "Hello"), deps.statusEvents);
    }

    @Test
    void ChangeEvent() {
        // The decoration remembers its next event, and one that's left without an event disappears.
        LevelDecoration decoration = new LevelDecoration();
        decoration.eventVarId = 3;
        LevelDecoration.pLevelDecorations = new ArrayList<>(List.of(decoration));
        EvtInstruction change = instruction(EVENT_ChangeEvent, 0);
        change.data.event_id = 400;
        EvtInstruction remove = instruction(EVENT_ChangeEvent, 0);
        remove.data.event_id = 0;

        EvtInterpreter interpreter = new EvtInterpreter();
        interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 1, Pid.decoration(0)), program(change));
        interpreter.execute(0);

        assertEquals(20, deps.decorVars[3]);
        assertFalse(decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE));

        interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 1, Pid.decoration(0)), program(remove));
        interpreter.execute(0);

        assertEquals(0, deps.decorVars[3]);
        assertTrue(decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE));
    }

    @Test
    void SpeakNpcDuringMapLoadOnlyRemembersTheNpc() {
        EvtInstruction speak = instruction(EVENT_SpeakNPC, 0);
        speak.data.npc_descr.npc_id = 7;
        EvtInterpreter interpreter = new EvtInterpreter();
        interpreter.prepare(new EvtContext(EvtSource.EVT_SOURCE_MAP, 1, new Pid(), true), program(speak));

        interpreter.execute(0);

        assertEquals(7, bDialogueUI_InitializeActor_NPC_ID);
    }

    @Test
    void CanShowTopic() {
        // Only the topic commands run, so the PlaySound is skipped and EndCanShowDialogItem decides.
        EvtInstruction compare = variableCommand(EVENT_OnCanShowDialogItemCmp, 1, EvtVariable.VAR_Sex,
                Sex.SEX_FEMALE.value());
        compare.target_step = 4;
        EvtInstruction hide = instruction(EVENT_SetCanShowDialogItem, 2);
        hide.data.can_show_npc_dialogue = false;
        EvtInstruction show = instruction(EVENT_SetCanShowDialogItem, 4);
        show.data.can_show_npc_dialogue = true;
        EvtProgram program = program(instruction(EVENT_PlaySound, 0), compare, hide,
                instruction(EVENT_EndCanShowDialogItem, 3), show);

        assertFalse(prepared(program).canShowTopic());

        pParty.pCharacters[3].uSex = Sex.SEX_FEMALE;
        assertTrue(prepared(program).canShowTopic());
    }

    @Test
    void CanShowTopicWithoutDecision() {
        EvtProgram program = program(instruction(EVENT_Exit, 0));

        assertTrue(prepared(program).canShowTopic());

        EvtInterpreter missing = new EvtInterpreter();
        missing.prepare(new EvtContext(EvtSource.EVT_SOURCE_GLOBAL, 2), program);
        assertFalse(missing.isValid());
        assertEquals(EVT_TRANSITION_NONE, missing.execute(0));
    }

    @Test
    void Seasons() {
        // Months and days are counted from 0, so (2, 19) is March 20th.
        assertTrue(EvtInterpreter.isInSeason(SEASON_WINTER, 2, 19));
        assertTrue(EvtInterpreter.isInSeason(SEASON_SPRING, 2, 20));
        assertTrue(EvtInterpreter.isInSeason(SEASON_SPRING, 5, 19));
        assertTrue(EvtInterpreter.isInSeason(SEASON_SUMMER, 5, 20));
        assertTrue(EvtInterpreter.isInSeason(SEASON_AUTUMN, 8, 20));
        assertTrue(EvtInterpreter.isInSeason(SEASON_WINTER, 11, 20));
        assertFalse(EvtInterpreter.isInSeason(SEASON_AUTUMN, 11, 20));
    }
}
