package org.jenroth.engine.tables;

import org.jenroth.core.time.Duration;

public class NPCSacrificeStatus {
    public boolean inProgress = false; // Dark sacrifice is in progress for this hired NPC?
    public Duration elapsedTime = new Duration(); // Time elapsed since the spell was cast.
    public Duration endTime = new Duration(); // Total time of the animation - NPC will be removed once this time is reached.

    public NPCSacrificeStatus copy() {
        NPCSacrificeStatus result = new NPCSacrificeStatus();
        result.inProgress = inProgress;
        result.elapsedTime = elapsedTime;
        result.endTime = endTime;
        return result;
    }
}
