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
    private final Map<PlatformEventType, List<PlatformEventFilter>> filters = new EnumMap<>(PlatformEventType.class);
    private boolean insideEvent = false;

    @Override
    public void event(PlatformEvent event) {
        insideEvent = true;
        try {
            List<PlatformEventFilter> filters = this.filters.getOrDefault(event.type, List.of());
            for (int i = filters.size() - 1; i >= 0; i--)
                if (filters.get(i).event(event))
                    return;
        } finally {
            insideEvent = false;
        }
    }

    public void installEventFilter(PlatformEventFilter filter) {
        assert !insideEvent; // This can be properly supported, but right now it's not really needed.

        for (PlatformEventType eventType : filter.eventTypes())
            filters.computeIfAbsent(eventType, key -> new ArrayList<>()).add(filter);
    }

    public void removeEventFilter(PlatformEventFilter filter) {
        assert !insideEvent; // This can be properly supported, but right now it's not really needed.

        for (PlatformEventType eventType : filter.eventTypes())
            filters.getOrDefault(eventType, new ArrayList<>()).removeIf(installed -> installed == filter);
    }
}
