package org.jenroth.engine.graphics;

import org.jenroth.engine.Pid;

public record Vis_PIDAndDepth(Pid pid, int depth) {
    public Vis_PIDAndDepth() {
        this(new Pid(), 0);
    }
}
