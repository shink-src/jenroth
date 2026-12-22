package org.jenroth.engine.snapshots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.Random;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.utility.memory.Blob;

class EntitySnapshotsLayoutTest {
    @ParameterizedTest
    @ValueSource(classes = {
        ActiveOverlay_MM7.class, ActiveOverlayList_MM7.class, Actor_MM7.class, ActorJob_MM7.class, BBoxs_MM7.class,
        BLVDoor_MM7.class, BLVFace_MM7.class, BLVFaceExtra_MM7.class, BLVHeader_MM7.class, BLVLight_MM6.class,
        BLVLight_MM7.class, BLVMapOutline_MM7.class, BLVSector_MM7.class, BSPModelData_MM7.class, BSPNode_MM7.class,
        Character_MM7.class, CharacterConditions_MM7.class, Chest_MM7.class, ChestData_MM7.class,
        DecorationData_MM6.class, DecorationData_MM7.class, IconFrameData_MM7.class, Item_MM7.class,
        LevelDecoration_MM7.class, LloydBeacon_MM7.class, LocationHeader_MM7.class, LocationInfo_MM7.class,
        MapWeather_MM7.class, MonsterData_MM6.class, MonsterData_MM7.class, MonsterInfo_MM7.class, NPCData_MM7.class,
        ObjectData_MM6.class, ObjectData_MM7.class, ODMFace_MM7.class, OutdoorTileType_MM7.class,
        OverlayData_MM7.class, Party_MM7.class, PartyTimeStruct_MM7.class, PersistentVariables_MM7.class,
        Planef_MM7.class, Planei_MM7.class, Pointer_MM7.class, PortraitFrameData_MM7.class, SaveGameHeader_MM7.class,
        SoundInfo_MM6.class, SoundInfo_MM7.class, SpawnPoint_MM6.class, SpawnPoint_MM7.class, SpellBuff_MM7.class,
        SpriteFrame_MM6.class, SpriteFrame_MM7.class, SpriteObject_MM7.class, TextureFrameData_MM7.class,
        TileData_MM7.class, Timer_MM7.class, UIAnimation_MM6.class,
    })
    void readConsumesSizeAndWriteReproducesTheBytes(Class<? extends BinaryWritable> type) throws Exception {
        int size = type.getField("SIZE").getInt(null);
        Method read = type.getMethod("read", BinaryReader.class);

        // These two have bool fields, which only write back 0 and 1.
        boolean hasBools = type == Character_MM7.class || type == Party_MM7.class;
        byte[] bytes = new byte[size];
        Random random = new Random(size);
        for (int i = 0; i < size; i++)
            bytes[i] = (byte) (hasBools ? random.nextInt(2) : random.nextInt(256));

        // Deserialization fails on leftover bytes and on reads past the end.
        BinaryWritable value = BlobSerialization.deserialize(Blob.view(bytes), reader -> {
            try {
                return (BinaryWritable) read.invoke(null, reader);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        Blob written = BlobSerialization.serialize(value);
        assertEquals(size, written.size());
        assertArrayEquals(bytes, written.toByteArray());
    }
}
