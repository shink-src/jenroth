package org.jenroth.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Localization;
import org.jenroth.engine.LocalizationFixture;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.Mm7_data;
import org.jenroth.engine.Party;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;

class GameOverTest {
    private final List<String> _calls = new ArrayList<>();
    private GraphicsImage _background;

    private final GameOverDeps _deps = new GameOverDeps() {
        @Override
        public void closeHouseAndDialogue() {
            _calls.add("closeHouseAndDialogue");
        }

        @Override
        public Window openWinnerCertificateWindow(Sizei size) {
            _calls.add("open " + size.w() + "x" + size.h());
            return () -> _calls.add("close");
        }

        @Override
        public Font loadFont(String name) {
            _calls.add("font " + name);
            return new Font() {
                @Override
                public int GetHeight() {
                    return 20;
                }

                @Override
                public String WrapText(String inString, int width, int uX) {
                    return "wrapped " + inString;
                }

                @Override
                public void DrawTitleText(int horizontalMargin, int verticalMargin, Color color, String text,
                                          int lineSpacing, Recti frameRect) {
                    _calls.add(verticalMargin + " " + text);
                }
            };
        }
    };

    private Renderer _oldRenderer;
    private AssetsManager _oldAssets;
    private Localization _oldLocalization;
    private FileSystem _oldUfs;
    private AudioPlayer _oldAudioPlayer;
    private Party _oldParty;
    private Flags<EngineFlag> _oldEngineFlags;
    private boolean _oldGameOverNoSound;

    @BeforeEach
    void setUp() {
        _oldRenderer = Renderer.render;
        _oldAssets = AssetsManager.assets;
        _oldLocalization = Localization.localization;
        _oldUfs = EngineFileSystem.ufs;
        _oldAudioPlayer = AudioPlayer.pAudioPlayer;
        _oldParty = Party.pParty;
        _oldEngineFlags = EngineGlobals.engineFlags;
        _oldGameOverNoSound = Mm7_data.GameOverNoSound;

        Renderer.render = new RecordingRenderer() {
            @Override
            public void Present() {}

            @Override
            public void BeginScene2D() {}

            @Override
            public void DrawTwodVerts() {}

            @Override
            public void EndLines2D() {}

            @Override
            public void EndTextNew() {}

            @Override
            public RgbaImage MakeFullScreenshot() {
                return RgbaImage.solid(colorTable.White, 8, 6);
            }
        };
        _background = GraphicsImage.Create(4, 3);
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                _calls.add("icon " + name);
                return _background;
            }

            @Override
            public void evict(GraphicsImage image) {
                _calls.add(image == _background ? "evict background" : "evict");
            }
        };
        Localization.localization = LocalizationFixture.load(Map.ofEntries(
                Map.entry(LstrId.LSTR_KNIGHT, "Knight"),
                Map.entry(LstrId.LSTR_GOOD_ENDING, "Splendid job!"),
                Map.entry(LstrId.LSTR_CONGRATULATIONS, "Congratulations!"),
                Map.entry(LstrId.LSTR_S_THE_LEVEL_U_S, "%s the Level %u %s"),
                Map.entry(LstrId.LSTR_TOTAL_TIME, "Total Time:"),
                Map.entry(LstrId.LSTR_DAY_CAPITALIZED, "Day"),
                Map.entry(LstrId.LSTR_DAYS, "Days"),
                Map.entry(LstrId.LSTR_MONTH, "Month"),
                Map.entry(LstrId.LSTR_MONTHS, "Months"),
                Map.entry(LstrId.LSTR_YEAR, "Year"),
                Map.entry(LstrId.LSTR_YEARS, "Years"),
                Map.entry(LstrId.LSTR_YOUR_SCORE_LU, "Your score: %lu")));
        EngineFileSystem.ufs = new MemoryFileSystem("ufs");
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        Party.pParty = new Party();
    }

    @AfterEach
    void tearDown() {
        Renderer.render = _oldRenderer;
        AssetsManager.assets = _oldAssets;
        Localization.localization = _oldLocalization;
        EngineFileSystem.ufs = _oldUfs;
        AudioPlayer.pAudioPlayer = _oldAudioPlayer;
        Party.pParty = _oldParty;
        EngineGlobals.engineFlags = _oldEngineFlags;
        Mm7_data.GameOverNoSound = _oldGameOverNoSound;
    }

    @Test
    void setupSilencesTheGameAndLeavesTheHouse() {
        EngineGlobals.engineFlags = Flags.of(EngineFlag.ENGINE_ESCAPE_ENABLED);
        Mm7_data.GameOverNoSound = false;

        GameOver.GameOver_Setup(_deps);

        assertFalse(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_ESCAPE_ENABLED));
        assertTrue(Mm7_data.GameOverNoSound);
        assertEquals(List.of("closeHouseAndDialogue"), _calls);
    }

    @Test
    void certificateListsThePartyPlayTimeAndScore() {
        Party party = Party.pParty;
        party._questBits.set(QuestBit.QBIT_LIGHT_PATH);
        party.playing_time = Time.gameStartingTime.plus(Duration.fromDays(366));
        for (int i = 0; i < 4; i++) {
            party.pCharacters[i].name = "Member" + i;
            party.pCharacters[i].uLevel = 50 + i;
            party.pCharacters[i].experience = 36600;
        }

        GraphicsImage result = GameOver.CreateWinnerCertificate(_deps);

        assertEquals(List.of(
                "icon winbg.pcx",
                "open 640x480",
                "font endgame.fnt",
                "35 Congratulations!",
                "66 Member0 the Level 50 Knight",
                "84 Member1 the Level 51 Knight",
                "102 Member2 the Level 52 Knight",
                "120 Member3 the Level 53 Knight",
                "155 wrapped Splendid job!",
                "293 Total Time: 1 Year, 1 Month, 2 Days ",
                "338 Your score: 400",
                "evict background",
                "close"), _calls);
        assertTrue(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_ESCAPE_ENABLED));
        assertEquals(new Sizei(8, 6), result.size());
        assertEquals(new Sizei(8, 6), Pcx.decodeSize(EngineFileSystem.ufs.read("MM7_Win.Pcx")));
    }
}
