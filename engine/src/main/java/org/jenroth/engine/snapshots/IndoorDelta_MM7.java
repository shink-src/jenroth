package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * Contents of a `.dlv` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class IndoorDelta_MM7 implements BinaryWritable {
    public LocationHeader_MM7 header = new LocationHeader_MM7();
    public byte[] visibleOutlines = new byte[875];
    public int[] faceAttributes = new int[0];
    public int[] decorationFlags = new int[0];
    public ArrayList<Actor_MM7> actors = new ArrayList<>();
    public ArrayList<SpriteObject_MM7> spriteObjects = new ArrayList<>();
    public ArrayList<Chest_MM7> chests = new ArrayList<>();
    public ArrayList<BLVDoor_MM7> doors = new ArrayList<>();
    public short[] doorsData = new short[0];
    public PersistentVariables_MM7 eventVariables = new PersistentVariables_MM7();
    public long lastVisitTime;
    public MapWeather_MM7 weather = new MapWeather_MM7(); // Not used, indoor maps have no weather.

    /**
     * @param reader                        Source stream.
     * @param ctx                           The level that this delta belongs to, it determines the array sizes.
     */
    public static IndoorDelta_MM7 read(BinaryReader reader, IndoorLocation_MM7 ctx) {
        IndoorDelta_MM7 result = new IndoorDelta_MM7();
        result.header = LocationHeader_MM7.read(reader);
        result.visibleOutlines = reader.bytes(875);
        result.faceAttributes = reader.i32Array(ctx.faces.size());
        result.decorationFlags = reader.u16Array(ctx.decorations.size());
        result.actors = reader.vector(Actor_MM7::read);
        result.spriteObjects = reader.vector(SpriteObject_MM7::read);
        result.chests = reader.vector(Chest_MM7::read);
        result.doors = reader.array(Math.toIntExact(ctx.doorCount), BLVDoor_MM7::read);
        result.doorsData = reader.i16Array(ctx.header.doorsDataSizeBytes / 2);
        result.eventVariables = PersistentVariables_MM7.read(reader);
        result.lastVisitTime = reader.i64();
        result.weather = MapWeather_MM7.read(reader);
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
