package org.jenroth.engine.evt;

import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;

import org.jenroth.engine.Pid;

/**
 * Which event runs, and what it runs for.
 *
 * @param source                            Evt file the event is from.
 * @param eventId                           Event id.
 * @param objectPid                         Face or decoration that triggered the event, or empty when none did.
 * @param duringMapLoad                     The loading screen is still up, so status texts are dropped and an NPC
 *                                          dialogue waits for the first frame, like Archibald's on entering MM7's Land
 *                                          of the Giants, out12.evt event 1.
 */
public record EvtContext(EvtSource source, int eventId, Pid objectPid, boolean duringMapLoad) {
    public EvtContext() {
        this(EVT_SOURCE_MAP, 0);
    }

    public EvtContext(EvtSource source, int eventId) {
        this(source, eventId, new Pid());
    }

    public EvtContext(EvtSource source, int eventId, Pid objectPid) {
        this(source, eventId, objectPid, false);
    }
}
