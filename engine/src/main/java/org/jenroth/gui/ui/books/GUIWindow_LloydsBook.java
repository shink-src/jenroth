package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.debug_non_combat_recovery_mul;
import static org.jenroth.engine.Mm7_data.flt_debugrecmod3;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.Processor.onMapLeave;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.core.time.CivilDuration;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundPlaybackMode;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.LloydBeacon;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.spells.SpellCastFlag;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

import static org.jenroth.library.color.ColorTable.colorTable;

public class GUIWindow_LloydsBook extends GUIWindow_Book {
    static final CombinedSkillValue SCROLL_OR_NPC_SPELL_SKILL_VALUE =
            new CombinedSkillValue(5, Mastery.MASTERY_MASTER);

    private static final int[] lloydsBeaconsPreviewXs = {61, 281, 61, 281, 171};
    private static final int[] lloydsBeaconsPreviewYs = {84, 84, 228, 228, 155};
    private static final int[] lloydsBeacons_SomeXs = {59, 279, 59, 279, 169};
    private static final int[] lloydsBeacons_SomeYs = {82, 82, 226, 226, 153};

    private static GraphicsImage ui_book_lloyds_border;
    private static final GraphicsImage[] ui_book_lloyds_backgrounds = new GraphicsImage[2];

    private static final IndexedArray<Mastery, Integer> masteryToMaxBeacons = IndexedArray
            .<Mastery, Integer>builder(Segment.of(Mastery.MASTERY_NONE, Mastery.MASTERY_LAST))
            .put(Mastery.MASTERY_NONE, 1)
            .put(Mastery.MASTERY_NOVICE, 1)
            .put(Mastery.MASTERY_EXPERT, 3)
            .put(Mastery.MASTERY_MASTER, 5)
            .put(Mastery.MASTERY_GRANDMASTER, 5)
            .build();

    private final Pid _casterPid;
    private final Flags<SpellCastFlag> _castFlags;
    private int _maxBeacons = 0;
    private boolean _recallingBeacon = false;
    private int _spellLevel = 0;
    private Mastery _waterMastery;
    private final GUIButton _setBeaconButton;
    private final GUIButton _recallBeaconButton;

