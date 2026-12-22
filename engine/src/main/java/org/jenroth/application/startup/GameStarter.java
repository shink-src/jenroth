package org.jenroth.application.startup;

import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.MM_CRITICAL;
import static org.jenroth.library.logger.Logger.MM_INFO;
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

    private final GameStarterOptions _options;
    private final FileSystemStarter _fsStarter = new FileSystemStarter();
    private final LogStarter _logStarter = new LogStarter();
    private GameConfig _config;
    private Platform _platform;
    private PlatformApplication _application;
    private Renderer _renderer;
    private OverlaySystem _overlaySystem;
    private Engine _engine;
    private Game _game;
    private ScriptingSystem _scriptingSystem;

    public GameStarter(GameStarterOptions options) {
        _options = options;

        // Note: basic logging is initialized in LogStarter constructor, so it's safe to log here.
        Engine.LogEngineBuildInfo();

        try {
            initialize();
        } catch (RuntimeException e) {
            MM_CRITICAL("Terminated with exception: {}", e.getMessage());
            close();
            throw e;
        }
    }

    public PlatformApplication application() {
        return _application;
    }

    public GameConfig config() {
        return _config;
    }

    private void initialize() {
        Environment environment = Environment.createStandardEnvironment();

        resolveUserPath(environment, _options);
        _fsStarter.initUserFs(_options.ramFsUserData, _options.userPath);
        MM_INFO("Using user path '{}'.", ufs.displayPath(""));

        _config = new GameConfig();
        if (ufs.exists(configName)) {
            try (InputStream stream = ufs.openForReading(configName)) {
                _config.load(stream);
            }
            MM_INFO("Configuration file '{}' loaded!", ufs.displayPath(configName));
        } else {
            _config.reset();
            MM_INFO("Could not read configuration file '{}'! Loaded default configuration instead!",
                    ufs.displayPath(configName));
        }
        MM_INFO("Built in resource override is {}.",
                _config.debug.OverrideBuiltInResources.value() ? "enabled" : "disabled");

        if (_options.quickStart) {
            _config.graphics.GenerateTiles.setValue(false);
            _config.graphics.Saturation.setValue(1.0f);
            _config.graphics.Lightness.setValue(1.0f);
        }

        // Finish logger init now that we have user fs and know the desired log level.
        _logStarter.initialize(ufs, _options.logLevel != null ? _options.logLevel : _config.debug.LogLevel.value());

        // TODO(captainurist): actually move datapath to config?
        resolveDataPath(environment, _options);
        _fsStarter.initDataFs(_options.dataPath, _config.debug.OverrideBuiltInResources.value());
        MM_INFO("Using data path '{}'.", _options.dataPath); // dfs.displayPath("") would show "embedded://...".

        // We don't migrate anything but saves.
        if (!_options.ramFsUserData && !_options.dataPath.normalized().equals(_options.userPath.normalized()))
            migrateSaves();

        _platform = _options.headless
                ? new NullPlatform(new NullPlatformOptions())
                : Platform.createStandardPlatform();

        // OpenAL is only configurable through env variables. Without this game tests on CI macos hang on init.
        if (_options.headless)
            environment.setenv("ALSOFT_DRIVERS", "null");

        failOnInvalidPath(_options.dataPath, _platform);

        createApplication();

        // Init main window. Should happen before the renderer init, which depends on window dimensions & mode.
        _application.component(GameWindowHandler.class).UpdateWindowFromConfig(_config);

        // Init renderer.
        RendererType rendererType =
                _options.headless ? RendererType.RENDERER_NULL : _config.graphics.Renderer.value();
        _renderer = RendererFactory.createRenderer(rendererType, _config);
        Renderer.render = _renderer;
        _renderer.Initialize();

        // Init overlays.
        _overlaySystem = new OverlaySystem(_renderer, _application);

        // Init io.
        KeyboardActionMapping.keyboardActionMapping = new KeyboardActionMapping(_config);
        KeyboardInputHandler.keyboardInputHandler = new KeyboardInputHandler(
                _application.component(KeyboardController.class), KeyboardActionMapping.keyboardActionMapping);
        Mouse.mouse = EngineIocContainer.ResolveMouse();

        // Init engine.
        _engine = new Engine(_config, _overlaySystem);
        Engine.engine = _engine;
        _engine.Initialize();

        _game = new Game(_application);
        initScripting();
    }

    private void initScripting() {
        _scriptingSystem = new ScriptingSystem("scripts", "init.lua", _application, _logStarter.rootSink(), dfs);
        _scriptingSystem.addBindings("log", new LoggerBindings());
        _scriptingSystem.addBindings("game", new GameBindings());
        _scriptingSystem.addBindings("config", new ConfigBindings(_config));
        _scriptingSystem.addBindings("platform", new PlatformBindings(_application));
        _scriptingSystem.addBindings("input", new InputBindings());
        _scriptingSystem.addBindings("overlay", new OverlayBindings(_overlaySystem));
        _scriptingSystem.addBindings("audio", new AudioBindings());
        _scriptingSystem.addBindings("renderer", new RendererBindings());
        _scriptingSystem.executeEntryPoint();
    }

    private void createApplication() {
        boolean vulkan = !_options.headless && _config.graphics.Renderer.value() == RendererType.RENDERER_VULKAN;
        _application = new PlatformApplication(_platform, vulkan);
        EngineGlobals.application = _application;
        EngineGlobals.platform = _application.platform();
        EngineGlobals.eventLoop = _application.eventLoop();
        EngineGlobals.window = _application.window();
        EngineGlobals.eventHandler = _application.eventHandler();
        EngineGlobals.openGLContext = _application.openGLContext(); // OK to store even if not yet initialized.

        // On linux the only way to set window icon is through an API call.
        if (System.getProperty("os.name").startsWith("Linux"))
            _application.window().setIcon(Png.decode(dfs.read("images/Jenroth.png")));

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
        _application.installComponent(new EngineControlComponent());
        _application.installComponent(new EngineTraceSimpleRecorder());
        _application.installComponent(new EngineTraceSimplePlayer());
        _application.installComponent(new EngineDeterministicComponent());
        _application.installComponent(new EngineTraceRecorder());
        _application.installComponent(new EngineTracePlayer());
        _application.installComponent(new EngineRandomComponent());
        _application.installComponent(new KeyboardController());
        _application.installComponent(new GameWindowHandler());
        _application.installComponent(new GameTraceHandler());
        _application.component(EngineRandomComponent.class).setTracing(_options.tracingRng);
    }

    @Override
    public void close() {
        if (_application != null) {
            if (_application.components().contains(EngineControlComponent.class))
                _application.removeComponent(EngineControlComponent.class).close(); // Join the control thread first.

            _game = null;
            if (_engine != null) {
                _engine.close();
                _engine = null;
                Engine.engine = null;
            }
            if (_overlaySystem != null) {
                _overlaySystem.close();
                _overlaySystem = null;
            }
            if (_scriptingSystem != null) {
                _scriptingSystem.close();
                _scriptingSystem = null;
            }
            if (_renderer != null) {
                _renderer.close();
                _renderer = null;
                Renderer.render = null;
            }

            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.eventLoop = null;
            EngineGlobals.window = null;
            EngineGlobals.eventHandler = null;
            EngineGlobals.openGLContext = null;
            _application.close();
            _application = null;
        }

        if (_platform != null) {
            _platform.close();
            _platform = null;
        }

        _logStarter.close(); // Writes into the user fs, so has to be closed before it.
        _fsStarter.close();
    }

    /**
     * Runs the game until it exits, then saves the config.
     */
    public void run() {
        if (_options.exitAfterStart)
            _application.component(EngineControlComponent.class).runControlRoutine(EngineController::exitGame);

        _game.run();

        _application.component(GameWindowHandler.class).UpdateConfigFromWindow(_config);
        try (OutputStream stream = ufs.openForWriting(configName)) {
            _config.save(stream);
        }
        MM_INFO("Configuration file '{}' saved!", ufs.displayPath(configName));
    }

    /**
     * Runs the game with a routine that drives it, then exits.
     *
     * @param controlRoutine                Routine to run on the control thread once the game is up.
     */
    public void runInstrumented(Consumer<EngineController> controlRoutine) {
        assert !_options.exitAfterStart;

        // Instrumentation implies that we'll be running traces, either hand-crafted, or from files. So calling
        // prepareForPlayback here makes sense. This also disables intro videos.
        EngineTraceStateAccessor.prepareForPlayback(_config, new ConfigPatch());

        _application.component(EngineControlComponent.class).runControlRoutine(game -> {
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
                MM_INFO("Data path #{} ('{}') doesn't exist.", i + 1, candidate);
                continue;
            }

            Optional<String> missingFile = PathResolver.validateMm7Path(candidate);
            if (missingFile.isPresent()) {
                MM_INFO("Data path #{} ('{}') is missing file '{}'.", i + 1, candidate, missingFile.get());
            } else {
                MM_INFO("Data path #{} ('{}') is OK!", i + 1, candidate);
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
        MM_INFO("Migrating save files from '{}' to '{}'...", dfs.displayPath("saves"), ufs.displayPath("saves"));

        if (ufs.exists("saves") && !ufs.ls("saves").isEmpty()) {
            MM_INFO("    Target saves directory is not empty, skipping saves migration.");
        } else if (!dfs.exists("saves")) {
            MM_INFO("    No save files to migrate.");
        } else {
            for (DirectoryEntry entry : dfs.ls("saves")) {
                if (entry.type() == FILE_REGULAR) {
                    String path = "saves/" + entry.name();
                    ufs.write(path, dfs.read(path));
                    MM_INFO("    Copied '{}'.", entry.name());
                }
            }
        }
    }
}
