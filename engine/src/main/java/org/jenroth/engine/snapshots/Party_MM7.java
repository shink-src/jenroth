package org.jenroth.engine.snapshots;

import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class Party_MM7 implements BinaryWritable {
    public static final int SIZE = 0x16238;

    public int field_0; // Was set to 25 in Party::Reset & Party::Zero, not used for anything.
    public int partyHeight;
    public int defaultPartyHeight; // Unused in OE.
    public int eyeLevel;
    public int defaultEyeLevel; // Unused in OE.
    public int radius;
    public int yawGranularity;
    public int walkSpeed;
    public int yawRotationSpeed; // Deg/s.
    public int jumpStrength;
    public int field_28;
    public long timePlayed;
    public long lastRegenerationTime;
    public PartyTimeStruct_MM7 partyTimes = new PartyTimeStruct_MM7();
    public Vec3i position = new Vec3i();
    public int viewYaw;
    public int viewPitch;
    public Vec3i prevPosition = new Vec3i(); // Unused in OE.
    public int viewPrevYaw; // Unused in OE.
    public int viewPrevPitch; // Unused in OE.
    public int prevEyeLevel; // Unused in OE.
    public int field_6E0; // Party old x/y?
    public int field_6E4; // Party old x/y?
    public int fallSpeed;
    public int field_6EC;
    public int savedFlightZ;
    // Face the party is standing on - blv face id indoors, composite
    // model << 6 | face id outdoors. Vanilla reset it on level load before
    // ever reading it, so in OE we just save 0 and ignore it on load.
    public int floorFaceIdUnused;
    public int walkSoundTimerUnused; // This was removed in OE and we're just saving 0 in this field.
    // Next game time when water/lava damage should be processed. This value will
    // overflow after ~16 in-game years, and then the lava logic will trigger on
    // the 1st frame after loading the game. We are OK with that.
    public int waterLavaTimer;
    public int fallStartZ;
    public int flying;
    public byte field_708; // Was set to 15 in Party::Reset & Party::Zero, not used for anything.
    public int hirelingScrollPosition;
    public byte field_70A;
    public byte field_70B;
    public int currentYear;
    public int currentMonth;
    public int currentMonthWeek;
    public int currentDayOfMonth;
    public int currentHour;
    public int currentMinute;
    public int currentTimeSecond;
    public long numFoodRations;
    public int field_72C;
    public int field_730;
    public long numGold;
    public long numGoldInBank;
    public long numDeaths;
    public int field_740;
    public int numPrisonTerms;
    public long numBountiesCollected;
    public int field_74C;
    public short[] monsterIdForHunting = new short[5];
    public short[] monsterForHuntingKilled = new short[5];
    public int daysPlayedWithoutRest;
    public int[] questBits = new int[64];
    public boolean[] arcomageWins = new boolean[13];
    // Original array was 16 elements long, but we only have 13 taverns.
    public boolean[] arcomageWinsUnused = new boolean[3];
    // -1 for a win, 0 for initial state, otherwise dialogue id for the
    // arena level being fought.
    public byte field_7B5_in_arena_quest;
    public int[] numArenaWins = new int[4];
    public boolean[] isArtifactGenerated = new boolean[29]; // 7ba
    public byte[] field_7d7 = new byte[39];
    public int[] autonoteBits = new int[26];
    public byte[] field_818 = new byte[60];
    // Array of random numbers, was filled during party creation
    // and not used for anything. Probably a remnant of the old
    // party creation code that randomized stats?
    public byte[] randomNumbersUnused = new byte[32];
    public int numArcomageWins;
    public int numArcomageLoses;
    public int turnBasedModeOn;
    public int field_880;
    public int flags2;
    public int alignment;
    public SpellBuff_MM7[] partyBuffs = Stream.generate(SpellBuff_MM7::new).limit(20).toArray(SpellBuff_MM7[]::new);
    public Character_MM7[] characters = Stream.generate(Character_MM7::new).limit(4).toArray(Character_MM7[]::new);
    public NPCData_MM7[] hirelings = Stream.generate(NPCData_MM7::new).limit(2).toArray(NPCData_MM7[]::new);
    public Item_MM7 pickedItem = new Item_MM7();
    public int flags;
    public Item_MM7[] standartItemsInShop0 = Stream.generate(Item_MM7::new).limit(12).toArray(Item_MM7[]::new);
    public Item_MM7[][] standartItemsInShops = Stream.generate(
            () -> Stream.generate(Item_MM7::new).limit(12).toArray(Item_MM7[]::new))
            .limit(52).toArray(Item_MM7[][]::new);
    public Item_MM7[] specialItemsInShop0 = Stream.generate(Item_MM7::new).limit(12).toArray(Item_MM7[]::new);
    public Item_MM7[][] specialItemsInShops = Stream.generate(
            () -> Stream.generate(Item_MM7::new).limit(12).toArray(Item_MM7[]::new))
            .limit(52).toArray(Item_MM7[][]::new);
    public Item_MM7[][] spellBooksInGuilds = Stream.generate(
            () -> Stream.generate(Item_MM7::new).limit(12).toArray(Item_MM7[]::new))
            .limit(32).toArray(Item_MM7[][]::new);
    public byte[] field_1605C = new byte[24];
    public byte[] hireling1Name = new byte[100]; // 1st hireling name as displayed in-game.
    public byte[] hireling2Name = new byte[100]; // 2nd hireling name as displayed in-game.
    public int armageddonTimer;
    public int armageddonDamage;
    public int[] turnBasedPlayerRecoveryTimes = new int[4];
    public int inTheShopFlag0; // Unused flag for HOUSE_INVALID.
    public int[] inTheShopFlags = new int[52];
    public int fine;
    // Not sure why torchlight color is even stored in savegames in vanilla. Testing it on old savegames, it seems
    // it's always set to zero. But maybe savegames made in hardware mode differ from ones made in software mode,
    // and hardware mode actually sets torchlight color? Not sure how to check.
    // Anyway, reading torchlight color from a savegame makes very little sense, so we don't.
    public float[] torchLightColorRgbUnused = new float[3];

    public static Party_MM7 read(BinaryReader reader) {
        Party_MM7 result = new Party_MM7();
        result.field_0 = reader.i32();
        result.partyHeight = reader.i32();
        result.defaultPartyHeight = reader.i32();
        result.eyeLevel = reader.i32();
        result.defaultEyeLevel = reader.i32();
        result.radius = reader.i32();
        result.yawGranularity = reader.i32();
        result.walkSpeed = reader.i32();
        result.yawRotationSpeed = reader.i32();
        result.jumpStrength = reader.i32();
        result.field_28 = reader.i32();
        result.timePlayed = reader.i64();
        result.lastRegenerationTime = reader.i64();
        result.partyTimes = PartyTimeStruct_MM7.read(reader);
        result.position = reader.vec3i();
        result.viewYaw = reader.i32();
        result.viewPitch = reader.i32();
        result.prevPosition = reader.vec3i();
        result.viewPrevYaw = reader.i32();
        result.viewPrevPitch = reader.i32();
        result.prevEyeLevel = reader.i32();
        result.field_6E0 = reader.i32();
        result.field_6E4 = reader.i32();
        result.fallSpeed = reader.i32();
        result.field_6EC = reader.i32();
        result.savedFlightZ = reader.i32();
        result.floorFaceIdUnused = reader.i32();
        result.walkSoundTimerUnused = reader.i32();
        result.waterLavaTimer = reader.i32();
        result.fallStartZ = reader.i32();
        result.flying = reader.i32();
        result.field_708 = reader.i8();
        result.hirelingScrollPosition = reader.u8();
        result.field_70A = reader.i8();
        result.field_70B = reader.i8();
        result.currentYear = reader.i32();
        result.currentMonth = reader.i32();
        result.currentMonthWeek = reader.i32();
        result.currentDayOfMonth = reader.i32();
        result.currentHour = reader.i32();
        result.currentMinute = reader.i32();
        result.currentTimeSecond = reader.i32();
        result.numFoodRations = reader.u32();
        result.field_72C = reader.i32();
        result.field_730 = reader.i32();
        result.numGold = reader.u32();
        result.numGoldInBank = reader.u32();
        result.numDeaths = reader.u32();
        result.field_740 = reader.i32();
        result.numPrisonTerms = reader.i32();
        result.numBountiesCollected = reader.u32();
        result.field_74C = reader.i32();
        result.monsterIdForHunting = reader.i16Array(5);
        result.monsterForHuntingKilled = reader.i16Array(5);
        result.daysPlayedWithoutRest = reader.u8();
        result.questBits = reader.u8Array(64);
        for (int i = 0; i < 13; i++)
            result.arcomageWins[i] = reader.bool();
        for (int i = 0; i < 3; i++)
            result.arcomageWinsUnused[i] = reader.bool();
        result.field_7B5_in_arena_quest = reader.i8();
        result.numArenaWins = reader.u8Array(4);
        for (int i = 0; i < 29; i++)
            result.isArtifactGenerated[i] = reader.bool();
        result.field_7d7 = reader.bytes(39);
        result.autonoteBits = reader.u8Array(26);
        result.field_818 = reader.bytes(60);
        result.randomNumbersUnused = reader.bytes(32);
        result.numArcomageWins = reader.i32();
        result.numArcomageLoses = reader.i32();
        result.turnBasedModeOn = reader.i32();
        result.field_880 = reader.i32();
        result.flags2 = reader.i32();
        result.alignment = reader.i32();
        reader.array(result.partyBuffs, SpellBuff_MM7::read);
        reader.array(result.characters, Character_MM7::read);
        reader.array(result.hirelings, NPCData_MM7::read);
        result.pickedItem = Item_MM7.read(reader);
        result.flags = reader.i32();
        reader.array(result.standartItemsInShop0, Item_MM7::read);
        for (int i = 0; i < 52; i++)
            reader.array(result.standartItemsInShops[i], Item_MM7::read);
        reader.array(result.specialItemsInShop0, Item_MM7::read);
        for (int i = 0; i < 52; i++)
            reader.array(result.specialItemsInShops[i], Item_MM7::read);
        for (int i = 0; i < 32; i++)
            reader.array(result.spellBooksInGuilds[i], Item_MM7::read);
        result.field_1605C = reader.bytes(24);
        result.hireling1Name = reader.bytes(100);
        result.hireling2Name = reader.bytes(100);
        result.armageddonTimer = reader.i32();
        result.armageddonDamage = reader.i32();
        result.turnBasedPlayerRecoveryTimes = reader.i32Array(4);
        result.inTheShopFlag0 = reader.i32();
        result.inTheShopFlags = reader.i32Array(52);
        result.fine = reader.i32();
        result.torchLightColorRgbUnused = reader.f32Array(3);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(field_0);
        writer.i32(partyHeight);
        writer.i32(defaultPartyHeight);
        writer.i32(eyeLevel);
        writer.i32(defaultEyeLevel);
        writer.i32(radius);
        writer.i32(yawGranularity);
        writer.i32(walkSpeed);
        writer.i32(yawRotationSpeed);
        writer.i32(jumpStrength);
        writer.i32(field_28);
        writer.i64(timePlayed);
        writer.i64(lastRegenerationTime);
        partyTimes.write(writer);
        writer.vec3i(position);
        writer.i32(viewYaw);
        writer.i32(viewPitch);
        writer.vec3i(prevPosition);
        writer.i32(viewPrevYaw);
        writer.i32(viewPrevPitch);
        writer.i32(prevEyeLevel);
        writer.i32(field_6E0);
        writer.i32(field_6E4);
        writer.i32(fallSpeed);
        writer.i32(field_6EC);
        writer.i32(savedFlightZ);
        writer.i32(floorFaceIdUnused);
        writer.i32(walkSoundTimerUnused);
        writer.i32(waterLavaTimer);
        writer.i32(fallStartZ);
        writer.i32(flying);
        writer.i8(field_708);
        writer.u8(hirelingScrollPosition);
        writer.i8(field_70A);
        writer.i8(field_70B);
        writer.i32(currentYear);
        writer.i32(currentMonth);
        writer.i32(currentMonthWeek);
        writer.i32(currentDayOfMonth);
        writer.i32(currentHour);
        writer.i32(currentMinute);
        writer.i32(currentTimeSecond);
        writer.u32(numFoodRations);
        writer.i32(field_72C);
        writer.i32(field_730);
        writer.u32(numGold);
        writer.u32(numGoldInBank);
        writer.u32(numDeaths);
        writer.i32(field_740);
        writer.i32(numPrisonTerms);
        writer.u32(numBountiesCollected);
        writer.i32(field_74C);
        assert monsterIdForHunting.length == 5;
        writer.i16Array(monsterIdForHunting);
        assert monsterForHuntingKilled.length == 5;
        writer.i16Array(monsterForHuntingKilled);
        writer.u8(daysPlayedWithoutRest);
        assert questBits.length == 64;
        writer.u8Array(questBits);
        assert arcomageWins.length == 13;
        for (boolean element : arcomageWins)
            writer.bool(element);
        assert arcomageWinsUnused.length == 3;
        for (boolean element : arcomageWinsUnused)
            writer.bool(element);
        writer.i8(field_7B5_in_arena_quest);
        assert numArenaWins.length == 4;
        writer.u8Array(numArenaWins);
        assert isArtifactGenerated.length == 29;
        for (boolean element : isArtifactGenerated)
            writer.bool(element);
        assert field_7d7.length == 39;
        writer.bytes(field_7d7);
        assert autonoteBits.length == 26;
        writer.u8Array(autonoteBits);
        assert field_818.length == 60;
        writer.bytes(field_818);
        assert randomNumbersUnused.length == 32;
        writer.bytes(randomNumbersUnused);
        writer.i32(numArcomageWins);
        writer.i32(numArcomageLoses);
        writer.i32(turnBasedModeOn);
        writer.i32(field_880);
        writer.i32(flags2);
        writer.i32(alignment);
        assert partyBuffs.length == 20;
        writer.elements(partyBuffs);
        assert characters.length == 4;
        writer.elements(characters);
        assert hirelings.length == 2;
        writer.elements(hirelings);
        pickedItem.write(writer);
        writer.i32(flags);
        assert standartItemsInShop0.length == 12;
        writer.elements(standartItemsInShop0);
        assert standartItemsInShops.length == 52;
        for (Item_MM7[] element : standartItemsInShops) {
            assert element.length == 12;
            writer.elements(element);
        }
        assert specialItemsInShop0.length == 12;
        writer.elements(specialItemsInShop0);
        assert specialItemsInShops.length == 52;
        for (Item_MM7[] element : specialItemsInShops) {
            assert element.length == 12;
            writer.elements(element);
        }
        assert spellBooksInGuilds.length == 32;
        for (Item_MM7[] element : spellBooksInGuilds) {
            assert element.length == 12;
            writer.elements(element);
        }
        assert field_1605C.length == 24;
        writer.bytes(field_1605C);
        assert hireling1Name.length == 100;
        writer.bytes(hireling1Name);
        assert hireling2Name.length == 100;
        writer.bytes(hireling2Name);
        writer.i32(armageddonTimer);
        writer.i32(armageddonDamage);
        assert turnBasedPlayerRecoveryTimes.length == 4;
        writer.i32Array(turnBasedPlayerRecoveryTimes);
        writer.i32(inTheShopFlag0);
        assert inTheShopFlags.length == 52;
        writer.i32Array(inTheShopFlags);
        writer.i32(fine);
        assert torchLightColorRgbUnused.length == 3;
        writer.f32Array(torchLightColorRgbUnused);
    }
}
