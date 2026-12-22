package org.jenroth.engine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.jenroth.engine.graphics.Overlays.ActiveOverlayList;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.utility.memory.Blob;

/**
 * Everything that a savegame holds.
 */
public class SaveGame {
    public SaveGameHeader header = new SaveGameHeader();
    public Party party = new Party();
    public Timer eventTimer = new Timer();
    public ActiveOverlayList overlays = new ActiveOverlayList();
    public NPCData[] npcData = Stream.generate(NPCData::new).limit(501).toArray(NPCData[]::new);
    public int[] npcGroups = new int[51];
    public Map<String, Blob> mapDeltas = new LinkedHashMap<>(); // Map deltas by name, e.g. "out01.ddm", "d29.dlv".
    public Blob thumbnail = new Blob();
}
