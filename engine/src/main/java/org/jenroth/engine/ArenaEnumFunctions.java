package org.jenroth.engine;

import org.jenroth.engine.data.AwardId;
import org.jenroth.gui.DialogueId;

public final class ArenaEnumFunctions {
    private ArenaEnumFunctions() {
    }

    public static ArenaLevel arenaLevelForDialogue(DialogueId dialogueId) {
        return switch (dialogueId) {
            case DIALOGUE_ARENA_SELECT_PAGE -> ArenaLevel.ARENA_LEVEL_PAGE;
            case DIALOGUE_ARENA_SELECT_SQUIRE -> ArenaLevel.ARENA_LEVEL_SQUIRE;
            case DIALOGUE_ARENA_SELECT_KNIGHT -> ArenaLevel.ARENA_LEVEL_KNIGHT;
            case DIALOGUE_ARENA_SELECT_LORD -> ArenaLevel.ARENA_LEVEL_LORD;
            default -> {
                assert false;
                yield ArenaLevel.ARENA_LEVEL_PAGE;
            }
        };
    }

    public static DialogueId dialogueForArenaLevel(ArenaLevel level) {
        return switch (level) {
            case ARENA_LEVEL_PAGE -> DialogueId.DIALOGUE_ARENA_SELECT_PAGE;
            case ARENA_LEVEL_SQUIRE -> DialogueId.DIALOGUE_ARENA_SELECT_SQUIRE;
            case ARENA_LEVEL_KNIGHT -> DialogueId.DIALOGUE_ARENA_SELECT_KNIGHT;
            case ARENA_LEVEL_LORD -> DialogueId.DIALOGUE_ARENA_SELECT_LORD;
            default -> {
                assert false;
                yield DialogueId.DIALOGUE_ARENA_SELECT_PAGE;
            }
        };
    }

    public static AwardId awardForArenaLevel(ArenaLevel level) {
        return switch (level) {
            case ARENA_LEVEL_PAGE -> AwardId.AWARD_ARENA_PAGE_WINS;
            case ARENA_LEVEL_SQUIRE -> AwardId.AWARD_ARENA_SQUIRE_WINS;
            case ARENA_LEVEL_KNIGHT -> AwardId.AWARD_ARENA_KNIGHT_WINS;
            case ARENA_LEVEL_LORD -> AwardId.AWARD_ARENA_LORD_WINS;
            default -> {
                assert false;
                yield AwardId.AWARD_ARENA_PAGE_WINS;
            }
        };
    }

    public static float monsterLevelMultiplierForArenaLevel(ArenaLevel level) {
        return switch (level) {
            case ARENA_LEVEL_PAGE -> 1.0f;
            case ARENA_LEVEL_SQUIRE -> 1.5f;
            case ARENA_LEVEL_KNIGHT -> 2.0f;
            case ARENA_LEVEL_LORD -> 2.0f;
            default -> {
                assert false;
                yield 1.0f;
            }
        };
    }
}
