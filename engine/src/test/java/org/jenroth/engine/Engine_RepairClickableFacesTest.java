package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.evt.EvtProgram;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.FaceAttribute;

class Engine_RepairClickableFacesTest {
    private static BLVFace face(int eventId, FaceAttribute... attributes) {
        BLVFace face = new BLVFace();
        face.eventId = eventId;
        for (FaceAttribute attribute : attributes)
            face.attributes = face.attributes.with(attribute);
        return face;
    }

    private static List<Boolean> clickable(List<BLVFace> faces) {
        return faces.stream().map(face -> face.attributes.has(FaceAttribute.FACE_CLICKABLE)).toList();
    }

    @Test
    void facesOfTriggeredEventsStayUnclickable() {
        // Every event is interactive here, so only the face attributes decide.
        EvtProgram events = new EvtProgram() {
            @Override
            public boolean isInteractive(int eventId) {
                return true;
            }
        };
        List<BLVFace> faces = Stream.of(
                face(1), // Plain face with an event.
                face(2, FaceAttribute.FACE_PRESSURE_PLATE),
                face(2), // Same event as the plate.
                face(3, FaceAttribute.FACE_TriggerByObject),
                face(3, FaceAttribute.FACE_CLICKABLE),
                face(3), // Triggered, but another face of the event is clickable.
                face(0)).toList();

        Engine.repairClickableFaces(faces, events);

        assertEquals(List.of(true, false, false, false, true, true, false), clickable(faces));
    }
}
