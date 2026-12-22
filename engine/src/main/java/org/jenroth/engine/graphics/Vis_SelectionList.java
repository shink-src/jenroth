package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.Vis_SelectionList.PointerCreationType.All;

import java.util.Arrays;
import java.util.Comparator;

import org.jenroth.engine.Pid;
import org.jenroth.utility.IntEnum;

public class Vis_SelectionList {
    public enum PointerCreationType implements IntEnum {
        All(0),
        Unique(1);

        private final int _value;
        PointerCreationType(int value) { _value = value; }
        @Override public int value() { return _value; }

        public static PointerCreationType of(int value) { return IntEnum.of(PointerCreationType.class, value); }
    }

    public final Vis_ObjectInfo[] object_pool = new Vis_ObjectInfo[512];
    public final Vis_ObjectInfo[] object_pointers = new Vis_ObjectInfo[512];
    public int uSize = 0;

    public Vis_SelectionList() {
        for (int i = 0; i < object_pool.length; i++)
            object_pool[i] = new Vis_ObjectInfo();
    }

    //----- (004C2551) --------------------------------------------------------
    public Vis_ObjectInfo SelectionPointers(VisObjectType pVisObjectType, Pid pid) {
        for (int i = 0; i < this.uSize; ++i)
            if (this.object_pool[i].object_type == pVisObjectType && this.object_pool[i].object_pid.equals(pid))
                return this.object_pool[i];
        return null;
    }

    public void create_object_pointers() {
        create_object_pointers(All);
    }

    //----- (004C2591) --------------------------------------------------------
    public void create_object_pointers(PointerCreationType type) {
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
    public void sort_object_pointers() {
        Arrays.sort(object_pointers, 0, uSize, Comparator.comparingInt(info -> info.depth));
    }

    public void AddObject(VisObjectType type, int depth, Pid pid) {
        if (uSize >= object_pool.length)
            return;
        object_pool[uSize].object_type = type;
        object_pool[uSize].depth = (short) depth;
        object_pool[uSize].object_pid = pid;
        uSize++;
    }
}
