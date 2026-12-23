package org.jenroth.application.startup;

import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.mmCritical;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.utility.system.FileType.FILE_REGULAR;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.jenroth.application.Game;
import org.jenroth.application.GameConfig;
import org.jenroth.application.GameTraceHandler;
import org.jenroth.application.GameWindowHandler;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.components.control.EngineControlComponent;
import org.jenroth.engine.components.control.EngineController;
import org.jenroth.engine.components.deterministic.EngineDeterministicComponent;
import org.jenroth.engine.components.random.EngineRandomComponent;
import org.jenroth.engine.components.trace.EngineTracePlayer;
import org.jenroth.engine.components.trace.EngineTraceRecorder;
import org.jenroth.engine.components.trace.EngineTraceSimplePlayer;
import org.jenroth.engine.components.trace.EngineTraceSimpleRecorder;
import org.jenroth.engine.components.trace.EngineTraceStateAccessor;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.graphics.renderer.RendererFactory;
import org.jenroth.engine.graphics.renderer.RendererType;
import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.io.KeyboardActionMapping;
import org.jenroth.io.KeyboardController;
import org.jenroth.io.KeyboardInputHandler;
import org.jenroth.io.Mouse;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.environment.Environment;
import org.jenroth.library.image.Png;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.scripting.AudioBindings;
import org.jenroth.scripting.ConfigBindings;
import org.jenroth.scripting.GameBindings;
import org.jenroth.scripting.InputBindings;
import org.jenroth.scripting.LoggerBindings;
import org.jenroth.scripting.OverlayBindings;
import org.jenroth.scripting.PlatformBindings;
import org.jenroth.scripting.RendererBindings;
import org.jenroth.scripting.ScriptingSystem;
import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.streams.OutputStream;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * Brings the game up from the command line options, and shuts it down on close.
 */
public final class GameStarter implements AutoCloseable {
    private static final String configName = "jenroth.ini";

    private final GameStarterOptions options;
    private final FileSystemStarter fsStarter = new FileSystemStarter();
    private final LogStarter logStarter = new LogStarter();
    private GameConfig config;
    private Platform platform;
    private PlatformApplication application;
    private Renderer renderer;
    private OverlaySystem overlaySystem;
    private Engine engine;
    private Game game;
    private ScriptingSystem scriptingSystem;

    public GameStarter(GameStarterOptions options) {
        this.options = options;

        // Note: basic logging is initialized in LogStarter constructor, so it's safe to log here.
        Engine.logEngineBuildInfo();

        try {
            initialize();
        } catch (RuntimeException e) {
            mmCritical("Terminated with exception: {}", e.getMessage());
            close();
            throw e;
        }
    }

    public PlatformApplication application() {
        return application;
    }

    public GameConfig config() {
        return config;
    }

    private void initialize() {
        Environment environment = Environment.createStandardEnvironment();

        resolveUserPath(environment, options);
        fsStarter.initUserFs(options.ramFsUserData, options.userPath);
        mmInfo("Using user path '{}'.", ufs.displayPath(""));

        config = new GameConfig();
        if (ufs.exists(configName)) {
            try (InputStream stream = ufs.openForReading(configName)) {
                config.load(stream);
            }
            mmInfo("Configuration file '{}' loaded!", ufs.displayPath(configName));
        } else {
            config.reset();
            mmInfo("Could not read configuration file '{}'! Loaded default configuration instead!",
                    ufs.displayPath(configName));
        }
        mmInfo("Built in resource override is {}.",
                config.debug.OverrideBuiltInResources.value() ? "enabled" : "disabled");

        if (options.quickStart) {
            config.graphics.GenerateTiles.setValue(false);
            config.graphics.Saturation.setValue(1.0f);
            config.graphics.Lightness.setValue(1.0f);
        }

        // Finish logger init now that we have user fs and know the desired log level.
        logStarter.initialize(ufs, options.logLevel != null ? options.logLevel : config.debug.LogLevel.value());

        // TODO(captainurist): actually move datapath to config?
        resolveDataPath(environment, options);
        fsStarter.initDataFs(options.dataPath, config.debug.OverrideBuiltInResources.value());
        mmInfo("Using data path '{}'.", options.dataPath); // dfs.displayPath("") would show "embedded://...".

        // We don't migrate anything but saves.
        if (!options.ramFsUserData && !options.dataPath.normalized().equals(options.userPath.normalized()))
            migrateSaves();

        platform = options.headless
                ? new NullPlatform(new NullPlatformOptions())
                : Platform.createStandardPlatform();

        // OpenAL is only configurable through env variables. Without this game tests on CI macos hang on init.
        if (options.headless)
            environment.setenv("ALSOFT_DRIVERS", "null");

        failOnInvalidPath(options.dataPath, platform);

        createApplication();

        // Init main window. Should happen before the renderer init, which depends on window dimensions & mode.
        application.component(GameWindowHandler.class).updateWindowFromConfig(config);

        // Init renderer.
        RendererType rendererType =
                options.headless ? RendererType.RENDERER_NULL : config.graphics.Renderer.value();
        renderer = RendererFactory.createRenderer(rendererType, config);
        Renderer.render = renderer;
        renderer.initialize();

        // Init overlays.
        overlaySystem = new OverlaySystem(renderer, application);

        // Init io.
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(config);
        KeyboardInputHandler.keyboardInputHandler = new KeyboardInputHandler(
                application.component(KeyboardController.class), KeyboardActionMapping.keyboardActionMapping);
        Mouse.mouse = EngineIocContainer.resolveMouse();

        // Init engine.
        engine = new Engine(config, overlaySystem);
        Engine.engine = engine;
        engine.initialize();

        game = new Game(application);
        initScripting();
    }

