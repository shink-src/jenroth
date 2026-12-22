package org.jenroth.engine.evt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Add;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Exit;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ForPartyMember;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_MouseOver;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnMapLeave;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnMapReload;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnTimer;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SetCanShowDialogItem;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_DAILY;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_INTERVAL;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_MONTHLY;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_WEEKLY;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_NONE;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_MONSTER;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_OBJECT;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_TOUCH;

import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Party;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.engine.tables.NPCStats;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class ProcessorTest {
    private final FakeEvtDeps deps = new FakeEvtDeps();
    private EvtDeps savedDeps;
    private Party savedParty;
    private NPCStats savedNpcStats;
    private Timer savedGameTimer;
    private OutdoorLocation savedOutdoor;
    private LevelType savedLevelType;
    private DecorationTable savedDecorationTable;
    private ArrayList<LevelDecoration> savedDecorations;
    private ArrayList<Actor> savedActors;
    private ArrayList<SpriteObject> savedSpriteObjects;

    @BeforeEach
    void setUp() {
        savedDeps = Processor.deps;
        savedParty = pParty;
        savedNpcStats = NPCStats.pNPCStats;
        savedGameTimer = Timer.gameTimer;
        savedOutdoor = OutdoorLocation.pOutdoor;
        savedLevelType = LocationFunctions.uCurrentlyLoadedLevelType;
        savedDecorationTable = DecorationTable.pDecorationTable;
        savedDecorations = LevelDecoration.pLevelDecorations;
        savedActors = Actor.pActors;
        savedSpriteObjects = SpriteObject.pSpriteObjects;

        Processor.deps = deps;
        pParty = new Party();
        pParty.setActiveCharacterIndex(0);
        NPCStats.pNPCStats = new NPCStats();
        Timer.gameTimer = new Timer();
        OutdoorLocation.pOutdoor = new OutdoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_OUTDOOR;
        LevelDecoration.pLevelDecorations = new ArrayList<>();
        Actor.pActors = new ArrayList<>();
        SpriteObject.pSpriteObjects = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        Processor.deps = savedDeps;
        pParty = savedParty;
        NPCStats.pNPCStats = savedNpcStats;
        Timer.gameTimer = savedGameTimer;
        OutdoorLocation.pOutdoor = savedOutdoor;
        LocationFunctions.uCurrentlyLoadedLevelType = savedLevelType;
        DecorationTable.pDecorationTable = savedDecorationTable;
        LevelDecoration.pLevelDecorations = savedDecorations;
        Actor.pActors = savedActors;
        SpriteObject.pSpriteObjects = savedSpriteObjects;
    }

    private static Time at(int day, int hour) {
        return Time.fromDays(day).plus(Duration.fromHours(hour));
    }

    private static EvtInstruction instruction(EvtOpcode opcode, int step) {
        EvtInstruction result = new EvtInstruction(opcode);
        result.step = step;
        return result;
    }

    // Each event counts its runs in a map variable of its own, so it shows how often it ran.
    private void addCountingEvent(int eventId, EvtInstruction header, int mapVar) {
        EvtInstruction add = instruction(EVENT_Add, 1);
        add.data.variable_descr.type = EvtVariable.VAR_MapPersistentVariable_0.value() + mapVar;
        add.data.variable_descr.value = 1;
        deps.localEventMap.add(eventId, header);
        deps.localEventMap.add(eventId, add);
    }

    @Test
    void RunEventWithoutScript() {
        // Clicking something without an event, or with one that the map doesn't have, says that there's nothing here.
        assertEquals(EVT_TRANSITION_NONE, Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, 0)));
        assertEquals(EVT_TRANSITION_NONE, Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, 5)));
        assertEquals(2, deps.nothingHereCount);
    }

    @Test
    void HintsAndTopics() {
        EvtInstruction hint = instruction(EVENT_MouseOver, 0);
        hint.data.text_id = 3;
        deps.localEventMap.add(1, hint);
        deps.localEventMap.add(1, instruction(EVENT_Exit, 0));
        EvtInstruction show = instruction(EVENT_SetCanShowDialogItem, 0);
        show.data.can_show_npc_dialogue = true;
        deps.globalEventMap.add(2, show);

        assertTrue(Processor.isHintOnlyEvent(1));
        assertEquals("string 3", Processor.getEventHintString(1));
        assertEquals("", Processor.getEventHintString(2));
        assertTrue(Processor.canShowTopic(2));
        assertFalse(Processor.canShowTopic(0));
    }

    @Test
    void MapEvents() {
        // Loading a map runs its load events from the step after the trigger, timers fire when due and at most once per
        // 30 game seconds, and leaving the map runs its leave events and drops the timers.
        addCountingEvent(1, instruction(EVENT_OnMapReload, 0), 0);
        EvtInstruction interval = instruction(EVENT_OnTimer, 0);
        interval.data.timer_descr.alt_halfmin_interval = 2; // Once a game minute.
        addCountingEvent(2, interval, 1);
        addCountingEvent(3, instruction(EVENT_OnMapLeave, 0), 2);
        pParty.playing_time = at(10, 0);

        Processor.onMapLoad();
        assertEquals(1, deps.mapVars[0]);
        assertEquals(0, deps.mapVars[1]);

        pParty.playing_time = at(10, 0).plus(Duration.fromSeconds(29));
        Processor.onTimer();
        assertEquals(0, deps.mapVars[1]);

        pParty.playing_time = at(10, 0).plus(Duration.fromSeconds(60));
        Processor.onTimer();
        assertEquals(1, deps.mapVars[1]);

        pParty.playing_time = at(10, 0).plus(Duration.fromSeconds(119));
        Processor.onTimer();
        assertEquals(1, deps.mapVars[1]);

        Processor.onMapLeave();
        assertEquals(1, deps.mapVars[2]);

        pParty.playing_time = at(11, 0);
        Processor.onTimer();
        assertEquals(1, deps.mapVars[1]);
        assertEquals(1, deps.mapVars[0]);
    }

    @Test
    void DecorationEvents() {
        // Event triggers fire for whatever their flags name that's within range.
        DecorationTable.pDecorationTable = new DecorationTable();
        DecorationData trigger = new DecorationData();
        trigger.internalName = "Event Trigger";
        DecorationTable.pDecorationTable.decorations.add(new DecorationData());
        DecorationTable.pDecorationTable.decorations.add(trigger);

        LevelDecorationFlag[] flags = {LEVEL_DECORATION_TRIGGERED_BY_TOUCH, LEVEL_DECORATION_TRIGGERED_BY_MONSTER,
            LEVEL_DECORATION_TRIGGERED_BY_OBJECT};
        for (int i = 0; i < flags.length; ++i) {
            LevelDecoration decoration = new LevelDecoration();
            decoration.uDecorationDescID = DecorationId.of(1);
            decoration.uFlags = Flags.of(flags[i]);
            decoration.vPosition = new Vec3f(i * 1000, 0, 0);
            decoration.uTriggerRange = 100;
            decoration.uEventID = i + 1;
            LevelDecoration.pLevelDecorations.add(decoration);
            addCountingEvent(i + 1, instruction(EVENT_ForPartyMember, 0), i);
        }
        Processor.initDecorationEvents();

        pParty.pos = new Vec3f(50, 0, 0);
        Actor nearby = new Actor();
        nearby.pos = new Vec3f(1050, 0, 0);
        Actor.pActors.add(nearby);
        Actor.pActors.add(nearby);
        SpriteObject far = new SpriteObject();
        far.vPosition = new Vec3f(2500, 0, 0);
        SpriteObject.pSpriteObjects.add(far);

        Processor.checkDecorationEvents();

        assertEquals(1, deps.mapVars[0]);
        assertEquals(2, deps.mapVars[1]); // Once per monster in range.
        assertEquals(0, deps.mapVars[2]);
    }

    @Test
    void TimerSchedules() {
        EvtInstruction interval = new EvtInstruction(EVENT_OnTimer);
        interval.data.timer_descr.alt_halfmin_interval = 2;
        interval.data.timer_descr.is_weekly = true; // The interval wins over the calendar flags.
        assertEquals(new Processor.EvtTimerSchedule(EVT_TIMER_INTERVAL, Duration.fromSeconds(60)),
                Processor.timerSchedule(interval));

        EvtInstruction weekly = new EvtInstruction(EVENT_OnTimer);
        weekly.data.timer_descr.is_weekly = true;
        assertEquals(EVT_TIMER_WEEKLY, Processor.timerSchedule(weekly).type());

        EvtInstruction daily = new EvtInstruction(EVENT_OnTimer);
        daily.data.timer_descr.daily_start_hour = 6;
        daily.data.timer_descr.daily_start_minute = 30;
        assertEquals(new Processor.EvtTimerSchedule(EVT_TIMER_DAILY,
                Duration.fromHours(6).plus(Duration.fromMinutes(30))), Processor.timerSchedule(daily));
    }

    @Test
    void FirstAlarms() {
        Time enter = at(20, 0);
        Processor.EvtTimerSchedule interval = new Processor.EvtTimerSchedule(EVT_TIMER_INTERVAL, Duration.fromHours(1));
        Processor.EvtTimerSchedule daily = new Processor.EvtTimerSchedule(EVT_TIMER_DAILY, Duration.fromHours(6));
        Processor.EvtTimerSchedule monthly = new Processor.EvtTimerSchedule(EVT_TIMER_MONTHLY, new Duration());

        assertEquals(at(20, 1), Processor.firstAlarm(interval, enter, at(10, 0)));
        assertEquals(enter, Processor.firstAlarm(daily, enter, new Time()));
        assertEquals(at(11, 6), Processor.firstAlarm(daily, enter, at(10, 7)));
        assertEquals(at(10, 6), Processor.firstAlarm(daily, enter, at(10, 5)));
        assertEquals(at(38, 0), Processor.firstAlarm(monthly, enter, at(10, 0)));
        assertEquals(enter, Processor.firstAlarm(monthly, enter, new Time()));
    }

    @Test
    void NextAlarms() {
        Processor.EvtTimerSchedule interval = new Processor.EvtTimerSchedule(EVT_TIMER_INTERVAL, Duration.fromHours(1));
        Processor.EvtTimerSchedule daily = new Processor.EvtTimerSchedule(EVT_TIMER_DAILY, Duration.fromHours(6));
        Processor.EvtTimerSchedule weekly = new Processor.EvtTimerSchedule(EVT_TIMER_WEEKLY, new Duration());

        assertEquals(at(10, 9), Processor.nextAlarm(interval, at(10, 1), at(10, 8)));
        assertEquals(at(11, 6), Processor.nextAlarm(daily, at(10, 6), at(10, 6)));
        assertEquals(at(28, 0), Processor.nextAlarm(weekly, at(7, 0), at(22, 0))); // Missed weeks fire only once.
    }
}
