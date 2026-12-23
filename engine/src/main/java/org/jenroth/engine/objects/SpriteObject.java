package org.jenroth.engine.objects;

import java.util.ArrayList;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.Collisions;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.ParticleSw;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.utility.Flags;

import static org.jenroth.engine.AttackList.pushAoeAttack;
import static org.jenroth.engine.Engine.getGravityStrength;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.LevelType.LEVEL_INDOOR;
import static org.jenroth.engine.LevelType.LEVEL_OUTDOOR;
import static org.jenroth.engine.ObjectType.*;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.ObjectDescFlag.*;
import static org.jenroth.engine.data.SoundId.SOUND_fireBall;
import static org.jenroth.engine.data.SoundId.SOUND_splash;
import static org.jenroth.engine.data.SoundPlaybackMode.SOUND_MODE_PID;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.evt.Processor.runEvent;
import static org.jenroth.engine.graphics.Collisions.*;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TriggerByObject;
import static org.jenroth.engine.graphics.IndoorLocation.getIndoorFloorZ;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.odmGetFloorLevel;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.OutdoorTerrain.worldToGrid;
import static org.jenroth.engine.graphics.ParticleEngine.trail_particle_generator;
import static org.jenroth.engine.graphics.ParticleFlag.*;
import static org.jenroth.engine.graphics.PolygonType.POLYGON_Floor;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.ActorAbility.ABILITY_ATTACK1;
import static org.jenroth.engine.objects.ActorAttribute.*;
import static org.jenroth.engine.objects.ActorBuff.*;
import static org.jenroth.engine.objects.DamageType.*;
import static org.jenroth.engine.objects.ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE;
import static org.jenroth.engine.objects.ItemId.ITEM_NULL;
import static org.jenroth.engine.objects.ItemId.ITEM_SPELLBOOK_FIREBALL;
import static org.jenroth.engine.objects.ItemSource.ITEM_SOURCE_MAP;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.Mastery.*;
import static org.jenroth.engine.objects.MonsterEnumFunctions.supertypeForMonsterId;
import static org.jenroth.engine.objects.MonsterHostility.HOSTILITY_FRIENDLY;
import static org.jenroth.engine.objects.MonsterId.MONSTER_INVALID;
import static org.jenroth.engine.objects.MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD;
import static org.jenroth.engine.objects.SpeechId.SPEECH_AVOID_DAMAGE;
import static org.jenroth.engine.objects.SpriteAttribute.*;
import static org.jenroth.engine.objects.SpriteEnumFunctions.impactSprite;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.spells.Spells.spell_fx_renderer;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.library.logger.Logger.mmError;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import org.jenroth.utility.math.TrigTableLookup;

public class SpriteObject {
    public static ArrayList<SpriteObject> pSpriteObjects = new ArrayList<>();

    public SpriteId spriteId = SpriteId.SPRITE_NULL;
    public int uObjectDescID = 0; // Index into pObjectTable->pObjects. Zero means free slot, can reuse.
    public Vec3f vPosition = new Vec3f();
    public Vec3f vVelocity = new Vec3f();
    public int uFacing = 0;
    public Flags<SpriteAttribute> uAttributes = Flags.none();
    public int uSectorID = 0;
    public Duration timeSinceCreated = new Duration();
    public Duration tempLifetime = new Duration();
    public short field_22_glow_radius_multiplier = 1;
    public Item containing_item = new Item(); // For arrows this contains the bow that was used, enchantments are
                                              // checked on impact.
    public SpellId uSpellID = SpellId.SPELL_NONE;
    public int spell_level = 0;
    public Mastery spell_skill = Mastery.MASTERY_NONE;
    public int field_54 = 0;
    public Pid spell_caster_pid = new Pid();
    public Pid spell_target_pid = new Pid();
    public byte field_60_distance_related_prolly_lod = 0;
    public ActorAbility spellCasterAbility = ActorAbility.ABILITY_ATTACK1;
    public Vec3f initialPosition = new Vec3f();
    public Duration _lastParticleTime = new Duration();
    public Duration _ticksPerParticle = Duration.fromTicks(2); // how many ticks between particles

    public SpriteObject copy() {
        SpriteObject result = new SpriteObject();
        result.assign(this);
        return result;
    }

    /** Copies all fields of {@code other} into this sprite object. */
    public void assign(SpriteObject other) {
        spriteId = other.spriteId;
        uObjectDescID = other.uObjectDescID;
        vPosition = other.vPosition;
        vVelocity = other.vVelocity;
        uFacing = other.uFacing;
        uAttributes = other.uAttributes;
        uSectorID = other.uSectorID;
        timeSinceCreated = other.timeSinceCreated;
        tempLifetime = other.tempLifetime;
        field_22_glow_radius_multiplier = other.field_22_glow_radius_multiplier;
        containing_item = other.containing_item.copy();
        uSpellID = other.uSpellID;
        spell_level = other.spell_level;
        spell_skill = other.spell_skill;
        field_54 = other.field_54;
        spell_caster_pid = other.spell_caster_pid;
        spell_target_pid = other.spell_target_pid;
        field_60_distance_related_prolly_lod = other.field_60_distance_related_prolly_lod;
        spellCasterAbility = other.spellCasterAbility;
        initialPosition = other.initialPosition;
        _lastParticleTime = other._lastParticleTime;
        _ticksPerParticle = other._ticksPerParticle;
    }

    public boolean attachedToActor() {
        return uAttributes.has(SpriteAttribute.SPRITE_ATTACHED_TO_HEAD);
    }

    /**
     * Stores a copy of this sprite object in a free slot of {@code pSpriteObjects}. This function should not be called
     * for any item in the {@code pSpriteObjects} list.
     *
     * @param yaw                           Yaw angle of the velocity.
     * @param pitch                         Pitch angle of the velocity.
     * @param speed                         Speed, 0 for a sprite object at rest.
     * @param which_char                    1-based character whose portrait the sprite starts at, or 0.
     * @return                              Index of the new sprite object, or -1 if {@code uObjectDescID} is 0.
     */
    public int create(int yaw, int pitch, int speed, int which_char) {
        // check for valid sprite object
        if (uObjectDescID == 0)
            return -1;

        // TODO(pskelton): refactor this so check isnt needed
        // To prevent memory corruption this function should never be called for any item in pSpriteObjects
        for (SpriteObject ref : pSpriteObjects)
            assert ref != this;

        // find free sprite slot
        int sprite_slot = -1;
        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            if (pSpriteObjects.get(i).uObjectDescID == 0) {
                sprite_slot = i;
                break;
            }
        }

        if (sprite_slot == -1) {
            sprite_slot = pSpriteObjects.size();
            pSpriteObjects.add(new SpriteObject());
        }

        // set initial position
        initialPosition = vPosition;

        // set start timer for particle emmission
        _lastParticleTime = Timer.animTimer.time();