    private void initScripting() {
        scriptingSystem = new ScriptingSystem("scripts", "init.lua", application, logStarter.rootSink(), dfs);
        scriptingSystem.addBindings("log", new LoggerBindings());
        scriptingSystem.addBindings("game", new GameBindings());
        scriptingSystem.addBindings("config", new ConfigBindings(config));
        scriptingSystem.addBindings("platform", new PlatformBindings(application));
        scriptingSystem.addBindings("input", new InputBindings());
        scriptingSystem.addBindings("overlay", new OverlayBindings(overlaySystem));
        scriptingSystem.addBindings("audio", new AudioBindings());
        scriptingSystem.addBindings("renderer", new RendererBindings());
        scriptingSystem.executeEntryPoint();
    }

    private void createApplication() {
        boolean vulkan = !options.headless && config.graphics.Renderer.value() == RendererType.RENDERER_VULKAN;
        application = new PlatformApplication(platform, vulkan);
        EngineGlobals.application = application;
        EngineGlobals.platform = application.platform();
        EngineGlobals.eventLoop = application.eventLoop();
        EngineGlobals.window = application.window();
        EngineGlobals.eventHandler = application.eventHandler();
        EngineGlobals.openGLContext = application.openGLContext(); // OK to store even if not yet initialized.

        // On linux the only way to set window icon is through an API call.
        if (System.getProperty("os.name").startsWith("Linux"))
            application.window().setIcon(Png.decode(dfs.read("images/Jenroth.png")));

        // Notes:
        // 1. Component installed last will be the 1st in the processing chain.
        // 2. EngineControlComponent should be the last in the chain b/c it's generating events from inside the
        //    processMessages() handler.
        // 3. EngineTraceSimpleRecorder should be placed in the chain after EngineDeterministicComponent. Deterministic
        //    component updates tick count in swapBuffers(), and then trace component stores the updated value in a
        //    recorded PaintEvent.
        // 4. KeyboardController should be placed after GameWindowHandler.
        // 5. GameTraceHandler should come before other input handlers, otherwise Ctrl+Shift+R will open up the rest
        //    menu.
        application.installComponent(new EngineControlComponent());
        application.installComponent(new EngineTraceSimpleRecorder());
        application.installComponent(new EngineTraceSimplePlayer());
        application.installComponent(new EngineDeterministicComponent());
        application.installComponent(new EngineTraceRecorder());
        application.installComponent(new EngineTracePlayer());
        application.installComponent(new EngineRandomComponent());
        application.installComponent(new KeyboardController());
        application.installComponent(new GameWindowHandler());
        application.installComponent(new GameTraceHandler());
        application.component(EngineRandomComponent.class).setTracing(options.tracingRng);
    }

