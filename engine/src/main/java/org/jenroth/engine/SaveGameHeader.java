package org.jenroth.engine;

import org.jenroth.core.time.Time;

public class SaveGameHeader {
    public String name = ""; // Save name, as displayed in the save list in-game.
    public String locationName = ""; // Name of the map, e.g. "out01.odm".
    public Time playingTime = new Time(); // Game time of the save.
}
