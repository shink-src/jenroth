package org.jenroth.engine.graphics;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAnimation;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.math.FloatUtils;

import java.nio.IntBuffer;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.MapEnums.MODEL_INDOOR;
import static org.jenroth.engine.Mm7_data.ai_arrays_size;
import static org.jenroth.engine.Mm7_data.ai_near_actors_ids;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.CollisionState.COLLISIONS_EPS;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_INDOOR_SKY;
import static org.jenroth.engine.graphics.FaceAttribute.FACE_TriggerByMonster;
import static org.jenroth.engine.graphics.IndoorLocation.GetIndoorFloorZ;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.OutdoorLocation.ODM_GetFloorLevel;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.OutdoorTerrain.worldToGrid;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

public final class Collisions {
    public static final float allowedCollisionOvershoot = -100.0f; // Maximum allowed pushback from a collision surface.
    public static final float closestdist = 0.5f; // Closest allowed approach to collision surface.

    public static CollisionState collision_state = new CollisionState();

    private Collisions() {}

    /**
     * Result of {@link #ProcessPartyCollisionsBLV}.
     *
     * @param faceId                        Id of the floor face under the party.
     * @param faceEvent                     Event of a pressure plate that was bumped into, or the passed one.
     */
    public record PartyCollisionResultBLV(int faceId, int faceEvent) {}

    /**
     * Result of {@link #ProcessPartyCollisionsODM}.
     *
     * @param partyNewPos                   New party position.
     * @param partyInputSpeed               New party speed.
     * @param floorFaceId                   Id of the floor face under the party, or -1.
     * @param partyNotOnModel               Whether the party is on the terrain.
     * @param partyHasHitModel              Whether the party has bumped into a walkable model face.
     * @param triggerID                     Event of a pressure plate that was bumped into, or the passed one.
     */
    public record PartyCollisionResultODM(Vec3f partyNewPos, Vec3f partyInputSpeed, int floorFaceId,
            boolean partyNotOnModel, boolean partyHasHitModel, int triggerID) {}

    /**
     * @param found                         Whether there is a non-negative solution smaller than the current one.
     * @param newSoln                       That solution.
     */
    public record ShorterSolution(boolean found, float newSoln) {
        private static final ShorterSolution NONE = new ShorterSolution(false, 0);
    }

    /**
     * @param moveDistance                  Distance to move along the direction to touch the line.
     * @param intersection                  How far along the line the collision occurs, in [0, 1].
     */
    private record LineCollision(float moveDistance, float intersection) {}

    /**
     * @param moveDistance                  Distance to move along the direction to touch the face.
     * @param point                         Point at which the collision between the sphere and the face occurs.
     */
    private record FaceCollision(float moveDistance, Vec3f point) {}

    /**
     * @param pos                           Position of the sphere.
     * @param p1                            Starting point of line.
     * @param p2                            End point of line.
     * @param radius                        Radius to use.
     * @param currentmovedist               Current largest movement distance before a collision.
     * @param inside                        Whether collisions should happen when inside radius.
     * @return                              Collision of the sphere moving along {@code collision_state.direction} with
     *                                      the line, or null if there's none closer than {@code currentmovedist}.
     */
    private static LineCollision CollideSphereWithLine(Vec3f pos, Vec3f p1, Vec3f p2, float radius,
            float currentmovedist, boolean inside) {
        Vec3f dir = collision_state.direction;
        Vec3f edge = p2.minus(p1);
        Vec3f sphereToVertex = p1.minus(pos);
        float edgeLengthSqr = edge.lengthSqr();
        float edgeDotDir = edge.dot(dir);
        float edgeDotSphereToVertex = edge.dot(sphereToVertex);
        float sphereToVertexlengthsqr = sphereToVertex.lengthSqr();

        // distance from pos to line p1->p2 = ||(p1 - pos) X (p2 - p1)|| / ||(p2 - p1)||
        // but our pos is moving  pos = startpos + direction * distance
        // at collision, distance from pos to line will be radius
        // square for simplicty - expand with vector quadruple product
        // rearrange with respect to distance to form Ax^2 + Bx + C = 0

        float a = edgeLengthSqr * -dir.lengthSqr() + (edgeDotDir * edgeDotDir);
        float b = edgeLengthSqr * (2.0f * dir.dot(sphereToVertex)) - (2.0f * edgeDotDir * edgeDotSphereToVertex);
        float c = edgeLengthSqr * (radius * radius - sphereToVertexlengthsqr) +
                (edgeDotSphereToVertex * edgeDotSphereToVertex);

        ShorterSolution solution = hasShorterSolution(a, b, c, currentmovedist, inside);
        if (solution.found()) {
            // Collision point will be perpendicular to edge
            // Project the position at point of collision onto the edge
            float f = (edgeDotDir * solution.newSoln() - edgeDotSphereToVertex) / edgeLengthSqr;
            // is the collision within the points of the line
            if (f >= 0.0f && f <= 1.0f)
                return new LineCollision(solution.newSoln(), f);
        }

        return null;
    }