    public GUIWindow_LloydsBook(Pid casterPid, Flags<SpellCastFlag> castFlags) {
        super();
        _casterPid = casterPid;
        _castFlags = castFlags;
        this.eWindowType = WindowType.WINDOW_LLOYDS_BEACON;

        if (ui_book_lloyds_border == null)
            ui_book_lloyds_border = assets.getIcon("lb_bordr");

        ui_book_lloyds_backgrounds[0] = assets.getIcon("sbmap");
        ui_book_lloyds_backgrounds[1] = assets.getIcon("sbmap");
        ui_book_button1_on = assets.getIcon("tab-an-6b");
        ui_book_button1_off = assets.getIcon("tab-an-6a");

        _setBeaconButton = CreateButton(new Vec2i(415, 13), new Sizei(39, 36), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_LloydBookFlipButton, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_SET_BEACON));
        _recallBeaconButton = CreateButton(new Vec2i(415, 48), new Sizei(39, 36), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_LloydBookFlipButton, 1, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_RECALL_BEACON));

        int casterId = casterPid.id();
        assert casterId < pParty.pCharacters.length;
        if (engine.config.debug.AllMagic.value()) {
            _maxBeacons = 5;
            _waterMastery = Mastery.MASTERY_GRANDMASTER;
            _spellLevel = 10;
        } else {
            CombinedSkillValue skill = pParty.pCharacters[casterId].getActualSkillValue(Skill.SKILL_WATER);
            if (castFlags.has(SpellCastFlag.ON_CAST_CastViaScroll))
                skill = SCROLL_OR_NPC_SPELL_SKILL_VALUE;
            _maxBeacons = masteryToMaxBeacons.get(skill.mastery()); // Vanilla MM7 gives a scroll reader their own slot count.
            _waterMastery = skill.mastery();
            _spellLevel = skill.level();
        }

        for (int i = 0; i < _maxBeacons; ++i) {
            CreateButton(Format.format("LloydsBook_Slot{}", i),
                    new Vec2i(lloydsBeaconsPreviewXs[i], lloydsBeaconsPreviewYs[i]), new Sizei(92, 68),
                    ButtonType.BUTTON_TYPE_NORMAL, UIMessageType.UIMSG_HintBeaconSlot.value(),
                    UIMessageType.UIMSG_InstallOrRecallBeacon, i);
        }

        // purges expired beacons
        pParty.pCharacters[casterId].cleanupBeacons();
    }

    @Override
    public void Update() {
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        OeCharacter pPlayer = pParty.pCharacters[_casterPid.id()];
        render.DrawQuad2D(ui_book_lloyds_backgrounds[_recallingBeacon ? 1 : 0], new Vec2i(8, 8));
        String pText = localization.str(LstrId.LSTR_RECALL_BEACON);

        if (!_recallingBeacon)
            pText = localization.str(LstrId.LSTR_SET_BEACON);

        Recti pWindow = new Recti(pViewport.x(), pViewport.y(), 428, pViewport.h());
        DrawTitleText(assets.pFontBookTitle, 0, 22, colorTable.White, pText, 3, pWindow);
        if (_recallingBeacon) {
            render.DrawQuad2D(ui_book_button1_on, _setBeaconButton.rect.topLeft());
            render.DrawQuad2D(ui_book_button1_off, _recallBeaconButton.rect.topLeft());
        } else {
            render.DrawQuad2D(ui_book_button1_off, _setBeaconButton.rect.topLeft());
            render.DrawQuad2D(ui_book_button1_on, _recallBeaconButton.rect.topLeft());
        }

        for (int beaconId = 0; beaconId < _maxBeacons; beaconId++) {
            LloydBeacon beacon = pPlayer.vBeacons[beaconId];
            if (_recallingBeacon && beacon == null)
                continue;

            pWindow = new Recti(lloydsBeaconsPreviewXs[beaconId], lloydsBeaconsPreviewYs[beaconId], 92, 68);

            render.DrawQuad2D(ui_book_lloyds_border,
                    new Vec2i(lloydsBeacons_SomeXs[beaconId], lloydsBeacons_SomeYs[beaconId]));

            if (beacon != null) {
                render.DrawQuad2D(beacon.image,
                        new Vec2i(lloydsBeaconsPreviewXs[beaconId], lloydsBeaconsPreviewYs[beaconId]));
                String mapName = pMapTable.pInfos.get(beacon.mapId).name;
                int pTextHeight = assets.pFontBookLloyds.CalcTextHeight(mapName, pWindow.w(), 0);
                pWindow = pWindow.withY(pWindow.y() - (6 + pTextHeight));
                DrawTitleText(assets.pFontBookLloyds, 0, 0, colorTable.Black, mapName, 3, pWindow);

                pWindow = pWindow.withY(lloydsBeaconsPreviewYs[beaconId]);
                Duration remainingTime = beacon.uBeaconTime.minus(pParty.GetPlayingTime());
                CivilDuration d = remainingTime.toCivilDuration();
                String str;
                if (d.days() > 0) {
                    str = Format.format("{} {}", d.days(),
                            localization.str(d.days() == 1 ? LstrId.LSTR_DAY_CAPITALIZED : LstrId.LSTR_DAYS));
                } else if (d.hours() > 0) {
                    str = Format.format("{} {}", d.hours(),
                            localization.str(d.hours() == 1 ? LstrId.LSTR_HOUR : LstrId.LSTR_HOURS));
                } else {
                    str = Format.format("{} {}", d.minutes(),
                            localization.str(d.minutes() == 1 ? LstrId.LSTR_MINUTE : LstrId.LSTR_MINUTES));
                }
                pWindow = pWindow.withY(pWindow.y() + pWindow.h() + 4);
                DrawTitleText(assets.pFontBookLloyds, 0, 0, colorTable.Black, str, 3, pWindow);
            } else {
                String available = localization.str(LstrId.LSTR_AVAILABLE);
                int pTextHeight = assets.pFontBookLloyds.CalcTextHeight(available, pWindow.w(), 0);
                DrawTitleText(assets.pFontBookLloyds, 0, pWindow.h() / 2 - pTextHeight / 2, colorTable.Black,
                        available, 3, pWindow);
            }
        }
    }

    public void flipButtonClicked(boolean isRecalling) {
        _recallingBeacon = isRecalling;
        pAudioPlayer.playUISound(_recallingBeacon ? SoundId.SOUND_TurnPage2 : SoundId.SOUND_TurnPage1);
    }

    public void hintBeaconSlot(int beaconId) {
        OeCharacter character = pParty.pCharacters[_casterPid.id()];

        LloydBeacon beacon = character.vBeacons[beaconId];
        if (beacon == null)
            return;

        if (_recallingBeacon) {
            if (beacon.uBeaconTime.isValid()) {
                String mapName = pMapTable.pInfos.get(beacon.mapId).name;
                engine._statusBar.setPermanent(LstrId.LSTR_RECALL_TO_S, mapName);
            }
        } else {
            String mapName = "Not in Map Stats";
            if (engine._currentLoadedMapId != MapId.MAP_INVALID)
                mapName = pMapTable.pInfos.get(engine._currentLoadedMapId).name;

            if (beacon.uBeaconTime.isValid()) {
                String mapName2 = pMapTable.pInfos.get(beacon.mapId).name;
                engine._statusBar.setPermanent(LstrId.LSTR_SET_S_OVER_S, mapName, mapName2);
            } else {
                engine._statusBar.setPermanent(LstrId.LSTR_SET_TO_S, mapName);
            }
        }
    }

    public void installOrRecallBeacon(int beaconId) {
        OeCharacter character = pParty.pCharacters[_casterPid.id()];
        LloydBeacon beacon = character.vBeacons[beaconId];
        if (_recallingBeacon && beacon == null)
            return;

        if (!_castFlags.has(SpellCastFlag.ON_CAST_CastViaScroll) && !engine.config.debug.AllMagic.value())
            character.SpendMana(deps.spellManaCost(SpellId.SPELL_WATER_LLOYDS_BEACON, _waterMastery));

        Duration sRecoveryTime = deps.spellRecoveryTime(SpellId.SPELL_WATER_LLOYDS_BEACON, _waterMastery);
        if (pParty.bTurnBasedModeOn) {
            pParty.pTurnBasedCharacterRecoveryTimes[_casterPid.id()] = sRecoveryTime;
            character.SetRecoveryTime(sRecoveryTime);
            deps.TurnEngine_ApplyPlayerAction();
        } else {
            character.SetRecoveryTime(sRecoveryTime.times(debug_non_combat_recovery_mul * flt_debugrecmod3));
        }
        pAudioPlayer.playSpellSound(SpellId.SPELL_WATER_LLOYDS_BEACON, false, SoundPlaybackMode.SOUND_MODE_UI);
        if (_recallingBeacon) {
            if (engine._currentLoadedMapId != beacon.mapId) {
                // TODO(Nik-RE-dev): need separate function for teleportation to other maps
                deps.autoSave();
                onMapLeave();
                engine._pendingTransition = new MapDestination(beacon.mapId,
                        new PartyPlacement(beacon._partyPos, beacon._partyViewYaw, beacon._partyViewPitch, 0));
                engineFlags = engineFlags.with(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE);
                Engine.uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
            } else {
                pParty.pos = beacon._partyPos;
                pParty.uFallStartZ = (int) pParty.pos.z();
                pParty._viewYaw = beacon._partyViewYaw;
                pParty._viewPitch = beacon._partyViewPitch;
            }
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            GUIWindow.pGUIWindow_CurrentMenu = GUIWindow.release(GUIWindow.pGUIWindow_CurrentMenu);
        } else {
            character.setBeacon(beaconId, Duration.fromDays(7 * _spellLevel));
            engine._messageQueue.addMessageNextFrame(UIMessageType.UIMSG_CloseAfterInstallBeacon, 0, 0);
        }
    }
}
