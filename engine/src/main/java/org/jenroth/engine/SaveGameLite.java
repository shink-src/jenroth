package org.jenroth.engine;

import org.jenroth.utility.memory.Blob;

/**
 * The parts of a savegame that the save/load menu shows.
 */
public class SaveGameLite {
    public SaveGameHeader header = new SaveGameHeader();
    public Blob thumbnail = new Blob();
}
