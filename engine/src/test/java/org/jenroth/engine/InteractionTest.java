package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.IndoorLocation;
import org.jenroth.engine.graphics.LocationFunctions;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.gui.ScreenType;

public class InteractionTest {
    private final List<String> calls = new ArrayList<>();
    private ScreenType screenType = ScreenType.SCREEN_GAME;

    private final InteractionDeps deps = new InteractionDeps() {
        @Override
        public ScreenType currentScreenType() {
            return screenType;
        }

        @Override
        public void setStatusEvent(LstrId id, Object... args) {
            calls.add(id.name());
        }

        @Override
        public void statusNothingHere() {
            calls.add("nothingHere");
        }

        @Override
        public void runMapEvent(int eventId, Pid pid) {
            calls.add("map " + eventId);
        }

        @Override
        public void runGlobalEvent(int eventId, Pid pid) {
            calls.add("global " + eventId);
        }
    };

    private Engine oldEngine;
    private Party oldParty;
    private IndoorLocation oldIndoor;
    private LevelType oldLevelType;
    private ArrayList<LevelDecoration> oldDecorations;

    @BeforeEach
    public void setUp() {
        oldEngine = engine;
        oldParty = pParty;
        oldIndoor = pIndoor;
        oldLevelType = LocationFunctions.uCurrentlyLoadedLevelType;
        oldDecorations = pLevelDecorations;

        engine = new Engine(new GameConfig());
        pParty = new Party();
        pParty.setActiveCharacterIndex(0);
        pIndoor = new IndoorLocation();
        LocationFunctions.uCurrentlyLoadedLevelType = LevelType.LEVEL_INDOOR;
        pLevelDecorations = new ArrayList<>();
    }

    @AfterEach
    public void tearDown() {
        engine = oldEngine;
        pParty = oldParty;
        pIndoor = oldIndoor;
        LocationFunctions.uCurrentlyLoadedLevelType = oldLevelType;
        pLevelDecorations = oldDecorations;
    }

    private void interact(Pid pid) {
        Interaction.doInteractionWithTopmostZObject(pid, deps);
    }

    private static int addFace(int eventId, FaceAttribute... attributes) {
        BLVFace face = new BLVFace();
        face.eventId = eventId;
        for (FaceAttribute attribute : attributes)
            face.attributes = face.attributes.with(attribute);
        pIndoor.faces.add(face);
        return pIndoor.faces.size() - 1;
    }

    @Test
    public void testFaces() {
        int plain = addFace(5);
        int hint = addFace(6, FaceAttribute.FACE_CLICKABLE, FaceAttribute.FACE_EVENT_IS_HINT);
        int button = addFace(7, FaceAttribute.FACE_CLICKABLE);

        interact(Pid.face(plain));
        interact(Pid.face(hint));
        interact(Pid.face(button));
        pParty.setActiveCharacterIndex(-1);
        interact(Pid.face(button));

        assertEquals(List.of("nothingHere", "map 7", "LSTR_NOBODY_IS_IN_CONDITION"), calls);
    }

    @Test
    public void testDecorations() {
        LevelDecoration eventDecoration = new LevelDecoration();
        eventDecoration.uEventID = 12;
        LevelDecoration campfire = new LevelDecoration();
        campfire.uDecorationDescID = DecorationId.DECORATION_CAMPFIRE_5;
        campfire.eventVarId = 3;
        engine._persistentVariables.decorVars[3] = (byte) 200;
        pLevelDecorations.add(eventDecoration);
        pLevelDecorations.add(campfire);

        interact(Pid.decoration(0));
        interact(Pid.decoration(1));

        assertEquals(List.of("map 12", "global 580"), calls);
        assertTrue(eventDecoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_VISIBLE_ON_MAP));
    }

    @Test
    public void testOnlyWorksOnTheGameScreen() {
        int button = addFace(7, FaceAttribute.FACE_CLICKABLE);
        screenType = ScreenType.SCREEN_HOUSE;

        interact(Pid.face(button));

        assertEquals(List.of(), calls);
    }
}
