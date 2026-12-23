package org.jenroth.engine.snapshots;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodOpenFlag;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

/**
 * Contents of a savegame file, which is a LOD archive.
 */
public final class SaveGameMm7 {
    public record BeaconKey(int playerIndex, int beaconIndex) {}

    public SaveGameHeaderMm7 header = new SaveGameHeaderMm7(); // In header.bin.
    public PartyMm7 party = new PartyMm7(); // In party.bin.
    public TimerMm7 eventTimer = new TimerMm7(); // In clock.bin.
    public ActiveOverlayListMm7 overlays = new ActiveOverlayListMm7(); // In overlay.bin.
    public NPCDataMm7[] npcData = Stream.generate(NPCDataMm7::new).limit(501)
            .toArray(NPCDataMm7[]::new); // In npcdata.bin.
    public int[] npcGroups = new int[51]; // In npcgroup.bin.
    public Map<String, Blob> mapDeltas = new LinkedHashMap<>(); // Map deltas by name, e.g. "out01.ddm", "d29.dlv".
    public Map<BeaconKey, Blob> lloydImages = new LinkedHashMap<>(); // Lloyd's Beacon images as PCX blobs.
    public Blob thumbnail = new Blob(); // In image.pcx - save thumbnail.

    public static SaveGameMm7 deserialize(Blob src) {
        SaveGameMm7 result = new SaveGameMm7();
        try (LodReader lodReader = new LodReader(src, LodOpenFlag.LOD_ALLOW_DUPLICATES)) {
            result.header = BlobSerialization.deserialize(lodReader.read("header.bin"), SaveGameHeaderMm7::read);
            result.party = BlobSerialization.deserialize(lodReader.read("party.bin"), PartyMm7::read);
            result.eventTimer = BlobSerialization.deserialize(lodReader.read("clock.bin"), TimerMm7::read);
            result.overlays = BlobSerialization.deserialize(lodReader.read("overlay.bin"), ActiveOverlayListMm7::read);
            result.npcData = BlobSerialization.deserialize(lodReader.read("npcdata.bin"),
                    reader -> reader.array(result.npcData, NPCDataMm7::read));
            result.npcGroups = BlobSerialization.deserialize(lodReader.read("npcgroup.bin"),
                    reader -> reader.u16Array(51));

            for (String name : lodReader.ls())
                if (name.endsWith(".ddm") || name.endsWith(".dlv"))
                    result.mapDeltas.put(name, lodReader.read(name));

            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 5; j++) {
                    String name = lloydImageName(i, j);
                    if (lodReader.exists(name))
                        result.lloydImages.put(new BeaconKey(i, j), lodReader.read(name));
                }
            }

            result.thumbnail = lodReader.read("image.pcx");
        }
        return result;
    }

    public Blob serialize() {
        LodInfo lodInfo = new LodInfo();
        lodInfo.version = LodVersion.LOD_VERSION_MM7;
        lodInfo.rootName = "chapter";
        lodInfo.description = "newmaps for MMVII";

        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob);
             LodWriter lodWriter = new LodWriter(stream, lodInfo)) {
            lodWriter.write("header.bin", BlobSerialization.serialize(header));
            lodWriter.write("party.bin", BlobSerialization.serialize(party));
            lodWriter.write("clock.bin", BlobSerialization.serialize(eventTimer));
            lodWriter.write("overlay.bin", BlobSerialization.serialize(overlays));
            lodWriter.write("npcdata.bin", BlobSerialization.serialize(writer -> writer.elements(npcData)));
            lodWriter.write("npcgroup.bin", BlobSerialization.serialize(writer -> writer.u16Array(npcGroups)));

            mapDeltas.forEach(lodWriter::write);
            lloydImages.forEach((key, blob) ->
                    lodWriter.write(lloydImageName(key.playerIndex(), key.beaconIndex()), blob));

            lodWriter.write("image.pcx", thumbnail);

            // Apparently vanilla had two bugs canceling each other out:
            // 1. Broken binary search implementation when looking up LOD entries.
            // 2. Writing additional duplicate entry at the end of a saves LOD file.
            // Our code doesn't support duplicate entries, so we just add a dummy entry.
            lodWriter.write("z.bin", Blob.fromString("dummy"));
        }
        return result[0];
    }

    private static String lloydImageName(int playerIndex, int beaconIndex) {
        return "lloyd" + (playerIndex + 1) + (beaconIndex + 1) + ".pcx";
    }
}
