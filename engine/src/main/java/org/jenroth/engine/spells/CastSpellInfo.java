package org.jenroth.engine.spells;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Mm7_data.IsEnchantingInProgress;
import static org.jenroth.engine.Mm7_data.enchantingActiveCharacter;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_MASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_NOVICE;
import static org.jenroth.engine.objects.Skill.SKILL_BODY;
import static org.jenroth.engine.objects.Skill.SKILL_DARK;
import static org.jenroth.engine.objects.Skill.SKILL_LIGHT;
import static org.jenroth.engine.objects.Skill.SKILL_SPIRIT;
import static org.jenroth.engine.spells.SpellCastFlag.*;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CastTargetedSpell;

import java.util.stream.Stream;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ui.TargetedSpellUI_Actor;
import org.jenroth.gui.ui.TargetedSpellUI_ActorOrCharacter;
import org.jenroth.gui.ui.TargetedSpellUI_Character;
import org.jenroth.gui.ui.TargetedSpellUI_Hirelings;
import org.jenroth.gui.ui.TargetedSpellUI_Telekinesis;
import org.jenroth.gui.ui.UICharacter;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.Flags;

/**
 * A queued cast, and the functions that fill the queue. Spells from the queue are cast in event queue processing, see
 * {@link CastSpellInfoHelpers#castSpell()}.
 */
public final class CastSpellInfo {
    // Scrolls or NPC spells casted with MASTER mastery of skill level 5
    public static final CombinedSkillValue SCROLL_OR_NPC_SPELL_SKILL_VALUE = new CombinedSkillValue(5, MASTERY_MASTER);
    // Wands cast at novice mastery skill level 8
    public static final CombinedSkillValue WANDS_SKILL_VALUE = new CombinedSkillValue(8, MASTERY_NOVICE);

    private static final int CAST_SPELL_QUEUE_SIZE = 10;
    static final CastSpellInfo[] pCastSpellInfo =
            Stream.generate(CastSpellInfo::new).limit(CAST_SPELL_QUEUE_SIZE).toArray(CastSpellInfo[]::new);

    public SpellId uSpellID = SpellId.SPELL_NONE; // Spell being cast.
    public int casterCharacterIndex = -1; // 0-based index of the character who cast the spell.
    public int targetCharacterIndex = -1; // 0-based index of the target character, if any.
    // TODO(captainurist): also pParty->hirelingScrollPosition-based hireling index for dark sacrifice.
    public Flags<SpellCastFlag> flags = Flags.none();
    public CombinedSkillValue overrideSkillValue = new CombinedSkillValue(); // If set - skill value to cast with.
    public Pid targetPid = new Pid(); // Target pid, if any.
    public int targetInventoryIndex = -1; // Target inventory entry index in the target character's inventory, if any.

    //----- (00427DA0) --------------------------------------------------------
    private static int pushCastSpellInfo(SpellId uSpellID, int casterIndex, CombinedSkillValue skill_level,
                                         Flags<SpellCastFlag> uFlags, Pid targetPid) {
        for (int i = 0; i < pCastSpellInfo.length; i++) {
            if (pCastSpellInfo[i].uSpellID == SpellId.SPELL_NONE) {
                pCastSpellInfo[i].uSpellID = uSpellID;
                pCastSpellInfo[i].casterCharacterIndex = casterIndex;
                if (uFlags.has(ON_CAST_TargetIsParty))
                    pCastSpellInfo[i].targetCharacterIndex = casterIndex;
                pCastSpellInfo[i].targetPid = targetPid;
                pCastSpellInfo[i].flags = uFlags;
                pCastSpellInfo[i].overrideSkillValue = skill_level;
                return i;
            }
        }
        return -1;
    }

    public static void pushSpellOrRangedAttack(SpellId spell, int casterIndex, CombinedSkillValue skill_value,
                                               Flags<SpellCastFlag> flags) {
        pushSpellOrRangedAttack(spell, casterIndex, skill_value, flags, new Pid());
    }

