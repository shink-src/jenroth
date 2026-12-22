package org.jenroth.engine.snapshots;

import static org.jenroth.engine.tables.ChestTable.chestTable;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.utility.math.TrigTableLookup.TrigLUT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jenroth.engine.ArenaEnumFunctions;
import org.jenroth.engine.ArenaLevel;
import org.jenroth.engine.ArenaState;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.MapId;
import org.jenroth.engine.MapWeatherFlag;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.PARTY_FLAG_2;
import org.jenroth.engine.Party;
import org.jenroth.engine.PartyAlignment;
import org.jenroth.engine.PartyFlag;
import org.jenroth.engine.PersistentVariables;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SaveGameHeader;
import org.jenroth.engine.SpawnPoint;
import org.jenroth.engine.Timer;
import org.jenroth.engine.data.ChestData;
import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationDataFlag;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.data.FrameFlag;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.IconFrameData;
import org.jenroth.engine.data.MonsterData;
import org.jenroth.engine.data.ObjectData;
import org.jenroth.engine.data.ObjectDescFlag;
import org.jenroth.engine.data.OverlayData;
import org.jenroth.engine.data.PortraitFrameData;
import org.jenroth.engine.data.SoundFlag;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.data.SoundType;
import org.jenroth.engine.data.TextureFrameData;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileEnumFunctions;
import org.jenroth.engine.data.TileFlag;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVFaceExtra;
import org.jenroth.engine.graphics.BLVLight;
import org.jenroth.engine.graphics.BLVMapOutline;
import org.jenroth.engine.graphics.BLVSector;
import org.jenroth.engine.graphics.BSPNode;
import org.jenroth.engine.graphics.DoorAttribute;
import org.jenroth.engine.graphics.DoorState;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.MapWeather;
import org.jenroth.engine.graphics.Overlays.ActiveOverlay;
import org.jenroth.engine.graphics.Overlays.ActiveOverlayList;
import org.jenroth.engine.graphics.PolygonType;
import org.jenroth.engine.graphics.SectorFlag;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.SpriteFrameFlag;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAbility;
import org.jenroth.engine.objects.ActorAnimation;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.objects.ActorJob;
import org.jenroth.engine.objects.ActorSound;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CharacterConditions;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.CharacterInventory;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.ChestFlag;
import org.jenroth.engine.objects.ChestInventory;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.Inventory;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemSlot;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.LloydBeacon;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterAiType;
import org.jenroth.engine.objects.MonsterAttackPreference;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterInfo;
import org.jenroth.engine.objects.MonsterMovementType;
import org.jenroth.engine.objects.MonsterProjectile;
import org.jenroth.engine.objects.MonsterSpecialAbility;
import org.jenroth.engine.objects.MonsterSpecialAttack;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpriteAttribute;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.objects.TalkAnimation;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCSacrificeStatus;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.DialogueId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.BBoxi;
import org.jenroth.library.geometry.PlaneZCalcf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.geometry.Vec3s;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.media.audio.SoundInfo;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IndexedBitset;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.Segment;
import org.jenroth.utility.math.TrigTableLookup;
import org.jenroth.utility.string.Ascii;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;

/**
 * Conversions between runtime entities and their on-disk representation. {@code snapshot} converts towards the disk,
 * {@code reconstruct} converts back.
 * <p>
 * {@code snapshot} overwrites every field of the destination that the game reads, so it expects a freshly constructed
 * destination for the padding to stay zeroed.
 */
public final class EntitySnapshots {
    private EntitySnapshots() {}

    /** Maps in the order of their entries in {@code games.lod}. */
    private static final MapId[] MAP_ID_BY_GAMES_LOD_INDEX = {
            MapId.MAP_ERATHIAN_SEWERS, MapId.MAP_MAZE, MapId.MAP_CASTLE_GLOAMING, MapId.MAP_TEMPLE_OF_BAA,
            MapId.MAP_ARENA, MapId.MAP_TEMPLE_OF_THE_MOON, MapId.MAP_THUNDERFIST_MOUNTAIN, MapId.MAP_TULAREAN_CAVES,
            MapId.MAP_TITANS_STRONGHOLD, MapId.MAP_BREEDING_ZONE, MapId.MAP_WALLS_OF_MIST,
            MapId.MAP_CLANKERS_LABORATORY, MapId.MAP_ZOKARRS_TOMB, MapId.MAP_SCHOOL_OF_SORCERY,
            MapId.MAP_WATCHTOWER_6, MapId.MAP_WINE_CELLAR, MapId.MAP_TIDEWATER_CAVERNS,
            MapId.MAP_LORD_MARKHAMS_MANOR, MapId.MAP_GRAND_TEMPLE_OF_THE_MOON, MapId.MAP_MERCENARY_GUILD,
            MapId.MAP_WHITE_CLIFF_CAVE, MapId.MAP_HALL_UNDER_THE_HILL, MapId.MAP_LINCOLN, MapId.MAP_STONE_CITY,
            MapId.MAP_CELESTE, MapId.MAP_PIT, MapId.MAP_COLONY_ZOD, MapId.MAP_DRAGONS_LAIR,
            MapId.MAP_CASTLE_HARMONDALE, MapId.MAP_CASTLE_LAMBENT, MapId.MAP_FORT_RIVERSTRIDE,
            MapId.MAP_CASTLE_NAVAN, MapId.MAP_CASTLE_GRYPHONHEART, MapId.MAP_RED_DWARF_MINES,
            MapId.MAP_NIGHON_TUNNELS, MapId.MAP_TUNNELS_TO_EEOFOL, MapId.MAP_HAUNTED_MANSION, MapId.MAP_BARROW_VII,
            MapId.MAP_BARROW_IV, MapId.MAP_BARROW_II, MapId.MAP_BARROW_XIV, MapId.MAP_BARROW_III,
            MapId.MAP_BARROW_X, MapId.MAP_BARROW_XII, MapId.MAP_BARROW_V, MapId.MAP_BARROW_XI, MapId.MAP_BARROW_XV,
            MapId.MAP_BARROW_IX, MapId.MAP_BARROW_VI, MapId.MAP_BARROW_I, MapId.MAP_BARROW_VIII,
            MapId.MAP_BARROW_XIII, MapId.MAP_WROMTHRAXS_CAVE, MapId.MAP_WILLIAM_SETAGS_TOWER,
            MapId.MAP_HIDDEN_TOMB, MapId.MAP_DRAGON_CAVES, MapId.MAP_BANDIT_CAVES, MapId.MAP_SMALL_HOUSE,
            MapId.MAP_STRANGE_TEMPLE, MapId.MAP_EMERALD_ISLAND, MapId.MAP_HARMONDALE, MapId.MAP_ERATHIA,
            MapId.MAP_TULAREAN_FOREST, MapId.MAP_DEYJA, MapId.MAP_BRACADA_DESERT, MapId.MAP_EVENMORN_ISLAND,
            MapId.MAP_MOUNT_NIGHON, MapId.MAP_BARROW_DOWNS, MapId.MAP_LAND_OF_THE_GIANTS, MapId.MAP_TATALIA,
            MapId.MAP_AVLEE, MapId.MAP_SHOALS, MapId.MAP_TEMPLE_OF_THE_LIGHT, MapId.MAP_TEMPLE_OF_THE_DARK,
            MapId.MAP_GRAND_TEMPLE_OF_THE_SUN, MapId.MAP_HALL_OF_THE_PIT};

    /** {@code CharacterClass} for each class index in the save data. */
    private static final CharacterClass[] CLASS_BY_SAVE_INDEX = {
            CharacterClass.CLASS_KNIGHT, CharacterClass.CLASS_CAVALIER, CharacterClass.CLASS_CHAMPION,
            CharacterClass.CLASS_BLACK_KNIGHT, CharacterClass.CLASS_THIEF, CharacterClass.CLASS_ROGUE,
            CharacterClass.CLASS_SPY, CharacterClass.CLASS_ASSASSIN, CharacterClass.CLASS_MONK,
            CharacterClass.CLASS_INITIATE, CharacterClass.CLASS_MASTER, CharacterClass.CLASS_NINJA,
            CharacterClass.CLASS_PALADIN, CharacterClass.CLASS_CRUSADER, CharacterClass.CLASS_HERO,
            CharacterClass.CLASS_VILLIAN, CharacterClass.CLASS_ARCHER, CharacterClass.CLASS_WARRIOR_MAGE,
            CharacterClass.CLASS_MASTER_ARCHER, CharacterClass.CLASS_SNIPER, CharacterClass.CLASS_RANGER,
            CharacterClass.CLASS_HUNTER, CharacterClass.CLASS_RANGER_LORD, CharacterClass.CLASS_BOUNTY_HUNTER,
            CharacterClass.CLASS_CLERIC, CharacterClass.CLASS_PRIEST, CharacterClass.CLASS_PRIEST_OF_SUN,
            CharacterClass.CLASS_PRIEST_OF_MOON, CharacterClass.CLASS_DRUID, CharacterClass.CLASS_GREAT_DRUID,
            CharacterClass.CLASS_ARCH_DRUID, CharacterClass.CLASS_WARLOCK, CharacterClass.CLASS_SORCERER,
            CharacterClass.CLASS_WIZARD, CharacterClass.CLASS_ARCHAMGE, CharacterClass.CLASS_LICH};

    private static final Segment<Skill> VISIBLE_SKILLS =
            Segment.of(Skill.SKILL_FIRST_VISIBLE, Skill.SKILL_LAST_VISIBLE);

    private static final Segment<Condition> CONDITIONS =
            Segment.of(Condition.CONDITION_FIRST, Condition.CONDITION_LAST);

    /**
     * @return                          Index of {@code mapId} in {@code games.lod}, or -1 if it's not there.
     */
    private static int gamesLodIndex(MapId mapId) {
        for (int i = 0; i < MAP_ID_BY_GAMES_LOD_INDEX.length; i++)
            if (MAP_ID_BY_GAMES_LOD_INDEX[i] == mapId)
                return i;
        return -1;
    }

    private static MapId mapIdByGamesLodIndex(int index) {
        return index >= 0 && index < MAP_ID_BY_GAMES_LOD_INDEX.length ? MAP_ID_BY_GAMES_LOD_INDEX[index]
                : MapId.MAP_INVALID;
    }

    //
    // Vectors, boxes and planes.
    //

    public static Vec3s snapshotVec3s(Vec3i src) {
        return new Vec3s((short) src.x(), (short) src.y(), (short) src.z());
    }

    public static Vec3s snapshotVec3s(Vec3f src) {
        // TODO(captainurist): do we need to check for overflows here?
        return new Vec3s((short) src.x(), (short) src.y(), (short) src.z());
    }

    public static Vec3i reconstructVec3i(Vec3s src) {
        return new Vec3i(src.x(), src.y(), src.z());
    }

    public static Vec3f reconstructVec3f(Vec3s src) {
        return new Vec3f(src.x(), src.y(), src.z());
    }

    public static void snapshot(BBoxi src, BBoxs_MM7 dst) {
        // TODO(captainurist): do we need to check for overflows here?
        dst.x1 = (short) src.x1();
        dst.x2 = (short) src.x2();
        dst.y1 = (short) src.y1();
        dst.y2 = (short) src.y2();
        dst.z1 = (short) src.z1();
        dst.z2 = (short) src.z2();
    }

    public static void snapshot(BBoxf src, BBoxs_MM7 dst) {
        // TODO(captainurist): do we need to check for overflows here?
        dst.x1 = (short) src.x1();
        dst.x2 = (short) src.x2();
        dst.y1 = (short) src.y1();
        dst.y2 = (short) src.y2();
        dst.z1 = (short) src.z1();
        dst.z2 = (short) src.z2();
    }

    public static BBoxi reconstructBBoxi(BBoxs_MM7 src) {
        return new BBoxi(src.x1, src.x2, src.y1, src.y2, src.z1, src.z2);
    }

