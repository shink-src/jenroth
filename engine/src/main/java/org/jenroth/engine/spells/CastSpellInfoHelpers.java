package org.jenroth.engine.spells;

import static org.jenroth.core.time.Duration.fromDays;
import static org.jenroth.core.time.Duration.fromHours;
import static org.jenroth.core.time.Duration.fromMinutes;
import static org.jenroth.core.time.Duration.fromRealtimeSeconds;
import static org.jenroth.core.time.Duration.fromTicks;
import static org.jenroth.core.time.Duration.fromYears;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.Mm7_data.debug_combat_recovery_mul;
import static org.jenroth.engine.Mm7_data.flt_debugrecmod3;
import static org.jenroth.engine.Mm7_data.meleeRange;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_MASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_NOVICE;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.objects.stru319.stru_50C198;
import static org.jenroth.engine.spells.CastSpellInfo.pCastSpellInfo;
import static org.jenroth.engine.spells.SpellCastFlag.ON_CAST_CastViaScroll;
import static org.jenroth.engine.spells.SpellCastFlag.ON_CAST_CastingInProgress;
import static org.jenroth.engine.spells.SpellCastFlag.ON_CAST_NoRecoverySpell;
import static org.jenroth.library.color.ColorTable.colorTable;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.MapEnumFunctions;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.Pid;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.EvtSource;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.graphics.Camera3D;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.AIDirection;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemRarity;
import org.jenroth.engine.objects.ItemSlot;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterSupertype;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.tables.IconFrameTable;
import org.jenroth.engine.tables.ItemTable;
import org.jenroth.engine.tables.NPCSacrificeStatus;
import org.jenroth.engine.tables.ObjectTable;
import org.jenroth.engine.turnengine.TurnEngine;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.io.Mouse;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Segment;
import org.jenroth.utility.math.TrigTableLookup;

import java.util.List;

/** Casts the queued spells, see {@link CastSpellInfo}. */
public final class CastSpellInfoHelpers {
    private static final Duration SPELL_FAILURE_RECOVERY_TIME_ON_CURSE = fromTicks(100);

    private CastSpellInfoHelpers() {}

    /** The state of the queued cast that is being processed. */
    private static final class SpellCast {
        final CastSpellInfo info;
        final OeCharacter player;
        final AIDirection direction;
        final SpriteObject sprite = new SpriteObject();
        Pid target; // Invalid if there is no target.
        int level;
        Mastery mastery;
        int mana;
        Duration recovery = new Duration();
        Duration failureRecovery = new Duration();

        SpellCast(CastSpellInfo info, OeCharacter player, AIDirection direction) {
            this.info = info;
            this.player = player;
            this.direction = direction;
        }
    }