    /**
     * General function that registers spell or skill implemented through spell casting mechanism to be cast/performed
     * later. Actual casting will be performed with event queue processing.
     *
     * <p>If spell is targeted then corresponding target mode is entered and actual casting will be performed after
     * target is picked. Registered targeted spells will have one of the flags listed in
     * {@link SpellCastFlag#ON_CAST_CastingInProgress} and this flag will be removed in event queue if correct target is
     * picked.
     *
     * @param spell                         Spell id.
     * @param casterIndex                   Zero-based index of a character casting the spell.
     * @param skill_value                   Skill value that the spell is cast with.
     * @param flags                         Spell flags. Can be empty or have several flags.
     * @param target                        Actor to cast at, or an empty pid for the spell to find its own target or
     *                                      ask for one.
     */
    //----- (0042777D) --------------------------------------------------------
    public static void pushSpellOrRangedAttack(SpellId spell, int casterIndex, CombinedSkillValue skill_value,
                                               Flags<SpellCastFlag> flags, Pid target) {
        if (pParty.bTurnBasedModeOn && (pTurnEngine.turn_stage == TurnEngineStep.TE_WAIT ||
                pTurnEngine.turn_stage == TurnEngineStep.TE_MOVEMENT))
            return;

        assert casterIndex >= 0 && casterIndex < 4;
        OeCharacter character = pParty.pCharacters[casterIndex];
        if (!flags.has(ON_CAST_TargetIsParty)) {
            switch (spell) {
                case SPELL_SPIRIT_FATE, SPELL_BODY_FIRST_AID, SPELL_DARK_REANIMATE ->
                        flags = flags.with(ON_CAST_TargetedActorOrCharacter);
                case SPELL_FIRE_FIRE_AURA, SPELL_WATER_RECHARGE_ITEM, SPELL_WATER_ENCHANT_ITEM,
                        SPELL_DARK_VAMPIRIC_WEAPON -> flags = flags.with(ON_CAST_TargetedEnchantment);
                case SPELL_FIRE_FIRE_BOLT, SPELL_FIRE_FIREBALL, SPELL_FIRE_INCINERATE, SPELL_AIR_LIGHTNING_BOLT,
                        SPELL_AIR_IMPLOSION, SPELL_WATER_POISON_SPRAY, SPELL_WATER_ICE_BOLT, SPELL_WATER_ACID_BURST,
                        SPELL_WATER_ICE_BLAST, SPELL_EARTH_STUN, SPELL_EARTH_SLOW, SPELL_EARTH_DEADLY_SWARM,
                        SPELL_EARTH_BLADES, SPELL_EARTH_MASS_DISTORTION, SPELL_SPIRIT_SPIRIT_LASH,
                        SPELL_MIND_MIND_BLAST, SPELL_MIND_CHARM, SPELL_MIND_PSYCHIC_SHOCK, SPELL_BODY_HARM,
                        SPELL_BODY_FLYING_FIST, SPELL_LIGHT_LIGHT_BOLT, SPELL_LIGHT_DESTROY_UNDEAD, SPELL_LIGHT_SUNRAY,
                        SPELL_DARK_TOXIC_CLOUD, SPELL_DARK_SHRINKING_RAY, SPELL_DARK_SHARPMETAL,
                        SPELL_DARK_DRAGON_BREATH -> {
                    // Both find their own target.
                    if (!flags.has(ON_CAST_CastViaQuickSpell) && !flags.has(ON_CAST_CastViaWand))
                        flags = flags.with(ON_CAST_TargetedActor);
                }
                case SPELL_MIND_TELEPATHY, SPELL_MIND_BERSERK, SPELL_MIND_ENSLAVE, SPELL_LIGHT_PARALYZE,
                        SPELL_DARK_CONTROL_UNDEAD -> {
                    if (!flags.has(ON_CAST_CastViaWand)) // A wand finds its own target here, the quick spell key asks.
                        flags = flags.with(ON_CAST_TargetedActor);
                }
                case SPELL_EARTH_TELEKINESIS -> flags = flags.with(ON_CAST_TargetedTelekinesis);
                case SPELL_SPIRIT_BLESS ->
                        flags = targetCharacterBelow(flags, character, skill_value, SKILL_SPIRIT, MASTERY_EXPERT);
                case SPELL_SPIRIT_PRESERVATION ->
                        flags = targetCharacterBelow(flags, character, skill_value, SKILL_SPIRIT, MASTERY_MASTER);
                case SPELL_DARK_PAIN_REFLECTION ->
                        flags = targetCharacterBelow(flags, character, skill_value, SKILL_DARK, MASTERY_MASTER);
                case SPELL_BODY_HAMMERHANDS ->
                        flags = targetCharacterBelow(flags, character, skill_value, SKILL_BODY, MASTERY_GRANDMASTER);
                case SPELL_EARTH_STONE_TO_FLESH, SPELL_SPIRIT_REMOVE_CURSE, SPELL_SPIRIT_RAISE_DEAD,
                        SPELL_SPIRIT_RESSURECTION, SPELL_MIND_REMOVE_FEAR, SPELL_MIND_CURE_PARALYSIS,
                        SPELL_MIND_CURE_INSANITY, SPELL_BODY_CURE_WEAKNESS, SPELL_BODY_REGENERATION,
                        SPELL_BODY_CURE_POISON, SPELL_BODY_CURE_DISEASE ->
                        flags = flags.with(ON_CAST_TargetedCharacter);
                case SPELL_DARK_SACRIFICE -> flags = flags.with(ON_CAST_TargetedHireling);
                default -> {
                }
            }
        }

        // Any active targeted spell will be canceled in cancelSpellCastInProgress function.
        // But if we set uSpellID for current targeted spell to zero, that function will not release
        // pGUIWindow_CastTargetedSpell object, which can result in memory leak.

        if (target.isValid()) {
            assert target.type() == ObjectType.OBJECT_Actor;
            flags = flags.without(ON_CAST_TargetedActor).without(ON_CAST_TargetedActorOrCharacter);
        }

        CastSpellInfoHelpers.cancelSpellCastInProgress();

        int result = pushCastSpellInfo(spell, casterIndex, skill_value, flags, target);

        // TODO: if no more place for spells in queue then spell is just ignored?
        //       Need assert?
        if (result != -1 && pGUIWindow_CastTargetedSpell == null)
            openTargetingWindow(pCastSpellInfo[result]);
    }