    /**
     * @param face                          Polygon to check collision against.
     * @param pos                           Actor position to check.
     * @param radius                        Actor radius.
     * @param dir                           Movement direction as a unit vector.
     * @param moveDistance                  Current movement distance, limits the vertex and edge collisions.
     * @param ignore_ethereal               Whether ethereal faces should be ignored by this function.
     * @param model_idx                     Model index, or {@code MODEL_INDOOR}.
     * @return                              Collision of the sphere moving along {@code dir} with the face, or null.
     * @offset 0x0047531C, 0x004754BF.
     */
    private static FaceCollision CollideSphereWithFace(BLVFace face, Vec3f pos, float radius, Vec3f dir,
            float moveDistance, boolean ignore_ethereal, int model_idx) {
        if (ignore_ethereal && face.Ethereal())
            return null;

        if (face.vertexIds.length < 3)
            return null; // Apparently this happens.

        float dir_normal_projection = dir.dot(face.facePlane.normal());
        // This is checked by the caller, we should be moving into the face or sideways, so projection of dir onto the
        // face normal should either be negative or close to zero. IE never collide with rear of face
        assert dir_normal_projection < COLLISIONS_EPS;

        if (dir_normal_projection > 0.0f) // Hitting backface.
            return null;

        float center_face_distance = face.facePlane.signedDistanceTo(pos);
        float move_distance = 0.0f;
        Vec3f projected_pos = pos;
        boolean sphereInPlane = false;
        if (FloatUtils.fuzzyIsNull(dir_normal_projection, COLLISIONS_EPS)) {
            if (Math.abs(center_face_distance) >= radius) {
                return null; // can never hit face
            } else {
                sphereInPlane = true; // Sphere is already touching the infinite plane
            }
        } else {
            // how far do we need to move the sphere to touch infinite plane
            move_distance = (center_face_distance - radius) / -dir_normal_projection;

            // This happens when we are already closer than the radius.
            // We are interested in edge collisions up to the point where the sphere center is touching the plane.
            if (move_distance < -radius)
                return null;
            // Moving almost parallel.
            // TODO(pskelton): should probably tweak EPS when finished moving to floats
            if (move_distance > 65536.0f)
                return null;
            projected_pos = projected_pos.plus(dir.times(move_distance).minus(face.facePlane.normal().times(radius)));
        }

        if (!sphereInPlane) {
            // projected pos of collsion should now be on the faceplace
            // TODO(captainurist): move into face->Contains.
            assert FloatUtils.fuzzyIsNull(face.facePlane.signedDistanceTo(projected_pos), COLLISIONS_EPS);

            // collision point is in face so can return
            if (face.Contains(projected_pos, model_idx))
                return new FaceCollision(move_distance, projected_pos);
        }

        // We may not be colliding with the surface of the face but could still be hitting its vertices or edges
        float startingDist = moveDistance;
        Vec3f new_collision_pos = null;

        // now collide with vertices - point sphere collision
        float a = dir.lengthSqr();
        for (int i = 0; i < face.vertexIds.length; ++i) {
            Vec3f vertPos = vertexPos(face, i, model_idx);

            float b = 2.0f * dir.dot(pos.minus(vertPos));
            float c = vertPos.minus(pos).lengthSqr() - radius * radius;

            ShorterSolution solution = hasShorterSolution(a, b, c, startingDist);
            if (solution.found()) {
                startingDist = solution.newSoln();
                new_collision_pos = vertPos;
            }
        }

        // now collide with edges
        for (int i = 0; i < face.vertexIds.length; ++i) {
            Vec3f vert1 = vertexPos(face, i, model_idx);
            Vec3f vert2 = vertexPos(face, (i + 1) % face.vertexIds.length, model_idx);

            // collide with line between the two verts
            LineCollision collision = CollideSphereWithLine(pos, vert1, vert2, radius, startingDist, false);
            if (collision != null) {
                startingDist = collision.moveDistance();
                new_collision_pos = vert1.plus(vert2.minus(vert1).times(collision.intersection()));
            }
        }

        if (new_collision_pos != null)
            return new FaceCollision(startingDist, new_collision_pos);

        return null; // No collision happened.
    }

    private static Vec3f vertexPos(BLVFace face, int index, int model_idx) {
        if (model_idx == MODEL_INDOOR)
            return pIndoor.vertices.get(face.vertexIds[index]);
        return pOutdoor.vertices.get(face.vertexIds[index]);
    }

    private static void collideOnce(BLVFace face, Pid face_pid, boolean ignore_ethereal, int model_idx, Vec3f old_pos,
            Vec3f new_pos, Vec3f dir, float radius, float height) {
        float distance_old = face.facePlane.signedDistanceTo(old_pos);
        float distance_new = face.facePlane.signedDistanceTo(new_pos);
        if (distance_old > 0 && (distance_old <= radius || distance_new <= radius) && distance_new <= distance_old) {
            FaceCollision collision = CollideSphereWithFace(face, old_pos, radius, dir, collision_state.move_distance,
                    ignore_ethereal, model_idx);

            if (collision != null && collision.moveDistance() < collision_state.adjusted_move_distance) {
                // We allow for a bit of negative movement in case we are already too close to the surface and need
                // pushback
                if (collision.moveDistance() > allowedCollisionOvershoot) {
                    collision_state.adjusted_move_distance = collision.moveDistance();
                    collision_state.collisionPos = collision.point();
                    collision_state.pid = face_pid;
                    collision_state.heightOffset = height;
                }
            }
        }
    }

    /**
     * Performs several collision checks between both the "feet" and the "head" spheres of the collision state, and the
     * provided face.
     *
     * @param face                          Face to check.
     * @param face_pid                      Pid of the provided face.
     * @param ignore_ethereal               Whether ethereal faces should be ignored by this function.
     * @param model_idx                     Model index, or {@code MODEL_INDOOR}.
     */
    private static void CollideBodyWithFace(BLVFace face, Pid face_pid, boolean ignore_ethereal, int model_idx) {
        // The C++ lambda takes the radius as an int.
        int radius_lo = (int) collision_state.radius_lo;
        int radius_hi = (int) collision_state.radius_hi;

        collideOnce(face, face_pid, ignore_ethereal, model_idx, collision_state.position_lo,
                collision_state.new_position_lo, collision_state.direction, radius_lo, 0.0f);

        if (!collision_state.check_hi)
            return;

        collideOnce(face, face_pid, ignore_ethereal, model_idx, collision_state.position_hi,
                collision_state.new_position_hi, collision_state.direction, radius_hi,
                collision_state.position_hi.z() - collision_state.position_lo.z());

        // Test some more spheres in the middle of the body to catch some edge cases
        Vec3f midPos = collision_state.position_lo.plus(collision_state.position_hi).dividedBy(2);
        Vec3f newMidPos = collision_state.new_position_lo.plus(collision_state.new_position_hi).dividedBy(2);
        collideOnce(face, face_pid, ignore_ethereal, model_idx, midPos, newMidPos, collision_state.direction,
                radius_hi, midPos.z() - collision_state.position_lo.z());

        // Try and test the center of the face if its within our cylinder and not too close to the midpoint
        float zCent = face.boundingBox.center().z();
        if (zCent > collision_state.position_lo.z() && zCent < collision_state.position_hi.z() &&
                Math.abs(midPos.z() - zCent) > 10) {
            float diff = zCent - collision_state.position_lo.z();
            midPos = midPos.withZ(zCent);
            newMidPos = newMidPos.withZ(collision_state.new_position_lo.z() + diff);
            collideOnce(face, face_pid, ignore_ethereal, model_idx, midPos, newMidPos, collision_state.direction,
                    radius_hi, diff);
        }
    }

