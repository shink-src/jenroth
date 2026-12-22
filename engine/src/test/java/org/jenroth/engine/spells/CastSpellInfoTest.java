package org.jenroth.engine.spells;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.spells.CastSpellInfo.pCastSpellInfo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Localization;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Skill;
import org.jenroth.gui.GUIWindow;
import org.jenroth.io.Mouse;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.utility.Flags;

class CastSpellInfoTest {
    private Engine _previousEngine;
    private Renderer _previousRenderer;
    private Mouse _previousMouse;
    private Party _previousParty;
    private Localization _previousLocalization;
    private Platform _previousPlatform;

    @BeforeEach
    void setUp() {
        _previousPlatform = EngineGlobals.platform;
        _previousEngine = Engine.engine;
        _previousRenderer = Renderer.render;
        _previousMouse = Mouse.mouse;
        _previousParty = Party.pParty;
        _previousLocalization = Localization.localization;
        EngineGlobals.platform = new NullPlatform(new NullPlatformOptions());
        Localization.localization = new Localization();
        Engine.engine = new Engine(new GameConfig());
        Renderer.render = new RecordingRenderer();
        Mouse.mouse = new Mouse();
        Party.pParty = new Party();
    }

    @AfterEach
    void tearDown() {
        for (CastSpellInfo info : pCastSpellInfo)
            info.uSpellID = SpellId.SPELL_NONE;
        GUIWindow.pGUIWindow_CastTargetedSpell = GUIWindow.release(GUIWindow.pGUIWindow_CastTargetedSpell);
        Engine.engine = _previousEngine;
        Renderer.render = _previousRenderer;
        Mouse.mouse = _previousMouse;
        Party.pParty = _previousParty;
        Localization.localization = _previousLocalization;
        EngineGlobals.platform = _previousPlatform;
    }

    private static void push(SpellId spell) {
        CastSpellInfo.pushSpellOrRangedAttack(spell, 0, CombinedSkillValue.none(), Flags.none());
    }

    @Test
    void anAimedSpellWaitsForItsTarget() {
        push(SpellId.SPELL_FIRE_FIRE_BOLT);
        assertTrue(pCastSpellInfo[0].flags.has(SpellCastFlag.ON_CAST_TargetedActor));
        assertNotNull(GUIWindow.pGUIWindow_CastTargetedSpell);

        Pid target = new Pid(ObjectType.OBJECT_Actor, 3);
        CastSpellInfo.spellTargetPicked(target, -1);

        assertFalse(pCastSpellInfo[0].flags.hasAny(SpellCastFlag.ON_CAST_CastingInProgress));
        assertEquals(target, pCastSpellInfo[0].targetPid);
        assertEquals(Duration.fromTicks(300), Party.pParty.pCharacters[0].timeToRecovery);
    }

    @Test
    void cancellingDropsOnlyTheSpellThatWaitsForATarget() {
        CastSpellInfo.pushNPCSpell(SpellId.SPELL_FIRE_HASTE);
        push(SpellId.SPELL_FIRE_FIRE_BOLT);

        CastSpellInfoHelpers.cancelSpellCastInProgress();

        assertEquals(SpellId.SPELL_FIRE_HASTE, pCastSpellInfo[0].uSpellID);
        assertEquals(SpellId.SPELL_NONE, pCastSpellInfo[1].uSpellID);
        assertNull(GUIWindow.pGUIWindow_CastTargetedSpell);
    }

    @Test
    void anActorTargetSkipsAiming() {
        Pid target = new Pid(ObjectType.OBJECT_Actor, 1);
        CastSpellInfo.pushSpellOrRangedAttack(SpellId.SPELL_FIRE_FIRE_BOLT, 0, CombinedSkillValue.none(),
                Flags.none(), target);

        assertEquals(target, pCastSpellInfo[0].targetPid);
        assertFalse(pCastSpellInfo[0].flags.hasAny(SpellCastFlag.ON_CAST_CastingInProgress));
        assertNull(GUIWindow.pGUIWindow_CastTargetedSpell);
    }

    @Test
    void darkSpellsAreFreeAtMidnightAndLightSpellsAtNoon() {
        for (int hour : new int[] {0, 12}) {
            Party.pParty.uCurrentHour = hour;
            Party.pParty.uCurrentMinute = 0;
            assertEquals(hour == 0, CastSpellInfo.isSpellFreeNow(Skill.SKILL_DARK));
            assertEquals(hour == 12, CastSpellInfo.isSpellFreeNow(Skill.SKILL_LIGHT));
        }
    }
}
