package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.VisSelectionList.PointerCreationType.All;

import java.util.Arrays;
import java.util.Comparator;

import org.jenroth.engine.Pid;
import org.jenroth.utility.IntEnum;

public class VisSelectionList {
    public enum PointerCreationType implements IntEnum {
        All(0),
        Unique(1);

        private final int value;
        PointerCreationType(int value) { this.value = value; }
        @Override public int value() { return value; }

        public static PointerCreationType of(int value) { return IntEnum.of(PointerCreationType.class, value); }
    }

    public final VisObjectInfo[] object_pool = new VisObjectInfo[512];
    public final VisObjectInfo[] object_pointers = new VisObjectInfo[512];
    public int uSize = 0;

    public VisSelectionList() {
        for (int i = 0; i < object_pool.length; i++)
            object_pool[i] = new VisObjectInfo();
    }

    //----- (004C2551) --------------------------------------------------------
    public VisObjectInfo selectionPointers(VisObjectType pVisObjectType, Pid pid) {
        for (int i = 0; i < this.uSize; ++i)
            if (this.object_pool[i].object_type == pVisObjectType && this.object_pool[i].object_pid.equals(pid))
                return this.object_pool[i];
        return null;
    }

    public void createObjectPointers() {
        createObjectPointers(All);
    }

    //----- (004C2591) --------------------------------------------------------
    public void createObjectPointers(PointerCreationType type) {
        switch (type) {
            case All -> {
                for (int i = 0; i < uSize; ++i)
                    object_pointers[i] = object_pool[i];
            }

            // The inner condition never triggers, references are compared and not values. It may be a
            // decompilation error.
            case Unique -> {
                boolean create = true;

                for (int i = 0; i < uSize; ++i) {
                    for (int j = 0; j < i; ++j) {
                        if (object_pointers[j] == object_pool[i]) {
                            create = false;
                            break;
                        }
                    }

                    if (create)
                        object_pointers[i] = object_pool[i];
                }
            }
        }
    }

    //----- (004C264A) --------------------------------------------------------
    public void sortObjectPointers() {
        Arrays.sort(object_pointers, 0, uSize, Comparator.comparingInt(info -> info.depth));
    }

    public void addObject(VisObjectType type, int depth, Pid pid) {
        if (uSize >= object_pool.length)
            return;
        object_pool[uSize].object_type = type;
        object_pool[uSize].depth = (short) depth;
        object_pool[uSize].object_pid = pid;
        uSize++;
    }
}
