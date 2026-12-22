package org.jenroth.engine;

import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.library.geometry.Vec3f;

public class SpawnPoint {
    public Vec3f position = new Vec3f();
    public ObjectType type = ObjectType.OBJECT_None;
    public ItemTreasureLevel treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;
    public int monsterIndex = 0;
    public boolean spawnsOnAlert = false; // Monsters spawn only while `GetAlertStatus()` matches this.
    public int group = 0;

    public SpawnPoint copy() {
        SpawnPoint result = new SpawnPoint();
        result.position = position;
        result.type = type;
        result.treasureLevel = treasureLevel;
        result.monsterIndex = monsterIndex;
        result.spawnsOnAlert = spawnsOnAlert;
        result.group = group;
        return result;
    }
}
