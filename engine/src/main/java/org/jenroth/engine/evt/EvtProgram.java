package org.jenroth.engine.evt;

import static org.jenroth.engine.evt.EvtOpcode.EVENT_Exit;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_LocationName;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_MouseOver;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SpeakInHouse;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobInputStream;

/** The events of one evt file. */
public class EvtProgram {
    private static final class Event {
        Integer hintTextId; // Index into the map's strings.
        final ArrayList<EvtInstruction> instructions = new ArrayList<>();
    }

    private final LinkedHashMap<Integer, Event> _eventsById = new LinkedHashMap<>();

    public static EvtProgram load(Blob rawData) {
        EvtProgram result = new EvtProgram();

        int pos = 0;
        int end = rawData.size();
        while (pos < end) {
            int size = (rawData.get(pos) & 0xFF) + 1; // +1 because we also count the size byte.
            if (size < 5)
                throw new OeException("Invalid evt record size: expected at least {}, got {}", 5, size);
            if (pos + size > end)
                throw new OeException("Encountered corrupted evt binary data");
            // The offset is 1 because the `size` byte was already read.
            BlobInputStream stream = new BlobInputStream(rawData.subBlob(pos + 1, size - 1));
            int eventId = new BinaryReader(stream).u16();
            result.add(eventId, EvtInstruction.parse(stream));
            pos += size;
        }

        return result;
    }

    /**
     * @param eventId                   Event to add to.
     * @param ir                        Instruction to add, the program keeps a copy. A {@code MouseOver} becomes the
     *                                  hint of the event and not one of its instructions. A second {@code MouseOver}
     *                                  for the same event is dropped, and so is a {@code LocationName}.
     */
    public void add(int eventId, EvtInstruction ir) {
        assert ir.step >= 0;

        Event event = _eventsById.computeIfAbsent(eventId, key -> new Event());
        if (ir.opcode == EVENT_MouseOver) {
            // MM6's outa2.evt gives event 65 two hints and two bodies, and the first body is the one that runs.
            if (event.hintTextId == null)
                event.hintTextId = ir.data.text_id;
        } else if (ir.opcode == EVENT_LocationName) {
            return; // MM6's name of the map, Jenroth takes the name from the map table.
        } else {
            int pos = event.instructions.size();
            while (pos > 0 && event.instructions.get(pos - 1).step > ir.step)
                pos--;
            event.instructions.add(pos, ir.copy()); // After those with the same step, lookups by step take the first.
        }
    }

    public void clear() {
        _eventsById.clear();
    }

    public boolean hasEvent(int eventId) {
        return _eventsById.containsKey(eventId);
    }

    /**
     * @param eventId                   Event id.
     * @param step                      Step in the script to get event for.
     * @return                          Instruction for the given {@code eventId} and {@code step}.
     * @throws OeException              If the instruction doesn't exist for the provided {@code eventId} and
     *                                  {@code step}.
     */
    public EvtInstruction instruction(int eventId, int step) {
        for (EvtInstruction ir : function(eventId))
            if (ir.step == step)
                return ir;
        throw new OeException("Event {}:{} not found", eventId, step);
    }

    /**
     * @param eventId                   Event id.
     * @return                          The event's instructions in step order, without its hint.
     * @throws OeException              If there is no event for the provided {@code eventId}.
     */
    public List<EvtInstruction> function(int eventId) {
        Event event = _eventsById.get(eventId);
        if (event == null)
            throw new OeException("Event {} not found", eventId);
        return Collections.unmodifiableList(event.instructions);
    }

    /**
     * @param triggerType               Event type to look for.
     * @return                          List of all event positions that have the given event type.
     */
    public List<EventTrigger> enumerateTriggers(EvtOpcode triggerType) {
        ArrayList<EventTrigger> result = new ArrayList<>();

        for (Map.Entry<Integer, Event> entry : _eventsById.entrySet()) {
            for (EvtInstruction ir : entry.getValue().instructions) {
                // There are scripts that have THREE EVENT_OnLongTimer instructions, so there might be several
                // triggers for the same event id.
                if (ir.opcode == triggerType)
                    result.add(new EventTrigger(entry.getKey(), ir.step));
            }
        }

        result.sort(Comparator.comparingInt(EventTrigger::eventId).thenComparingInt(EventTrigger::eventStep));
        return result;
    }

    /**
     * @param eventId                   Event id to check.
     * @return                          Whether the event shows a hint and does nothing else. That is, it has a hint
     *                                  and its step 0, if it has one, is an {@code Exit}.
     */
    public boolean isHintOnly(int eventId) {
        Event event = _eventsById.get(eventId);
        if (event == null || event.hintTextId == null)
            return false;

        boolean hasStepZero = !event.instructions.isEmpty() && event.instructions.getFirst().step == 0;
        return !hasStepZero || event.instructions.getFirst().opcode == EVENT_Exit;
    }

    /**
     * @param eventId                   Event id to check.
     * @return                          Whether running the event does something. That is, a script exists for it
     *                                  and its step 0 is neither {@code Exit} nor a trigger header like
     *                                  {@code OnTimer}.
     */
    public boolean isInteractive(int eventId) {
        Event event = _eventsById.get(eventId);
        if (event == null || event.instructions.isEmpty() || event.instructions.getFirst().step != 0)
            return false;

        return switch (event.instructions.getFirst().opcode) {
            case EVENT_Exit, EVENT_OnTimer, EVENT_OnMapReload, EVENT_OnLongTimer, EVENT_OnCanShowDialogItemCmp,
                    EVENT_OnMapLeave, EVENT_OnDateTimer -> false;
            default -> true;
        };
    }

    /**
     * @param eventId                   Event id to check.
     * @return                          Hint to show, if any. For an event that enters a house, it's the name of the
     *                                  house and not the event's own text. Note that unlike {@code function()}, this
     *                                  method returns an empty string for non-existent events.
     */
    public String hint(int eventId) {
        Event event = _eventsById.get(eventId);
        if (event == null || event.hintTextId == null)
            return "";

        // An event that enters a house shows the house's name in place of its own hint.
        for (EvtInstruction ir : event.instructions) {
            if (ir.opcode == EVENT_SpeakInHouse) {
                if (houseTable.indices().contains(ir.data.house_id))
                    return houseTable.get(ir.data.house_id).name;
                break;
            }
        }

        return Processor.deps.levelString(event.hintTextId);
    }

    /**
     * Logs one event at trace level.
     *
     * @param eventId                   Event to log.
     * @param source                    Evt file this program was loaded from.
     */
    public void dump(int eventId, EvtSource source) {
        if (!logger().shouldLog(LogLevel.LOG_TRACE))
            return;

        Event event = _eventsById.get(eventId);
        if (event != null) {
            MM_TRACE("Event: {}", eventId);
            if (event.hintTextId != null)
                MM_TRACE("Hint: \"{}\"", hint(eventId));
            for (EvtInstruction ir : event.instructions)
                MM_TRACE("{}", ir.toString(source));
        } else {
            MM_TRACE("Event {} not found", eventId);
        }
    }
}