    public static BBoxf reconstructBBoxf(BBoxs_MM7 src) {
        return new BBoxf(src.x1, src.x2, src.y1, src.y2, src.z1, src.z2);
    }

    public static Planef reconstructPlane(Planef_MM7 src) {
        return new Planef(src.normal, src.dist);
    }

    public static Planef reconstructPlane(Planei_MM7 src) {
        return new Planef(new Vec3f(src.normal.x() / 65536.0f, src.normal.y() / 65536.0f, src.normal.z() / 65536.0f),
                src.dist / 65536.0f);
    }

    //
    // Frame tables, tiles and other game data.
    //

    public static void reconstruct(SpriteFrame_MM7 src, SpriteFrame dst) {
        dst.spriteName = Ascii.toLower(CommonSnapshots.reconstruct(src.spriteName));
        dst.textureName = Ascii.toLower(CommonSnapshots.reconstruct(src.textureName));

        Arrays.fill(dst.sprites, null);

        dst.scale = src.scale / 65536.0f;
        dst.flags = Flags.<SpriteFrameFlag>fromValue(src.flags);

        dst.glowRadius = src.glowRadius;
        dst.paletteId = src.paletteId;
        dst.frameLength = Duration.fromTicks(src.frameLength * 8);
        dst.animationLength = Duration.fromTicks(src.animationLength * 8);
    }

    public static void reconstruct(BLVFace_MM7 src, BLVFace dst) {
        dst.facePlane = reconstructPlane(src.facePlane);
        dst.zCalc = PlaneZCalcf.of(dst.facePlane);
        dst.attributes = Flags.<FaceAttribute>fromValue(src.attributes);
        dst.texture = null;
        dst.animationId = 0;
        dst.sectorId = src.sectorId;
        dst.backSectorId = src.backSectorId;
        dst.boundingBox = reconstructBBoxf(src.bounding);
        dst.polygonType = PolygonType.of(src.polygonType);
        dst.vertexIds = new int[src.numVertices];
        dst.textureUs = new short[src.numVertices];
        dst.textureVs = new short[src.numVertices];
    }

    /**
     * Reconstructs an outdoor face.
     *
     * @param src                       Face data.
     * @param dst                       Face to fill.
     * @param faceIndex                 Index of the face in its outdoor model.
     */
    public static void reconstruct(ODMFace_MM7 src, BLVFace dst, int faceIndex) {
        dst.facePlane = reconstructPlane(src.facePlane);
        dst.zCalc = PlaneZCalcf.of(dst.facePlane);
        dst.attributes = Flags.<FaceAttribute>fromValue(src.attributes);
        dst.vertexIds = new int[src.numVertices];
        for (int i = 0; i < src.numVertices; i++)
            dst.vertexIds[i] = src.vertexIds[i];
        dst.textureUs = Arrays.copyOf(src.textureUs, src.numVertices);
        dst.textureVs = Arrays.copyOf(src.textureVs, src.numVertices);
        dst.texture = null;
        dst.animationId = 0;
        dst.textureDeltaU = src.textureDeltaU;
        dst.textureDeltaV = src.textureDeltaV;
        dst.boundingBox = reconstructBBoxf(src.boundingBox);
        dst.cogNumber = src.cogNumber;
        dst.eventId = src.eventId;
        dst.polygonType = PolygonType.of(src.polygonType);
        dst.faceId = faceIndex;
    }

    public static void reconstruct(TileData_MM7 src, TileData dst) {
        dst.textureName = Ascii.toLower(CommonSnapshots.reconstruct(src.textureName));

        if (Ascii.noCaseStartsWith(dst.textureName, "wtrdr"))
            dst.textureName = "h" + dst.textureName; // animated water only works with hwtrdr* tiles.

        // We just ignore src.tileId & src.bitmapId.

        dst.tileset = EnumSnapshots.reconstruct(src.tileset);
        dst.variant = EnumSnapshots.reconstruct(src.variant, TileEnumFunctions.isRoad(dst.tileset), dst.textureName);
        dst.flags = Flags.<TileFlag>fromValue(src.flags);
    }

    public static void reconstruct(TextureFrameData_MM7 src, TextureFrameData dst) {
        dst.textureName = CommonSnapshots.reconstruct(src.textureName);

        dst.animationLength = Duration.fromTicks(src.animationLength * 8);
        dst.frameLength = Duration.fromTicks(src.frameLength * 8);

        // MM7 uses different enum values for texture frames and portrait frames. We have unified them, so need to
        // properly convert the values here.
        Flags<FrameFlag> flags = Flags.none();
        if ((src.flags & 1) != 0)
            flags = flags.with(FrameFlag.FRAME_HAS_MORE);
        if ((src.flags & 2) != 0)
            flags = flags.with(FrameFlag.FRAME_FIRST);
        dst.flags = flags;
    }

    public static void snapshot(IconFrameData src, IconFrameData_MM7 dst) {
        CommonSnapshots.snapshot(src.animationName, dst.animationName);
        dst.animationLength = (short) (src.animationLength.ticks() / 8);
        CommonSnapshots.snapshot(src.textureName, dst.textureName);
        dst.frameLength = (short) (src.frameLength.ticks() / 8);
        dst.flags = (short) src.flags.value();
    }

    public static void reconstruct(IconFrameData_MM7 src, IconFrameData dst) {
        dst.animationName = CommonSnapshots.reconstruct(src.animationName);
        dst.animationLength = Duration.fromTicks(8 * src.animationLength);
        dst.textureName = CommonSnapshots.reconstruct(src.textureName);
        dst.frameLength = Duration.fromTicks(8 * src.frameLength);
        dst.flags = Flags.<FrameFlag>fromValue(src.flags);
    }

    public static void reconstruct(MonsterData_MM6 src, MonsterData dst) {
        dst.monsterHeight = src.monsterHeight;
        dst.monsterRadius = src.monsterRadius;
        dst.movementSpeed = src.movementSpeed;
        dst.toHitRadius = src.toHitRadius;
        dst.tintColor = colorTable.White;
        reconstructSoundIds(src.soundSampleIds, dst.soundSampleIds);
        dst.internalMonsterName = CommonSnapshots.reconstruct(src.internalMonsterName);
        reconstructStrings(src.spriteNames, dst.spriteNames);
    }

    public static void snapshot(MonsterData src, MonsterData_MM7 dst) {
        dst.monsterHeight = src.monsterHeight;
        dst.monsterRadius = src.monsterRadius;
        dst.movementSpeed = src.movementSpeed;
        dst.toHitRadius = src.toHitRadius;
        dst.tintColor = src.tintColor.c32();
        snapshotSoundIds(src.soundSampleIds, dst.soundSampleIds);
        CommonSnapshots.snapshot(src.internalMonsterName, dst.internalMonsterName);
        snapshotStrings(src.spriteNames, dst.spriteNames);
        for (byte[] name : dst.spriteNamesUnused)
            Arrays.fill(name, (byte) 0);
    }

    public static void reconstruct(MonsterData_MM7 src, MonsterData dst) {
        dst.monsterHeight = src.monsterHeight;
        dst.monsterRadius = src.monsterRadius;
        dst.movementSpeed = src.movementSpeed;
        dst.toHitRadius = src.toHitRadius;
        dst.tintColor = Color.fromC32(src.tintColor);
        reconstructSoundIds(src.soundSampleIds, dst.soundSampleIds);
        dst.internalMonsterName = CommonSnapshots.reconstruct(src.internalMonsterName);
        reconstructStrings(src.spriteNames, dst.spriteNames);
    }

    public static void reconstruct(DecorationData_MM6 src, DecorationData dst) {
        dst.internalName = CommonSnapshots.reconstruct(src.internalName);
        dst.hint = CommonSnapshots.reconstruct(src.hint);
        dst.uType = src.uType;
        dst.uDecorationHeight = src.uDecorationHeight;
        dst.uRadius = src.uRadius;
        dst.uLightRadius = src.uLightRadius;
        dst.uSpriteID = src.uSpriteID;
        dst.uFlags = Flags.<DecorationDataFlag>fromValue(src.uFlags);
        dst.uSoundID = SoundId.of(src.uSoundID);

        dst.uColoredLight = new Color(255, 255, 255, 255);
    }

    public static void reconstruct(DecorationData_MM7 src, DecorationData dst) {
        reconstruct((DecorationData_MM6) src, dst);

        dst.uColoredLight = new Color(src.uColoredLightRed, src.uColoredLightGreen, src.uColoredLightBlue, 255);
    }

    public static void reconstruct(OverlayData_MM7 src, OverlayData dst) {
        dst.uOverlayID = src.uOverlayID;
        dst.uOverlayType = src.uOverlayType;
        dst.uSpriteFramesetID = src.uSpriteFramesetID;
    }

    public static void reconstruct(PortraitFrameData_MM7 src, PortraitFrameData dst) {
        dst.portrait = PortraitId.of(src.portrait);
        dst.textureIndex = src.textureIndex;
        dst.frameLength = Duration.fromTicks(src.frameLength * 8);
        dst.animationLength = Duration.fromTicks(src.animationLength * 8);
        dst.flags = Flags.<FrameFlag>fromValue(src.flags);
    }

    public static void reconstruct(ObjectData_MM6 src, ObjectData dst) {
        dst.uObjectID = SpriteId.of(src.uObjectID);
        dst.uRadius = src.uRadius;
        dst.uHeight = src.uHeight;
        dst.uFlags = Flags.<ObjectDescFlag>fromValue(src.uFlags);
        dst.uSpriteID = src.uSpriteID;
        dst.uLifetime = Duration.fromTicks(src.uLifetime);
        // Note: src.uParticleTrailColor16 is ignored.
        dst.uParticleTrailColor =
                new Color(src.uParticleTrailColorR, src.uParticleTrailColorG, src.uParticleTrailColorB);
        dst.uSpeed = src.uSpeed;
    }

    public static void reconstruct(ObjectData_MM7 src, ObjectData dst) {
        dst.uObjectID = SpriteId.of(src.uObjectID);
        dst.uRadius = src.uRadius;
        dst.uHeight = src.uHeight;
        dst.uFlags = Flags.<ObjectDescFlag>fromValue(src.uFlags);
        dst.uSpriteID = src.uSpriteID;
        dst.uLifetime = Duration.fromTicks(src.uLifetime);
        // Note: src.uParticleTrailColor32 is ignored.
        dst.uParticleTrailColor =
                new Color(src.uParticleTrailColorR, src.uParticleTrailColorG, src.uParticleTrailColorB);
        dst.uSpeed = src.uSpeed;
    }

    public static void reconstruct(SoundInfo_MM6 src, SoundInfo dst) {
        dst.name = CommonSnapshots.reconstruct(src.name);
        dst.soundId = SoundId.of(src.soundId);
        dst.type = SoundType.of(src.type);
        dst.flags = Flags.<SoundFlag>fromValue(src.flags);
    }

    public static void reconstruct(SoundInfo_MM7 src, SoundInfo dst) {
        reconstruct((SoundInfo_MM6) src, dst);
    }

    //
    // Timer, NPCs, buffs and items.
    //

    public static void snapshot(Timer src, Timer_MM7 dst) {
        dst.ready = 1;
        dst.paused = src.isPaused() ? 1 : 0;
        dst.turnBased = src.isTurnBased() ? 1 : 0;
        dst.lastFrameTime = src.lastFrameTime().ticks();
        dst.pauseTime = 0;
        dst.turnBasedTime = 0;
        dst.timeElapsed = src.dt().ticks();
        dst.dtFixpoint = (int) (src.dt().realtimeSecondsFloat() * 65536.0f);
        dst.totalGameTimeElapsed = src.time().ticks();
    }

    public static void reconstruct(Timer_MM7 src, Timer dst) {
        dst.restore(src.paused != 0, src.turnBased != 0, Duration.fromTicks(src.lastFrameTime),
                Duration.fromTicks(src.timeElapsed), Duration.fromTicks(src.totalGameTimeElapsed));
    }