    /**
     * Performs a collision check with a cylinder.
     *
     * @param center_lo                     Center of the cylinder's base.
     * @param radius                        Cylinder radius.
     * @param height                        Cylinder height.
     * @param pid                           Pid of the object represented by the cylinder.
     * @param jagged_top                    See {@code CollideWithParty}.
     * @return                              Whether there is a collision.
     */
    private static boolean CollideWithCylinder(Vec3f center_lo, float radius, float height, Pid pid,
            boolean jagged_top) {
        BBoxf bbox = BBoxf.forCylinder(center_lo, radius, height + radius);

        if (!collision_state.bbox.intersects(bbox))
            return false;

        float dist_x = center_lo.x() - collision_state.position_lo.x();
        float dist_y = center_lo.y() - collision_state.position_lo.y();
        Vec3f dir = collision_state.direction;

        // Length of dist vector projected onto collision_state.direction.
        float dist_dot_dir = dist_x * dir.x() + dist_y * dir.y();
        if (dist_dot_dir <= 0.0f)
            return false; // We're moving away from the cylinder.

        Vec3f vert1 = center_lo;
        Vec3f vert2 = center_lo.plus(new Vec3f(0, 0, height + radius));
        radius += collision_state.radius_lo;

        // For upright cylinders, find the optimal Z to test at: clamp the midpoint of the cylinder's Z range
        // to within the sphere's reachable Z extents. This avoids testing outside the sphere's actual reach.
        float opt_z = Math.clamp((vert1.z() + vert2.z()) / 2,
                collision_state.position_lo.z() - collision_state.radius_lo,
                collision_state.position_hi.z() + collision_state.radius_hi);
        Vec3f pos = new Vec3f(collision_state.position_lo.x(), collision_state.position_lo.y(), opt_z);

        LineCollision collision = CollideSphereWithLine(pos, vert1, vert2, radius,
                collision_state.adjusted_move_distance, true);
        if (collision != null) {
            Vec3f newPos = collision_state.position_lo.plus(dir.times(collision.moveDistance()));
            Vec3f dirC = center_lo.minus(newPos).normalized();
            collision_state.collisionPos = newPos.plus(dirC.times(collision_state.radius_lo));

            // set collision paramas
            collision_state.adjusted_move_distance = collision.moveDistance();
            collision_state.pid = pid;

            return true;
        }

        return false;
    }

    private static void CollideWithDecoration(int id) {
        LevelDecoration decor = pLevelDecorations.get(id);
        if (decor.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE))
            return;

        DecorationData desc = pDecorationTable.decoration(decor.uDecorationDescID);
        if (desc.canMoveThrough())
            return;

