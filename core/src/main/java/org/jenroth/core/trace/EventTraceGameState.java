package org.jenroth.core.trace;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.library.geometry.Vec3i;

/**
 * Game state recorded at the start and at the end of an event trace.
 */
public class EventTraceGameState {
    public String locationName = "";
    public Vec3i partyPosition = new Vec3i();
    public List<EventTraceCharacterState> characters = new ArrayList<>();
}
