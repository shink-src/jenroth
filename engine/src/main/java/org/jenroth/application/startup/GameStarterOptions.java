package org.jenroth.application.startup;

import org.jenroth.library.logger.LogLevel;
import org.jenroth.utility.system.OePath;

public class GameStarterOptions {
    public OePath dataPath = OePath.EMPTY; // Path to game data.
    public OePath userPath = OePath.EMPTY; // Path to user data.
    public LogLevel logLevel = null; // Override log level, null to use the one from the config.
    public boolean ramFsUserData = false; // Use in-memory file system for user data, don't read/write config & saves
                                          // from/to disk. This also means that default config will be used.
    public boolean headless = false; // Run in headless mode.
    public boolean tracingRng = false; // Use tracing random engine?
    public boolean quickStart = false; // Skip whatever slow initialization that we have, including additional asset
                                       // generation.
    public boolean exitAfterStart = false; // Leave through the main menu as soon as the game is up.
}
