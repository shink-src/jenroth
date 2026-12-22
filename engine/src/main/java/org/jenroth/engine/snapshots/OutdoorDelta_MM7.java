package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

/**
 * Contents of a `.ddm` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class OutdoorDelta_MM7 implements BinaryWritable {
    public LocationHeader_MM7 header = new LocationHeader_MM7();
    public int[][] fullyRevealedCells = new int[88][11];
    public int[][] partiallyRevealedCells = new int[88][11];
    public int[] faceAttributes = new int[0];
    public int[] decorationFlags = new int[0];
    public ArrayList<Actor_MM7> actors = new ArrayList<>();
    public ArrayList<SpriteObject_MM7> spriteObjects = new ArrayList<>();
    public ArrayList<Chest_MM7> chests = new ArrayList<>();
    public PersistentVariables_MM7 eventVariables = new PersistentVariables_MM7();
    public long lastVisitTime;
    public MapWeather_MM7 weather = new MapWeather_MM7();

    /**
     * @param reader                        Source stream.
     * @param ctx                           The level that this delta belongs to, it determines the array sizes.
     */
    public static OutdoorDelta_MM7 read(BinaryReader reader, OutdoorLocation_MM7 ctx) {
        int totalFaces = 0;
        for (BSPModelData_MM7 model : ctx.models)
            totalFaces += model.numFaces;

        OutdoorDelta_MM7 result = new OutdoorDelta_MM7();
        result.header = LocationHeader_MM7.read(reader);
        for (int i = 0; i < 88; i++)
            result.fullyRevealedCells[i] = reader.u8Array(11);
        for (int i = 0; i < 88; i++)
            result.partiallyRevealedCells[i] = reader.u8Array(11);
        result.faceAttributes = reader.i32Array(totalFaces);
        result.decorationFlags = reader.u16Array(ctx.decorations.size());
        result.actors = reader.vector(Actor_MM7::read);
        result.spriteObjects = reader.vector(SpriteObject_MM7::read);
        result.chests = reader.vector(Chest_MM7::read);
        result.eventVariables = PersistentVariables_MM7.read(reader);
        result.lastVisitTime = reader.i64();
        result.weather = MapWeather_MM7.read(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        header.write(writer);
        writeCells(writer, fullyRevealedCells);
        writeCells(writer, partiallyRevealedCells);
        writer.i32Array(faceAttributes);
        writer.u16Array(decorationFlags);
        writer.vector(actors);
        writer.vector(spriteObjects);
        writer.vector(chests);
        eventVariables.write(writer);
        writer.i64(lastVisitTime);
        weather.write(writer);
    }

    private static void writeCells(BinaryWriter writer, int[][] cells) {
        assert cells.length == 88;
        for (int[] row : cells) {
            assert row.length == 11;
            writer.u8Array(row);
        }
    }
}
