package org.jenroth.engine.data;

import org.jenroth.engine.MapTreasureLevel;

public final class MapData {
    public String name = ""; // Display name, e.g. "The Tularean Forest".
    public String fileName = ""; // E.g. "out02.odm".
    public long numResets = 0; // Unused, always 0. Actual number of respawns is stored in `LocationInfo`.
    public long firstVisitedAt = 0; // Unused, always 0.
    public long respawnIntervalDays = 0;
    public int alertDays = 0; // Unused, always 7.
    public int baseStealingFine = 0; // Base fine for stealing, actual base fine will be 100x this number in gold.
    // Difficulty level for perceptions checks, perception roll should be at least 2x this number to succeed.
    public int perceptionDifficulty = 0;
    public byte field_2C = 0;
    public byte disarmDifficulty = 0; // Disarm trap roll should be at least 2x this number to succeed.
    public byte trapDamageD20DiceCount = 0; // Traps will deal this number d20 total damage.
    public MapTreasureLevel mapTreasureLevel = MapTreasureLevel.MAP_TREASURE_LEVEL_1;
    public byte encounterChance = 0; // In [0, 100], chance for an encounter when resting.
    // Chances add up to 100 or are all 0, except in MM6's Frozen Highlands, where they add up to 80.
    public final MapEncounter[] encounters = {new MapEncounter(), new MapEncounter(), new MapEncounter()};
    public byte field_3D = 0;
    public byte field_3E = 0;
    public byte field_3F = 0;
    public MusicId musicId = MusicId.MUSIC_INVALID;
    public int uEAXEnv = 0; // TODO(captainurist): EAX audio reverb preset (0-26), wire up to the audio backend.
    public byte field_42 = 0;
    public byte field_43 = 0;
}
