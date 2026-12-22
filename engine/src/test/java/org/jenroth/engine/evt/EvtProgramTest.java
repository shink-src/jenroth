package org.jenroth.engine.evt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Add;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ChangeDoorState;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Compare;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Exit;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_LocationName;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_MouseOver;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OpenChest;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SpeakInHouse;
import static org.jenroth.engine.tables.HouseTable.houseTable;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseId;

class EvtProgramTest {
    private static EvtInstruction makeInstruction(EvtOpcode opcode, int step) {
        EvtInstruction result = new EvtInstruction(opcode);
        result.step = step;
        return result;
    }

    @Test
    void Hints() {
        // A MouseOver should become the hint of its event and stay out of its instructions. An event that has a hint
        // and then exits, or has nothing else, should only show the hint.
        EvtProgram program = new EvtProgram();
        program.add(1, new EvtInstruction(EVENT_MouseOver));
        program.add(1, new EvtInstruction(EVENT_Exit));
        program.add(2, new EvtInstruction(EVENT_MouseOver));
        program.add(2, new EvtInstruction(EVENT_OpenChest));
        program.add(3, new EvtInstruction(EVENT_MouseOver));
        program.add(4, new EvtInstruction(EVENT_Exit));

        assertEquals(1, program.function(1).size());
        assertEquals(EVENT_Exit, program.function(1).get(0).opcode);
        assertTrue(program.isHintOnly(1));
        assertFalse(program.isHintOnly(2)); // Opens a chest too.
        assertTrue(program.function(3).isEmpty());
        assertTrue(program.isHintOnly(3));
        assertFalse(program.isHintOnly(4)); // Has no hint.
    }

    @Test
    void LocationName() {
        // A LocationName should be dropped, so an event made of a hint, a LocationName and an Exit only shows the hint.
        EvtProgram program = new EvtProgram();
        program.add(1, new EvtInstruction(EVENT_MouseOver));
        program.add(1, new EvtInstruction(EVENT_LocationName));
        program.add(1, new EvtInstruction(EVENT_Exit));

        assertEquals(1, program.function(1).size());
        assertEquals(EVENT_Exit, program.function(1).get(0).opcode);
        assertTrue(program.isHintOnly(1));
    }

    @Test
    void StepOrder() {
        // Instructions should be kept in step order, so an event whose Exit at step 0 comes after its step 1 should
        // only show its hint.
        EvtProgram program = new EvtProgram();
        program.add(1, makeInstruction(EVENT_MouseOver, 1));
        program.add(1, makeInstruction(EVENT_Add, 1));
        program.add(1, makeInstruction(EVENT_Exit, 0));

        assertEquals(2, program.function(1).size());
        assertEquals(EVENT_Exit, program.function(1).get(0).opcode);
        assertEquals(EVENT_Add, program.function(1).get(1).opcode);
        assertTrue(program.isHintOnly(1));
        assertFalse(program.isInteractive(1));
    }

    @Test
    void RepeatedStep() {
        // Instructions that share a step should keep the order they were added in, so a lookup by step finds the first.
        EvtProgram program = new EvtProgram();
        program.add(1, makeInstruction(EVENT_ChangeDoorState, 0));
        program.add(1, makeInstruction(EVENT_Compare, 0));
        program.add(1, makeInstruction(EVENT_Exit, 1));

        assertEquals(EVENT_ChangeDoorState, program.instruction(1, 0).opcode);
    }

    @Test
    void HintText() {
        // The hint is the level string of the MouseOver, or the name of the house the event enters.
        EvtDeps savedDeps = Processor.deps;
        HouseData house = houseTable.get(new HouseId(2));
        String savedName = house.name;
        Processor.deps = new FakeEvtDeps();
        house.name = "The Knight's Blade";

        EvtInstruction hint = makeInstruction(EVENT_MouseOver, 0);
        hint.data.text_id = 7;
        EvtInstruction speak = makeInstruction(EVENT_SpeakInHouse, 0);
        speak.data.house_id = new HouseId(2);
        EvtProgram program = new EvtProgram();
        program.add(1, hint);
        program.add(2, hint);
        program.add(2, speak);

        try {
            assertEquals("string 7", program.hint(1));
            assertEquals("The Knight's Blade", program.hint(2));
            assertEquals("", program.hint(3));
        } finally {
            Processor.deps = savedDeps;
            house.name = savedName;
        }
    }

    @Test
    void NoStepZero() {
        // A click starts an event at step 0, so an event with nothing there should neither be interactive nor do more
        // than show its hint.
        EvtProgram program = new EvtProgram();
        program.add(1, makeInstruction(EVENT_MouseOver, 1));
        program.add(1, makeInstruction(EVENT_Add, 1));

        assertTrue(program.isHintOnly(1));
        assertFalse(program.isInteractive(1));
    }
}
