package org.jenroth.engine.evt;

/**
 * An event paused on a dialogue.
 *
 * @param context                           Event that is paused.
 * @param step                              Step the event resumes from.
 */
public record EvtContinuation(EvtContext context, int step) {}
