package org.jenroth.engine.graphics;

import org.jenroth.engine.Pid;

public record VisPidAndDepth(Pid pid, int depth) {
    public VisPidAndDepth() {
        this(new Pid(), 0);
    }
}