    public static void snapshot(NPCData src, NPCData_MM7 dst) {
        dst.name.value = src.name.isEmpty() ? 0 : 1; // TODO(captainurist): Can drop? Need to check that vanilla
                                                     // doesn't choke here.
        dst.portraitId = src.portraitId;
        dst.flags = src.flags.value();
        dst.fame = src.fame;
        dst.rep = src.rep;
        dst.house = src.house.value();
        dst.profession = src.profession.value();
        dst.greetingIndex = src.greetingIndex;
        dst.canJoin = src.canJoin ? 1 : 0;
        dst.field_24 = src.field_24;
        dst.evt_A = src.dialogue_1_evt_id;
        dst.evt_B = src.dialogue_2_evt_id;
        dst.evt_C = src.dialogue_3_evt_id;
        dst.evt_D = src.dialogue_4_evt_id;
        dst.evt_E = src.dialogue_5_evt_id;
        dst.evt_F = src.dialogue_6_evt_id;
        dst.sex = src.sex.value();
        dst.hasUsedAbility = src.hasUsedAbility;
        dst.newsTopic = src.newsTopic;
    }

    public static void reconstruct(NPCData_MM7 src, NPCData dst) {
        dst.name = src.name.value != 0 ? "Dummy" : ""; // TODO(captainurist): can drop?
        dst.portraitId = src.portraitId;
        dst.flags = Flags.<NpcFlag>fromValue(src.flags);
        dst.fame = src.fame;
        dst.rep = src.rep;
        dst.house = HouseId.of(src.house);
        dst.profession = NpcProfession.of(src.profession);
        dst.greetingIndex = src.greetingIndex;
        dst.canJoin = src.canJoin != 0;
        dst.field_24 = src.field_24;
        dst.dialogue_1_evt_id = src.evt_A;
        dst.dialogue_2_evt_id = src.evt_B;
        dst.dialogue_3_evt_id = src.evt_C;
        dst.dialogue_4_evt_id = src.evt_D;
        dst.dialogue_5_evt_id = src.evt_E;
        dst.dialogue_6_evt_id = src.evt_F;
        dst.sex = Sex.of(src.sex);
        dst.hasUsedAbility = src.hasUsedAbility;
        dst.newsTopic = src.newsTopic;
    }

    public static void snapshot(ActiveOverlay src, ActiveOverlay_MM7 dst) {
        dst.indexToOverlayTable = src.indexToOverlayTable;
        dst.spriteFrameTime = src.spriteFrameTime;
        dst.animLength = src.animLength;
        dst.screenSpaceX = src.screenSpaceX;
        dst.screenSpaceY = src.screenSpaceY;
        dst.pid = src.pid.packed();
        dst.projSize = src.projSize;
        dst.fpDamageMod = src.fpDamageMod;
    }

    public static void reconstruct(ActiveOverlay_MM7 src, ActiveOverlay dst) {
        dst.indexToOverlayTable = src.indexToOverlayTable;
        dst.spriteFrameTime = src.spriteFrameTime;
        dst.animLength = src.animLength;
        dst.screenSpaceX = src.screenSpaceX;
        dst.screenSpaceY = src.screenSpaceY;
        dst.pid = Pid.fromPacked(src.pid);
        dst.projSize = src.projSize;
        dst.fpDamageMod = src.fpDamageMod;
    }

    public static void snapshot(ActiveOverlayList src, ActiveOverlayList_MM7 dst) {
        dst.redraw = 1;
        for (int i = 0; i < src.pOverlays.length; i++)
            snapshot(src.pOverlays[i], dst.overlays[i]);
    }

    public static void reconstruct(ActiveOverlayList_MM7 src, ActiveOverlayList dst) {
        for (int i = 0; i < dst.pOverlays.length; i++)
            reconstruct(src.overlays[i], dst.pOverlays[i]);
    }

    public static void snapshot(SpellBuff src, SpellBuff_MM7 dst) {
        dst.expireTime = src.expireTime.ticks();
        dst.power = src.power;
        dst.skillMastery = src.skillMastery.value();
        dst.overlayId = src.overlayId;
        dst.caster = src.caster + 1;
        dst.isGM = src.isGM ? 1 : 0;
    }

    public static void reconstruct(SpellBuff_MM7 src, SpellBuff dst) {
        if (src.expireTime < 0) { // Old Jenroth saves can hold -1 in buffs that ran out.
            dst.Reset();
            return;
        }

        dst.expireTime = Time.fromTicks(src.expireTime);
        dst.power = src.power;
        dst.skillMastery = Mastery.of(src.skillMastery);
        dst.overlayId = src.overlayId;
        dst.caster = src.caster - 1;
        dst.isGM = src.isGM != 0;
    }

    /**
     * @param src                       Item to convert.
     * @param dst                       Item data to fill.
     * @param slot                      Equipment slot that the item is in, {@code ITEM_SLOT_INVALID} if it's not
     *                                  equipped.
     */
    public static void snapshot(Item src, Item_MM7 dst, ItemSlot slot) {
        dst.itemId = src.itemId.value();
        if (ItemEnumFunctions.isPotion(src.itemId)) {
            dst.standardEnchantmentOrPotionPower = src.potionPower;
        } else if (src.standardEnchantment != null) {
            dst.standardEnchantmentOrPotionPower = src.standardEnchantment.value() + 1;
        } else {
            dst.standardEnchantmentOrPotionPower = 0;
        }
        dst.standardEnchantmentStrength = src.standardEnchantmentStrength;
        if (ItemEnumFunctions.isGold(src.itemId)) {
            dst.specialEnchantmentOrGoldAmount = src.goldAmount;
        } else {
            dst.specialEnchantmentOrGoldAmount = src.specialEnchantment.value();
        }
        dst.numCharges = src.numCharges;
        dst.flags = src.flags.value();
        dst.equippedSlot = slot.value();
        dst.maxCharges = src.maxCharges;
        dst.lichJarCharacterIndex = src.lichJarCharacterIndex + 1;
        dst.enchantmentExpirationTime = src.enchantmentExpirationTime.ticks();
    }

    /** Reconstructs an item. {@code equippedSlot} is ignored, the inventory conversions handle it. */
    public static void reconstruct(Item_MM7 src, Item dst) {
        dst.itemId = ItemId.of(src.itemId);
        if (ItemEnumFunctions.isPotion(dst.itemId)) {
            dst.potionPower = src.standardEnchantmentOrPotionPower;
            dst.standardEnchantment = null;
        } else if (src.standardEnchantmentOrPotionPower != 0) {
            dst.potionPower = 0;
            // TODO(captainurist): Do this properly for every single enum in this file.
            dst.standardEnchantment =
                    enchantableAttribute(src.standardEnchantmentOrPotionPower - 1);
        } else {
            dst.potionPower = 0;
            dst.standardEnchantment = null;
        }
        dst.standardEnchantmentStrength = src.standardEnchantmentStrength;
        if (ItemEnumFunctions.isGold(dst.itemId)) {
            dst.goldAmount = src.specialEnchantmentOrGoldAmount;
            dst.specialEnchantment = ItemEnchantment.ITEM_ENCHANTMENT_NULL;
        } else {
            dst.goldAmount = 0;
            dst.specialEnchantment = ItemEnchantment.of(src.specialEnchantmentOrGoldAmount);
        }
        dst.numCharges = src.numCharges;
        dst.flags = Flags.<ItemFlag>fromValue(src.flags);
        dst.maxCharges = src.maxCharges;
        dst.lichJarCharacterIndex = src.lichJarCharacterIndex - 1;
        dst.enchantmentExpirationTime = Time.fromTicks(src.enchantmentExpirationTime);
    }

    private static Attribute enchantableAttribute(int value) {
        for (Attribute attribute : CharacterEnumFunctions.allEnchantableAttributes())
            if (attribute.value() == value)
                return attribute;
        return null;
    }

    //
    // Party.
    //

    public static void snapshot(Party src, Party_MM7 dst) {
        dst.field_0 = 25; // Vanilla set this to 25, so we're doing the same just in case.
        dst.partyHeight = src.height;
        dst.defaultPartyHeight = src.height;
        dst.eyeLevel = src.eyeLevel;
        dst.defaultEyeLevel = src.eyeLevel;
        dst.radius = src.radius;
        dst.yawGranularity = src._yawGranularity;
        dst.walkSpeed = src.walkSpeed;
        dst.yawRotationSpeed = src._yawRotationSpeed;
        dst.jumpStrength = src.jump_strength;
        dst.timePlayed = src.playing_time.ticks();
        dst.lastRegenerationTime = src.last_regenerated.ticks();

        snapshotTimes(src.PartyTimes.bountyHuntNextGenTime.values(), dst.partyTimes.bountyHuntingNextGenerationTime);

        // Initially was one array but was splitted in two to simplify access with first element as zero
        // because it is corresponding to invalid house ID
        dst.partyTimes.shopsNextGenerationTime0 = 0;
        snapshotTimes(src.PartyTimes.shopNextRefreshTime.values(), dst.partyTimes.shopsNextGenerationTime);
        snapshotTimes(src.PartyTimes.guildNextRefreshTime.values(), dst.partyTimes.guildsNextGenerationTime);

        dst.partyTimes.shopBanTime0 = 0;
        snapshotTimes(src.PartyTimes.shopBanTimes.values(), dst.partyTimes.shopBanTimes);
        snapshotTimes(Arrays.asList(src.PartyTimes.CounterEventValues), dst.partyTimes.counterEventValues);
        snapshotTimes(Arrays.asList(src.PartyTimes.HistoryEventTimes), dst.partyTimes.historyEventTimes);
        snapshotTimes(Arrays.asList(src.PartyTimes._s_times), dst.partyTimes.someOtherTimes);

        dst.position = src.pos.toInt();
        dst.viewYaw = src._viewYaw;
        dst.viewPitch = src._viewPitch;
        dst.prevPosition = src.pos.toInt();
        dst.viewPrevYaw = src._viewYaw;
        dst.viewPrevPitch = src._viewPitch;
        dst.prevEyeLevel = src.eyeLevel;
        dst.fallSpeed = (int) src.velocity.z();
        dst.savedFlightZ = src.sPartySavedFlightZ;
        dst.waterLavaTimer = (int) src._6FC_water_lava_timer.ticks(); // Can overflow and that's OK.
        dst.fallStartZ = src.uFallStartZ;
        dst.flying = src.bFlying;
        dst.field_708 = 15; // Vanilla set this to 15, so we're doing the same just in case.
        dst.hirelingScrollPosition = src.hirelingScrollPosition;
        dst.field_70A = src.cNonHireFollowers;
        dst.currentYear = src.uCurrentYear;
        dst.currentMonth = src.uCurrentMonth;
        dst.currentMonthWeek = src.uCurrentMonthWeek;
        dst.currentDayOfMonth = src.uCurrentDayOfMonth;
        dst.currentHour = src.uCurrentHour;
        dst.currentMinute = src.uCurrentMinute;
        dst.currentTimeSecond = src.uCurrentTimeSecond;
        dst.numFoodRations = src.GetFood();
        dst.numGold = src.GetGold();
        dst.numGoldInBank = src.uNumGoldInBank;
        dst.numDeaths = src.uNumDeaths;
        dst.numPrisonTerms = src.uNumPrisonTerms;
        dst.numBountiesCollected = src.uNumBountiesCollected;

        int i = 0;
        for (HouseId house : src.monster_id_for_hunting.indices())
            dst.monsterIdForHunting[i++] = (short) src.monster_id_for_hunting.get(house).value();
        i = 0;
        for (HouseId house : src.monster_for_hunting_killed.indices())
            dst.monsterForHuntingKilled[i++] = (short) (src.monster_for_hunting_killed.get(house) ? 1 : 0);

        dst.daysPlayedWithoutRest = src.days_played_without_rest;

        snapshotBits(src._questBits, dst.questBits);
        snapshotBooleans(src.pArcomageWins, dst.arcomageWins);

        // We can't save in arena, but doing proper serialization here anyway.
        if (src.arenaState == ArenaState.ARENA_STATE_INITIAL) {
            dst.field_7B5_in_arena_quest = 0;
        } else if (src.arenaState == ArenaState.ARENA_STATE_WON) {
            dst.field_7B5_in_arena_quest = -1;
        } else {
            dst.field_7B5_in_arena_quest = (byte) ArenaEnumFunctions.dialogueForArenaLevel(src.arenaLevel).value();
        }

        i = 0;
        for (ArenaLevel level : src.uNumArenaWins.indices())
            dst.numArenaWins[i++] = src.uNumArenaWins.get(level);

        snapshotBooleans(src.isArtifactGenerated, dst.isArtifactGenerated);
        snapshotBits(src._autonoteBits, dst.autonoteBits);

        dst.numArcomageWins = src.uNumArcomageWins;
        dst.numArcomageLoses = src.uNumArcomageLoses;
        dst.turnBasedModeOn = src.bTurnBasedModeOn ? 1 : 0;
        dst.flags2 = src.uFlags2.value();

        int align = 0;
        if (src.alignment == PartyAlignment.PartyAlignment_Evil)
            align = 2;
        if (src.alignment == PartyAlignment.PartyAlignment_Neutral)
            align = 1;
        dst.alignment = align;

        CommonSnapshots.snapshot(src.pPartyBuffs, dst.partyBuffs, EntitySnapshots::snapshot);
        for (i = 0; i < src.pCharacters.length; i++)
            snapshot(src.pCharacters[i], dst.characters[i]);
        for (i = 0; i < src.pHirelings.length; i++)
            snapshot(src.pHirelings[i], dst.hirelings[i]);

        // Vanilla stored NPC sacrifice status in NPC evt values.
        for (i = 0; i < 2; i++) {
            if (src.pHirelingsSacrifice[i].inProgress) {
                dst.hirelings[i].evt_A = 1;
                dst.hirelings[i].evt_B = (int) src.pHirelingsSacrifice[i].elapsedTime.ticks();
                dst.hirelings[i].evt_C = (int) src.pHirelingsSacrifice[i].endTime.ticks();
            }
        }

        snapshot(src.pPickedItem, dst.pickedItem, ItemSlot.ITEM_SLOT_INVALID);

        dst.flags = src.uFlags.value();

        for (i = 0; i < dst.standartItemsInShop0.length; i++)
            dst.standartItemsInShop0[i] = new Item_MM7();
        snapshotHouseItems(src.standartItemsInShops, dst.standartItemsInShops);
        for (i = 0; i < dst.specialItemsInShop0.length; i++)
            dst.specialItemsInShop0[i] = new Item_MM7();
        snapshotHouseItems(src.specialItemsInShops, dst.specialItemsInShops);
        snapshotHouseItems(src.spellBooksInGuilds, dst.spellBooksInGuilds);

        CommonSnapshots.snapshot(src.pHireling1Name, dst.hireling1Name);
        CommonSnapshots.snapshot(src.pHireling2Name, dst.hireling2Name);

        dst.armageddonTimer = (int) src.armageddon_timer.ticks();
        dst.armageddonDamage = src.armageddonDamage;

        for (i = 0; i < src.pTurnBasedCharacterRecoveryTimes.length; i++)
            dst.turnBasedPlayerRecoveryTimes[i] = (int) src.pTurnBasedCharacterRecoveryTimes[i].ticks();
        i = 0;
        for (HouseId house : src.InTheShopFlags.indices())
            dst.inTheShopFlags[i++] = src.InTheShopFlags.get(house);

        dst.fine = src.uFine;
    }

