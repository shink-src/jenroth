package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * Contents of a `.dlv` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class IndoorDeltaMm7 implements BinaryWritable {
    public LocationHeaderMm7 header = new LocationHeaderMm7();
    public byte[] visibleOutlines = new byte[875];
    public int[] faceAttributes = new int[0];
    public int[] decorationFlags = new int[0];
    public ArrayList<ActorMm7> actors = new ArrayList<>();
    public ArrayList<SpriteObjectMm7> spriteObjects = new ArrayList<>();
    public ArrayList<ChestMm7> chests = new ArrayList<>();
    public ArrayList<BLVDoorMm7> doors = new ArrayList<>();
    public short[] doorsData = new short[0];
    public PersistentVariablesMm7 eventVariables = new PersistentVariablesMm7();
    public long lastVisitTime;
    public MapWeatherMm7 weather = new MapWeatherMm7(); // Not used, indoor maps have no weather.

    /**
     * @param reader                        Source stream.
     * @param ctx                           The level that this delta belongs to, it determines the array sizes.
     */
    public static IndoorDeltaMm7 read(BinaryReader reader, IndoorLocationMm7 ctx) {
        IndoorDeltaMm7 result = new IndoorDeltaMm7();
        result.header = LocationHeaderMm7.read(reader);
        result.visibleOutlines = reader.bytes(875);
        result.faceAttributes = reader.i32Array(ctx.faces.size());
        result.decorationFlags = reader.u16Array(ctx.decorations.size());
        result.actors = reader.vector(ActorMm7::read);
        result.spriteObjects = reader.vector(SpriteObjectMm7::read);
        result.chests = reader.vector(ChestMm7::read);
        result.doors = reader.array(Math.toIntExact(ctx.doorCount), BLVDoorMm7::read);
        result.doorsData = reader.i16Array(ctx.header.doorsDataSizeBytes / 2);
        result.eventVariables = PersistentVariablesMm7.read(reader);
        result.lastVisitTime = reader.i64();
        result.weather = MapWeatherMm7.read(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        header.write(writer);
        assert visibleOutlines.length == 875;
        writer.bytes(visibleOutlines);
        writer.i32Array(faceAttributes);
        writer.u16Array(decorationFlags);
        writer.vector(actors);
        writer.vector(spriteObjects);
        writer.vector(chests);
        writer.elements(doors);
        writer.i16Array(doorsData);
        eventVariables.write(writer);
        writer.i64(lastVisitTime);
        weather.write(writer);
    }
}
