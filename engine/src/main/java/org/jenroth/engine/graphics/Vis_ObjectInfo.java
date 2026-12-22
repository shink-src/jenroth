package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Any;

import org.jenroth.engine.Pid;

public class Vis_ObjectInfo {
    public Pid object_pid = new Pid();
    public short depth = -1;
    public VisObjectType object_type = VisObjectType_Any;

    public Vis_ObjectInfo copy() {
        Vis_ObjectInfo result = new Vis_ObjectInfo();
        result.object_pid = object_pid;
        result.depth = depth;
        result.object_type = object_type;
        return result;
    }
}
