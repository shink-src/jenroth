package org.jenroth.engine.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.tables.ObjectTable;
import org.jenroth.engine.turnengine.TurnEngine;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

class SpriteObjectTest {
    private final Party savedParty = Party.pParty;
    private final ObjectTable savedObjectTable = ObjectTable.pObjectTable;
    private final Timer savedGameTimer = Timer.gameTimer;

    @BeforeEach
    void createGlobals() {
        Party.pParty = new Party();
        ObjectTable.pObjectTable = new ObjectTable();
        ObjectTable.pObjectTable.pObjects.add(new ObjectData()); // Description 0 marks a free slot.
        Timer.gameTimer = new Timer();
    }

    @AfterEach
    void restoreGlobals() {
        SpriteObject.pSpriteObjects.clear();
        Actor.pActors.clear();
        TurnEngine.pTurnEngine.pending_actions = 0;
        Party.pParty = savedParty;
        ObjectTable.pObjectTable = savedObjectTable;
        Timer.gameTimer = savedGameTimer;
    }

    @Test
    void createStoresACopyInTheFirstFreeSlot() {
        SpriteObject.pSpriteObjects.add(spriteObject(1));
        SpriteObject.pSpriteObjects.add(spriteObject(0));
        SpriteObject source = spriteObject(2);

        assertEquals(1, source.Create(0, 0, 0, 0));
        assertEquals(2, source.Create(0, 0, 0, 0));
        source.uObjectDescID = 3;
        source.containing_item.itemId = ItemId.ITEM_CRUDE_LONGSWORD;

        assertEquals(2, SpriteObject.pSpriteObjects.get(1).uObjectDescID);
        assertEquals(ItemId.ITEM_NULL, SpriteObject.pSpriteObjects.get(1).containing_item.itemId);
    }

    @Test
    void compactingDropsFreeSlots() {
        for (int id : new int[] {0, 2, 0, 3, 0})
            SpriteObject.pSpriteObjects.add(spriteObject(id));

        SpriteObject.CompactLayingItemsList();

        assertEquals(2, SpriteObject.pSpriteObjects.size());
        assertEquals(2, SpriteObject.pSpriteObjects.get(0).uObjectDescID);
        assertEquals(3, SpriteObject.pSpriteObjects.get(1).uObjectDescID);
    }

    @Test
    void boltHittingAWallTurnsIntoItsImpactSpriteAndEndsItsTurnBasedAction() {
        describe(SpriteId.SPRITE_PROJECTILE_FIRE_BOLT, Flags.none(), 0);
        int impact = describe(SpriteId.SPRITE_PROJECTILE_FIRE_BOLT_IMPACT, Flags.none(), 0);
        SpriteObject bolt = spriteObject(1);
        bolt.spriteId = SpriteId.SPRITE_PROJECTILE_FIRE_BOLT;
        bolt.vVelocity = new Vec3f(100, 0, 0);
        bolt.spell_caster_pid = new Pid(ObjectType.OBJECT_Character, 0);
        bolt.uAttributes = Flags.of(SpriteAttribute.SPRITE_HALT_TURN_BASED);
        SpriteObject.pSpriteObjects.add(bolt);
        Party.pParty.bTurnBasedModeOn = true;
        TurnEngine.pTurnEngine.pending_actions = 1;

        assertFalse(SpriteObject.processSpellImpact(0, new Pid(ObjectType.OBJECT_Face, 0)));

        assertEquals(impact, bolt.uObjectDescID);
        assertEquals(SpriteId.SPRITE_PROJECTILE_FIRE_BOLT_IMPACT, bolt.spriteId);
        assertEquals(new Vec3f(), bolt.vVelocity);
        assertEquals(0, TurnEngine.pTurnEngine.pending_actions);
    }

    @Test
    void spriteAttachedToAnActorFollowsItUntilItsLifetimeEnds() {
        int effect = describe(SpriteId.SPRITE_OBJECT_EXPLODE, Flags.of(ObjectDescFlag.OBJECT_DESC_TEMPORARY), 100);
        Actor actor = new Actor(0);
        actor.pos = new Vec3f(10, 20, 30);
        actor.height = 100;
        Actor.pActors.add(actor);
        SpriteObject sprite = spriteObject(effect);
        sprite.uAttributes = Flags.of(SpriteAttribute.SPRITE_ATTACHED_TO_HEAD);
        sprite.spell_target_pid = new Pid(ObjectType.OBJECT_Actor, 0);
        SpriteObject.pSpriteObjects.add(sprite);
        Timer.gameTimer.restore(false, false, new Duration(), Duration.fromTicks(64), new Duration());

        SpriteObject.UpdateObjects();
        assertEquals(effect, sprite.uObjectDescID);
        assertEquals(new Vec3f(10, 20, 130), sprite.vPosition);

        SpriteObject.UpdateObjects();
        assertEquals(0, sprite.uObjectDescID);
    }

    @Test
    void loadingALevelRemovesEffectsAndKeepsItems() {
        int item = describe(SpriteId.SPRITE_10000, Flags.none(), 0);
        int effect = describe(SpriteId.SPRITE_OBJECT_EXPLODE, Flags.of(ObjectDescFlag.OBJECT_DESC_UNPICKABLE), 0);
        SpriteObject.pSpriteObjects.add(spriteObject(item));
        SpriteObject.pSpriteObjects.add(spriteObject(effect));

        SpriteObject.InitializeSpriteObjects();

        assertEquals(item, SpriteObject.pSpriteObjects.get(0).uObjectDescID);
        assertEquals(0, SpriteObject.pSpriteObjects.get(1).uObjectDescID);
    }

    private static int describe(SpriteId id, Flags<ObjectDescFlag> flags, int lifetimeTicks) {
        ObjectData data = new ObjectData();
        data.uObjectID = id;
        data.uFlags = flags;
        data.uLifetime = Duration.fromTicks(lifetimeTicks);
        ObjectTable.pObjectTable.pObjects.add(data);
        return ObjectTable.pObjectTable.pObjects.size() - 1;
    }

    private static SpriteObject spriteObject(int objectDescId) {
        SpriteObject result = new SpriteObject();
        result.uObjectDescID = objectDescId;
        return result;
    }
}
