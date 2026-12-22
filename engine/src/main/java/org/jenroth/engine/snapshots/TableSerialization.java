package org.jenroth.engine.snapshots;

import static org.jenroth.engine.data.SoundId.SOUND_AcidBurstImpact;
import static org.jenroth.engine.data.SoundId.SOUND_DwarfWeaponShop01;
import static org.jenroth.engine.data.SoundId.SOUND_DwarfWeaponShop02;
import static org.jenroth.engine.data.SoundId.SOUND_DwarfWeaponShop03;
import static org.jenroth.engine.data.SoundId.SOUND_DwarfWeaponShop04;
import static org.jenroth.engine.data.SoundId.SOUND_HumanTownHall;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.IconFrameData;
import org.jenroth.engine.data.MonsterData;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.data.OverlayData;
import org.jenroth.engine.data.PortraitFrameData;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.TextureFrameData;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.graphics.SpriteFrameTable;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.tables.DecorationTable;
import org.jenroth.engine.tables.IconFrameTable;
import org.jenroth.engine.tables.MonsterTable;
import org.jenroth.engine.tables.ObjectTable;
import org.jenroth.engine.tables.OverlayTable;
import org.jenroth.engine.tables.PortraitFrameTable;
import org.jenroth.engine.tables.TextureFrameTable;
import org.jenroth.engine.tables.TileTable;
import org.jenroth.library.binary.BinaryReadable;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.logger.Logger;
import org.jenroth.media.audio.SoundInfo;
import org.jenroth.media.audio.SoundList;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

/**
 * Loading of the binary data tables from the game's lod files.
 */
public final class TableSerialization {
    private TableSerialization() {}

    //----- (00494C0F) --------------------------------------------------------
    public static void deserialize(Blob src, PortraitFrameTable dst) {
        dst.pFrames = read(src, PortraitFrameData_MM7::read, PortraitFrameData::new, EntitySnapshots::reconstruct);

        assert !dst.pFrames.isEmpty();
    }

    //----- (0045864C) --------------------------------------------------------
    public static void deserialize(Blob src, DecorationTable dst) {
        dst.decorations = read(src, DecorationData_MM7::read, DecorationData::new, EntitySnapshots::reconstruct);

        assert !dst.decorations.isEmpty();
    }

    //----- (00495056) --------------------------------------------------------
    public static void deserialize(Blob src, IconFrameTable dst) {
        List<IconFrameData> frames =
                read(src, IconFrameData_MM7::read, IconFrameData::new, EntitySnapshots::reconstruct);
        dst.setFrames(frames);

        assert !frames.isEmpty();
    }

    //----- (004598AF) --------------------------------------------------------
    public static void deserialize(Blob src, MonsterTable dst) {
        List<MonsterData> monsters =
                read(src, MonsterData_MM7::read, MonsterData::new, EntitySnapshots::reconstruct);

        if (monsters.size() != 277)
            throw new OeException("Invalid monster list size, expected {}, got {}", 277, monsters.size());
        monsters.removeLast(); // Last one is unused.

        assert monsters.size() == dst.monsters.size();
        int i = 0;
        for (MonsterId index : dst.monsters.indices())
            dst.monsters.set(index, monsters.get(i++));
    }

    public static void deserialize(Blob src, ObjectTable dst) {
        dst.pObjects = read(src, ObjectData_MM7::read, ObjectData::new, EntitySnapshots::reconstruct);

        assert !dst.pObjects.isEmpty();
    }

    //----- (00458E08) --------------------------------------------------------
    public static void deserialize(Blob src, OverlayTable dst) {
        dst.overlays = read(src, OverlayData_MM7::read, OverlayData::new, EntitySnapshots::reconstruct);

        assert !dst.overlays.isEmpty();
    }

    //----- (0044D9D7) --------------------------------------------------------
    public static void deserialize(Blob src, SpriteFrameTable dst) {
        CompositeSnapshots.reconstruct(SpriteFrameTable_MM7.read(BinaryReader.of(src)), dst);
    }

    public static void deserialize(Blob src, TextureFrameTable dst) {
        List<TextureFrameData> frames =
                read(src, TextureFrameData_MM7::read, TextureFrameData::new, EntitySnapshots::reconstruct);
        dst.setFrames(frames);

        assert !frames.isEmpty();
    }

    public static void deserialize(Blob src, SoundList dst) {
        List<SoundInfo> sounds = read(src, SoundInfo_MM7::read, SoundInfo::new, EntitySnapshots::reconstruct);

        assert !sounds.isEmpty();

        // TODO(captainurist): do this as a data patch.
        for (SoundInfo sound : sounds) {
            if (sound.name.equals("Human Town Hall")) {
                // MM7 files it as 34302, but playHouseSound derives 31401 from its room sound id.
                sound.soundId = SOUND_HumanTownHall;
            } else if (sound.soundId.equals(SoundId.of(12071))) {
                // Acid Burst's impact, playSpellSound looks it up as the cast sound 12060 + 1.
                sound.soundId = SOUND_AcidBurstImpact;
            } else if (sound.name.equals("Dwarf Weapon Shop 01")) {
                // MM7 files the dwarf smith in room 82 over the Elf Magic Shop lines, room 85 is free.
                sound.soundId = SOUND_DwarfWeaponShop01;
            } else if (sound.name.equals("Dwarf Weapon Shop 02")) {
                sound.soundId = SOUND_DwarfWeaponShop02;
            } else if (sound.name.equals("Dwarf Weapon Shop 03")) {
                sound.soundId = SOUND_DwarfWeaponShop03;
            } else if (sound.name.equals("Dwarf Weapon Shop 04")) {
                sound.soundId = SOUND_DwarfWeaponShop04;
            }
        }

        for (SoundInfo sound : sounds) {
            SoundInfo previous = dst._mapSounds.put(sound.soundId, sound);
            if (previous != null)
                Logger.MM_WARNING("Sound id {} is used by both '{}' and '{}'",
                        sound.soundId.value(), previous.name, sound.name);
        }
    }

    //----- (00488000) --------------------------------------------------------
    public static void deserialize(Blob src, TileTable dst) {
        List<TileData> tiles = read(src, TileData_MM7::read, TileData::new, EntitySnapshots::reconstruct);
        dst.setTiles(tiles);

        assert !tiles.isEmpty();
    }

    // The files hold a record count followed by the records.
    private static <S, D> ArrayList<D> read(Blob src, BinaryReadable<S> record, Supplier<D> constructor,
                                            BiConsumer<S, D> reconstruct) {
        ArrayList<S> records = BinaryReader.of(src).vector(record);
        ArrayList<D> result = new ArrayList<>(records.size());
        for (S source : records) {
            D destination = constructor.get();
            reconstruct.accept(source, destination);
            result.add(destination);
        }
        return result;
    }
}