    private static Flags<SpellCastFlag> targetCharacterBelow(Flags<SpellCastFlag> flags, OeCharacter character,
                                                             CombinedSkillValue skill_value, Skill school,
                                                             Mastery wholeParty) {
        CombinedSkillValue checkSkill = skill_value.exists() ? skill_value : character.pActiveSkills.get(school);
        if (checkSkill.mastery().compareTo(wholeParty) < 0 && !engine.config.debug.AllMagic.value())
            return flags.with(ON_CAST_TargetedCharacter);
        return flags;
    }

    private static void openTargetingWindow(CastSpellInfo info) {
        Sizei renDims = render.GetRenderDimensions();
        if (info.flags.has(ON_CAST_TargetedCharacter)) {
            pGUIWindow_CastTargetedSpell = new TargetedSpellUI_Character(new Vec2i(0, 0), renDims, info);
        } else if (info.flags.has(ON_CAST_TargetedActor)) {
            pGUIWindow_CastTargetedSpell = new TargetedSpellUI_Actor(new Vec2i(0, 0), renDims, info);
        } else if (info.flags.has(ON_CAST_TargetedTelekinesis)) {
            pGUIWindow_CastTargetedSpell = new TargetedSpellUI_Telekinesis(new Vec2i(0, 0), renDims, info);
        } else if (info.flags.has(ON_CAST_TargetedEnchantment)) {
            pGUIWindow_CastTargetedSpell = UICharacter.GetCastSpellInInventoryWindow(info);
            IsEnchantingInProgress = true;
            enchantingActiveCharacter = pParty.activeCharacterIndex();
        } else if (info.flags.has(ON_CAST_TargetedActorOrCharacter)) {
            pGUIWindow_CastTargetedSpell = new TargetedSpellUI_ActorOrCharacter(new Vec2i(0, 0), renDims, info);
        } else if (info.flags.has(ON_CAST_TargetedHireling)) {
            pGUIWindow_CastTargetedSpell = new TargetedSpellUI_Hirelings(new Vec2i(0, 0), renDims, info);
        } else {
            return;
        }
        pParty.placeHeldItemInInventoryOrDrop(); // Also does something with the picked item on a Sacrifice cast.
    }

    /**
     * Register spell cast on party with temple donation. Temple spells are cast with MASTER mastery of skill level equal
     * to the day of week.
     *
     * @param spell                         Spell id.
     */
    public static void pushTempleSpell(SpellId spell) {
        CombinedSkillValue skill_value = new CombinedSkillValue(pParty.uCurrentDayOfMonth % 7 + 1, MASTERY_MASTER);

        pushSpellOrRangedAttack(spell, pParty.activeCharacterIndex(), skill_value,
                Flags.of(ON_CAST_TargetIsParty, ON_CAST_NoRecoverySpell));
    }

    /**
     * Register spell cast by NPC companions.
     *
     * @param spell                         Spell id.
     */
    public static void pushNPCSpell(SpellId spell) {
        pushSpellOrRangedAttack(spell, 0, SCROLL_OR_NPC_SPELL_SKILL_VALUE, Flags.none());
    }

    /**
     * Register spell cast through scroll.
     *
     * @param spell                         Spell id.
     * @param casterIndex                   0-based index of the character casting the spell.
     */
    public static void pushScrollSpell(SpellId spell, int casterIndex) {
        pushSpellOrRangedAttack(spell, casterIndex, SCROLL_OR_NPC_SPELL_SKILL_VALUE, Flags.of(ON_CAST_CastViaScroll));
    }

    /**
     * @param school                        Magic school of the spell.
     * @return                              Whether spells of this school cost no mana right now. Dark spells are free
     *                                      at midnight, and Light spells at noon.
     */
    public static boolean isSpellFreeNow(Skill school) {
        return school == SKILL_DARK && pParty.uCurrentHour == 0 && pParty.uCurrentMinute == 0 ||
                school == SKILL_LIGHT && pParty.uCurrentHour == 12 && pParty.uCurrentMinute == 0;
    }

    /**
     * Process successful picking target for spell.
     *
     * @param targetPid                     {@code Pid} of the target.
     * @param targetCharacterIndex          0-based index of the character being targeted by the spell.
     */
    public static void spellTargetPicked(Pid targetPid, int targetCharacterIndex) {
        assert Stream.of(pCastSpellInfo)
                .filter(info -> info.uSpellID != SpellId.SPELL_NONE && info.flags.hasAny(ON_CAST_CastingInProgress))
                .count() == 1;
        CastSpellInfo pCastSpell = pGUIWindow_CastTargetedSpell.spellInfo();

        pCastSpell.flags = pCastSpell.flags.without(ON_CAST_CastingInProgress);
        pCastSpell.targetPid = targetPid;
        pCastSpell.targetCharacterIndex = targetCharacterIndex;

        pParty.pCharacters[pCastSpell.casterCharacterIndex].SetRecoveryTime(Duration.fromTicks(300));
    }
}