    // TODO(pskelton): caster index not supplied to buffs ".Apply"
    //----- (00427E01) --------------------------------------------------------
    public static void castSpell() {
        AIDirection targetDirection = new AIDirection();

        for (CastSpellInfo info : pCastSpellInfo) {
            if (info.uSpellID == SpellId.SPELL_NONE)
                continue;

            if (pParty.Invisible())
                pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).Reset(); // Casting a spell breaks invisibility.

            if (info.flags.hasAny(ON_CAST_CastingInProgress)) {
                if (!pParty.pCharacters[info.casterCharacterIndex].CanAct())
                    cancelSpellCastInProgress();
                continue;
            }

            SpellCast c = new SpellCast(info, pParty.pCharacters[info.casterCharacterIndex], targetDirection);
            pickTarget(c);
            readSkill(c);

            boolean regular = SpellEnumFunctions.isRegularSpell(info.uSpellID);
            if (regular && !c.player.CanCastSpell(c.mana)) {
                spellFailed(info, LstrId.LSTR_NOT_ENOUGH_SPELL_POINTS);
                continue;
            }

            // Temple and NPC spells don't fail because of a curse.
            if (!info.overrideSkillValue.exists() && c.player.IsCursed() && regular && grng.random(100) < 50) {
                setSpellRecovery(info, SPELL_FAILURE_RECOVERY_TIME_ON_CURSE);
                spellFailed(info, LstrId.LSTR_SPELL_FAILED);
                c.player.SpendMana(c.mana);
                return;
            }

            assert info.uSpellID != SpellId.SPELL_101 : "Unknown spell effect #101 (prolly flaming bow arrow)";

            // "Pseudo" spells are bow shots and spells that open other menus.
            switch (info.uSpellID) {
                case SPELL_BOW_ARROW -> shootArrows(c);
                case SPELL_BLASTER_PROJECTILE -> shootBlaster(c);
                case SPELL_WATER_TOWN_PORTAL -> townPortal(c);
                case SPELL_WATER_LLOYDS_BEACON -> lloydsBeacon(c);
                default -> {
                    if (!applySpell(c))
                        continue;
                    c.player.SpendMana(c.mana);
                    setSpellRecovery(info, c.recovery);
                    AudioPlayer.pAudioPlayer.playSpellSound(info.uSpellID, false,
                            SoundPlaybackMode.SOUND_MODE_EXCLUSIVE);
                }
            }
            info.uSpellID = SpellId.SPELL_NONE;
        }
    }

    //----- (00427D48) --------------------------------------------------------
    public static void cancelSpellCastInProgress() {
        boolean cancelled = false;
        for (CastSpellInfo info : pCastSpellInfo) {
            if (info.uSpellID == SpellId.SPELL_NONE || !info.flags.hasAny(ON_CAST_CastingInProgress))
                continue;

            assert !cancelled : "Only one spell can wait for a target";
            cancelled = true;
            info.uSpellID = SpellId.SPELL_NONE;
            GUIWindow.pGUIWindow_CastTargetedSpell = GUIWindow.release(GUIWindow.pGUIWindow_CastTargetedSpell);
            Mouse.mouse.SetCursorImage("MICON1");
            engine._statusBar.clearEvent();
            Mm7_data.IsEnchantingInProgress = false;
            Mm7_data.enchantingActiveCharacter = -1;
            Engine.back_to_game();
        }
    }

    private static void pickTarget(SpellCast c) {
        c.target = c.info.targetPid;

        // First try to pick the live actor the mouse is pointing at.
        if (!c.target.isValid()) {
            Pid pointed = engine.PickMouseForTargeting().pid();
            if (pointed.type() == ObjectType.OBJECT_Actor && pActors.get(pointed.id()).CanBeDamaged())
                c.target = pointed;
        }

        // Otherwise pick the closest live actor.
        if (!c.target.isValid()) {
            boolean targetUndead = c.info.uSpellID == SpellId.SPELL_LIGHT_DESTROY_UNDEAD
                    || c.info.uSpellID == SpellId.SPELL_SPIRIT_TURN_UNDEAD
                    || c.info.uSpellID == SpellId.SPELL_DARK_CONTROL_UNDEAD;
            c.target = stru_50C198.FindClosestActor(engine.config.gameplay.RangedAttackDepth.value(), 1,
                    targetUndead ? 1 : 0);
        }

        c.sprite.spriteId = Spells.SpellSpriteMapping.get(c.info.uSpellID);
        if (c.sprite.spriteId == SpriteId.SPRITE_NULL)
            return;

        if (c.target.type() == ObjectType.OBJECT_Actor) {
            Pid caster = Pid.character(c.info.casterCharacterIndex + 1);
            AIDirection direction = Actor.GetDirectionInfo(caster, c.target, 0);
            c.direction.vDirection = direction.vDirection;
            c.direction.uDistance = direction.uDistance;
            c.direction.uDistanceXZ = direction.uDistanceXZ;
            c.direction.uYawAngle = direction.uYawAngle;
            c.direction.uPitchAngle = direction.uPitchAngle;
        } else {
            c.direction.uYawAngle = pParty._viewYaw; // Spray in front of the party.
            c.direction.uPitchAngle = pParty._viewPitch;
        }
    }

    private static void readSkill(SpellCast c) {
        SpellId spell = c.info.uSpellID;
        CombinedSkillValue override = c.info.overrideSkillValue;
        if (override.exists()) { // Scrolls, NPCs and temples.
            c.level = override.level();
            c.mastery = override.mastery();
        } else {
            CombinedSkillValue skill = c.player.getActualSkillValue(CharacterEnumFunctions.skillForSpell(spell));
            c.level = skill.level();
            c.mastery = skill.mastery();

            if (engine.config.debug.AllMagic.value()) {
                c.level = 10;
                c.mastery = MASTERY_GRANDMASTER;
            }
        }

        if (SpellEnumFunctions.isRegularSpell(spell)) {
            if (override.exists() || engine.config.debug.AllMagic.value()
                    || CastSpellInfo.isSpellFreeNow(CharacterEnumFunctions.skillForSpell(spell))) {
                c.mana = 0;
            } else {
                c.mana = Spells.pSpellDatas.get(spell).mana_per_skill.get(c.mastery);
            }
            c.recovery = Spells.pSpellDatas.get(spell).recovery_per_skill.get(c.mastery);
        }

        c.failureRecovery = c.recovery.times(engine.config.gameplay.SpellFailureRecoveryMod.value());
    }

    private static void spellFailed(CastSpellInfo info, LstrId message) {
        engine._statusBar.setEvent(message);
        AudioPlayer.pAudioPlayer.playUISound(SoundId.SOUND_spellfail0201);
        info.uSpellID = SpellId.SPELL_NONE;
    }

    private static void setSpellRecovery(CastSpellInfo info, Duration recoveryTime) {
        if (info.flags.has(ON_CAST_NoRecoverySpell))
            return;

        if (recoveryTime.compareTo(new Duration()) < 0)
            recoveryTime = new Duration();

        OeCharacter player = pParty.pCharacters[info.casterCharacterIndex];
        if (pParty.bTurnBasedModeOn) {
            pParty.pTurnBasedCharacterRecoveryTimes[info.casterCharacterIndex] = recoveryTime;
            player.SetRecoveryTime(recoveryTime);

            if (Mm7_data.enchantingActiveCharacter == -1)
                TurnEngine.pTurnEngine.ApplyPlayerAction();
        } else {
            player.SetRecoveryTime(recoveryTime.times(debug_combat_recovery_mul * flt_debugrecmod3));
        }

        // Sets the portrait emotion, there is no spell speech.
        player.playReaction(SpeechId.SPEECH_CAST_SPELL);
    }

    /** Fails a spell and takes the mana and recovery time for it. Returns false for the caller to pass on. */
    private static boolean failSpell(SpellCast c, LstrId message) {
        spellFailed(c.info, message);
        c.player.SpendMana(c.mana);
        setSpellRecovery(c.info, c.recovery);
        return false;
    }

    /** Fails a spell that can't be cast at all right now, which costs no mana. Returns false. */
    private static boolean failUncast(SpellCast c, LstrId message) {
        spellFailed(c.info, message);
        setSpellRecovery(c.info, c.failureRecovery);
        return false;
    }

    private static void initSpellSprite(SpellCast c) {
        SpriteObject sprite = c.sprite;
        sprite.containing_item.Reset();
        sprite.spell_level = c.level;
        sprite.uSpellID = c.info.uSpellID;
        sprite.spell_skill = c.mastery;
        sprite.uObjectDescID = ObjectTable.pObjectTable.ObjectIDByItemID(sprite.spriteId);
        sprite.spell_caster_pid = Pid.character(c.info.casterCharacterIndex);
    }

    private static Vec3f partyCastPos() {
        return pParty.pos.plus(new Vec3f(0, 0, pParty.height / 3));
    }

    private static Vec3f actorCenterPos(Actor actor) {
        return actor.pos.minus(new Vec3f(0, 0, (float) (actor.height * -0.8)));
    }

    private static Vec3f actorTopPos(Actor actor) {
        return actor.pos.plus(new Vec3f(0, 0, actor.height));
    }

    private static int sectorAt(Vec3f pos) {
        return IndoorLocation.pIndoor.GetSector(pos);
    }

    private static void haltInTurnBased(SpriteObject sprite) {
        if (pParty.bTurnBasedModeOn)
            sprite.uAttributes = sprite.uAttributes.with(SpriteAttribute.SPRITE_HALT_TURN_BASED);
    }

    private static void launch(SpellCast c, int yaw, int pitch, int which_char) {
        int speed = ObjectTable.pObjectTable.pObjects.get(c.sprite.uObjectDescID).uSpeed;
        if (c.sprite.Create(yaw, pitch, speed, which_char) != -1 && pParty.bTurnBasedModeOn)
            ++TurnEngine.pTurnEngine.pending_actions;
    }

    private static void launchFromCaster(SpellCast c, int yaw, int pitch) {
        launch(c, yaw, pitch, c.info.casterCharacterIndex + 1);
    }

    private static void launchAtTarget(SpellCast c) {
        launchFromCaster(c, c.direction.uYawAngle, c.direction.uPitchAngle);
    }

    private static void aimAtTarget(SpellCast c) {
        c.sprite.spell_target_pid = c.target;
        c.sprite.field_60_distance_related_prolly_lod = (byte) c.direction.uDistance;
        c.sprite.uFacing = c.direction.uYawAngle;
    }

    private static void aimFromParty(SpellCast c) {
        c.sprite.vPosition = partyCastPos();
        c.sprite.uSectorID = sectorAt(c.sprite.vPosition);
        aimAtTarget(c);
    }

    /** Places the sprite above an actor, as a visual effect of the spell. */
    private static void showOnActor(SpellCast c, Actor actor) {
        initSpellSprite(c);
        c.sprite.vPosition = actorTopPos(actor);
        c.sprite.uSectorID = sectorAt(c.sprite.vPosition);
        aimAtTarget(c);
        c.sprite.uAttributes = c.sprite.uAttributes.with(SpriteAttribute.SPRITE_ATTACHED_TO_HEAD);
        c.sprite.Create(0, 0, 0, c.info.casterCharacterIndex + 1);
    }

    private static int createOnActor(SpellCast c, Actor actor) {
        c.sprite.vPosition = actorCenterPos(actor);
        c.sprite.spell_target_pid = Pid.actor(actor.id);
        return c.sprite.Create(0, 0, 0, 0);
    }

    private static void damageActor(int spriteIndex, int actorId) {
        Actor.DamageMonsterFromParty(Pid.sprite(spriteIndex), actorId, new Vec3f());
    }

    private static void shootArrows(SpellCast c) {
        int arrows = c.mastery.compareTo(MASTERY_MASTER) >= 0 ? 2 : 1;

        initSpellSprite(c);
        if (c.player.wearsItem(ItemId.ITEM_ARTIFACT_ULLYSES))
            c.sprite.uObjectDescID = ObjectTable.pObjectTable.ObjectIDByItemID(SpriteId.SPRITE_SPELL_WATER_ICE_BOLT);
        c.sprite.vPosition = partyCastPos();
        aimAtTarget(c);
        c.sprite.containing_item.assign(c.player.inventory.entry(ItemSlot.ITEM_SLOT_BOW).get());
        c.sprite.uAttributes = c.sprite.uAttributes.with(SpriteAttribute.SPRITE_MISSILE);
        haltInTurnBased(c.sprite);
        for (int i = 0; i < arrows; ++i) {
            if (i != 0)
                c.sprite.vPosition = c.sprite.vPosition.plus(new Vec3f(0, 0, 32));
            c.sprite.uSectorID = sectorAt(c.sprite.vPosition);
            launchAtTarget(c);
        }
        setSpellRecovery(c.info, c.player.GetAttackRecoveryTime(true));
    }

    private static void shootBlaster(SpellCast c) {
        initSpellSprite(c);
        aimFromParty(c); // TODO(pskelton): was pParty->uPartyHeight / 2
        c.sprite.containing_item.assign(c.player.inventory.entry(ItemSlot.ITEM_SLOT_MAIN_HAND).get());
        c.sprite.uAttributes = c.sprite.uAttributes.with(SpriteAttribute.SPRITE_MISSILE);
        haltInTurnBased(c.sprite);
        launchAtTarget(c);
        setSpellRecovery(c.info, c.player.GetAttackRecoveryTime(false));
    }

    private static void townPortal(SpellCast c) {
        if (c.mastery != MASTERY_GRANDMASTER) {
            if (pParty.GetRedOrYellowAlert()) {
                spellFailed(c.info, LstrId.LSTR_SPELL_FAILED);
                return;
            }
            if (grng.random(100) >= 10 * c.level) {
                spellFailed(c.info, LstrId.LSTR_SPELL_FAILED);
                c.player.SpendMana(c.mana); // Mana was not spent before on failure.
                return;
            }
        }
        SpellId spell = c.info.uSpellID;
        openCastWindow(c, UIMessageType.UIMSG_OnCastTownPortal);
        AudioPlayer.pAudioPlayer.playSpellSound(spell, false, SoundPlaybackMode.SOUND_MODE_EXCLUSIVE);
    }

    private static void lloydsBeacon(SpellCast c) {
        if (engine._currentLoadedMapId == MapId.MAP_ARENA) {
            spellFailed(c.info, LstrId.LSTR_SPELL_FAILED);
            return;
        }
        openCastWindow(c, UIMessageType.UIMSG_OnCastLloydsBeacon);
        c.info.flags = c.info.flags.with(ON_CAST_NoRecoverySpell);
    }

    private static void openCastWindow(SpellCast c, UIMessageType message) {
        int viaScroll = c.info.flags.has(ON_CAST_CastViaScroll) ? ON_CAST_CastViaScroll.value() : 0;
        engine._messageQueue.addMessageCurrentFrame(message,
                Pid.character(c.info.casterCharacterIndex).packed(), viaScroll);
    }

    /** Returns whether the spell was cast, in which case it still has to be paid for. */
    private static boolean applySpell(SpellCast c) {
        return switch (c.info.uSpellID) {
            case SPELL_FIRE_TORCH_LIGHT -> torchLight(c);
            case SPELL_FIRE_FIRE_SPIKE -> fireSpike(c);
            case SPELL_AIR_IMPLOSION -> implosion(c);
            case SPELL_EARTH_MASS_DISTORTION -> massDistortion(c);
            case SPELL_LIGHT_DESTROY_UNDEAD -> destroyUndead(c);
            case SPELL_FIRE_FIRE_BOLT, SPELL_FIRE_FIREBALL, SPELL_FIRE_INCINERATE, SPELL_AIR_LIGHTNING_BOLT,
                    SPELL_WATER_ICE_BOLT, SPELL_WATER_ICE_BLAST, SPELL_EARTH_STUN, SPELL_EARTH_DEADLY_SWARM,
                    SPELL_MIND_MIND_BLAST, SPELL_MIND_PSYCHIC_SHOCK, SPELL_BODY_HARM, SPELL_LIGHT_LIGHT_BOLT,
                    SPELL_DARK_DRAGON_BREATH, SPELL_WATER_ACID_BURST, SPELL_EARTH_BLADES, SPELL_BODY_FLYING_FIST,
                    SPELL_DARK_TOXIC_CLOUD -> projectile(c);
            case SPELL_LIGHT_SUNRAY -> sunray(c);
            case SPELL_LIGHT_PARALYZE -> paralyze(c);
            case SPELL_EARTH_SLOW -> slow(c);
            case SPELL_MIND_CHARM -> charm(c);
            case SPELL_DARK_SHRINKING_RAY -> shrinkingRay(c);
            case SPELL_FIRE_FIRE_AURA, SPELL_DARK_VAMPIRIC_WEAPON -> enchantWeapon(c);
            case SPELL_BODY_REGENERATION -> regeneration(c);
            case SPELL_FIRE_PROTECTION_FROM_FIRE -> protection(c, PartyBuff.PARTY_BUFF_RESIST_FIRE);
            case SPELL_AIR_PROTECTION_FROM_AIR -> protection(c, PartyBuff.PARTY_BUFF_RESIST_AIR);
            case SPELL_WATER_PROTECTION_FROM_WATER -> protection(c, PartyBuff.PARTY_BUFF_RESIST_WATER);
            case SPELL_EARTH_PROTECTION_FROM_EARTH -> protection(c, PartyBuff.PARTY_BUFF_RESIST_EARTH);
            case SPELL_MIND_PROTECTION_FROM_MIND -> protection(c, PartyBuff.PARTY_BUFF_RESIST_MIND);
            case SPELL_BODY_PROTECTION_FROM_BODY -> protection(c, PartyBuff.PARTY_BUFF_RESIST_BODY);
            case SPELL_FIRE_HASTE -> haste(c);
            case SPELL_SPIRIT_BLESS -> bless(c);
            case SPELL_SPIRIT_SPIRIT_LASH -> spiritLash(c);
            case SPELL_AIR_SHIELD -> longPartyBuff(c, PartyBuff.PARTY_BUFF_SHIELD, 0);
            case SPELL_EARTH_STONESKIN -> longPartyBuff(c, PartyBuff.PARTY_BUFF_STONE_SKIN, c.level + 5);
            case SPELL_SPIRIT_HEROISM -> longPartyBuff(c, PartyBuff.PARTY_BUFF_HEROISM, c.level + 5);
            case SPELL_FIRE_IMMOLATION -> immolation(c);
            case SPELL_FIRE_METEOR_SHOWER -> {
                assert c.mastery.compareTo(MASTERY_MASTER) >= 0;
                yield skyShower(c, c.mastery == MASTERY_GRANDMASTER ? 20 : 16,
                        LstrId.LSTR_CANT_CAST_METEOR_SHOWER_INDOORS);
            }
            case SPELL_AIR_STARBURST -> skyShower(c, 20, LstrId.LSTR_CANT_CAST_STARBURST_INDOORS);
            case SPELL_FIRE_INFERNO -> inferno(c);
            case SPELL_AIR_WIZARD_EYE -> wizardEye(c);
            case SPELL_AIR_FEATHER_FALL -> featherFall(c);
            case SPELL_AIR_SPARKS -> sparks(c);
            case SPELL_AIR_JUMP -> jump(c);
            case SPELL_AIR_INVISIBILITY -> invisibility(c);
            case SPELL_AIR_FLY -> fly(c);
            case SPELL_WATER_AWAKEN -> awaken(c);
            case SPELL_WATER_POISON_SPRAY -> poisonSpray(c);
            case SPELL_WATER_WATER_WALK -> waterWalk(c);
            case SPELL_WATER_RECHARGE_ITEM -> rechargeItem(c);
            case SPELL_WATER_ENCHANT_ITEM -> enchantItem(c);
            case SPELL_EARTH_STONE_TO_FLESH -> cure(c, Condition.CONDITION_PETRIFIED);
            case SPELL_EARTH_ROCK_BLAST -> rockBlast(c);
            case SPELL_EARTH_DEATH_BLOSSOM -> deathBlossom(c);
            case SPELL_SPIRIT_DETECT_LIFE -> detectLife(c);
            case SPELL_SPIRIT_FATE -> fate(c);
            case SPELL_SPIRIT_REMOVE_CURSE -> removeCurse(c);
            case SPELL_SPIRIT_PRESERVATION -> preservation(c);
            case SPELL_SPIRIT_TURN_UNDEAD -> turnUndead(c);
            case SPELL_SPIRIT_RAISE_DEAD -> raiseDead(c);
            case SPELL_SPIRIT_SHARED_LIFE -> sharedLife(c);
            case SPELL_SPIRIT_RESSURECTION -> resurrection(c);
            case SPELL_MIND_CURE_PARALYSIS -> cureWithAnim(c, Condition.CONDITION_PARALYZED);
            case SPELL_MIND_REMOVE_FEAR -> cureWithAnim(c, Condition.CONDITION_FEAR);
            case SPELL_MIND_TELEPATHY -> telepathy(c);
            case SPELL_MIND_BERSERK -> berserk(c);
            case SPELL_MIND_ENSLAVE -> enslave(c);
            case SPELL_MIND_MASS_FEAR -> massFear(c);
            case SPELL_MIND_CURE_INSANITY -> cureInsanity(c);
            case SPELL_EARTH_TELEKINESIS -> telekinesis(c);
            case SPELL_BODY_CURE_WEAKNESS -> cureWithAnim(c, Condition.CONDITION_WEAK);
            case SPELL_BODY_FIRST_AID -> firstAid(c);
            case SPELL_BODY_CURE_POISON -> cureWithAnim(c, Condition.CONDITION_POISON_WEAK,
                    Condition.CONDITION_POISON_MEDIUM, Condition.CONDITION_POISON_SEVERE);
            case SPELL_BODY_CURE_DISEASE -> cureWithAnim(c, Condition.CONDITION_DISEASE_WEAK,
                    Condition.CONDITION_DISEASE_MEDIUM, Condition.CONDITION_DISEASE_SEVERE);
            case SPELL_BODY_PROTECTION_FROM_MAGIC -> protectionFromMagic(c);
            case SPELL_BODY_HAMMERHANDS -> hammerhands(c);
            case SPELL_BODY_POWER_CURE -> powerCure(c);
            case SPELL_LIGHT_DISPEL_MAGIC -> dispelMagic(c);
            case SPELL_LIGHT_SUMMON_ELEMENTAL -> summonElemental(c);
            case SPELL_LIGHT_DAY_OF_THE_GODS -> dayOfTheGods(c);
            case SPELL_LIGHT_PRISMATIC_LIGHT -> prismaticLight(c);
            case SPELL_LIGHT_DAY_OF_PROTECTION -> dayOfProtection(c);
            case SPELL_LIGHT_HOUR_OF_POWER -> hourOfPower(c);
            case SPELL_LIGHT_DIVINE_INTERVENTION -> divineIntervention(c);
            case SPELL_DARK_REANIMATE -> reanimate(c);
            case SPELL_DARK_SHARPMETAL -> sharpmetal(c);
            case SPELL_DARK_CONTROL_UNDEAD -> controlUndead(c);
            case SPELL_DARK_SACRIFICE -> sacrifice(c);
            case SPELL_DARK_PAIN_REFLECTION -> painReflection(c);
            case SPELL_DARK_SOULDRINKER -> souldrinker(c);
            case SPELL_DARK_ARMAGEDDON -> armageddon(c);
            default -> {
                c.info.uSpellID = SpellId.SPELL_NONE;
                assert false : "All spells casted by player must be processed.";
                yield false;
            }
        };
    }

    private static Time playingTime() {
        return pParty.GetPlayingTime();
    }

    private static OeCharacter targetCharacter(SpellCast c) {
        return pParty.pCharacters[c.info.targetCharacterIndex];
    }

    private static boolean hasActorTarget(SpellCast c) {
        return c.target.type() == ObjectType.OBJECT_Actor;
    }

    private static boolean isUndead(Actor actor) {
        return MonsterEnumFunctions.supertypeForMonsterId(actor.monsterInfo.id)
                == MonsterSupertype.MONSTER_SUPERTYPE_UNDEAD;
    }

    private static boolean isIndoors() {
        return LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR;
    }

    private static boolean isOutdoors() {
        return LocationFunctions.uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
    }

    private static void applyPartyBuff(SpellCast c, PartyBuff buff, Duration duration, int power, int caster) {
        pParty.pPartyBuffs.get(buff).Apply(playingTime().plus(duration), c.mastery, power, 0, caster);
    }

    private static void applyPartyBuff(SpellCast c, PartyBuff buff, Duration duration, int power) {
        applyPartyBuff(c, buff, duration, power, -1);
    }

    private static void applyCharacterBuff(SpellCast c, OeCharacter character, CharacterBuff buff, Duration duration,
                                           int power) {
        character.pCharacterBuffs.get(buff).Apply(playingTime().plus(duration), c.mastery, power, 0, -1);
    }

    private static void applyActorBuff(SpellCast c, Actor actor, ActorBuff buff, Duration duration, int power) {
        actor.buffs.get(buff).Apply(playingTime().plus(duration), c.mastery, power, 0, -1);
    }

    private static SpellFxRenderer spellFxRenderer() {
        return EngineIocContainer.ResolveSpellFxRenderer();
    }

    private static void partyAnim(SpellCast c) {
        spellFxRenderer().SetPartyBuffAnim(c.info.uSpellID);
    }

    private static void playerAnim(SpellCast c, int characterIndex) {
        spellFxRenderer().SetPlayerBuffAnim(c.info.uSpellID, characterIndex);
    }

    private static void fadeScreen(Color color, int ticks) {
        spellFxRenderer().FadeScreen__like_Turn_Undead_and_mb_Armageddon(color, fromTicks(ticks));
    }

    private static void provoke(Actor actor) {
        actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_AGGRESSOR);
    }

    private static void provokeWithSparkles(Actor actor) {
        provoke(actor);
        spellFxRenderer().sparklesOnActorAfterItCastsBuff(actor, new Color()); // TODO(captainurist): why transparent black?
    }

    private static boolean torchLight(SpellCast c) {
        int power = switch (c.mastery) {
            case MASTERY_NOVICE -> 2;
            case MASTERY_EXPERT -> 3;
            case MASTERY_MASTER, MASTERY_GRANDMASTER -> 4;
            default -> throw new AssertionError(c.mastery);
        };
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_TORCHLIGHT, fromHours(c.level), power);
        return true;
    }

    private static boolean fireSpike(SpellCast c) {
        int maxSpikes = switch (c.mastery) {
            case MASTERY_NOVICE -> 3;
            case MASTERY_EXPERT -> 5;
            case MASTERY_MASTER -> 7;
            case MASTERY_GRANDMASTER -> 9;
            default -> throw new AssertionError(c.mastery);
        };

        Pid caster = Pid.character(c.info.casterCharacterIndex);
        long spikes = pSpriteObjects.stream()
                .filter(object -> object.spriteId != SpriteId.SPRITE_NULL
                        && object.uObjectDescID != 0 // Exploded fire spikes have no DescID.
                        && object.uSpellID == SpellId.SPELL_FIRE_FIRE_SPIKE && caster.equals(object.spell_caster_pid))
                .count();
        if (spikes >= maxSpikes) {
            spellFailed(c.info, LstrId.LSTR_SPELL_FAILED);
            return false;
        }

        initSpellSprite(c);
        aimFromParty(c);
        c.sprite.uFacing = (short) c.direction.uYawAngle;
        haltInTurnBased(c.sprite);
        launchFromCaster(c, pParty._viewYaw, pParty._viewPitch + 10);
        return true;
    }

    private static boolean implosion(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        initSpellSprite(c);
        c.sprite.vPosition = actor.pos.plus(new Vec3f(0, 0, actor.height / 2));
        c.sprite.spell_target_pid = c.target;
        damageActor(c.sprite.Create(0, 0, 0, 0), c.target.id());
        return true;
    }

    private static boolean massDistortion(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_EARTH)) {
            actor.massDistortionTime = Timer.animTimer.time();
            initSpellSprite(c);
            c.sprite.vPosition = actor.pos;
            c.sprite.spell_target_pid = c.target;
            damageActor(c.sprite.Create(0, 0, 0, 0), c.target.id());
        }
        return true;
    }

    private static boolean destroyUndead(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        initSpellSprite(c);
        c.sprite.vPosition = actor.pos;
        c.sprite.uSectorID = sectorAt(c.sprite.vPosition);
        aimAtTarget(c);
        c.sprite.uAttributes = c.sprite.uAttributes.with(SpriteAttribute.SPRITE_ATTACHED_TO_HEAD);
        int spriteIndex = c.sprite.Create(0, 0, 0, 0);
        if (!isUndead(actor))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);
        damageActor(spriteIndex, c.target.id());
        return true;
    }

    private static boolean projectile(SpellCast c) {
        initSpellSprite(c);
        aimFromParty(c);
        if (c.info.uSpellID == SpellId.SPELL_AIR_LIGHTNING_BOLT)
            c.sprite.uAttributes = c.sprite.uAttributes.with(SpriteAttribute.SPRITE_SKIP_A_FRAME);
        haltInTurnBased(c.sprite);
        launchAtTarget(c);
        return true;
    }

    private static boolean sunray(SpellCast c) {
        if (isIndoors() || (isOutdoors() && (pParty.uCurrentHour < 5 || pParty.uCurrentHour >= 21)))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);
        return projectile(c);
    }

    private static boolean paralyze(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (actor.aiState == AIState.Dead || actor.aiState == AIState.Dying)
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_LIGHT)) {
            Actor.AI_Stand(c.target.id(), Pid.character(0), fromTicks(128), null);
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_PARALYZED, fromMinutes(3 * c.level), 0);
            actor.velocity = new Vec3f(0, 0, actor.velocity.z());
            provokeWithSparkles(actor);
        }
        return true;
    }

    private static boolean slow(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Duration duration = fromMinutes((c.mastery == MASTERY_NOVICE ? 3 : 5) * c.level);
        int power = switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> 2;
            case MASTERY_MASTER -> 4;
            case MASTERY_GRANDMASTER -> 8;
            default -> throw new AssertionError(c.mastery);
        };

        Actor actor = pActors.get(c.target.id());
        if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_EARTH)) {
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_SLOWED, duration, power);
            provokeWithSparkles(actor);
        }
        return true;
    }

    private static boolean charm(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (!actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_MIND))
            return true;

        Duration duration = switch (c.mastery) {
            case MASTERY_NOVICE -> {
                assert c.info.overrideSkillValue.exists(); // Novice charm only comes from Wand of Charms.
                yield fromMinutes(5 * c.level);
            }
            case MASTERY_EXPERT -> fromMinutes(5 * c.level);
            case MASTERY_MASTER -> fromMinutes(10 * c.level);
            case MASTERY_GRANDMASTER -> fromYears(1); // Until the party leaves the map.
            default -> throw new AssertionError(c.mastery);
        };
        actor.buffs.get(ActorBuff.ACTOR_BUFF_BERSERK).Reset();
        actor.buffs.get(ActorBuff.ACTOR_BUFF_ENSLAVED).Reset();
        applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_CHARM, duration, 0);
        showOnActor(c, actor);
        return true;
    }

    private static boolean shrinkingRay(SpellCast c) {
        initSpellSprite(c);
        aimFromParty(c);
        c.sprite.uSpellID = SpellId.SPELL_FIRE_PROTECTION_FROM_FIRE; // TODO: spell_id different?
        haltInTurnBased(c.sprite);
        launchAtTarget(c);
        return true;
    }

    private static void closeEnchantScreenSoon() {
        Mm7_data.AfterEnchClickEventId = UIMessageType.UIMSG_Escape;
        Mm7_data.AfterEnchClickEventSecondParam = 0;
        Mm7_data.AfterEnchClickEventTimeout = fromRealtimeSeconds(1); // Long enough for the message to be read.
    }

    private static boolean enchantWeapon(SpellCast c) {
        Item item = targetCharacter(c).inventory.entry(c.info.targetInventoryIndex).get();
        item.UpdateTempBonus(playingTime());
        if (item.itemId == ItemId.ITEM_BLASTER || item.itemId == ItemId.ITEM_BLASTER_RIFLE || item.IsBroken()
                || item.rarity() != ItemRarity.RARITY_COMMON
                || item.specialEnchantment != ItemEnchantment.ITEM_ENCHANTMENT_NULL
                || item.standardEnchantment != null || !item.isWeapon()) {
            closeEnchantScreenSoon();
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);
        }

        if (c.info.uSpellID == SpellId.SPELL_FIRE_FIRE_AURA) {
            item.specialEnchantment = switch (c.mastery) {
                case MASTERY_NOVICE -> ItemEnchantment.ITEM_ENCHANTMENT_OF_FIRE;
                case MASTERY_EXPERT -> ItemEnchantment.ITEM_ENCHANTMENT_OF_FLAME;
                case MASTERY_MASTER, MASTERY_GRANDMASTER -> ItemEnchantment.ITEM_ENCHANTMENT_OF_INFERNOS;
                default -> throw new AssertionError(c.mastery);
            };
            item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_RED);
        } else {
            item.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_VAMPIRIC;
            item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_PURPLE);
        }

        if (c.mastery != MASTERY_GRANDMASTER) {
            item.enchantmentExpirationTime = playingTime().plus(fromHours(c.level));
            item.flags = item.flags.with(ItemFlag.ITEM_TEMP_BONUS);
        }
        Mm7_data.ItemEnchantmentTimer = fromRealtimeSeconds(2);
        return true;
    }

    private static boolean regeneration(SpellCast c) {
        int power = switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> 1;
            case MASTERY_MASTER -> 3;
            case MASTERY_GRANDMASTER -> 10;
            default -> throw new AssertionError(c.mastery);
        };
        playerAnim(c, c.info.targetCharacterIndex);
        applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_REGENERATION, fromHours(c.level),
                power);
        return true;
    }

    private static boolean protection(SpellCast c, PartyBuff buff) {
        partyAnim(c);
        applyPartyBuff(c, buff, fromHours(c.level), c.mastery.value() * c.level);
        return true;
    }

    private static boolean haste(SpellCast c) {
        Duration duration = fromHours(1).plus(fromMinutes(switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> c.level;
            case MASTERY_MASTER -> 3 * c.level;
            case MASTERY_GRANDMASTER -> 4 * c.level;
            default -> throw new AssertionError(c.mastery);
        }));

        // Mana is spent even though the spell has no effect on a weak party.
        for (OeCharacter character : pParty.pCharacters) {
            if (character.conditions.has(Condition.CONDITION_WEAK))
                return failSpell(c, LstrId.LSTR_SPELL_FAILED);
        }
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_HASTE, duration, 0);
        partyAnim(c);
        return true;
    }

    private static Duration longBuffDuration(SpellCast c) {
        return switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> fromHours(1).plus(fromMinutes(5 * c.level));
            case MASTERY_MASTER -> fromHours(1).plus(fromMinutes(15 * c.level));
            case MASTERY_GRANDMASTER -> fromHours(c.level + 1);
            default -> throw new AssertionError(c.mastery);
        };
    }

    private static boolean bless(SpellCast c) {
        Duration duration = longBuffDuration(c);
        int power = c.level + 5;
        if (c.mastery == MASTERY_NOVICE) {
            playerAnim(c, c.info.targetCharacterIndex);
            applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_BLESS, duration, power);
        } else {
            for (OeCharacter character : pParty.pCharacters)
                applyCharacterBuff(c, character, CharacterBuff.CHARACTER_BUFF_BLESS, duration, power);
            partyAnim(c);
        }
        return true;
    }

    private static boolean spiritLash(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (actor.pos.minus(pParty.pos).length() > meleeRange)
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        initSpellSprite(c);
        damageActor(createOnActor(c, actor), c.target.id());
        return true;
    }

    private static boolean longPartyBuff(SpellCast c, PartyBuff buff, int power) {
        Duration duration = longBuffDuration(c);
        partyAnim(c);
        applyPartyBuff(c, buff, duration, power);
        return true;
    }

    private static boolean immolation(SpellCast c) {
        Duration duration = switch (c.mastery) {
            case MASTERY_MASTER -> fromMinutes(c.level);
            case MASTERY_GRANDMASTER -> fromMinutes(10 * c.level);
            default -> throw new AssertionError(c.mastery);
        };
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_IMMOLATION, duration, c.level, c.info.casterCharacterIndex);
        return true;
    }

    /** Meteor Shower and Starburst, projectiles falling from the sky. */
    private static boolean skyShower(SpellCast c, int count, LstrId indoorMessage) {
        if (isIndoors())
            return failUncast(c, indoorMessage);

        boolean onActor = hasActorTarget(c); // A quick cast can specify the target.
        Vec3f center;
        if (onActor) {
            center = pActors.get(c.target.id()).pos;
        } else {
            center = pParty.pos.plus(new Vec3f(2048 * Camera3D.pCamera3D._yawRotationCosine,
                    2048 * Camera3D.pCamera3D._yawRotationSine, 0));
        }

        int j = 0;
        int k = 0;
        for (int i = 0; i < count; i++) {
            int originHeight = grng.random(1000);
            int pitch = TrigTableLookup.TrigLUT.atan2((int) Math.sqrt(j * j + k * k), originHeight - 2500);
            int yaw = TrigTableLookup.TrigLUT.atan2(j, k);
            initSpellSprite(c);
            c.sprite.vPosition = center.plus(new Vec3f(0, 0, originHeight + 2500));
            c.sprite.spell_target_pid = onActor ? c.target : new Pid();
            c.sprite.field_60_distance_related_prolly_lod = (byte) stru_50C198._427546(originHeight + 2500);
            c.sprite.uFacing = yaw;
            haltInTurnBased(c.sprite);
            launch(c, yaw, pitch, 0);
            j = grng.random(1024) - 512;
            k = grng.random(1024) - 512;
        }
        return true;
    }

    private static List<Actor> actorsInViewport() {
        return Renderer.render.getActorsInViewport(engine.config.gameplay.MassSpellDepth.value());
    }

    private static boolean inferno(SpellCast c) {
        if (isOutdoors())
            return failUncast(c, LstrId.LSTR_CANT_CAST_INFERNO_OUTDOORS);

        initSpellSprite(c);
        for (Actor actor : actorsInViewport()) {
            damageActor(createOnActor(c, actor), actor.id);
            spellFxRenderer().RenderAsSprite(c.sprite);
        }
        fadeScreen(colorTable.OrangeyRed, 64);
        return true;
    }

    private static boolean wizardEye(SpellCast c) {
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_WIZARD_EYE, fromHours(c.level), 0);
        return true;
    }

    private static boolean featherFall(SpellCast c) {
        Duration duration = switch (c.mastery) {
            case MASTERY_NOVICE -> fromMinutes(5 * c.level);
            case MASTERY_EXPERT -> fromMinutes(10 * c.level);
            case MASTERY_MASTER, MASTERY_GRANDMASTER -> fromHours(c.level);
            default -> throw new AssertionError(c.mastery);
        };
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_FEATHER_FALL, duration, 0);
        return true;
    }

    private static Vec3f prepareSpray(SpellCast c) {
        initSpellSprite(c);
        Vec3f position = partyCastPos();
        c.sprite.uSectorID = sectorAt(position);
        aimAtTarget(c); // uFacing picks the sprite translation, which is the same for all sprites.
        haltInTurnBased(c.sprite);
        return position;
    }

    /** Sprays {@code count} sprites in a fan around the target direction. */
    private static void spray(SpellCast c, int count, Vec3f position, boolean randomizeAnimation) {
        int oneThirdPi = TrigTableLookup.TrigLUT.uIntegerPi / 3;
        int angle = oneThirdPi / -2;
        do {
            c.sprite.vPosition = position; // Create() moves the sprite.
            if (randomizeAnimation)
                c.sprite.timeSinceCreated = Duration.randomRealtimeMilliseconds(grng, 500);
            launchFromCaster(c, angle + c.direction.uYawAngle, c.direction.uPitchAngle);
            angle += oneThirdPi / (count - 1);
        } while (angle <= oneThirdPi / 2);
    }

    private static boolean sparks(SpellCast c) {
        int count = switch (c.mastery) {
            case MASTERY_NOVICE -> 3;
            case MASTERY_EXPERT -> 5;
            case MASTERY_MASTER -> 7;
            case MASTERY_GRANDMASTER -> 9;
            default -> throw new AssertionError(c.mastery);
        };
        Vec3f position = prepareSpray(c);
        c.sprite.uFacing = (short) c.direction.uYawAngle;
        spray(c, count, position, true);
        return true;
    }

    private static boolean poisonSpray(SpellCast c) {
        int shots = switch (c.mastery) {
            case MASTERY_NOVICE -> 1;
            case MASTERY_EXPERT -> 3;
            case MASTERY_MASTER -> 5;
            case MASTERY_GRANDMASTER -> 7;
            default -> throw new AssertionError(c.mastery);
        };
        Vec3f position = prepareSpray(c);
        if (shots == 1) {
            c.sprite.vPosition = position;
            launchAtTarget(c);
        } else {
            spray(c, shots, position, false);
        }
        return true;
    }

    private static boolean sharpmetal(SpellCast c) {
        int blades = switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> 5;
            case MASTERY_MASTER -> 7;
            case MASTERY_GRANDMASTER -> 9;
            default -> throw new AssertionError(c.mastery);
        };
        Vec3f position = prepareSpray(c); // TODO(pskelton): was pParty->uPartyHeight / 2
        spray(c, blades, position, false);
        return true;
    }

    private static boolean jump(SpellCast c) {
        if (pParty.isAirborne())
            return failUncast(c, LstrId.LSTR_CANT_CAST_JUMP_WHILE_AIRBORNE);

        pParty.uFlags = pParty.uFlags.with(PartyFlag.PARTY_FLAG_JUMPING);
        pParty.velocity = new Vec3f(pParty.velocity.x(), pParty.velocity.y(), 1000);
        pParty.pos = pParty.pos.plus(new Vec3f(0, 0, 5));
        return true;
    }

    private static boolean invisibility(SpellCast c) {
        Duration duration;
        int power;
        switch (c.mastery) {
            case MASTERY_MASTER -> {
                duration = fromMinutes(10 * c.level);
                power = 3 * c.level;
            }
            case MASTERY_GRANDMASTER -> {
                duration = fromHours(c.level);
                power = 4 * c.level;
            }
            default -> throw new AssertionError(c.mastery);
        }

        if (pParty.GetRedOrYellowAlert())
            return failUncast(c, LstrId.LSTR_THERE_ARE_HOSTILE_CREATURES_NEARBY);

        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_INVISIBILITY, duration, power);
        return true;
    }

    private static boolean canFlyOrWaterWalk(SpellCast c) {
        return c.player.GetMaxMana() != 0 || engine.config.debug.AllMagic.value();
    }

    private static boolean fly(SpellCast c) {
        if (isIndoors())
            return failUncast(c, LstrId.LSTR_CAN_NOT_CAST_FLY_INDOORS);
        if (!canFlyOrWaterWalk(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        applyPartyBuff(c, PartyBuff.PARTY_BUFF_FLY, fromHours(c.level), 0, c.info.casterCharacterIndex);
        pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY).isGM = c.mastery == MASTERY_GRANDMASTER;
        return true;
    }

    private static boolean waterWalk(SpellCast c) {
        if (!canFlyOrWaterWalk(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Duration duration = switch (c.mastery) {
            case MASTERY_NOVICE -> fromMinutes(5 * c.level);
            case MASTERY_EXPERT -> fromMinutes(10 * c.level);
            case MASTERY_MASTER, MASTERY_GRANDMASTER -> fromHours(c.level);
            default -> throw new AssertionError(c.mastery);
        };
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_WATER_WALK, duration, 0, c.info.casterCharacterIndex);
        pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_WATER_WALK).isGM = c.mastery == MASTERY_GRANDMASTER;
        return true;
    }

    private static Duration cureDuration(SpellCast c) {
        return switch (c.mastery) {
            case MASTERY_NOVICE -> fromMinutes(3 * c.level);
            case MASTERY_EXPERT -> fromHours(c.level);
            case MASTERY_MASTER -> fromDays(c.level);
            case MASTERY_GRANDMASTER -> new Duration();
            default -> throw new AssertionError(c.mastery);
        };
    }

    /** Lifts the conditions that haven't lasted longer than the skill can handle. Grandmasters lift any. */
    private static void liftConditions(SpellCast c, OeCharacter target, Condition... conditions) {
        Duration duration = cureDuration(c);
        for (Condition condition : conditions) {
            if (c.mastery == MASTERY_GRANDMASTER) {
                target.conditions.reset(condition);
            } else {
                target.DiscardConditionIfLastsLongerThan(condition, playingTime().minus(duration));
            }
        }
    }

    private static boolean cure(SpellCast c, Condition... conditions) {
        OeCharacter target = targetCharacter(c);
        if (target.conditions.hasAny(conditions))
            liftConditions(c, target, conditions);
        return true;
    }

    private static boolean cureWithAnim(SpellCast c, Condition... conditions) {
        playerAnim(c, c.info.targetCharacterIndex);
        return cure(c, conditions);
    }

    private static boolean removeCurse(SpellCast c) {
        OeCharacter target = targetCharacter(c);
        if (target.conditions.has(Condition.CONDITION_CURSED)) {
            liftConditions(c, target, Condition.CONDITION_CURSED);
            if (!target.conditions.has(Condition.CONDITION_CURSED))
                playerAnim(c, c.info.targetCharacterIndex);
        }
        return true;
    }

    private static boolean raiseDead(SpellCast c) {
        OeCharacter target = targetCharacter(c);
        if (target.conditions.has(Condition.CONDITION_DEAD)) {
            target.health = 1;
            liftConditions(c, target, Condition.CONDITION_DEAD, Condition.CONDITION_UNCONSCIOUS);
            target.SetCondition(Condition.CONDITION_WEAK, 0);
        }
        return true;
    }

    private static boolean resurrection(SpellCast c) {
        OeCharacter target = targetCharacter(c);
        if (target.conditions.hasAny(Condition.CONDITION_ERADICATED, Condition.CONDITION_DEAD)) {
            if (!target.conditions.has(Condition.CONDITION_WEAK))
                target.playReaction(SpeechId.SPEECH_WEAK);
            liftConditions(c, target, Condition.CONDITION_ERADICATED, Condition.CONDITION_DEAD,
                    Condition.CONDITION_UNCONSCIOUS);
            target.SetCondition(Condition.CONDITION_WEAK, 1);
            target.health = 1;
            playerAnim(c, c.info.targetCharacterIndex);
        }
        return true;
    }

    private static boolean cureInsanity(SpellCast c) {
        playerAnim(c, c.info.targetCharacterIndex);
        OeCharacter target = targetCharacter(c);
        if (target.conditions.has(Condition.CONDITION_INSANE)) {
            if (!target.conditions.has(Condition.CONDITION_WEAK))
                target.playReaction(SpeechId.SPEECH_WEAK);
            liftConditions(c, target, Condition.CONDITION_INSANE);
            target.SetCondition(Condition.CONDITION_WEAK, 0);
        }
        return true;
    }

    private static boolean awaken(SpellCast c) {
        Duration duration = cureDuration(c);
        for (OeCharacter character : pParty.pCharacters) {
            if (c.mastery == MASTERY_GRANDMASTER) {
                if (character.conditions.has(Condition.CONDITION_SLEEP)) {
                    character.conditions.reset(Condition.CONDITION_SLEEP);
                    character.playReaction(SpeechId.SPEECH_AWAKEN);
                }
            } else if (character.DiscardConditionIfLastsLongerThan(Condition.CONDITION_SLEEP,
                    playingTime().minus(duration))) {
                character.playReaction(SpeechId.SPEECH_AWAKEN);
            }
        }
        return true;
    }

    private static boolean rechargeItem(SpellCast c) {
        Item item = targetCharacter(c).inventory.entry(c.info.targetInventoryIndex).get();
        if (item == null || !item.isWand() || item.IsBroken()) {
            closeEnchantScreenSoon();
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);
        }

        double factor = switch (c.mastery) {
            case MASTERY_NOVICE, MASTERY_EXPERT -> c.level * 0.0099999998 + 0.5;
            case MASTERY_MASTER -> c.level * 0.0099999998 + 0.69999999;
            case MASTERY_GRANDMASTER -> c.level * 0.0099999998 + 0.80000001;
            default -> 0.0;
        };
        int newCharges = (int) (item.maxCharges * Math.min(factor, 1.0));

        // A wand never loses charges.
        boolean chargeFailed = newCharges <= item.numCharges;
        if (!chargeFailed) {
            item.maxCharges = newCharges;
            item.numCharges = newCharges;
        }

        if (newCharges <= 0 || chargeFailed) {
            closeEnchantScreenSoon();
            return failSpell(c, chargeFailed ? LstrId.LSTR_WAND_ALREADY_CHARGED : LstrId.LSTR_SPELL_FAILED);
        }

        item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_GREEN);
        Mm7_data.ItemEnchantmentTimer = fromRealtimeSeconds(2);
        return true;
    }

    private static void breakItem(Item item) {
        if (!item.flags.has(ItemFlag.ITEM_HARDENED))
            item.SetBroken();
    }

    // See https://www.gog.com/forum/might_and_magic_series/a_little_enchant_item_testing_in_mm7,
    // http://www.pottsland.com/mm6/enchant.shtml and STDITEMS.txt and SPCITEMS.txt in Events.lod.
    private static boolean enchantItem(SpellCast c) {
        int successChancePercent = 10 * c.level;
        int rnd = grng.random(100);
        OeCharacter target = targetCharacter(c);
        Item item = target.inventory.entry(c.info.targetInventoryIndex).get();
        ItemType equipType = ItemTable.pItemTable.items.get(item.itemId).type;

        assert c.mastery != MASTERY_NOVICE && c.mastery != MASTERY_EXPERT; // Enchant item is a master level spell.

        boolean itemNotBroken = true;
        boolean enchanted = false;
        if ((c.mastery == MASTERY_MASTER || c.mastery == MASTERY_GRANDMASTER)
                && ItemEnumFunctions.isRegular(item.itemId)
                && item.specialEnchantment == ItemEnchantment.ITEM_ENCHANTMENT_NULL
                && item.standardEnchantment == null && item.standardEnchantmentStrength == 0 && !item.IsBroken()) {
            boolean weapon = ItemEnumFunctions.isWeapon(equipType);
            if ((item.GetValue() < 450 && !weapon) || (item.GetValue() < 250 && weapon)) {
                breakItem(item); // Items of low value break.
                itemNotBroken = false;
            } else if (rnd >= successChancePercent) {
                breakItem(item);
            } else {
                // Weapons only get special enchantments, other items can get either kind.
                if (rnd < 80 && ItemEnumFunctions.isPassiveEquipment(equipType)) {
                    addStandardEnchantment(c, item, equipType);
                } else {
                    addSpecialEnchantment(c, item, equipType);
                }
                item.flags = item.flags.with(ItemFlag.ITEM_AURA_EFFECT_BLUE);
                Mm7_data.ItemEnchantmentTimer = fromRealtimeSeconds(2);
                enchanted = true;
            }
        }

        if (!enchanted) {
            target.playReaction(SpeechId.SPEECH_SPELL_FAILED);
            return failSpell(c, itemNotBroken
                    ? LstrId.LSTR_SPELL_FAILED : LstrId.LSTR_ITEM_IS_NOT_OF_HIGH_ENOUGH_QUALITY);
        }
        return true;
    }

    private static void addStandardEnchantment(SpellCast c, Item item, ItemType equipType) {
        Segment<Attribute> attributes = CharacterEnumFunctions.allEnchantableAttributes();
        int[] weights = new int[attributes.size()];
        for (int i = 0; i < attributes.size(); i++) {
            var data = ItemTable.pItemTable.standardEnchantments.get(attributes.get(i));
            if (!data.attributeName.isEmpty())
                weights[i] = data.chanceByItemType.get(equipType);
        }
        item.standardEnchantment = attributes.get(pickWeighted(weights));

        // TODO: the strength ranges are guesswork and need checking.
        item.standardEnchantmentStrength = c.mastery == MASTERY_MASTER ? grng.random(6) + 3 : grng.random(7) + 6;
    }

    private static void addSpecialEnchantment(SpellCast c, Item item, ItemType equipType) {
        Segment<ItemEnchantment> enchantments = ItemTable.pItemTable.specialEnchantments.indices();
        int[] weights = new int[enchantments.size()];
        for (int i = 0; i < enchantments.size(); i++) {
            var data = ItemTable.pItemTable.specialEnchantments.get(enchantments.get(i));
            if (data.description.isEmpty() || data.enchantmentLevel == 3
                    || (c.mastery == MASTERY_MASTER && data.enchantmentLevel != 0))
                continue;
            weights[i] = data.chanceByItemType.get(equipType);
        }
        item.specialEnchantment = enchantments.get(pickWeighted(weights));
    }

    /** Returns a random index, with the chance of each index being proportional to its weight. */
    static int pickWeighted(int[] weights) {
        int sum = 0;
        for (int weight : weights)
            sum += weight;

        int target = grng.random(sum) + 1;
        int current = 0;
        for (int i = 0; i < weights.length; i++) {
            current += weights[i];
            if (current >= target)
                return i;
        }
        throw new AssertionError("Nothing to pick from");
    }

    private static boolean rockBlast(SpellCast c) {
        initSpellSprite(c);
        aimFromParty(c);
        c.sprite.uFacing = pParty._viewYaw;
        haltInTurnBased(c.sprite);
        launchFromCaster(c, pParty._viewYaw, pParty._viewPitch);
        return true;
    }

    private static boolean deathBlossom(SpellCast c) {
        if (isIndoors())
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        c.sprite.spriteId = SpriteId.SPRITE_SPELL_EARTH_DEATH_BLOSSOM;
        initSpellSprite(c);
        c.sprite.vPosition = partyCastPos();
        c.sprite.spell_target_pid = c.target;
        c.sprite.uFacing = (short) pParty._viewYaw;
        haltInTurnBased(c.sprite);
        launch(c, pParty._viewYaw, TrigTableLookup.TrigLUT.uIntegerHalfPi / 2, 0);
        return true;
    }

    private static boolean detectLife(SpellCast c) {
        Duration duration = switch (c.mastery) {
            case MASTERY_NOVICE -> fromMinutes(10 * c.level);
            case MASTERY_EXPERT -> fromMinutes(30 * c.level);
            case MASTERY_MASTER, MASTERY_GRANDMASTER -> fromHours(c.level);
            default -> throw new AssertionError(c.mastery);
        };
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_DETECT_LIFE, duration, 0);
        return true;
    }

    private static boolean fate(SpellCast c) {
        int power = switch (c.mastery) {
            case MASTERY_NOVICE -> c.level;
            case MASTERY_EXPERT -> 2 * c.level;
            case MASTERY_MASTER -> 4 * c.level;
            case MASTERY_GRANDMASTER -> 6 * c.level;
            default -> throw new AssertionError(c.mastery);
        };
        if (!c.info.targetPid.isValid()) {
            playerAnim(c, c.info.targetCharacterIndex);
            applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_FATE, fromMinutes(5), power);
        } else if (c.info.targetPid.type() == ObjectType.OBJECT_Actor) {
            Actor actor = pActors.get(c.info.targetPid.id());
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_FATE, fromMinutes(5), power);
            provokeWithSparkles(actor);
        }
        return true;
    }

    private static boolean preservation(SpellCast c) {
        Duration duration = fromHours(1).plus(fromMinutes(switch (c.mastery) {
            case MASTERY_EXPERT, MASTERY_MASTER -> 5 * c.level;
            case MASTERY_GRANDMASTER -> 15 * c.level;
            default -> throw new AssertionError(c.mastery);
        }));

        if (c.mastery == MASTERY_EXPERT) {
            playerAnim(c, c.info.targetCharacterIndex);
            applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_PRESERVATION, duration, 0);
        } else {
            for (OeCharacter character : pParty.pCharacters)
                applyCharacterBuff(c, character, CharacterBuff.CHARACTER_BUFF_PRESERVATION, duration, 0);
            partyAnim(c);
        }
        return true;
    }

    private static boolean turnUndead(SpellCast c) {
        Duration duration = fromMinutes(switch (c.mastery) {
            case MASTERY_NOVICE -> 3 + c.level;
            case MASTERY_EXPERT -> 3 + 3 * c.level;
            case MASTERY_MASTER, MASTERY_GRANDMASTER -> 3 + 5 * c.level;
            default -> throw new AssertionError(c.mastery);
        });

        c.sprite.spriteId = SpriteId.SPRITE_SPELL_SPIRIT_TURN_UNDEAD_1;
        initSpellSprite(c);
        for (Actor actor : actorsInViewport()) {
            if (!isUndead(actor))
                continue;
            createOnActor(c, actor);
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_AFRAID, duration, 0);
        }
        fadeScreen(colorTable.White, 192);
        return true;
    }

    private static boolean canShareLife(OeCharacter character) {
        return character.conditions.hasNone(Condition.CONDITION_DEAD, Condition.CONDITION_PETRIFIED,
                Condition.CONDITION_ERADICATED);
    }

    private static boolean sharedLife(SpellCast c) {
        int life = (c.mastery == MASTERY_GRANDMASTER ? 4 : 3) * c.level;
        int sharers = 0;
        for (OeCharacter character : pParty.pCharacters) {
            if (canShareLife(character)) {
                life += character.health;
                sharers++;
            }
        }
        int meanLife = life / sharers;
        for (int i = 0; i < pParty.pCharacters.length; i++) {
            OeCharacter character = pParty.pCharacters[i];
            if (!canShareLife(character))
                continue;
            character.health = Math.min(meanLife, character.GetMaxHealth());
            if (character.health > 0)
                character.conditions.reset(Condition.CONDITION_UNCONSCIOUS);
            playerAnim(c, i);
        }
        return true;
    }

    private static boolean telepathy(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (!actor.ActorHasItem())
            actor.SetRandomGoldIfTheresNoItem();

        int gold = actor.items[3].isGold() ? actor.items[3].goldAmount : 0;

        Item item = new Item();
        if (actor.carriedItemId != ItemId.ITEM_NULL) {
            item.itemId = actor.carriedItemId;
        } else {
            for (Item actorItem : actor.items) {
                if (actorItem.itemId != ItemId.ITEM_NULL && actorItem.type() != ItemType.ITEM_TYPE_GOLD)
                    item.assign(actorItem);
            }
        }

        boolean hasItem = item.itemId != ItemId.ITEM_NULL;
        if (gold > 0) {
            engine._statusBar.setEvent(hasItem
                    ? "(" + item.GetDisplayName() + "), and " + gold + " gold"
                    : gold + " gold");
        } else if (hasItem) {
            engine._statusBar.setEvent("(" + item.GetDisplayName() + ")");
        } else {
            engine._statusBar.nothingHere();
        }

        showOnActor(c, actor);
        return true;
    }

    private static boolean berserk(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Duration duration = switch (c.mastery) {
            case MASTERY_EXPERT -> fromMinutes(5 * c.level);
            case MASTERY_MASTER -> fromMinutes(10 * c.level);
            // TODO: is this correct? The spell description says that the effect is infinite.
            case MASTERY_GRANDMASTER -> fromHours(1);
            default -> throw new AssertionError(c.mastery);
        };

        Actor actor = pActors.get(c.target.id());
        if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_MIND)) {
            actor.buffs.get(ActorBuff.ACTOR_BUFF_CHARM).Reset();
            actor.buffs.get(ActorBuff.ACTOR_BUFF_ENSLAVED).Reset();
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_BERSERK, duration, 0);
            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
        }
        showOnActor(c, actor);
        return true;
    }

    private static boolean enslave(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Actor actor = pActors.get(c.target.id());
        if (isUndead(actor))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_MIND)) {
            actor.buffs.get(ActorBuff.ACTOR_BUFF_BERSERK).Reset();
            actor.buffs.get(ActorBuff.ACTOR_BUFF_CHARM).Reset();
            applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_ENSLAVED, fromMinutes(10 * c.level), 0);
        }
        showOnActor(c, actor);
        return true;
    }

    private static boolean massFear(SpellCast c) {
        Duration duration = fromMinutes((c.mastery == MASTERY_GRANDMASTER ? 5 : 3) * c.level);

        c.sprite.spriteId = SpriteId.SPRITE_SPELL_MIND_MASS_FEAR_1;
        initSpellSprite(c);
        for (Actor actor : actorsInViewport()) {
            if (isUndead(actor))
                continue;
            createOnActor(c, actor);
            if (actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_MIND))
                applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_AFRAID, duration, 0);
        }
        fadeScreen(colorTable.Night, 192);
        return true;
    }

    private static boolean telekinesis(SpellCast c) {
        if (!c.target.isValid())
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        int id = c.target.id();
        switch (c.target.type()) {
            case OBJECT_Sprite -> {
                Item item = pSpriteObjects.get(id).containing_item;
                if (item.isGold()) {
                    pParty.partyFindsGold(item.goldAmount, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
                } else {
                    engine._statusBar.setEvent(LstrId.LSTR_YOU_FOUND_AN_ITEM_S,
                            ItemTable.pItemTable.items.get(item.itemId).unidentifiedName);
                    if (!pParty.addItemToParty(item))
                        pParty.setHoldingItem(item);
                }
                SpriteObject.Remove(id);
            }
            case OBJECT_Actor -> pActors.get(id).LootActor();
            case OBJECT_Decoration -> useDecoration(c.target);
            case OBJECT_Face -> {
                Mm7_data.OpenedTelekinesis = true;
                int event = isIndoors()
                        ? IndoorLocation.pIndoor.faces.get(id).eventId
                        : OutdoorLocation.pOutdoor.face(c.target).eventId;
                Processor.runEvent(new EvtContext(EvtSource.EVT_SOURCE_MAP, event, c.target));
            }
            default -> {
            }
        }
        return true;
    }

    private static void useDecoration(Pid pid) {
        Mm7_data.OpenedTelekinesis = true;
        LevelDecoration decoration = LevelDecoration.pLevelDecorations.get(pid.id());
        if (decoration.uEventID != 0) {
            Processor.runEvent(new EvtContext(EvtSource.EVT_SOURCE_MAP, decoration.uEventID, pid));
            decoration.uFlags = decoration.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_VISIBLE_ON_MAP);
        } else if (decoration.IsInteractive()) {
            // 380 is the MM7 dispatch base, see EVENT_ChangeEvent.
            int eventId = (engine._persistentVariables.decorVars[decoration.eventVarId] & 0xFF) + 380;
            Processor.runEvent(new EvtContext(EvtSource.EVT_SOURCE_GLOBAL, eventId, pid));
        }
    }

    private static boolean firstAid(SpellCast c) {
        int heal = switch (c.mastery) {
            case MASTERY_NOVICE -> 2 * c.level + 5;
            case MASTERY_EXPERT -> 3 * c.level + 5;
            case MASTERY_MASTER -> 4 * c.level + 5;
            case MASTERY_GRANDMASTER -> 5 * c.level + 5;
            default -> throw new AssertionError(c.mastery);
        };
        if (!c.info.targetPid.isValid()) {
            targetCharacter(c).Heal(heal);
            playerAnim(c, c.info.targetCharacterIndex);
        } else if (c.info.targetPid.type() == ObjectType.OBJECT_Actor) {
            Actor actor = pActors.get(c.info.targetPid.id());
            if (actor.aiState != AIState.Dead && actor.aiState != AIState.Dying && actor.aiState != AIState.Disabled
                    && actor.aiState != AIState.Removed) {
                actor.hp = (short) Math.min(actor.hp + heal, actor.monsterInfo.hp);
            }
        }
        return true;
    }

    private static boolean protectionFromMagic(SpellCast c) {
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC, fromHours(c.level), c.level);
        return true;
    }

    private static boolean hammerhands(SpellCast c) {
        Duration duration = fromHours(c.level);
        if (c.mastery == MASTERY_GRANDMASTER) {
            partyAnim(c);
            for (OeCharacter character : pParty.pCharacters)
                applyCharacterBuff(c, character, CharacterBuff.CHARACTER_BUFF_HAMMERHANDS, duration, c.level);
        } else {
            playerAnim(c, c.info.targetCharacterIndex);
            applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_HAMMERHANDS, duration, c.level);
        }
        return true;
    }

    private static boolean powerCure(SpellCast c) {
        for (OeCharacter character : pParty.pCharacters)
            character.Heal(5 * c.level + 10);
        partyAnim(c);
        return true;
    }

    private static boolean dispelMagic(SpellCast c) {
        c.recovery = c.recovery.minus(fromTicks(c.level));
        c.sprite.spriteId = SpriteId.SPRITE_SPELL_LIGHT_DISPEL_MAGIC_1;
        initSpellSprite(c);
        for (Actor actor : actorsInViewport()) {
            createOnActor(c, actor);
            for (ActorBuff buff : actor.buffs.indices())
                actor.buffs.get(buff).Reset();
        }
        fadeScreen(colorTable.VibrantGreen, 192);
        return true;
    }

    private static boolean summonElemental(SpellCast c) {
        Duration duration = fromMinutes((c.mastery == MASTERY_EXPERT ? 5 : 15) * c.level);
        int maxSummons = switch (c.mastery) {
            case MASTERY_EXPERT -> 1;
            case MASTERY_MASTER -> 3;
            case MASTERY_GRANDMASTER -> 5;
            default -> throw new AssertionError(c.mastery);
        };

        Pid caster = Pid.character(c.info.casterCharacterIndex);
        long summoned = pActors.stream()
                .filter(actor -> actor.aiState != AIState.Dead && actor.aiState != AIState.Removed
                        && actor.aiState != AIState.Disabled && caster.equals(actor.summonerId))
                .count();
        if (summoned >= maxSummons)
            return failUncast(c, LstrId.LSTR_THIS_CHARACTER_CANT_SUMMON_ANY_MORE);

        Actor.Spawn_Light_Elemental(c.info.casterCharacterIndex, c.mastery, duration);
        return true;
    }

    private static boolean dayOfTheGods(SpellCast c) {
        int multiplier = switch (c.mastery) {
            case MASTERY_EXPERT -> 3;
            case MASTERY_MASTER -> 4;
            case MASTERY_GRANDMASTER -> 5;
            default -> throw new AssertionError(c.mastery);
        };
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_DAY_OF_GODS, fromHours(multiplier * c.level),
                multiplier * c.level + 10);
        return true;
    }

    private static boolean prismaticLight(SpellCast c) {
        if (isOutdoors())
            return failUncast(c, LstrId.LSTR_CANT_CAST_PRISMATIC_LIGHT_OUTDOORS);

        c.sprite.spriteId = SpriteId.SPRITE_SPELL_LIGHT_PRISMATIC_LIGHT_1;
        initSpellSprite(c);
        for (Actor actor : actorsInViewport())
            damageActor(createOnActor(c, actor), actor.id);
        spellFxRenderer()._4A8BFC_prismatic_light();
        return true;
    }

    private static boolean dayOfProtection(SpellCast c) {
        int multiplier = switch (c.mastery) {
            case MASTERY_MASTER -> 4;
            case MASTERY_GRANDMASTER -> 5;
            default -> throw new AssertionError(c.mastery);
        };
        Duration duration = fromHours(multiplier * c.level);
        int power = multiplier * c.level;
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_BODY, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_MIND, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_FIRE, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_WATER, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_AIR, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_RESIST_EARTH, duration, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_FEATHER_FALL, duration, 0);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_WIZARD_EYE, duration, 0);
        return true;
    }

    private static boolean hourOfPower(SpellCast c) {
        // The buffs get the same power as their single spell versions.
        int power = c.level + 5;
        int multiplier = switch (c.mastery) {
            case MASTERY_MASTER -> 4;
            case MASTERY_GRANDMASTER -> 5;
            default -> throw new AssertionError(c.mastery);
        };
        int time = multiplier * c.level;
        Duration haste = fromHours(1).plus(fromMinutes((c.mastery == MASTERY_MASTER ? 3 : 4) * time));
        Duration other = fromHours(1).plus(fromMinutes(15 * time));

        boolean anyWeak = false;
        for (OeCharacter character : pParty.pCharacters) {
            applyCharacterBuff(c, character, CharacterBuff.CHARACTER_BUFF_BLESS, other, power);
            anyWeak |= character.conditions.has(Condition.CONDITION_WEAK);
        }
        partyAnim(c);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_HEROISM, other, power);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_SHIELD, other, 0);
        applyPartyBuff(c, PartyBuff.PARTY_BUFF_STONE_SKIN, other, power);
        if (!anyWeak)
            applyPartyBuff(c, PartyBuff.PARTY_BUFF_HASTE, haste, 0);
        return true;
    }

    private static boolean divineIntervention(SpellCast c) {
        if (c.player.uNumDivineInterventionCastsThisDay >= 3)
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        for (OeCharacter character : pParty.pCharacters) {
            for (Condition condition : CharacterEnumFunctions.allConditions()) {
                if (condition != Condition.CONDITION_ZOMBIE) // Vanilla MM7 doesn't cure zombies here.
                    character.conditions.reset(condition);
            }
            character.health = character.GetMaxHealth();
            character.mana = character.GetMaxMana();
        }
        partyAnim(c);
        c.player.sAgeModifier = (short) Math.min(c.player.sAgeModifier + 10, 120);
        c.recovery = fromTicks(5 * c.level);
        ++c.player.uNumDivineInterventionCastsThisDay;
        return true;
    }

    private static boolean reanimate(SpellCast c) {
        int levelLimit = switch (c.mastery) {
            case MASTERY_NOVICE -> 2 * c.level;
            case MASTERY_EXPERT -> 3 * c.level;
            case MASTERY_MASTER -> 4 * c.level;
            case MASTERY_GRANDMASTER -> 5 * c.level;
            default -> throw new AssertionError(c.mastery);
        };

        if (!c.info.targetPid.isValid()) {
            reanimateCharacter(c);
            return true;
        }

        int monsterId = c.info.targetPid.id();
        if (monsterId == -1)
            return failSpell(c, LstrId.LSTR_NO_VALID_TARGET_EXISTS);
        Actor actor = pActors.get(monsterId);
        if (actor.hp > 0 || (actor.aiState != AIState.Dead && actor.aiState != AIState.Dying))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        c.sprite.spriteId = SpriteId.SPRITE_SPELL_DARK_REANIMATE_1;
        initSpellSprite(c);
        createOnActor(c, actor);

        // The spell counts as cast even on monsters that are too strong for it.
        if (actor.monsterInfo.level <= levelLimit) {
            Actor.resurrect(monsterId);
            int hpLimit = levelLimit * 10;
            if (actor.hp > hpLimit)
                actor.hp = (short) hpLimit;
        }
        return true;
    }

    private static void reanimateCharacter(SpellCast c) {
        playerAnim(c, c.info.targetCharacterIndex);
        OeCharacter target = targetCharacter(c);
        if (!target.IsDead() || target.IsEradicated() || target.IsZombie())
            return;

        if (target.classType == CharacterClass.CLASS_LICH) {
            // A Lich is already undead and rises as itself, at a zombie's half health cap.
            target.conditions.reset(Condition.CONDITION_DEAD);
            target.conditions.reset(Condition.CONDITION_UNCONSCIOUS);
            target.health = target.GetMaxHealth() / 2;
        } else {
            // TODO(captainurist): this also cures petrification, disease, insanity and the rest, as vanilla MM7 does.
            // It should clear only death, like the Lich branch.
            target.conditions.resetAll();
            target.health = target.GetMaxHealth();
            target.SetCondition(Condition.CONDITION_ZOMBIE, 1);
        }
        target.mana = 0;
    }

    private static boolean controlUndead(SpellCast c) {
        if (!hasActorTarget(c))
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        Duration duration = switch (c.mastery) {
            case MASTERY_EXPERT -> fromMinutes(3 * c.level);
            case MASTERY_MASTER -> fromMinutes(5 * c.level);
            case MASTERY_GRANDMASTER -> fromYears(1); // Until the party leaves the map.
            default -> throw new AssertionError(c.mastery);
        };

        Actor actor = pActors.get(c.target.id());
        if (!isUndead(actor) || !actor.DoesDmgTypeDoDamage(DamageType.DAMAGE_DARK))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        actor.buffs.get(ActorBuff.ACTOR_BUFF_BERSERK).Reset();
        actor.buffs.get(ActorBuff.ACTOR_BUFF_CHARM).Reset();
        applyActorBuff(c, actor, ActorBuff.ACTOR_BUFF_ENSLAVED, duration, 0);
        showOnActor(c, actor);
        return true;
    }

    private static boolean sacrifice(SpellCast c) {
        if (MapEnumFunctions.isHirelingsBlockedOnMap(engine._currentLoadedMapId))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        FlatHirelings hirelings = new FlatHirelings();
        hirelings.Prepare();
        // TODO(captainurist): reimplement this in a saner way.
        int flatId = pParty.hirelingScrollPosition + c.info.targetCharacterIndex;
        NPCSacrificeStatus status = hirelings.GetSacrificeStatus(flatId);
        if (hirelings.IsFollower(flatId) || (status != null && status.inProgress))
            return failSpell(c, LstrId.LSTR_SPELL_FAILED);

        status.inProgress = true;
        status.elapsedTime = new Duration();
        IconFrameTable icons = IconFrameTable.pIconsFrameTable;
        status.endTime = icons.animationLength(icons.animationId("spell96"));

        for (OeCharacter character : pParty.pCharacters) {
            character.health = character.GetMaxHealth();
            character.mana = character.GetMaxMana();
        }
        var location = LocationFunctions.currentLocationInfo();
        location.reputation = Math.min(location.reputation + 15, 10000);
        return true;
    }

    private static boolean painReflection(SpellCast c) {
        Duration duration = fromHours(1).plus(fromMinutes(switch (c.mastery) {
            case MASTERY_EXPERT, MASTERY_MASTER -> 5 * c.level;
            case MASTERY_GRANDMASTER -> 15 * c.level;
            default -> throw new AssertionError(c.mastery);
        }));
        int power = c.level + 5;

        if (c.mastery == MASTERY_EXPERT) {
            playerAnim(c, c.info.targetCharacterIndex);
            applyCharacterBuff(c, targetCharacter(c), CharacterBuff.CHARACTER_BUFF_PAIN_REFLECTION, duration, power);
        } else {
            for (OeCharacter character : pParty.pCharacters)
                applyCharacterBuff(c, character, CharacterBuff.CHARACTER_BUFF_PAIN_REFLECTION, duration, power);
            partyAnim(c);
        }
        return true;
    }

    private static boolean souldrinker(SpellCast c) {
        initSpellSprite(c);
        List<Actor> actors = actorsInViewport();
        for (Actor actor : actors)
            damageActor(createOnActor(c, actor), actor.id);

        int drained = actors.size() * (7 * c.level + 25);
        int able = 0;
        for (OeCharacter character : pParty.pCharacters) {
            if (character.CanAct())
                able++;
        }
        for (int i = 0; i < pParty.pCharacters.length; i++) {
            OeCharacter character = pParty.pCharacters[i];
            if (!character.CanAct())
                continue;
            character.health = Math.min(character.health + drained / able, character.GetMaxHealth());
            playerAnim(c, i);
        }
        fadeScreen(colorTable.Black, 64);
        return true;
    }

    private static boolean armageddon(SpellCast c) {
        if (isIndoors())
            return failUncast(c, LstrId.LSTR_CANT_CAST_ARMAGEDDON_INDOORS);

        int maxCasts = c.mastery == MASTERY_GRANDMASTER ? 4 : 3;
        if (c.player.uNumArmageddonCasts >= maxCasts || pParty.armageddon_timer.isNonZero())
            return failUncast(c, LstrId.LSTR_SPELL_FAILED);

        pParty.armageddon_timer = fromTicks(256);
        pParty.armageddonDamage = c.level;
        pParty.armageddonForceCount = 60;
        ++c.player.uNumArmageddonCasts;
        if (pParty.bTurnBasedModeOn)
            ++TurnEngine.pTurnEngine.pending_actions;

        dropRocks();
        return true;
    }

    // Some flying rocks as decoration. They are in-game objects, so they are rolled with grng.
    // Vanilla spawned 50 rocks in a 4096x4096 units square with speed in [500, 1000).
    private static void dropRocks() {
        int radius = 3200;
        for (int i = 0; i < 250;) {
            int y = grng.randomInSegment(-radius, radius);
            int x = grng.randomInSegment(-radius, radius);
            Vec3f offset = new Vec3f(x, y, 0);
            if (offset.lengthSqr() > radius * radius)
                continue;

            int terrainHeight = (int) OutdoorLocation.pOutdoor.pTerrain.heightByPos(pParty.pos.plus(offset));
            SpriteObject.dropItemAt(SpriteId.SPRITE_SPELL_EARTH_ROCK_BLAST,
                    new Vec3f(x + pParty.pos.x(), y + pParty.pos.y(), terrainHeight + 16.0f),
                    grng.randomInSegment(300, 1400));
            i++;
        }
    }
}
