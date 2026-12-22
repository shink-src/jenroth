package org.jenroth.application.gamestates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Timer;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.fsm.Fsm;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.media.IMovie;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;

class GameStatesTest {
    private static final class FakeMovie implements IMovie {
        final String name;
        boolean played = false;
        boolean closed = false;

        FakeMovie(String name) {
            this.name = name;
        }

        @Override
        public void Play() {
            played = true;
        }

        @Override
        public boolean renderFrame() {
            return false;
        }

        @Override
        public void close() {
            closed = true;
        }

        @Override
        public int GetWidth() {
            return 640;
        }

        @Override
        public int GetHeight() {
            return 480;
        }

        @Override
        public boolean Stop() {
            return true;
        }

        @Override
        public boolean IsPlaying() {
            return played && !closed;
        }

        @Override
        public Blob GetFrame() {
            return new Blob();
        }

        @Override
        public String GetFormat() {
            return "bink";
        }

        @Override
        public void PlayBink() {}

        @Override
        public boolean prepare() {
            return true;
        }
    }

    private static final class FakeDeps implements GameStateDeps {
        final List<String> calls = new ArrayList<>();
        final List<FakeMovie> movies = new ArrayList<>();
        final ArrayDeque<Message> messages = new ArrayDeque<>();
        ScreenType screenType = ScreenType.SCREEN_GAME;
        String selectedSlot = null;

        void post(UIMessageType message) {
            messages.add(new Message(message, 0, 0));
        }

        @Override
        public IMovie loadFullScreenMovie(String movieFileName) {
            movies.add(new FakeMovie(movieFileName));
            return movies.getLast();
        }

        @Override
        public void secondaryInitialization() {
            calls.add("secondaryInitialization");
        }

        @Override
        public void FinalInitialization() {
            calls.add("FinalInitialization");
        }

        @Override
        public ScreenType currentScreenType() {
            return screenType;
        }

        @Override
        public void setCurrentScreenType(ScreenType newScreenType) {
            screenType = newScreenType;
        }

        @Override
        public void setCurrentMenuId(MenuType menu) {
            calls.add(menu.name());
        }

        @Override
        public boolean haveMessages() {
            return !messages.isEmpty();
        }

        @Override
        public Message popMessage() {
            return messages.remove();
        }

        @Override
        public void clearMessages() {
            messages.clear();
        }

        @Override
        public void closeBranchlessDialogue() {}

        @Override
        public MainMenuWindow createMainMenuWindow() {
            calls.add("open main menu");
            return new MainMenuWindow() {
                @Override
                public void processMessage(UIMessageType message) {}

                @Override
                public void close() {
                    calls.add("close main menu");
                }
            };
        }

        @Override
        public LoadWindow createLoadWindow(boolean isInGame) {
            calls.add("open load window");
            return new LoadWindow() {
                @Override
                public boolean hasSelectedSlot() {
                    return selectedSlot != null;
                }

                @Override
                public String selectedSlotFileName() {
                    return selectedSlot;
                }

                @Override
                public void slotClicked(int param, int param2) {
                    selectedSlot = "save" + param + ".mm7";
                }

                @Override
                public void loadButtonPressed() {}

                @Override
                public void downArrowPressed() {
                    calls.add("down");
                }

                @Override
                public void upArrowPressed() {
                    calls.add("up");
                }

                @Override
                public void cancelButtonPressed() {}

                @Override
                public void scrollWithMouse(Vec2i position) {}

                @Override
                public void quickLoad() {}

                @Override
                public void close() {
                    calls.add("close load window");
                }
            };
        }

        @Override
        public Window createCredits() {
            calls.add("open credits");
            return () -> calls.add("close credits");
        }

        @Override
        public void GUI_UpdateWindows() {}

        @Override
        public void drawMM7CopyrightWindow() {
            calls.add("copyright");
        }

        @Override
        public String getCurrentQuickSave() {
            return "quiksave.mm7";
        }
    }

    private final FakeDeps _deps = new FakeDeps();
    private GameConfig _config;
    private NullPlatform _platform;
    private AssetsManager _previousAssets;
    private Renderer _previousRenderer;
    private Flags<EngineFlag> _previousEngineFlags;

