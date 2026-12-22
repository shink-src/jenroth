package org.jenroth.io;

import static org.jenroth.io.InputAction.*;
import static org.jenroth.io.InputActionTriggerMode.*;

import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;

public final class InputEnumFunctions {
    private static final IndexedArray<InputAction, InputActionTriggerMode> triggerModeByInputAction =
            IndexedArray.<InputAction, InputActionTriggerMode>builder(
                            Segment.of(INPUT_ACTION_FIRST_VALID, INPUT_ACTION_LAST_VALID))
                    .put(INPUT_ACTION_MOVE_FORWARD,         TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_MOVE_BACKWARDS,       TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_TURN_LEFT,            TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_TURN_RIGHT,           TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_ATTACK,               TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_QUICK_CAST,           TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_YELL,                 TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_JUMP,                 TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_TOGGLE_TURN_BASED,    TRIGGER_ONCE)
                    .put(INPUT_ACTION_INTERACT,             TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_OPEN_SPELLBOOK,       TRIGGER_ONCE)
                    .put(INPUT_ACTION_PASS,                 TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_NEXT_CHAR,            TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_OPEN_QUESTS,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_QUICK_REFERENCE, TRIGGER_ONCE)
                    .put(INPUT_ACTION_REST,                 TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_CALENDAR,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_AUTONOTES,       TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_MAP,             TRIGGER_ONCE)
                    .put(INPUT_ACTION_LOOK_UP,              TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_LOOK_DOWN,            TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_CENTER_VIEW,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_ZOOM_IN,              TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_ZOOM_OUT,             TRIGGER_WITH_KEYREPEAT)
                    .put(INPUT_ACTION_FLY_UP,               TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_FLY_DOWN,             TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_FLY_LAND,             TRIGGER_ONCE)
                    .put(INPUT_ACTION_TOGGLE_ALWAYS_RUN,    TRIGGER_ONCE)
                    .put(INPUT_ACTION_STRAFE_LEFT,          TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_STRAFE_RIGHT,         TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_QUICK_SAVE,           TRIGGER_ONCE)
                    .put(INPUT_ACTION_QUICK_LOAD,           TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_HISTORY,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_STATS,           TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_SKILLS,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_INVENTORY,       TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_AWARDS,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_NEW_GAME,             TRIGGER_ONCE)
                    .put(INPUT_ACTION_SAVE_GAME,            TRIGGER_ONCE)
                    .put(INPUT_ACTION_LOAD_GAME,            TRIGGER_ONCE)
                    .put(INPUT_ACTION_EXIT_GAME,            TRIGGER_ONCE)
                    .put(INPUT_ACTION_BACK_TO_GAME,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_CONTROLS,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_OPTIONS,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_SHOW_CREDITS,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_PARTY_CREATION_CLEAR, TRIGGER_ONCE)
                    .put(INPUT_ACTION_PARTY_CREATION_DONE,  TRIGGER_ONCE)
                    .put(INPUT_ACTION_PARTY_CREATION_DEC,   TRIGGER_ONCE)
                    .put(INPUT_ACTION_PARTY_CREATION_INC,   TRIGGER_ONCE)
                    .put(INPUT_ACTION_TRANSITION_YES,       TRIGGER_ONCE)
                    .put(INPUT_ACTION_TRANSITION_NO,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_REST_HEAL,            TRIGGER_ONCE)
                    .put(INPUT_ACTION_REST_WAIT_TILL_DAWN,  TRIGGER_ONCE)
                    .put(INPUT_ACTION_REST_WAIT_1_HOUR,     TRIGGER_ONCE)
                    .put(INPUT_ACTION_REST_WAIT_5_MINUTES,  TRIGGER_ONCE)
                    .put(INPUT_ACTION_TAKE_SCREENSHOT,      TRIGGER_ONCE)
                    .put(INPUT_ACTION_OPEN_CONSOLE,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_CHAR_1,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_CHAR_2,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_CHAR_3,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_CHAR_4,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_NPC_1,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_SELECT_NPC_2,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_DIALOG_UP,            TRIGGER_ONCE)
                    .put(INPUT_ACTION_DIALOG_DOWN,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_DIALOG_LEFT,          TRIGGER_ONCE)
                    .put(INPUT_ACTION_DIALOG_RIGHT,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_DIALOG_PRESS,         TRIGGER_ONCE)
                    .put(INPUT_ACTION_ESCAPE,               TRIGGER_ONCE)
                    .put(INPUT_ACTION_TOGGLE_MOUSE_LOOK,    TRIGGER_ONCE)
                    .put(INPUT_ACTION_TOGGLE_WINDOW_MODE,   TRIGGER_CONTINUOUSLY)
                    .put(INPUT_ACTION_ARCOMAGE_PLAY_CARD,   TRIGGER_ONCE)
                    .put(INPUT_ACTION_ARCOMAGE_DISCARD,     TRIGGER_ONCE)
                    .put(INPUT_ACTION_ARCOMAGE_LEFT,        TRIGGER_ONCE)
                    .put(INPUT_ACTION_ARCOMAGE_RIGHT,       TRIGGER_ONCE)
                    .build();

    private InputEnumFunctions() {
    }

    public static Segment<InputAction> allInputActions() {
        return Segment.of(INPUT_ACTION_FIRST_VALID, INPUT_ACTION_LAST_VALID);
    }

    public static Segment<InputAction> allConfigurableInputActions() {
        return Segment.of(INPUT_ACTION_FIRST_CONFIGURABLE, INPUT_ACTION_LAST_CONFIGURABLE);
    }

    public static String GetDisplayName(InputAction action) {
        return InputAction.SERIALIZER.trySerialize(action).orElse("-INVALID-ACTION-");
    }

    public static InputActionTriggerMode triggerModeForInputAction(InputAction action) {
        return triggerModeByInputAction.get(action);
    }
}
