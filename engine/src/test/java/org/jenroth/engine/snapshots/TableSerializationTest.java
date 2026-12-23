package org.jenroth.engine.snapshots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.jenroth.engine.data.SoundId.SOUND_AcidBurstImpact;
import static org.jenroth.engine.data.SoundId.SOUND_DwarfWeaponShop02;
import static org.jenroth.engine.data.SoundId.SOUND_HumanTownHall;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE1;
import static org.jenroth.engine.data.Tileset.TILESET_GRASS;
import static org.jenroth.engine.objects.MonsterId.MONSTER_FIRST;
import static org.jenroth.engine.objects.MonsterId.MONSTER_LAST;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.tables.MonsterTable;
import org.jenroth.engine.tables.TileTable;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.media.audio.SoundList;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

class TableSerializationTest {
    @Test
    void soundsThatMM7FilesUnderWrongIdsAreMoved() {
        // Town hall greetings, the Acid Burst impact and the dwarf smith play under the ids the game looks up.
        SoundList sounds = new SoundList();
        TableSerialization.deserialize(table(List.of(
                sound("Human Town Hall", 34302),
                sound("AcidBurstImpact", 12071),
                sound("Dwarf Weapon Shop 02", 38202),
                sound("first", 5),
                sound("second", 5))), sounds);

        assertEquals("Human Town Hall", sounds.soundInfo(SOUND_HumanTownHall).name);
        assertNull(sounds.soundInfo(SoundId.of(34302)));
        assertEquals("AcidBurstImpact", sounds.soundInfo(SOUND_AcidBurstImpact).name);
        assertEquals("Dwarf Weapon Shop 02", sounds.soundInfo(SOUND_DwarfWeaponShop02).name);
        assertEquals("second", sounds.soundInfo(SoundId.of(5)).name);
    }

    @Test
    void theFirstTileOfATilesetAndVariantWins() {
        // MM7 data lists some tileset and variant pairs more than once.
        TileTable tiles = new TileTable();
        TableSerialization.deserialize(table(List.of(
                tile("", TilesetMm7.Values.TILESET_MM7_INVALID),
                tile("grass", TilesetMm7.Values.TILESET_MM7_GRASS),
                tile("grass2", TilesetMm7.Values.TILESET_MM7_GRASS))), tiles);

        assertEquals(1, tiles.tileId(TILESET_GRASS, TILE_VARIANT_BASE1));
        assertEquals("grass2", tiles.tile(2).textureName);
    }

    @Test
    void monsterTableTakesTheVanillaRecordsWithoutTheLast() {
        // The last of the 277 monster records is unused.
        List<MonsterDataMm7> records = new ArrayList<>();
        for (int i = 0; i < 276; i++) {
            MonsterDataMm7 record = new MonsterDataMm7();
            CommonSnapshots.snapshot("monster" + i, record.internalMonsterName);
            records.add(record);
        }
        MonsterTable monsters = new MonsterTable();
        assertThrows(OeException.class, () -> TableSerialization.deserialize(table(records), monsters));

        records.add(new MonsterDataMm7());
        TableSerialization.deserialize(table(records), monsters);

        assertEquals("monster0", monsters.monsters.get(MONSTER_FIRST).internalMonsterName);
        assertEquals("monster275", monsters.monsters.get(MONSTER_LAST).internalMonsterName);
    }

    private static Blob table(List<? extends BinaryWritable> records) {
        return BlobSerialization.serialize(writer -> writer.vector(records, (w, record) -> record.write(w)));
    }

    private static SoundInfoMm7 sound(String name, int soundId) {
        SoundInfoMm7 result = new SoundInfoMm7();
        CommonSnapshots.snapshot(name, result.name);
        result.soundId = soundId;
        return result;
    }

    private static TileDataMm7 tile(String textureName, int tileset) {
        TileDataMm7 result = new TileDataMm7();
        CommonSnapshots.snapshot(textureName, result.textureName);
        result.tileset = new TilesetMm7(tileset);
        return result;
    }
}