    public static void reconstruct(Party_MM7 src, Party dst) {
        dst.zeroState();

        dst.height = src.partyHeight;
        dst.eyeLevel = src.eyeLevel;
        dst.radius = src.radius;
        dst._yawGranularity = src.yawGranularity;
        dst.walkSpeed = src.walkSpeed;
        dst._yawRotationSpeed = src.yawRotationSpeed;
        dst.jump_strength = src.jumpStrength;
        dst.playing_time = Time.fromTicks(src.timePlayed);
        dst.last_regenerated = Time.fromTicks(src.lastRegenerationTime);

        PartyTimeStruct_MM7 times = src.partyTimes;
        reconstructTimes(times.bountyHuntingNextGenerationTime, dst.PartyTimes.bountyHuntNextGenTime.values());
        reconstructTimes(times.shopsNextGenerationTime, dst.PartyTimes.shopNextRefreshTime.values());
        reconstructTimes(times.guildsNextGenerationTime, dst.PartyTimes.guildNextRefreshTime.values());
        reconstructTimes(times.shopBanTimes, dst.PartyTimes.shopBanTimes.values());
        reconstructTimes(times.counterEventValues, Arrays.asList(dst.PartyTimes.CounterEventValues));
        reconstructTimes(times.historyEventTimes, Arrays.asList(dst.PartyTimes.HistoryEventTimes));
        reconstructTimes(times.someOtherTimes, Arrays.asList(dst.PartyTimes._s_times));

        dst.pos = src.position.toFloat();
        dst._viewYaw = src.viewYaw;
        dst._viewPitch = src.viewPitch;
        dst.velocity = new Vec3f(0, 0, src.fallSpeed);
        dst.sPartySavedFlightZ = src.savedFlightZ;
        dst._6FC_water_lava_timer = Time.fromTicks(src.waterLavaTimer);
        dst.uFallStartZ = src.fallStartZ;
        dst.bFlying = src.flying;
        dst.hirelingScrollPosition = src.hirelingScrollPosition;
        dst.cNonHireFollowers = src.field_70A;
        dst.uCurrentYear = src.currentYear;
        dst.uCurrentMonth = src.currentMonth;
        dst.uCurrentMonthWeek = src.currentMonthWeek;
        dst.uCurrentDayOfMonth = src.currentDayOfMonth;
        dst.uCurrentHour = src.currentHour;
        dst.uCurrentMinute = src.currentMinute;
        dst.uCurrentTimeSecond = src.currentTimeSecond;
        dst.uNumFoodRations = (int) src.numFoodRations;
        dst.uNumGold = (int) src.numGold;
        dst.uNumGoldInBank = (int) src.numGoldInBank;
        dst.uNumDeaths = (int) src.numDeaths;
        dst.uNumPrisonTerms = src.numPrisonTerms;
        dst.uNumBountiesCollected = (int) src.numBountiesCollected;

        int i = 0;
        for (HouseId house : dst.monster_id_for_hunting.indices())
            dst.monster_id_for_hunting.set(house, MonsterId.of(src.monsterIdForHunting[i++]));
        i = 0;
        for (HouseId house : dst.monster_for_hunting_killed.indices())
            dst.monster_for_hunting_killed.set(house, src.monsterForHuntingKilled[i++] != 0);

        dst.days_played_without_rest = src.daysPlayedWithoutRest;

        reconstructBits(src.questBits, dst._questBits);
        reconstructBooleans(src.arcomageWins, dst.pArcomageWins);

        // We can't save in arena, but doing proper deserialization here anyway.
        if (src.field_7B5_in_arena_quest == 0) {
            dst.arenaState = ArenaState.ARENA_STATE_INITIAL;
            dst.arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
        } else if (src.field_7B5_in_arena_quest == -1) {
            dst.arenaState = ArenaState.ARENA_STATE_WON;
            dst.arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
        } else {
            dst.arenaState = ArenaState.ARENA_STATE_FIGHTING;
            dst.arenaLevel =
                    ArenaEnumFunctions.arenaLevelForDialogue(DialogueId.of(src.field_7B5_in_arena_quest));
        }

        i = 0;
        for (ArenaLevel level : dst.uNumArenaWins.indices())
            dst.uNumArenaWins.set(level, src.numArenaWins[i++]);

        reconstructBooleans(src.isArtifactGenerated, dst.isArtifactGenerated);
        reconstructBits(src.autonoteBits, dst._autonoteBits);

        dst.uNumArcomageWins = src.numArcomageWins;
        dst.uNumArcomageLoses = src.numArcomageLoses;
        dst.bTurnBasedModeOn = src.turnBasedModeOn != 0;
        dst.uFlags2 = Flags.<PARTY_FLAG_2>fromValue(src.flags2);

        switch (src.alignment) {
            case 0 -> dst.alignment = PartyAlignment.PartyAlignment_Good;
            case 1 -> dst.alignment = PartyAlignment.PartyAlignment_Neutral;
            case 2 -> dst.alignment = PartyAlignment.PartyAlignment_Evil;
            default -> {
                assert false;
            }
        }

        CommonSnapshots.reconstruct(src.partyBuffs, dst.pPartyBuffs, EntitySnapshots::reconstruct);
        for (i = 0; i < 4; i++)
            reconstruct(src.characters[i], dst.pCharacters[i], i);
        for (i = 0; i < dst.pHirelings.length; i++)
            reconstruct(src.hirelings[i], dst.pHirelings[i]);

        // Vanilla stored NPC sacrifice status in NPC evt values.
        for (i = 0; i < 2; i++) {
            if (src.hirelings[i].evt_A != 0) {
                dst.pHirelings[i].dialogue_1_evt_id = 0;
                dst.pHirelings[i].dialogue_2_evt_id = 0;
                dst.pHirelings[i].dialogue_3_evt_id = 0;
                NPCSacrificeStatus sacrifice = dst.pHirelingsSacrifice[i];
                sacrifice.inProgress = true;
                sacrifice.elapsedTime = Duration.fromTicks(src.hirelings[i].evt_B);
                sacrifice.endTime = Duration.fromTicks(src.hirelings[i].evt_C);
            }
        }

        reconstruct(src.pickedItem, dst.pPickedItem);

        dst.uFlags = Flags.<PartyFlag>fromValue(src.flags);

        reconstructHouseItems(src.standartItemsInShops, dst.standartItemsInShops);
        reconstructHouseItems(src.specialItemsInShops, dst.specialItemsInShops);
        reconstructHouseItems(src.spellBooksInGuilds, dst.spellBooksInGuilds);

        dst.pHireling1Name = CommonSnapshots.reconstruct(src.hireling1Name);
        dst.pHireling2Name = CommonSnapshots.reconstruct(src.hireling2Name);

        dst.armageddon_timer = Duration.fromTicks(src.armageddonTimer);
        dst.armageddonDamage = src.armageddonDamage;

        for (i = 0; i < dst.pTurnBasedCharacterRecoveryTimes.length; i++)
            dst.pTurnBasedCharacterRecoveryTimes[i] = Duration.fromTicks(src.turnBasedPlayerRecoveryTimes[i]);
        i = 0;
        for (HouseId house : dst.InTheShopFlags.indices())
            dst.InTheShopFlags.set(house, src.inTheShopFlags[i++]);

        dst.uFine = src.fine;
    }

    //
    // Characters.
    //

    public static void snapshot(CharacterConditions src, CharacterConditions_MM7 dst) {
        int i = 0;
        for (Condition condition : CONDITIONS)
            dst.times[i++] = src.get(condition).ticks();
    }

    public static void reconstruct(CharacterConditions_MM7 src, CharacterConditions dst) {
        int i = 0;
        for (Condition condition : CONDITIONS)
            dst.set(condition, Time.fromTicks(src.times[i++]));
    }

