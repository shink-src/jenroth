package org.jenroth.engine.evt;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.evt.EvtEnumFunctions.periodForTimerType;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnLongTimer;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnMapLeave;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnMapReload;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnTimer;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_GLOBAL;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_DAILY;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_INTERVAL;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_MONTHLY;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_WEEKLY;
import static org.jenroth.engine.evt.EvtTimerType.EVT_TIMER_YEARLY;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_NONE;
import static org.jenroth.engine.evt.EvtTransition.EVT_TRANSITION_STARTED;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_MONSTER;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_OBJECT;
import static org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_TRIGGERED_BY_TOUCH;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.objects.LevelDecoration;

public final class Processor {
    static EvtDeps deps = new EvtDeps() {};

    /**
     * When a timer fires.
     *
     * @param type                          How it fires.
     * @param duration                      What it means depends on {@code type}, see {@link EvtTimerType}.
     */
    record EvtTimerSchedule(EvtTimerType type, Duration duration) {}

    private static final class MapTimer {
        private final EvtTimerSchedule schedule;
        private Time alarmTime;
        private final int eventId;
        private final int eventStep;

        private MapTimer(EvtTimerSchedule schedule, Time alarmTime, int eventId, int eventStep) {
            this.schedule = schedule;
            this.alarmTime = alarmTime;
            this.eventId = eventId;
            this.eventStep = eventStep;
        }
    }

    private static List<EventTrigger> onMapLoadTriggers = List.of();
    private static List<EventTrigger> onMapLeaveTriggers = List.of();

    private static final ArrayList<MapTimer> mapTimers = new ArrayList<>();

    private static final ArrayList<Integer> decorationsWithEvents = new ArrayList<>();

    // Was in original code and ensures that timers are checked not more often than 30 game seconds.
    // Do not needed in practice but can be considered optimization to avoid checking timers too often.
    private static Time timerGuard = new Time();

    private Processor() {
    }

    //----- (004613C4) --------------------------------------------------------
    public static void initDecorationEvents() {
        DecorationId id = pDecorationTable.decorationId("Event Trigger");

        decorationsWithEvents.clear();
        for (int i = 0; i < pLevelDecorations.size(); ++i)
            if (pLevelDecorations.get(i).uDecorationDescID == id)
                decorationsWithEvents.add(i);
    }

    //----- (0046CC4B) --------------------------------------------------------
    public static void checkDecorationEvents() {
        for (int decorationId : decorationsWithEvents) {
            LevelDecoration decoration = pLevelDecorations.get(decorationId);

            if (decoration.uFlags.has(LEVEL_DECORATION_TRIGGERED_BY_TOUCH))
                if (decoration.vPosition.minus(pParty.pos).length() < decoration.uTriggerRange)
                    runEvent(new EvtContext(EVT_SOURCE_MAP, decoration.uEventID, Pid.decoration(decorationId)));

            // The events can spawn actors and objects, so these loops go by index.
            if (decoration.uFlags.has(LEVEL_DECORATION_TRIGGERED_BY_MONSTER))
                for (int i = 0, size = pActors.size(); i < size; ++i)
                    if (decoration.vPosition.minus(pActors.get(i).pos).length() < decoration.uTriggerRange)
                        runEvent(new EvtContext(EVT_SOURCE_MAP, decoration.uEventID));

            if (decoration.uFlags.has(LEVEL_DECORATION_TRIGGERED_BY_OBJECT))
                for (int i = 0, size = pSpriteObjects.size(); i < size; ++i)
                    if (decoration.vPosition.minus(pSpriteObjects.get(i).vPosition).length() < decoration.uTriggerRange)
                        runEvent(new EvtContext(EVT_SOURCE_MAP, decoration.uEventID));
        }
    }

    public static EvtTransition runEvent(EvtContext context) {
        return runEvent(context, 0);
    }

