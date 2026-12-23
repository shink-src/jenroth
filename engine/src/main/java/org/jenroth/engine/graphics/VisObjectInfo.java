package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Any;

import org.jenroth.engine.Pid;

public class VisObjectInfo {
    public Pid object_pid = new Pid();
    public short depth = -1;
    public VisObjectType object_type = VisObjectType_Any;

    public VisObjectInfo copy() {
        VisObjectInfo result = new VisObjectInfo();
        result.object_pid = object_pid;
        result.depth = depth;
        result.object_type = object_type;
        return result;
    }
}
