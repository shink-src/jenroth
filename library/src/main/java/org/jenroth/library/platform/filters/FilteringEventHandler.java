package org.jenroth.library.platform.filters;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventType;

/**
 * Event handler that passes each event through the installed filters, the last installed one first, until one of them
 * consumes it.
 */
public class FilteringEventHandler extends PlatformEventHandler {
    private final Map<PlatformEventType, List<PlatformEventFilter>> _filters = new EnumMap<>(PlatformEventType.class);
    private boolean _insideEvent = false;

    @Override
    public void event(PlatformEvent event) {
        _insideEvent = true;
        try {
            List<PlatformEventFilter> filters = _filters.getOrDefault(event.type, List.of());
            for (int i = filters.size() - 1; i >= 0; i--)
                if (filters.get(i).event(event))
                    return;
        } finally {
            _insideEvent = false;
        }
    }

    public void installEventFilter(PlatformEventFilter filter) {
        assert !_insideEvent; // This can be properly supported, but right now it's not really needed.

        for (PlatformEventType eventType : filter.eventTypes())
            _filters.computeIfAbsent(eventType, key -> new ArrayList<>()).add(filter);
    }

    public void removeEventFilter(PlatformEventFilter filter) {
        assert !_insideEvent; // This can be properly supported, but right now it's not really needed.

        for (PlatformEventType eventType : filter.eventTypes())
            _filters.getOrDefault(eventType, new ArrayList<>()).removeIf(installed -> installed == filter);
    }
}
