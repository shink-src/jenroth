package org.jenroth.engine.tables;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.objects.SpriteId;

public final class ObjectTable {
    public static ObjectTable pObjectTable = null;

    public List<ObjectData> pObjects = new ArrayList<>();

    // TODO(captainurist): rename to objectDataId, it takes a SpriteId, not an item id.
    public int objectIDByItemID(SpriteId uItemID) {
        for (int i = 0; i < pObjects.size(); i++)
            if (uItemID.equals(pObjects.get(i).uObjectID))
                return i;
        return 0;
    }
}