    @Override
    public void close() {
        if (application != null) {
            if (application.components().contains(EngineControlComponent.class))
                application.removeComponent(EngineControlComponent.class).close(); // Join the control thread first.

            game = null;
            if (engine != null) {
                engine.close();
                engine = null;
                Engine.engine = null;
            }
            if (overlaySystem != null) {
                overlaySystem.close();
                overlaySystem = null;
            }
            if (scriptingSystem != null) {
                scriptingSystem.close();
                scriptingSystem = null;
            }
            if (renderer != null) {
                renderer.close();
                renderer = null;
                Renderer.render = null;
            }

            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.eventLoop = null;
            EngineGlobals.window = null;
            EngineGlobals.eventHandler = null;
            EngineGlobals.openGLContext = null;
            application.close();
            application = null;
        }

        if (platform != null) {
            platform.close();
            platform = null;
        }

        logStarter.close(); // Writes into the user fs, so has to be closed before it.
        fsStarter.close();
    }

    /**
     * Runs the game until it exits, then saves the config.
     */
    public void run() {
        if (options.exitAfterStart)
            application.component(EngineControlComponent.class).runControlRoutine(EngineController::exitGame);

        game.run();

        application.component(GameWindowHandler.class).updateConfigFromWindow(config);
        try (OutputStream stream = ufs.openForWriting(configName)) {
            config.save(stream);
        }
        mmInfo("Configuration file '{}' saved!", ufs.displayPath(configName));
    }

    /**
     * Runs the game with a routine that drives it, then exits.
     *
     * @param controlRoutine                Routine to run on the control thread once the game is up.
     */
    public void runInstrumented(Consumer<EngineController> controlRoutine) {
        assert !options.exitAfterStart;

        // Instrumentation implies that we'll be running traces, either hand-crafted, or from files. So calling
        // prepareForPlayback here makes sense. This also disables intro videos.
        EngineTraceStateAccessor.prepareForPlayback(config, new ConfigPatch());

        application.component(EngineControlComponent.class).runControlRoutine(game -> {
            game.tick(10); // Let the game thread initialize everything.

            controlRoutine.accept(game);

            game.exitGame();
        });

        run();
    }

    static void resolveUserPath(Environment environment, GameStarterOptions options) {
        if (options.userPath.isEmpty())
            options.userPath = PathResolver.resolveMm7UserPath(environment);
    }

    static void resolveDataPath(Environment environment, GameStarterOptions options) {
        List<OePath> candidates = options.dataPath.isEmpty()
                ? PathResolver.resolveMm7Paths(environment)
                : List.of(options.dataPath);

        // TODO(captainurist): show this in a message box once we have proper user-facing error reporting.
        if (candidates.isEmpty())
            throw new OeException("Couldn't find any folder to look for game data in");

        for (int i = 0; i < candidates.size(); i++) {
            OePath candidate = candidates.get(i);
            if (!Fs.exists(candidate)) {
                mmInfo("Data path #{} ('{}') doesn't exist.", i + 1, candidate);
                continue;
            }

            Optional<String> missingFile = PathResolver.validateMm7Path(candidate);
            if (missingFile.isPresent()) {
                mmInfo("Data path #{} ('{}') is missing file '{}'.", i + 1, candidate, missingFile.get());
            } else {
                mmInfo("Data path #{} ('{}') is OK!", i + 1, candidate);
                options.dataPath = candidate;
                break;
            }
        }

        // Just use the last data path if all paths are invalid. We'll throw later.
        if (options.dataPath.isEmpty())
            options.dataPath = candidates.getLast();
    }

    static void failOnInvalidPath(OePath dataPath, Platform platform) {
        Optional<String> missingFile = PathResolver.validateMm7Path(dataPath);
        if (missingFile.isEmpty())
            return;

        platform.showMessageBox("CRITICAL ERROR: missing resources", "Required file '" + missingFile.get()
                + "' not found.\n\nYou should acquire licensed copy of M&M VII and copy its resources to " + dataPath
                + ".");
        throw new OeException("Data folder '{}' validation failed, missing '{}'", dataPath, missingFile.get());
    }

    static void migrateSaves() {
        mmInfo("Migrating save files from '{}' to '{}'...", dfs.displayPath("saves"), ufs.displayPath("saves"));

        if (ufs.exists("saves") && !ufs.ls("saves").isEmpty()) {
            mmInfo("    Target saves directory is not empty, skipping saves migration.");
        } else if (!dfs.exists("saves")) {
            mmInfo("    No save files to migrate.");
        } else {
            for (DirectoryEntry entry : dfs.ls("saves")) {
                if (entry.type() == FILE_REGULAR) {
                    String path = "saves/" + entry.name();
                    ufs.write(path, dfs.read(path));
                    mmInfo("    Copied '{}'.", entry.name());
                }
            }
        }
    }
}
