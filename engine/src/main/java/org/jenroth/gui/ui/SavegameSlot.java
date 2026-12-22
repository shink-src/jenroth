package org.jenroth.gui.ui;

import org.jenroth.engine.SaveGameHeader;
import org.jenroth.engine.graphics.GraphicsImage;

public class SavegameSlot {
    public String fileName = "";
    public SaveGameHeader header = new SaveGameHeader();
    public GraphicsImage thumbnail;
}
