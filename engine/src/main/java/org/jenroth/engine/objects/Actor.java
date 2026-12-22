package org.jenroth.engine.objects;

import static org.jenroth.engine.AttackList.attackList;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.NameAndTitle;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.MapEnums.MODEL_INDOOR;
import static org.jenroth.engine.Mm7_data.*;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.data.HouseEnumFunctions.allTownhallHouses;
import static org.jenroth.engine.data.SoundPlaybackMode.*;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.IndoorLocation.*;
import static org.jenroth.engine.graphics.LocationFunctions.*;
import static org.jenroth.engine.graphics.Overlays.pActiveOverlayList;
import static org.jenroth.engine.graphics.SpriteFrameTable.pSpriteFrameTable;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.ActorAttribute.*;
import static org.jenroth.engine.objects.ActorBuff.*;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterEnumFunctions.*;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.NPC.getNPCData;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.spells.CastSpellInfoHelpers.*;
import static org.jenroth.engine.spells.Spells.*;
import static org.jenroth.engine.tables.HostilityTable.pHostilityTable;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.gui.ui.UIGame.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.AttackList;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapEnums;
import org.jenroth.engine.MapId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.MapData;
import org.jenroth.engine.data.MapEncounter;
import org.jenroth.engine.data.MonsterData;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVSector;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.engine.spells.CastSpellInfoHelpers;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.math.TrigTableLookup;

import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

public class Actor {
    private static final int[] _4DF380_hostilityRanges = {0, 1024, 2560, 5120, 10240}; // By MonsterHostility.

    /** Indexed by mapstats.txt encounter difficulty. */
    private static final int[][] monsterTierChances = {
        {90,  8,  2},
        {70, 20, 10},
        {50, 30, 20},
        {30, 40, 30},
        // TODO(captainurist): Vanilla MM7 clamps difficulty to 4, so its difficulty 5 encounters roll the row above.
        {10, 50, 40},
    };

    public static ArrayList<Actor> pActors = new ArrayList<>();
    // TODO(captainurist): wrap pActors and this variable into an ActorList class.
    public static int nextActorReuseScanStart = 0; // Sweeping scan position for slot reuse in AllocateActor.

    public int id = -1; // Actor index in pActors array.
    public short npcId = 0;
    public Flags<ActorAttribute> attributes = Flags.none();
    public short hp = 0;
    public MonsterInfo monsterInfo = new MonsterInfo(); // Note that name & internalName are not filled & are unused.
    public MonsterId monsterId = MonsterId.MONSTER_INVALID;
    public int radius = 32;
    public int height = 128;
    public int moveSpeed = 200;
    public Vec3f pos = new Vec3f();
    public Vec3f velocity = new Vec3f();
    public int yawAngle = 0;
    public int pitchAngle = 0;
    public int sectorId = 0;
    public Duration currentActionLength = new Duration();
    public Vec3f initialPosition = new Vec3f();
    public Vec3f guardingPosition = new Vec3f();
    public int tetherDistance = 256;
    public AIState aiState = AIState.Standing;
    public ActorAnimation currentActionAnimation = ActorAnimation.ANIM_Standing;
    public ItemId carriedItemId = ItemId.ITEM_NULL; // carried items are special items the
                                                    // ncp carries (ie lute from bard)
    public Duration currentActionTime = new Duration();
    public IndexedArray<ActorAnimation, Integer> spriteIds =
            IndexedArray.filled(Segment.of(ActorAnimation.ANIM_First, ActorAnimation.ANIM_Last), () -> 0);
    public IndexedArray<ActorSound, SoundId> soundSampleIds = IndexedArray.filled(
            Segment.of(ActorSound.ACTOR_SOUND_FIRST, ActorSound.ACTOR_SOUND_LAST), () -> SoundId.SOUND_Invalid);
    public IndexedArray<ActorBuff, SpellBuff> buffs =
            IndexedArray.filled(Segment.of(ACTOR_BUFF_FIRST, ACTOR_BUFF_LAST), SpellBuff::new);
    public Item[] items = {new Item(), new Item(), new Item(), new Item()};
    public int group = 0;
    public MonsterType hostilityGroup = MonsterType.MONSTER_TYPE_INVALID; // Determines which row/column of the
                                                                          // hostility table to use for this monster.
                                                                          // MONSTER_TYPE_INVALID = party's faction.
    public ActorJob[] scheduledJobs = {
            new ActorJob(), new ActorJob(), new ActorJob(), new ActorJob(),
            new ActorJob(), new ActorJob(), new ActorJob(), new ActorJob()};
    public Pid summonerId = new Pid();
    public Pid lastCharacterIdToHit = new Pid();
    public int uniqueNameIndex = 0; // Index into pMonsterStats->pUniqueNames for a unique monster name. Regular name is
                                    // used if this field is 0.
    public boolean donebloodsplat = false;
    public Duration massDistortionTime = new Duration(); // Value of animTimer when mass distortion was cast. This was
                                                         // stored in the buffs table in vanilla, which made little
                                                         // sense. Buff table stores game time, putting a value of an
                                                         // anim timer in there is very questionable.

    /**
     * Result of the {@code searchDeadActors} functions.
     *
     * @param deadActors                    Number of matching actors that are dead.
     * @param totalActors                   Number of matching actors.
     */
    public record DeadActors(int deadActors, int totalActors) {}

    public Actor() {}

    public Actor(int id) {
        this.id = id;
    }

    public Actor copy() {
        Actor result = new Actor();
        result.assign(this);
        return result;
    }

    /** Copies all fields of {@code other} into this actor. */
    public void assign(Actor other) {
        id = other.id;
        npcId = other.npcId;
        attributes = other.attributes;
        hp = other.hp;
        monsterInfo = other.monsterInfo.copy();
        monsterId = other.monsterId;
        radius = other.radius;
        height = other.height;
        moveSpeed = other.moveSpeed;
        pos = other.pos;
        velocity = other.velocity;
        yawAngle = other.yawAngle;
        pitchAngle = other.pitchAngle;
        sectorId = other.sectorId;
        currentActionLength = other.currentActionLength;
        initialPosition = other.initialPosition;
        guardingPosition = other.guardingPosition;
        tetherDistance = other.tetherDistance;
        aiState = other.aiState;
        currentActionAnimation = other.currentActionAnimation;
        carriedItemId = other.carriedItemId;
        currentActionTime = other.currentActionTime;
        for (ActorAnimation i : spriteIds.indices())
            spriteIds.set(i, other.spriteIds.get(i));
        for (ActorSound i : soundSampleIds.indices())
            soundSampleIds.set(i, other.soundSampleIds.get(i));
        for (ActorBuff i : buffs.indices())
            buffs.set(i, other.buffs.get(i).copy());
        for (int i = 0; i < items.length; i++)
            items[i] = other.items[i].copy();
        group = other.group;
        hostilityGroup = other.hostilityGroup;
        for (int i = 0; i < scheduledJobs.length; i++)
            scheduledJobs[i] = other.scheduledJobs[i].copy();
        summonerId = other.summonerId;
        lastCharacterIdToHit = other.lastCharacterIdToHit;
        uniqueNameIndex = other.uniqueNameIndex;
        donebloodsplat = other.donebloodsplat;
        massDistortionTime = other.massDistortionTime;
    }

    public String GetDisplayName() {
        if (uniqueNameIndex != 0)
            return MonsterStats.pMonsterStats.uniqueNames[uniqueNameIndex];
        if (npcId != 0)
            return NameAndTitle(getNPCData(npcId));
        return pMonsterStats.infos.get(monsterInfo.id).name;
    }

    //----- (0044FD29) --------------------------------------------------------
    public void SummonMinion(int summonerId) {
        int actorSector = 0;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            actorSector = pIndoor.GetSector(this.pos);

        MonsterType group = this.hostilityGroup;
        int distance = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR ? 128 : 64;
        int angle = grng.random(2048);
        int x = (int) (TrigLUT.cos(angle) * distance + this.pos.x());
        int y = (int) (TrigLUT.sin(angle) * distance + this.pos.y());

        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            int sector = pIndoor.GetSector(x, y, this.pos.z());
            if (sector != actorSector)
                return;
            int z = (int) BLV_GetFloorLevel(new Vec3f(x, y, distance), sector).z();
            if (z == -30000)
                return;
            if (Math.abs(z - distance) > 1024)
                return;
        }

        int extraSummonLevel = this.monsterInfo.specialAbilityDamageDiceRolls & 0xFF;
        // TODO(captainurist): drop the cast here, store the data properly.
        MonsterId summonMonsterId = MonsterId.of(this.monsterInfo.field_3C_some_special_attack);

        MonsterTier summonTier = MonsterTier.MONSTER_TIER_A;
        if (extraSummonLevel != 0) {
            if (extraSummonLevel >= 1 && extraSummonLevel <= 3)
                summonTier = MonsterTier.of(extraSummonLevel);
        } else {
            int roll = grng.random(100);
            if (roll >= 90) {
                summonTier = MonsterTier.MONSTER_TIER_C;
            } else if (roll >= 60) {
                summonTier = MonsterTier.MONSTER_TIER_B;
            }
        }
        summonMonsterId = monsterIdForMonsterTypeAndTier(monsterTypeForMonsterId(summonMonsterId), summonTier);
        if (summonMonsterId == MonsterId.MONSTER_INVALID)
            return;

        Actor actor = AllocateActor();
        if (actor == null)
            return;

        MonsterInfo info = pMonsterStats.infos.get(summonMonsterId);
        actor.hp = (short) info.hp;
        actor.monsterInfo = info.copy();
        actor.monsterId = summonMonsterId;
        actor.radius = pMonsterTable.monsters.get(summonMonsterId).monsterRadius;
        actor.height = pMonsterTable.monsters.get(summonMonsterId).monsterHeight;
        actor.monsterInfo.goldDiceRolls = 0;
        actor.monsterInfo.treasureType = RandomItemType.RANDOM_ITEM_ANY;
        actor.monsterInfo.exp = 0;
        actor.moveSpeed = pMonsterTable.monsters.get(summonMonsterId).movementSpeed;

        actor.initialPosition = new Vec3f(x, y, this.pos.z());
        actor.pos = new Vec3f(x, y, this.pos.z());

        actor.tetherDistance = 256;
        actor.sectorId = actorSector;
        actor.PrepareSprites(0);
        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        actor.hostilityGroup = group;
        actor.currentActionTime = new Duration();
        actor.group = this.group;
        actor.aiState = AIState.Materializing;
        actor.currentActionLength = Duration.fromTicks(256);
        actor.UpdateAnimation();

