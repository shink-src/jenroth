package org.jenroth.engine;

import org.jenroth.engine.data.Tileset;

import static org.jenroth.engine.data.Tileset.TILESET_DIRT;
import static org.jenroth.engine.data.Tileset.TILESET_GRASS;
import static org.jenroth.engine.data.Tileset.TILESET_SNOW;

public final class Seasons {
    private Seasons() {}

    public static Tileset tilesetForSeason(Tileset tileset, int month) {
        switch (month) {
            case 11, 0, 1 -> { // winter
                return tileset == TILESET_GRASS ? TILESET_SNOW : tileset;
            }
            case 2, 3, 4, 8, 9, 10 -> { // spring and autumn
                return tileset == TILESET_GRASS ? TILESET_DIRT : tileset;
            }
            case 5, 6, 7 -> { // summer
                return tileset;
            }
            default -> {
                assert false;
                return tileset;
            }
        }
    }

    public static int spriteIdForSeason(int spriteId, int month) {
        // 531 (tree60), 536 (tree65) and 537 (tree66) have no autumn or winter sprites.
        // 468 (bush02) grows on swamps, which are evergreen, so it keeps its sprite all year.
        return switch (month) {
            case 11, 0, 1 -> switch (spriteId) { // winter
                case 548, 547, 541, 539 -> 0; // flower10, flower09, flower03 and flower01 become the null sprite
                case 483, 486, 492 -> spriteId + 2; // tree01, tree04, tree10
                default -> spriteId;
            };
            case 2, 3, 4, 5, 6, 7 -> spriteId; // spring and summer
            case 8, 9, 10 -> switch (spriteId) { // autumn
                case 548, 547, 541, 539 -> 0; // flower10, flower09, flower03 and flower01 become the null sprite
                case 483, 486, 492 -> spriteId + 1; // tree01, tree04, tree10
                default -> spriteId;
            };
            default -> {
                assert false;
                yield spriteId;
            }
        };
    }
}
