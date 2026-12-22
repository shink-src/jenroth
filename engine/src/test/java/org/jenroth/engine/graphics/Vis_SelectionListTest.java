package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Face;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Sprite;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.Pid;

class Vis_SelectionListTest {
    @Test
    void sortsByDepthKeepingTheOrderOfEqualDepths() {
        Vis_SelectionList list = new Vis_SelectionList();
        list.AddObject(VisObjectType_Sprite, 30, Pid.sprite(0));
        list.AddObject(VisObjectType_Face, 10, Pid.face(1));
        list.AddObject(VisObjectType_Sprite, 20, Pid.sprite(2));
        list.AddObject(VisObjectType_Sprite, 10, Pid.sprite(3));

        list.create_object_pointers(Vis_SelectionList.PointerCreationType.Unique);
        list.sort_object_pointers();

        assertEquals(Pid.face(1), list.object_pointers[0].object_pid);
        assertEquals(Pid.sprite(3), list.object_pointers[1].object_pid);
        assertEquals(Pid.sprite(2), list.object_pointers[2].object_pid);
        assertEquals(Pid.sprite(0), list.object_pointers[3].object_pid);
    }
}
