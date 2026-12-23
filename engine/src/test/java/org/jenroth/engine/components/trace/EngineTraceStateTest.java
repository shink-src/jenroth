package org.jenroth.engine.components.trace;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_ACCURACY;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_ENDURANCE;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_INTELLIGENCE;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_LUCK;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_MIGHT;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_PERSONALITY;
import static org.jenroth.engine.objects.Attribute.ATTRIBUTE_SPEED;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.trace.EventTraceCharacterState;
import org.jenroth.core.trace.EventTraceGameState;
import org.jenroth.engine.Engine;
import org.jenroth.engine.MapId;
import org.jenroth.engine.Party;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.utility.OeException;

public class EngineTraceStateTest {
    private static EventTraceGameState state(int hp, String... backpack) {
        EventTraceCharacterState character = new EventTraceCharacterState();
        character.hp = hp;
        character.backpack.addAll(List.of(backpack));

        EventTraceGameState result = new EventTraceGameState();
        result.locationName = "out01.odm";
        result.partyPosition = new Vec3i(1, 2, 3);
        result.characters.add(character);
        return result;
    }

    private static String mismatch(EventTraceGameState expected, EventTraceGameState actual) {
        return assertThrows(OeException.class,
                () -> EngineTracePlayer.compareState("t.json", expected, actual, "end")).getMessage();
    }

    @Test
    public void stateMismatchesAreReported() {
        assertDoesNotThrow(
                () -> EngineTracePlayer.compareState("t.json", state(10, "Sword"), state(10, "Sword"), "end"));

        assertEquals("Unexpected hp of character #0 at the end of trace 't.json': expected 10, got 9",
                mismatch(state(10), state(9)));
        assertEquals("Unexpected item in position 0 in backpack of character #0 at the end of trace 't.json': "
                + "expected 'Sword', got 'Axe'", mismatch(state(10, "Sword"), state(10, "Axe")));

        EventTraceGameState moved = state(10);
        moved.partyPosition = new Vec3i(1, 2, 4);
        assertEquals("Unexpected party position at the end of trace 't.json': expected (1, 2, 3), got (1, 2, 4)",
                mismatch(state(10), moved));
    }

    @Test
    public void gameStateDescribesThePartyAndTheMap() {
        Party previousParty = Party.pParty;
        MapTable previousMapTable = MapTable.pMapTable;
        Engine previousEngine = Engine.engine;
        try {
            MapTable.pMapTable = new MapTable();
            MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).fileName = "Out01.ODM";
            Engine.engine = new Engine(new GameConfig());
            Engine.engine._currentLoadedMapId = MapId.MAP_EMERALD_ISLAND;
            Party.pParty = new Party();
            Party.pParty.pos = new Vec3f(1.5f, -2.5f, 3);
            for (int i = 0; i < 4; i++) {
                Party.pParty.pCharacters[i] = new OeCharacter() {
                    @Override
                    public int getActualStat(Attribute stat) {
                        return 100 + stat.ordinal();
                    }
                };
            }
            Party.pParty.pCharacters[3].health = 12;
            Party.pParty.pCharacters[3].mana = 34;

            EventTraceGameState state = EngineTraceStateAccessor.makeGameState();

            assertEquals("out01.odm", state.locationName);
            assertEquals(Party.pParty.pos.toInt(), state.partyPosition);
            assertEquals(4, state.characters.size());
            EventTraceCharacterState character = state.characters.get(3);
            assertEquals(List.of(12, 34), List.of(character.hp, character.mp));
            assertEquals(
                    Stream.of(ATTRIBUTE_MIGHT, ATTRIBUTE_INTELLIGENCE, ATTRIBUTE_PERSONALITY, ATTRIBUTE_ENDURANCE,
                            ATTRIBUTE_ACCURACY, ATTRIBUTE_SPEED, ATTRIBUTE_LUCK).map(stat -> 100 + stat.ordinal()).toList(),
                    List.of(character.might, character.intelligence, character.personality, character.endurance,
                            character.accuracy, character.speed, character.luck));
            assertEquals(List.of(), character.equipment);
            assertEquals(List.of(), character.backpack);
        } finally {
            Party.pParty = previousParty;
            MapTable.pMapTable = previousMapTable;
            Engine.engine = previousEngine;
        }
    }

    @Test
    public void traceSettingsAreRecordedAndRestored() {
        GameConfig config = new GameConfig();
        config.gameplay.Gravity.setValue(7);
        config.settings.MusicLevel.setValue(5);
        ConfigPatch patch = EngineTraceStateAccessor.prepareForRecording(config);
        assertEquals(1000 / config.debug.TraceFrameTimeMs.value(), config.graphics.FPSLimit.value());

        GameConfig other = new GameConfig();
        other.gameplay.QuickSavesCount.setValue(1);
        other.window.MouseGrab.setValue(true);
        int[] volumeUpdates = {0};
        AudioPlayer previous = AudioPlayer.pAudioPlayer;
        AudioPlayer.pAudioPlayer = new AudioPlayer() {
            @Override
            public void updateVolumeFromConfig() {
                volumeUpdates[0]++;
            }
        };
        try {
            EngineTraceStateAccessor.prepareForPlayback(other, patch);
        } finally {
            AudioPlayer.pAudioPlayer = previous;
        }

        assertEquals(1, volumeUpdates[0]);
        assertEquals(7, other.gameplay.Gravity.value());
        assertEquals(1, other.settings.MusicLevel.value()); // Volume settings aren't taken from the trace.
        assertEquals(1, other.gameplay.QuickSavesCount.value()); // Kept, not reset to the default.
        assertFalse(other.window.MouseGrab.value());
    }
}
