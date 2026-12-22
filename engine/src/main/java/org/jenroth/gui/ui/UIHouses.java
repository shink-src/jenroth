package org.jenroth.gui.ui;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Mm7_data.dialogue_show_profession_details;
import static org.jenroth.engine.Mm7_data.pHouse_ExitPictures;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_x;
import static org.jenroth.engine.Mm7_data.pNPCPortraits_y;
import static org.jenroth.engine.Mm7_data.uCurrentHouse_Animation;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.HouseEnumFunctions.isBoat;
import static org.jenroth.engine.data.HouseEnumFunctions.isMagicGuild;
import static org.jenroth.engine.data.HouseEnumFunctions.isShop;
import static org.jenroth.engine.data.HouseEnumFunctions.isStable;
import static org.jenroth.engine.data.HouseEnumFunctions.membershipAwardForGuild;
import static org.jenroth.engine.data.HouseType.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;
import static org.jenroth.gui.GUIButton.pBtn_YES;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.ui_buttdesc2;
import static org.jenroth.gui.GUIWindow.ui_buttyes2;
import static org.jenroth.gui.GUIWindow.ui_exit_cancel_button_background;
import static org.jenroth.gui.GUIWindow.window_SpeakInHouse;
import static org.jenroth.media.MPlayer.pMediaPlayer;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.CivilTime;
import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Party;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.houses.GUIWindow_AlchemyShop;
import org.jenroth.gui.ui.houses.GUIWindow_ArmorShop;
import org.jenroth.gui.ui.houses.GUIWindow_Bank;
import org.jenroth.gui.ui.houses.GUIWindow_Jail;
import org.jenroth.gui.ui.houses.GUIWindow_MagicGuild;
import org.jenroth.gui.ui.houses.GUIWindow_MagicShop;
import org.jenroth.gui.ui.houses.GUIWindow_MercenaryGuild;
import org.jenroth.gui.ui.houses.GUIWindow_Tavern;
import org.jenroth.gui.ui.houses.GUIWindow_Temple;
import org.jenroth.gui.ui.houses.GUIWindow_TownHall;
import org.jenroth.gui.ui.houses.GUIWindow_Training;
import org.jenroth.gui.ui.houses.GUIWindow_Transport;
import org.jenroth.gui.ui.houses.GUIWindow_WeaponShop;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

/**
 * The house screen. Entering and leaving houses, and moving through their dialogues. The house windows themselves are
 * {@link GUIWindow_House} and its subclasses.
 */
public final class UIHouses {
    // Right hand side dialogue writing constants
    public static final int SIDE_TEXT_BOX_WIDTH = 144;
    public static final int SIDE_TEXT_BOX_POS_X = 484;
    public static final int SIDE_TEXT_BOX_POS_Z = 334;
    public static final int SIDE_TEXT_BOX_POS_Y = 113;
    public static final int SIDE_TEXT_BOX_BODY_TEXT_HEIGHT = 174;
    public static final int SIDE_TEXT_BOX_BODY_TEXT_OFFSET = 138;
    public static final int SIDE_TEXT_BOX_MAX_SPACING = 32;

    public static GraphicsImage _591428_endcap;

    public static final List<HouseNpcDesc> houseNpcs = new ArrayList<>();
    // TODO(captainurist): move into GUIWindow_House. Which NPC the party talks to is the house window's state.
    public static int currentHouseNpc;

    /**
     * Type of NPC you can have dialogue with inside house.
     */
    public enum HouseNpcType {
        HOUSE_PROPRIETOR, // default resident in non-simple houses (shop owner, temple priest etc.).
        HOUSE_NPC, // regular NPC, have description in NPCs table, npc field points to it.
        HOUSE_TRANSITION // transition point to different map, targetMapID contains ID of target map.
    }

    public static final class HouseNpcDesc {
        public HouseNpcType type = HouseNpcType.HOUSE_PROPRIETOR;
        public String label = "";
        public GraphicsImage icon;
        public GUIButton button;
        public MapId targetMapID = MapId.MAP_INVALID;
        public NPCData npc;
    }

    // Originally was a packed struct.
    public record HouseAnimDescr(String video_name, int field_4, int house_npc_id, HouseType uBuildingType,
            int uRoomSoundId, int padding_e) {}

