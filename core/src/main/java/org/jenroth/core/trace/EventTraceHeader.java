package org.jenroth.core.trace;

import org.jenroth.library.config.ConfigPatch;

public class EventTraceHeader {
    /** Size of the save file associated with the trace. */
    public int saveFileSize = -1;

    /** Config diff relative to the default config. Applied before loading the save associated with the trace. */
    public ConfigPatch config = new ConfigPatch();

    /** Game state at the start of the trace, right after the save is loaded. */
    public EventTraceGameState startState = new EventTraceGameState();

    /** Game state at the end of the trace. */
    public EventTraceGameState endState = new EventTraceGameState();

    /** Random state after loading the save file associated with the trace, as returned by {@code grng->peek(1024)}. */
    public int afterLoadRandomState = -1;

    // TODO(captainurist): std::string saveFileChecksum;
}