        // move sprite so it looks like it originates from char portrait
        switch (which_char) {
            case 0 -> {} // do nothing
            case 1 -> vPosition = vPosition.plus(Vec3f.fromPolar(24, uFacing + TrigTableLookup.uIntegerHalfPi, 0));
            case 2 -> vPosition = vPosition.plus(Vec3f.fromPolar(8, uFacing + TrigTableLookup.uIntegerHalfPi, 0));
            case 3 -> vPosition = vPosition.plus(Vec3f.fromPolar(8, uFacing - TrigTableLookup.uIntegerHalfPi, 0));
            case 4 -> vPosition = vPosition.plus(Vec3f.fromPolar(24, uFacing - TrigTableLookup.uIntegerHalfPi, 0));
            default -> {
                assert false;
                return 0;
            }
        }

        // set blank velocity
        vVelocity = new Vec3f();

        // calcualte angle velocity
        if (speed != 0)
            vVelocity = Vec3f.fromPolar(speed, yaw, pitch);

        // copy sprite object into slot
        pSpriteObjects.get(sprite_slot).assign(this);
        return sprite_slot;
    }

    /**
     * Processes the GM Shrink Ray spell, which affects a group of actors.
     *
     * @return                              Whether the spell shrunk any actor.
     * @offset 0x46BEF1
     */
    public boolean applyShrinkRayAoe() {
        boolean isApplied = false;
        // Calculation was moved from initial sprite creation processing
        Duration duration = Duration.fromMinutes(spell_level * 5);
        final int shrinkPower = 4;
        int effectDistance = engine.config.gameplay.ShrinkRayAoeDistance.value();

        for (Actor actor : pActors) {
            if (actor.canBeDamaged()) {
                float distanceSq = actor.pos.minus(vPosition).plus(new Vec3f(0, 0, actor.height / 2)).lengthSqr();
                float checkDistanceSq = (effectDistance + actor.radius) * (effectDistance + actor.radius);

                if (distanceSq <= checkDistanceSq) {
                    if (actor.doesDmgTypeDoDamage(DAMAGE_DARK)) {
                        actor.buffs.get(ACTOR_BUFF_SHRINK).apply(pParty.getPlayingTime().plus(duration), spell_skill,
                                shrinkPower, 0, -1);
                        actor.attributes = actor.attributes.with(ACTOR_AGGRESSOR);
                        isApplied = true;
                    }
                }
            }
        }
        return isApplied;
    }

    public void explosionTraps() {
        MapData mapData = pMapTable.pInfos.get(engine._currentLoadedMapId);
        int dir_x = (int) (pParty.pos.x() - vPosition.x());
        int dir_y = (int) (pParty.pos.y() - vPosition.y());
        int dir_z = (int) (pParty.pos.z() + pParty.eyeLevel - vPosition.z());
        if (new Vec3i(dir_x, dir_y, dir_z).length() <= 768) {
            int trapDamage = 5;
            if (mapData.trapDamageD20DiceCount != 0)
                trapDamage += grng.randomDice(mapData.trapDamageD20DiceCount, 20);
            DamageType pDamageType;
            switch (spriteId.value()) {
                case SpriteId.Values.SPRITE_TRAP_FIRE -> pDamageType = DAMAGE_FIRE;
                case SpriteId.Values.SPRITE_TRAP_LIGHTNING -> pDamageType = DAMAGE_AIR;
                case SpriteId.Values.SPRITE_TRAP_COLD -> pDamageType = DAMAGE_WATER;
                case SpriteId.Values.SPRITE_TRAP_BODY -> pDamageType = DAMAGE_BODY;
                default -> {
                    return;
                }
            }
            for (OeCharacter player : pParty.pCharacters) {
                int perceptionCheckValue = player.getPerception() + 20;
                if (player.canAct() && grng.random(perceptionCheckValue) > 20) {
                    player.playReaction(SPEECH_AVOID_DAMAGE);
                } else {
                    player.receiveDamage(trapDamage, pDamageType);
                }
            }
        }
    }

    public Duration getLifetime() {
        return pObjectTable.pObjects.get(uObjectDescID).uLifetime;
    }

    public SpriteFrame spriteFrame() {
        ObjectData objectData = pObjectTable.pObjects.get(uObjectDescID);
        return pSpriteFrameTable.getFrame(objectData.uSpriteID, timeSinceCreated);
    }

    public boolean isUnpickable() {
        return pObjectTable.pObjects.get(uObjectDescID).uFlags.has(OBJECT_DESC_UNPICKABLE);
    }

    public boolean hasSprite() {
        return !pObjectTable.pObjects.get(uObjectDescID).noSprite();
    }

    public Color getParticleTrailColor() {
        return pObjectTable.pObjects.get(uObjectDescID).uParticleTrailColor;
    }

    public void spellSpriteStop() {
        timeSinceCreated = new Duration();
        vVelocity = new Vec3f();
    }

    private static void createSpriteTrailParticle(Vec3f pos, Flags<ObjectDescFlag> flags) {
        if (flags.has(OBJECT_DESC_TRAIL_FIRE)) {
            spell_fx_renderer.addFireParticle(pos);
            return;
        }

        ParticleSw particle = new ParticleSw();
        particle.x = pos.x();
        particle.y = pos.y();
        particle.z = pos.z();
        if (flags.has(OBJECT_DESC_TRAIL_LINE)) {
            particle.type = Flags.of(ParticleType_Line);
            // TODO(captainurist): TBH this makes no sense, investigate
            particle.uDiffuse = new Color(vrng.random(0x100), vrng.random(0x100), 0, 0);
            particle.timeToLive = Duration.fromTicks(64);
            particle.texture = null;
            particle.particle_size = 1.0f;
            spell_fx_renderer.particle_engine.addParticle(particle);
        } else if (flags.has(OBJECT_DESC_TRAIL_PARTICLE)) {
            particle.type = Flags.of(ParticleType_Bitmap, ParticleType_Ascending);
            // TODO(captainurist): TBH this makes no sense, investigate
            particle.uDiffuse = new Color(vrng.random(0x100), vrng.random(0x100), 0, 0);
            // Was either 1 or 2 secs, we made it into [1, 2).
            particle.timeToLive = Duration.randomRealtimeSeconds(vrng, 1, 2);
            particle.texture = spell_fx_renderer.effpar03;
            particle.particle_size = 1.0f;
            spell_fx_renderer.particle_engine.addParticle(particle);
        }
    }

    private static boolean isOutOfBounds(Vec3f pos) {
        return Math.abs(pos.x()) > 32767 || Math.abs(pos.y()) > 32767 || Math.abs(pos.z()) > 20000;
    }

    private static Vec3f bounceOffDecoration(Vec3f pos, Vec3f velocity, Pid decoration) {
        Vec2f deltaXY = pos.xy().minus(pLevelDecorations.get(decoration.id()).vPosition.xy());
        float velLenXY = velocity.xy().length();
        float velRotXY = (float) Math.atan2(deltaXY.x(), deltaXY.y());
        return new Vec3f((float) Math.cos(velRotXY) * velLenXY, (float) Math.sin(velRotXY) * velLenXY, velocity.z());
    }

    private static Vec3f bounceOffFace(Vec3f velocity, BLVFace face, float speed) {
        Vec3f normal = face.facePlane.normal();
        float dotFix = Math.abs(normal.dot(velocity));
        dotFix = Math.max(dotFix, speed / 8);
        float newZVel = dotFix * normal.z();
        float x = velocity.x() + 2 * dotFix * normal.x();
        float y = velocity.y() + 2 * dotFix * normal.y();
        float z = velocity.z();
        if (normal.z() <= 0.48828125f) { // was 32000 fixpoint, 32000/65536=0.488...
            newZVel = 2 * newZVel;
        } else {
            z += newZVel;
            newZVel = 0.48828125f * newZVel;
        }
        z += newZVel;
        return new Vec3f(x, y, z);
    }

    private static void triggerFace(BLVFace face) {
        if (face.attributes.has(FACE_TriggerByObject))
            runEvent(new EvtContext(EVT_SOURCE_MAP, face.eventId));
    }

    /**
     * @offset 0x47136C
     */
    //----- (0047136C) --------------------------------------------------------
    public static void updateObjectBLV(int uLayingItemID) {
        SpriteObject pSpriteObject = pSpriteObjects.get(uLayingItemID);
        ObjectData pObject = pObjectTable.pObjects.get(pSpriteObject.uObjectDescID);

        // Break early if we're out of bounds.
        if (isOutOfBounds(pSpriteObject.vPosition)) {
            if (pSpriteObject.containing_item.itemId != ITEM_NULL)
                mmError("Deleting item '{}' at ({}, {}, {}) - out of bounds",
                        pSpriteObject.containing_item.getDisplayName(), pSpriteObject.vPosition.x(),
                        pSpriteObject.vPosition.y(), pSpriteObject.vPosition.z());
            remove(uLayingItemID);
            return;
        }

        IndoorLocation.IndoorFloorZ floor = getIndoorFloorZ(pSpriteObject.vPosition, pSpriteObject.uSectorID);
        pSpriteObject.uSectorID = floor.sectorId();
        int uFaceID = floor.faceId();
        float floor_lvl = floor.z();
        if (floor_lvl <= -30000) {
            if (pSpriteObject.containing_item.itemId != ITEM_NULL)
                mmError("Deleting item '{}' at ({}, {}, {}) - no floor found",
                        pSpriteObject.containing_item.getDisplayName(), pSpriteObject.vPosition.x(),
                        pSpriteObject.vPosition.y(), pSpriteObject.vPosition.z());
            remove(uLayingItemID);
            return;
        }

        boolean noGravity = pObject.uFlags.has(OBJECT_DESC_NO_GRAVITY);
        // flying objects / projectiles
        boolean flying = noGravity || floor_lvl <= pSpriteObject.vPosition.z() - 3;
        if (flying && !noGravity)
            pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(
                    pSpriteObject.vVelocity.z() - gameTimer.dt().ticks() * getGravityStrength());

        while (true) {
            // TODO(pskelton): move to Collisions
            if (flying && !moveObjectBLV(uLayingItemID, pSpriteObject, pObject))
                return;

            if (pObject.uFlags.has(OBJECT_DESC_INTERACTABLE) && !processSpellImpact(uLayingItemID, new Pid()))
                return;

            pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(floor_lvl + 1);
            BLVFace floorFace = pIndoor.faces.get(uFaceID);
            if (floorFace.polygonType == POLYGON_Floor) {
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(0);
            } else if (floorFace.facePlane.normal().z() < 0.68664550781f) { // was 45000 fixpoint
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(
                        pSpriteObject.vVelocity.z() - gameTimer.dt().ticks() * getGravityStrength());
            }
            pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
            if (pSpriteObject.vVelocity.xy().lengthSqr() < 400) {
                pSpriteObject.vVelocity = new Vec3f();
                if (!pObject.uFlags.has(OBJECT_DESC_NO_SPRITE))
                    return;
                createSpriteTrailParticle(pSpriteObject.vPosition, pObject.uFlags);
                return;
            }
            // TODO(Nik-RE-dev): is this correct?
            flying = true;
        }
    }

    /**
     * Moves a flying sprite object through an indoor level, bouncing it off whatever it hits.
     *
     * @return                              Whether the object is to be settled on the floor after the movement.
     */
    private static boolean moveObjectBLV(int uLayingItemID, SpriteObject pSpriteObject, ObjectData pObject) {
        collision_state.check_hi = false;
        collision_state.radius_lo = pObject.uRadius;
        collision_state.radius_hi = 0;
        collision_state.total_move_distance = 0;
        for (int loop = 0; loop < 100; loop++) {
            collision_state.position_hi = pSpriteObject.vPosition.plus(new Vec3f(0, 0, collision_state.radius_lo));
            collision_state.position_lo = collision_state.position_hi;
            collision_state.velocity = pSpriteObject.vVelocity;
            collision_state.uSectorID = pSpriteObject.uSectorID;
            if (collision_state.prepareAndCheckIfStationary())
                return false;

            // TODO(Nik-RE-dev): check purpose of inner loop
            for (int loop2 = 0; loop2 < 100; ++loop2) {
                collideIndoorWithGeometry(false);
                collideIndoorWithDecorations();

                if (pSpriteObject.spell_caster_pid.type() != OBJECT_Character)
                    collideWithParty(true);

                for (int actloop = 0; actloop < pActors.size(); ++actloop) {
                    // dont collide against self monster type
                    if (pSpriteObject.spell_caster_pid.type() == OBJECT_Actor
                            && pActors.get(pSpriteObject.spell_caster_pid.id()).monsterInfo.id
                                    == pActors.get(actloop).monsterInfo.id)
                        continue;

                    // not sure:
                    // pMonsterTable->pMonsters[v39b->monsterId-1].uToHitRadius
                    int radius = 0;
                    MonsterId monsterId = pActors.get(actloop).monsterId;
                    if (monsterId != MONSTER_INVALID) // not always filled in from scripted monsters
                        radius = pMonsterTable.monsters.get(monsterId).toHitRadius;
                    Collisions.collideWithActor(actloop, radius);
                }

                if (collideIndoorWithPortals())
                    break;
            }

            if (collision_state.adjusted_move_distance >= collision_state.move_distance) {
                pSpriteObject.vPosition =
                        collision_state.new_position_lo.minus(new Vec3f(0, 0, collision_state.radius_lo));
                pSpriteObject.uSectorID = collision_state.uSectorID;
                if (!pObject.uFlags.has(OBJECT_DESC_TRAIL_PARTICLE))
                    return false;
                createSpriteTrailParticle(pSpriteObject.vPosition, pObject.uFlags);
                return false;
            }

            Vec3f delta = collision_state.direction.times(collision_state.adjusted_move_distance);
            pSpriteObject.vPosition = pSpriteObject.vPosition.plus(delta);
            pSpriteObject.uSectorID = collision_state.uSectorID;
            collision_state.total_move_distance += collision_state.adjusted_move_distance;

            // if weve collided but dont need to react return
            if (pObject.uFlags.has(OBJECT_DESC_INTERACTABLE)
                    && !processSpellImpact(uLayingItemID, collision_state.pid))
                return false;

            int pidId = collision_state.pid.id();
            if (collision_state.pid.type() == OBJECT_Decoration)
                pSpriteObject.vVelocity = bounceOffDecoration(pSpriteObject.vPosition, pSpriteObject.vVelocity,
                        collision_state.pid);

            if (collision_state.pid.type() == OBJECT_Face) {
                BLVFace face = pIndoor.faces.get(pidId);
                if (face.polygonType != POLYGON_Floor) {
                    // Before this variable changed floor_lvl variable which is obviously invalid.
                    pSpriteObject.vVelocity = bounceOffFace(pSpriteObject.vVelocity, face, collision_state.speed);
                    triggerFace(face);
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
                    continue;
                }
                if (pObject.uFlags.has(OBJECT_DESC_BOUNCE)) {
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(-pSpriteObject.vVelocity.z() / 2);
                    if (pSpriteObject.vVelocity.z() < 10)
                        pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(0);
                    triggerFace(face);
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
                    continue;
                }
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(0);
                if (pSpriteObject.vVelocity.xy().lengthSqr() >= 400) {
                    triggerFace(face);
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
                    continue;
                }
                pSpriteObject.vVelocity = new Vec3f();
                pSpriteObject.vPosition =
                        pSpriteObject.vPosition.withZ(pIndoor.vertices.get(face.vertexIds[0]).z() + 1);
            }
            pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
        }
        return true;
    }

    /**
     * @offset 0x471C03
     */
    public static void updateObjectODM(int uLayingItemID) {
        SpriteObject pSpriteObject = pSpriteObjects.get(uLayingItemID);
        ObjectData object = pObjectTable.pObjects.get(pSpriteObject.uObjectDescID);

        // Break early if we're out of bounds.
        if (isOutOfBounds(pSpriteObject.vPosition)) {
            if (pSpriteObject.containing_item.itemId != ITEM_NULL)
                mmError("Deleting item '{}' at ({}, {}, {}) - out of bounds",
                        pSpriteObject.containing_item.getDisplayName(), pSpriteObject.vPosition.x(),
                        pSpriteObject.vPosition.y(), pSpriteObject.vPosition.z());
            remove(uLayingItemID);
            return;
        }

        boolean isHighSlope = pOutdoor.pTerrain.isSlopeTooHighByPos(pSpriteObject.vPosition);
        OutdoorLocation.ODMFloorLevel floor = odmGetFloorLevel(pSpriteObject.vPosition);
        int floorFaceId = floor.faceId();
        boolean onWater = floor.onWater();
        float level = floor.z();
        boolean isAboveGround = pSpriteObject.vPosition.z() > level + 1;
        if (!isAboveGround && onWater) {
            int splashZ = (int) (level + 60);
            if (floorFaceId != -1)
                splashZ = (int) (level + 30);
            createSplashObject(new Vec3f(pSpriteObject.vPosition.x(), pSpriteObject.vPosition.y(), splashZ));
            remove(uLayingItemID);
        }

        if (!object.uFlags.has(OBJECT_DESC_NO_GRAVITY)) {
            if (isAboveGround) {
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(
                        pSpriteObject.vVelocity.z() - gameTimer.dt().ticks() * getGravityStrength());
            } else if (isHighSlope) {
                Vec3f normf = pOutdoor.pTerrain.normalByPos(pSpriteObject.vPosition);
                pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(level + 1);
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(
                        pSpriteObject.vVelocity.z() - gameTimer.dt().ticks() * getGravityStrength());

                float dotp = Math.abs(normf.dot(pSpriteObject.vVelocity));
                pSpriteObject.vVelocity = pSpriteObject.vVelocity.plus(normf.times(dotp));
            } else {
                if (object.uFlags.has(OBJECT_DESC_INTERACTABLE)) {
                    if (pSpriteObject.vPosition.z() < level)
                        pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(level + 1);
                    if (!processSpellImpact(uLayingItemID, new Pid()))
                        return;
                }
                pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(level + 1);
                if (object.uFlags.has(OBJECT_DESC_BOUNCE)) {
                    float bounceZVel = -(pSpriteObject.vVelocity.z() / 2.0f);
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(bounceZVel);
                    if (bounceZVel < 10.0f)
                        pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(0.0f);
                } else {
                    pSpriteObject.vVelocity = pSpriteObject.vVelocity.withZ(0.0f);
                }

                pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
                if (pSpriteObject.vVelocity.xy().lengthSqr() < 400) {
                    pSpriteObject.vVelocity = new Vec3f(0, 0, pSpriteObject.vVelocity.z());
                    createSpriteTrailParticle(pSpriteObject.vPosition, object.uFlags);
                    return;
                }
            }
        }
        if (object.uFlags.has(OBJECT_DESC_INTERACTABLE)) {
            if (Math.abs(pSpriteObject.vPosition.x()) > 32768 || Math.abs(pSpriteObject.vPosition.y()) > 32768
                    || pSpriteObject.vPosition.z() <= level || pSpriteObject.vPosition.z() > 13000) {
                if (pSpriteObject.vPosition.z() < level)
                    pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(level + 1);
                if (!processSpellImpact(uLayingItemID, new Pid()))
                    return;
            }
        }

        // TODO(pskelton): move to collisions
        collision_state.check_hi = false;
        collision_state.radius_lo = object.uRadius;
        collision_state.radius_hi = 0;
        collision_state.total_move_distance = 0;
        for (int i = 0; i < 100; i++) {
            collision_state.uSectorID = 0;
            collision_state.position_lo = pSpriteObject.vPosition.plus(new Vec3f(0, 0, collision_state.radius_lo));
            collision_state.position_hi = collision_state.position_lo;
            collision_state.velocity = pSpriteObject.vVelocity;
            if (collision_state.prepareAndCheckIfStationary())
                return;

            collideOutdoorWithModels(false);
            collideOutdoorWithDecorations(worldToGrid(pSpriteObject.vPosition));
            ObjectType casterType = pSpriteObject.spell_caster_pid.type();
            if (casterType != OBJECT_Character)
                collideWithParty(false);
            if (casterType == OBJECT_Actor) {
                int actorId = pSpriteObject.spell_caster_pid.id();
                // TODO: why pActors.size() - 1? Should just check for .size()
                if (actorId >= 0 && actorId < pActors.size() - 1) {
                    for (int j = 0; j < pActors.size(); ++j)
                        if (pActors.get(actorId).getActorsRelation(pActors.get(j)) != HOSTILITY_FRIENDLY)
                            Collisions.collideWithActor(j, 0);
                }
            } else {
                // TODO(captainurist): projectiles can fly right through small actors - an ice bolt aimed at a peasant
                //                     ~250 units away missed it and hit a titan further along the flight path.
                for (int j = 0; j < pActors.size(); ++j)
                    Collisions.collideWithActor(j, 0);
            }
            int collisionZ = (int) (collision_state.new_position_lo.z() - collision_state.radius_lo);
            Vec3f collisionPos = collision_state.new_position_lo.minus(new Vec3f(0, 0, collision_state.radius_lo));
            OutdoorLocation.ODMFloorLevel collisionFloor = odmGetFloorLevel(collisionPos);
            float collisionLevel = collisionFloor.z();
            // TOOD(Nik-RE-dev): why initail "onWater" is used?
            if (onWater && collisionZ < collisionLevel + 60) {
                int splashZ = (int) (level + 60);
                if (collisionFloor.faceId() != -1)
                    splashZ = (int) (collisionLevel + 30);
                createSplashObject(new Vec3f(pSpriteObject.vPosition.x(), pSpriteObject.vPosition.y(), splashZ));
                remove(uLayingItemID);
                return;
            }
            if (collision_state.adjusted_move_distance >= collision_state.move_distance) {
                pSpriteObject.vPosition =
                        collision_state.new_position_lo.minus(new Vec3f(0, 0, collision_state.radius_lo));
                pSpriteObject.uSectorID = collision_state.uSectorID;
                createSpriteTrailParticle(pSpriteObject.vPosition, object.uFlags);
                return;
            }

            Vec3f delta = collision_state.direction.times(collision_state.adjusted_move_distance);
            pSpriteObject.vPosition = pSpriteObject.vPosition.plus(delta);
            pSpriteObject.uSectorID = collision_state.uSectorID;
            collision_state.total_move_distance += collision_state.adjusted_move_distance;
            if (object.uFlags.has(OBJECT_DESC_INTERACTABLE)) {
                if (pSpriteObject.vPosition.z() < level)
                    pSpriteObject.vPosition = pSpriteObject.vPosition.withZ(level + 1);
                if (!processSpellImpact(uLayingItemID, collision_state.pid))
                    return;
            }

            if (collision_state.pid.type() == OBJECT_Decoration)
                pSpriteObject.vVelocity = bounceOffDecoration(pSpriteObject.vPosition, pSpriteObject.vVelocity,
                        collision_state.pid);

            if (collision_state.pid.type() == OBJECT_Face) {
                BLVFace face = pOutdoor.face(collision_state.pid);
                if (face.polygonType == POLYGON_Floor) {
                    pSpriteObject.vPosition =
                            pSpriteObject.vPosition.withZ(pOutdoor.vertices.get(face.vertexIds[0]).z() + 1);
                    if (pSpriteObject.vVelocity.xy().lengthSqr() >= 400) {
                        triggerFace(face);
                    } else {
                        pSpriteObject.vVelocity = new Vec3f();
                    }
                } else {
                    pSpriteObject.vVelocity = bounceOffFace(pSpriteObject.vVelocity, face, collision_state.speed);
                    triggerFace(face);
                }
            }
            pSpriteObject.vVelocity = pSpriteObject.vVelocity.times(0.89263916f); // was 58500 fp
        }
    }

    public static void remove(int uLayingItemID) {
        SpriteObject object = pSpriteObjects.get(uLayingItemID);
        object.uObjectDescID = 0;
        if (pParty.bTurnBasedModeOn) {
            if (object.uAttributes.has(SPRITE_HALT_TURN_BASED)) {
                object.uAttributes = object.uAttributes.without(SPRITE_HALT_TURN_BASED);
                --pTurnEngine.pending_actions;
            }
        }
    }

    public static boolean dropItemAt(SpriteId spriteType, Vec3f pos, int speed) {
        return dropItemAt(spriteType, pos, speed, 1);
    }

    public static boolean dropItemAt(SpriteId spriteType, Vec3f pos, int speed, int count) {
        return dropItemAt(spriteType, pos, speed, count, false);
    }

    public static boolean dropItemAt(SpriteId spriteType, Vec3f pos, int speed, int count, boolean randomRotate) {
        return dropItemAt(spriteType, pos, speed, count, randomRotate, Flags.none());
    }

    public static boolean dropItemAt(SpriteId spriteType, Vec3f pos, int speed, int count, boolean randomRotate,
                                     Flags<SpriteAttribute> attributes) {
        return dropItemAt(spriteType, pos, speed, count, randomRotate, attributes, null);
    }

    /**
     * Create sprite(s).
     *
     * @param spriteType                    Type of sprite to drop.
     * @param pos                           Position of sprite.
     * @param speed                         Speed of sprite.
     * @param count                         Number of sprites to drop.
     * @param randomRotate                  Randomize direction vector of sprite (if false drop will be vertical).
     * @param attributes                    Sprite attributes.
     * @param item                          Containing item of sprite (may be null).
     * @offset 0x42F7EB
     */
    public static boolean dropItemAt(SpriteId spriteType, Vec3f pos, int speed, int count, boolean randomRotate,
                                     Flags<SpriteAttribute> attributes, Item item) {
        SpriteObject pSpellObject = new SpriteObject();

        pSpellObject.spriteId = spriteType;
        pSpellObject.uObjectDescID = pObjectTable.objectIDByItemID(spriteType);
        pSpellObject.vPosition = pos;
        pSpellObject.uAttributes = attributes;
        pSpellObject.uSectorID = pIndoor.getSector(pos);
        pSpellObject.containing_item.reset();
        if (item != null)
            pSpellObject.containing_item.assign(item);

        if (!pSpellObject.uAttributes.has(SPRITE_IGNORE_RANGE))
            for (ItemId i : pItemTable.items.indices())
                if (pItemTable.items.get(i).spriteId.equals(spriteType))
                    pSpellObject.containing_item.itemId = i;

        if (randomRotate) {
            for (int i = 0; i < count; i++) {
                // Not sure if using grng is right here, but would rather err on the side of safety.
                pSpellObject.uFacing = grng.random(TrigTableLookup.uIntegerDoublePi);
                int pitch = TrigTableLookup.uIntegerQuarterPi + grng.random(TrigTableLookup.uIntegerQuarterPi);
                pSpellObject.create(pSpellObject.uFacing, pitch, speed, 0);
            }
        } else {
            pSpellObject.uFacing = 0;
            for (int i = 0; i < count; i++)
                pSpellObject.create(pSpellObject.uFacing, TrigTableLookup.uIntegerHalfPi, speed, 0);
        }
        return true;
    }

    /** Splash on water. */
    public static void createSplashObject(Vec3f pos) {
        SpriteObject sprite = new SpriteObject();
        sprite.containing_item.reset();
        sprite.spriteId = SpriteId.SPRITE_WATER_SPLASH;
        sprite.uObjectDescID = pObjectTable.objectIDByItemID(sprite.spriteId);
        sprite.vPosition = pos;
        sprite.uSectorID = pIndoor.getSector(pos);
        int objID = sprite.create(0, 0, 0, 0);
        if (objID != -1)
            pAudioPlayer.playSound(SOUND_splash, SOUND_MODE_PID, new Pid(OBJECT_Sprite, objID));
    }

    public static void initializeSpriteObjects() {
        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            SpriteObject item = pSpriteObjects.get(i);
            // Vanilla also removed SPRITE_DROPPED_BY_PLAYER sprites here. In MM6, MM7 and MM8 an item left on the
            // ground was gone once the party left the map and came back, while a save load on the same map kept it.
            // OE keeps such items.
            if (item.uObjectDescID != 0 && item.isUnpickable())
                remove(i);
        }
    }

    /**
     * Post-generates the items of the sprite objects on the current map. On outdoor maps also snaps the map-placed ones
     * to the ground. Called during level loading.
     */
    public static void arrangeSpriteObjects() {
        for (SpriteObject object : pSpriteObjects) {
            if (object.uObjectDescID == 0)
                continue;
            object.containing_item.postGenerate(ITEM_SOURCE_MAP);
            if (object.uAttributes.has(SPRITE_DROPPED_BY_PLAYER) || object.isUnpickable())
                continue;
            if (uCurrentlyLoadedLevelType == LEVEL_OUTDOOR) {
                object.vPosition = object.vPosition.withZ(odmGetFloorLevel(object.vPosition).z());
            } else {
                IndoorLocation.IndoorFloorZ floor = getIndoorFloorZ(object.vPosition, object.uSectorID);
                object.uSectorID = floor.sectorId();
                if (floor.z() > -29000) {
                    // Spawns outside walkable space keep their z, physics deletes and logs them.
                    object.vPosition = object.vPosition.withZ(floor.z());
                }
            }
        }
    }

    public static void compactLayingItemsList() {
        int new_obj_pos = 0;

        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            if (pSpriteObjects.get(i).uObjectDescID != 0) {
                if (i != new_obj_pos) {
                    pSpriteObjects.get(new_obj_pos).assign(pSpriteObjects.get(i));
                    pSpriteObjects.get(i).uObjectDescID = 0;
                }
                new_obj_pos++;
            }
        }

        pSpriteObjects.subList(new_obj_pos, pSpriteObjects.size()).clear();
    }

    public static void updateObjects() {
        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            SpriteObject sprite = pSpriteObjects.get(i);
            if (sprite.uAttributes.has(SPRITE_SKIP_A_FRAME)) {
                sprite.uAttributes = sprite.uAttributes.without(SPRITE_SKIP_A_FRAME);
                continue;
            }
            ObjectData object = pObjectTable.pObjects.get(sprite.uObjectDescID);
            if (sprite.attachedToActor()) {
                int actorId = sprite.spell_target_pid.id();
                if (actorId >= pActors.size())
                    continue;
                Actor actor = pActors.get(actorId);
                sprite.vPosition = actor.pos.plus(new Vec3f(0, 0, actor.height));
                if (sprite.uObjectDescID == 0)
                    continue;
                sprite.timeSinceCreated = sprite.timeSinceCreated.plus(gameTimer.dt());
                if (!object.uFlags.has(OBJECT_DESC_TEMPORARY))
                    continue;
                if (sprite.timeSinceCreated.compareTo(new Duration()) >= 0) {
                    Duration lifetime = object.uLifetime;
                    if (sprite.uAttributes.has(SPRITE_TEMPORARY))
                        lifetime = sprite.tempLifetime;
                    if (sprite.timeSinceCreated.compareTo(lifetime) < 0)
                        continue;
                }
                remove(i);
                continue;
            }
            if (sprite.uObjectDescID != 0) {
                Duration lifetime = new Duration();
                sprite.timeSinceCreated = sprite.timeSinceCreated.plus(gameTimer.dt());
                if (object.uFlags.has(OBJECT_DESC_TEMPORARY)) {
                    if (sprite.timeSinceCreated.compareTo(new Duration()) < 0) {
                        remove(i);
                        continue;
                    }
                    lifetime = object.uLifetime;
                    if (sprite.uAttributes.has(SPRITE_TEMPORARY))
                        lifetime = sprite.tempLifetime;
                }
                if (!object.uFlags.has(OBJECT_DESC_TEMPORARY) || sprite.timeSinceCreated.compareTo(lifetime) < 0) {
                    if (uCurrentlyLoadedLevelType == LEVEL_INDOOR) {
                        updateObjectBLV(i);
                    } else {
                        updateObjectODM(i);
                    }
                    if (!pParty.bTurnBasedModeOn || !object.uFlags.has(OBJECT_DESC_TEMPORARY))
                        continue;
                    if (pParty.pos.minus(sprite.vPosition).length() <= 5120)
                        continue;
                    // Temporary object in turn based mode that gets too far from party
                    remove(i);
                    continue;
                }
                // Lifetime expired
                if (!object.uFlags.has(OBJECT_DESC_INTERACTABLE)) {
                    remove(i);
                    continue;
                }
                processSpellImpact(i, new Pid(OBJECT_Sprite, i));
            }
        }
    }

    /** Turns {@code object} into a motionless {@code sprite}, removing it if that sprite has no object description. */
    private static void stopAsSprite(int uLayingItemID, SpriteObject object, SpriteId sprite) {
        object.spriteId = sprite;
        object.uObjectDescID = pObjectTable.objectIDByItemID(sprite);
        if (object.uObjectDescID == 0)
            remove(uLayingItemID);
        object.spellSpriteStop();
    }

    private static void playImpactSound(SpellId spell, int uLayingItemID) {
        pAudioPlayer.playSpellSound(spell, true, SOUND_MODE_PID, new Pid(OBJECT_Sprite, uLayingItemID));
    }

    private static void playExplosionSound(int uLayingItemID) {
        pAudioPlayer.playSound(SOUND_fireBall, SOUND_MODE_PID, new Pid(OBJECT_Sprite, uLayingItemID));
    }

    private static void pushImpactAttack(int uLayingItemID, ActorAbility ability) {
        pushAoeAttack(new Pid(OBJECT_Sprite, uLayingItemID), engine.config.gameplay.AoeDamageDistance.value(),
                pSpriteObjects.get(uLayingItemID).vPosition, ability);
    }

    private static void generateImpactParticles(SpriteObject object, ObjectData objectData) {
        if (objectData.uFlags.has(OBJECT_DESC_TRAIL_PARTICLE))
            trail_particle_generator.generateTrailParticles((int) object.vPosition.x(), (int) object.vPosition.y(),
                    (int) object.vPosition.z(), objectData.uParticleTrailColor);
    }

    /**
     * @return                              Whether the sprite object keeps flying through {@code pid}.
     * @offset 0x46BFFA
     */
    public static boolean processSpellImpact(int uLayingItemID, Pid pid) {
        SpriteObject object = pSpriteObjects.get(uLayingItemID);
        ObjectData objectData = pObjectTable.pObjects.get(object.uObjectDescID);

        if (pid.type() == OBJECT_Actor) {
            if (object.spell_caster_pid.type() == OBJECT_Actor
                    && pActors.get(object.spell_caster_pid.id()).getActorsRelation(pActors.get(pid.id()))
                            == HOSTILITY_FRIENDLY)
                return true;
        } else {
            if (pid.type() == OBJECT_Character && object.spell_caster_pid.type() == OBJECT_Character)
                return true;
        }

        if (pParty.bTurnBasedModeOn) {
            if (object.uAttributes.has(SPRITE_HALT_TURN_BASED)) {
                --pTurnEngine.pending_actions;
                object.uAttributes = object.uAttributes.without(SPRITE_HALT_TURN_BASED);
            }
        }
        // bugfix  v2->spell_caster_pid.id()==1000
        if (pid.type() == OBJECT_Face && object.spell_caster_pid.type() != OBJECT_Character
                && object.spell_caster_pid.id() < pActors.size()) {
            Actor caster = pActors.get(object.spell_caster_pid.id());
            caster.attributes = caster.attributes.with(ACTOR_LAST_SPELL_MISSED);
        }

        switch (object.spriteId.value()) {
            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_SPIKE:
            case SpriteId.Values.SPRITE_SPELL_AIR_SPARKS:
            case SpriteId.Values.SPRITE_SPELL_DARK_TOXIC_CLOUD: {
                if (pid.type() == OBJECT_Face || pid.type() == OBJECT_Decoration || pid.type() == OBJECT_None)
                    return true;
                if (pid.type() != OBJECT_Sprite) {
                    applySpellSpriteDamage(uLayingItemID, pid);
                    stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                    playImpactSound(object.uSpellID, uLayingItemID);
                    return false;
                }
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                playExplosionSound(uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_PROJECTILE_AIR_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_EARTH_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_FIRE_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_WATER_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_BODY_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_MIND_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_SPIRIT_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_LIGHT_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_DARK_BOLT:
            case SpriteId.Values.SPRITE_PROJECTILE_BLASTER: {
                applySpellSpriteDamage(uLayingItemID, pid);
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                return false;
            }

            case SpriteId.Values.SPRITE_PROJECTILE_ARROW:
            case SpriteId.Values.SPRITE_PROJECTILE_FLAMING_ARROW: {
                // Note that ITEM_SPELLBOOK_FIREBALL is an MM6 remnant here,
                // in MM6 it was Percival artifact (id 405) which has swiftness and carnage enchantments
                if (object.containing_item.itemId != ITEM_SPELLBOOK_FIREBALL
                        && object.containing_item.specialEnchantment != ITEM_ENCHANTMENT_OF_CARNAGE) {
                    object.spellSpriteStop();
                    applySpellSpriteDamage(uLayingItemID, pid);
                    remove(uLayingItemID);
                    playImpactSound(object.uSpellID, uLayingItemID);
                    return false;
                }
                stopAsSprite(uLayingItemID, object, SpriteId.SPRITE_OBJECT_EXPLODE);
                playExplosionSound(uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_OBJECT_EXPLODE: { // actor death explode
                stopAsSprite(uLayingItemID, object, SpriteId.SPRITE_OBJECT_EXPLODE_IMPACT);
                pushImpactAttack(uLayingItemID, ABILITY_ATTACK1);
                generateImpactParticles(object, objectData);
                playExplosionSound(uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_FIRE_FIRE_BOLT:
            case SpriteId.Values.SPRITE_SPELL_FIRE_INCINERATE:
            case SpriteId.Values.SPRITE_SPELL_AIR_LIGHTNING_BOLT:
            case SpriteId.Values.SPRITE_SPELL_WATER_POISON_SPRAY:
            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BOLT:
            case SpriteId.Values.SPRITE_SPELL_WATER_ACID_BURST:
            case SpriteId.Values.SPRITE_SPELL_EARTH_STUN:
            case SpriteId.Values.SPRITE_SPELL_EARTH_DEADLY_SWARM:
            case SpriteId.Values.SPRITE_SPELL_EARTH_BLADES:
            case SpriteId.Values.SPRITE_SPELL_EARTH_MASS_DISTORTION:
            case SpriteId.Values.SPRITE_SPELL_MIND_MIND_BLAST:
            case SpriteId.Values.SPRITE_SPELL_MIND_PSYCHIC_SHOCK:
            case SpriteId.Values.SPRITE_SPELL_BODY_HARM:
            case SpriteId.Values.SPRITE_SPELL_BODY_FLYING_FIST:
            case SpriteId.Values.SPRITE_SPELL_LIGHT_LIGHT_BOLT:
            case SpriteId.Values.SPRITE_SPELL_LIGHT_SUNRAY:
            case SpriteId.Values.SPRITE_SPELL_DARK_SHARPMETAL: {
                applySpellSpriteDamage(uLayingItemID, pid);
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BLAST: {
                object.spriteId = SpriteId.SPRITE_SPELL_WATER_ICE_BLAST_FALLOUT;
                object.uObjectDescID = pObjectTable.objectIDByItemID(object.spriteId);
                if (object.uObjectDescID == 0)
                    remove(uLayingItemID);
                object.vVelocity = new Vec3f();
                int iceParticles = object.spell_skill == MASTERY_GRANDMASTER ? 9 : 7;
                int yaw = object.uFacing - TrigTableLookup.uIntegerDoublePi;
                SpriteObject temp = object.copy();
                for (int i = 0; i < iceParticles; i++) {
                    yaw += TrigTableLookup.uIntegerQuarterPi;
                    temp.create(yaw, 0, 1000, 0);
                }
                remove(uLayingItemID);
                playImpactSound(temp.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_WATER_ICE_BLAST_FALLOUT: {
                stopAsSprite(uLayingItemID, object, SpriteId.SPRITE_SPELL_WATER_ICE_BLAST_IMPACT);
                applySpellSpriteDamage(uLayingItemID, pid);
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_EARTH_ROCK_BLAST: {
                if (pid.type() == OBJECT_Face || pid.type() == OBJECT_Decoration || pid.type() == OBJECT_None)
                    return true;
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                pushImpactAttack(uLayingItemID, ABILITY_ATTACK1);
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_EARTH_DEATH_BLOSSOM: {
                object.spriteId = SpriteId.SPRITE_SPELL_EARTH_DEATH_BLOSSOM_FALLOUT;
                object.uObjectDescID = pObjectTable.objectIDByItemID(object.spriteId);
                if (object.uObjectDescID == 0)
                    remove(uLayingItemID);
                object.vVelocity = new Vec3f();
                int yaw = object.uFacing - TrigTableLookup.uIntegerDoublePi;
                SpriteObject temp = object.copy();
                for (int i = 0; i < 8; i++) {
                    int yawRandomDelta = grng.randomInSegment(-128, 128);
                    int randomSpeed = grng.randomInSegment(5, 500);
                    yaw += TrigTableLookup.uIntegerQuarterPi;
                    temp.create(yaw + yawRandomDelta, 0, randomSpeed, 0);
                }
                remove(uLayingItemID);
                playImpactSound(temp.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_EARTH_DEATH_BLOSSOM_FALLOUT: {
                stopAsSprite(uLayingItemID, object, SpriteId.SPRITE_SPELL_EARTH_DEATH_BLOSSOM_IMPACT);
                pushImpactAttack(uLayingItemID, object.spellCasterAbility);
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_LIGHT_DESTROY_UNDEAD: {
                if (pid.type() == OBJECT_Actor
                        && supertypeForMonsterId(pActors.get(pid.id()).monsterInfo.id) == MONSTER_SUPERTYPE_UNDEAD) {
                    applySpellSpriteDamage(uLayingItemID, pid);
                }
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            case SpriteId.Values.SPRITE_SPELL_MIND_CHARM:
            case SpriteId.Values.SPRITE_SPELL_LIGHT_PARALYZE:
            case SpriteId.Values.SPRITE_SPELL_DARK_SHRINKING_RAY:
                return impactStatusSpell(uLayingItemID, object, pid);

            case SpriteId.Values.SPRITE_SPELL_FIRE_METEOR_SHOWER:
            case SpriteId.Values.SPRITE_SPELL_AIR_STARBURST:
                if (pid.type() == OBJECT_Actor)
                    return true;
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                pushImpactAttack(uLayingItemID, object.spellCasterAbility);
                generateImpactParticles(object, objectData);
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;

            case SpriteId.Values.SPRITE_SPELL_FIRE_FIREBALL:
            case SpriteId.Values.SPRITE_SPELL_DARK_DRAGON_BREATH: {
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                pushImpactAttack(uLayingItemID, object.spellCasterAbility);
                generateImpactParticles(object, objectData);
                playImpactSound(object.uSpellID, uLayingItemID);
                return false;
            }

            default:
                return false;
        }
    }

    /** {@code processSpellImpact} for Charm, Paralyze and Shrinking Ray, which put a buff on what they hit. */
    private static boolean impactStatusSpell(int uLayingItemID, SpriteObject object, Pid pid) {
        boolean isDamaged = false;
        boolean isShrinkingRayAoe = object.spriteId.equals(SpriteId.SPRITE_SPELL_DARK_SHRINKING_RAY)
                && object.spell_skill == MASTERY_GRANDMASTER;
        if (pid.type() != OBJECT_Actor) {
            if (!isShrinkingRayAoe) {
                remove(uLayingItemID);
                return false;
            }
            isDamaged = object.applyShrinkRayAoe();
            if (isDamaged) {
                stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
                playImpactSound(object.uSpellID, uLayingItemID);
            } else {
                remove(uLayingItemID);
            }
            return false;
        }
        int shrinkPower = 0;
        // Calculation was moved from initial sprite creation processing
        Duration duration = Duration.fromMinutes(object.spell_level * 5);
        Mastery skillMastery = object.spell_skill;
        DamageType dmgType;
        ActorBuff buffIdx;
        switch (object.spriteId.value()) {
            case SpriteId.Values.SPRITE_SPELL_MIND_CHARM -> {
                dmgType = DAMAGE_MIND;
                buffIdx = ACTOR_BUFF_CHARM;
            }
            case SpriteId.Values.SPRITE_SPELL_LIGHT_PARALYZE -> {
                dmgType = DAMAGE_LIGHT;
                buffIdx = ACTOR_BUFF_PARALYZED;
            }
            case SpriteId.Values.SPRITE_SPELL_DARK_SHRINKING_RAY -> {
                dmgType = DAMAGE_DARK;
                buffIdx = ACTOR_BUFF_SHRINK;
            }
            default -> throw new AssertionError(object.spriteId);
        }
        Actor actor = pActors.get(pid.id());
        if (object.spriteId.equals(SpriteId.SPRITE_SPELL_DARK_SHRINKING_RAY)) {
            switch (skillMastery) {
                case MASTERY_NOVICE -> shrinkPower = 2;
                case MASTERY_EXPERT -> shrinkPower = 3;
                case MASTERY_MASTER, MASTERY_GRANDMASTER -> shrinkPower = 4;
                default -> {
                    assert false;
                }
            }
            actor.attributes = actor.attributes.with(ACTOR_AGGRESSOR);
        }

        if (!isShrinkingRayAoe) {
            if (actor.doesDmgTypeDoDamage(dmgType)) {
                isDamaged = true;
                if (object.spriteId.equals(SpriteId.SPRITE_SPELL_LIGHT_PARALYZE)) {
                    actor.aiState = AIState.Standing;
                    actor.updateAnimation();
                }
                actor.buffs.get(buffIdx).apply(pParty.getPlayingTime().plus(duration), skillMastery, shrinkPower, 0,
                        -1);
            }
        } else {
            isDamaged = object.applyShrinkRayAoe();
        }
        object.spell_level = 0;
        object.spell_skill = MASTERY_NONE;
        object.uSpellID = SpellId.SPELL_NONE;
        if (isDamaged) {
            stopAsSprite(uLayingItemID, object, impactSprite(object.spriteId));
            playImpactSound(object.uSpellID, uLayingItemID);
        } else {
            remove(uLayingItemID);
        }
        return false;
    }

    /**
     * @offset 0x43A97E
     */
    public static void applySpellSpriteDamage(int uLayingItemID, Pid pid) {
        SpriteObject object = pSpriteObjects.get(uLayingItemID);
        Pid spritePid = new Pid(OBJECT_Sprite, uLayingItemID);
        if (pid.type() == OBJECT_Character) {
            OeCharacter.damageCharacterFromMonster(spritePid, object.spellCasterAbility, -1);
        } else if (pid.type() == OBJECT_Actor) {
            Vec3f velF = object.vVelocity.normalized();
            switch (object.spell_caster_pid.type()) {
                case OBJECT_Actor -> Actor.actorDamageFromMonster(spritePid, pid.id(), velF, object.spellCasterAbility);
                case OBJECT_Character -> Actor.damageMonsterFromParty(spritePid, pid.id(), velF);
                case OBJECT_Sprite -> Actor.itemDamageFromActor(spritePid, pid.id(), velF);
                default -> {}
            }
        }
    }

    /**
     * @offset 0x46DEF2
     */
    public static int collideWithActor(int uLayingItemID, Pid pid) {
        int result = uLayingItemID;
        if (pObjectTable.pObjects.get(pSpriteObjects.get(uLayingItemID).uObjectDescID).uFlags
                .has(OBJECT_DESC_UNPICKABLE))
            result = processSpellImpact(uLayingItemID, pid) ? 1 : 0;
        return result;
    }
}