    /**
     * @param context                       Event to run, and what it runs for.
     * @param startStep                     Step to start from.
     * @return                              Whether the event started a map transition. If it did, the map's leave
     *                                      events have already run.
     */
    public static EvtTransition runEvent(EvtContext context, int startStep) {
        if (context.eventId() == 0) {
            deps.nothingHere();
            return EVT_TRANSITION_NONE;
        }

        EvtInterpreter interpreter = new EvtInterpreter();
        MM_TRACE("Executing event starting from step {}", startStep);
        interpreter.prepare(context,
                context.source() == EVT_SOURCE_GLOBAL ? deps.globalEventMap() : deps.localEventMap());

        if (!interpreter.isValid()) {
            MM_WARNING("Face has invalid event ID");
            deps.nothingHere();
            return EVT_TRANSITION_NONE;
        }

        EvtTransition transition = interpreter.execute(startStep);
        if (transition == EVT_TRANSITION_STARTED)
            onMapLeave();
        return transition;
    }

    /**
     * @param eventId                       Global event behind an NPC's scripted topic.
     * @return                              Whether the topic is listed in the NPC's dialogue.
     */
    public static boolean canShowTopic(int eventId) {
        EvtInterpreter interpreter = new EvtInterpreter();
        interpreter.prepare(new EvtContext(EVT_SOURCE_GLOBAL, eventId), deps.globalEventMap());
        return interpreter.canShowTopic();
    }

    /**
     * @param eventId                       Event of the current map.
     * @return                              Whether the event only shows a hint, see {@link EvtProgram#isHintOnly}.
     */
    public static boolean isHintOnlyEvent(int eventId) {
        return deps.localEventMap().isHintOnly(eventId);
    }

    /**
     * @param eventId                       Event of the current map.
     * @return                              Its hint, see {@link EvtProgram#hint}.
     */
    public static String getEventHintString(int eventId) {
        return deps.localEventMap().hint(eventId);
    }

    /**
     * Sets up the timers and map leave events of the current map, and runs its map load events.
     */
    public static void onMapLoad() {
        registerEventTriggers();

        timerGuard = pParty.GetPlayingTime();

        for (EventTrigger trigger : onMapLoadTriggers)
            runEvent(new EvtContext(EVT_SOURCE_MAP, trigger.eventId(), new Pid(), true), trigger.eventStep() + 1);
    }

    public static void onMapLeave() {
        for (EventTrigger trigger : onMapLeaveTriggers)
            runEvent(new EvtContext(EVT_SOURCE_MAP, trigger.eventId()), trigger.eventStep() + 1);

        // Cleanup timers to avoid firing while map transition is in process
        mapTimers.clear();
    }

    public static void onTimer() {
        if (gameTimer.isPaused())
            return;

        // 30 game seconds = 1 realtime second.
        if (pParty.GetPlayingTime().minus(timerGuard).compareTo(Duration.fromSeconds(30)) < 0)
            return;

        timerGuard = pParty.GetPlayingTime();

        checkTimers();
    }

    private static void registerEventTriggers() {
        EvtProgram localEventMap = deps.localEventMap();
        onMapLoadTriggers = localEventMap.enumerateTriggers(EVENT_OnMapReload);
        onMapLeaveTriggers = localEventMap.enumerateTriggers(EVENT_OnMapLeave);

        registerTimers(localEventMap);
    }

    private static void registerTimers(EvtProgram localEventMap) {
        // TODO(Nik-RE-dev): using time of last visit will help timers only slightly because each map leaving resets it.
        //                   To support fair timers they need to be saved directly.
        Time levelEnterTime = pParty.GetPlayingTime();
        Time levelLastVisit = uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR
                ? pIndoor.lastVisitTime
                : pOutdoor.lastVisitTime;

        mapTimers.clear();
        for (EvtOpcode triggerType : List.of(EVENT_OnTimer, EVENT_OnLongTimer)) { // The OnTimer ones are checked first.
            for (EventTrigger trigger : localEventMap.enumerateTriggers(triggerType)) {
                EvtTimerSchedule schedule =
                        timerSchedule(localEventMap.instruction(trigger.eventId(), trigger.eventStep()));
                mapTimers.add(new MapTimer(schedule, firstAlarm(schedule, levelEnterTime, levelLastVisit),
                        trigger.eventId(), trigger.eventStep()));
            }
        }
    }