    @BeforeEach
    void setUp() {
        _config = new GameConfig();
        _platform = new NullPlatform(new NullPlatformOptions());
        _previousAssets = AssetsManager.assets;
        _previousRenderer = Renderer.render;
        _previousEngineFlags = EngineGlobals.engineFlags;

        Engine.engine = new Engine(_config);
        EngineGlobals.platform = _platform;
        Timer.gameTimer = new Timer();
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        EngineFileSystem.ufs = new MemoryFileSystem("ufs");
        Renderer.render = new RecordingRenderer();
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                return GraphicsImage.Create(8, 8);
            }
        };
    }

    @AfterEach
    void tearDown() {
        Engine.engine = null;
        EngineGlobals.platform = null;
        EngineGlobals.engineFlags = _previousEngineFlags;
        Timer.gameTimer = null;
        AudioPlayer.pAudioPlayer = null;
        EngineFileSystem.ufs = null;
        Renderer.render = _previousRenderer;
        AssetsManager.assets = _previousAssets;
    }

    @Test
    void introWithoutVideosLoadsInTwoFramesThenOpensTheMainMenu() {
        _config.debug.NoVideo.setValue(true);
        EngineGlobals.engineFlags = Flags.none();

        try (Fsm fsm = GameFsmBuilder.buildFsm("Start", _deps)) {
            assertTrue(_deps.movies.isEmpty());
            assertTrue(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_ESCAPE_ENABLED));
            assertEquals(List.of(), _deps.calls);

            fsm.update();
            assertEquals(List.of("copyright"), _deps.calls);

            fsm.update();
            assertEquals(List.of("copyright", "secondaryInitialization", "FinalInitialization", "open main menu",
                    "MENU_MAIN"), _deps.calls);
        }
    }

    @Test
    void videoPausesTheGameAndIsSkippedByAKeyPressButNotByAutoRepeat() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("IntroVideo", _deps)) {
            FakeMovie movie = _deps.movies.getFirst();
            assertEquals("Intro", movie.name);
            assertTrue(movie.played);
            assertTrue(Timer.gameTimer.isPaused());
            assertFalse(_platform.isCursorShown());
            assertEquals(ScreenType.SCREEN_VIDEO, _deps.screenType);

            PlatformKeyEvent event = new PlatformKeyEvent();
            event.type = PlatformEventType.EVENT_KEY_PRESS;
            event.isAutoRepeat = true;
            assertFalse(fsm.event(event));
            fsm.update();
            assertFalse(movie.closed);

            event.isAutoRepeat = false;
            assertTrue(fsm.event(event));
            fsm.update();
            assertTrue(movie.closed);
            assertTrue(_platform.isCursorShown());
            assertEquals(ScreenType.SCREEN_GAME, _deps.screenType);
        }
    }

    @Test
    void disabledLogosAreSkippedButTheIntroStillPlays() {
        _config.debug.NoLogo.setValue(true);

        try (Fsm fsm = GameFsmBuilder.buildFsm("Start", _deps)) {
            assertEquals(1, _deps.movies.size());
            assertEquals("Intro", _deps.movies.getFirst().name);
        }
        assertTrue(_deps.movies.getFirst().closed);
    }

    @Test
    void quickLoadFromTheMainMenuNeedsAQuickSave() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", _deps)) {
            _deps.post(UIMessageType.UIMSG_QuickLoad);
            fsm.update();
            assertFalse(fsm.hasReachedExitState());
            assertEquals("", Engine.engine._pendingLoadFileName);

            EngineFileSystem.ufs.write("saves/quiksave.mm7", Blob.fromString("save"));
            _deps.post(UIMessageType.UIMSG_QuickLoad);
            fsm.update();
            assertTrue(fsm.hasReachedExitState());
            assertEquals("quiksave.mm7", Engine.engine._pendingLoadFileName);
            assertEquals(List.of("open main menu", "MENU_MAIN", "MENU_LoadingProcInMainMenu", "close main menu"),
                    _deps.calls);
        }
    }

    @Test
    void creditsReturnToTheMainMenu() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", _deps)) {
            _deps.post(UIMessageType.UIMSG_ShowCredits);
            fsm.update();
            assertEquals(ScreenType.SCREEN_CREATORS, _deps.screenType);

            _deps.post(UIMessageType.UIMSG_CreditsFinished);
            fsm.update();
            assertEquals(ScreenType.SCREEN_GAME, _deps.screenType);
            assertEquals(List.of("open main menu", "MENU_MAIN", "MENU_CREDITS", "close main menu", "open credits",
                    "MENU_CREDITSPROC", "close credits", "open main menu", "MENU_MAIN"), _deps.calls);
        }
    }

    @Test
    void loadScreenLoadsOnlyASelectedSlotAndEscapeGoesBack() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", _deps)) {
            _deps.post(UIMessageType.UIMSG_MainMenu_ShowLoadWindow);
            fsm.update();
            assertEquals(ScreenType.SCREEN_LOADGAME, _deps.screenType);

            Timer.gameTimer.setPaused(true);
            _deps.post(UIMessageType.UIMSG_Escape);
            fsm.update();
            assertFalse(Timer.gameTimer.isPaused());
            assertEquals(ScreenType.SCREEN_GAME, _deps.screenType);

            _deps.post(UIMessageType.UIMSG_MainMenu_ShowLoadWindow);
            fsm.update();
            _deps.calls.clear();
            _deps.post(UIMessageType.UIMSG_LoadGame);
            _deps.post(UIMessageType.UIMSG_DownArrow);
            fsm.update();
            assertFalse(fsm.hasReachedExitState());
            assertEquals(List.of("down"), _deps.calls);

            _deps.messages.add(new GameStateDeps.Message(UIMessageType.UIMSG_SelectLoadSlot, 3, 0));
            _deps.post(UIMessageType.UIMSG_LoadGame);
            fsm.update();
            assertTrue(fsm.hasReachedExitState());
            assertEquals("save3.mm7", Engine.engine._pendingLoadFileName);
        }
    }
}