    public static final HouseAnimDescr[] pAnimatedRooms = { // 0x4E5F70
        r("", 0x4, 0x1F4, HOUSE_TYPE_INVALID, 0, 0),
        r("Human Armor01", 0x20, 0x2C0, HOUSE_TYPE_ARMOR_SHOP, 58, 0),
        r("Necromancer Armor01", 0x20, 0x2D7, HOUSE_TYPE_ARMOR_SHOP, 70, 0),
        r("Dwarven Armor01", 0x20, 0x2EE, HOUSE_TYPE_ARMOR_SHOP, 5, 0),
        r("Wizard Armor", 0x20, 0x3BD, HOUSE_TYPE_ARMOR_SHOP, 19, 0),
        r("Warlock Armor", 0x20, 0x2D6, HOUSE_TYPE_ARMOR_SHOP, 35, 0),
        r("Elf Armor", 0x20, 0x2BC, HOUSE_TYPE_ARMOR_SHOP, 79, 0),
        r("Human Alchemisht01", 0xE, 0x2BE, HOUSE_TYPE_ALCHEMY_SHOP, 95, 0),
        r("Necromancer Alchemist01", 0xE, 0x2D6, HOUSE_TYPE_ALCHEMY_SHOP, 69, 0),
        r("Dwarven Achemist01", 0xE, 0x387, HOUSE_TYPE_ALCHEMY_SHOP, 4, 0),
        r("Wizard Alchemist", 0xE, 0x232, HOUSE_TYPE_ALCHEMY_SHOP, 25, 0),
        r("Warlock Alchemist", 0xE, 0x2BE, HOUSE_TYPE_ALCHEMY_SHOP, 42, 0),
        r("Elf Alchemist", 0xE, 0x38A, HOUSE_TYPE_ALCHEMY_SHOP, 84, 0),
        r("Human Bank01", 0x6, 0x384, HOUSE_TYPE_BANK, 52, 0),
        r("Necromancer Bank01", 0x6, 0x2D8, HOUSE_TYPE_BANK, 71, 0),
        r("Dwarven Bank", 0x6, 0x2F3, HOUSE_TYPE_BANK, 6, 0),
        r("Wizard Bank", 0x6, 0x3BA, HOUSE_TYPE_BANK, 20, 0),
        r("Warlock Bank", 0x6, 0x39F, HOUSE_TYPE_BANK, 36, 0),
        r("Elf Bank", 0x6, 0x2BC, HOUSE_TYPE_BANK, 80, 0), // Vanilla MM7 has 71, the Evil Bank lines.
        r("Boat01", 0xF, 0x4C, HOUSE_TYPE_BOAT, 53, 3),
        r("Boat01d", 0xF, 0x4C, HOUSE_TYPE_BOAT, 53, 3), // this movie doesn't exist
        r("Human Magic Shop01", 0xA, 0x2C8, HOUSE_TYPE_MAGIC_SHOP, 54, 0),
        r("Necromancer Magic Shop01", 0xE, 0x2DC, HOUSE_TYPE_MAGIC_SHOP, 66, 0),
        r("Dwarven Magic Shop01", 0x2A, 0x2EF, HOUSE_TYPE_MAGIC_SHOP, 91, 0),
        r("Wizard Magic Shop", 0x1E, 0x2DF, HOUSE_TYPE_MAGIC_SHOP, 15, 0),
        r("Warlock Magic Shop", 0x7, 0x3B9, HOUSE_TYPE_MAGIC_SHOP, 31, 0),
        r("Elf Magic Shop", 0x24, 0x2CC, HOUSE_TYPE_MAGIC_SHOP, 82, 0),
        r("Human Stables01", 0x21, 0x31, HOUSE_TYPE_STABLE, 48, 3),
        r("Necromancer Stables", 0x21, 0x2DD, HOUSE_TYPE_STABLE, 67, 3),
        r("", 0x21, 0x2F0, HOUSE_TYPE_STABLE, 91, 3),
        r("Wizard Stables", 0x21, 0x3BA, HOUSE_TYPE_STABLE, 16, 3),
        r("Warlock Stables", 0x21, 0x181, HOUSE_TYPE_STABLE, 32, 3), // unused in MM7, Nighon has no stables
        r("Elf Stables", 0x21, 0x195, HOUSE_TYPE_STABLE, 77, 3),
        r("Human Tavern01", 0xD, 0x2C2, HOUSE_TYPE_TAVERN, 49, 0),
        r("Necromancer Tavern 01", 0xD, 0x3B0, HOUSE_TYPE_TAVERN, 57, 0),
        r("Dwarven Tavern01", 0xD, 0x2FE, HOUSE_TYPE_TAVERN, 94, 0),
        r("Wizard Tavern", 0xD, 0x3BB, HOUSE_TYPE_TAVERN, 17, 0),
        r("Warlock Tavern", 0xD, 0x3A8, HOUSE_TYPE_TAVERN, 33, 0),
        r("Elf Tavern", 0xD, 0x2CD, HOUSE_TYPE_TAVERN, 78, 0),
        r("Human Temple01", 0x24, 0x2DB, HOUSE_TYPE_TEMPLE, 50, 3),
        r("Necromancer Temple", 0x24, 0x2DF, HOUSE_TYPE_TEMPLE, 60, 3),
        r("Dwarven Temple01", 0x24, 0x2F1, HOUSE_TYPE_TEMPLE, 86, 3),
        r("Wizard Temple", 0x24, 0x2E0, HOUSE_TYPE_TEMPLE, 10, 3),
        r("Warlock Temple", 0x24, 0x3A4, HOUSE_TYPE_TEMPLE, 27, 3),
        r("Elf Temple", 0x24, 0x2CE, HOUSE_TYPE_TEMPLE, 72, 3),
        r("Human Town Hall", 0x10, 0x39C, HOUSE_TYPE_TOWN_HALL, 14, 0),
        r("Necromancer Town Hall01", 0x10, 0x3A4, HOUSE_TYPE_TOWN_HALL, 61, 0),
        r("Dwarven Town Hall", 0x10, 0x2DB, HOUSE_TYPE_TOWN_HALL, 88, 0), // movie doesn't exist, no town hall there
        r("Wizard Town Hall", 0x10, 0x3BD, HOUSE_TYPE_TOWN_HALL, 11, 0),
        r("Warlock Town Hall", 0x10, 0x2DB, HOUSE_TYPE_TOWN_HALL, 28, 0),
        r("Elf Town Hall", 0x10, 0x27A, HOUSE_TYPE_TOWN_HALL, 73, 0),
        r("Human Training Ground01", 0x18, 0x2C7, HOUSE_TYPE_TRAINING_GROUND, 44, 0),
        r("Necromancer Training Ground", 0x18, 0x3AD, HOUSE_TYPE_TRAINING_GROUND, 62, 0),
        r("Dwarven Training Ground", 0x18, 0x2F2, HOUSE_TYPE_TRAINING_GROUND, 89, 0),
        r("Wizard Training Ground", 0x18, 0x3A3, HOUSE_TYPE_TRAINING_GROUND, 12, 0),
        r("Warlock Training Ground", 0x18, 0x3A6, HOUSE_TYPE_TRAINING_GROUND, 29, 0),
        r("Elf Training Ground", 0x18, 0x19F, HOUSE_TYPE_TRAINING_GROUND, 74, 0),
        r("Human Weapon Smith01", 0x16, 0x2C1, HOUSE_TYPE_WEAPON_SHOP, 45, 4),
        r("Necromancer Weapon Smith01", 0x16, 0x2D9, HOUSE_TYPE_WEAPON_SHOP, 63, 4),
        // Vanilla MM7 has 82, the Elf Magic Shop's. The sound table loader moves the dwarf smith's lines to room 85.
        r("Dwarven Weapon Smith01", 0x16, 0x2EE, HOUSE_TYPE_WEAPON_SHOP, 85, 4),
        r("Wizard Weapon Smith", 0x16, 0x2D5, HOUSE_TYPE_WEAPON_SHOP, 13, 4),
        r("Warlock Weapon Smith", 0x16, 0x2D7, HOUSE_TYPE_WEAPON_SHOP, 23, 4),
        r("Elf Weapon Smith", 0x16, 0x2CA, HOUSE_TYPE_WEAPON_SHOP, 75, 4),
        r("Air Guild", 0x1D, 0xA4, HOUSE_TYPE_AIR_GUILD, 1, 3),
        r("Body Guild", 0x19, 0x3BF, HOUSE_TYPE_BODY_GUILD, 2, 0),
        r("Dark Guild", 0x19, 0x2D1, HOUSE_TYPE_DARK_GUILD, 3, 0),
        r("Earth Guild", 0x19, 0x2CB, HOUSE_TYPE_EARTH_GUILD, 83, 0),
        r("Fire Guild", 0x1C, 0x2BF, HOUSE_TYPE_FIRE_GUILD, 56, 0),
        r("Light Guild", 0x1C, 0x2D5, HOUSE_TYPE_LIGHT_GUILD, 46, 0),
        r("Mind Guild", 0x1C, 0xE5, HOUSE_TYPE_MIND_GUILD, 40, 0),
        r("Spirit Guild", 0x1C, 0x2D2, HOUSE_TYPE_SPIRIT_GUILD, 41, 0),
        r("Water Guild", 0x1B, 0x2D3, HOUSE_TYPE_WATER_GUILD, 24, 0),
        r("Lord and Judge Out01", 1, 0, HOUSE_TYPE_HOUSE, 39, 0),
        r("Human Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Human Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Human Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Elven Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Elven Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Elven Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Elven Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Dwarven Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Dwarven Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Wizard Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Wizard Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Wizard Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Wizard Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Necromancer Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Necromancer Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Necromancer Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Warlock Poor House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Poor House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Poor House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Warlock Medium House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Medium House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Medium House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Warlock Rich House 1", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Rich House 2", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock Rich House 3", 8, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Out01 Temple of the Moon", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out01 Dragon Cave", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out02 Castle Harmondy", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Out02 White Cliff Cave", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out03 Erathian Sewer", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out03 Fort Riverstride", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out03 Castle Gryphonheart", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Out04 Elf Castle", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Out04 Tularean Caves", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out04 Clanker's Laboratory", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out05 Hall of the Pit", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out05 Watchtower 6", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out06 School of Sorcery", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out06 Red Dwarf Mines", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out07 Castle Lambent", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Out07 Walls of Mist", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out07 Temple of the Light", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out08 Evil Entrance", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out08 Breeding Zone", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out08 Temple of the Dark", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out09 Grand Temple of the Moon", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out09 Grand Temple of the Sun", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out10 Thunderfist Mountain", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out10 The Maze", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out10 Connecting Tunnel Cave #1", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out11 Stone City", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out12 Colony Zod", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out12 Connecting Tunnel Cave #1", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out13 Mercenary Guild", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out13 Tidewater Caverns", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out13 Wine Cellar", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out14 Titan's Stronghold", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out14 Temple of Baa", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out14 Hall under the Hill", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Out15 The Linclon", 0x24, 0, HOUSE_TYPE_DUNGEON, 0, 0),
        r("Jail", 0x24, 0, HOUSE_TYPE_JAIL, 0, 0),
        r("Harmondale Throne Room", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Gryphonheart Throne Room", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Elf Castle Throne Room", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Wizard Castle Throne Room", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Necromancer Castle Throne Rooms", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Master Thief", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Dwarven King", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Arms Master", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Warlock", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Lord Markam", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("Arbiter Neutral Town", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Arbiter Good Town", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Arbiter Evil Town", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Necromancer Throne Room Empty", 0x24, 0, HOUSE_TYPE_THRONE_ROOM, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Boat01", 0xF, 0, HOUSE_TYPE_HOUSE, 53, 3),
        r("", 0x24, 0, HOUSE_TYPE_BOAT, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_BOAT, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_BOAT, 0, 0),
        r("", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0),
        r("Arbiter Room Neutral", 0x24, 0, HOUSE_TYPE_HOUSE, 0, 0), // this movie doesn't exist
        r("Out02 Castle Harmondy Abandoned", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Human Temple02", 0x24, 0x3AB, HOUSE_TYPE_TEMPLE, 27, 0),
        r("Player Castle Good", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
        r("Player Castle Bad", 0x24, 0, HOUSE_TYPE_CASTLE, 0, 0),
    };

    public static final IndexedArray<HouseType, Integer> itemAmountInShop =
            IndexedArray.<HouseType, Integer>builder(Segment.of(HOUSE_TYPE_WEAPON_SHOP, HOUSE_TYPE_DARK_GUILD))
                    .put(HOUSE_TYPE_WEAPON_SHOP, 6)
                    .put(HOUSE_TYPE_ARMOR_SHOP, 8)
                    .put(HOUSE_TYPE_MAGIC_SHOP, 12)
                    .put(HOUSE_TYPE_ALCHEMY_SHOP, 12)
                    .put(HOUSE_TYPE_FIRE_GUILD, 12)
                    .put(HOUSE_TYPE_AIR_GUILD, 12)
                    .put(HOUSE_TYPE_WATER_GUILD, 12)
                    .put(HOUSE_TYPE_EARTH_GUILD, 12)
                    .put(HOUSE_TYPE_SPIRIT_GUILD, 12)
                    .put(HOUSE_TYPE_MIND_GUILD, 12)
                    .put(HOUSE_TYPE_BODY_GUILD, 12)
                    .put(HOUSE_TYPE_LIGHT_GUILD, 12)
                    .put(HOUSE_TYPE_DARK_GUILD, 12)
                    .build();

    static final IndexedArray<HouseType, String> shopBackgroundNames =
            IndexedArray.<HouseType, String>builder(
                            Segment.of(HOUSE_TYPE_WEAPON_SHOP, HOUSE_TYPE_MIRRORED_PATH_GUILD))
                    .put(HOUSE_TYPE_WEAPON_SHOP, "WEPNTABL")
                    .put(HOUSE_TYPE_ARMOR_SHOP, "ARMORY")
                    .put(HOUSE_TYPE_MAGIC_SHOP, "MAGSHELF")
                    .put(HOUSE_TYPE_ALCHEMY_SHOP, "MAGSHELF")
                    .put(HOUSE_TYPE_FIRE_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_AIR_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_WATER_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_EARTH_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_SPIRIT_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_MIND_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_BODY_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_LIGHT_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_DARK_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_ELEMENTAL_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_SELF_GUILD, "MAGSHELF")
                    .put(HOUSE_TYPE_MIRRORED_PATH_GUILD, "MAGSHELF")
                    .build();

    private UIHouses() {}

    private static HouseAnimDescr r(String video, int field4, int npc, HouseType type, int sound, int padding) {
        return new HouseAnimDescr(video, field4, npc, type, sound, padding);
    }

    //----- (0044622E) --------------------------------------------------------
    public static boolean enterHouse(HouseId uHouseID) {
        engine._statusBar.clearAll();
        engine._messageQueue.clear();

        if (uHouseID.equals(HouseId.HOUSE_THRONEROOM_WIN_GOOD) || uHouseID.equals(HouseId.HOUSE_THRONEROOM_WIN_EVIL)) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_ShowGameOverWindow, 0, 0);
            return false;
        }

        current_npc_text = "";

        int openHours = houseTable.get(uHouseID).uOpenTime;
        int closeHours = houseTable.get(uHouseID).uCloseTime;
        Time currentTime = pParty.GetPlayingTime();
        Time currentTimeDays = Time.fromDays(currentTime.toDays());
        boolean isOpened;
        Time openTime = currentTimeDays.plus(Duration.fromHours(openHours));
        Time closeTime = currentTimeDays.plus(Duration.fromHours(closeHours));

        if (closeHours > openHours) {
            // Store opens during the day.
            isOpened = currentTime.compareTo(openTime) >= 0 && currentTime.compareTo(closeTime) <= 0;
        } else {
            // Store opens at night.
            isOpened = currentTime.compareTo(closeTime) <= 0 || currentTime.compareTo(openTime) >= 0;
        }

        if (!isOpened) {
            CivilTime openCivilTime = openTime.toCivilTime();
            CivilTime closeCivilTime = closeTime.toCivilTime();

            engine._statusBar.setEvent(LstrId.LSTR_THIS_PLACE_IS_OPEN_FROM_DS_TO_DS,
                    openCivilTime.hourAmPm(),
                    localization.amPm(openCivilTime.isPm()),
                    closeCivilTime.hourAmPm(),
                    localization.amPm(closeCivilTime.isPm()));
            if (pParty.hasActiveCharacter())
                pParty.activeCharacter().playReaction(SpeechId.SPEECH_STORE_CLOSED);

            return false;
        }

        if (isShop(uHouseID)) {
            Time ban = pParty.PartyTimes.shopBanTimes.get(uHouseID);
            if (!ban.isValid() || ban.compareTo(pParty.GetPlayingTime()) <= 0) {
                pParty.PartyTimes.shopBanTimes.set(uHouseID, new Time());
            } else {
                engine._statusBar.setEvent(LstrId.LSTR_YOUVE_BEEN_BANNED_FROM_THIS_SHOP);
                return false;
            }
        }

        uCurrentHouse_Animation = houseTable.get(uHouseID).uAnimationID;
        if (pAnimatedRooms[uCurrentHouse_Animation].uBuildingType() == HOUSE_TYPE_THRONE_ROOM && pParty.uFine != 0) {
            // going to jail
            uHouseID = HouseId.HOUSE_JAIL;
            uCurrentHouse_Animation = houseTable.get(uHouseID).uAnimationID;
            Party.restAndHeal(Duration.fromYears(1));
            ++pParty.uNumPrisonTerms;
            pParty.uFine = 0;
            for (OeCharacter player : pParty.pCharacters) {
                player.timeToRecovery = new Duration();
                player.uNumDivineInterventionCastsThisDay = 0;
                player.giveAward(AwardId.AWARD_PRISON_TERMS);
            }
        }

        currentHouseNpc = -1;

        prepareHouse(uHouseID);

        if (houseNpcs.size() == 1)
            currentHouseNpc = 0;
        pMediaPlayer.OpenHouseMovie(pAnimatedRooms[uCurrentHouse_Animation].video_name());
        if (isMagicGuild(uHouseID)) {
            // TODO(pskelton): check this behaviour
            if (!pParty.hasActiveCharacter()) // avoid nzi
                pParty.setActiveToFirstCanAct();

            if (!pParty.activeCharacter()._achievedAwardsBits.test(membershipAwardForGuild(uHouseID))) {
                playHouseSound(uHouseID, HouseSoundType.HOUSE_SOUND_MAGIC_GUILD_MEMBERS_ONLY);
                return true;
            }
        } else if ((isStable(uHouseID) || isBoat(uHouseID)) && !GUIWindow_Transport.isTravelAvailable(uHouseID)) {
            return true;
        }
        playHouseSound(uHouseID, HouseSoundType.HOUSE_SOUND_GENERAL_GREETING);
        return true;
    }

    //----- (0044606A) --------------------------------------------------------
    public static void prepareHouse(HouseId house) {
        houseNpcs.clear();

        // Default proprietor of non-simple houses
        int proprietorId = pAnimatedRooms[houseTable.get(house).uAnimationID].house_npc_id();
        if (proprietorId != 0) {
            HouseNpcDesc desc = new HouseNpcDesc();
            desc.type = HouseNpcType.HOUSE_PROPRIETOR;
            desc.label = localization.format(LstrId.LSTR_CONVERSE_WITH_S, houseTable.get(house).pProprieterName);
            desc.icon = assets.getIcon(Format.format("npc{:03}", proprietorId));

            houseNpcs.add(desc);
        }

        // NPCs of this house
        for (int i = 1; i < pNPCStats.uNumNewNPCs; ++i) {
            NPCData npc = pNPCStats.pNPCData[i];
            if (npc.house.equals(house) && !npc.flags.has(NpcFlag.NPC_HIRED)) {
                HouseNpcDesc desc = new HouseNpcDesc();
                desc.type = HouseNpcType.HOUSE_NPC;
                desc.label = localization.format(LstrId.LSTR_CONVERSE_WITH_S, npc.name);
                desc.icon = assets.getIcon(Format.format("npc{:03}", npc.portraitId));
                desc.npc = npc;

                houseNpcs.add(desc);
                if (!npc.flags.has(NpcFlag.NPC_GREETED_SECOND)) {
                    if (npc.flags.has(NpcFlag.NPC_GREETED_FIRST)) {
                        npc.flags = npc.flags.without(NpcFlag.NPC_GREETED_FIRST).with(NpcFlag.NPC_GREETED_SECOND);
                    } else {
                        npc.flags = npc.flags.with(NpcFlag.NPC_GREETED_FIRST);
                    }
                }
            }
        }

        // Dungeon entry (not present in MM7)
        if (houseTable.get(house).uExitPicID != 0) {
            QuestBit questBit = houseTable.get(house)._quest_bit;
            if (questBit.equals(QuestBit.QBIT_INVALID) || !pParty._questBits.test(questBit)) {
                MapId id = houseTable.get(house).uExitMapID;

                HouseNpcDesc desc = new HouseNpcDesc();
                desc.type = HouseNpcType.HOUSE_TRANSITION;
                desc.label = localization.format(LstrId.LSTR_ENTER_S, pMapTable.pInfos.get(id).name);
                desc.icon = assets.getIcon(pHouse_ExitPictures[id.value()]);
                desc.targetMapID = id;

                houseNpcs.add(desc);
            }
        }
    }

    /**
     * TODO(Nik-RE-dev): untested until houses NPC can join the party
     *
     * @offset 0x4B40E6
     */
    private static void NPCHireableDialogPrepare() {
        int detailsButtons = 0;
        NPCData npc = houseNpcs.get(currentHouseNpc).npc;

        pDialogueWindow = GUIWindow.replace(pDialogueWindow, new GUIWindow(WindowType.WINDOW_DIALOGUE,
                new Vec2i(0, 0), new Sizei(render.GetRenderDimensions().w(), 350)));
        pBtn_ExitCancel = pDialogueWindow.CreateButton(new Vec2i(471, 445), new Sizei(169, 35),
                ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID,
                localization.str(LstrId.LSTR_CANCEL), ui_exit_cancel_button_background);
        pDialogueWindow.CreateButton(new Vec2i(0, 0), new Sizei(0, 0), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_HouseScreenClick, 0);
        if (!pNPCStats.pProfessions.get(npc.profession).pBenefits.isEmpty()) {
            pDialogueWindow.CreateButton("HouseNpcDialogue_ProfessionDetails", new Vec2i(480, 160),
                    new Sizei(140, 30), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_SelectHouseNPCDialogueOption, DialogueId.DIALOGUE_PROFESSION_DETAILS.value(),
                    InputAction.INPUT_ACTION_INVALID, localization.str(LstrId.LSTR_MORE_INFORMATION));
            detailsButtons = 1;
        }
        pDialogueWindow.CreateButton("HouseNpcDialogue_HireFire", new Vec2i(480, 30 * detailsButtons + 160),
                new Sizei(140, 30), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_SelectHouseNPCDialogueOption, DialogueId.DIALOGUE_HIRE_FIRE.value(),
                InputAction.INPUT_ACTION_INVALID, localization.str(LstrId.LSTR_HIRE));
        pDialogueWindow.setKeyboardControlGroup(detailsButtons + 1, false, 0, 2);
        window_SpeakInHouse.setCurrentDialogue(DialogueId.DIALOGUE_OTHER);
    }

    public static void selectHouseNPCDialogueOption(DialogueId topic) {
        NPCData currentNpc = houseNpcs.get(currentHouseNpc).npc;

        if (topic.value() >= DialogueId.DIALOGUE_SCRIPTED_LINE_1.value()
                && topic.value() <= DialogueId.DIALOGUE_SCRIPTED_LINE_6.value()) {
            DialogueId newTopic = NPCTopics.handleScriptedNPCTopicSelection(topic, currentNpc);

            if (newTopic != DialogueId.DIALOGUE_MAIN) {
                window_SpeakInHouse.setCurrentDialogue(DialogueId.DIALOGUE_OTHER);
                window_SpeakInHouse.reinitDialogueWindow();
                window_SpeakInHouse.initializeNPCDialogueButtons(NPCTopics.listNPCDialogueOptions(newTopic));
            }
            BackToHouseMenu();
            return;
        }

        if (topic == DialogueId.DIALOGUE_13_hiring_related) {
            current_npc_text = GUIWindow.BuildDialogueString(
                    pNPCStats.pProfessions.get(currentNpc.profession).pJoinText, pParty.activeCharacterIndex(),
                    currentNpc);
            NPCHireableDialogPrepare();
            dialogue_show_profession_details = 0;
            BackToHouseMenu();
            return;
        }

        NPCTopics.selectSpecialNPCTopicSelection(topic, currentNpc);

        if (topic != DialogueId.DIALOGUE_HIRE_FIRE) {
            if (topic == DialogueId.DIALOGUE_PROFESSION_DETAILS) {
                String text = dialogue_show_profession_details != 0
                        ? pNPCStats.pProfessions.get(currentNpc.profession).pBenefits
                        : pNPCStats.pProfessions.get(currentNpc.profession).pJoinText;
                current_npc_text = GUIWindow.BuildDialogueString(text, pParty.activeCharacterIndex(), currentNpc);
            }
            BackToHouseMenu();
            return;
        }

        if (!currentNpc.Hired()) {
            current_npc_text = GUIWindow.BuildDialogueString(
                    pNPCStats.pProfessions.get(currentNpc.profession).pJoinText, pParty.activeCharacterIndex(),
                    currentNpc);
            BackToHouseMenu();
            return;
        }

        prepareHouse(window_SpeakInHouse.houseId());
        BackToHouseMenu();
    }

    //----- (004B4224) --------------------------------------------------------
    public static void updateHouseNPCTopics(int npc) {
        currentHouseNpc = npc;
        if (houseNpcs.get(npc).type == HouseNpcType.HOUSE_TRANSITION) {
            // TODO(Nik-RE-dev): can use GUIWindow_Transition
            String label = houseNpcs.get(npc).label;
            pDialogueWindow = GUIWindow.replace(pDialogueWindow, new GUIWindow(WindowType.WINDOW_DIALOGUE,
                    new Vec2i(0, 0), render.GetRenderDimensions()));
            pBtn_ExitCancel = pDialogueWindow.CreateButton(new Vec2i(566, 445), new Sizei(75, 33),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_Escape, 0,
                    InputAction.INPUT_ACTION_TRANSITION_NO, localization.str(LstrId.LSTR_CANCEL), ui_buttdesc2);
            pBtn_YES = pDialogueWindow.CreateButton(new Vec2i(486, 445), new Sizei(75, 33),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_HouseTransitionConfirmation, 1,
                    InputAction.INPUT_ACTION_TRANSITION_YES, label, ui_buttyes2);
            pDialogueWindow.CreateButton(new Vec2i(pNPCPortraits_x[0][0], pNPCPortraits_y[0][0]), new Sizei(63, 73),
                    ButtonType.BUTTON_TYPE_NORMAL, 0, UIMessageType.UIMSG_HouseTransitionConfirmation, 1,
                    InputAction.INPUT_ACTION_INTERACT, label);
            pDialogueWindow.CreateButton(new Vec2i(8, 8), new Sizei(460, 344), ButtonType.BUTTON_TYPE_NORMAL, 0,
                    UIMessageType.UIMSG_HouseTransitionConfirmation, 1, InputAction.INPUT_ACTION_TRANSITION_YES,
                    label);
        } else {
            if (window_SpeakInHouse.currentDialogue() != DialogueId.DIALOGUE_OTHER) {
                for (HouseNpcDesc desc : houseNpcs) {
                    desc.button.Release();
                    desc.button = null;
                }
            }
            window_SpeakInHouse.setCurrentDialogue(DialogueId.DIALOGUE_MAIN);
            window_SpeakInHouse.reinitDialogueWindow();
            if (houseNpcs.get(npc).type == HouseNpcType.HOUSE_PROPRIETOR) {
                window_SpeakInHouse.initializeProprietorDialogue();
            } else {
                window_SpeakInHouse.initializeNPCDialogue(npc);
            }
        }
    }

    //----- (004BCACC) --------------------------------------------------------
    public static void selectProprietorDialogueOption(DialogueId option) {
        if (pDialogueWindow == null || pDialogueWindow.pNumPresenceButton == 0)
            return;

        pParty.placeHeldItemInInventoryOrDrop();

        window_SpeakInHouse.houseDialogueOptionSelected(option);
        window_SpeakInHouse.reinitDialogueWindow();
        window_SpeakInHouse.initializeProprietorDialogue();
    }

    /**
     * Backs the house dialogue up one level, the way the player's escape does. The level above a house option comes
     * from {@link GUIWindow_House#updateDialogueOnEscape}. At the speaker's menu the speaker is deselected and the
     * dialogue window is queued to close. Also clears the message queue.
     *
     * @return                              Whether there is more to back out of. In a house with one NPC, the call
     *                                      that deselects it already returns {@code false}. With several NPCs it
     *                                      returns {@code true}, and the next call {@code false}.
     */
    public static boolean houseDialogueGoBack() {
        engine._messageQueue.clear();
        current_npc_text = "";
        pParty.placeHeldItemInInventoryOrDrop();

        if (currentHouseNpc == -1)
            return false;

        if (window_SpeakInHouse.currentDialogue() == DialogueId.DIALOGUE_OTHER) {
            updateHouseNPCTopics(currentHouseNpc);
            BackToHouseMenu();
            return true;
        }

        if (window_SpeakInHouse.currentDialogue() == DialogueId.DIALOGUE_NULL
                || window_SpeakInHouse.currentDialogue() == DialogueId.DIALOGUE_MAIN) {
            currentHouseNpc = -1;
            window_SpeakInHouse.updateDialogueOnEscape();
            // we are in the middle of the update windows loop, so we need to delay closing the dialogue window until
            // the end of the frame
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_CloseDialogueWindow, 0, 0);

            if (houseNpcs.size() == 1)
                return false;

            pBtn_ExitCancel = window_SpeakInHouse.vButtons.get(0);
            window_SpeakInHouse.createNpcButtons();

            BackToHouseMenu();
            return true;
        }

        window_SpeakInHouse.updateDialogueOnEscape();
        window_SpeakInHouse.reinitDialogueWindow();
        window_SpeakInHouse.initializeProprietorDialogue();

        return true;
    }

    /**
     * Backs the house dialogue all the way out, to the house screen with no speaker selected. Doesn't leave the
     * house. Clears the message queue, so a message that should leave the house goes in after the call.
     */
    public static void houseDialogueGoBackToTop() {
        while (houseDialogueGoBack()) {}
    }

    public static void createHouseUI(HouseId houseId) {
        GUIWindow_House window = switch (houseTable.get(houseId).uType) {
            case HOUSE_TYPE_FIRE_GUILD, HOUSE_TYPE_AIR_GUILD, HOUSE_TYPE_WATER_GUILD, HOUSE_TYPE_EARTH_GUILD,
                    HOUSE_TYPE_SPIRIT_GUILD, HOUSE_TYPE_MIND_GUILD, HOUSE_TYPE_BODY_GUILD, HOUSE_TYPE_LIGHT_GUILD,
                    HOUSE_TYPE_DARK_GUILD, HOUSE_TYPE_ELEMENTAL_GUILD, HOUSE_TYPE_SELF_GUILD,
                    HOUSE_TYPE_MIRRORED_PATH_GUILD -> new GUIWindow_MagicGuild(houseId);
            case HOUSE_TYPE_BANK -> new GUIWindow_Bank(houseId);
            case HOUSE_TYPE_TEMPLE -> new GUIWindow_Temple(houseId);
            case HOUSE_TYPE_TAVERN -> new GUIWindow_Tavern(houseId);
            case HOUSE_TYPE_TRAINING_GROUND -> new GUIWindow_Training(houseId);
            case HOUSE_TYPE_STABLE, HOUSE_TYPE_BOAT -> new GUIWindow_Transport(houseId);
            case HOUSE_TYPE_TOWN_HALL -> new GUIWindow_TownHall(houseId);
            case HOUSE_TYPE_JAIL -> new GUIWindow_Jail(houseId);
            case HOUSE_TYPE_MERCENARY_GUILD -> new GUIWindow_MercenaryGuild(houseId);
            case HOUSE_TYPE_WEAPON_SHOP -> new GUIWindow_WeaponShop(houseId);
            case HOUSE_TYPE_ARMOR_SHOP -> new GUIWindow_ArmorShop(houseId);
            case HOUSE_TYPE_MAGIC_SHOP -> new GUIWindow_MagicShop(houseId);
            case HOUSE_TYPE_ALCHEMY_SHOP -> new GUIWindow_AlchemyShop(houseId);
            default -> new GUIWindow_House(houseId);
        };
        window_SpeakInHouse = GUIWindow.replace(window_SpeakInHouse, window);

        if (houseNpcs.size() == 1)
            updateHouseNPCTopics(0);
    }

    public static void BackToHouseMenu() {
        // Does nothing. The C++ body is disabled until MM6 is supported.
    }

    private static SoundId houseSoundId(int roomSoundId, HouseSoundType type) {
        return new SoundId(30000 + 100 * roomSoundId + type.value());
    }

    //----- (004B1E92) --------------------------------------------------------
    public static void playHouseSound(HouseId houseID, HouseSoundType type) {
        if (!houseID.equals(HouseId.HOUSE_INVALID)
                && pAnimatedRooms[houseTable.get(houseID).uAnimationID].uRoomSoundId() != 0) {
            int roomSoundId = pAnimatedRooms[houseTable.get(houseID).uAnimationID].uRoomSoundId();
            pAudioPlayer.playHouseSound(houseSoundId(roomSoundId, type), true);
        }
    }

    /**
     * @param houseId                       House whose sound to look up.
     * @param type                          Which of the house's sounds.
     * @return                              How long the sound plays, in milliseconds. Zero if the house has no sounds.
     */
    public static long houseSoundLengthMs(HouseId houseId, HouseSoundType type) {
        int roomSoundId = pAnimatedRooms[houseTable.get(houseId).uAnimationID].uRoomSoundId();
        if (roomSoundId == 0)
            return 0;
        return (long) Math.ceil(pAudioPlayer.getSoundLength(houseSoundId(roomSoundId, type)) * 1000.0f);
    }
}