    /**
     * Fires the timers that are due, until one of them starts a map transition.
     */
    private static void checkTimers() {
        for (MapTimer timer : mapTimers) {
            if (pParty.GetPlayingTime().compareTo(timer.alarmTime) < 0)
                continue;

            EvtContext context = new EvtContext(EVT_SOURCE_MAP, timer.eventId);
            if (runEvent(context, timer.eventStep + 1) == EVT_TRANSITION_STARTED)
                return; // Leaving the map cleared the timers.

            timer.alarmTime = nextAlarm(timer.schedule, timer.alarmTime, pParty.GetPlayingTime());
        }
    }

    static EvtTimerSchedule timerSchedule(EvtInstruction ir) {
        assert ir.opcode == EVENT_OnTimer || ir.opcode == EVENT_OnLongTimer;

        EvtInstruction.TimerDescr descr = ir.data.timer_descr;
        if (descr.alt_halfmin_interval != 0)
            return new EvtTimerSchedule(EVT_TIMER_INTERVAL, Duration.fromSeconds(descr.alt_halfmin_interval * 30));
        if (descr.is_yearly)
            return new EvtTimerSchedule(EVT_TIMER_YEARLY, new Duration());
        if (descr.is_monthly)
            return new EvtTimerSchedule(EVT_TIMER_MONTHLY, new Duration());
        if (descr.is_weekly)
            return new EvtTimerSchedule(EVT_TIMER_WEEKLY, new Duration());
        return new EvtTimerSchedule(EVT_TIMER_DAILY, Duration.fromHours(descr.daily_start_hour)
                .plus(Duration.fromMinutes(descr.daily_start_minute))
                .plus(Duration.fromSeconds(descr.daily_start_second)));
    }

    /**
     * @param schedule                      When the timer fires.
     * @param levelEnterTime                When the party entered the current map.
     * @param levelLastVisit                Last visit to the current map.
     * @return                              When it fires first.
     */
    static Time firstAlarm(EvtTimerSchedule schedule, Time levelEnterTime, Time levelLastVisit) {
        switch (schedule.type()) {
            case EVT_TIMER_INTERVAL:
                return levelEnterTime.plus(schedule.duration());
            case EVT_TIMER_DAILY: {
                if (!levelLastVisit.isValid())
                    return levelEnterTime;

                Time result = Time.fromDays(levelLastVisit.toDays()).plus(schedule.duration());
                return result.compareTo(levelLastVisit) < 0 ? result.plus(Duration.fromDays(1)) : result;
            }
            default:
                // Without last visit all timers must fire immediately.
                return levelLastVisit.isValid()
                        ? levelLastVisit.plus(periodForTimerType(schedule.type()))
                        : levelEnterTime;
        }
    }

    /**
     * @param schedule                      When the timer fires.
     * @param alarmTime                     When it was due.
     * @param now                           Playing time after the timer's event ran.
     * @return                              When it fires next.
     */
    static Time nextAlarm(EvtTimerSchedule schedule, Time alarmTime, Time now) {
        if (schedule.type() == EVT_TIMER_INTERVAL)
            return now.plus(schedule.duration());

        if (schedule.type() == EVT_TIMER_DAILY) {
            Time result = Time.fromDays(now.toDays()).plus(schedule.duration());
            return result.compareTo(now) <= 0 ? result.plus(Duration.fromDays(1)) : result;
        }

        while (now.compareTo(alarmTime) >= 0)
            alarmTime = alarmTime.plus(periodForTimerType(schedule.type()));
        return alarmTime;
    }
}