        ++this.monsterInfo.specialAbilityDamageDiceBonus;
        if (ActorEnemy())
            actor.attributes = actor.attributes.with(ACTOR_AGGRESSOR);
        actor.summonerId = new Pid(ObjectType.OBJECT_Actor, summonerId);
    }

    //----- (00459671) --------------------------------------------------------
    public void Reset() {
        int id = this.id;
        assign(new Actor());
        this.id = id;
    }

    //----- (00459667) --------------------------------------------------------
    public void Remove() {
        this.aiState = AIState.Removed;
    }

    //----- (0045959A) --------------------------------------------------------
    public void PrepareSprites(int load_sounds_if_bit1_set) {
        MonsterData data = pMonsterTable.monsters.get(monsterInfo.id);
        MonsterInfo info = pMonsterStats.infos.get(monsterInfo.id);
        for (ActorAnimation i : spriteIds.indices())
            spriteIds.set(i, pSpriteFrameTable.FastFindSprite(data.spriteNames.get(i)));
        height = data.monsterHeight;
        radius = data.monsterRadius;
        moveSpeed = (int) info.baseSpeed;
        if ((load_sounds_if_bit1_set & 1) == 0)
            for (ActorSound i : soundSampleIds.indices())
                soundSampleIds.set(i, data.soundSampleIds.get(i));
    }

    //----- (0045976D) --------------------------------------------------------
    public void UpdateAnimation() {
        ResetAnimation();
        switch (aiState) {
            case Tethered -> currentActionAnimation = ActorAnimation.ANIM_Walking;
            case AttackingMelee -> {
                currentActionAnimation = ActorAnimation.ANIM_AtkMelee;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case AttackingRanged1, AttackingRanged2, AttackingRanged3, AttackingRanged4 -> {
                currentActionAnimation = ActorAnimation.ANIM_AtkRanged;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case Dying, Rising -> {
                currentActionAnimation = ActorAnimation.ANIM_Dying;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case Pursuing, Fleeing -> {
                currentActionAnimation = ActorAnimation.ANIM_Walking;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case InPain -> {
                currentActionAnimation = ActorAnimation.ANIM_GotHit;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case Fidgeting -> {
                currentActionAnimation = ActorAnimation.ANIM_Bored;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case Standing, Interacting, Materializing -> {
                currentActionAnimation = ActorAnimation.ANIM_Standing;
                attributes = attributes.with(ACTOR_ANIMATION);
            }
            case Dead -> {
                int deadSpriteId = spriteIds.get(ActorAnimation.ANIM_Dead);
                SpriteFrameTable.pSpriteFrameTable.InitializeSprite(deadSpriteId);
                if (SpriteFrameTable.pSpriteFrameTable.pSpriteSFrames.get(deadSpriteId).sprites[0] == null) {
                    aiState = AIState.Removed;
                } else {
                    currentActionAnimation = ActorAnimation.ANIM_Dead;
                }
            }
            case Removed, Disabled -> {}
            default -> {
                assert false;
            }
        }
    }

    /**
     * Ends the buffs that ran out by {@code now}. A shrunk actor gets its height back, a charmed one goes back to the
     * hostility from its monster stats, and a summoned one is removed.
     *
     * @param now                           Current game time.
     */
    public void updateBuffs(Time now) {
        if (buffs.get(ACTOR_BUFF_SHRINK).isExpired(now))
            height = pMonsterTable.monsters.get(monsterInfo.id).monsterHeight;

        if (buffs.get(ACTOR_BUFF_CHARM).isExpired(now))
            monsterInfo.hostilityType = pMonsterStats.infos.get(monsterInfo.id).hostilityType;

        if (buffs.get(ACTOR_BUFF_SUMMONED).isExpired(now))
            aiState = AIState.Removed;

        for (SpellBuff buff : buffs)
            if (buff.isExpired(now))
                buff.Reset();
    }

    /**
     * Determines hostility between this actor and another actor (or the party if null).
     *
     * <p>Hostility is resolved via the hostility table indexed by monster type, with several overrides:
     * <ul>
     * <li>Same non-zero {@code group} = always friendly.
     * <li>Berserk buff = hostile to everyone.
     * <li>Enslaved buff = temporarily acts as party faction.
     * <li>Charm buff = friendly to the party only, doesn't fight other monsters on party's behalf.
     * <li>{@code hostilityGroup == MONSTER_TYPE_INVALID} = permanently in party's faction (set by resurrect/summon).
     * </ul>
     *
     * @param otherActPtr                   Other actor, or null to check hostility against the party.
     * @return                              Hostility level (aggro range) between the two.
     */
    //----- (0040104C) --------------------------------------------------------
    public MonsterHostility GetActorsRelation(Actor otherActPtr) {
        MonsterType thisGroup;
        MonsterType otherGroup;

        // Same non-zero group = always friendly (e.g. monsters spawned together).
        if (otherActPtr != null && otherActPtr.group != 0 && this.group != 0 && otherActPtr.group == this.group)
            return MonsterHostility.HOSTILITY_FRIENDLY;

        // Resolve this actor's faction for hostility table lookup.
        if (this.buffs.get(ACTOR_BUFF_BERSERK).Active())
            return MonsterHostility.HOSTILITY_LONG;
        if (this.buffs.get(ACTOR_BUFF_ENSLAVED).Active()) {
            thisGroup = MonsterType.MONSTER_TYPE_INVALID;
        } else {
            thisGroup = this.hostilityGroup;
        }

        // Resolve other actor's faction, or party (MONSTER_TYPE_INVALID) if null.
        if (otherActPtr != null) {
            if (otherActPtr.buffs.get(ACTOR_BUFF_BERSERK).Active())
                return MonsterHostility.HOSTILITY_LONG;
            if (otherActPtr.buffs.get(ACTOR_BUFF_ENSLAVED).Active()) {
                otherGroup = MonsterType.MONSTER_TYPE_INVALID;
            } else {
                otherGroup = otherActPtr.hostilityGroup;
            }
        } else {
            otherGroup = MonsterType.MONSTER_TYPE_INVALID;
        }

        // Charm: makes charmed monster friendly to the party only, doesn't make it fight other monsters.
        if (this.buffs.get(ACTOR_BUFF_CHARM).Active() && otherGroup == MonsterType.MONSTER_TYPE_INVALID
                || otherActPtr != null && otherActPtr.buffs.get(ACTOR_BUFF_CHARM).Active()
                        && thisGroup == MonsterType.MONSTER_TYPE_INVALID)
            return MonsterHostility.HOSTILITY_FRIENDLY;
        if (!this.buffs.get(ACTOR_BUFF_ENSLAVED).Active() && this.ActorEnemy()
                && otherGroup == MonsterType.MONSTER_TYPE_INVALID)
            return MonsterHostility.HOSTILITY_LONG;
        if (thisGroup == MonsterType.MONSTER_TYPE_INVALID) {
            if ((otherActPtr == null || this.buffs.get(ACTOR_BUFF_ENSLAVED).Active() && otherActPtr.ActorFriend())
                    && pHostilityTable.relations.get(otherGroup).get(MonsterType.MONSTER_TYPE_INVALID)
                            == MonsterHostility.HOSTILITY_FRIENDLY) {
                return pHostilityTable.relations.get(MonsterType.MONSTER_TYPE_INVALID).get(otherGroup);
            } else {
                return MonsterHostility.HOSTILITY_LONG;
            }
        } else {
            return pHostilityTable.relations.get(thisGroup).get(otherGroup);
        }
    }

    //----- (004086E9) --------------------------------------------------------
    public void SetRandomGoldIfTheresNoItem() {
        if (this.items[3].itemId == ItemId.ITEM_NULL) {
            if (this.monsterInfo.goldDiceRolls != 0) {
                int gold = grng.randomDice(this.monsterInfo.goldDiceRolls, this.monsterInfo.goldDiceSides);
                if (gold != 0) {
                    this.items[3].itemId = ItemId.ITEM_GOLD_SMALL;
                    this.items[3].goldAmount = gold;
                }
            }
        }
        if (grng.random(100) < this.monsterInfo.treasureDropChance
                && this.monsterInfo.treasureLevel != ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID)
            pItemTable.generateItem(this.monsterInfo.treasureLevel, this.monsterInfo.treasureType, this.items[2]);
        this.attributes = this.attributes.with(ACTOR_HAS_ITEM);
    }

    //----- (0040894B) --------------------------------------------------------
    public boolean CanAct() {
        boolean stoned = this.buffs.get(ACTOR_BUFF_STONED).Active();
        boolean paralyzed = this.buffs.get(ACTOR_BUFF_PARALYZED).Active();
        return !(stoned || paralyzed || this.aiState == AIState.Dying
                || this.aiState == AIState.Dead || this.aiState == AIState.Removed
                || this.aiState == AIState.Materializing || this.aiState == AIState.Disabled);
    }

    public boolean CanBeDamaged() {
        // Stoned monsters are invulnerable statues, and materializing ones aren't solid yet.
        boolean stoned = this.buffs.get(ACTOR_BUFF_STONED).Active();
        return !(stoned || this.aiState == AIState.Dying || this.aiState == AIState.Dead
                || this.aiState == AIState.Removed || this.aiState == AIState.Materializing
                || this.aiState == AIState.Disabled);
    }

    //----- (004089C7) --------------------------------------------------------
    public boolean IsNotAlive() {
        boolean stoned = this.buffs.get(ACTOR_BUFF_STONED).Active();
        return (stoned || (aiState == AIState.Dying) || (aiState == AIState.Dead)
                || (aiState == AIState.Removed) || (aiState == AIState.Materializing)
                || (aiState == AIState.Disabled));
    }

    //----- (00438B9B) --------------------------------------------------------
    public boolean IsPeasant() {
        return MonsterEnumFunctions.isPeasant(this.hostilityGroup);
    }

    public void ResetAnimation() {
        attributes = attributes.without(ACTOR_ANIMATION);
    }

    public void ResetQueue() {
        attributes = attributes.without(ACTOR_STAND_IN_QUEUE);
    }

    public void ResetActive() {
        attributes = attributes.without(ACTOR_ACTIVE);
    }

    public void ResetFullAiState() {
        attributes = attributes.without(ACTOR_FULL_AI_STATE);
    }

    public void ResetHasItem() {
        attributes = attributes.without(ACTOR_HAS_ITEM);
    }

    public void ResetHostile() {
        attributes = attributes.without(ACTOR_HOSTILE);
    }

    public void ResetAggressor() {
        attributes = attributes.without(ACTOR_AGGRESSOR);
    }

    public boolean ActorEnemy() {
        return attributes.has(ACTOR_AGGRESSOR);
    }

    public boolean ActorFriend() {
        return !attributes.has(ACTOR_AGGRESSOR);
    }

    public boolean ActorHasItem() {
        return attributes.has(ACTOR_HAS_ITEM);
    }

    public boolean ActorNearby() {
        return attributes.has(ACTOR_NEARBY);
    }

    //----- (00401221) --------------------------------------------------------
    public static Pid _SelectTarget(int uActorID, boolean can_target_party) {
        // TODO(pskelton): change to PID_INVALID and sort logic in calling funcs
        Pid result = new Pid();
        int closestId = 0;
        Actor thisActor = pActors.get(uActorID);
        long lowestRadius = Long.MAX_VALUE;

        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying
                    || actor.aiState == AIState.Removed || actor.aiState == AIState.Materializing
                    || actor.aiState == AIState.Disabled || uActorID == i)
                continue;

            MonsterHostility relation;
            if (!thisActor.lastCharacterIdToHit.isValid()
                    || !new Pid(ObjectType.OBJECT_Actor, 0).equals(thisActor.lastCharacterIdToHit)) {
                relation = thisActor.GetActorsRelation(actor);
                if (relation == MonsterHostility.HOSTILITY_FRIENDLY)
                    continue;
            } else if (thisActor.IsNotAlive()) {
                thisActor.lastCharacterIdToHit = new Pid();
                relation = thisActor.GetActorsRelation(actor);
                if (relation == MonsterHostility.HOSTILITY_FRIENDLY)
                    continue;
            } else {
                if ((actor.group != 0 || thisActor.group != 0) && actor.group == thisActor.group)
                    continue;
                relation = MonsterHostility.HOSTILITY_LONG;
            }
            if (thisActor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_FRIENDLY)
                relation = pMonsterStats.infos.get(thisActor.monsterInfo.id).hostilityType;
            long range = _4DF380_hostilityRanges[relation.value()];
            long dx = (long) Math.abs(thisActor.pos.x() - actor.pos.x());
            long dy = (long) Math.abs(thisActor.pos.y() - actor.pos.y());
            long dz = (long) Math.abs(thisActor.pos.z() - actor.pos.z());
            if (dx <= range && dy <= range && dz <= range
                    && Detect_Between_Objects(new Pid(ObjectType.OBJECT_Actor, i),
                            new Pid(ObjectType.OBJECT_Actor, uActorID))
                    && dx * dx + dy * dy + dz * dz < lowestRadius) {
                lowestRadius = dx * dx + dy * dy + dz * dz;
                closestId = i;
            }
        }

        if (lowestRadius != Long.MAX_VALUE)
            result = new Pid(ObjectType.OBJECT_Actor, closestId);

        if (can_target_party && !pParty.Invisible()) {
            MonsterHostility relation;
            if (thisActor.ActorEnemy()
                    && !thisActor.buffs.get(ACTOR_BUFF_ENSLAVED).Active()
                    && !thisActor.buffs.get(ACTOR_BUFF_CHARM).Active()
                    && !thisActor.buffs.get(ACTOR_BUFF_SUMMONED).Active()) {
                relation = MonsterHostility.HOSTILITY_LONG;
            } else {
                relation = thisActor.GetActorsRelation(null);
            }
            if (relation != MonsterHostility.HOSTILITY_FRIENDLY) {
                long range = thisActor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY
                        ? _4DF380_hostilityRanges[relation.value()]
                        : _4DF380_hostilityRanges[MonsterHostility.HOSTILITY_LONG.value()];
                long dx = (long) Math.abs(thisActor.pos.x() - pParty.pos.x());
                long dy = (long) Math.abs(thisActor.pos.y() - pParty.pos.y());
                long dz = (long) Math.abs(thisActor.pos.z() - pParty.pos.z());
                if (dx <= range && dy <= range && dz <= range && dx * dx + dy * dy + dz * dz < lowestRadius)
                    result = new Pid(ObjectType.OBJECT_Character, 0);
            }
        }
        return result;
    }

    //----- (00402686) --------------------------------------------------------
    public static void AI_Pursue3(int uActorID, Pid a2, Duration uActionLength, AIDirection a4) {
        int wantedZ = 0;
        Actor actor = pActors.get(uActorID);
        if (actor.monsterInfo.flying && pParty.bFlying == 0) {
            if (actor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE
                    && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                wantedZ = actor.radius + 512;
            } else {
                wantedZ = pParty.height;
            }
        }
        if (a4 == null)
            a4 = GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), a2, wantedZ);
        if (supertypeForMonsterId(actor.monsterInfo.id) == MonsterSupertype.MONSTER_SUPERTYPE_TREANT) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, Pid.character(0), uActionLength, a4);
            return;
        }
        if (a4.uDistance < meleeRange) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, a2, uActionLength, a4);
            return;
        }
        if (uActionLength.isNonZero()) {
            actor.currentActionLength = uActionLength.plus(Duration.random(grng, uActionLength));
        } else {
            if (actor.moveSpeed != 0) {
                actor.currentActionLength = Duration.fromTicks((long) (a4.uDistanceXZ * 128 / actor.moveSpeed));
            } else {
                actor.currentActionLength = new Duration();
            }
            if (actor.currentActionLength.compareTo(Duration.fromTicks(128)) > 0)
                actor.currentActionLength = Duration.fromTicks(128);
        }
        int yaw = a4.uYawAngle;
        if (grng.random(2) != 0) {
            yaw += 256;
        } else {
            yaw -= 256;
        }
        actor.yawAngle = yaw & 0xFFFF;
        actor.currentActionTime = new Duration();
        actor.pitchAngle = a4.uPitchAngle & 0xFFFF;
        actor.aiState = AIState.Pursuing;
        if (vrng.random(100) < 2)
            playSound(uActorID, ActorSound.ACTOR_PAIN_SOUND);
        actor.UpdateAnimation();
    }

    //----- (0040281C) --------------------------------------------------------
    public static void AI_Pursue2(int uActorID, Pid a2, Duration uActionLength, AIDirection pDir, int a5) {
        int wantedZ = 0;
        Actor actor = pActors.get(uActorID);
        if (actor.monsterInfo.flying && pParty.bFlying == 0) {
            if (actor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE
                    && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                wantedZ = actor.radius + 512;
            } else {
                wantedZ = pParty.height;
            }
        }
        AIDirection dir = pDir != null
                ? pDir
                : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), a2, wantedZ);
        if (supertypeForMonsterId(actor.monsterInfo.id) == MonsterSupertype.MONSTER_SUPERTYPE_TREANT) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, Pid.character(0), uActionLength, dir);
            return;
        }
        if ((int) dir.uDistance < a5) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, a2, uActionLength, dir);
            return;
        }
        if (uActionLength.isNonZero()) {
            actor.currentActionLength = uActionLength;
        } else {
            if (actor.moveSpeed != 0) {
                actor.currentActionLength = Duration.fromTicks((int) (dir.uDistanceXZ * 128 / (short) actor.moveSpeed));
            } else {
                actor.currentActionLength = new Duration();
            }
            if (actor.currentActionLength.compareTo(Duration.fromTicks(32)) > 0)
                actor.currentActionLength = Duration.fromTicks(32);
        }
        actor.yawAngle = dir.uYawAngle & 0xFFFF;
        actor.currentActionTime = new Duration();
        actor.pitchAngle = dir.uPitchAngle & 0xFFFF;
        actor.aiState = AIState.Pursuing;
        actor.UpdateAnimation();
    }

    //----- (00402968) --------------------------------------------------------
    public static void AI_Flee(int uActorID, Pid sTargetPid, Duration uActionLength, AIDirection a4) {
        Actor actor = pActors.get(uActorID);
        if (!actor.CanAct())
            return;
        Pid self = new Pid(ObjectType.OBJECT_Actor, uActorID);
        if (a4 == null)
            a4 = GetDirectionInfo(self, sTargetPid, 0);
        AIDirection toParty = GetDirectionInfo(self, Pid.character(0), 0);
        if (supertypeForMonsterId(actor.monsterInfo.id) == MonsterSupertype.MONSTER_SUPERTYPE_TREANT
                || sTargetPid.type() == ObjectType.OBJECT_Actor && toParty.uDistance < meleeRange) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, Pid.character(0), uActionLength, toParty);
        } else {
            if (actor.moveSpeed != 0) {
                actor.currentActionLength = Duration.fromTicks((int) (a4.uDistanceXZ * 128) / actor.moveSpeed);
            } else {
                actor.currentActionLength = new Duration();
            }
            if (actor.currentActionLength.compareTo(Duration.fromTicks(256)) > 0)
                actor.currentActionLength = Duration.fromTicks(256);
            actor.yawAngle = ((short) TrigTableLookup.uIntegerHalfPi + (short) a4.uYawAngle) & 0xFFFF;
            actor.yawAngle = TrigTableLookup.uDoublePiMask
                    & (actor.yawAngle + grng.random(TrigTableLookup.uIntegerPi));
            actor.currentActionTime = new Duration();
            actor.pitchAngle = a4.uPitchAngle & 0xFFFF;
            actor.aiState = AIState.Fleeing;
            actor.UpdateAnimation();
        }
    }

    //----- (00402AD7) --------------------------------------------------------
    public static void AI_Pursue1(int uActorID, Pid a2, int arg0, Duration uActionLength, AIDirection pDir) {
        int wantedZ = 0;
        Actor actor = pActors.get(uActorID);
        if (actor.monsterInfo.flying && pParty.bFlying == 0) {
            if (actor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                wantedZ = actor.radius + 512; // hovering above ground for missile
            } else {
                wantedZ = pParty.height; // eye height for melee
            }
        }

        AIDirection dir = pDir != null
                ? pDir
                : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), a2, wantedZ);
        if (supertypeForMonsterId(actor.monsterInfo.id) == MonsterSupertype.MONSTER_SUPERTYPE_TREANT) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActorID, Pid.character(0), uActionLength, dir);
            return;
        }
        if (dir.uDistance < meleeRange) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_Stand(uActorID, a2, uActionLength, dir);
            return;
        }
        if (actor.moveSpeed == 0) {
            AI_Stand(uActorID, a2, uActionLength, dir);
            return;
        }
        int sway = arg0 % 2 != 0 ? -16 : 16;
        int angle = sway + TrigTableLookup.uIntegerPi + dir.uYawAngle;
        actor.yawAngle = TrigLUT.atan2(
                (int) (pParty.pos.x() + TrigLUT.cos(angle) * dir.uDistanceXZ - actor.pos.x()),
                (int) (pParty.pos.y() + TrigLUT.sin(angle) * dir.uDistanceXZ - actor.pos.y())) & 0xFFFF;
        actor.currentActionLength = uActionLength.isNonZero() ? uActionLength : Duration.fromTicks(128);
        actor.pitchAngle = dir.uPitchAngle & 0xFFFF;
        actor.aiState = AIState.Pursuing;
        actor.UpdateAnimation();
    }

    /**
     * @offset 0x402CED
     */
    public static void playSound(int uActorID, ActorSound uSoundID) {
        SoundId sound_sample_id = pActors.get(uActorID).soundSampleIds.get(uSoundID);
        // TODO(pskelton): looks incomplete - sounds meant to change depending on actor size when shrunk
        if (!sound_sample_id.equals(SoundId.SOUND_Invalid))
            pAudioPlayer.playSound(sound_sample_id, SOUND_MODE_PID, new Pid(ObjectType.OBJECT_Actor, uActorID));
    }

    //----- (00402D6E) --------------------------------------------------------
    public static void Die(int uActorID) {
        Actor actor = pActors.get(uActorID);

        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Dying;
        actor.currentActionAnimation = ActorAnimation.ANIM_Dying;
        actor.hp = 0;
        actor.currentActionLength = actor.animationLength(ActorAnimation.ANIM_Dying);
        actor.buffs.get(ACTOR_BUFF_PARALYZED).Reset();
        actor.buffs.get(ACTOR_BUFF_STONED).Reset();
        playSound(uActorID, ActorSound.ACTOR_DEATH_SOUND);
        actor.UpdateAnimation();

        for (HouseId house : allTownhallHouses())
            if (pParty.monster_id_for_hunting.get(house) == actor.monsterInfo.id)
                pParty.monster_for_hunting_killed.set(house, true);

        for (SpellBuff buff : actor.buffs)
            buff.Reset();

        Item drop = new Item();
        drop.Reset();
        drop.itemId = itemDropForMonsterType(monsterTypeForMonsterId(actor.monsterInfo.id));

        if (grng.random(100) < 20 && drop.itemId != ItemId.ITEM_NULL) {
            SpriteObject.dropItemAt(pItemTable.items.get(drop.itemId).spriteId,
                    actor.pos.plus(new Vec3f(0, 0, 16)), grng.random(200) + 200, 1, true, Flags.none(), drop);
        }

        if (actor.monsterInfo.specialAbilityType == MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_EXPLODE)
            Explode(uActorID);
    }

    //----- (00402F27) --------------------------------------------------------
    public static void resurrect(int uActorID) {
        Actor actor = pActors.get(uActorID);
        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Rising;
        actor.currentActionAnimation = ActorAnimation.ANIM_Dying;
        actor.currentActionLength = actor.animationLength(ActorAnimation.ANIM_Dying);
        actor.hp = (short) actor.monsterInfo.hp;
        playSound(uActorID, ActorSound.ACTOR_DEATH_SOUND);
        actor.UpdateAnimation();

        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        // TODO(pskelton): vanilla behaviour but does it make sense to drop all carried treasure
        actor.monsterInfo.treasureDropChance = 0;
        actor.monsterInfo.goldDiceRolls = 0;
        actor.monsterInfo.goldDiceSides = 0;
        actor.monsterInfo.treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;
        actor.monsterInfo.treasureType = RandomItemType.RANDOM_ITEM_ANY;
        actor.hostilityGroup = MonsterType.MONSTER_TYPE_INVALID;
        actor.ResetAggressor();
        actor.group = 0;
        actor.buffs.get(ACTOR_BUFF_BERSERK).Reset();
        actor.buffs.get(ACTOR_BUFF_CHARM).Reset();
        actor.buffs.get(ACTOR_BUFF_ENSLAVED).Reset();
    }

    private Duration animationLength(ActorAnimation animation) {
        return pSpriteFrameTable.pSpriteSFrames.get(spriteIds.get(animation)).animationLength;
    }

    //----- (00402F87) --------------------------------------------------------
    public static void AI_Bored(int uActorID, Pid uObjID, AIDirection a4) {
        Actor actor = pActors.get(uActorID);

        if (a4 == null)
            a4 = GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), uObjID, 0);

        actor.currentActionLength = actor.animationLength(ActorAnimation.ANIM_Bored);

        int toCamera = TrigLUT.atan2((int) (actor.pos.x() - pCamera3D.vCameraPos.x()),
                (int) (actor.pos.y() - pCamera3D.vCameraPos.y()));
        int turn = TrigTableLookup.uIntegerPi + actor.yawAngle + (TrigTableLookup.uIntegerPi >> 3) - toCamera;

        if ((turn & 0x700) != 0) { // turned away - just stand
            AI_Stand(uActorID, uObjID, actor.currentActionLength, a4);
        } else { // facing player - play bored anim
            actor.aiState = AIState.Fidgeting;
            actor.currentActionTime = new Duration();
            actor.yawAngle = a4.uYawAngle & 0xFFFF;
            actor.velocity = new Vec3f();
            if (vrng.random(100) < 5)
                playSound(uActorID, ActorSound.ACTOR_BORED_SOUND);
            actor.UpdateAnimation();
        }
    }

    //----- (004030AD) --------------------------------------------------------
    public static void AI_Pain(int uActorID, Pid edx0, int painRegardlessOfState) {
        Actor actor = pActors.get(uActorID);
        if (actor.aiState == AIState.Fleeing)
            actor.attributes = actor.attributes.with(ACTOR_FLEEING);
        if (actor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_LONG) {
            actor.attributes = actor.attributes.without(ACTOR_UNKNOWN_4);
            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
        }
        if (actor.buffs.get(ACTOR_BUFF_CHARM).Active())
            actor.buffs.get(ACTOR_BUFF_CHARM).Reset();
        if (actor.buffs.get(ACTOR_BUFF_AFRAID).Active())
            actor.buffs.get(ACTOR_BUFF_AFRAID).Reset();
        if (painRegardlessOfState != 0
                || (actor.aiState != AIState.InPain
                        && actor.aiState != AIState.AttackingRanged1
                        && actor.aiState != AIState.AttackingRanged2
                        && actor.aiState != AIState.AttackingRanged3
                        && actor.aiState != AIState.AttackingRanged4
                        && actor.aiState != AIState.AttackingMelee)) {
            AIDirection dir = GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), edx0, 0);
            actor.yawAngle = dir.uYawAngle & 0xFFFF;
            actor.currentActionTime = new Duration();
            actor.aiState = AIState.InPain;
            actor.currentActionLength = actor.animationLength(ActorAnimation.ANIM_GotHit);
            playSound(uActorID, ActorSound.ACTOR_PAIN_SOUND);
            actor.UpdateAnimation();
        }
    }

    //----- (004031C1) --------------------------------------------------------
    public static byte _4031C1_update_job_never_gets_called(int uActorID, int a2, int a3) {
        // attempted to implement something like jobs for actors, but
        // apparently was never finished
        return 0;
    }

    //----- (004032B2) --------------------------------------------------------
    public static void AI_RandomMove(int uActor_id, Pid uTarget_id, int radius, Duration uActionLength) {
        // TODO(captainurist): yaw/pitch angles are actually initialized to 0 despite the name!
        AIDirection doNotInitializeBecauseShouldBeRandom = new AIDirection();
        Actor actor = pActors.get(uActor_id);

        int x = (int) (actor.initialPosition.x() - actor.pos.x());
        int y = (int) (actor.initialPosition.y() - actor.pos.y());
        int absx = Math.abs(x);
        int absy = Math.abs(y);
        if (absx <= absy) {
            absx = absy + (absx / 2);
        } else {
            absx = absx + absy / 2;
        }
        if (supertypeForMonsterId(actor.monsterInfo.id) == MonsterSupertype.MONSTER_SUPERTYPE_TREANT) {
            if (!uActionLength.isNonZero())
                uActionLength = Duration.fromTicks(256);
            AI_StandOrBored(uActor_id, new Pid(ObjectType.OBJECT_Character, 0), uActionLength,
                    doNotInitializeBecauseShouldBeRandom);
            return;
        }
        if (actor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_GLOBAL && absx < 128) {
            AI_Stand(uActor_id, uTarget_id, Duration.fromTicks(256), doNotInitializeBecauseShouldBeRandom);
            return;
        }
        absx += (grng.random(0x10) * radius) / 16;
        int heading = (TrigTableLookup.uIntegerDoublePi - 1) & TrigLUT.atan2(x, y);
        if (grng.random(100) < 25) {
            StandAwhile(uActor_id);
            return;
        }
        int yaw = heading + grng.random(256) - 128;
        if (Math.abs(yaw - actor.yawAngle) > 256 && !actor.attributes.has(ACTOR_ANIMATION)) {
            AI_Stand(uActor_id, uTarget_id, Duration.fromTicks(256), doNotInitializeBecauseShouldBeRandom);
            return;
        }
        actor.yawAngle = yaw & 0xFFFF;
        if (actor.moveSpeed != 0) {
            actor.currentActionLength = Duration.fromTicks(32 * absx / actor.moveSpeed);
        } else {
            actor.currentActionLength = new Duration();
        }
        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Tethered;
        if (vrng.random(100) < 2)
            playSound(uActor_id, ActorSound.ACTOR_BORED_SOUND);
        actor.UpdateAnimation();
    }

    /**
     * @return                              Where an actor aims at when attacking {@code targetPid}: three quarters up
     *                                      an actor, or the party's eye level.
     */
    private static Vec3f attackPoint(Pid targetPid) {
        if (targetPid.type() == ObjectType.OBJECT_Actor) {
            Actor target = pActors.get(targetPid.id());
            return new Vec3f((short) target.pos.x(), (short) target.pos.y(),
                    (int) (target.height * 0.75f + target.pos.z()));
        }
        assert targetPid.type() == ObjectType.OBJECT_Character;
        return new Vec3f((short) pParty.pos.x(), (short) pParty.pos.y(), (int) (pParty.pos.z() + pParty.eyeLevel));
    }

    private boolean hasLineOfSightTo(Vec3f target) {
        return Check_LineOfSight(target, new Vec3f(pos.x(), pos.y(), pos.z() + height * 0.75f));
    }

    private void startAttack(ActorAnimation animation, AIState state, AIDirection dir) {
        yawAngle = dir.uYawAngle & 0xFFFF;
        currentActionLength = animationLength(animation);
        currentActionTime = new Duration();
        aiState = state;
        playSound(id, ActorSound.ACTOR_ATTACK_SOUND);
    }

    /**
     * @return                              Time until the actor can attack again, doubled when slowed.
     */
    private Duration attackRecoveryTime() {
        Duration result = pMonsterStats.infos.get(monsterInfo.id).recoveryTime;
        if (buffs.get(ACTOR_BUFF_SLOWED).Active())
            result = result.times(2);
        return result;
    }

    private static Duration realTimeRecovery(Duration recovery) {
        return recovery.times(debug_combat_recovery_mul * flt_debugrecmod3);
    }

    //----- (00403476) --------------------------------------------------------
    public static void AI_MissileAttack1(int uActorID, Pid sTargetPid, AIDirection pDir) {
        Actor actor = pActors.get(uActorID);
        Vec3f target;
        if (sTargetPid.type() == ObjectType.OBJECT_Actor || sTargetPid.type() == ObjectType.OBJECT_Character) {
            target = attackPoint(sTargetPid);
        } else {
            // make a target point at distance
            target = new Vec3f((int) (pDir.vDirection.x() * 65536), (int) (pDir.vDirection.y() * 65536), 0);
        }
        if (actor.hasLineOfSightTo(target)) {
            AIDirection dir = pDir != null
                    ? pDir
                    : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), sTargetPid, 0);
            actor.startAttack(ActorAnimation.ANIM_AtkRanged, AIState.AttackingRanged1, dir);
            Duration recovery = actor.attackRecoveryTime();
            actor.monsterInfo.recoveryTime = pParty.bTurnBasedModeOn
                    ? recovery
                    : actor.currentActionLength.plus(realTimeRecovery(recovery));
            actor.velocity = new Vec3f();
            actor.UpdateAnimation();
        } else {
            AI_Pursue1(uActorID, sTargetPid, uActorID, Duration.fromTicks(64), pDir);
        }
    }

    //----- (0040368B) --------------------------------------------------------
    public static void AI_MissileAttack2(int uActorID, Pid sTargetPid, AIDirection pDir) {
        Actor actor = pActors.get(uActorID);
        if (actor.hasLineOfSightTo(attackPoint(sTargetPid))) {
            AIDirection dir = pDir != null
                    ? pDir
                    : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), sTargetPid, 0);
            actor.startAttack(ActorAnimation.ANIM_AtkRanged, AIState.AttackingRanged2, dir);
            Duration recovery = actor.attackRecoveryTime();
            actor.monsterInfo.recoveryTime = pParty.bTurnBasedModeOn ? recovery : realTimeRecovery(recovery);
            actor.velocity = new Vec3f();
            actor.UpdateAnimation();
        } else {
            AI_Pursue1(uActorID, sTargetPid, uActorID, Duration.fromTicks(64), pDir);
        }
    }

    //----- (00403854) --------------------------------------------------------
    public static void AI_SpellAttack1(int uActorID, Pid sTargetPid, AIDirection pDir) {
        // TODO(pskelton): Consider adding potshots if no LOS
        spellAttack(uActorID, sTargetPid, pDir, AIState.AttackingRanged3,
                pActors.get(uActorID).monsterInfo.spell1Id);
    }

    //----- (00403A60) --------------------------------------------------------
    public static void AI_SpellAttack2(int uActorID, Pid sTargetPid, AIDirection pDir) {
        spellAttack(uActorID, sTargetPid, pDir, AIState.AttackingRanged4,
                pActors.get(uActorID).monsterInfo.spell2Id);
    }

    private static void spellAttack(int uActorID, Pid sTargetPid, AIDirection pDir, AIState state, SpellId spell) {
        Actor actor = pActors.get(uActorID);
        if (actor.hasLineOfSightTo(attackPoint(sTargetPid))) {
            AIDirection dir = pDir != null
                    ? pDir
                    : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), sTargetPid, 0);
            actor.startAttack(ActorAnimation.ANIM_AtkRanged, state, dir);
            Duration recovery = actor.attackRecoveryTime();
            actor.monsterInfo.recoveryTime = pParty.bTurnBasedModeOn
                    ? recovery
                    : actor.currentActionLength.plus(realTimeRecovery(recovery));
            actor.velocity = new Vec3f();
            if (ShouldMonsterPlayAttackAnim(spell)) {
                actor.currentActionLength = Duration.fromTicks(64);
                actor.currentActionTime = new Duration();
                actor.aiState = AIState.Fidgeting;
                actor.UpdateAnimation();
                actor.aiState = state;
            } else {
                actor.UpdateAnimation();
            }
        } else {
            AI_Pursue1(uActorID, sTargetPid, uActorID, Duration.fromTicks(64), pDir);
        }
    }

    //----- (00403C6C) --------------------------------------------------------
    public static void AI_MeleeAttack(int uActorID, Pid sTargetPid, AIDirection arg0) {
        Actor actor = pActors.get(uActorID);

        if (actor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY
                && actor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_WIMP) {
            AI_Stand(uActorID, sTargetPid, new Duration(), arg0);
            return;
        }

        if (actor.hasLineOfSightTo(attackPoint(sTargetPid))) {
            AIDirection dir = arg0 != null
                    ? arg0
                    : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), sTargetPid, 0);
            actor.startAttack(ActorAnimation.ANIM_AtkMelee, AIState.AttackingMelee, dir);
            Duration recovery = actor.attackRecoveryTime();
            actor.monsterInfo.recoveryTime = pParty.bTurnBasedModeOn ? recovery : realTimeRecovery(recovery);
            actor.velocity = new Vec3f();
            actor.UpdateAnimation();
        } else {
            AI_Pursue1(uActorID, sTargetPid, grng.random(2), Duration.fromTicks(64), arg0);
        }
    }

    //----- (00403E61) --------------------------------------------------------
    public static void StandAwhile(int uActorID) {
        Actor actor = pActors.get(uActorID);
        actor.currentActionLength = Duration.randomRealtimeSeconds(EngineRandom.grng, 1, 2);
        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Standing;
        actor.velocity = new Vec3f();
        actor.UpdateAnimation();
    }

    //----- (00403EB6) --------------------------------------------------------
    public static void AI_Stand(int uActorID, Pid object_to_face_pid, Duration uActionLength, AIDirection a4) {
        assert uActorID >= 0 && uActorID < pActors.size();

        if (a4 == null)
            a4 = GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), object_to_face_pid, 0);

        Actor actor = pActors.get(uActorID);
        actor.aiState = AIState.Standing;
        if (!uActionLength.isNonZero()) {
            actor.currentActionLength = Duration.randomRealtimeSeconds(EngineRandom.grng, 2, 4);
        } else {
            actor.currentActionLength = uActionLength;
        }
        actor.currentActionTime = new Duration();
        actor.yawAngle = a4.uYawAngle & 0xFFFF;
        actor.pitchAngle = a4.uPitchAngle & 0xFFFF;
        actor.velocity = new Vec3f();
        actor.UpdateAnimation();
    }

    //----- (00403F58) --------------------------------------------------------
    public static void AI_StandOrBored(int uActorID, Pid uObjID, Duration uActionLength, AIDirection a4) {
        if (EngineRandom.grng.random(2) != 0) { // 0 or 1
            AI_Bored(uActorID, uObjID, a4);
        } else {
            AI_Stand(uActorID, uObjID, uActionLength, a4);
        }
    }

    //----- (00404030) --------------------------------------------------------
    public static void AI_FaceObject(int uActorID, Pid uObjID, AIDirection Dir_In) {
        if (EngineRandom.grng.random(100) >= 5) {
            AIDirection Dir_Out = Dir_In != null
                    ? Dir_In
                    : GetDirectionInfo(new Pid(ObjectType.OBJECT_Actor, uActorID), uObjID, 0);

            Actor actor = pActors.get(uActorID);
            actor.yawAngle = Dir_Out.uYawAngle & 0xFFFF;
            actor.currentActionTime = new Duration();
            actor.velocity = new Vec3f();
            actor.pitchAngle = Dir_Out.uPitchAngle & 0xFFFF;
            actor.currentActionLength = Duration.fromRealtimeSeconds(2);
            actor.aiState = AIState.Interacting;
            actor.UpdateAnimation();
        } else {
            AI_Bored(uActorID, uObjID, Dir_In);
        }
    }

    /**
     * @param p1                            From Vec3f.
     * @param p2                            To Vec3f.
     * @return                              The AIDirection from p1 to p2.
     */
    public static AIDirection GetDirectionInfo(Vec3f p1, Vec3f p2) {
        // TODO(pskelton): Should this be moved somewhere else - not actor related
        AIDirection pOut = new AIDirection();
        Vec3f dir = p2.minus(p1);
        float length = dir.length();
        float deltaX = p2.x() - p1.x();
        float deltaY = p2.y() - p1.y();
        float deltaZ = p2.z() - p1.z();
        if (length <= 1.0) {
            pOut.vDirection = new Vec3f(1, 0, 0);
            pOut.uDistance = 1;
            pOut.uDistanceXZ = 1;
            pOut.uYawAngle = 0;
            pOut.uPitchAngle = 0;
        } else {
            pOut.vDirection = dir.normalized();
            pOut.uDistance = length;
            pOut.uDistanceXZ = (float) Math.sqrt(deltaX * deltaX + deltaY * deltaY);
            pOut.uYawAngle = TrigLUT.atan2((int) deltaX, (int) deltaY);
            pOut.uPitchAngle = TrigLUT.atan2((int) pOut.uDistanceXZ, (int) deltaZ);
        }
        return pOut;
    }

    /**
     * @param uObj1ID                       Sprite object, actor, character, decoration or indoor face to start from.
     * @param uObj2ID                       Object of the same kinds to point at.
     * @param PreferedZ                     Height above the party position to point at if {@code uObj2ID} is a
     *                                      character, 0 for the eye level.
     * @return                              Direction, distance and angles from the first object to the second.
     */
    //----- (004040E9) --------------------------------------------------------
    public static AIDirection GetDirectionInfo(Pid uObj1ID, Pid uObj2ID, int PreferedZ) {
        Vec3f out1;
        Vec3f out2;

        int id1 = uObj1ID.id();
        int id2 = uObj2ID.id();
        switch (uObj1ID.type()) {
            case OBJECT_Sprite -> out1 = SpriteObject.pSpriteObjects.get(id1).vPosition;
            case OBJECT_Actor ->
                    out1 = pActors.get(id1).pos.plus(new Vec3f(0, 0, pActors.get(id1).height * 0.75f));
            case OBJECT_Character -> {
                // TODO(captainurist): party projectiles spawn at pParty->pos + height / 3 in CastSpellInfo.cpp without
                //                     the sideways offset below, so they fly parallel to the aim instead of along it.
                //                     Compute this origin in one place and spawn them from it.
                out1 = pParty.pos.plus(new Vec3f(0, 0, pParty.height / 3));
                if (id1 == 4) {
                    out1 = out1.plus(Vec3f.fromPolar(24, pParty._viewYaw - TrigTableLookup.uIntegerHalfPi, 0));
                } else if (id1 == 3) {
                    out1 = out1.plus(Vec3f.fromPolar(8, pParty._viewYaw - TrigTableLookup.uIntegerHalfPi, 0));
                } else if (id1 == 2) {
                    out1 = out1.plus(Vec3f.fromPolar(8, pParty._viewYaw + TrigTableLookup.uIntegerHalfPi, 0));
                } else if (id1 == 1) {
                    out1 = out1.plus(Vec3f.fromPolar(24, pParty._viewYaw + TrigTableLookup.uIntegerHalfPi, 0));
                }
            }
            case OBJECT_Decoration -> out1 = LevelDecoration.pLevelDecorations.get(id1).vPosition;
            case OBJECT_Face -> out1 = faceCenter(id1);
            default -> out1 = new Vec3f();
        }

        switch (uObj2ID.type()) {
            case OBJECT_Sprite -> out2 = SpriteObject.pSpriteObjects.get(id2).vPosition;
            case OBJECT_Actor ->
                    out2 = pActors.get(id2).pos.plus(new Vec3f(0, 0, pActors.get(id2).height * 0.75f));
            case OBJECT_Character -> {
                if (PreferedZ == 0)
                    PreferedZ = pParty.eyeLevel;
                out2 = pParty.pos.plus(new Vec3f(0, 0, PreferedZ));
            }
            case OBJECT_Decoration -> out2 = LevelDecoration.pLevelDecorations.get(id2).vPosition;
            case OBJECT_Face -> out2 = faceCenter(id2);
            default -> out2 = new Vec3f();
        }

        return GetDirectionInfo(out1, out2);
    }

    private static Vec3f faceCenter(int faceId) {
        return uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR
                ? pIndoor.faces.get(faceId).boundingBox.center()
                : new Vec3f();
    }

    //----- (00404736) --------------------------------------------------------
    public static void Explode(int uActorID) { // death explosion for some actors eg gogs
        SpriteObject sprite = new SpriteObject();
        sprite.spriteId = SpriteId.SPRITE_OBJECT_EXPLODE;
        sprite.uObjectDescID = pObjectTable.ObjectIDByItemID(sprite.spriteId);
        sprite.uSpellID = SpellId.SPELL_NONE;
        sprite.spell_level = 0;
        sprite.spell_skill = Mastery.MASTERY_NONE;
        Actor actor = pActors.get(uActorID);
        sprite.vPosition = actor.pos.withZ(actor.pos.z() + actor.height * 0.75f);
        sprite.uFacing = 0;
        sprite.uSectorID = pIndoor.GetSector(sprite.vPosition);
        sprite.spell_caster_pid = new Pid(ObjectType.OBJECT_Actor, uActorID);
        sprite.spell_target_pid = new Pid();
        sprite.field_60_distance_related_prolly_lod = 3;
        sprite.spellCasterAbility = ActorAbility.ABILITY_SPECIAL;
        sprite.Create(0, 0, 0, 0);
    }

    private static byte distanceMod(float distance) {
        if (distance < meleeRange)
            return 0;
        if (distance < 1024)
            return 1;
        if (distance < 2560)
            return 2;
        return 3;
    }

    //----- (00404874) --------------------------------------------------------
    public static void AI_RangedAttack(int uActorID, AIDirection pDir, MonsterProjectile type, ActorAbility a4) {
        if (type == MonsterProjectile.MONSTER_PROJECTILE_NONE)
            return;

        SpriteObject sprite = new SpriteObject();
        sprite.spriteId = spriteForMonsterProjectile(type);
        sprite.uObjectDescID = pObjectTable.ObjectIDByItemID(sprite.spriteId);
        if (sprite.uObjectDescID == 0) {
            Logger.MM_ERROR("Item not found");
            return;
        }
        Actor actor = pActors.get(uActorID);
        sprite.uSpellID = SpellId.SPELL_NONE;
        sprite.vPosition = actor.pos.withZ(actor.pos.z() + actor.height * 0.75f);
        sprite.spell_level = 0;
        sprite.spell_skill = Mastery.MASTERY_NONE;
        sprite.uFacing = pDir.uYawAngle;
        sprite.uSectorID = pIndoor.GetSector(sprite.vPosition);
        sprite.spell_caster_pid = new Pid(ObjectType.OBJECT_Actor, uActorID);
        sprite.spell_target_pid = new Pid();
        sprite.field_60_distance_related_prolly_lod = distanceMod(pDir.uDistance);
        sprite.spellCasterAbility = a4;

        int speed = pObjectTable.pObjects.get(sprite.uObjectDescID).uSpeed;
        sprite.Create(pDir.uYawAngle, pDir.uPitchAngle, speed, 0);

        if (actor.monsterInfo.specialAbilityType == MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_MULTI_SHOT) {
            int shots = actor.monsterInfo.specialAbilityDamageDiceBonus;
            int yaw;
            if (shots == 2) { // double height stacked
                sprite.vPosition = sprite.vPosition.withZ(sprite.vPosition.z() + 40);
                yaw = pDir.uYawAngle;
            } else {
                if (shots != 3)
                    return;
                sprite.Create(pDir.uYawAngle + 30, pDir.uPitchAngle, speed, 0); // spray of 3
                yaw = pDir.uYawAngle - 30;
            }
            sprite.Create(yaw, pDir.uPitchAngle, speed, 0);
        }
    }

    private static SpriteObject spellSprite(int uActorID, AIDirection pDir, SpellId spell, int spellLevel) {
        SpriteObject sprite = new SpriteObject();
        sprite.spriteId = SpellSpriteMapping.get(spell);
        sprite.uObjectDescID = GetObjDescId(spell);
        sprite.uSpellID = spell;
        sprite.spell_level = spellLevel;
        sprite.spell_skill = Mastery.MASTERY_NONE; // TODO(captainurist): why do we ignore passed skill mastery?
        sprite.uFacing = pDir.uYawAngle;
        sprite.spell_caster_pid = new Pid(ObjectType.OBJECT_Actor, uActorID);
        sprite.spell_target_pid = new Pid();
        return sprite;
    }

    private static void placeAtActor(SpriteObject sprite, Actor actor) {
        sprite.vPosition = actor.pos.plus(new Vec3f(0, 0, actor.height / 2));
        sprite.uSectorID = pIndoor.GetSector(sprite.vPosition);
    }

    private static int createSpray(SpriteObject sprite, AIDirection pDir, int count) {
        int oneThirdPi = TrigTableLookup.uIntegerPi / 3;
        int spriteId = -1;
        int speed = pObjectTable.pObjects.get(sprite.uObjectDescID).uSpeed;
        for (int angle = oneThirdPi / -2; angle <= oneThirdPi / 2; angle += oneThirdPi / (count - 1)) {
            sprite.uFacing = angle + pDir.uYawAngle;
            spriteId = sprite.Create(sprite.uFacing, pDir.uPitchAngle, speed, 0);
        }
        return spriteId;
    }

    private void applySpellBuff(ActorBuff buff, Duration length, Mastery mastery, int power) {
        buffs.get(buff).Apply(pParty.GetPlayingTime().plus(length), mastery, power, 0, -1);
    }

    private static <T> T byMastery(Mastery mastery, T novice, T expert, T master, T grandmaster) {
        return switch (mastery) {
            case MASTERY_NOVICE -> novice;
            case MASTERY_EXPERT -> expert;
            case MASTERY_MASTER -> master;
            case MASTERY_GRANDMASTER -> grandmaster;
            default -> throw new AssertionError(mastery);
        };
    }

    //----- (00404AC7) --------------------------------------------------------
    public static void AI_SpellAttack(int uActorID, AIDirection pDir, SpellId uSpellID, ActorAbility a4,
                                      CombinedSkillValue uSkillMastery) {
        Actor actor = pActors.get(uActorID);
        int realPoints = uSkillMastery.level();
        Mastery mastery = uSkillMastery.mastery();
        byte distancemod = distanceMod(pDir.uDistance);
        int spriteId;
        Pid actorPid = new Pid(ObjectType.OBJECT_Actor, uActorID);

        switch (uSpellID) {
            case SPELL_FIRE_FIRE_BOLT, SPELL_FIRE_FIREBALL, SPELL_FIRE_INCINERATE, SPELL_AIR_LIGHTNING_BOLT,
                    SPELL_WATER_ICE_BOLT, SPELL_WATER_ICE_BLAST, SPELL_WATER_ACID_BURST, SPELL_EARTH_BLADES,
                    SPELL_EARTH_ROCK_BLAST, SPELL_MIND_MIND_BLAST, SPELL_MIND_PSYCHIC_SHOCK, SPELL_BODY_HARM,
                    SPELL_LIGHT_LIGHT_BOLT, SPELL_DARK_TOXIC_CLOUD, SPELL_DARK_DRAGON_BREATH -> {
                SpriteObject sprite = spellSprite(uActorID, pDir, uSpellID, realPoints);
                placeAtActor(sprite, actor);
                sprite.uFacing = (short) pDir.uYawAngle;
                sprite.field_60_distance_related_prolly_lod = distancemod;
                sprite.spellCasterAbility = ActorAbility.ABILITY_SPELL1;

                spriteId = sprite.Create(pDir.uYawAngle, pDir.uPitchAngle,
                        pObjectTable.pObjects.get(sprite.uObjectDescID).uSpeed, 0);
                if (spriteId != -1)
                    playSpriteSpellSound(uSpellID, spriteId);
            }
            case SPELL_FIRE_HASTE -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration length = byMastery(mastery,
                        Duration.fromHours(1).plus(Duration.fromMinutes(realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(realPoints)),
                        Duration.fromMinutes(40 + 2 * realPoints),
                        Duration.fromMinutes(45 + 3 * realPoints));
                actor.applySpellBuff(ACTOR_BUFF_HASTE, length, mastery, 0);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.OrangeyRed);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID, actorPid);
            }
            case SPELL_FIRE_METEOR_SHOWER -> {
                if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
                    return;

                int meteors = byMastery(mastery, 8, 10, 12, 14);
                int j = 0;
                int k = 0;
                spriteId = -1;
                for (int i = 0; i < meteors; i++) {
                    int originHeight = grng.random(1000);
                    int yaw = 0;
                    int pitch = 0;
                    if (new Vec3f(j, k, originHeight - 2500).length() > 1.0f) {
                        pitch = TrigLUT.atan2((int) Math.sqrt(j * j + k * k), originHeight - 2500);
                        yaw = TrigLUT.atan2(j, k);
                    }
                    SpriteObject sprite = spellSprite(uActorID, pDir, uSpellID, realPoints);
                    sprite.vPosition = pParty.pos.plus(new Vec3f(0, 0, originHeight + 2500));
                    sprite.uSectorID = 0;
                    sprite.uFacing = yaw;
                    sprite.field_60_distance_related_prolly_lod = distancemod;
                    sprite.spellCasterAbility = ActorAbility.ABILITY_SPELL1;

                    spriteId = sprite.Create(yaw, pitch, pObjectTable.pObjects.get(sprite.uObjectDescID).uSpeed, 0);
                    j = grng.random(1024) - 512;
                    k = grng.random(1024) - 512;
                }
                if (spriteId != -1)
                    playSpriteSpellSound(uSpellID, spriteId);
            }
            case SPELL_AIR_SPARKS, SPELL_DARK_SHARPMETAL -> {
                int count = byMastery(mastery, 3, 5, 7, 9);
                SpriteObject sprite = spellSprite(uActorID, pDir, uSpellID, realPoints);
                placeAtActor(sprite, actor);
                sprite.field_60_distance_related_prolly_lod = 3;
                spriteId = createSpray(sprite, pDir, count);
                if (spriteId != -1)
                    playSpriteSpellSound(uSpellID, spriteId);
            }
            case SPELL_AIR_SHIELD, SPELL_EARTH_STONESKIN -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration length = byMastery(mastery,
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 5 * realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 5 * realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 15 * realPoints)),
                        Duration.fromHours(64 + realPoints));
                if (uSpellID == SpellId.SPELL_AIR_SHIELD) {
                    actor.applySpellBuff(ACTOR_BUFF_SHIELD, length, mastery, 0);
                } else {
                    actor.applySpellBuff(ACTOR_BUFF_STONESKIN, length, mastery, realPoints + 5);
                    spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.Cioccolato);
                }
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID, actorPid);
            }
            case SPELL_SPIRIT_BLESS, SPELL_SPIRIT_HEROISM -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration length = byMastery(mastery,
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 5 * realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 5 * realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 15 * realPoints)),
                        Duration.fromHours(1).plus(Duration.fromMinutes(4 + 20 * realPoints)));
                actor.applySpellBuff(uSpellID == SpellId.SPELL_SPIRIT_BLESS ? ACTOR_BUFF_BLESS : ACTOR_BUFF_HEROISM,
                        length, mastery, realPoints + 5);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.RioGrande);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID, actorPid);
            }
            case SPELL_SPIRIT_FATE -> {
                int spellPower = byMastery(mastery, 2 * realPoints + 40, 2 * realPoints + 40, 3 * realPoints + 60,
                        6 * realPoints + 120);
                actor.applySpellBuff(ACTOR_BUFF_FATE, Duration.fromMinutes(5), mastery, spellPower);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.RioGrande);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID, actorPid);
            }
            case SPELL_BODY_HAMMERHANDS -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                actor.applySpellBuff(ACTOR_BUFF_HAMMERHANDS, Duration.fromHours(realPoints), mastery, realPoints);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.JazzberryJam);
                pAudioPlayer.playSound(SoundId.SOUND_51heroism03, SOUND_MODE_PID, actorPid);
            }
            case SPELL_BODY_POWER_CURE -> {
                actor.hp = (short) (actor.hp + 5 * realPoints + 10);
                if (actor.hp >= actor.monsterInfo.hp)
                    actor.hp = (short) actor.monsterInfo.hp;
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.JazzberryJam);
                pAudioPlayer.playSound(SoundId.SOUND_Fate, SOUND_MODE_PID, actorPid);
            }
            case SPELL_LIGHT_PARALYZE, SPELL_LIGHT_DISPEL_MAGIC -> {
                // TODO(pskelton): This is a vanilla bug - monsters with instant targeting spells can't actually use
                //                 them - #1246
                if (uSpellID == SpellId.SPELL_LIGHT_PARALYZE)
                    Logger.MM_INFO("Spell Paralyze cast - replaced with dispel");
                for (SpellBuff buff : pParty.pPartyBuffs)
                    buff.Reset();
                for (OeCharacter character : pParty.pCharacters) {
                    int willCheck = character.GetParameterBonus(character.GetActualPersonality()) / 2;
                    int intCheck = character.GetParameterBonus(character.GetActualIntelligence()) / 2;
                    int luckCheck = character.GetParameterBonus(character.GetActualLuck()) + 30;
                    if (grng.random(willCheck + intCheck + luckCheck) < 30)
                        for (SpellBuff buff : character.pCharacterBuffs)
                            buff.Reset();
                }
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_EXCLUSIVE, actorPid);
            }
            case SPELL_LIGHT_DAY_OF_PROTECTION -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration length = byMastery(mastery,
                        Duration.fromMinutes(64 + 5 * realPoints), Duration.fromMinutes(64 + 5 * realPoints),
                        Duration.fromMinutes(64 + 15 * realPoints), Duration.fromMinutes(64 + 20 * realPoints));
                int spellPower = byMastery(mastery, realPoints, realPoints, 3 * realPoints, 4 * realPoints);
                actor.applySpellBuff(ACTOR_BUFF_DAY_OF_PROTECTION, length, mastery, spellPower);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.White);
                pAudioPlayer.playSpellSound(uSpellID, false, SOUND_MODE_PID, actorPid);
            }
            case SPELL_LIGHT_HOUR_OF_POWER -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration length = byMastery(mastery,
                        Duration.fromMinutes(64 + 5 * realPoints), Duration.fromMinutes(64 + 5 * realPoints),
                        Duration.fromMinutes(64 + 15 * realPoints), Duration.fromMinutes(64 + 20 * realPoints));
                actor.applySpellBuff(ACTOR_BUFF_HOUR_OF_POWER, length, mastery, realPoints + 5);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.White);
                pAudioPlayer.playSound(SoundId.SOUND_9armageddon01, SOUND_MODE_PID, actorPid);
            }
            case SPELL_DARK_PAIN_REFLECTION -> {
                // TODO(Nik-RE-dev): calculation of duration is strange
                Duration base = Duration.fromMinutes(64).plus(Duration.fromSeconds(5 * 30 * realPoints));
                Duration length = byMastery(mastery, base, base, base,
                        Duration.fromMinutes(64).plus(Duration.fromSeconds(15 * 30 * realPoints)));
                actor.applySpellBuff(ACTOR_BUFF_PAIN_REFLECTION, length, mastery, 0);
                spell_fx_renderer.sparklesOnActorAfterItCastsBuff(actor, colorTable.MediumGrey);
                pAudioPlayer.playSound(SoundId.SOUND_Sacrifice2, SOUND_MODE_PID, actorPid);
            }
            default -> {
                assert false : uSpellID;
            }
        }
    }

    private static void playSpriteSpellSound(SpellId spell, int spriteId) {
        pAudioPlayer.playSpellSound(spell, false, SOUND_MODE_PID, new Pid(ObjectType.OBJECT_Sprite, spriteId));
    }

    //----- (0043B1B0) --------------------------------------------------------
    public static void ActorDamageFromMonster(Pid attacker_id, int actor_id, Vec3f pVelocity, ActorAbility a4) {
        int v4 = 0;
        if (attacker_id.type() == ObjectType.OBJECT_Sprite) {
            v4 = pSpriteObjects.get(attacker_id.id()).field_60_distance_related_prolly_lod;
            attacker_id = pSpriteObjects.get(attacker_id.id()).spell_caster_pid;
        }
        if (attacker_id.type() == ObjectType.OBJECT_Actor) {
            Actor target = pActors.get(actor_id);
            if (!target.IsNotAlive()) {
                Actor attacker = pActors.get(attacker_id.id());
                target.lastCharacterIdToHit = attacker_id;
                if (target.aiState == AIState.Fleeing)
                    target.attributes = target.attributes.with(ACTOR_FLEEING);
                if (attacker._4273BB_DoesHitOtherActor(target, v4, 0)) {
                    int dmgToRecv = attacker._43B3E0_CalcDamage(a4);
                    if (attacker.buffs.get(ACTOR_BUFF_SHRINK).Active()) {
                        if (attacker.buffs.get(ACTOR_BUFF_SHRINK).power > 0)
                            dmgToRecv = dmgToRecv / attacker.buffs.get(ACTOR_BUFF_SHRINK).power;
                    }
                    if (target.buffs.get(ACTOR_BUFF_STONED).Active())
                        dmgToRecv = 0;
                    DamageType v12;
                    if (a4 == ActorAbility.ABILITY_ATTACK1) {
                        v12 = attacker.monsterInfo.attack1Type;
                    } else if (a4 == ActorAbility.ABILITY_ATTACK2) {
                        v12 = attacker.monsterInfo.attack2Type;
                        if (target.buffs.get(ACTOR_BUFF_SHIELD).Active())
                            dmgToRecv = dmgToRecv / 2;
                    } else if (a4 == ActorAbility.ABILITY_SPELL1) {
                        v12 = pSpellStats.pInfos.get(attacker.monsterInfo.spell1Id).damageType;
                    } else if (a4 == ActorAbility.ABILITY_SPELL2) {
                        v12 = pSpellStats.pInfos.get(attacker.monsterInfo.spell2Id).damageType;
                    } else if (a4 == ActorAbility.ABILITY_SPECIAL) {
                        v12 = specialAttackDamageType(attacker.monsterInfo.field_3C_some_special_attack);
                    } else {
                        v12 = DamageType.DAMAGE_PHYSICAL;
                    }
                    int finalDmg = target.CalcMagicalDamageToActor(v12, dmgToRecv);
                    target.hp = (short) (target.hp - finalDmg);
                    if (finalDmg != 0) {
                        if (target.hp > 0) {
                            AI_Pain(actor_id, attacker_id, 0);
                        } else {
                            Die(actor_id);
                        }
                        AggroSurroundingPeasants(actor_id, 0);
                        int pushDistance = (int) (20 * finalDmg / target.monsterInfo.hp);
                        if (pushDistance > 10)
                            pushDistance = 10;
                        if (supertypeForMonsterId(target.monsterInfo.id) != MonsterSupertype.MONSTER_SUPERTYPE_TREANT)
                            target.velocity = pVelocity.times(50 * pushDistance);
                        AddOnDamageOverlay(actor_id, 1, finalDmg);
                    } else {
                        AI_Pain(actor_id, attacker_id, 0);
                    }
                }
            }
        }
    }

    /** Damage type of a special attack, out of range values are treated as resistance-less damage. */
    private static DamageType specialAttackDamageType(int value) {
        for (DamageType type : DamageType.values())
            if (type.value() == value)
                return type;
        return DamageType.DAMAGE_MAGIC;
    }

    public static int GetObjDescId(SpellId spellId) {
        return pObjectTable.ObjectIDByItemID(SpellSpriteMapping.get(spellId));
    }

    //----- (0043AC45) --------------------------------------------------------
    public static void AggroSurroundingPeasants(int uActorID, int a2) {
        Actor victim = pActors.get(uActorID);
        if (a2 == 1)
            victim.attributes = victim.attributes.with(ACTOR_AGGRESSOR);

        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            if (!actor.CanAct() || i == uActorID)
                continue;

            if (ArePeasantsOfSameFaction(victim, actor)) {
                int deltaX = (int) (actor.pos.x() - victim.pos.x());
                int deltaY = (int) (actor.pos.y() - victim.pos.y());
                int deltaZ = (int) (actor.pos.z() - victim.pos.z());
                if (new Vec3i(deltaX, deltaY, deltaZ).length() < 4096) {
                    actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
                    if (a2 == 1)
                        actor.attributes = actor.attributes.with(ACTOR_AGGRESSOR);
                }
            }
        }
    }

    public static boolean ArePeasantsOfSameFaction(Actor a1, Actor a2) {
        MonsterType v2 = a1.hostilityGroup;
        MonsterType v3 = a2.hostilityGroup;

        return MonsterEnumFunctions.isPeasant(v2) && MonsterEnumFunctions.isPeasant(v3)
                && MonsterEnumFunctions.raceForMonsterType(v2) == MonsterEnumFunctions.raceForMonsterType(v3)
                || v2 == v3;
    }

    //----- (0042EBEE) --------------------------------------------------------
    public static void StealFrom(int uActorID) {
        int v4 = 0;

        OeCharacter pPlayer = pParty.activeCharacter();
        if (pPlayer.CanAct()) {
            CastSpellInfoHelpers.cancelSpellCastInProgress();
            if (engine._currentLoadedMapId != MapId.MAP_INVALID)
                v4 = pMapTable.pInfos.get(engine._currentLoadedMapId).baseStealingFine;
            LocationInfo v6 = currentLocationInfo();
            pPlayer.StealFromActor(uActorID, v4, v6.reputation++);
            Duration v8 = pPlayer.GetAttackRecoveryTime(false);
            Duration minRecovery = Duration.fromTicks(engine.config.gameplay.MinRecoveryMelee.value());
            if (v8.compareTo(minRecovery) < 0)
                v8 = minRecovery;
            if (!pParty.bTurnBasedModeOn)
                pPlayer.SetRecoveryTime(v8.times(debug_non_combat_recovery_mul * flt_debugrecmod3));
            pTurnEngine.ApplyPlayerAction();
        }
    }

    /**
     * @offset 0x4485A7
     */
    public static void giveItem(int uActorID, ItemId uItemID, int bGive) {
        if ((uActorID >= 0) && uActorID <= pActors.size() - 1) {
            Actor actor = pActors.get(uActorID);
            if (bGive != 0) {
                if (actor.carriedItemId == ItemId.ITEM_NULL) {
                    actor.carriedItemId = uItemID;
                } else if (actor.items[0].itemId == ItemId.ITEM_NULL) {
                    actor.items[0].itemId = uItemID;
                } else if (actor.items[1].itemId == ItemId.ITEM_NULL) {
                    actor.items[1].itemId = uItemID;
                }
            } else {
                if (actor.carriedItemId == uItemID) {
                    actor.carriedItemId = ItemId.ITEM_NULL;
                } else if (actor.items[0].itemId == uItemID) {
                    actor.items[0].Reset();
                } else if (actor.items[1].itemId == uItemID) {
                    actor.items[1].Reset();
                }
            }
        }
    }

    /**
     * @offset 0x448A40
     */
    public static void toggleFlag(int uActorID, ActorAttribute uFlag, boolean bToggle) {
        if (uActorID >= 0 && uActorID <= pActors.size() - 1) {
            Actor actor = pActors.get(uActorID);
            if (bToggle) {
                actor.attributes = actor.attributes.with(uFlag);
            } else {
                if (uFlag == ACTOR_UNKNOW11 && actor.aiState == AIState.Disabled)
                    actor.aiState = AIState.Standing;
                actor.attributes = actor.attributes.without(uFlag);
            }
        }
    }

    //----- (00438CF3) --------------------------------------------------------
    public static void ApplyFineForKillingPeasant(int uActorID) {
        MapId mapId = engine._currentLoadedMapId;
        if (mapId == MapId.MAP_INVALID || !pActors.get(uActorID).IsPeasant())
            return;

        if ((mapId == MapId.MAP_BRACADA_DESERT || mapId == MapId.MAP_CELESTE) && pParty.isPartyEvil())
            return;

        if ((mapId == MapId.MAP_DEYJA || mapId == MapId.MAP_PIT) && pParty.isPartyGood())
            return;

        pParty.uFine += 100 * (pMapTable.pInfos.get(mapId).baseStealingFine
                + pActors.get(uActorID).monsterInfo.level
                + pParty.GetPartyReputation());
        if (pParty.uFine < 0)
            pParty.uFine = 0;
        if (pParty.uFine > 4000000)
            pParty.uFine = 4000000;

        if (currentLocationInfo().reputation < 10000)
            currentLocationInfo().reputation++;

        if (pParty.uFine != 0)
            for (OeCharacter character : pParty.pCharacters)
                if (!character._achievedAwardsBits.test(AwardId.AWARD_FINE))
                    character._achievedAwardsBits.set(AwardId.AWARD_FINE);
    }

    //----- (0041AF52) --------------------------------------------------------
    public static void DrawHealthBar(Actor actor, Recti window) {
        // bar length
        int bar_length;
        if (actor.monsterInfo.hp <= 25) {
            bar_length = 25;
        } else if (actor.monsterInfo.hp < 200) {
            bar_length = (int) actor.monsterInfo.hp;
        } else {
            bar_length = 200;
        }

        // bar colour
        GraphicsImage bar_image = game_ui_monster_hp_green;
        if (actor.hp <= 0.34 * actor.monsterInfo.hp) {
            bar_image = game_ui_monster_hp_red;
        } else if (actor.hp <= 0.67 * actor.monsterInfo.hp) {
            bar_image = game_ui_monster_hp_yellow;
        }

        // how much of bar is filled
        int bar_filled_length = bar_length;
        if (actor.hp < actor.monsterInfo.hp)
            bar_filled_length = Integer.divideUnsigned(bar_length * actor.hp, (int) actor.monsterInfo.hp);

        // centralise for clipping and draw
        int uX = window.x() + (window.w() - bar_length) / 2;

        render.SetUIClipRect(new Recti(uX, window.y() + 32, bar_length, 20));
        render.DrawQuad2D(game_ui_monster_hp_background, new Vec2i(uX, window.y() + 32));

        render.SetUIClipRect(new Recti(uX, window.y() + 32, bar_filled_length, 20));
        render.DrawQuad2D(bar_image, new Vec2i(uX, window.y() + 34));

        // draw hp bar ends
        render.ResetUIClipRect();
        render.DrawQuad2D(game_ui_monster_hp_border_left, new Vec2i(uX - 5, window.y() + 32));
        render.DrawQuad2D(game_ui_monster_hp_border_right, new Vec2i(uX + bar_length, window.y() + 32));
    }

    //----- (0043B3E0) --------------------------------------------------------
    public int _43B3E0_CalcDamage(ActorAbility dmgSource) {
        int damageDiceRolls;
        int damageDiceSides;
        int damageBonus;
        int spellPower = 0;

        switch (dmgSource) {
            case ABILITY_ATTACK1 -> {
                if (this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active())
                    spellPower = this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).power;
                if (this.buffs.get(ACTOR_BUFF_HEROISM).Active()
                        && this.buffs.get(ACTOR_BUFF_HEROISM).power > spellPower)
                    spellPower = this.buffs.get(ACTOR_BUFF_HEROISM).power;
                if (this.buffs.get(ACTOR_BUFF_HAMMERHANDS).Active())
                    spellPower += this.buffs.get(ACTOR_BUFF_HAMMERHANDS).power;
                damageDiceRolls = this.monsterInfo.attack1DamageDiceRolls;
                damageDiceSides = this.monsterInfo.attack1DamageDiceSides;
                damageBonus = this.monsterInfo.attack1DamageBonus;
            }
            case ABILITY_ATTACK2 -> {
                damageDiceRolls = this.monsterInfo.attack2DamageDiceRolls;
                damageDiceSides = this.monsterInfo.attack2DamageDiceSides;
                damageBonus = this.monsterInfo.attack2DamageBonus;
            }
            case ABILITY_SPELL1 -> {
                CombinedSkillValue skill = this.monsterInfo.spell1SkillMastery;
                return CalcSpellDamage(this.monsterInfo.spell1Id, skill.level(), skill.mastery(), 0);
            }
            case ABILITY_SPELL2 -> {
                CombinedSkillValue skill = this.monsterInfo.spell2SkillMastery;
                return CalcSpellDamage(this.monsterInfo.spell2Id, skill.level(), skill.mastery(), 0);
            }
            default -> {
                return 0;
            }
        }

        int damage = 0;
        for (int i = 0; i < damageDiceRolls; i++)
            damage += EngineRandom.grng.random(damageDiceSides) + 1;

        return damage + damageBonus + spellPower;
    }

    //----- (0043AE80) --------------------------------------------------------
    public static void AddOnDamageOverlay(int uActorID, int overlayType, int damage) {
        Pid actorPID = new Pid(ObjectType.OBJECT_Actor, uActorID);
        switch (overlayType) {
            case 1, 2, 3, 4 -> {
                if (damage != 0)
                    pActiveOverlayList._4418B6(903 + overlayType, actorPID, new Duration(),
                            (int) (sub_43AE12(damage) * 65536.0), (short) 0);
            }
            case 5 -> pActiveOverlayList._4418B6(901, actorPID, new Duration(), 0, (short) 0);
            case 6 -> pActiveOverlayList._4418B6(902, actorPID, new Duration(), 0, (short) 0);
            case 7 -> pActiveOverlayList._4418B6(903, actorPID, new Duration(), 0, (short) 0);
            case 8 -> pActiveOverlayList._4418B6(900, actorPID, new Duration(), 0, (short) 0);
            case 9 -> pActiveOverlayList._4418B6(909, actorPID, new Duration(), 0, (short) 0);
            case 10 -> pActiveOverlayList._4418B6(908, actorPID, new Duration(), 0, (short) 0);
            default -> {}
        }
    }

    //----- (004BBF61) --------------------------------------------------------
    public static void Arena_summon_actor(MonsterId monster_id, Vec3f pos) {
        Actor actor = AllocateActor();
        if (actor == null)
            return;

        int v16 = 0;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            v16 = pIndoor.GetSector(pos);

        actor.hp = (short) pMonsterStats.infos.get(monster_id).hp;
        actor.monsterInfo = pMonsterStats.infos.get(monster_id).copy();
        actor.monsterId = monster_id;
        actor.radius = pMonsterTable.monsters.get(monster_id).monsterRadius;
        actor.height = pMonsterTable.monsters.get(monster_id).monsterHeight;
        actor.moveSpeed = pMonsterTable.monsters.get(monster_id).movementSpeed;
        actor.initialPosition = pos;
        actor.pos = pos;
        actor.attributes = actor.attributes.with(ACTOR_AGGRESSOR);
        actor.monsterInfo.treasureType = RandomItemType.RANDOM_ITEM_ANY;
        actor.monsterInfo.treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;
        actor.monsterInfo.goldDiceSides = 0;
        actor.monsterInfo.goldDiceRolls = 0;
        actor.monsterInfo.treasureDropChance = 0;
        actor.tetherDistance = 256;
        actor.hostilityGroup = monsterTypeForMonsterId(actor.monsterInfo.id);
        actor.sectorId = v16;
        actor.group = 1;
        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
        actor.PrepareSprites(0);
    }

    //----- (00439474) --------------------------------------------------------
    public static int DamageMonsterFromParty(Pid a1, int uActorID_Monster, Vec3f pVelocity) {
        SpriteObject projectileSprite = null;
        int skillLevel = 0;
        boolean IsAdditionalDamagePossible = false;
        int v61 = 0;
        int uDamageAmount = 0;
        DamageType attackElement;

        if (a1.type() == ObjectType.OBJECT_Sprite) {
            projectileSprite = pSpriteObjects.get(a1.id());
            v61 = projectileSprite.field_60_distance_related_prolly_lod;
            a1 = projectileSprite.spell_caster_pid;
        }
        if (a1.type() != ObjectType.OBJECT_Character)
            return 0;

        assert a1.id() < 4;
        OeCharacter character = pParty.pCharacters[a1.id()];
        Actor pMonster = pActors.get(uActorID_Monster);
        if (pMonster.IsNotAlive())
            return 0;

        pMonster.attributes = pMonster.attributes.with(ACTOR_NEARBY).with(ACTOR_ACTIVE);
        if (pMonster.aiState == AIState.Fleeing)
            pMonster.attributes = pMonster.attributes.with(ACTOR_FLEEING);
        boolean hit_will_stun = false;
        boolean hit_will_paralyze = false;
        boolean hit_will_halve_armor = false;
        if (projectileSprite == null) {
            IsAdditionalDamagePossible = true;
            InventoryEntry mainHandItem = character.inventory.functionalEntry(ItemSlot.ITEM_SLOT_MAIN_HAND);
            if (mainHandItem.isValid()) {
                Skill main_hand_skill = mainHandItem.get().skill();
                Mastery main_hand_mastery = character.getSkillValue(main_hand_skill).mastery();
                switch (main_hand_skill) {
                    case SKILL_STAFF -> {
                        if (main_hand_mastery.value() >= Mastery.MASTERY_MASTER.value()
                                && grng.random(100) < character.getActualSkillValue(Skill.SKILL_STAFF).level())
                            hit_will_stun = true;
                    }
                    case SKILL_MACE -> {
                        if (main_hand_mastery.value() >= Mastery.MASTERY_MASTER.value()
                                && grng.random(100) < character.getActualSkillValue(Skill.SKILL_MACE).level())
                            hit_will_stun = true;
                        if (main_hand_mastery.value() >= Mastery.MASTERY_GRANDMASTER.value()
                                && grng.random(100) < character.getActualSkillValue(Skill.SKILL_MACE).level())
                            hit_will_paralyze = true;
                    }
                    case SKILL_AXE -> {
                        if (main_hand_mastery.value() >= Mastery.MASTERY_GRANDMASTER.value()
                                // GrayFace's rate: skill 60 always procs.
                                && grng.random(60) < character.getActualSkillValue(Skill.SKILL_AXE).level())
                            hit_will_halve_armor = true;
                    }
                    default -> {}
                }
            }
            attackElement = DamageType.DAMAGE_PHYSICAL;
            uDamageAmount = character.CalculateMeleeDamageTo(false, false, pMonster.monsterInfo.id);
            if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                return 0;
            }
        } else {
            v61 = projectileSprite.field_60_distance_related_prolly_lod;
            if (projectileSprite.uSpellID != SpellId.SPELL_DARK_SOULDRINKER) {
                int d1 = (int) (pParty.pos.x() - projectileSprite.vPosition.x());
                int d2 = (int) (pParty.pos.y() - projectileSprite.vPosition.y());
                int d3 = (int) (pParty.pos.z() - projectileSprite.vPosition.z());
                v61 = new Vec3i(d1, d2, d3).length();

                if (v61 >= 5120 && !pMonster.attributes.has(ACTOR_FULL_AI_STATE)) {
                    return 0;
                } else if (v61 >= 2560) {
                    v61 = 2;
                } else {
                    v61 = 1;
                }
            }

            switch (projectileSprite.uSpellID) {
                case SPELL_BLASTER_PROJECTILE -> {
                    // TODO: should be changed to GetActual* equivalents?
                    v61 = 1;
                    if (character.getSkillValue(Skill.SKILL_BLASTER).mastery().value()
                            >= Mastery.MASTERY_MASTER.value())
                        skillLevel = character.getSkillValue(Skill.SKILL_BLASTER).level();
                    attackElement = DamageType.DAMAGE_PHYSICAL;
                    uDamageAmount = character.CalculateMeleeDamageTo(true, true, MonsterId.MONSTER_INVALID);
                    if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                        character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                        return 0;
                    }
                }
                case SPELL_101 -> {
                    attackElement = DamageType.DAMAGE_FIRE;
                    uDamageAmount = character.CalculateRangedDamageTo(MonsterId.MONSTER_INVALID);
                    if (pMonster.buffs.get(ACTOR_BUFF_SHIELD).Active())
                        uDamageAmount >>= 1;
                    IsAdditionalDamagePossible = true;
                    if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                        character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                        return 0;
                    }
                }
                case SPELL_EARTH_BLADES -> {
                    skillLevel = 5 * projectileSprite.spell_level;
                    attackElement = pSpellStats.pInfos.get(SpellId.SPELL_EARTH_BLADES).damageType;
                    uDamageAmount = CalcSpellDamage(SpellId.SPELL_EARTH_BLADES, projectileSprite.spell_level,
                            projectileSprite.spell_skill, pMonster.hp);
                    if (pMonster.buffs.get(ACTOR_BUFF_SHIELD).Active())
                        uDamageAmount >>= 1;
                    IsAdditionalDamagePossible = false;
                    if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                        character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                        return 0;
                    }
                }
                case SPELL_EARTH_STUN -> {
                    uDamageAmount = 0;
                    attackElement = DamageType.DAMAGE_PHYSICAL;
                    hit_will_stun = true;
                    if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                        character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                        return 0;
                    }
                }
                case SPELL_BOW_ARROW -> {
                    attackElement = DamageType.DAMAGE_PHYSICAL;
                    uDamageAmount = character.CalculateRangedDamageTo(pMonster.monsterId);
                    if (pMonster.buffs.get(ACTOR_BUFF_SHIELD).Active())
                        uDamageAmount /= 2;
                    IsAdditionalDamagePossible = true;
                    if (projectileSprite.containing_item.itemId != ItemId.ITEM_NULL
                            && projectileSprite.containing_item.specialEnchantment
                                    == ItemEnchantment.ITEM_ENCHANTMENT_OF_CARNAGE) {
                        attackElement = DamageType.DAMAGE_FIRE;
                    } else if (!character.characterHitOrMiss(pMonster, v61, skillLevel)) {
                        character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
                        return 0;
                    }
                }
                default -> {
                    attackElement = pSpellStats.pInfos.get(projectileSprite.uSpellID).damageType;
                    IsAdditionalDamagePossible = false;
                    uDamageAmount = CalcSpellDamage(projectileSprite.uSpellID, projectileSprite.spell_level,
                            projectileSprite.spell_skill, pMonster.hp);
                }
            }
        }

        if (character.IsWeak())
            uDamageAmount /= 2;
        if (pMonster.buffs.get(ACTOR_BUFF_STONED).Active())
            uDamageAmount = 0;
        v61 = pMonster.CalcMagicalDamageToActor(attackElement, uDamageAmount);
        if (projectileSprite == null && character.IsUnarmed()
                && character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_HAMMERHANDS).Active()) {
            v61 += pMonster.CalcMagicalDamageToActor(DamageType.DAMAGE_BODY,
                    character.pCharacterBuffs.get(CharacterBuff.CHARACTER_BUFF_HAMMERHANDS).power);
        }
        uDamageAmount = v61;
        if (IsAdditionalDamagePossible) {
            if (projectileSprite != null) {
                Item.AdditionalDamage additional =
                        projectileSprite.containing_item._439DF3_get_additional_damage();
                attackElement = additional.damageType();
                if (additional.vampiyr() && pMonster.hp > 0)
                    lifeSteal(character, v61);
                uDamageAmount += pMonster.CalcMagicalDamageToActor(attackElement, additional.damage());
            } else {
                for (ItemSlot i : new ItemSlot[] {ItemSlot.ITEM_SLOT_OFF_HAND, ItemSlot.ITEM_SLOT_MAIN_HAND}) {
                    InventoryEntry item = character.inventory.functionalEntry(i);
                    if (item.isValid()) {
                        Item.AdditionalDamage additional = item.get()._439DF3_get_additional_damage();
                        attackElement = additional.damageType();
                        if (additional.vampiyr() && pMonster.hp > 0)
                            lifeSteal(character, v61);
                        uDamageAmount += pMonster.CalcMagicalDamageToActor(attackElement, additional.damage());
                    }
                }
            }
        }
        pMonster.hp = (short) (pMonster.hp - uDamageAmount);
        if (uDamageAmount == 0 && !hit_will_stun) {
            character.playReaction(SpeechId.SPEECH_ATTACK_MISS);
            return 0;
        }
        if (pMonster.hp > 0) {
            AI_Pain(uActorID_Monster, a1, 0);
            AggroSurroundingPeasants(uActorID_Monster, 1);
            if (engine.config.settings.ShowHits.value()) {
                if (projectileSprite != null) {
                    engine._statusBar.setEvent(LstrId.LSTR_S_SHOOTS_S_FOR_LU_POINTS, character.name,
                            pMonster.GetDisplayName(), uDamageAmount);
                } else {
                    engine._statusBar.setEvent(LstrId.LSTR_S_HITS_S_FOR_LU_DAMAGE, character.name,
                            pMonster.GetDisplayName(), uDamageAmount);
                }
            }
        } else {
            Die(uActorID_Monster);
            ApplyFineForKillingPeasant(uActorID_Monster);
            AggroSurroundingPeasants(uActorID_Monster, 1);
            if (pMonster.monsterInfo.exp != 0)
                pParty.GivePartyExp((int) pMonsterStats.infos.get(pMonster.monsterInfo.id).exp);
            SpeechId speech = SpeechId.SPEECH_ATTACK_HIT;
            if (vrng.random(100) < 20)
                speech = pMonster.monsterInfo.hp >= 100
                        ? SpeechId.SPEECH_KILL_STRONG_ENEMY
                        : SpeechId.SPEECH_KILL_WEAK_ENEMY;
            character.playReaction(speech);
            if (engine.config.settings.ShowHits.value())
                engine._statusBar.setEvent(LstrId.LSTR_S_INFLICTS_LU_POINTS_KILLING_S, character.name,
                        uDamageAmount, pMonster.GetDisplayName());
        }
        if (pMonster.buffs.get(ACTOR_BUFF_PAIN_REFLECTION).Active() && uDamageAmount != 0)
            character.receiveDamage(uDamageAmount, attackElement);
        int knockbackValue = 20 * v61 / (int) pMonster.monsterInfo.hp;
        if ((character.GetSpecialItemBonus(ItemEnchantment.ITEM_ENCHANTMENT_OF_FORCE) != 0 || hit_will_stun)
                && pMonster.DoesDmgTypeDoDamage(DamageType.DAMAGE_EARTH)) {
            Duration extraRecoveryTime = Duration.fromTicks(20);
            knockbackValue = 10;
            if (!pParty.bTurnBasedModeOn)
                extraRecoveryTime = Duration.fromTicks(20).times(debug_combat_recovery_mul * flt_debugrecmod3);
            pMonster.monsterInfo.recoveryTime = pMonster.monsterInfo.recoveryTime.plus(extraRecoveryTime);
            if (engine.config.settings.ShowHits.value())
                engine._statusBar.setEvent(LstrId.LSTR_S_STUNS_S, character.name, pMonster.GetDisplayName());
        }
        if (hit_will_paralyze && pMonster.CanAct() && pMonster.DoesDmgTypeDoDamage(DamageType.DAMAGE_EARTH)) {
            CombinedSkillValue maceSkill = character.getActualSkillValue(Skill.SKILL_MACE);
            pMonster.buffs.get(ACTOR_BUFF_PARALYZED).Apply(
                    pParty.GetPlayingTime().plus(Duration.fromMinutes(maceSkill.level())), maceSkill.mastery(), 0, 0,
                    -1);
            if (engine.config.settings.ShowHits.value())
                engine._statusBar.setEvent(LstrId.LSTR_S_PARALYZES_S, character.name, pMonster.GetDisplayName());
        }
        if (hit_will_halve_armor && pMonster.CanBeDamaged()
                && pMonster.DoesDmgTypeDoDamage(DamageType.DAMAGE_PHYSICAL)) {
            CombinedSkillValue axeSkill = character.getActualSkillValue(Skill.SKILL_AXE);
            pMonster.buffs.get(ACTOR_BUFF_HALVED_ARMOR).Apply(
                    pParty.GetPlayingTime().plus(Duration.fromMinutes(axeSkill.level())), axeSkill.mastery(), 0, 0,
                    -1);
            if (engine.config.settings.ShowHits.value())
                engine._statusBar.setEvent(LstrId.LSTR_S_HALVES_ARMOR_OF_S, character.name, pMonster.GetDisplayName());
        }
        if (knockbackValue > 10)
            knockbackValue = 10;
        if (supertypeForMonsterId(pMonster.monsterInfo.id) != MonsterSupertype.MONSTER_SUPERTYPE_TREANT)
            pMonster.velocity = pVelocity.times(50 * knockbackValue);
        AddOnDamageOverlay(uActorID_Monster, 1, v61);

        return uDamageAmount;
    }

    private static void lifeSteal(OeCharacter character, int damage) {
        character.health += damage / 5;
        if (character.health > character.GetMaxHealth())
            character.health = character.GetMaxHealth();
    }

    //----- (004014E6) --------------------------------------------------------
    public static void MakeActorAIList_ODM() {
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_ALERT_RED_OR_YELLOW);

        List<ActorDistance> activeActorsDistances = new ArrayList<>(); // pair<id, distance>

        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            actor.ResetFullAiState();
            if (!actor.CanAct()) {
                actor.ResetActive();
                continue;
            }

            int distance = Math.max(partyDistance(actor) - actor.radius, 0);

            if (distance < 5632) {
                actor.ResetHostile();
                if (actor.ActorEnemy() || actor.GetActorsRelation(null) != MonsterHostility.HOSTILITY_FRIENDLY) {
                    actor.attributes = actor.attributes.with(ACTOR_HOSTILE);
                    if (distance < 5120)
                        pParty.SetYellowAlert();
                    if (distance < 307)
                        pParty.SetRedAlert();
                }
                actor.attributes = actor.attributes.with(ACTOR_ACTIVE);
                activeActorsDistances.add(new ActorDistance(i, distance));
            } else {
                actor.ResetActive();
            }
        }

        // sort active actors by distance
        activeActorsDistances.sort(Comparator.comparingInt(ActorDistance::distance));

        takeFullAiActors(activeActorsDistances);
    }

    private record ActorDistance(int id, int distance) {}

    /** Gives full AI to the first actors of the list, up to the {@code max_active_ai_actors} limit. */
    private static void takeFullAiActors(List<ActorDistance> distances) {
        int limit = engine.config.gameplay.MaxActiveAIActors.value();
        for (int i = 0; i < distances.size() && i < limit; ++i) {
            set(ai_near_actors_ids, i, distances.get(i).id(), 0);
            Actor actor = pActors.get(distances.get(i).id());
            actor.attributes = actor.attributes.with(ACTOR_FULL_AI_STATE);
        }

        ai_arrays_size = Math.min(limit, distances.size());
    }

    private static <T> void set(List<T> list, int index, T value, T padding) {
        while (list.size() <= index)
            list.add(padding);
        list.set(index, value);
    }

    //----- (004016FA) --------------------------------------------------------
    public static int MakeActorAIList_BLV() {
        List<ActorDistance> activeActorsDistances = new ArrayList<>(); // pair<id, distance>
        List<Integer> pickedActorIds = new ArrayList<>();

        // reset party alert level
        pParty.uFlags = pParty.uFlags.without(PartyFlag.PARTY_FLAG_ALERT_RED_OR_YELLOW);

        // find actors that are in range and can act
        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            actor.ResetFullAiState();
            if (!actor.CanAct()) {
                actor.ResetActive();
                continue;
            }

            int distance = Math.max(partyDistance(actor) - actor.radius, 0);

            // actor is in range
            if (distance < 10240) {
                actor.ResetHostile();
                if (actor.ActorEnemy() || actor.GetActorsRelation(null) != MonsterHostility.HOSTILITY_FRIENDLY) {
                    actor.attributes = actor.attributes.with(ACTOR_HOSTILE);
                    if (!pParty.GetRedAlert() && distance < meleeRange)
                        pParty.SetRedAlert();
                    if (!pParty.GetYellowAlert() && distance < 5120)
                        pParty.SetYellowAlert();
                }
                activeActorsDistances.add(new ActorDistance(i, distance));
            } else {
                actor.ResetActive();
            }
        }

        // sort active actors by distance
        activeActorsDistances.sort(Comparator.comparingInt(ActorDistance::distance));

        // checks nearby actors can detect player and add to list
        for (int i = 0; i < activeActorsDistances.size(); i++) {
            int actorID = activeActorsDistances.get(i).id();
            if (pActors.get(actorID).ActorNearby() || Detect_Between_Objects(
                    new Pid(ObjectType.OBJECT_Actor, actorID), new Pid(ObjectType.OBJECT_Character, 0))) {
                Actor actor = pActors.get(actorID);
                actor.attributes = actor.attributes.with(ACTOR_NEARBY);
                pickedActorIds.add(actorID);
                if (pickedActorIds.size() >= 30)
                    break;
            }
        }

        // add any actors than can act and are in the same sector
        for (int i = 0; i < pActors.size(); ++i) {
            if (pActors.get(i).CanAct() && pActors.get(i).sectorId == pBLVRenderParams.uPartySectorID) {
                if (!pickedActorIds.contains(i)) {
                    pActors.get(i).attributes = pActors.get(i).attributes.with(ACTOR_ACTIVE);
                    pickedActorIds.add(i);
                }
            }
        }

        // add any actors that are active and have previosuly detected the player
        for (ActorDistance actorDistance : activeActorsDistances) {
            int actorID = actorDistance.id();
            Actor actor = pActors.get(actorID);
            if (actor.attributes.hasAny(Flags.of(ACTOR_ACTIVE, ACTOR_NEARBY)) && actor.CanAct()) {
                if (!pickedActorIds.contains(actorID)) {
                    actor.attributes = actor.attributes.with(ACTOR_ACTIVE);
                    pickedActorIds.add(actorID);
                }
            }
        }

        // activate ai state for first x actors from list
        int limit = engine.config.gameplay.MaxActiveAIActors.value();
        for (int i = 0; (i < pickedActorIds.size()) && (i < limit); i++) {
            set(ai_near_actors_ids, i, pickedActorIds.get(i), 0);
            Actor actor = pActors.get(pickedActorIds.get(i));
            actor.attributes = actor.attributes.with(ACTOR_FULL_AI_STATE);
        }

        ai_arrays_size = Math.min(limit, pickedActorIds.size());

        return ai_arrays_size;
    }

    //----- (00401A91) --------------------------------------------------------
    public static void UpdateActorAI() {
        double v42;
        double v43;
        ActorAbility v45;
        Pid target_pid;
        int v81;
        AIDirection a3;
        double radiusMultiplier;

        padAiNearActorTargets();

        // Build AI array
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            MakeActorAIList_ODM();
        } else {
            MakeActorAIList_BLV();
        }

        // Armageddon damage mechanic
        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_INDOOR && pParty.armageddon_timer.isNonZero())
            armageddonProgress();

        // TODO(captainurist): should this be if (!paused)?
        // this is also called in EventProcessor if paused.
        for (Actor actor : pActors)
            actor.updateBuffs(pParty.GetPlayingTime());

        // Turn-based mode: return.
        if (pParty.bTurnBasedModeOn) {
            pTurnEngine.AITurnBasedAction();
            return;
        }

        // this loops over all actors in background ai state
        for (int i = 0; i < pActors.size(); ++i) {
            Actor pActor = pActors.get(i);
            ai_near_actors_targets_pid.set(i, new Pid(ObjectType.OBJECT_Character, 0));

            // Skip actor if: Dead / Removed / Disabled / or in full ai state
            if (pActor.aiState == AIState.Dead || pActor.aiState == AIState.Removed
                    || pActor.aiState == AIState.Disabled || pActor.attributes.has(ACTOR_FULL_AI_STATE))
                continue;

            // Kill actor if HP == 0
            if (pActor.hp == 0 && pActor.aiState != AIState.Dying) {
                Die(i);
            }

            // Kill buffs if expired
            if (pActor.buffs.get(ACTOR_BUFF_CHARM).Active()) {
                pActor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
            }

            // If actor is Paralyzed or Stoned: skip
            if (pActor.buffs.get(ACTOR_BUFF_PARALYZED).Active() || pActor.buffs.get(ACTOR_BUFF_STONED).Active())
                continue;

            // Don't force background actors into Standing while in pain: that would cancel a FORCE recoil after one
            // tick. Out of bounds targets are picked up elsewhere. Vanilla bug: the original AI loop forces Standing on
            // recovering actors here.
            if (pActor.aiState == AIState.InPain)
                continue;

            // Calculate RecoveryTime
            pActor.monsterInfo.recoveryTime = max(pActor.monsterInfo.recoveryTime.minus(gameTimer.dt()),
                    new Duration());

            pActor.currentActionTime = pActor.currentActionTime.plus(gameTimer.dt());
            if (pActor.currentActionTime.compareTo(pActor.currentActionLength) < 0)
                continue;

            if (pActor.aiState == AIState.Dying) {
                pActor.aiState = AIState.Dead;
            } else {
                if (pActor.aiState != AIState.Materializing) {
                    AI_StandOrBored(i, new Pid(ObjectType.OBJECT_Character, 0), Duration.fromTicks(256), null);
                    continue;
                }
                pActor.aiState = AIState.Standing;
            }

            pActor.currentActionTime = new Duration();
            pActor.currentActionLength = new Duration();
            pActor.UpdateAnimation();
        }

        // loops over for the actors in "full" ai state
        for (int v78 = 0; v78 < ai_arrays_size; ++v78) {
            int actor_id = ai_near_actors_ids.get(v78);
            assert actor_id < pActors.size();
            Actor pActor = pActors.get(actor_id);

            Duration v47 = pActor.monsterInfo.recoveryTime.times(flt_debugrecmod3);

            ai_near_actors_targets_pid.set(actor_id, _SelectTarget(actor_id, true));

            if (pActor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_FRIENDLY
                    && !ai_near_actors_targets_pid.get(actor_id).isValid())
                pActor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;

            target_pid = ai_near_actors_targets_pid.get(actor_id);
            Pid actorPid = new Pid(ObjectType.OBJECT_Actor, actor_id);

            if (target_pid.type() == ObjectType.OBJECT_Actor) {
                radiusMultiplier = 0.5;
            } else {
                radiusMultiplier = 1.0;
            }

            // Skip actor if: Dead / Removed / Disabled
            if (pActor.aiState == AIState.Dying || pActor.aiState == AIState.Dead
                    || pActor.aiState == AIState.Removed || pActor.aiState == AIState.Disabled
                    || pActor.aiState == AIState.Materializing)
                continue;

            // Kill actor if HP == 0
            if (pActor.hp == 0)
                Die(actor_id);

            // Kill charm if expired
            if (pActor.buffs.get(ACTOR_BUFF_CHARM).Active()) {
                pActor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
            }

            // If actor is stoned or paralyzed: skip
            if (pActor.buffs.get(ACTOR_BUFF_STONED).Active() || pActor.buffs.get(ACTOR_BUFF_PARALYZED).Active())
                continue;

            // Calculate RecoveryTime
            pActor.monsterInfo.recoveryTime = max(pActor.monsterInfo.recoveryTime.minus(gameTimer.dt()),
                    new Duration());

            pActor.currentActionTime = pActor.currentActionTime.plus(gameTimer.dt());
            if (!pActor.ActorNearby())
                pActor.attributes = pActor.attributes.with(ACTOR_NEARBY);

            a3 = GetDirectionInfo(actorPid, target_pid, 0);
            float uDistance = a3.uDistance;

            // TODO(captainurist): this condition should always be true.
            if (pActor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY
                    || pActor.monsterInfo.recoveryTime.compareTo(new Duration()) > 0
                    || radiusMultiplier * meleeRange < uDistance
                    || pActor.aiState != AIState.Pursuing && pActor.aiState != AIState.Standing
                    && pActor.aiState != AIState.Tethered && pActor.aiState != AIState.Fidgeting
                    && pActor.monsterInfo.attack1MissileType == MonsterProjectile.MONSTER_PROJECTILE_NONE
                    || pActor.aiState != AIState.InPain) {
                if (pActor.currentActionTime.compareTo(pActor.currentActionLength) < 0) {
                    continue;
                } else if (pActor.aiState == AIState.AttackingMelee) {
                    AttackList.pushMeleeAttack(actorPid, pActor.pos.plus(new Vec3f(0, 0, pActor.height / 2)),
                            pActor.special_ability_use_check(actor_id));
                } else if (pActor.aiState == AIState.AttackingRanged1) {
                    AI_RangedAttack(actor_id, a3, pActor.monsterInfo.attack1MissileType, ActorAbility.ABILITY_ATTACK1);
                } else if (pActor.aiState == AIState.AttackingRanged2) {
                    AI_RangedAttack(actor_id, a3, pActor.monsterInfo.attack2MissileType, ActorAbility.ABILITY_ATTACK2);
                } else if (pActor.aiState == AIState.AttackingRanged3) {
                    AI_SpellAttack(actor_id, a3, pActor.monsterInfo.spell1Id, ActorAbility.ABILITY_SPELL1,
                            pActor.monsterInfo.spell1SkillMastery);
                } else if (pActor.aiState == AIState.AttackingRanged4) {
                    AI_SpellAttack(actor_id, a3, pActor.monsterInfo.spell2Id, ActorAbility.ABILITY_SPELL2,
                            pActor.monsterInfo.spell2SkillMastery);
                }
            }

            int distanceToTarget = (int) uDistance;

            MonsterHostility relationToTarget;
            if (pActor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_FRIENDLY) {
                if (target_pid.type() == ObjectType.OBJECT_Actor) {
                    MonsterType thisType = monsterTypeForMonsterId(pActor.monsterInfo.id);
                    MonsterType targetType = monsterTypeForMonsterId(pActors.get(target_pid.id()).monsterInfo.id);
                    relationToTarget = pHostilityTable.relations.get(thisType).get(targetType);
                } else {
                    relationToTarget = MonsterHostility.HOSTILITY_LONG;
                }
                int v38 = 0;
                if (relationToTarget == MonsterHostility.HOSTILITY_SHORT)
                    v38 = 1024;
                else if (relationToTarget == MonsterHostility.HOSTILITY_MEDIUM)
                    v38 = 2560;
                else if (relationToTarget == MonsterHostility.HOSTILITY_LONG)
                    v38 = 5120;
                if (relationToTarget.value() >= MonsterHostility.HOSTILITY_CLOSE.value()
                        && relationToTarget.value() <= MonsterHostility.HOSTILITY_LONG.value()
                        && distanceToTarget < v38
                        || relationToTarget == MonsterHostility.HOSTILITY_CLOSE)
                    pActor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
            }

            // If actor afraid: flee or if out of range random move
            if (pActor.buffs.get(ACTOR_BUFF_AFRAID).Active()) {
                if (distanceToTarget >= 10240) {
                    AI_RandomMove(actor_id, target_pid, 1024, new Duration());
                } else {
                    AI_Flee(actor_id, target_pid, new Duration(), a3);
                }
                continue;
            }

            v81 = 0;
            v45 = null;

            if (pActor.monsterInfo.hostilityType == MonsterHostility.HOSTILITY_LONG && target_pid.isValid()) {
                if (pActor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_WIMP) {
                    if (pActor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                        AI_Stand(actor_id, target_pid, pActor.monsterInfo.recoveryTime.times(flt_debugrecmod3), a3);
                    } else {
                        AI_Flee(actor_id, target_pid, new Duration(), a3);
                        continue;
                    }
                }
                if (!pActor.attributes.has(ACTOR_FLEEING)) {
                    if (pActor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_NORMAL
                            || pActor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_AGGRESSIVE) {
                        v43 = pActor.monsterInfo.aiType == MonsterAiType.MONSTER_AI_NORMAL
                                ? pActor.monsterInfo.hp * 0.2
                                : pActor.monsterInfo.hp * 0.1;
                        v42 = pActor.hp;
                        if (v43 > v42 && distanceToTarget < 10240) {
                            AI_Flee(actor_id, target_pid, new Duration(), a3);
                            continue;
                        }
                    }
                }

                v81 = distanceToTarget - pActor.radius;
                if (target_pid.type() == ObjectType.OBJECT_Actor)
                    v81 -= pActors.get(target_pid.id()).radius;
                if (v81 < 0)
                    v81 = 0;
                // should hostile actors use this to reset ??
                pActor.attributes = pActor.attributes.without(ACTOR_LAST_SPELL_MISSED);
                if (v81 < 5120) {
                    v45 = pActor.special_ability_use_check(actor_id);
                    if (v45 == ActorAbility.ABILITY_ATTACK1) {
                        if (pActor.monsterInfo.attack1MissileType != MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                            if (pActor.monsterInfo.recoveryTime.compareTo(new Duration()) <= 0) {
                                AI_MissileAttack1(actor_id, target_pid, a3);
                            } else if (pActor.monsterInfo.movementType
                                    == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                                AI_Stand(actor_id, target_pid, v47, a3);
                            } else if (radiusMultiplier * meleeRange > v81) {
                                AI_Stand(actor_id, target_pid, v47, a3);
                            } else {
                                AI_Pursue1(actor_id, target_pid, actor_id, v47, a3);
                            }
                        } else {
                            meleeAttackOrPursue(actor_id, target_pid, a3, v81, v47, radiusMultiplier, new Duration());
                        }
                        continue;
                    } else if (v45 == ActorAbility.ABILITY_SPELL1 || v45 == ActorAbility.ABILITY_SPELL2) {
                        SpellId spell = v45 == ActorAbility.ABILITY_SPELL1
                                ? pActor.monsterInfo.spell1Id
                                : pActor.monsterInfo.spell2Id;
                        if (spell != SpellId.SPELL_NONE) {
                            if (pActor.monsterInfo.recoveryTime.compareTo(new Duration()) <= 0) {
                                if (v45 == ActorAbility.ABILITY_SPELL1) {
                                    AI_SpellAttack1(actor_id, target_pid, a3);
                                } else {
                                    AI_SpellAttack2(actor_id, target_pid, a3);
                                }
                            } else if (radiusMultiplier * meleeRange > v81
                                    || pActor.monsterInfo.movementType
                                    == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                                AI_Stand(actor_id, target_pid, v47, a3);
                            } else {
                                AI_Pursue1(actor_id, target_pid, actor_id, v47, a3);
                            }
                        } else {
                            // v45 == ABILITY_ATTACK2
                            meleeAttackOrPursue(actor_id, target_pid, a3, v81, v47, radiusMultiplier,
                                    Duration.fromTicks(256));
                        }
                        continue;
                    }
                }
            }

            if (pActor.monsterInfo.hostilityType != MonsterHostility.HOSTILITY_LONG || !target_pid.isValid()
                    || v81 >= 5120 || v45 != ActorAbility.ABILITY_ATTACK2) {
                switch (pActor.monsterInfo.movementType) {
                    case MONSTER_MOVEMENT_TYPE_SHORT ->
                            AI_RandomMove(actor_id, new Pid(ObjectType.OBJECT_Character, 0), 1024, new Duration());
                    case MONSTER_MOVEMENT_TYPE_MEDIUM ->
                            AI_RandomMove(actor_id, new Pid(ObjectType.OBJECT_Character, 0), 2560, new Duration());
                    case MONSTER_MOVEMENT_TYPE_LONG ->
                            AI_RandomMove(actor_id, new Pid(ObjectType.OBJECT_Character, 0), 5120, new Duration());
                    case MONSTER_MOVEMENT_TYPE_FREE ->
                            AI_RandomMove(actor_id, new Pid(ObjectType.OBJECT_Character, 0), 10240, new Duration());
                    case MONSTER_MOVEMENT_TYPE_STATIONARY -> {
                        a3 = GetDirectionInfo(actorPid, new Pid(ObjectType.OBJECT_Character, 0), 0);
                        AI_Stand(actor_id, new Pid(ObjectType.OBJECT_Character, 0),
                                pActor.monsterInfo.recoveryTime.times(flt_debugrecmod3), a3);
                    }
                    default -> {}
                }
            } else if (pActor.monsterInfo.attack2MissileType == MonsterProjectile.MONSTER_PROJECTILE_NONE) {
                meleeAttackOrPursue(actor_id, target_pid, a3, v81, v47, radiusMultiplier, Duration.fromTicks(256));
            } else if (pActor.monsterInfo.recoveryTime.compareTo(new Duration()) > 0) {
                if (radiusMultiplier * meleeRange > v81
                        || pActor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                    AI_Stand(actor_id, target_pid, v47, a3);
                } else {
                    AI_Pursue1(actor_id, target_pid, actor_id, v47, a3);
                }
            } else {
                AI_MissileAttack2(actor_id, target_pid, a3);
            }
        }
    }

    /** Melee attack, or approach the target if it's out of reach. */
    private static void meleeAttackOrPursue(int actorId, Pid target, AIDirection dir, int distance, Duration standTime,
                                            double radiusMultiplier, Duration pursueTime) {
        Actor actor = pActors.get(actorId);
        if (distance >= radiusMultiplier * meleeRange) {
            if (actor.monsterInfo.movementType == MonsterMovementType.MONSTER_MOVEMENT_TYPE_STATIONARY) {
                AI_Stand(actorId, target, standTime, dir);
            } else if (distance >= 1024) {
                AI_Pursue3(actorId, target, pursueTime, dir);
            } else {
                AI_Pursue2(actorId, target, new Duration(), dir, (int) (radiusMultiplier * meleeRange));
            }
        } else if (actor.monsterInfo.recoveryTime.compareTo(new Duration()) > 0) {
            AI_Stand(actorId, target, standTime, dir);
        } else {
            AI_MeleeAttack(actorId, target, dir);
        }
    }

    private static Duration max(Duration a, Duration b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    private static void padAiNearActorTargets() {
        int size = Math.max(pActors.size(), engine.config.gameplay.MaxActors.value());
        while (ai_near_actors_targets_pid.size() < size)
            ai_near_actors_targets_pid.add(new Pid());
    }

    //----- (00408768) --------------------------------------------------------
    public static void InitializeActors() {
        boolean celestia = engine._currentLoadedMapId == MapId.MAP_CELESTE;
        boolean pit = engine._currentLoadedMapId == MapId.MAP_PIT;
        boolean good = pParty.isPartyGood();
        boolean evil = pParty.isPartyEvil();

        padAiNearActorTargets();
        Collections.fill(ai_near_actors_targets_pid, new Pid());

        for (int i = 0; i < pActors.size(); ++i) {
            Actor actor = pActors.get(i);
            if (actor.CanAct() || actor.aiState == AIState.Disabled) {
                actor.pos = actor.initialPosition;
                actor.hp = (short) actor.monsterInfo.hp;
                if (actor.aiState != AIState.Disabled) {
                    AI_Stand(i, ai_near_actors_targets_pid.get(i), actor.monsterInfo.recoveryTime, null);
                }
            }

            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
            if ((!celestia || good) && (!pit || evil) && actor.IsPeasant()) {
                actor.ResetAggressor();
            }

            actor.ResetHasItem();
            if (actor.attributes.has(ACTOR_UNKNOW9)) {
                _4031C1_update_job_never_gets_called(i, pParty.uCurrentHour, 1);
            }
        }
    }

    /**
     * @param policy                        What {@code param} identifies.
     * @param param                         Group id, monster id or actor id, depending on {@code policy}.
     * @param count                         Number of dead actors required, or 0 if all must be dead.
     * @return                              Whether enough of the matching actors are dead.
     * @offset 0x44665D
     */
    public static boolean isActorKilled(ActorKillCheckPolicy policy, int param, int count) {
        DeadActors actors;

        switch (policy) {
            case KILL_CHECK_ANY -> actors = searchDeadActors();
            case KILL_CHECK_GROUPID -> actors = searchDeadActorsByGroup(param);
            case KILL_CHECK_MONSTERID -> actors = searchDeadActorsByMonsterID(MonsterId.of(param));
            case KILL_CHECK_ACTORID -> actors = searchDeadActorsByID(param);
            default -> {
                return false;
            }
        }

        if (count != 0) {
            return actors.deadActors() >= count;
        } else {
            return actors.totalActors() == actors.deadActors();
        }
    }

    /**
     * @offset 0x408A27
     */
    public static DeadActors searchDeadActors() {
        return searchDeadActorsIf(actor -> true);
    }

    /**
     * @offset 0x408A7E
     */
    public static DeadActors searchDeadActorsByMonsterID(MonsterId monsterID) {
        return searchDeadActorsIf(actor -> actor.monsterInfo.id == monsterID);
    }

    /**
     * @offset 0x408AE7
     */
    public static DeadActors searchDeadActorsByGroup(int group) {
        return searchDeadActorsIf(actor -> actor.group == group);
    }

    /**
     * @offset 0x408B54
     */
    public static DeadActors searchDeadActorsByID(int id) {
        Actor actor = pActors.get(id);
        if (actor.attributes.has(ACTOR_UNKNOW7) != GetAlertStatus())
            return new DeadActors(0, 0);
        return new DeadActors(actor.IsNotAlive() ? 1 : 0, 1);
    }

    private static DeadActors searchDeadActorsIf(Predicate<Actor> matches) {
        int deadActors = 0;
        int totalActors = 0;
        boolean alert = GetAlertStatus();

        for (Actor actor : pActors) {
            if (actor.attributes.has(ACTOR_UNKNOW7) == alert && matches.test(actor)) {
                totalActors++;
                if (actor.IsNotAlive())
                    deadActors++;
            }
        }

        return new DeadActors(deadActors, totalActors);
    }

    //----- (00426A5A) --------------------------------------------------------
    public void LootActor() {
        pParty.placeHeldItemInInventoryOrDrop();
        Item Dst = new Item();
        boolean itemFound = false;
        int foundGold = 0;
        if (!ActorHasItem()) {
            foundGold = grng.randomDice(this.monsterInfo.goldDiceRolls, this.monsterInfo.goldDiceSides);
            if (foundGold != 0)
                pParty.partyFindsGold(foundGold, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
        } else {
            if (this.items[3].isGold()) {
                foundGold = this.items[3].goldAmount;
                this.items[3].Reset();
                if (foundGold != 0)
                    pParty.partyFindsGold(foundGold, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
            }
        }
        if (this.carriedItemId != ItemId.ITEM_NULL) {
            Dst.Reset();
            Dst.itemId = this.carriedItemId;
            Dst.postGenerate(ItemSource.ITEM_SOURCE_MONSTER);

            statusBarItemFound(foundGold, pItemTable.items.get(Dst.itemId).unidentifiedName);

            if (!pParty.addItemToParty(Dst))
                pParty.setHoldingItem(Dst);
            this.carriedItemId = ItemId.ITEM_NULL;
            for (int i = 0; i < 2; i++) {
                if (this.items[i].itemId != ItemId.ITEM_NULL) {
                    if (!pParty.addItemToParty(this.items[i])) {
                        pParty.placeHeldItemInInventoryOrDrop();
                        pParty.setHoldingItem(this.items[i]);
                    }
                    this.items[i].Reset();
                }
            }
            this.Remove();
            return;
        }
        if (this.ActorHasItem()) {
            if (this.items[3].itemId != ItemId.ITEM_NULL) {
                Dst = this.items[3].copy();
                this.items[3].Reset();

                statusBarItemFound(foundGold, pItemTable.items.get(Dst.itemId).unidentifiedName);

                if (!pParty.addItemToParty(Dst))
                    pParty.setHoldingItem(Dst);
                itemFound = true;
            }
        } else {
            if (grng.random(100) < this.monsterInfo.treasureDropChance
                    && this.monsterInfo.treasureLevel != ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID) {
                pItemTable.generateItem(this.monsterInfo.treasureLevel, this.monsterInfo.treasureType, Dst);

                statusBarItemFound(foundGold, pItemTable.items.get(Dst.itemId).unidentifiedName);

                if (!pParty.addItemToParty(Dst))
                    pParty.setHoldingItem(Dst);
                itemFound = true;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (this.items[i].itemId != ItemId.ITEM_NULL) {
                if (!pParty.addItemToParty(this.items[i])) {
                    pParty.placeHeldItemInInventoryOrDrop();
                    pParty.setHoldingItem(this.items[i]);
                    itemFound = true;
                }
                this.items[i].Reset();
            }
        }
        if (!itemFound || grng.random(100) < 90) // for repeatedly get gold and item
            this.Remove();
    }

    private static void statusBarItemFound(int gold, String itemName) {
        if (gold != 0) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_FOUND_D_GOLD_AND_AN_ITEM_S, gold, itemName);
        } else {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_FOUND_AN_ITEM_S, itemName);
        }
    }

    //----- (00427102) --------------------------------------------------------
    public boolean _427102_IsOkToCastSpell(SpellId spell) {
        return switch (spell) {
            // TODO(pskelton): Only cure below half health?
            case SPELL_BODY_POWER_CURE -> Integer.toUnsignedLong(this.hp) < this.monsterInfo.hp;
            case SPELL_LIGHT_DISPEL_MAGIC -> anyPartyBuffActive();
            case SPELL_LIGHT_DAY_OF_PROTECTION -> !this.buffs.get(ACTOR_BUFF_DAY_OF_PROTECTION).Active();
            case SPELL_LIGHT_HOUR_OF_POWER -> !this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active();
            case SPELL_DARK_PAIN_REFLECTION -> !this.buffs.get(ACTOR_BUFF_PAIN_REFLECTION).Active();
            case SPELL_BODY_HAMMERHANDS -> !this.buffs.get(ACTOR_BUFF_HAMMERHANDS).Active();
            case SPELL_FIRE_HASTE -> !this.buffs.get(ACTOR_BUFF_HASTE).Active();
            case SPELL_AIR_SHIELD -> !this.buffs.get(ACTOR_BUFF_SHIELD).Active();
            case SPELL_EARTH_STONESKIN -> !this.buffs.get(ACTOR_BUFF_STONESKIN).Active();
            case SPELL_SPIRIT_BLESS -> !this.buffs.get(ACTOR_BUFF_BLESS).Active();
            case SPELL_SPIRIT_FATE -> !this.buffs.get(ACTOR_BUFF_FATE).Active();
            case SPELL_SPIRIT_HEROISM -> !this.buffs.get(ACTOR_BUFF_HEROISM).Active();
            case SPELL_NONE -> false;
            default -> true;
        };
    }

    private static boolean anyPartyBuffActive() {
        for (SpellBuff buff : pParty.pPartyBuffs)
            if (buff.Active())
                return true;
        for (OeCharacter character : pParty.pCharacters)
            for (SpellBuff buff : character.pCharacterBuffs)
                if (buff.Active())
                    return true;
        return false;
    }

    //----- (0042FB5C) --------------------------------------------------------
    /** Whether the monster should play its attack animation when casting {@code spell}. */
    private static boolean ShouldMonsterPlayAttackAnim(SpellId spell) {
        return switch (spell) {
            case SPELL_FIRE_HASTE, SPELL_AIR_SHIELD, SPELL_EARTH_STONESKIN, SPELL_SPIRIT_BLESS, SPELL_SPIRIT_FATE,
                    SPELL_SPIRIT_HEROISM, SPELL_BODY_HAMMERHANDS, SPELL_BODY_POWER_CURE, SPELL_LIGHT_DISPEL_MAGIC,
                    SPELL_LIGHT_DAY_OF_PROTECTION, SPELL_LIGHT_HOUR_OF_POWER, SPELL_DARK_PAIN_REFLECTION -> false;
            default -> true;
        };
    }

    //----- (0042704B) --------------------------------------------------------
    public ActorAbility special_ability_use_check(int a2) {
        if (this.monsterInfo.specialAbilityType == MonsterSpecialAbility.MONSTER_SPECIAL_ABILITY_SUMMON
                && this.monsterInfo.specialAbilityDamageDiceBonus < 3 && EngineRandom.grng.random(100) < 5)
            this.SummonMinion(a2);

        boolean okToCastSpell1 = this._427102_IsOkToCastSpell(this.monsterInfo.spell1Id);
        boolean okToCastSpell2 = this._427102_IsOkToCastSpell(this.monsterInfo.spell2Id);
        if (okToCastSpell1 && this.monsterInfo.spell1UseChance != 0
                && EngineRandom.grng.random(100) < this.monsterInfo.spell1UseChance)
            return ActorAbility.ABILITY_SPELL1;
        if (okToCastSpell2 && this.monsterInfo.spell2UseChance != 0
                && EngineRandom.grng.random(100) < this.monsterInfo.spell2UseChance)
            return ActorAbility.ABILITY_SPELL2;
        if (this.monsterInfo.attack2Chance != 0 && EngineRandom.grng.random(100) < this.monsterInfo.attack2Chance)
            return ActorAbility.ABILITY_ATTACK2;
        return ActorAbility.ABILITY_ATTACK1;
    }

    //----- (004273BB) --------------------------------------------------------
    public boolean _4273BB_DoesHitOtherActor(Actor defender, int a3, int a4) {
        int v6 = (int) defender.monsterInfo.ac;
        int v7 = 0;
        int a2a = 0;
        if (defender.buffs.get(ACTOR_BUFF_HALVED_ARMOR).Active())
            v6 /= 2;
        if (defender.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active())
            v7 = defender.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).power;
        if (defender.buffs.get(ACTOR_BUFF_STONESKIN).Active()
                && defender.buffs.get(ACTOR_BUFF_STONESKIN).power > v7)
            v7 = defender.buffs.get(ACTOR_BUFF_STONESKIN).power;
        int armorSum = v7 + v6;
        if (this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active())
            a2a = this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).power;
        if (this.buffs.get(ACTOR_BUFF_BLESS).Active()
                && this.buffs.get(ACTOR_BUFF_BLESS).power > a2a)
            a2a = this.buffs.get(ACTOR_BUFF_BLESS).power;
        if (this.buffs.get(ACTOR_BUFF_FATE).Active()) {
            a2a += this.buffs.get(ACTOR_BUFF_FATE).power;
            this.buffs.get(ACTOR_BUFF_FATE).Reset();
        }
        return EngineRandom.grng.random(armorSum + 2 * this.monsterInfo.level + 10) + a2a + 1
                > armorSum + 5;
    }

    //----- (004274AD) --------------------------------------------------------
    public boolean ActorHitOrMiss(OeCharacter pPlayer) {
        int v3 = 0;
        if (this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active())
            v3 = this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).power;
        if (this.buffs.get(ACTOR_BUFF_BLESS).Active() && this.buffs.get(ACTOR_BUFF_BLESS).power > v3)
            v3 = this.buffs.get(ACTOR_BUFF_BLESS).power;
        if (this.buffs.get(ACTOR_BUFF_FATE).Active()) {
            v3 += this.buffs.get(ACTOR_BUFF_FATE).power;
            this.buffs.get(ACTOR_BUFF_FATE).Reset();
        }
        int v4 = pPlayer.GetActualAC() + 2 * this.monsterInfo.level + 10;
        int v5 = grng.random(v4) + 1;
        return v3 + v5 > pPlayer.GetActualAC() + 5;
    }

    //----- (0042756B) --------------------------------------------------------
    public int CalcMagicalDamageToActor(DamageType dmgType, int incomingDmg) {
        int v4 = 0;
        int v5 = 0;
        int v6;
        if (this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).Active())
            v5 = this.buffs.get(ACTOR_BUFF_HOUR_OF_POWER).power;
        switch (dmgType) {
            case DAMAGE_FIRE -> {
                v6 = this.monsterInfo.resFire;
                v4 = v5;
            }
            case DAMAGE_AIR -> {
                v6 = this.monsterInfo.resAir;
                v4 = v5;
            }
            case DAMAGE_WATER -> {
                v6 = this.monsterInfo.resWater;
                v4 = v5;
            }
            case DAMAGE_EARTH -> {
                v6 = this.monsterInfo.resEarth;
                v4 = v5;
            }
            case DAMAGE_PHYSICAL -> v6 = this.monsterInfo.resPhysical;
            case DAMAGE_SPIRIT -> v6 = this.monsterInfo.resSpirit;
            case DAMAGE_MIND -> {
                v6 = this.monsterInfo.resMind;
                v4 = v5;
            }
            case DAMAGE_BODY -> {
                v6 = this.monsterInfo.resBody;
                v4 = v5;
            }
            case DAMAGE_LIGHT -> v6 = this.monsterInfo.resLight;
            case DAMAGE_DARK -> v6 = this.monsterInfo.resDark;
            default -> v6 = 0;
        }
        if (v6 < 200) {
            int v8 = v4 + v6 + 30;
            for (int i = 0; i < 4; i++) {
                if (EngineRandom.grng.random(v8) < 30)
                    break;
                incomingDmg /= 2;
            }
            return incomingDmg;
        } else {
            return 0;
        }
    }

    //----- (00427662) --------------------------------------------------------
    public boolean DoesDmgTypeDoDamage(DamageType uType) {
        int resist;

        switch (uType) {
            case DAMAGE_FIRE -> resist = this.monsterInfo.resFire;
            case DAMAGE_AIR -> resist = this.monsterInfo.resAir;
            case DAMAGE_WATER -> resist = this.monsterInfo.resWater;
            case DAMAGE_EARTH -> resist = this.monsterInfo.resEarth;
            case DAMAGE_PHYSICAL -> resist = this.monsterInfo.resPhysical;
            case DAMAGE_SPIRIT -> resist = this.monsterInfo.resSpirit;
            case DAMAGE_MIND -> resist = this.monsterInfo.resMind;
            case DAMAGE_BODY -> resist = this.monsterInfo.resBody;
            case DAMAGE_LIGHT -> resist = this.monsterInfo.resLight;
            case DAMAGE_DARK -> resist = this.monsterInfo.resDark;
            default -> {
                return true;
            }
        }
        if (resist < 200) {
            return EngineRandom.grng.random((this.monsterInfo.level >> 2) + resist + 30) < 30;
        } else {
            return false;
        }
    }

    //----- (0042F4DA) --------------------------------------------------------
    public static boolean CheckActors_proximity() {
        int distance = 5120;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            distance = 2560;

        for (Actor actor : pActors) {
            if (partyDistance(actor) < distance && actor.aiState != AIState.Dead && actor.aiState != AIState.Dying
                    && actor.aiState != AIState.Removed && actor.aiState != AIState.Disabled
                    && actor.aiState != AIState.Materializing
                    && (actor.ActorEnemy() || actor.GetActorsRelation(null) != MonsterHostility.HOSTILITY_FRIENDLY))
                return true;
        }
        return false;
    }

    /** Distance from the party to the actor, computed on the integer parts of the coordinate differences. */
    private static int partyDistance(Actor actor) {
        int delta_x = (int) (pParty.pos.x() - actor.pos.x());
        int delta_y = (int) (pParty.pos.y() - actor.pos.y());
        int delta_z = (int) (pParty.pos.z() - actor.pos.z());
        return new Vec3i(delta_x, delta_y, delta_z).length();
    }

    /**
     * @offset 0x448518
     */
    public static void npcSetItem(int npc, ItemId item, int a3) {
        for (int i = 0; i < pActors.size(); i++)
            if (pActors.get(i).npcId == npc)
                giveItem(i, item, a3);
    }

    /**
     * @offset 0x448A98
     */
    public static void toggleActorGroupFlag(int uGroupID, ActorAttribute uFlag, boolean bValue) {
        if (uGroupID != 0) {
            if (bValue) {
                for (Actor actor : pActors) {
                    if (actor.group == uGroupID) {
                        actor.attributes = actor.attributes.with(uFlag);
                        if (uFlag == ACTOR_UNKNOW11) {
                            actor.aiState = AIState.Disabled;
                            actor.UpdateAnimation();
                        }
                    }
                }
            } else {
                for (Actor actor : pActors) {
                    if (actor.group == uGroupID) {
                        if (uFlag == ACTOR_UNKNOW11 && actor.aiState != AIState.Dead
                                && actor.aiState != AIState.Dying && actor.aiState != AIState.Removed)
                            actor.aiState = AIState.Standing;
                        actor.attributes = actor.attributes.without(uFlag);
                    }
                }
            }
        }
    }

    //----- (004070EF) --------------------------------------------------------
    public static boolean Detect_Between_Objects(Pid uObjID, Pid uObj2ID) {
        // get object 1 info
        int obj1_pid = uObjID.id();
        int obj1_sector;
        Vec3f pos1;

        switch (uObjID.type()) {
            case OBJECT_Decoration -> {
                pos1 = pLevelDecorations.get(obj1_pid).vPosition;
                obj1_sector = pIndoor.GetSector(pos1);
            }
            case OBJECT_Actor -> {
                Actor actor = pActors.get(obj1_pid);
                pos1 = actor.pos.plus(new Vec3f(0, 0, (float) (actor.height * 0.69999999)));
                obj1_sector = actor.sectorId;
            }
            case OBJECT_Sprite -> {
                pos1 = pSpriteObjects.get(obj1_pid).vPosition;
                obj1_sector = pSpriteObjects.get(obj1_pid).uSectorID;
            }
            default -> {
                return false;
            }
        }

        // get object 2 info
        int obj2_pid = uObj2ID.id();
        int obj2_sector;
        Vec3f pos2;

        switch (uObj2ID.type()) {
            case OBJECT_Decoration -> {
                pos2 = pLevelDecorations.get(obj2_pid).vPosition;
                obj2_sector = pIndoor.GetSector(pos2);
            }
            case OBJECT_Character -> {
                pos2 = pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel));
                obj2_sector = pBLVRenderParams.uPartyEyeSectorID;
            }
            case OBJECT_Actor -> {
                Actor actor = pActors.get(obj2_pid);
                pos2 = actor.pos.plus(new Vec3f(0, 0, (float) (actor.height * 0.69999999)));
                obj2_sector = actor.sectorId;
            }
            case OBJECT_Sprite -> {
                pos2 = pSpriteObjects.get(obj2_pid).vPosition;
                obj2_sector = pSpriteObjects.get(obj2_pid).uSectorID;
            }
            default -> {
                return false;
            }
        }

        // get distance between objects
        float dist_x = pos2.x() - pos1.x();
        float dist_y = pos2.y() - pos1.y();
        float dist_z = pos2.z() - pos1.z();
        float dist_3d = (float) Math.sqrt(dist_x * dist_x + dist_y * dist_y + dist_z * dist_z);
        // range check
        if (dist_3d > 5120)
            return false;

        // if in range always detected outdoors
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR)
            return true;

        // monster in same sector with player/ monster
        if (obj1_sector == obj2_sector)
            return true;

        // normalising
        Vec3f raynorm = new Vec3f(dist_x / dist_3d, dist_y / dist_3d, dist_z / dist_3d);

        // extents for boundary checks
        BBoxf bbox = BBoxf.forPoints(pos1, pos2);

        // Trace ray through portals from obj1_sector towards obj2_sector.
        int sectors_visited = 0;
        int current_sector = obj1_sector;

        while (sectors_visited < 30) {
            BLVSector sector = pIndoor.sectors.get(current_sector);
            int next_sector = 0;

            for (int portalIndex = 0; portalIndex < sector.portalIds.limit(); ++portalIndex) {
                BLVFace portalface = pIndoor.faces.get(sector.portalIds.get(portalIndex));
                Vec3f portalverts = pIndoor.vertices.get(portalface.vertexIds[0]);

                // ray obj1 to portal dot normal
                float obj1portaldot = portalface.facePlane.normal().dot(portalverts.minus(pos1));

                // flip norm if we are not looking out from current sector
                if (current_sector != portalface.sectorId)
                    obj1portaldot = -obj1portaldot;

                // obj1 sees back of, but is not on the portal so skip
                if (obj1portaldot >= 0 && portalverts.x() != pos1.x() && portalverts.y() != pos1.y()
                        && portalverts.z() != pos1.z())
                    continue;

                // bounds check
                if (!bbox.intersects(portalface.boundingBox))
                    continue;

                // dot plane normal with obj ray
                float facenotparallel = portalface.facePlane.normal().dot(raynorm);

                // if face is parallel == 0 dont check LOS  -- add epsilon?
                if (facenotparallel == 0)
                    continue;

                // point to plane distance
                float pointplanedist = -portalface.facePlane.signedDistanceTo(pos1);

                // epsilon check?
                if (Math.abs(pointplanedist) / 16384.0 > Math.abs(facenotparallel))
                    continue;

                // how far along line intersection is
                float intersect = pointplanedist / facenotparallel;

                // less than zero and intersection is behind target
                if (intersect < 0)
                    continue;

                // check if point along ray is in portal face
                Vec3f pos = pos1.plus(raynorm.times(intersect));
                if (!portalface.Contains(pos, MODEL_INDOOR))
                    continue;

                // get next sector through portal
                if (portalface.sectorId == current_sector) {
                    next_sector = portalface.backSectorId;
                } else {
                    next_sector = portalface.sectorId;
                }
                break;
            }

            // no portal found leading further
            if (next_sector == 0 || next_sector == current_sector)
                break;

            ++sectors_visited;
            current_sector = next_sector;

            // found object / player / monster
            if (current_sector == obj2_sector)
                return true;
        }
        // did we stop in the sector where object is?
        return current_sector == obj2_sector;
    }

    // TODO(captainurist): Rename to spawnLightElemental.
    //----- (0044FA4C) --------------------------------------------------------
    public static void Spawn_Light_Elemental(int spell_power, Mastery caster_skill_mastery, Duration duration) {
        String cMonsterName;
        if (caster_skill_mastery == Mastery.MASTERY_GRANDMASTER) {
            cMonsterName = "Elemental Light C";
        } else if (caster_skill_mastery == Mastery.MASTERY_MASTER) {
            cMonsterName = "Elemental Light B";
        } else {
            cMonsterName = "Elemental Light A";
        }
        // TODO(captainurist): the lookups below read out of bounds if the name isn't in dmonlist.bin.
        MonsterId uMonsterID = pMonsterTable.GetMonsterIDByName(cMonsterName);

        Actor actor = AllocateActor();
        if (actor == null)
            return; // Too many actors.

        int partySectorId = 0;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR)
            partySectorId = pBLVRenderParams.uPartySectorID;

        int radius = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR ? 128 : 64;
        int angle = grng.random(2048);

        actor.hp = (short) pMonsterStats.infos.get(uMonsterID).hp;
        actor.monsterInfo = pMonsterStats.infos.get(uMonsterID).copy();
        actor.monsterId = uMonsterID;
        actor.radius = pMonsterTable.monsters.get(uMonsterID).monsterRadius;
        actor.height = pMonsterTable.monsters.get(uMonsterID).monsterHeight;
        actor.monsterInfo.goldDiceRolls = 0;
        actor.monsterInfo.treasureType = RandomItemType.RANDOM_ITEM_ANY;
        actor.monsterInfo.exp = 0;
        actor.moveSpeed = pMonsterTable.monsters.get(uMonsterID).movementSpeed;
        actor.initialPosition = new Vec3f(pParty.pos.x() + TrigLUT.cos(angle) * radius,
                pParty.pos.y() + TrigLUT.sin(angle) * radius, pParty.pos.z());
        actor.pos = actor.initialPosition;
        actor.tetherDistance = 256;
        actor.sectorId = partySectorId;
        actor.PrepareSprites(0);
        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
        actor.hostilityGroup = MonsterType.MONSTER_TYPE_INVALID;
        actor.group = 0;
        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Materializing;
        actor.currentActionLength = Duration.fromTicks(256);
        actor.UpdateAnimation();

        boolean positionValid = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        if (!positionValid && pIndoor.GetSector(actor.pos) == partySectorId) {
            float zlevel = BLV_GetFloorLevel(actor.pos, partySectorId).z();
            positionValid = zlevel != -30000 && Math.abs(zlevel - pParty.pos.z()) <= 1024;
        }

        if (positionValid) {
            actor.summonerId = new Pid(ObjectType.OBJECT_Character, spell_power);

            actor.buffs.get(ACTOR_BUFF_SUMMONED).Apply(pParty.GetPlayingTime().plus(duration),
                    caster_skill_mastery, spell_power, 0, -1);
        } else {
            actor.Remove();
        }
    }

    // TODO(captainurist): Rename to spawnEncounterAt.
    public static void SpawnEncounter(MapData mapData, SpawnPoint spawn) {
        SpawnEncounter(mapData, spawn, -1);
    }

    public static void SpawnEncounter(MapData mapData, SpawnPoint spawn, int countOverride) {
        SpawnEncounter(mapData, spawn, countOverride, Flags.none());
    }

    /**
     * Spawns nothing when {@code GetAlertStatus()} doesn't match {@code spawn.spawnsOnAlert}.
     *
     * @param mapData                       Map whose encounters the spawn point refers to.
     * @param spawn                         Actor spawn point.
     * @param countOverride                 Number of monsters to spawn before {@code spawn_count_multiplier} applies,
     *                                      -1 for no override.
     * @param attributes                    Attributes to add to the monsters. Indoors, a monster gets them only if a
     *                                      random spot next to it is over a floor in the same sector.
     * @offset 0x44F57C
     */
    public static void SpawnEncounter(MapData mapData, SpawnPoint spawn, int countOverride,
                                      Flags<ActorAttribute> attributes) {
        assert spawn.type == ObjectType.OBJECT_Actor;

        if (spawn.spawnsOnAlert != GetAlertStatus())
            return;

        // 1 to 3 are the map's encounters with random tiers, 4 to 12 the same encounters with tiers A, B and C.
        int index = spawn.monsterIndex - 1;
        if (index < 0 || index >= 12)
            return;

        MapEncounter encounter = mapData.encounters[index % 3];
        MonsterTier fixedTier = MonsterTier.of(index / 3);
        int monsterCount = 1;
        // TODO(captainurist): Skip for a missing encounter, retrace Issue1666 and update Issue2748.
        if (fixedTier == MonsterTier.MONSTER_TIER_INVALID)
            monsterCount = encounter.minCount + grng.random(encounter.maxCount - encounter.minCount + 1);

        if (encounter.monsterType == MonsterType.MONSTER_TYPE_INVALID)
            return;

        if (countOverride != -1)
            monsterCount = countOverride;

        if (monsterCount <= 0)
            return;

        monsterCount = Math.max(1,
                (int) Math.ceil(monsterCount * engine.config.gameplay.SpawnCountMultiplier.value()));

        int sectorId = 0;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            sectorId = pIndoor.GetSector(spawn.position);
            if (sectorId == 0)
                return; // MM6, MM7 and MM8 all have spawn points outside the level, vanilla MM7 spawns nothing there.
        }

        for (int i = 0; i < monsterCount; ++i) {
            Actor pMonster = AllocateActor();
            if (pMonster == null)
                continue;

            MonsterTier tier = fixedTier;
            if (tier == MonsterTier.MONSTER_TIER_INVALID)
                tier = rollMonsterTier(encounter.difficulty);

            MonsterId monsterId = monsterIdForMonsterTypeAndTier(encounter.monsterType, tier);

            pMonster.hp = (short) pMonsterStats.infos.get(monsterId).hp;
            pMonster.monsterInfo = pMonsterStats.infos.get(monsterId).copy();
            pMonster.monsterId = monsterId;
            pMonster.initialPosition = spawn.position;
            pMonster.pos = spawn.position;
            pMonster.tetherDistance = 256;
            pMonster.sectorId = sectorId;
            pMonster.hostilityGroup = encounter.monsterType;
            pMonster.group = spawn.group;
            pMonster.PrepareSprites(0);
            pMonster.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;

            // TODO(pskelton): We calculate a new position for the monster, but we never use it.
            int randomAngle = grng.random(TrigTableLookup.uIntegerDoublePi);
            int distance = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR ? 128 : 64;

            Vec3f newPos = new Vec3f(TrigLUT.cos(randomAngle) * distance + spawn.position.x(),
                    TrigLUT.sin(randomAngle) * distance + spawn.position.y(), spawn.position.z());

            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                pMonster.attributes = pMonster.attributes.with(attributes);
                continue;
            }

            int newSector = pIndoor.GetSector(newPos);
            if (newSector == sectorId) {
                float newFloorLevel = BLV_GetFloorLevel(newPos, newSector).z();
                if (newFloorLevel != -30000) {
                    if (Math.abs(newFloorLevel - newPos.z()) <= 1024) {
                        pMonster.attributes = pMonster.attributes.with(attributes);
                        continue;
                    }
                }
            }

            // TODO(captainurist): Vanilla MM7 doesn't create the monster when this check fails. OE keeps it, without
            // the attributes.
            // TODO(pskelton): with above position should we either retry or fallback to spawn pos
            // Cant just remove actors as they appear killed see #2074
            // Actor was spawned too far away, remove it.
            //pMonster->Remove();
        }
    }

    private static MonsterTier rollMonsterTier(int difficulty) {
        assert difficulty >= 1 && difficulty <= 5 : difficulty;
        int[] chances = monsterTierChances[difficulty - 1];
        int roll = grng.random(100);
        for (MonsterTier tier : new MonsterTier[] {MonsterTier.MONSTER_TIER_A, MonsterTier.MONSTER_TIER_B}) {
            int chance = chances[tier.value() - 1];
            if (roll < chance)
                return tier;
            roll -= chance;
        }
        return MonsterTier.MONSTER_TIER_C;
    }

    /**
     * @offset 0x438F8F
     */
    public static void evaluateAoeDamage() {
        SpriteObject pSpriteObj = null;

        for (AttackList.AttackDescription attack : attackList) {
            ObjectType attackerType = attack.pid().type();
            int attackerId = attack.pid().id();

            // attacker is an item (sprite)
            if (attackerType == ObjectType.OBJECT_Sprite) {
                pSpriteObj = pSpriteObjects.get(attackerId);
                attackerType = pSpriteObj.spell_caster_pid.type();
                attackerId = pSpriteObj.spell_caster_pid.id();
                // This is triggered by the rock blast decorations Armageddon spawns.
                // If let through, they can trigger the assert near the end of the loop.
                if (pSpriteObj.spriteId.equals(SpriteId.SPRITE_SPELL_EARTH_ROCK_BLAST_IMPACT)
                        && attackerType == ObjectType.OBJECT_None)
                    continue;
            }

            Vec3f partyCenter = pParty.pos.plus(new Vec3f(0, 0, pParty.height / 2));
            int partyDistanceSq = (int) partyCenter.minus(attack.pos()).lengthSqr();
            int partyRangeSq = (int) ((attack.attackRange() + 32) * (attack.attackRange() + 32));

            if (attack.isMelee()) {
                Pid target = ai_near_actors_targets_pid.get(attackerId);

                if (target.type() != ObjectType.OBJECT_Actor) {
                    if (target.type() == ObjectType.OBJECT_Character) { // party damage from monsters
                        // check range
                        if (partyDistanceSq < partyRangeSq)
                            if (Check_LineOfSight(pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel)), attack.pos()))
                                OeCharacter.DamageCharacterFromMonster(attack.pid(), attack.attackSpecial(),
                                        stru319.stru_50C198.which_player_to_attack(pActors.get(attackerId)));
                    }
                } else { // Actor (peasant) damage from monsters
                    Actor actor = pActors.get(target.id());
                    if (actor.CanBeDamaged()) {
                        Vec3f distanceVec = actor.pos.plus(new Vec3f(0, 0, actor.height / 2)).minus(attack.pos());
                        float distanceSq = distanceVec.lengthSqr();
                        float attackRange = attack.attackRange() + actor.radius;
                        float attackRangeSq = attackRange * attackRange;
                        Vec3f attackVector = new Vec3f(distanceVec.x(), distanceVec.y(), actor.pos.z()).normalized();

                        // check range
                        if (distanceSq < attackRangeSq)
                            if (Check_LineOfSight(actor.pos.plus(new Vec3f(0, 0, 50)), attack.pos()))
                                ActorDamageFromMonster(attack.pid(), target.id(), attackVector,
                                        attack.attackSpecial());
                    }
                }
            } else { // damage from AOE spells
                // check spell in range of party
                if (partyDistanceSq < partyRangeSq) { // party damage
                    if (Check_LineOfSight(pParty.pos.plus(new Vec3f(0, 0, pParty.eyeLevel)), attack.pos())) {
                        for (int i = 0; i < pParty.pCharacters.length; i++)
                            if (pParty.pCharacters[i].conditions.hasNone(Condition.CONDITION_DEAD,
                                    Condition.CONDITION_PETRIFIED, Condition.CONDITION_ERADICATED))
                                OeCharacter.DamageCharacterFromMonster(attack.pid(), attack.attackSpecial(), i);
                    }
                }

                for (int actorID = 0; actorID < pActors.size(); ++actorID) {
                    Actor actor = pActors.get(actorID);
                    if (!actor.CanBeDamaged())
                        continue;

                    Vec3f distanceVec = actor.pos.plus(new Vec3f(0, 0, actor.height / 2)).minus(attack.pos());
                    float distanceSq = distanceVec.lengthSqr();
                    float attackRange = attack.attackRange() + actor.radius;
                    float attackRangeSq = attackRange * attackRange;
                    // TODO: using absolute Z here is BS, it's used as speed in ItemDamageFromActor
                    Vec3f attVF = new Vec3f(distanceVec.x(), distanceVec.y(), actor.pos.z()).normalized();

                    // check range and line of sight
                    if (distanceSq < attackRangeSq
                            && Check_LineOfSight(actor.pos.plus(new Vec3f(0, 0, 50)), attack.pos())) {
                        switch (attackerType) {
                            case OBJECT_Character -> DamageMonsterFromParty(attack.pid(), actorID, attVF);
                            case OBJECT_Actor -> {
                                if (pSpriteObj != null && pActors.get(attackerId).GetActorsRelation(actor)
                                        != MonsterHostility.HOSTILITY_FRIENDLY)
                                    ActorDamageFromMonster(attack.pid(), actorID, attVF,
                                            pSpriteObj.spellCasterAbility);
                            }
                            case OBJECT_Sprite -> ItemDamageFromActor(attack.pid(), actorID, attVF);
                            default -> {
                                assert false : attackerType;
                            }
                        }
                    }
                }
            }
        }
        attackList.clear();
    }

    //----- (0043AE12) --------------------------------------------------------
    public static double sub_43AE12(int a1) {
        int v2;
        double v3 = a1;
        double result;

        for (v2 = 0; v2 < 5; ++v2)
            if (v3 < flt_4E4A80[v2 + 5])
                break;
        if (v2 <= 0 || v2 >= 5) {
            if (v2 != 0) {
                result = flt_4E4A80[4];
            } else {
                result = flt_4E4A80[0];
            }
        } else {
            result = (flt_4E4A80[v2] - flt_4E4A80[v2 - 1])
                    * (v3 - flt_4E4A80[v2 + 4])
                    / (flt_4E4A80[v2 + 5] - flt_4E4A80[v2 + 4])
                    + flt_4E4A80[v2];
        }
        return result;
    }

    //----- (0043B057) --------------------------------------------------------
    public static void ItemDamageFromActor(Pid uObjID, int uActorID, Vec3f pVelocity) {
        Actor actor = pActors.get(uActorID);
        if (actor.IsNotAlive() || uObjID.type() != ObjectType.OBJECT_Sprite)
            return;

        SpriteObject sprite = pSpriteObjects.get(uObjID.id());
        if (sprite.uSpellID == SpellId.SPELL_NONE)
            return;

        int spellDamage = CalcSpellDamage(sprite.uSpellID, sprite.spell_level, sprite.spell_skill, actor.hp);
        int damage = actor.CalcMagicalDamageToActor(DamageType.DAMAGE_FIRE, spellDamage);
        actor.hp = (short) (actor.hp - damage);

        if (damage > 0) {
            if (actor.hp > 0) {
                AI_Pain(uActorID, uObjID, 0);
            } else {
                Die(uActorID);
            }

            int knockback = (int) (20 * damage / (int) actor.monsterInfo.hp);
            if (knockback > 10)
                knockback = 10;
            if (supertypeForMonsterId(actor.monsterInfo.id) != MonsterSupertype.MONSTER_SUPERTYPE_TREANT)
                actor.velocity = pVelocity.times(50 * knockback);
            AddOnDamageOverlay(uActorID, 1, damage);
        } else {
            AI_Pain(uActorID, uObjID, 0);
        }
    }

    /**
     * Allocates a new actor in {@code pActors} array.
     *
     * <p>Appends to the end if below the actor limit, otherwise reuses a removed slot. Slot reuse is done in a sweeping
     * fashion starting from the last reused position to minimize the chance of stale references (e.g. in projectiles or
     * {@code summonerId}) still pointing to a just-removed actor.
     *
     * @return                              Newly allocated actor, or null if the actor count limit has been hit and no
     *                                      removed slots are available.
     */
    public static Actor AllocateActor() {
        if (pActors.size() < engine.config.gameplay.MaxActors.value()) {
            Actor actor = new Actor(pActors.size());
            pActors.add(actor);
            return actor;
        }

        // At the actor limit, try to reuse a removed slot. We scan starting from where we left off last time so that
        // a freshly removed slot isn't immediately reused — this gives stale references (in projectiles, summonerId,
        // etc.) more time to expire naturally.
        int size = pActors.size();
        for (int j = 0; j < size; j++) {
            int i = (nextActorReuseScanStart + j) % size;
            if (pActors.get(i).aiState == AIState.Removed) {
                nextActorReuseScanStart = i + 1;
                pActors.get(i).Reset();
                return pActors.get(i);
            }
        }

        return null;
    }
}
