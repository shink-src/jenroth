package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Face;
import static org.jenroth.engine.graphics.VisObjectType.VisObjectType_Sprite;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.Pid;

class VisSelectionListTest {
    @Test
    void sortsByDepthKeepingTheOrderOfEqualDepths() {
        VisSelectionList list = new VisSelectionList();
        list.addObject(VisObjectType_Sprite, 30, Pid.sprite(0));
        list.addObject(VisObjectType_Face, 10, Pid.face(1));
        list.addObject(VisObjectType_Sprite, 20, Pid.sprite(2));
        list.addObject(VisObjectType_Sprite, 10, Pid.sprite(3));

        list.createObjectPointers(VisSelectionList.PointerCreationType.Unique);
        list.sortObjectPointers();

        assertEquals(Pid.face(1), list.object_pointers[0].object_pid);
        assertEquals(Pid.sprite(3), list.object_pointers[1].object_pid);
        assertEquals(Pid.sprite(2), list.object_pointers[2].object_pid);
        assertEquals(Pid.sprite(0), list.object_pointers[3].object_pid);
    }
}
