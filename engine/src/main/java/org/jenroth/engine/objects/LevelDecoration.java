package org.jenroth.engine.objects;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.testPartyQuestBit;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.QuestBit.*;
import static org.jenroth.engine.data.DecorationId.*;

import java.util.ArrayList;
import java.util.Arrays;

import org.jenroth.engine.Party;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;

public class LevelDecoration {
    public static ArrayList<LevelDecoration> pLevelDecorations = new ArrayList<>();
    public static ArrayList<Integer> decorationsWithSound = new ArrayList<>();

    public DecorationId uDecorationDescID = DECORATION_NULL;
    public Flags<LevelDecorationFlag> uFlags = Flags.none();
    public Vec3f vPosition = new Vec3f();
    public int _yawAngle = 0; // Only used for party spawn points, see `MapStartPoint`.
    public int uCog = 0;
    public int uEventID = 0;
    public int uTriggerRange = 0;
    public short eventVarId = 0;

    //----- (004583B0) --------------------------------------------------------
    public LevelDecoration() {}

    //----- (00450929) --------------------------------------------------------
    public int getGlobalEvent() {
        return switch (uDecorationDescID) {
            case DECORATION_TRASH_HEAP_4 -> 16; // dec01 "Trash Pile"
            case DECORATION_CAMPFIRE_5 -> 32; // dec02 "Campfire"
            case DECORATION_CAULDRON_6 -> 12 + EngineRandom.grng.random(4); // dec03 "Cauldron"
            case DECORATION_FRUIT_BOWL_11 -> 34; // dec08 "Fruit plate"
            case DECORATION_TRASH_HEAP_13 -> 17; // dec10 "Trash Pile"
            case DECORATION_DIRT_14 -> 18; // dec11 "Filth"
            case DECORATION_CASK_24 -> 36; // dec21 "Keg"
            case DECORATION_BARREL_34 -> 4 + EngineRandom.grng.random(6); // dec32 "Barrel"
            case DECORATION_FIRE_184 -> 33; // dec24 "Campfire"
            case DECORATION_MUSHROOM_187, // dec88 "Mushroom"
                 DECORATION_MUSHROOM_190 -> 37; // dec91 "Mushroom"
            case DECORATION_BEACON_FIRE_206 -> 162 + EngineRandom.grng.random(7); // dec60
            case DECORATION_BEACON_FIRE_207 -> 169 + EngineRandom.grng.random(7); // dec61
            case DECORATION_BEACON_FIRE_208 -> 176 + EngineRandom.grng.random(7); // dec62
            case DECORATION_BEACON_FIRE_209 -> 183 + EngineRandom.grng.random(7); // dec63
            case DECORATION_MAGIC_PEDASTAL_210 -> 150; // dec64 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_211 -> 151; // dec65 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_212 -> 152; // dec66 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_213 -> 153; // dec67 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_214 -> 154; // dec68 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_215 -> 155; // dec69 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_216 -> 156; // dec70 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_217 -> 157; // dec71 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_218 -> 158; // dec72 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_219 -> 159; // dec73 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_220 -> 160; // dec74 "Magic pedestal"
            case DECORATION_MAGIC_PEDASTAL_221 -> 161; // dec75 "Magic pedestal"
            default -> 0;
        };
    }

    //----- (0047A825) --------------------------------------------------------
    public boolean isObeliskChestActive() {
        QuestBit[] aObeliskQuests = {
            QBIT_OBELISK_IN_HARMONDALE_FOUND,
            QBIT_OBELISK_IN_ERATHIA_FOUND,
            QBIT_OBELISK_IN_TULAREAN_FOREST_FOUND,
            QBIT_OBELISK_IN_DEYJA_FOUND,
            QBIT_OBELISK_IN_BRACADA_DESERT_FOUND,
            QBIT_OBELISK_IN_CELESTE_FOUND,
            QBIT_OBELISK_IN_THE_PIT_FOUND,
            QBIT_OBELISK_IN_EVENMORN_ISLAND_FOUND,
            QBIT_OBELISK_IN_MOUNT_NIGHON_FOUND,
            QBIT_OBELISK_IN_BARROW_DOWNS_FOUND,
            QBIT_OBELISK_IN_LAND_OF_THE_GIANTS_FOUND,
            QBIT_OBELISK_IN_TATALIA_FOUND,
            QBIT_OBELISK_IN_AVLEE_FOUND,
            QBIT_OBELISK_IN_STONE_CITY_FOUND
        };

        if (pParty.uCurrentHour == 0
                && !testPartyQuestBit(QBIT_OBELISK_TREASURE_FOUND)
                && Arrays.stream(aObeliskQuests).allMatch(Party::testPartyQuestBit)) {
            uFlags = uFlags.without(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
            return true;
        }

        uFlags = uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
        return false;
    }

    //----- (0044C2F4) --------------------------------------------------------
    public boolean isInteractive() {
        switch (uDecorationDescID) {
            case DECORATION_TRASH_HEAP_4, // trash pile
                 DECORATION_CAMPFIRE_5, // campfire
                 DECORATION_CAULDRON_6, // cauldron
                 DECORATION_FRUIT_BOWL_11, // fruit plate
                 DECORATION_TRASH_HEAP_13, // trash pile
                 DECORATION_DIRT_14, // dirt
                 DECORATION_CASK_24, // keg
                 DECORATION_BARREL_34, // barrel
                 DECORATION_FIRE_184, // fire
                 DECORATION_MUSHROOM_187, // mushroom
                 DECORATION_MUSHROOM_190 -> { // mushroom
                return true;
            }
            default -> {}
        }

        if (uDecorationDescID.compareTo(DECORATION_BEACON_FIRE_206) >= 0
                && uDecorationDescID.compareTo(DECORATION_BEACON_FIRE_209) <= 0) // lighthouse fire
            return true;
        if (uDecorationDescID.compareTo(DECORATION_MAGIC_PEDASTAL_210) >= 0
                && uDecorationDescID.compareTo(DECORATION_MAGIC_PEDASTAL_221) <= 0) // magic pedestal
            return true;

        return false;
    }

    public static void respawnGlobalDecorations() {
        Arrays.fill(engine._persistentVariables.decorVars, (byte) 0);

        int decorEventIdx = 0;
        for (int i = 0; i < pLevelDecorations.size(); ++i) {
            LevelDecoration decor = pLevelDecorations.get(i);

            if (decor.uEventID == 0) {
                if (decor.isInteractive()) {
                    // Each such decoration gets one byte of decorVars to remember its event in, and only 124 of the 125
                    // bytes are ever handed out. Indoor and Outdoor walk the same decorations and repeat this bound.
                    // TODO(captainurist): find out what the last byte is held back for, then name this bound.
                    if (decorEventIdx < 124) {
                        decor.eventVarId = (short) decorEventIdx;
                        engine._persistentVariables.decorVars[decorEventIdx++] = (byte) decor.getGlobalEvent();
                    }
                }
            }
        }
    }
}
