package org.jenroth.gui.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.Engine;
import org.jenroth.engine.Localization;
import org.jenroth.engine.Party;
import org.jenroth.engine.Pid;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Viewport;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.media.audio.AudioPlayer;

import static org.jenroth.library.color.ColorTable.colorTable;

class GUIWindow_SpellbookTest {
    // The spellbook has a button for every known spell of the open school, placed like its vanilla icon.

    private final List<String> icons = new ArrayList<>();
    private Renderer savedRender;
    private Party savedParty;
    private Engine savedEngine;
    private Timer savedTimer;
    private AssetsManager savedAssets;
    private Localization savedLocalization;
    private AudioPlayer savedAudioPlayer;
    private ScreenType savedScreen;
    private Recti savedViewport;

    @BeforeEach
    void setUp() {
        savedViewport = Viewport.pViewport;
        Viewport.pViewport = new Recti(0, 0, 0, 0);
        savedRender = Renderer.render;
        savedViewport = Viewport.pViewport;
        savedParty = Party.pParty;
        savedEngine = Engine.engine;
        savedTimer = Timer.gameTimer;
        savedAssets = AssetsManager.assets;
        savedLocalization = Localization.localization;
        savedAudioPlayer = AudioPlayer.pAudioPlayer;
        savedScreen = GUIWindow.current_screen_type;
        savedViewport = Viewport.pViewport;

        Renderer.render = new RecordingRenderer();
        Viewport.pViewport = new Recti(0, 0, 0, 0); // Spell icon positions are relative to the viewport.
        Party.pParty = new Party();
        Engine.engine = new Engine(new GameConfig());
        Timer.gameTimer = new Timer();
        Localization.localization = new Localization();
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                icons.add(name);
                return GraphicsImage.Create(RgbaImage.solid(colorTable.White, 40, 40));
            }
        };
        AudioPlayer.pAudioPlayer = new AudioPlayer() {
            @Override
            public void playSound(SoundId id, SoundPlaybackMode mode, Pid pid) {}
        };
    }

    @AfterEach
    void tearDown() {
        Renderer.render = savedRender;
        Viewport.pViewport = savedViewport;
        Party.pParty = savedParty;
        Engine.engine = savedEngine;
        Timer.gameTimer = savedTimer;
        AssetsManager.assets = savedAssets;
        Localization.localization = savedLocalization;
        AudioPlayer.pAudioPlayer = savedAudioPlayer;
        GUIWindow.current_screen_type = savedScreen;
        Viewport.pViewport = savedViewport;
    }

    @Test
    void onlyKnownSpellsGetAButton() {
        OeCharacter wizard = Party.pParty.pCharacters[0];
        wizard.pActiveSkills.set(Skill.SKILL_FIRE, CombinedSkillValue.novice());
        wizard.bHaveSpell.set(SpellId.SPELL_FIRE_TORCH_LIGHT, true);
        wizard.bHaveSpell.set(SpellId.SPELL_FIRE_FIREBALL, true);
        wizard.lastOpenedSpellbookPage = MagicSchool.MAGIC_SCHOOL_FIRE;
        Party.pParty.setActiveCharacterIndex(0);

        GUIWindow_Spellbook spellbook = new GUIWindow_Spellbook();
        try {
            assertEquals(List.of("SpellBook_Spell0 217 15", "SpellBook_Spell5 299 6", "SpellBook_School0 399 10"),
                    spellbook.vButtons.stream()
                            .filter(button -> button.id != null && button.id.startsWith("SpellBook_"))
                            .map(button -> button.id + " " + position(button.rect.topLeft()))
                            .toList());
            assertEquals(List.of("SBfS03", "SBfC03", "SBfS04", "SBfC04"),
                    icons.stream().filter(name -> name.startsWith("SBf")).filter(name -> name.length() == 6).toList());
            assertEquals(ScreenType.SCREEN_SPELL_BOOK, GUIWindow.current_screen_type);
        } finally {
            GUIWindow.release(spellbook);
        }
    }

    private static String position(Vec2i point) {
        return point.x() + " " + point.y();
    }
}
