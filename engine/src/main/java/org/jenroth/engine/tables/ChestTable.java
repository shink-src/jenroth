package org.jenroth.engine.tables;

import java.util.Arrays;

import org.jenroth.engine.data.ChestData;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public final class ChestTable {
    private static final int[] chestPixelOffsetX = {42, 18, 18, 42, 42, 42, 18, 42};
    private static final int[] chestPixelOffsetY = {34, 30, 30, 34, 34, 34, 30, 34};
    private static final int[] chestWidthsByType = {9, 9, 9, 9, 9, 9, 9, 9};
    private static final int[] chestHeightsByType = {9, 9, 9, 9, 9, 9, 9, 9};

    public static final ChestData[] chestTable = new ChestData[8];

    static {
        Arrays.setAll(chestTable, i -> new ChestData());
    }

    public static void initializeChests() {
        // MM7 has dchest.bin in events.lod to store the chest table, and it's storing parts of chest data that we need
        // (see ChestData_MM7). However, most of its fields, are unused, and texture ids are always equal chest id + 1.
        // So we just skip loading it, the sizes and offsets were hardcoded into the binary anyway.
        for (int i = 0; i < chestTable.length; i++) {
            chestTable[i].size = new Sizei(chestWidthsByType[i], chestHeightsByType[i]);
            chestTable[i].inventoryOffset = new Vec2i(chestPixelOffsetX[i], chestPixelOffsetY[i]);
            chestTable[i].textureName = Format.format("chest{:02}", i + 1);
        }
    }

    private ChestTable() {
    }
}
