package org.jenroth.engine.objects;

import org.jenroth.library.geometry.Vec3f;

public class ActorJob {
    public Vec3f vPos = new Vec3f();
    public int uAttributes = 0;
    public int uAction = 0;
    public int uHour = 0;
    public int uDay = 0;
    public int uMonth = 0;

    public ActorJob copy() {
        ActorJob result = new ActorJob();
        result.vPos = vPos;
        result.uAttributes = uAttributes;
        result.uAction = uAction;
        result.uHour = uHour;
        result.uDay = uDay;
        result.uMonth = uMonth;
        return result;
    }
}