        CollideWithCylinder(decor.vPosition, desc.uRadius, desc.uDecorationHeight,
                new Pid(ObjectType.OBJECT_Decoration, id), false);
    }

    //
    // Public API.
    //

    /**
     * Performs collisions with level geometry in indoor levels. Updates {@code collision_state}.
     *
     * @param ignore_ethereal               Whether ethereal faces should be ignored by this function.
     * @offset 0x0046E44E.
     */
    public static void CollideIndoorWithGeometry(boolean ignore_ethereal) {
        int[] pSectorsArray = new int[10];
        pSectorsArray[0] = collision_state.uSectorID;
        int totalSectors = 1;

        // See if we're touching portals. If we do, we need to add corresponding sectors to the sectors array.
        BLVSector pSector = pIndoor.sectors.get(collision_state.uSectorID);
        for (int i = 0; i < pSector.portalIds.limit(); i++) {
            BLVFace pFace = pIndoor.faces.get(pSector.portalIds.get(i));
            if (!collision_state.bbox.intersects(pFace.boundingBox))
                continue;

            float distance = Math.abs(pFace.facePlane.signedDistanceTo(collision_state.position_lo));
            if (distance > collision_state.move_distance + collision_state.radius_lo)
                continue;

            pSectorsArray[totalSectors++] =
                    pFace.sectorId == collision_state.uSectorID ? pFace.backSectorId : pFace.sectorId;
            break;
        }

        for (int i = 0; i < totalSectors; i++) {
            pSector = pIndoor.sectors.get(pSectorsArray[i]);
            for (IntBuffer faceIds : new IntBuffer[] {pSector.floorIds, pSector.wallIds, pSector.ceilingIds}) {
                for (int j = 0; j < faceIds.limit(); j++) {
                    int face_id = faceIds.get(j);
                    BLVFace face = pIndoor.faces.get(face_id);
                    if (face.isPortal() || !collision_state.bbox.intersects(face.boundingBox))
                        continue;

                    if (engine._currentLoadedMapId == MapId.MAP_TEMPLE_OF_THE_LIGHT) // For #1706 glitch on waterway
                        if (face_id == 1181)
                            continue;

                    CollideBodyWithFace(face, new Pid(ObjectType.OBJECT_Face, face_id), ignore_ethereal, MODEL_INDOOR);
                }
            }
        }
    }

    /**
     * Performs collisions with models in outdoor levels. Updates {@code collision_state}.
     *
     * @param ignore_ethereal               Whether ethereal faces should be ignored by this function.
     * @offset 0x0046E889.
     */
    public static void CollideOutdoorWithModels(boolean ignore_ethereal) {
        for (BSPModel model : pOutdoor.pBModels) {
            if (!collision_state.bbox.intersects(model.boundingBox))
                continue;

            for (int faceId : model.faces) {
                BLVFace mface = pOutdoor.faces.get(faceId);
                if (!collision_state.bbox.intersects(mface.boundingBox))
                    continue;

                if (mface.isPortal())
                    continue;

                Pid pid = Pid.face(mface.faceId);
                CollideBodyWithFace(mface, pid, ignore_ethereal, model.index);
            }
        }
    }

    /**
     * @offset 0x0046E0B2.
     */
    public static void CollideIndoorWithDecorations() {
        BLVSector sector = pIndoor.sectors.get(collision_state.uSectorID);
        for (int i = 0; i < sector.decorationIds.limit(); i++)
            CollideWithDecoration(sector.decorationIds.get(i));
    }

    /**
     * @param gridPos                       Grid coordinates.
     * @offset 0x0046E26D.
     */
    public static void CollideOutdoorWithDecorations(Vec2i gridPos) {
        if (gridPos.x() < 0 || gridPos.x() > 127 || gridPos.y() < 0 || gridPos.y() > 127)
            return;

        int grid_index = gridPos.x() + (gridPos.y() << 7);
        int list_index = pOutdoor.pOMAP[grid_index];

        for (int i = list_index; i < pOutdoor.pFaceIDLIST.size(); i++) {
            Pid pid = pOutdoor.pFaceIDLIST.get(i);
            if (!pid.isValid())
                break;

            if (pid.type() != ObjectType.OBJECT_Decoration)
                continue;

            CollideWithDecoration(pid.id());
        }
    }

    /**
     * Performs collision checks with portals.
     *
     * @return                              True if there were no collisions with portals.
     * @offset 0x0046F04E.
     */
    public static boolean CollideIndoorWithPortals() {
        // TODO(pskelton): disable this for time being - this appears to be a obselete legacy collision remnant
        // Was meant to handle portal crossing to update sector id during movement
        // Causes issue where portal "collision" overrides actual wall collision
        return true;
    }

    public static boolean CollideWithActor(int actor_idx, int override_radius) {
        Actor actor = pActors.get(actor_idx);
        if (actor.aiState == AIState.Removed || actor.aiState == AIState.Dying || actor.aiState == AIState.Disabled ||
                actor.aiState == AIState.Dead || actor.aiState == AIState.Materializing)
            return false;

        float radius = actor.radius;
        if (override_radius != 0)
            radius = override_radius;

        return CollideWithCylinder(actor.pos, radius, actor.height, new Pid(ObjectType.OBJECT_Actor, actor_idx), true);
    }

    public static void _46ED8A_collide_against_sprite_objects(Pid pid) {
        for (int i = 0; i < pSpriteObjects.size(); ++i) {
            SpriteObject sprite = pSpriteObjects.get(i);
            if (sprite.uObjectDescID == 0)
                continue;

            ObjectData object = pObjectTable.pObjects.get(sprite.uObjectDescID);
            if (object.uFlags.has(ObjectDescFlag.OBJECT_DESC_NO_COLLISION))
                continue;

            // This code is very close to what we have in CollideWithCylinder, but factoring out common parts just
            // seemed not worth it.

            BBoxf bbox = BBoxf.forCylinder(sprite.vPosition, object.uRadius, object.uHeight + object.uRadius);
            if (!collision_state.bbox.intersects(bbox))
                continue;

            float dist_x = sprite.vPosition.x() - collision_state.position_lo.x();
            float dist_y = sprite.vPosition.y() - collision_state.position_lo.y();
            float sum_radius = object.uHeight + collision_state.radius_lo;

            Vec3f dir = collision_state.direction;
            float closest_dist = dist_x * dir.y() - dist_y * dir.x();
            if (Math.abs(closest_dist) > sum_radius)
                continue;

            float dist_dot_dir = dist_x * dir.x() + dist_y * dir.y();
            if (dist_dot_dir <= 0)
                continue;

            float closest_z = collision_state.position_lo.z() + dir.z() * dist_dot_dir;
            if (closest_z < bbox.z1() - collision_state.radius_lo || closest_z > bbox.z2() + collision_state.radius_lo)
                continue;

            if (dist_dot_dir < collision_state.adjusted_move_distance)
                SpriteObject.collideWithActor(i, pid);
        }
    }

    /**
     * @param jagged_top                    Makes collision happen even if the monster would end up above the party.
     *                                      However, for the collision to happen, corresponding bounding boxes still need
     *                                      to intersect.
     * @offset 0x0046EF01.
     */
    public static void CollideWithParty(boolean jagged_top) {
        // Why x2? on radius?? - vanilla behaviour
        CollideWithCylinder(pParty.pos, 2 * pParty.radius, pParty.height, Pid.character(0), jagged_top);
    }

    /**
     * Handles actor movement - performs collision detection, updates actor's position, handles sliding on slopes,
     * deceleration, etc.
     *
     * @param actor                         Actor to move.
     * @param isAboveGround                 Whether the actor is currently above ground (stands on air, basically).
     * @param isFlying                      Whether the actor is a flying creature that can fly (e.g. not paralyzed).
     */
    public static void ProcessActorCollisionsBLV(Actor actor, boolean isAboveGround, boolean isFlying) {
        collision_state.total_move_distance = 0;
        collision_state.radius_lo = actor.radius;
        collision_state.radius_hi = actor.radius;
        collision_state.check_hi = true;
        collision_state.uSectorID = actor.sectorId;
        // Dont bother with hi check if lo radius covers actor height anyway
        if (actor.radius > actor.height)
            collision_state.check_hi = false;

        for (int attempt = 0; attempt < 5; attempt++) {
            collision_state.position_lo = actor.pos.plus(new Vec3f(0, 0, actor.radius));
            collision_state.position_hi = actor.pos.plus(new Vec3f(0, 0, actor.height));
            collision_state.velocity = actor.velocity;

            if (collision_state.PrepareAndCheckIfStationary())
                break;

            int actorCollisions = 0;
            for (int i = 0; i < 100; ++i) {
                CollideIndoorWithGeometry(true);
                CollideIndoorWithDecorations();
                CollideWithParty(false);
                _46ED8A_collide_against_sprite_objects(new Pid(ObjectType.OBJECT_Actor, actor.id));
                for (int j = 0; j < ai_arrays_size; j++)
                    if (ai_near_actors_ids.get(j) != actor.id && CollideWithActor(ai_near_actors_ids.get(j), 40))
                        actorCollisions++;
                if (CollideIndoorWithPortals())
                    break;
            }
            boolean isInCrowd = actorCollisions > 1;

            if (collision_state.adjusted_move_distance > collision_state.move_distance)
                collision_state.adjusted_move_distance = collision_state.move_distance;
            Vec3f adjusted_pos = actor.pos.plus(
                    collision_state.direction.times(collision_state.adjusted_move_distance - closestdist));
            collision_state.collisionPos =
                    collision_state.collisionPos.minus(collision_state.direction.times(closestdist));

            IndoorLocation.IndoorFloorZ floor = GetIndoorFloorZ(adjusted_pos, collision_state.uSectorID);
            collision_state.uSectorID = floor.sectorId();
            int newFaceID = floor.faceId();
            float newFloorZ = floor.z();

            if (newFloorZ == -30000 || newFloorZ - actor.pos.z() > 128)
                break; // New pos is out of bounds, running more iterations won't help.

            if (pIndoor.faces.get(newFaceID).attributes.has(FACE_INDOOR_SKY)) {
                if (actor.aiState == AIState.Dead) {
                    actor.aiState = AIState.Removed;
                    break; // Actor removed, no point in running more iterations.
                }

                if (!isAboveGround && !isFlying) {
                    if (actor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY || isInCrowd)
                        Actor.AI_StandOrBored(actor.id, Pid.character(0), new Duration(), null);

                    break; // Trying to walk into indoor sky, bad idea!
                }
            }

            // Prevent actors from falling off ledges.
            if (actor.currentActionAnimation == ActorAnimation.ANIM_Walking && newFloorZ < actor.pos.z() - 100 &&
                    !isAboveGround && !isFlying) {
                int turn = grng.randomBool() ? 100 : -100;
                actor.yawAngle = (actor.yawAngle + turn) & 0xFFFF; // uint16_t in C++
                break; // We'll try again in the next frame.
            }

            collision_state.total_move_distance += collision_state.adjusted_move_distance;
            actor.pos = adjusted_pos;
            actor.sectorId = collision_state.uSectorID;

            // break if weve moved far enough now
            if (collision_state.adjusted_move_distance >= collision_state.move_distance)
                break; // And we're done with collisions.

            // React to collisions
            int id = collision_state.pid.id();
            ObjectType type = collision_state.pid.type();

            if (type == ObjectType.OBJECT_Actor)
                reactToActorCollision(actor, id, isInCrowd);

            if (type == ObjectType.OBJECT_Character)
                reactToPartyCollision(actor);

            if (type == ObjectType.OBJECT_Decoration)
                faceAwayFromDecoration(actor, id);

            if (type == ObjectType.OBJECT_Face) {
                BLVFace face = pIndoor.faces.get(id);
                boolean bFaceSlopeTooSteep = isSlopeTooSteep(face);

                // TODO(pskelton): Do actors need same exclusions as party?

                // TODO(pskelton): This 'catch all' is probably unsafe - would be better as above
                if (bFaceSlopeTooSteep && face.Invisible() &&
                        face.polygonType == PolygonType.POLYGON_InBetweenFloorAndWall)
                    bFaceSlopeTooSteep = false;

                // new sliding plane - drag collision down to correct level for slide direction
                Vec3f newDirection = slideDirection(adjusted_pos, bFaceSlopeTooSteep);

                // Push away from the surface and add a touch down for better slide
                if (bFaceSlopeTooSteep)
                    actor.velocity = actor.velocity.plus(
                            new Vec3f(face.facePlane.normal().x(), face.facePlane.normal().y(), -2).times(10));

                // set movement speed along sliding plane
                actor.velocity = newDirection.times(newDirection.dot(actor.velocity));

                if (pIndoor.faces.get(id).attributes.has(FACE_TriggerByMonster))
                    Processor.runEvent(new EvtContext(EVT_SOURCE_MAP, pIndoor.faces.get(id).eventId));

                if (pIndoor.faces.get(id).polygonType == PolygonType.POLYGON_Floor) {
                    float new_floor_z_tmp = pIndoor.vertices.get(face.vertexIds[0]).z();
                    // We dont collide with the rear of faces so hitting a floor poly with upwards direction means that
                    // weve collided with its edge and we should step up onto its level.
                    if (actor.velocity.z() > 0.0f && (new_floor_z_tmp - actor.pos.z()) < 128)
                        actor.pos = actor.pos.withZ(new_floor_z_tmp);

                    if (actor.velocity.lengthSqr() < 400)
                        actor.velocity = new Vec3f(0, 0, actor.velocity.z());
                }
            }

            actor.velocity = actor.velocity.times(0.89263916f); // was 58500 fp
        }
    }

    public static void ProcessActorCollisionsODM(Actor actor, boolean isFlying) {
        int actorRadius = !isFlying ? 40 : actor.radius;

        collision_state.total_move_distance = 0;
        collision_state.check_hi = true;
        collision_state.radius_hi = actorRadius;
        collision_state.radius_lo = actorRadius;

        for (int attempt = 0; attempt < 100; ++attempt) {
            collision_state.position_lo = actor.pos.plus(new Vec3f(0, 0, actorRadius));
            collision_state.position_hi = actor.pos.plus(new Vec3f(0, 0, actor.height));
            collision_state.position_hi = collision_state.position_hi.withZ(
                    Math.max(collision_state.position_hi.z(), collision_state.position_lo.z()));
            collision_state.velocity = actor.velocity;
            collision_state.uSectorID = 0;
            if (collision_state.PrepareAndCheckIfStationary())
                break;

            CollideOutdoorWithModels(true);
            CollideOutdoorWithDecorations(worldToGrid(actor.pos));
            CollideWithParty(false);
            _46ED8A_collide_against_sprite_objects(new Pid(ObjectType.OBJECT_Actor, actor.id));

            int actorCollisions = 0;
            for (int i = 0; i < ai_arrays_size; i++)
                if (ai_near_actors_ids.get(i) != actor.id && CollideWithActor(ai_near_actors_ids.get(i), 40))
                    actorCollisions++;
            boolean isInCrowd = actorCollisions > 1;

            Vec3f newPos = actor.pos.plus(collision_state.direction.times(collision_state.adjusted_move_distance));
            OutdoorLocation.ODMFloorLevel floor = ODM_GetFloorLevel(newPos);
            boolean isOnWater = floor.onWater();
            int floorFaceId = floor.faceId();
            float newFloorZ = floor.z();
            if (isOnWater) {
                if (actor.pos.z() < newFloorZ + 60) {
                    if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying ||
                            actor.aiState == AIState.Removed || actor.aiState == AIState.Disabled) {
                        SpriteObject.createSplashObject(new Vec3f(actor.pos.x(), actor.pos.y(),
                                floorFaceId != -1 ? newFloorZ + 30 : newFloorZ + 60));
                        actor.aiState = AIState.Removed;
                        break;
                    }
                }
            }

            actor.pos = newPos;
            if (FloatUtils.fuzzyEquals(collision_state.adjusted_move_distance, collision_state.move_distance))
                break; // No collision happened.

            collision_state.total_move_distance += collision_state.adjusted_move_distance;
            int id = collision_state.pid.id();
            ObjectType type = collision_state.pid.type();

            if (type == ObjectType.OBJECT_Actor)
                reactToActorCollision(actor, id, isInCrowd);

            if (type == ObjectType.OBJECT_Character)
                reactToPartyCollision(actor);

            if (type == ObjectType.OBJECT_Decoration)
                faceAwayFromDecoration(actor, id);

            if (type == ObjectType.OBJECT_Face) {
                BLVFace face = pOutdoor.face(collision_state.pid);

                if (!face.Ethereal()) {
                    if (face.polygonType == PolygonType.POLYGON_Floor) {
                        if (actor.velocity.z() < 0)
                            actor.velocity = actor.velocity.withZ(0);
                        actor.pos = actor.pos.withZ(newFloorZ);
                        if (actor.velocity.lengthSqr() < 400)
                            actor.velocity = new Vec3f(0, 0, actor.velocity.z());
                    } else {
                        float velocityDotNormal = face.facePlane.normal().dot(actor.velocity);
                        velocityDotNormal = Math.max(Math.abs(velocityDotNormal), collision_state.speed / 8);
                        actor.velocity = actor.velocity.plus(face.facePlane.normal().times(velocityDotNormal));

                        if (face.polygonType != PolygonType.POLYGON_InBetweenFloorAndWall) {
                            float overshoot =
                                    collision_state.radius_lo - face.facePlane.signedDistanceTo(actor.pos);
                            if (overshoot > 0)
                                actor.pos = actor.pos.plus(face.facePlane.normal().times(overshoot));
                            actor.yawAngle = TrigLUT.atan2((int) actor.velocity.x(), (int) actor.velocity.y());
                        }
                    }
                }
            }

            actor.velocity = actor.velocity.times(0.89263916f); // was 58500 fp
        }
    }

    private static boolean isTurnBasedAttackOrMovement() {
        if (!pParty.bTurnBasedModeOn)
            return false;
        TurnEngineStep step = IndoorLocation.turnEngineStep();
        return step == TurnEngineStep.TE_ATTACK || step == TurnEngineStep.TE_MOVEMENT;
    }

    private static void reactToActorCollision(Actor actor, int otherActorId, boolean isInCrowd) {
        if (isTurnBasedAttackOrMovement())
            return;

        boolean isFriendly = actor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY;
        boolean otherFriendly =
                pActors.get(otherActorId).monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY;
        if (isInCrowd) {
            Actor.AI_StandOrBored(actor.id, Pid.character(0), new Duration(), null);
        } else if (isFriendly && otherFriendly) {
            Actor.AI_FaceObject(actor.id, collision_state.pid, null);
        } else {
            Actor.AI_Flee(actor.id, collision_state.pid, new Duration(), null);
        }
    }

    private static void reactToPartyCollision(Actor actor) {
        if (actor.GetActorsRelation(null) != MonsterHostility.HOSTILITY_FRIENDLY) {
            actor.velocity = new Vec3f(0, 0, actor.velocity.z());
            breakPartyInvisibility();
        } else {
            Actor.AI_FaceObject(actor.id, collision_state.pid, null);
        }
    }

    private static void breakPartyInvisibility() {
        if (pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).Active())
            pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).Reset();
    }

    private static void faceAwayFromDecoration(Actor actor, int decorationId) {
        int speed = (int) actor.velocity.xy().length();
        Vec3f decorationPos = pLevelDecorations.get(decorationId).vPosition;
        int angle = TrigLUT.atan2((int) (actor.pos.x() - decorationPos.x()),
                (int) (actor.pos.y() - decorationPos.y()));
        actor.velocity = new Vec3f(TrigLUT.cos(angle) * speed, TrigLUT.sin(angle) * speed, actor.velocity.z());
    }

    private static boolean isSlopeTooSteep(BLVFace face) {
        return face.facePlane.normal().z() > 0.0f && face.facePlane.normal().z() < 0.70767211914f; // Was 46378 fixpoint
    }

    /**
     * @param destination                   Position of the feet after the collision.
     * @param tooSteep                      Whether the bumped face is too steep to be pushed uphill on.
     * @return                              Direction to slide along after bumping into a face.
     */
    private static Vec3f slideDirection(Vec3f destination, boolean tooSteep) {
        Vec3f slidePlaneOrigin =
                collision_state.collisionPos.minus(new Vec3f(0, 0, collision_state.heightOffset));
        Vec3f slidePlaneNormal = destination.plus(new Vec3f(0, 0, collision_state.radius_lo))
                .minus(slidePlaneOrigin)
                .normalized();
        float destPlaneDist = collision_state.new_position_lo.minus(slidePlaneOrigin).dot(slidePlaneNormal);
        Vec3f newDestination = collision_state.new_position_lo.minus(slidePlaneNormal.times(destPlaneDist));
        Vec3f newDirection = newDestination.minus(slidePlaneOrigin);

        // Cant push uphill on steep faces
        if (tooSteep && newDirection.z() > 0)
            newDirection = newDirection.withZ(0);

        return newDirection.normalized();
    }

    /**
     * @return                              Direction to slide along after bumping into the decoration recorded in
     *                                      {@code collision_state}, or a zero vector if the collision happened at the
     *                                      starting position.
     */
    private static Vec3f decorationSlideDirection() {
        assert collision_state.pid.type() == ObjectType.OBJECT_Decoration;

        if (collision_state.adjusted_move_distance <= 0.0f)
            return new Vec3f();

        // Create new sliding plane from collision
        Vec3f slidePlaneOrigin = collision_state.collisionPos;
        Vec3f dirC = pLevelDecorations.get(collision_state.pid.id()).vPosition.minus(slidePlaneOrigin);
        Vec3f slidePlaneNormal = new Vec3f(-dirC.x(), -dirC.y(), 0).normalized();

        // Form a sliding vector that is parallel to sliding movement
        // Take where you wouldve ended up without collisions and move that onto the slide plane by adding the normal
        // Start point to new destination is a vector along the slide plane
        float destPlaneDist = collision_state.new_position_lo.minus(slidePlaneOrigin).dot(slidePlaneNormal);
        Vec3f newDestination = collision_state.new_position_lo.minus(slidePlaneNormal.times(destPlaneDist));
        Vec3f newDirection = newDestination.minus(collision_state.collisionPos);
        return newDirection.withZ(0).normalized();
    }

    /**
     * Moves the party through an indoor level, updating its position and speed.
     *
     * @param sectorId                      Party's sector.
     * @param min_party_move_delta_sqr      Unused, as in the original.
     * @param faceId                        Id of the floor face under the party.
     * @param faceEvent                     Face event to run.
     * @return                              Updated face id and face event.
     */
    public static PartyCollisionResultBLV ProcessPartyCollisionsBLV(int sectorId, int min_party_move_delta_sqr,
            int faceId, int faceEvent) {
        collision_state.total_move_distance = 0;
        collision_state.radius_lo = pParty.radius;
        collision_state.radius_hi = pParty.radius;
        collision_state.check_hi = true;
        collision_state.uSectorID = sectorId;
        for (int i = 0; i < 5; i++) {
            collision_state.position_lo = pParty.pos.plus(new Vec3f(0, 0, collision_state.radius_lo));
            collision_state.position_hi = pParty.pos.plus(
                    new Vec3f(0, 0, pParty.height - collision_state.radius_lo)); // TODO(pskelton): check this
            collision_state.velocity = pParty.velocity;

            if (collision_state.PrepareAndCheckIfStationary(partyMovementDt()))
                break;

            for (int j = 0; j < 100; ++j) {
                CollideIndoorWithGeometry(true);
                CollideIndoorWithDecorations();
                // TODO(captainurist): why there is no call to _46ED8A_collide_against_sprite_objects?
                //                     See ProcessPartyCollisionsODM.
                // pskelton - probably because there are no/ very few sprite objects in BLV. The only ones i can think
                // of are the trees in the fairy hill.
                if (!engine.config.debug.NoPartyActorCollisions.value()) {
                    for (int k = 0; k < pActors.size(); ++k)
                        CollideWithActor(k, 0);
                }
                if (CollideIndoorWithPortals())
                    break; // No portal collisions => can break.
            }

            // Set new position but moved back slightly so we never touch the face
            if (collision_state.adjusted_move_distance > collision_state.move_distance)
                collision_state.adjusted_move_distance = collision_state.move_distance;
            Vec3f adjusted_pos = pParty.pos.plus(
                    collision_state.direction.times(collision_state.adjusted_move_distance - closestdist));
            // Adjust the collision position with the same offset
            collision_state.collisionPos =
                    collision_state.collisionPos.minus(collision_state.direction.times(closestdist));

            IndoorLocation.IndoorFloorZ floor = GetIndoorFloorZ(
                    adjusted_pos.plus(new Vec3f(0, 0, collision_state.radius_lo)), collision_state.uSectorID);
            collision_state.uSectorID = floor.sectorId();
            faceId = floor.faceId();
            float adjusted_floor_z = floor.z();
            if (adjusted_floor_z == -30000 || adjusted_floor_z - pParty.pos.z() > 128)
                break; // New pos is out of bounds, running more iterations won't help.

            collision_state.total_move_distance += collision_state.adjusted_move_distance;
            pParty.pos = adjusted_pos;
            pBLVRenderParams.uPartySectorID = collision_state.uSectorID;
            if (collision_state.adjusted_move_distance >= collision_state.move_distance)
                break; // And we're done with collisions.

            if (collision_state.pid.type() == ObjectType.OBJECT_Actor)
                breakPartyInvisibility(); // Break invisibility when running into a monster.

            if (collision_state.pid.type() == ObjectType.OBJECT_Decoration) {
                Vec3f newDirection = decorationSlideDirection();
                // Set party to move along this new sliding vector
                pParty.velocity = newDirection.times(newDirection.dot(pParty.velocity));
                // Skip reducing party speed
                continue;
            }

            if (collision_state.pid.type() == ObjectType.OBJECT_Face) {
                BLVFace pFace = pIndoor.faces.get(collision_state.pid.id());
                boolean bFaceSlopeTooSteep = isSlopeTooSteep(pFace);

                // TODO(pskelton): Better way to do this? Maybe add a climbable attribute
                if (isClimbableIndoorFace(engine._currentLoadedMapId, collision_state.pid.id()))
                    bFaceSlopeTooSteep = false;

                // TODO(pskelton): This 'catch all' is probably unsafe - would be better as above
                if (bFaceSlopeTooSteep && pFace.Invisible() &&
                        pFace.polygonType == PolygonType.POLYGON_InBetweenFloorAndWall)
                    bFaceSlopeTooSteep = false;

                // new sliding plane - drag collision down to correct level for slide direction
                Vec3f newDirection = slideDirection(adjusted_pos, bFaceSlopeTooSteep);

                // Push away from the surface and add a touch down for better slide
                if (bFaceSlopeTooSteep)
                    pParty.velocity = pParty.velocity.plus(
                            new Vec3f(pFace.facePlane.normal().x(), pFace.facePlane.normal().y(), -2).times(10));

                // set movement speed along sliding plane
                pParty.velocity = newDirection.times(newDirection.dot(pParty.velocity));

                if (pParty.floor_face_id != collision_state.pid.id() && pFace.Pressure_Plate())
                    faceEvent = pFace.eventId;

                if (pFace.polygonType == PolygonType.POLYGON_Floor) {
                    float new_party_z_tmp = pIndoor.vertices.get(pFace.vertexIds[0]).z();
                    // We dont collide with the rear of faces so hitting a floor poly with upwards direction means that
                    // weve collided with its edge and we should step up onto its level.
                    if (pParty.velocity.z() > 0.0f && (new_party_z_tmp - pParty.pos.z()) < 128)
                        pParty.pos = pParty.pos.withZ(new_party_z_tmp);
                    if (pParty.uFallStartZ - new_party_z_tmp < 512)
                        pParty.uFallStartZ = (int) new_party_z_tmp;
                }
                continue;
            }

            // ~0.9x reduce party speed and try again
            pParty.velocity = pParty.velocity.times(0.89263916f); // was 58500 fp
        }

        return new PartyCollisionResultBLV(faceId, faceEvent);
    }

    private static boolean isClimbableIndoorFace(MapId mapId, int faceId) {
        return switch (mapId) {
            case MAP_TIDEWATER_CAVERNS -> faceId == 650; // Special case for steep staircase in tidewater.
            case MAP_CASTLE_GLOAMING -> faceId == 551 || faceId == 1990 || faceId == 2217 || // Exiting teleport boats.
                    faceId == 2439 || faceId == 2438 || faceId == 2437 || faceId == 2436;
            case MAP_CASTLE_HARMONDALE -> faceId == 398; // Secret tunnel under prison bed.
            case MAP_HALL_OF_THE_PIT -> faceId == 787 || faceId == 832 || faceId == 790;
            default -> false;
        };
    }

    // Zero means use the actual dt.
    private static Duration partyMovementDt() {
        if (pParty.bTurnBasedModeOn && IndoorLocation.turnEngineStep() == TurnEngineStep.TE_MOVEMENT)
            return Duration.fromTicks(26);
        return new Duration();
    }

    /**
     * Moves the party through an outdoor level. All the values are both read and updated, see
     * {@link PartyCollisionResultODM} for what they mean.
     *
     * @return                              Updated values.
     */
    public static PartyCollisionResultODM ProcessPartyCollisionsODM(Vec3f partyNewPos, Vec3f partyInputSpeed,
            int floorFaceId, boolean partyNotOnModel, boolean partyHasHitModel, int triggerID) {
        // --(Collisions)-------------------------------------------------------------------
        collision_state.total_move_distance = 0;
        collision_state.radius_lo = pParty.radius;
        collision_state.radius_hi = pParty.radius;
        collision_state.check_hi = true;

        // make 5 attempts to satisfy collisions
        for (int i = 0; i < 5; i++) {
            collision_state.position_lo = partyNewPos.plus(new Vec3f(0, 0, collision_state.radius_lo));
            collision_state.position_hi = partyNewPos.plus(
                    new Vec3f(0, 0, pParty.height - collision_state.radius_lo)); // TODO(pskelton): check this
            collision_state.velocity = partyInputSpeed;
            collision_state.uSectorID = 0;

            if (collision_state.PrepareAndCheckIfStationary(partyMovementDt()))
                break;

            CollideOutdoorWithModels(true);
            CollideOutdoorWithDecorations(worldToGrid(pParty.pos));
            _46ED8A_collide_against_sprite_objects(Pid.character(0));
            if (!engine.config.debug.NoPartyActorCollisions.value()) {
                for (int actor_id = 0; actor_id < pActors.size(); ++actor_id)
                    CollideWithActor(actor_id, 0);
            }

            Vec3f newPosLow;
            if (collision_state.adjusted_move_distance >= collision_state.move_distance) {
                // Moved far enough so reset foot position for exit
                newPosLow = collision_state.new_position_lo.withZ(
                        collision_state.new_position_lo.z() - collision_state.radius_lo);
            } else {
                // Set new position but moved back slightly so we never touch the face
                newPosLow = partyNewPos.plus(
                        collision_state.direction.times(collision_state.adjusted_move_distance - closestdist));
                // Adjust the collision position with the same offset
                collision_state.collisionPos =
                        collision_state.collisionPos.minus(collision_state.direction.times(closestdist));
            }

            OutdoorLocation.ODMFloorLevel allnew = ODM_GetFloorLevel(newPosLow);
            float allnewfloor = allnew.z();
            floorFaceId = allnew.faceId();
            OutdoorLocation.ODMFloorLevel xAdvance =
                    ODM_GetFloorLevel(new Vec3f(newPosLow.x(), partyNewPos.y(), newPosLow.z()));
            float x_advance_floor = xAdvance.z();
            int party_y_face_id = xAdvance.faceId();
            OutdoorLocation.ODMFloorLevel yAdvance =
                    ODM_GetFloorLevel(new Vec3f(partyNewPos.x(), newPosLow.y(), newPosLow.z()));
            float y_advance_floor = yAdvance.z();
            int party_x_face_id = yAdvance.faceId();
            boolean terr_slope_advance_x = pOutdoor.pTerrain.isSlopeTooHighByPos(
                    new Vec3f(newPosLow.x(), partyNewPos.y(), 0.0f));
            boolean terr_slope_advance_y = pOutdoor.pTerrain.isSlopeTooHighByPos(
                    new Vec3f(partyNewPos.x(), newPosLow.y(), 0.0f));

            partyNotOnModel = party_y_face_id == -1 && party_x_face_id == -1 && floorFaceId == -1;

            boolean move_in_y = true;
            boolean move_in_x = true;
            if (engine.IsUnderwater() || !partyNotOnModel) {
                partyNewPos = new Vec3f(newPosLow.x(), newPosLow.y(), partyNewPos.z());
            } else {
                if (terr_slope_advance_x && x_advance_floor > partyNewPos.z())
                    move_in_x = false;
                if (terr_slope_advance_y && y_advance_floor > partyNewPos.z())
                    move_in_y = false;

                if (move_in_x) {
                    partyNewPos = partyNewPos.withX(newPosLow.x());
                    if (move_in_y)
                        partyNewPos = partyNewPos.withY(newPosLow.y());
                } else if (move_in_y) {
                    partyNewPos = partyNewPos.withY(newPosLow.y());
                } else if (pOutdoor.pTerrain.isSlopeTooHighByPos(newPosLow) && allnewfloor <= partyNewPos.z()) {
                    // move down the hill is allowed
                    partyNewPos = new Vec3f(newPosLow.x(), newPosLow.y(), partyNewPos.z());
                }
            }

            if (collision_state.adjusted_move_distance >= collision_state.move_distance) {
                if (!partyNotOnModel) {
                    partyNewPos = new Vec3f(collision_state.new_position_lo.x(), collision_state.new_position_lo.y(),
                            partyNewPos.z());
                }
                partyNewPos = partyNewPos.withZ(collision_state.new_position_lo.z() - collision_state.radius_lo);
                break;
            }

            collision_state.total_move_distance += collision_state.adjusted_move_distance;
            partyNewPos = newPosLow;

            if (collision_state.pid.type() == ObjectType.OBJECT_Actor && pParty.Invisible())
                pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).Reset();

            if (collision_state.pid.type() == ObjectType.OBJECT_Decoration) {
                Vec3f newDirection = decorationSlideDirection();
                // Set party to move along this new sliding vector
                partyInputSpeed = newDirection.times(newDirection.dot(partyInputSpeed));
                // Skip reducing party speed
                continue;
            }

            if (collision_state.pid.type() == ObjectType.OBJECT_Face) {
                BLVFace pBLVFace = pOutdoor.face(collision_state.pid);
                boolean bFaceSlopeTooSteep = isSlopeTooSteep(pBLVFace);

                // make small slopes walkable
                if (bFaceSlopeTooSteep && pBLVFace.boundingBox.z2() - pBLVFace.boundingBox.z1() < 128)
                    bFaceSlopeTooSteep = false;

                if (pBLVFace.facePlane.normal().z() > 0 && !bFaceSlopeTooSteep)
                    partyHasHitModel = true;

                if (engine.IsUnderwater())
                    bFaceSlopeTooSteep = false;

                if (pParty.floor_face_id != collision_state.pid.id() && pBLVFace.Pressure_Plate()) {
                    pParty.floor_face_id = collision_state.pid.id();
                    triggerID = pBLVFace.eventId; // this one triggers tour events / traps
                }

                // new sliding plane - drag collision down to correct level for slide direction
                Vec3f newDirection = slideDirection(newPosLow, bFaceSlopeTooSteep);

                // Push away from the surface and add a touch down for better slide
                if (bFaceSlopeTooSteep)
                    partyInputSpeed = partyInputSpeed.plus(
                            new Vec3f(pBLVFace.facePlane.normal().x(), pBLVFace.facePlane.normal().y(), -2).times(10));

                // set movement speed along sliding plane
                partyInputSpeed = newDirection.times(newDirection.dot(partyInputSpeed));

                if (pBLVFace.polygonType == PolygonType.POLYGON_Floor ||
                        pBLVFace.polygonType == PolygonType.POLYGON_InBetweenFloorAndWall) {
                    pParty.bFlying = 0;
                    pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_LANDING)
                            .without(PartyFlag.PARTY_FLAG_JUMPING);
                }

                if (pBLVFace.polygonType == PolygonType.POLYGON_Floor) {
                    // We dont collide with the rear of faces so hitting a floor poly with upwards direction means that
                    // weve collided with its edge and we should step up onto its level.
                    float newZ = pOutdoor.vertices.get(pBLVFace.vertexIds[0]).z();
                    if (pParty.velocity.z() > 0.0f && (newZ - pParty.pos.z()) < 128)
                        pParty.pos = pParty.pos.withZ(newZ);
                }

                continue;
            }

            // ~0.9x reduce party speed and try again
            partyInputSpeed = partyInputSpeed.times(0.89263916f); // was 58500 fp
        }

        return new PartyCollisionResultODM(partyNewPos, partyInputSpeed, floorFaceId, partyNotOnModel,
                partyHasHitModel, triggerID);
    }

    public static ShorterSolution hasShorterSolution(float a, float b, float c, float curSoln) {
        return hasShorterSolution(a, b, c, curSoln, false);
    }

    /**
     * Solves the quadratic {@code ax^2 + bx + c = 0}, looking for a non-negative solution smaller than the current one.
     *
     * @param a                             A component of quadratic.
     * @param b                             B component of quadratic.
     * @param c                             C component of quadratic.
     * @param curSoln                       Current smallest solution to test against.
     * @param inside                        If you want collision with any point inside radius, for cylinder decorations
     *                                      and the party.
     * @return                              Whether such a solution was found, and the solution.
     */
    public static ShorterSolution hasShorterSolution(float a, float b, float c, float curSoln, boolean inside) {
        float d = b * b - 4.0f * a * c;
        if (d < 0.0f)
            return ShorterSolution.NONE; // no real solutions - No intersection points.

        d = (float) Math.sqrt(d);
        float alpha1 = (-b - d) / (2 * a);
        float alpha2 = (-b + d) / (2 * a);

        // Deal with smaller solution first
        if (alpha1 > alpha2) {
            float tmp = alpha1;
            alpha1 = alpha2;
            alpha2 = tmp;
        }
        // May be negative if the collision point was behind us - so ignore
        if (alpha1 > 0.0f && alpha1 < curSoln)
            return new ShorterSolution(true, alpha1); // this new collision is shorter than old

        if (inside) {
            // We are inside and colliding - for cylinder
            if (alpha1 < 0.0f && alpha2 >= 0.0f) {
                // Dont move any further into the collision, but we are colliding so return true
                return new ShorterSolution(true, 0.0f);
            }
        }

        if (alpha2 > 0.0f && alpha2 < curSoln)
            return new ShorterSolution(true, alpha2); // this new collision is shorter than old

        // No valid or better solutions
        return ShorterSolution.NONE;
    }
}