    public static void snapshot(OeCharacter src, Character_MM7 dst) {
        snapshot(src.conditions, dst.conditions);

        dst.experience = src.experience;

        CommonSnapshots.snapshot(src.name, dst.name);

        dst.sex = src.uSex.value();
        dst.classType = src.classType.value();
        dst.currentFace = src.uCurrentFace;
        dst.might = src._stats.get(Attribute.ATTRIBUTE_MIGHT);
        dst.mightBonus = src._statBonuses.get(Attribute.ATTRIBUTE_MIGHT);
        dst.intelligence = src._stats.get(Attribute.ATTRIBUTE_INTELLIGENCE);
        dst.intelligenceBonus = src._statBonuses.get(Attribute.ATTRIBUTE_INTELLIGENCE);
        dst.personality = src._stats.get(Attribute.ATTRIBUTE_PERSONALITY);
        dst.personalityBonus = src._statBonuses.get(Attribute.ATTRIBUTE_PERSONALITY);
        dst.endurance = src._stats.get(Attribute.ATTRIBUTE_ENDURANCE);
        dst.enduranceBonus = src._statBonuses.get(Attribute.ATTRIBUTE_ENDURANCE);
        dst.speed = src._stats.get(Attribute.ATTRIBUTE_SPEED);
        dst.speedBonus = src._statBonuses.get(Attribute.ATTRIBUTE_SPEED);
        dst.accuracy = src._stats.get(Attribute.ATTRIBUTE_ACCURACY);
        dst.accuracyBonus = src._statBonuses.get(Attribute.ATTRIBUTE_ACCURACY);
        dst.luck = src._stats.get(Attribute.ATTRIBUTE_LUCK);
        dst.luckBonus = src._statBonuses.get(Attribute.ATTRIBUTE_LUCK);
        dst.acModifier = src.sACModifier;
        dst.level = src.uLevel;
        dst.levelModifier = src.sLevelModifier;
        dst.ageModifier = src.sAgeModifier;

        int i = 0;
        for (Skill skill : VISIBLE_SKILLS)
            dst.activeSkills[i++] = src.pActiveSkills.get(skill).joined();
        snapshotBits(src._achievedAwardsBits, dst.achievedAwardsBits);
        snapshotBooleans(src.bHaveSpell, dst.haveSpell);

        dst.pureLuckUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_LUCK) ? 1 : 0;
        dst.pureSpeedUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_SPEED) ? 1 : 0;
        dst.pureIntellectUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_INTELLIGENCE) ? 1 : 0;
        dst.pureEnduranceUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_ENDURANCE) ? 1 : 0;
        dst.purePersonalityUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_PERSONALITY) ? 1 : 0;
        dst.pureAccuracyUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_ACCURACY) ? 1 : 0;
        dst.pureMightUsed = src._pureStatPotionUsed.get(Attribute.ATTRIBUTE_MIGHT) ? 1 : 0;

        snapshot(src.inventory, dst);

        dst.resFireBase = src.sResFireBase;
        dst.resAirBase = src.sResAirBase;
        dst.resWaterBase = src.sResWaterBase;
        dst.resEarthBase = src.sResEarthBase;
        dst.resPhysicalBase = src.sResPhysicalBase;
        dst.resMagicBase = src.sResMagicBase;
        dst.resSpiritBase = src.sResSpiritBase;
        dst.resMindBase = src.sResMindBase;
        dst.resBodyBase = src.sResBodyBase;
        dst.resLightBase = src.sResLightBase;
        dst.resDarkBase = src.sResDarkBase;
        dst.resFireBonus = src.sResFireBonus;
        dst.resAirBonus = src.sResAirBonus;
        dst.resWaterBonus = src.sResWaterBonus;
        dst.resEarthBonus = src.sResEarthBonus;
        dst.resPhysicalBonus = src.sResPhysicalBonus;
        dst.resMagicBonus = src.sResMagicBonus;
        dst.resSpiritBonus = src.sResSpiritBonus;
        dst.resMindBonus = src.sResMindBonus;
        dst.resBodyBonus = src.sResBodyBonus;
        dst.resLightBonus = src.sResLightBonus;
        dst.resDarkBonus = src.sResDarkBonus;

        CommonSnapshots.snapshot(src.pCharacterBuffs, dst.playerBuffs, EntitySnapshots::snapshot);

        dst.voiceId = src.uVoiceID;
        dst.prevVoiceId = src.uPrevVoiceID;
        dst.prevFace = src.uPrevFace;
        dst.timeToRecovery = (short) src.timeToRecovery.ticks();
        dst.skillPoints = src.uSkillPoints;
        dst.health = src.health;
        dst.mana = src.mana;
        dst.birthYear = src.uBirthYear;

        dst.lastOpenedSpellbookPage = (byte) src.lastOpenedSpellbookPage.value();
        dst.quickSpell = src.uQuickSpell.value();

        snapshotBits(src._characterEventBits, dst.playerEventBits);

        dst.someAttackBonus = src._some_attack_bonus;
        dst.meleeDmgBonus = src._melee_dmg_bonus;
        dst.rangedAttackBonus = src._ranged_atk_bonus;
        dst.rangedDmgBonus = src._ranged_dmg_bonus;
        dst.fullHealthBonus = src.uFullHealthBonus;
        dst.healthRelated = src._health_related;
        dst.fullManaBonus = src.uFullManaBonus;
        dst.manaRelated = src._mana_related;
        dst.portrait = src.portrait.value();
        dst.portraitTimePassed = (int) src.portraitTimePassed.ticks();
        dst.portraitTimeLength = (int) src.portraitTimeLength.ticks();
        dst.portraitImageIndex = src.portraitImageIndex;
        dst.talkAnimTime = 0;
        dst.talkFrameSet = 0;

        for (i = 0; i < 5; ++i) {
            LloydBeacon beacon = src.vBeacons[i];
            if (beacon == null)
                continue;
            LloydBeacon_MM7 installed = dst.installedBeacons[i];
            installed.beaconTime = beacon.uBeaconTime.ticks();
            installed.partyPosX = (int) beacon._partyPos.x();
            installed.partyPosY = (int) beacon._partyPos.y();
            installed.partyPosZ = (int) beacon._partyPos.z();
            installed.partyViewYaw = beacon._partyViewYaw;
            installed.partyViewPitch = beacon._partyViewPitch;
            installed.mapIndexInGamesLod = gamesLodIndex(beacon.mapId);
        }

        dst.numDivineInterventionCasts = src.uNumDivineInterventionCastsThisDay;
        dst.numArmageddonCasts = src.uNumArmageddonCasts;
        dst.numFireSpikeCasts = src.uNumFireSpikeCasts;
    }

    /**
     * @param src                       Character data.
     * @param dst                       Character to fill.
     * @param characterIndex            Index of the character in the party, only used in warnings.
     */
    public static void reconstruct(Character_MM7 src, OeCharacter dst, int characterIndex) {
        dst.Zero();
        reconstruct(src.conditions, dst.conditions);

        dst.experience = src.experience;

        dst.name = CommonSnapshots.reconstruct(src.name);

        switch (src.sex) {
            case 0 -> dst.uSex = Sex.SEX_MALE;
            case 1 -> dst.uSex = Sex.SEX_FEMALE;
            default -> {
                assert false;
            }
        }

        if (src.classType >= 0 && src.classType < CLASS_BY_SAVE_INDEX.length) {
            dst.classType = CLASS_BY_SAVE_INDEX[src.classType];
        } else {
            assert false;
        }

        dst.uCurrentFace = src.currentFace;
        dst._stats.set(Attribute.ATTRIBUTE_MIGHT, src.might);
        dst._statBonuses.set(Attribute.ATTRIBUTE_MIGHT, src.mightBonus);
        dst._stats.set(Attribute.ATTRIBUTE_INTELLIGENCE, src.intelligence);
        dst._statBonuses.set(Attribute.ATTRIBUTE_INTELLIGENCE, src.intelligenceBonus);
        dst._stats.set(Attribute.ATTRIBUTE_PERSONALITY, src.personality);
        dst._statBonuses.set(Attribute.ATTRIBUTE_PERSONALITY, src.personalityBonus);
        dst._stats.set(Attribute.ATTRIBUTE_ENDURANCE, src.endurance);
        dst._statBonuses.set(Attribute.ATTRIBUTE_ENDURANCE, src.enduranceBonus);
        dst._stats.set(Attribute.ATTRIBUTE_SPEED, src.speed);
        dst._statBonuses.set(Attribute.ATTRIBUTE_SPEED, src.speedBonus);
        dst._stats.set(Attribute.ATTRIBUTE_ACCURACY, src.accuracy);
        dst._statBonuses.set(Attribute.ATTRIBUTE_ACCURACY, src.accuracyBonus);
        dst._stats.set(Attribute.ATTRIBUTE_LUCK, src.luck);
        dst._statBonuses.set(Attribute.ATTRIBUTE_LUCK, src.luckBonus);
        dst.sACModifier = src.acModifier;
        dst.uLevel = src.level;
        dst.sLevelModifier = src.levelModifier;
        dst.sAgeModifier = src.ageModifier;

        int i = 0;
        for (Skill skill : VISIBLE_SKILLS)
            dst.pActiveSkills.set(skill, CombinedSkillValue.fromJoined(src.activeSkills[i++]));
        reconstructBits(src.achievedAwardsBits, dst._achievedAwardsBits);
        reconstructBooleans(src.haveSpell, dst.bHaveSpell);

        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_LUCK, src.pureLuckUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_SPEED, src.pureSpeedUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_INTELLIGENCE, src.pureIntellectUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_ENDURANCE, src.pureEnduranceUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_PERSONALITY, src.purePersonalityUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_ACCURACY, src.pureAccuracyUsed != 0);
        dst._pureStatPotionUsed.set(Attribute.ATTRIBUTE_MIGHT, src.pureMightUsed != 0);

        reconstruct(src, dst.inventory, characterIndex);

        dst.sResFireBase = src.resFireBase;
        dst.sResAirBase = src.resAirBase;
        dst.sResWaterBase = src.resWaterBase;
        dst.sResEarthBase = src.resEarthBase;
        dst.sResPhysicalBase = src.resPhysicalBase;
        dst.sResMagicBase = src.resMagicBase;
        dst.sResSpiritBase = src.resSpiritBase;
        dst.sResMindBase = src.resMindBase;
        dst.sResBodyBase = src.resBodyBase;
        dst.sResLightBase = src.resLightBase;
        dst.sResDarkBase = src.resDarkBase;
        dst.sResFireBonus = src.resFireBonus;
        dst.sResAirBonus = src.resAirBonus;
        dst.sResWaterBonus = src.resWaterBonus;
        dst.sResEarthBonus = src.resEarthBonus;
        dst.sResPhysicalBonus = src.resPhysicalBonus;
        dst.sResMagicBonus = src.resMagicBonus;
        dst.sResSpiritBonus = src.resSpiritBonus;
        dst.sResMindBonus = src.resMindBonus;
        dst.sResBodyBonus = src.resBodyBonus;
        dst.sResLightBonus = src.resLightBonus;
        dst.sResDarkBonus = src.resDarkBonus;

        CommonSnapshots.reconstruct(src.playerBuffs, dst.pCharacterBuffs, EntitySnapshots::reconstruct);

        dst.uVoiceID = src.voiceId;
        dst.uPrevVoiceID = src.prevVoiceId;
        dst.uPrevFace = src.prevFace;
        dst.timeToRecovery = Duration.fromTicks(src.timeToRecovery);
        dst.uSkillPoints = (int) src.skillPoints;
        dst.health = src.health;
        dst.mana = src.mana;
        dst.uBirthYear = (int) src.birthYear;

        dst.lastOpenedSpellbookPage = MagicSchool.of(src.lastOpenedSpellbookPage);
        dst.uQuickSpell = SpellId.of(src.quickSpell);

        reconstructBits(src.playerEventBits, dst._characterEventBits);

        dst._some_attack_bonus = src.someAttackBonus;
        dst._melee_dmg_bonus = src.meleeDmgBonus;
        dst._ranged_atk_bonus = src.rangedAttackBonus;
        dst._ranged_dmg_bonus = src.rangedDmgBonus;
        dst.uFullHealthBonus = src.fullHealthBonus;
        dst._health_related = src.healthRelated;
        dst.uFullManaBonus = src.fullManaBonus;
        dst._mana_related = src.manaRelated;
        dst.portrait = PortraitId.of(src.portrait);
        dst.portraitTimePassed = Duration.fromTicks(src.portraitTimePassed);
        dst.portraitTimeLength = Duration.fromTicks(src.portraitTimeLength);
        dst.portraitImageIndex = src.portraitImageIndex;
        dst.talkAnimation = new TalkAnimation();

        Arrays.fill(dst.vBeacons, null);

        for (i = 0; i < 5; ++i) {
            LloydBeacon_MM7 installed = src.installedBeacons[i];
            if (installed.beaconTime != 0) {
                LloydBeacon beacon = new LloydBeacon();
                beacon.uBeaconTime = Time.fromTicks(installed.beaconTime);
                beacon._partyPos = new Vec3f(installed.partyPosX, installed.partyPosY, installed.partyPosZ);
                beacon._partyViewYaw = installed.partyViewYaw;
                beacon._partyViewPitch = installed.partyViewPitch;
                beacon.mapId = mapIdByGamesLodIndex(installed.mapIndexInGamesLod);
                dst.vBeacons[i] = beacon;
            }
        }

        dst.uNumDivineInterventionCastsThisDay = src.numDivineInterventionCasts;
        dst.uNumArmageddonCasts = src.numArmageddonCasts;
        dst.uNumFireSpikeCasts = src.numFireSpikeCasts;
    }

    public static void snapshot(CharacterInventory src, Character_MM7 dst) {
        for (int i = 0; i < dst.inventoryItems.length; i++)
            snapshot(src.recordItem(i), dst.inventoryItems[i], src.recordSlot(i));
        for (int i = 0; i < dst.inventoryMatrix.length; i++)
            dst.inventoryMatrix[i] = src.gridValue(i);

        for (ItemSlot slot : ItemEnumFunctions.allItemSlots())
            dst.equipment[slot.value() - ItemSlot.ITEM_SLOT_FIRST_VALID.value()] = src.equipmentValue(slot);
        for (ItemSlot slot : ItemEnumFunctions.allItemSlots()) {
            InventoryEntry entry = src.entry(slot);
            if (entry.isValid())
                dst.inventoryItems[entry.index()].equippedSlot = slot.value();
        }
    }

    public static void reconstruct(Character_MM7 src, CharacterInventory dst, int characterIndex) {
        dst.clear();

        Item[] items = reconstructItems(src.inventoryItems);
        boolean[] processed = new boolean[items.length];
        boolean[] pending = new boolean[items.length];

        // Serialized character inventory can be quite broken, so we just check pretty much everything there is to
        // check, and just log errors.

        Sizei size = dst.gridSize();
        for (int x = 0; x < size.w(); x++) {
            for (int y = 0; y < size.h(); y++) {
                int index = src.inventoryMatrix[x + y * size.w()];
                if (index <= 0)
                    continue;
                index--;

                if (index >= items.length) {
                    MM_WARNING("Invalid item reference in backpack for character #{}, itemId={}, index={}, "
                            + "pos=({},{})", characterIndex, 0, index, x, y);
                    continue;
                }

                if (items[index].itemId == ItemId.ITEM_NULL) {
                    MM_WARNING("Null item in backpack for character #{}, itemId={}, index={}, pos=({},{})",
                            characterIndex, items[index].itemId.value(), index, x, y);
                    continue;
                }

                if (processed[index]) {
                    MM_WARNING("Duplicate item in backpack for character #{}, itemId={}, index={}, pos=({},{})",
                            characterIndex, items[index].itemId.value(), index, x, y);
                    continue;
                }

                Vec2i pos = new Vec2i(x, y);
                if (dst.canAdd(pos, items[index])) {
                    processed[index] = true;
                    dst.addAt(pos, items[index], index); // We need to preserve item indices.
                } else {
                    pending[index] = true;
                    MM_WARNING("Overlapping item in backpack for character #{}, itemId={}, index={}, pos=({},{})",
                            characterIndex, items[index].itemId.value(), index, x, y);
                }
            }
        }

        for (ItemSlot slot : ItemEnumFunctions.allItemSlots()) {
            int index = src.equipment[slot.value() - ItemSlot.ITEM_SLOT_FIRST_VALID.value()];
            if (index <= 0)
                continue;
            index--;

            if (index >= items.length) {
                MM_WARNING("Invalid item reference in equipment for character #{}, itemId={}, index={}, slot={}",
                        characterIndex, 0, index, slot.value());
                continue;
            }

            if (items[index].itemId == ItemId.ITEM_NULL) {
                MM_WARNING("Null item in equipment for character #{}, itemId={}, index={}, slot={}",
                        characterIndex, items[index].itemId.value(), index, slot.value());
                continue;
            }

            if (processed[index]) {
                MM_WARNING("Duplicate item in equipment for character #{}, itemId={}, index={}, slot={}",
                        characterIndex, items[index].itemId.value(), index, slot.value());
                continue;
            }

            if (dst.canEquip(slot)) {
                processed[index] = true;
                dst.equipAt(slot, items[index], index); // We need to preserve item indices.
            } else {
                pending[index] = true;
                MM_WARNING("Overlapping items in equipment for character #{}, itemId={}, index={}, slot={}",
                        characterIndex, items[index].itemId.value(), index, slot.value());
            }
        }

        for (int index = 0; index < items.length; index++) {
            if (processed[index] || items[index].itemId == ItemId.ITEM_NULL)
                continue;

            if (!pending[index]) {
                MM_WARNING("Invisible item was dropped from inventory for character #{}, itemId={}, index={}",
                        characterIndex, items[index].itemId.value(), index);
                continue;
            }

            var pos = dst.findSpace(items[index]);
            if (pos.isPresent()) {
                dst.addAt(pos.get(), items[index], index);
            } else {
                MM_WARNING("Overlapping item was dropped from inventory for character #{}, itemId={}, index={}",
                        characterIndex, items[index].itemId.value(), index);
            }
        }
    }

    //
    // Actors and sprite objects.
    //

    public static void snapshot(ActorJob src, ActorJob_MM7 dst) {
        dst.pos = snapshotVec3s(src.vPos);
        dst.attributes = src.uAttributes;
        dst.action = src.uAction;
        dst.hour = src.uHour;
        dst.day = src.uDay;
        dst.month = src.uMonth;
    }

    public static void reconstruct(ActorJob_MM7 src, ActorJob dst) {
        dst.vPos = reconstructVec3f(src.pos);
        dst.uAttributes = src.attributes;
        dst.uAction = src.action;
        dst.uHour = src.hour;
        dst.uDay = src.day;
        dst.uMonth = src.month;
    }

    public static void snapshot(Actor src, Actor_MM7 dst) {
        // Need to fill actor name, even though in OE we don't have this field. This is for vanilla savegame
        // compatibility.
        CommonSnapshots.snapshot(src.GetDisplayName(), dst.name);

        dst.npcId = src.npcId;
        dst.attributes = src.attributes.value();
        dst.hp = src.hp;

        MonsterInfo info = src.monsterInfo;
        MonsterInfo_MM7 out = dst.monsterInfo;
        out.level = info.level;
        out.treasureDropChance = info.treasureDropChance;
        out.goldDiceRolls = info.goldDiceRolls;
        out.goldDiceSides = info.goldDiceSides;
        out.treasureLevel = info.treasureLevel.value();
        out.treasureType = info.treasureType.value();
        out.flying = info.flying ? 1 : 0;
        out.movementType = info.movementType.value();
        out.aiType = info.aiType.value();
        out.hostilityType = info.hostilityType.value();
        out.specialAttackType = info.specialAttackType.value();
        out.specialAttackLevel = info.specialAttackLevel;
        out.attack1Type = info.attack1Type.value();
        out.attack1DamageDiceRolls = info.attack1DamageDiceRolls;
        out.attack1DamageDiceSides = info.attack1DamageDiceSides;
        out.attack1DamageBonus = info.attack1DamageBonus;
        out.attack1MissileType = info.attack1MissileType.value();
        out.attack2Chance = info.attack2Chance;
        out.attack2Type = info.attack2Type.value();
        out.attack2DamageDiceRolls = info.attack2DamageDiceRolls;
        out.attack2DamageDiceSides = info.attack2DamageDiceSides;
        out.attack2DamageBonus = info.attack2DamageBonus;
        out.attack2MissileType = info.attack2MissileType.value();
        out.spell1UseChance = info.spell1UseChance;
        out.spell1Id = info.spell1Id.value();
        out.spell2UseChance = info.spell2UseChance;
        out.spell2Id = info.spell2Id.value();
        out.resFire = info.resFire;
        out.resAir = info.resAir;
        out.resWater = info.resWater;
        out.resEarth = info.resEarth;
        out.resMind = info.resMind;
        out.resSpirit = info.resSpirit;
        out.resBody = info.resBody;
        out.resLight = info.resLight;
        out.resDark = info.resDark;
        out.resPhysical = info.resPhysical;
        out.specialAbilityType = info.specialAbilityType.value();
        out.specialAbilityDamageDiceRolls = info.specialAbilityDamageDiceRolls;
        out.specialAbilityDamageDiceSides = info.specialAbilityDamageDiceSides;
        out.specialAbilityDamageDiceBonus = info.specialAbilityDamageDiceBonus;
        out.numCharactersAttackedPerSpecialAbility = info.numCharactersAttackedPerSpecialAbility;
        out.id = info.id.value();
        out.bloodSplatOnDeath = info.bloodSplatOnDeath ? 1 : 0;
        out.spell1SkillMastery = info.spell1SkillMastery.joined();
        out.spell2SkillMastery = info.spell2SkillMastery.joined();
        out.field_3C_some_special_attack = info.field_3C_some_special_attack;
        out.field_3E = info.field_3E;
        out.hp = info.hp;
        out.ac = info.ac;
        out.exp = info.exp;
        out.baseSpeed = info.baseSpeed;
        out.recoveryTime = (int) info.recoveryTime.ticks();
        out.attackPreferences = info.attackPreferences.value();

        dst.monsterId = (short) src.monsterId.value();
        dst.radius = src.radius;
        dst.height = src.height;
        dst.moveSpeed = src.moveSpeed;
        dst.pos = snapshotVec3s(src.pos);
        dst.velocity = snapshotVec3s(src.velocity);
        dst.yawAngle = src.yawAngle;
        dst.pitchAngle = src.pitchAngle;
        dst.sectorId = (short) src.sectorId;
        dst.currentActionLength = (int) src.currentActionLength.ticks();
        dst.initialPosition = snapshotVec3s(src.initialPosition);
        dst.guardingPosition = snapshotVec3s(src.guardingPosition);
        dst.tetherDistance = src.tetherDistance;
        dst.aiState = (short) src.aiState.value();
        dst.currentActionAnimation = src.currentActionAnimation.value();
        dst.carriedItemId = src.carriedItemId.value();
        dst.currentActionTime = (int) src.currentActionTime.ticks();

        int i = 0;
        for (ActorAnimation animation : src.spriteIds.indices())
            dst.spriteIds[i++] = src.spriteIds.get(animation);
        snapshotSoundIds(src.soundSampleIds, dst.soundSampleIds);
        CommonSnapshots.snapshot(src.buffs, dst.buffs, EntitySnapshots::snapshot);
        for (i = 0; i < src.items.length; i++)
            snapshot(src.items[i], dst.items[i], ItemSlot.ITEM_SLOT_INVALID);

        dst.group = src.group;
        dst.hostilityGroup =
                src.hostilityGroup == MonsterType.MONSTER_TYPE_INVALID ? 9999 : src.hostilityGroup.value();

        for (i = 0; i < src.scheduledJobs.length; i++)
            snapshot(src.scheduledJobs[i], dst.scheduledJobs[i]);

        dst.summonerId = src.summonerId.packed();
        dst.lastCharacterIdToHit = src.lastCharacterIdToHit.packed();
        dst.uniqueNameIndex = src.uniqueNameIndex;
    }

    public static void reconstruct(Actor_MM7 src, Actor dst) {
        dst.npcId = src.npcId;
        dst.attributes = Flags.<ActorAttribute>fromValue(src.attributes);
        dst.hp = src.hp;

        MonsterInfo_MM7 info = src.monsterInfo;
        MonsterInfo out = dst.monsterInfo;
        out.name = "";
        out.internalName = "";
        out.level = info.level;
        out.treasureDropChance = info.treasureDropChance;
        out.goldDiceRolls = info.goldDiceRolls;
        out.goldDiceSides = info.goldDiceSides;
        out.treasureLevel = ItemTreasureLevel.of(info.treasureLevel);
        out.treasureType = RandomItemType.of(info.treasureType);
        out.flying = info.flying != 0;
        out.movementType = MonsterMovementType.of(info.movementType);
        out.aiType = MonsterAiType.of(info.aiType);
        out.hostilityType = MonsterHostility.of(info.hostilityType);
        out.specialAttackType = MonsterSpecialAttack.of(info.specialAttackType);
        out.specialAttackLevel = info.specialAttackLevel;
        out.attack1Type = DamageType.of(info.attack1Type);
        out.attack1DamageDiceRolls = info.attack1DamageDiceRolls;
        out.attack1DamageDiceSides = info.attack1DamageDiceSides;
        out.attack1DamageBonus = info.attack1DamageBonus;
        out.attack1MissileType = MonsterProjectile.of(info.attack1MissileType);
        out.attack2Chance = info.attack2Chance;
        out.attack2Type = DamageType.of(info.attack2Type);
        out.attack2DamageDiceRolls = info.attack2DamageDiceRolls;
        out.attack2DamageDiceSides = info.attack2DamageDiceSides;
        out.attack2DamageBonus = info.attack2DamageBonus;
        out.attack2MissileType = MonsterProjectile.of(info.attack2MissileType);
        out.spell1UseChance = info.spell1UseChance;
        out.spell1Id = SpellId.of(info.spell1Id);
        out.spell2UseChance = info.spell2UseChance;
        out.spell2Id = SpellId.of(info.spell2Id);
        out.resFire = info.resFire;
        out.resAir = info.resAir;
        out.resWater = info.resWater;
        out.resEarth = info.resEarth;
        out.resMind = info.resMind;
        out.resSpirit = info.resSpirit;
        out.resBody = info.resBody;
        out.resLight = info.resLight;
        out.resDark = info.resDark;
        out.resPhysical = info.resPhysical;
        out.specialAbilityType = MonsterSpecialAbility.of(info.specialAbilityType);
        out.specialAbilityDamageDiceRolls = info.specialAbilityDamageDiceRolls;
        out.specialAbilityDamageDiceSides = info.specialAbilityDamageDiceSides;
        out.specialAbilityDamageDiceBonus = info.specialAbilityDamageDiceBonus;
        out.numCharactersAttackedPerSpecialAbility = info.numCharactersAttackedPerSpecialAbility;
        out.id = MonsterId.of(info.id);
        out.bloodSplatOnDeath = info.bloodSplatOnDeath != 0;
        out.spell1SkillMastery = CombinedSkillValue.fromJoined(info.spell1SkillMastery);
        out.spell2SkillMastery = CombinedSkillValue.fromJoined(info.spell2SkillMastery);
        out.field_3C_some_special_attack = info.field_3C_some_special_attack;
        out.field_3E = info.field_3E;
        out.hp = info.hp;
        out.ac = info.ac;
        out.exp = info.exp;
        out.baseSpeed = info.baseSpeed;
        out.recoveryTime = Duration.fromTicks(info.recoveryTime);
        out.attackPreferences = Flags.<MonsterAttackPreference>fromValue(info.attackPreferences);

        dst.monsterId = MonsterId.of(src.monsterId);
        dst.radius = src.radius;
        dst.height = src.height;
        dst.moveSpeed = src.moveSpeed;
        dst.pos = reconstructVec3f(src.pos);
        dst.velocity = reconstructVec3f(src.velocity);
        dst.yawAngle = src.yawAngle;
        dst.pitchAngle = src.pitchAngle;
        dst.sectorId = src.sectorId;
        dst.currentActionLength = Duration.fromTicks(src.currentActionLength);
        dst.initialPosition = reconstructVec3f(src.initialPosition);
        dst.guardingPosition = reconstructVec3f(src.guardingPosition);
        dst.tetherDistance = src.tetherDistance;
        dst.aiState = AIState.of(src.aiState);
        dst.currentActionAnimation = ActorAnimation.of(src.currentActionAnimation);
        dst.carriedItemId = ItemId.of(src.carriedItemId);
        dst.currentActionTime = Duration.fromTicks(src.currentActionTime);

        int i = 0;
        for (ActorAnimation animation : dst.spriteIds.indices())
            dst.spriteIds.set(animation, src.spriteIds[i++]);
        reconstructSoundIds(src.soundSampleIds, dst.soundSampleIds);
        CommonSnapshots.reconstruct(src.buffs, dst.buffs, EntitySnapshots::reconstruct);
        for (i = 0; i < dst.items.length; i++)
            reconstruct(src.items[i], dst.items[i]);

        dst.group = src.group;
        if (src.hostilityGroup == 9999) {
            dst.hostilityGroup = MonsterType.MONSTER_TYPE_INVALID;
        } else if (src.hostilityGroup == 0) {
            dst.hostilityGroup = MonsterEnumFunctions.monsterTypeForMonsterId(dst.monsterInfo.id);
        } else {
            dst.hostilityGroup = MonsterType.of(src.hostilityGroup);
        }

        for (i = 0; i < dst.scheduledJobs.length; i++)
            reconstruct(src.scheduledJobs[i], dst.scheduledJobs[i]);

        dst.summonerId = Pid.fromPacked(src.summonerId);
        dst.lastCharacterIdToHit = Pid.fromPacked(src.lastCharacterIdToHit);
        dst.uniqueNameIndex = src.uniqueNameIndex;
    }

    public static void snapshot(SpriteObject src, SpriteObject_MM7 dst) {
        dst.spriteId = src.spriteId.value();
        dst.objectDescId = src.uObjectDescID;
        dst.position = src.vPosition.toInt();
        dst.velocity = snapshotVec3s(src.vVelocity);
        dst.yawAngle = src.uFacing;
        dst.uAttributes = src.uAttributes.value();
        dst.uSectorID = (short) src.uSectorID;
        dst.uTimeSinceCreated = (int) src.timeSinceCreated.ticks();
        dst.tempLifetime = (short) src.tempLifetime.ticks();
        dst.field_22_glow_radius_multiplier = src.field_22_glow_radius_multiplier;
        snapshot(src.containing_item, dst.containing_item, ItemSlot.ITEM_SLOT_INVALID);
        dst.uSpellID = src.uSpellID.value();
        dst.spell_level = src.spell_level;
        dst.spell_skill = src.spell_skill.value();
        dst.field_54 = src.field_54;
        dst.spell_caster_pid = src.spell_caster_pid.packed();
        dst.spell_target_pid = src.spell_target_pid.packed();
        dst.field_60_distance_related_prolly_lod = src.field_60_distance_related_prolly_lod;
        dst.spellCasterAbility = (byte) src.spellCasterAbility.value();
        dst.initialPosition = src.initialPosition.toInt();
    }

    public static void reconstruct(SpriteObject_MM7 src, SpriteObject dst) {
        // Savegames can hold slots that are freed memory, filled with 0xDD bytes. They are loaded as free slots.
        if (IntEnum.ofOrNull(ItemId.class, src.containing_item.itemId) == null)
            return;

        dst.spriteId = SpriteId.of(src.spriteId);
        dst.uObjectDescID = src.objectDescId;
        dst.vPosition = src.position.toFloat();
        dst.vVelocity = reconstructVec3f(src.velocity);
        dst.uFacing = src.yawAngle;
        dst.uAttributes = Flags.<SpriteAttribute>fromValue(src.uAttributes);
        dst.uSectorID = src.uSectorID;
        dst.timeSinceCreated = Duration.fromTicks(src.uTimeSinceCreated);
        dst.tempLifetime = Duration.fromTicks(src.tempLifetime);
        dst.field_22_glow_radius_multiplier = src.field_22_glow_radius_multiplier;
        reconstruct(src.containing_item, dst.containing_item);
        dst.uSpellID = SpellId.of(src.uSpellID);
        dst.spell_level = src.spell_level;
        dst.spell_skill = Mastery.of(src.spell_skill);
        dst.field_54 = src.field_54;
        dst.spell_caster_pid = Pid.fromPacked(src.spell_caster_pid);
        dst.spell_target_pid = Pid.fromPacked(src.spell_target_pid);
        dst.field_60_distance_related_prolly_lod = src.field_60_distance_related_prolly_lod;
        dst.spellCasterAbility = ActorAbility.of(src.spellCasterAbility);
        dst.initialPosition = src.initialPosition.toFloat();
    }

    //
    // Chests.
    //

    public static void snapshot(Chest src, Chest_MM7 dst) {
        dst.chestTypeId = src.chestTypeId;
        dst.flags = src.flags.value();
        snapshot(src.inventory, dst);
    }

    /**
     * @param src                       Chest data.
     * @param dst                       Chest to fill.
     * @param chestId                   Index of the chest, only used in warnings.
     */
    public static void reconstruct(Chest_MM7 src, Chest dst, int chestId) {
        dst.chestTypeId = src.chestTypeId;
        dst.flags = Flags.<ChestFlag>fromValue(src.flags);
        dst.inventory = reconstructInventory(src, chestId);
    }

    public static void snapshot(ChestInventory src, Chest_MM7 dst) {
        for (int i = 0; i < dst.items.length; i++)
            snapshot(src.recordItem(i), dst.items[i], ItemSlot.ITEM_SLOT_INVALID);
        for (int i = 0; i < dst.inventoryMatrix.length; i++)
            dst.inventoryMatrix[i] = (short) src.gridValue(i);
    }

    private static ChestInventory reconstructInventory(Chest_MM7 src, int chestId) {
        ChestData data = chestTable[src.chestTypeId];
        Sizei size = data.size;
        ChestInventory dst = new ChestInventory(size);

        Item[] items = reconstructItems(src.items);
        boolean[] processed = new boolean[items.length];

        // Serialized chest inventory can be terribly broken, so we just check pretty much everything there is to
        // check, and just log errors.

        int maxIndex = size.w() * size.h() - 1;
        for (int x = 0; x < size.w(); x++) {
            for (int y = 0; y < size.h(); y++) {
                int index = src.inventoryMatrix[x + y * size.w()];
                if (index <= 0)
                    continue;
                index--;

                if (index > maxIndex) {
                    MM_WARNING("Invalid item reference in chest #{} item grid, itemId={}, index={}, pos=({},{})",
                            chestId, index < items.length ? items[index].itemId.value() : 0, index, x, y);
                    continue;
                }

                if (items[index].itemId == ItemId.ITEM_NULL) {
                    MM_WARNING("Null item in chest #{}, itemId={}, index={}, pos=({},{})",
                            chestId, items[index].itemId.value(), index, x, y);
                    continue;
                }

                if (processed[index]) {
                    MM_WARNING("Duplicate item in chest #{}, itemId={}, index={}, pos=({},{})",
                            chestId, items[index].itemId.value(), index, x, y);
                    continue;
                }

                Vec2i pos = new Vec2i(x, y);
                if (dst.canAdd(pos, items[index])) {
                    processed[index] = true;
                    dst.addAt(pos, items[index], index); // We need to preserve item indices.
                }
            }
        }

        for (int index = 0; index < items.length; index++)
            if (!processed[index] && items[index].itemId != ItemId.ITEM_NULL)
                dst.stashAt(items[index], index); // We need to preserve item indices.

        return dst;
    }

    //
    // Level geometry.
    //

    public static void snapshot(BLVDoor src, BLVDoor_MM7 dst) {
        dst.attributes = src.attributes.value();
        dst.doorId = src.doorId;
        dst.timeSinceTriggered = (int) src.timeSinceTriggered.ticks();
        dst.direction = src.direction.toFixpoint();
        dst.moveLength = src.moveLength;
        dst.openSpeed = src.openSpeed;
        dst.closeSpeed = src.closeSpeed;
        dst.numVertices = src.numVertices;
        dst.numFaces = src.numFaces;
        dst.numSectors = src.numSectors;
        dst.numOffsets = src.numOffsets;
        dst.state = src.state.value();
    }

    /** Reconstructs a door. The door's data spans are set up together with the door data, not here. */
    public static void reconstruct(BLVDoor_MM7 src, BLVDoor dst) {
        dst.attributes = Flags.<DoorAttribute>fromValue(src.attributes);
        dst.doorId = src.doorId;
        dst.timeSinceTriggered = Duration.fromTicks(src.timeSinceTriggered);
        dst.direction = src.direction.toFloatFromFixpoint();
        dst.moveLength = src.moveLength;
        dst.openSpeed = src.openSpeed;
        dst.closeSpeed = src.closeSpeed;
        dst.numVertices = src.numVertices;
        dst.numFaces = src.numFaces;
        dst.numSectors = src.numSectors;
        dst.numOffsets = src.numOffsets;
        dst.state = DoorState.of(src.state);
    }

    public static void snapshot(BLVSector src, BLVSector_MM7 dst) {
        dst.flags = src.flags.value();
        dst.numFloors = src.floorIds.remaining();
        dst.numWalls = src.wallIds.remaining();
        dst.numCeilings = src.ceilingIds.remaining();
        dst.numPortals = (short) src.portalIds.remaining();
        dst.numFaces = src.faceIds.remaining();
        dst.numNonBspFaces = src.nonBspFaceIds.remaining();
        dst.numDecorations = src.decorationIds.remaining();
        dst.numLights = src.lightIds.remaining();
        dst.minAmbientLightLevel = src.minAmbientLightLevel;
        dst.firstBspNode = src.firstBspNode;
        snapshot(src.boundingBox, dst.boundingBox);
    }

    /** Reconstructs a sector. The sector's data spans are set up together with the sector data, not here. */
    public static void reconstruct(BLVSector_MM7 src, BLVSector dst) {
        dst.flags = Flags.<SectorFlag>fromValue(src.flags);
        dst.minAmbientLightLevel = src.minAmbientLightLevel;
        dst.firstBspNode = src.firstBspNode;
        dst.boundingBox = reconstructBBoxf(src.boundingBox);
    }

    public static void reconstruct(SpawnPoint_MM7 src, SpawnPoint dst) {
        dst.position = src.position.toFloat();
        dst.type = ObjectType.of(src.type);

        if (dst.type == ObjectType.OBJECT_Actor) {
            dst.treasureLevel = ItemTreasureLevel.ITEM_TREASURE_LEVEL_INVALID;
            // TODO(captainurist): Unchecked, an index outside 1 to 12 silently spawns nothing.
            dst.monsterIndex = src.treasureLevelOrMonsterIndex;
        } else {
            assert dst.type == ObjectType.OBJECT_Sprite;
            // TODO(captainurist): Unchecked. The cast keeps the low 8 bits, so 257 to 263 become 1 to 7. Then
            // RemapTreasureLevel asserts on 0 and below, and reads past its table from 8 up.
            dst.treasureLevel = ItemTreasureLevel.of((byte) src.treasureLevelOrMonsterIndex);
            dst.monsterIndex = 0;
        }

        dst.spawnsOnAlert = (src.attributes & 1) != 0;
        dst.group = src.group;
    }

    public static void reconstruct(BLVLight_MM7 src, BLVLight dst) {
        dst.vPosition = reconstructVec3f(src.vPosition);
        dst.uRadius = src.uRadius;
        dst.uRed = src.uRed;
        dst.uGreen = src.uGreen;
        dst.uBlue = src.uBlue;
        dst.uType = src.uType;
        dst.uAtributes = src.uAtributes;
        dst.uBrightness = src.uBrightness;
    }

    public static void reconstruct(LevelDecoration_MM7 src, LevelDecoration dst) {
        dst.uDecorationDescID = DecorationId.of(src.uDecorationDescID);
        dst.uFlags = Flags.<LevelDecorationFlag>fromValue(src.uFlags);
        dst.vPosition = src.vPosition.toFloat();
        dst._yawAngle = (TrigTableLookup.uIntegerHalfPi * src.field_1A) / 90;
        // src.field_1A - actually yaw angle in degrees, used when _yawAngle is not set.
        if (src._yawAngle != 0)
            dst._yawAngle = src._yawAngle;
        dst.uCog = src.uCog;
        dst.uEventID = src.uEventID;
        dst.uTriggerRange = src.uTriggerRange;
        dst.eventVarId = (short) (src.eventVarId - 75); // Was changed because all current usages are without this 75
                                                        // shift
    }

    public static void reconstruct(BLVFaceExtra_MM7 src, BLVFaceExtra dst) {
        dst.faceId = src.face_id;
        dst.additionalBitmapId = src.uAdditionalBitmapID;
        dst.textureDeltaU = src.sTextureDeltaU;
        dst.textureDeltaV = src.sTextureDeltaV;
        dst.cogNumber = src.sCogNumber;
        dst.eventId = src.uEventID;
    }

    public static void reconstruct(BSPNode_MM7 src, BSPNode dst) {
        dst.uFront = src.uFront;
        dst.uBack = src.uBack;
        dst.uBSPFaceIDOffset = src.uBSPFaceIDOffset;
        dst.uNumBSPFaces = src.uNumBSPFaces;
    }

    public static void reconstruct(BLVMapOutline_MM7 src, BLVMapOutline dst) {
        dst.uVertex1ID = src.uVertex1ID;
        dst.uVertex2ID = src.uVertex2ID;
        dst.uFace1ID = src.uFace1ID;
        dst.uFace2ID = src.uFace2ID;
        dst.sZ = src.sZ;
        dst.uFlags = src.uFlags;
    }

    //
    // Map state and save header.
    //

    public static void snapshot(MapWeather src, MapWeather_MM7 dst) {
        CommonSnapshots.snapshot(src.skyTextureName, dst.skyTextureName);
        dst.weatherFlags = src.flags.value();
        dst.fogWeakDistance = src.fogWeakDistance;
        dst.fogStrongDistance = src.fogStrongDistance;
    }

    public static void reconstruct(MapWeather_MM7 src, MapWeather dst) {
        dst.skyTextureName = CommonSnapshots.reconstruct(src.skyTextureName);
        dst.flags = Flags.<MapWeatherFlag>fromValue(src.weatherFlags);
        dst.fogWeakDistance = src.fogWeakDistance;
        dst.fogStrongDistance = src.fogStrongDistance;
    }

    public static void snapshot(LocationInfo src, LocationInfo_MM7 dst) {
        dst.respawnCount = src.respawnCount;
        dst.lastRespawnDay = src.lastRespawnDay;
        dst.reputation = src.reputation;
        dst.alertStatus = src.alertStatus ? 1 : 0;
    }

    public static void reconstruct(LocationInfo_MM7 src, LocationInfo dst) {
        dst.respawnCount = src.respawnCount;
        dst.lastRespawnDay = src.lastRespawnDay;
        dst.reputation = src.reputation;
        dst.alertStatus = src.alertStatus != 0;
    }

    public static void snapshot(PersistentVariables src, PersistentVariables_MM7 dst) {
        for (int i = 0; i < dst.mapVars.length; i++)
            dst.mapVars[i] = src.mapVars[i] & 0xFF;
        for (int i = 0; i < dst.decorVars.length; i++)
            dst.decorVars[i] = src.decorVars[i] & 0xFF;
    }

    public static void reconstruct(PersistentVariables_MM7 src, PersistentVariables dst) {
        for (int i = 0; i < dst.mapVars.length; i++)
            dst.mapVars[i] = (byte) src.mapVars[i];
        for (int i = 0; i < dst.decorVars.length; i++)
            dst.decorVars[i] = (byte) src.decorVars[i];
    }

    public static void snapshot(SaveGameHeader src, SaveGameHeader_MM7 dst) {
        CommonSnapshots.snapshot(src.name, dst.name);
        CommonSnapshots.snapshot(src.locationName, dst.locationName);
        dst.playingTime = src.playingTime.ticks();
    }

    public static void reconstruct(SaveGameHeader_MM7 src, SaveGameHeader dst) {
        dst.name = CommonSnapshots.reconstruct(src.name);
        dst.locationName = CommonSnapshots.reconstruct(src.locationName);
        dst.playingTime = Time.fromTicks(src.playingTime);
        // field_30 is ignored.
    }

    //
    // Arrays.
    //

    private static void snapshotTimes(List<Time> src, long[] dst) {
        assert src.size() == dst.length;
        for (int i = 0; i < dst.length; i++)
            dst[i] = src.get(i).ticks();
    }

    private static void reconstructTimes(long[] src, List<Time> dst) {
        assert src.length == dst.size();
        for (int i = 0; i < src.length; i++)
            dst.set(i, Time.fromTicks(src[i]));
    }

    private static <K> void snapshotBooleans(IndexedArray<K, Boolean> src, boolean[] dst) {
        assert src.size() == dst.length;
        int i = 0;
        for (K index : src.indices())
            dst[i++] = src.get(index);
    }

    private static <K> void reconstructBooleans(boolean[] src, IndexedArray<K, Boolean> dst) {
        assert src.length == dst.size();
        int i = 0;
        for (K index : dst.indices())
            dst.set(index, src[i++]);
    }

    private static <K> void snapshotBits(IndexedBitset<K> src, int[] dst) {
        byte[] bytes = new byte[dst.length];
        CommonSnapshots.snapshot(src, bytes);
        for (int i = 0; i < dst.length; i++)
            dst[i] = bytes[i] & 0xFF;
    }

    private static <K> void reconstructBits(int[] src, IndexedBitset<K> dst) {
        byte[] bytes = new byte[src.length];
        for (int i = 0; i < src.length; i++)
            bytes[i] = (byte) src[i];
        CommonSnapshots.reconstruct(bytes, dst);
    }

    private static void snapshotSoundIds(IndexedArray<ActorSound, SoundId> src, int[] dst) {
        assert src.size() == dst.length;
        int i = 0;
        for (ActorSound sound : src.indices())
            dst[i++] = src.get(sound).value() & 0xFFFF;
    }

    private static void reconstructSoundIds(int[] src, IndexedArray<ActorSound, SoundId> dst) {
        assert src.length == dst.size();
        int i = 0;
        for (ActorSound sound : dst.indices())
            dst.set(sound, SoundId.of(src[i++]));
    }

    private static <K> void snapshotStrings(IndexedArray<K, String> src, byte[][] dst) {
        assert src.size() == dst.length;
        int i = 0;
        for (K index : src.indices())
            CommonSnapshots.snapshot(src.get(index), dst[i++]);
    }

    private static <K> void reconstructStrings(byte[][] src, IndexedArray<K, String> dst) {
        assert src.length == dst.size();
        int i = 0;
        for (K index : dst.indices())
            dst.set(index, CommonSnapshots.reconstruct(src[i++]));
    }

    private static <K> void snapshotHouseItems(IndexedArray<K, Item[]> src, Item_MM7[][] dst) {
        assert src.size() == dst.length;
        int i = 0;
        for (K index : src.indices()) {
            Item[] items = src.get(index);
            for (int j = 0; j < items.length; j++)
                snapshot(items[j], dst[i][j], ItemSlot.ITEM_SLOT_INVALID);
            i++;
        }
    }

    private static <K> void reconstructHouseItems(Item_MM7[][] src, IndexedArray<K, Item[]> dst) {
        assert src.length == dst.size();
        int i = 0;
        for (K index : dst.indices()) {
            Item[] items = dst.get(index);
            for (int j = 0; j < items.length; j++)
                reconstruct(src[i][j], items[j]);
            i++;
        }
    }

    private static Item[] reconstructItems(Item_MM7[] src) {
        List<Item> result = new ArrayList<>(src.length);
        for (Item_MM7 data : src) {
            Item item = new Item();
            reconstruct(data, item);
            result.add(item);
        }
        return result.toArray(Item[]::new);
    }
}
