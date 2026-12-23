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
        public void play() {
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
        public int getWidth() {
            return 640;
        }

        @Override
        public int getHeight() {
            return 480;
        }

        @Override
        public boolean stop() {
            return true;
        }

        @Override
        public boolean isPlaying() {
            return played && !closed;
        }

        @Override
        public Blob getFrame() {
            return new Blob();
        }

        @Override
        public String getFormat() {
            return "bink";
        }

        @Override
        public void playBink() {}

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
        public void finalInitialization() {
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
        public void guiUpdateWindows() {}

        @Override
        public void drawMM7CopyrightWindow() {
            calls.add("copyright");
        }

        @Override
        public String getCurrentQuickSave() {
            return "quiksave.mm7";
        }
    }

    private final FakeDeps deps = new FakeDeps();
    private GameConfig config;
    private NullPlatform platform;
    private AssetsManager previousAssets;
    private Renderer previousRenderer;
    private Flags<EngineFlag> previousEngineFlags;

    @BeforeEach
    void setUp() {
        config = new GameConfig();
        platform = new NullPlatform(new NullPlatformOptions());
        previousAssets = AssetsManager.assets;
        previousRenderer = Renderer.render;
        previousEngineFlags = EngineGlobals.engineFlags;

        Engine.engine = new Engine(config);
        EngineGlobals.platform = platform;
        Timer.gameTimer = new Timer();
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        EngineFileSystem.ufs = new MemoryFileSystem("ufs");
        Renderer.render = new RecordingRenderer();
        AssetsManager.assets = new AssetsManager() {
            @Override
            public GraphicsImage getIcon(String name) {
                return GraphicsImage.create(8, 8);
            }
        };
    }

    @AfterEach
    void tearDown() {
        Engine.engine = null;
        EngineGlobals.platform = null;
        EngineGlobals.engineFlags = previousEngineFlags;
        Timer.gameTimer = null;
        AudioPlayer.pAudioPlayer = null;
        EngineFileSystem.ufs = null;
        Renderer.render = previousRenderer;
        AssetsManager.assets = previousAssets;
    }

    @Test
    void introWithoutVideosLoadsInTwoFramesThenOpensTheMainMenu() {
        config.debug.NoVideo.setValue(true);
        EngineGlobals.engineFlags = Flags.none();

        try (Fsm fsm = GameFsmBuilder.buildFsm("Start", deps)) {
            assertTrue(deps.movies.isEmpty());
            assertTrue(EngineGlobals.engineFlags.has(EngineFlag.ENGINE_ESCAPE_ENABLED));
            assertEquals(List.of(), deps.calls);

            fsm.update();
            assertEquals(List.of("copyright"), deps.calls);

            fsm.update();
            assertEquals(List.of("copyright", "secondaryInitialization", "FinalInitialization", "open main menu",
                    "MENU_MAIN"), deps.calls);
        }
    }

    @Test
    void videoPausesTheGameAndIsSkippedByAKeyPressButNotByAutoRepeat() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("IntroVideo", deps)) {
            FakeMovie movie = deps.movies.getFirst();
            assertEquals("Intro", movie.name);
            assertTrue(movie.played);
            assertTrue(Timer.gameTimer.isPaused());
            assertFalse(platform.isCursorShown());
            assertEquals(ScreenType.SCREEN_VIDEO, deps.screenType);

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
            assertTrue(platform.isCursorShown());
            assertEquals(ScreenType.SCREEN_GAME, deps.screenType);
        }
    }

    @Test
    void disabledLogosAreSkippedButTheIntroStillPlays() {
        config.debug.NoLogo.setValue(true);

        try (Fsm fsm = GameFsmBuilder.buildFsm("Start", deps)) {
            assertEquals(1, deps.movies.size());
            assertEquals("Intro", deps.movies.getFirst().name);
        }
        assertTrue(deps.movies.getFirst().closed);
    }

    @Test
    void quickLoadFromTheMainMenuNeedsAQuickSave() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", deps)) {
            deps.post(UIMessageType.UIMSG_QuickLoad);
            fsm.update();
            assertFalse(fsm.hasReachedExitState());
            assertEquals("", Engine.engine._pendingLoadFileName);

            EngineFileSystem.ufs.write("saves/quiksave.mm7", Blob.fromString("save"));
            deps.post(UIMessageType.UIMSG_QuickLoad);
            fsm.update();
            assertTrue(fsm.hasReachedExitState());
            assertEquals("quiksave.mm7", Engine.engine._pendingLoadFileName);
            assertEquals(List.of("open main menu", "MENU_MAIN", "MENU_LoadingProcInMainMenu", "close main menu"),
                    deps.calls);
        }
    }

    @Test
    void creditsReturnToTheMainMenu() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", deps)) {
            deps.post(UIMessageType.UIMSG_ShowCredits);
            fsm.update();
            assertEquals(ScreenType.SCREEN_CREATORS, deps.screenType);

            deps.post(UIMessageType.UIMSG_CreditsFinished);
            fsm.update();
            assertEquals(ScreenType.SCREEN_GAME, deps.screenType);
            assertEquals(List.of("open main menu", "MENU_MAIN", "MENU_CREDITS", "close main menu", "open credits",
                    "MENU_CREDITSPROC", "close credits", "open main menu", "MENU_MAIN"), deps.calls);
        }
    }

    @Test
    void loadScreenLoadsOnlyASelectedSlotAndEscapeGoesBack() {
        try (Fsm fsm = GameFsmBuilder.buildFsm("MainMenu", deps)) {
            deps.post(UIMessageType.UIMSG_MainMenu_ShowLoadWindow);
            fsm.update();
            assertEquals(ScreenType.SCREEN_LOADGAME, deps.screenType);

            Timer.gameTimer.setPaused(true);
            deps.post(UIMessageType.UIMSG_Escape);
            fsm.update();
            assertFalse(Timer.gameTimer.isPaused());
            assertEquals(ScreenType.SCREEN_GAME, deps.screenType);

            deps.post(UIMessageType.UIMSG_MainMenu_ShowLoadWindow);
            fsm.update();
            deps.calls.clear();
            deps.post(UIMessageType.UIMSG_LoadGame);
            deps.post(UIMessageType.UIMSG_DownArrow);
            fsm.update();
            assertFalse(fsm.hasReachedExitState());
            assertEquals(List.of("down"), deps.calls);

            deps.messages.add(new GameStateDeps.Message(UIMessageType.UIMSG_SelectLoadSlot, 3, 0));
            deps.post(UIMessageType.UIMSG_LoadGame);
            fsm.update();
            assertTrue(fsm.hasReachedExitState());
            assertEquals("save3.mm7", Engine.engine._pendingLoadFileName);
        }
    }
}
