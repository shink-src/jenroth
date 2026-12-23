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
        ActiveOverlayMm7.class, ActiveOverlayListMm7.class, ActorMm7.class, ActorJobMm7.class, BBoxsMm7.class,
        BLVDoorMm7.class, BLVFaceMm7.class, BLVFaceExtraMm7.class, BLVHeaderMm7.class, BLVLightMm6.class,
        BLVLightMm7.class, BLVMapOutlineMm7.class, BLVSectorMm7.class, BSPModelDataMm7.class, BSPNodeMm7.class,
        CharacterMm7.class, CharacterConditionsMm7.class, ChestMm7.class, ChestDataMm7.class,
        DecorationDataMm6.class, DecorationDataMm7.class, IconFrameDataMm7.class, ItemMm7.class,
        LevelDecorationMm7.class, LloydBeaconMm7.class, LocationHeaderMm7.class, LocationInfoMm7.class,
        MapWeatherMm7.class, MonsterDataMm6.class, MonsterDataMm7.class, MonsterInfoMm7.class, NPCDataMm7.class,
        ObjectDataMm6.class, ObjectDataMm7.class, ODMFaceMm7.class, OutdoorTileTypeMm7.class,
        OverlayDataMm7.class, PartyMm7.class, PartyTimeStructMm7.class, PersistentVariablesMm7.class,
        PlanefMm7.class, PlaneiMm7.class, PointerMm7.class, PortraitFrameDataMm7.class, SaveGameHeaderMm7.class,
        SoundInfoMm6.class, SoundInfoMm7.class, SpawnPointMm6.class, SpawnPointMm7.class, SpellBuffMm7.class,
        SpriteFrameMm6.class, SpriteFrameMm7.class, SpriteObjectMm7.class, TextureFrameDataMm7.class,
        TileDataMm7.class, TimerMm7.class, UIAnimationMm6.class,
    })
    void readConsumesSizeAndWriteReproducesTheBytes(Class<? extends BinaryWritable> type) throws Exception {
        int size = type.getField("SIZE").getInt(null);
        Method read = type.getMethod("read", BinaryReader.class);

        // These two have bool fields, which only write back 0 and 1.
        boolean hasBools = type == CharacterMm7.class || type == PartyMm7.class;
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
