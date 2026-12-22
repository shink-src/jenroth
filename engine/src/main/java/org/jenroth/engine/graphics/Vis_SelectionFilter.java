package org.jenroth.engine.graphics;

import static org.jenroth.engine.ObjectType.OBJECT_None;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Any;

import org.jenroth.engine.ObjectType;
import org.jenroth.utility.Flags;

// NOTE: The variable names here are correct when the filter is used for VisObjectType_Sprite, but wrong for
// VisObjectType_Face
public class Vis_SelectionFilter { // stru157
    public VisObjectType vis_object_type = VisObjectType_Any;
    public ObjectType object_type = OBJECT_None;
    public int at_ai_state = 0;
    public int no_at_ai_state = 0;
    public Flags<VisSelectFlag> select_flags = Flags.none();

    public Vis_SelectionFilter() {}

    public Vis_SelectionFilter(VisObjectType vis_object_type, ObjectType object_type, int at_ai_state,
            int no_at_ai_state, Flags<VisSelectFlag> select_flags) {
        this.vis_object_type = vis_object_type;
        this.object_type = object_type;
        this.at_ai_state = at_ai_state;
        this.no_at_ai_state = no_at_ai_state;
        this.select_flags = select_flags;
    }
}
