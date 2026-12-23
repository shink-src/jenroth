package org.jenroth.engine.data;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

/**
 * Tile variants inside a single tile set.
 */
public enum TileVariant implements IntEnum {
    TILE_VARIANT_INVALID(-1),

    // Base tile variants. Only swamp has variants in MM7.
    TILE_VARIANT_BASE1(0),
    TILE_VARIANT_BASE2(1),
    TILE_VARIANT_BASE3(2),
    TILE_VARIANT_BASE4(3),

    // Special tile variants. Don't exist in MM7.
    TILE_VARIANT_SPECIAL1(4),
    TILE_VARIANT_SPECIAL2(5),
    TILE_VARIANT_SPECIAL3(6),
    TILE_VARIANT_SPECIAL4(7),
    TILE_VARIANT_SPECIAL5(8),
    TILE_VARIANT_SPECIAL6(9),
    TILE_VARIANT_SPECIAL7(10),
    TILE_VARIANT_SPECIAL8(11),

    // Road tile variants.
    TILE_VARIANT_ROAD_N_S_E_W(12), // Intersection.
    TILE_VARIANT_ROAD_N_S(13), // Straight road.
    TILE_VARIANT_ROAD_E_W(14),
    TILE_VARIANT_ROAD_N_E(15), // 90 deg turns.
    TILE_VARIANT_ROAD_N_W(16),
    TILE_VARIANT_ROAD_S_E(17),
    TILE_VARIANT_ROAD_S_W(18),
    TILE_VARIANT_ROAD_N_S_E(19), // T intersections.
    TILE_VARIANT_ROAD_N_S_W(20),
    TILE_VARIANT_ROAD_N_E_W(21),
    TILE_VARIANT_ROAD_S_E_W(22),
    TILE_VARIANT_ROAD_N(23), // Road ends.
    TILE_VARIANT_ROAD_S(24),
    TILE_VARIANT_ROAD_E(25),
    TILE_VARIANT_ROAD_W(26),
    TILE_VARIANT_ROAD_Y_N_S_E(27), // Y intersections with 135 deg turns.
    TILE_VARIANT_ROAD_Y_N_S_W(28),
    TILE_VARIANT_ROAD_Y_N_E_W(29),
    TILE_VARIANT_ROAD_Y_S_E_W(30),
    TILE_VARIANT_ROAD_D_N_E(31), // Diagonal roads.
    TILE_VARIANT_ROAD_D_N_W(32),
    TILE_VARIANT_ROAD_D_S_E(33),
    TILE_VARIANT_ROAD_D_S_W(34),

    // Transition tile variants follow, 46 total.

    // ?X?
    // ...
    // ...
    TILE_VARIANT_TRANSITION_N(35),
    TILE_VARIANT_TRANSITION_S(36),
    TILE_VARIANT_TRANSITION_E(37),
    TILE_VARIANT_TRANSITION_W(38),

    // ..X
    // ...
    // ...
    TILE_VARIANT_TRANSITION_NE(39),
    TILE_VARIANT_TRANSITION_NW(40),
    TILE_VARIANT_TRANSITION_SE(41),
    TILE_VARIANT_TRANSITION_SW(42),

    // ?X?
    // ..X
    // ..?
    TILE_VARIANT_TRANSITION_N_E(43),
    TILE_VARIANT_TRANSITION_N_W(44),
    TILE_VARIANT_TRANSITION_S_E(45),
    TILE_VARIANT_TRANSITION_S_W(46),

    // Doesn't exist in MM7 data:
    // ?X?
    // ...
    // ?X?
    TILE_VARIANT_TRANSITION_N_S(47),
    TILE_VARIANT_TRANSITION_E_W(48),

    // Doesn't exist in MM7 data:
    // ?X?
    // ..X
    // ?X?
    TILE_VARIANT_TRANSITION_N_S_E(49),
    TILE_VARIANT_TRANSITION_N_S_W(50),
    TILE_VARIANT_TRANSITION_N_E_W(51),
    TILE_VARIANT_TRANSITION_S_E_W(52),

    // Doesn't exist in MM7 data:
    // ?X?
    // X.X
    // ?X?
    TILE_VARIANT_TRANSITION_N_S_E_W(53),

    // Doesn't exist in MM7 data:
    // X.X
    // ...
    // ...
    TILE_VARIANT_TRANSITION_NE_NW(54),
    TILE_VARIANT_TRANSITION_NE_SE(55),
    TILE_VARIANT_TRANSITION_NW_SW(56),
    TILE_VARIANT_TRANSITION_SE_SW(57),

    // Doesn't exist in MM7 data:
    // ..X
    // ...
    // X..
    TILE_VARIANT_TRANSITION_NE_SW(58),
    TILE_VARIANT_TRANSITION_NW_SE(59),

    // Doesn't exist in MM7 data:
    // X.X
    // ...
    // ..X
    TILE_VARIANT_TRANSITION_NE_NW_SE(60),
    TILE_VARIANT_TRANSITION_NE_NW_SW(61),
    TILE_VARIANT_TRANSITION_NE_SE_SW(62),
    TILE_VARIANT_TRANSITION_NW_SE_SW(63),

    // Doesn't exist in MM7 data:
    // X.X
    // ...
    // X.X
    TILE_VARIANT_TRANSITION_NE_NW_SE_SW(64),

    // Doesn't exist in MM7 data:
    // ?X?
    // ...
    // X.X
    TILE_VARIANT_TRANSITION_N_SE_SW(65),
    TILE_VARIANT_TRANSITION_S_NE_NW(66),
    TILE_VARIANT_TRANSITION_E_NW_SW(67),
    TILE_VARIANT_TRANSITION_W_NE_SE(68),

    // Doesn't exist in MM7 data:
    // ?X?
    // ...
    // ..X
    TILE_VARIANT_TRANSITION_N_SE(69),
    TILE_VARIANT_TRANSITION_N_SW(70),
    TILE_VARIANT_TRANSITION_S_NE(71),
    TILE_VARIANT_TRANSITION_S_NW(72),
    TILE_VARIANT_TRANSITION_E_NW(73),
    TILE_VARIANT_TRANSITION_E_SW(74),
    TILE_VARIANT_TRANSITION_W_NE(75),
    TILE_VARIANT_TRANSITION_W_SE(76),

    // Doesn't exist in MM7 data:
    // ?X?
    // ..X
    // X.?
    TILE_VARIANT_TRANSITION_N_E_SW(77),
    TILE_VARIANT_TRANSITION_N_W_SE(78),
    TILE_VARIANT_TRANSITION_S_E_NW(79),
    TILE_VARIANT_TRANSITION_S_W_NE(80);

    public static final TileVariant TILE_VARIANT_FIRST_SPECIAL = TILE_VARIANT_SPECIAL1;
    public static final TileVariant TILE_VARIANT_LAST_SPECIAL = TILE_VARIANT_SPECIAL8;
    public static final TileVariant TILE_VARIANT_FIRST_TRANSITION = TILE_VARIANT_TRANSITION_N;
    public static final TileVariant TILE_VARIANT_LAST_TRANSITION = TILE_VARIANT_TRANSITION_S_W_NE;
    public static final TileVariant TILE_VARIANT_FIRST_GENERATED = TILE_VARIANT_TRANSITION_N_S;
    public static final TileVariant TILE_VARIANT_LAST_GENERATED = TILE_VARIANT_TRANSITION_S_W_NE;

    public static final EnumSerializer<TileVariant> SERIALIZER =
            EnumSerializer.builder(TileVariant.class, CASE_INSENSITIVE)
                .add(TILE_VARIANT_INVALID, "invalid")
                .add(TILE_VARIANT_BASE1, "base1")
                .add(TILE_VARIANT_BASE2, "base2")
                .add(TILE_VARIANT_BASE3, "base3")
                .add(TILE_VARIANT_BASE4, "base4")
                .add(TILE_VARIANT_SPECIAL1, "special1")
                .add(TILE_VARIANT_SPECIAL2, "special2")
                .add(TILE_VARIANT_SPECIAL3, "special3")
                .add(TILE_VARIANT_SPECIAL4, "special4")
                .add(TILE_VARIANT_SPECIAL5, "special5")
                .add(TILE_VARIANT_SPECIAL6, "special6")
                .add(TILE_VARIANT_SPECIAL7, "special7")
                .add(TILE_VARIANT_SPECIAL8, "special8")
                .add(TILE_VARIANT_ROAD_N_S_E_W, "road_n_s_e_w")
                .add(TILE_VARIANT_ROAD_N_S, "road_n_s")
                .add(TILE_VARIANT_ROAD_E_W, "road_e_w")
                .add(TILE_VARIANT_ROAD_N_E, "road_n_e")
                .add(TILE_VARIANT_ROAD_N_W, "road_n_w")
                .add(TILE_VARIANT_ROAD_S_E, "road_s_e")
                .add(TILE_VARIANT_ROAD_S_W, "road_s_w")
                .add(TILE_VARIANT_ROAD_N_S_E, "road_n_s_e")
                .add(TILE_VARIANT_ROAD_N_S_W, "road_n_s_w")
                .add(TILE_VARIANT_ROAD_N_E_W, "road_n_e_w")
                .add(TILE_VARIANT_ROAD_S_E_W, "road_s_e_w")
                .add(TILE_VARIANT_ROAD_N, "road_n")
                .add(TILE_VARIANT_ROAD_S, "road_s")
                .add(TILE_VARIANT_ROAD_E, "road_e")
                .add(TILE_VARIANT_ROAD_W, "road_w")
                .add(TILE_VARIANT_ROAD_Y_N_S_E, "road_y_n_s_e")
                .add(TILE_VARIANT_ROAD_Y_N_S_W, "road_y_n_s_w")
                .add(TILE_VARIANT_ROAD_Y_N_E_W, "road_y_n_e_w")
                .add(TILE_VARIANT_ROAD_Y_S_E_W, "road_y_s_e_w")
                .add(TILE_VARIANT_ROAD_D_N_E, "road_d_n_e")
                .add(TILE_VARIANT_ROAD_D_N_W, "road_d_n_w")
                .add(TILE_VARIANT_ROAD_D_S_E, "road_d_s_e")
                .add(TILE_VARIANT_ROAD_D_S_W, "road_d_s_w")
                .add(TILE_VARIANT_TRANSITION_N, "transition_n")
                .add(TILE_VARIANT_TRANSITION_S, "transition_s")
                .add(TILE_VARIANT_TRANSITION_E, "transition_e")
                .add(TILE_VARIANT_TRANSITION_W, "transition_w")
                .add(TILE_VARIANT_TRANSITION_NE, "transition_ne")
                .add(TILE_VARIANT_TRANSITION_NW, "transition_nw")
                .add(TILE_VARIANT_TRANSITION_SE, "transition_se")
                .add(TILE_VARIANT_TRANSITION_SW, "transition_sw")
                .add(TILE_VARIANT_TRANSITION_N_E, "transition_n_e")
                .add(TILE_VARIANT_TRANSITION_N_W, "transition_n_w")
                .add(TILE_VARIANT_TRANSITION_S_E, "transition_s_e")
                .add(TILE_VARIANT_TRANSITION_S_W, "transition_s_w")
                .add(TILE_VARIANT_TRANSITION_N_S, "transition_n_s")
                .add(TILE_VARIANT_TRANSITION_E_W, "transition_e_w")
                .add(TILE_VARIANT_TRANSITION_N_S_E, "transition_n_s_e")
                .add(TILE_VARIANT_TRANSITION_N_S_W, "transition_n_s_w")
                .add(TILE_VARIANT_TRANSITION_N_E_W, "transition_n_e_w")
                .add(TILE_VARIANT_TRANSITION_S_E_W, "transition_s_e_w")
                .add(TILE_VARIANT_TRANSITION_N_S_E_W, "transition_n_s_e_w")
                .add(TILE_VARIANT_TRANSITION_NE_NW, "transition_ne_nw")
                .add(TILE_VARIANT_TRANSITION_NE_SE, "transition_ne_se")
                .add(TILE_VARIANT_TRANSITION_NW_SW, "transition_nw_sw")
                .add(TILE_VARIANT_TRANSITION_SE_SW, "transition_se_sw")
                .add(TILE_VARIANT_TRANSITION_NE_SW, "transition_ne_sw")
                .add(TILE_VARIANT_TRANSITION_NW_SE, "transition_nw_se")
                .add(TILE_VARIANT_TRANSITION_NE_NW_SE, "transition_ne_nw_se")
                .add(TILE_VARIANT_TRANSITION_NE_NW_SW, "transition_ne_nw_sw")
                .add(TILE_VARIANT_TRANSITION_NE_SE_SW, "transition_ne_se_sw")
                .add(TILE_VARIANT_TRANSITION_NW_SE_SW, "transition_nw_se_sw")
                .add(TILE_VARIANT_TRANSITION_NE_NW_SE_SW, "transition_ne_nw_se_sw")
                .add(TILE_VARIANT_TRANSITION_N_SE_SW, "transition_n_se_sw")
                .add(TILE_VARIANT_TRANSITION_S_NE_NW, "transition_s_ne_nw")
                .add(TILE_VARIANT_TRANSITION_E_NW_SW, "transition_e_nw_sw")
                .add(TILE_VARIANT_TRANSITION_W_NE_SE, "transition_w_ne_se")
                .add(TILE_VARIANT_TRANSITION_N_SE, "transition_n_se")
                .add(TILE_VARIANT_TRANSITION_N_SW, "transition_n_sw")
                .add(TILE_VARIANT_TRANSITION_S_NE, "transition_s_ne")
                .add(TILE_VARIANT_TRANSITION_S_NW, "transition_s_nw")
                .add(TILE_VARIANT_TRANSITION_E_NW, "transition_e_nw")
                .add(TILE_VARIANT_TRANSITION_E_SW, "transition_e_sw")
                .add(TILE_VARIANT_TRANSITION_W_NE, "transition_w_ne")
                .add(TILE_VARIANT_TRANSITION_W_SE, "transition_w_se")
                .add(TILE_VARIANT_TRANSITION_N_E_SW, "transition_n_e_sw")
                .add(TILE_VARIANT_TRANSITION_N_W_SE, "transition_n_w_se")
                .add(TILE_VARIANT_TRANSITION_S_E_NW, "transition_s_e_nw")
                .add(TILE_VARIANT_TRANSITION_S_W_NE, "transition_s_w_ne")
                .register();

    private final int value;

    TileVariant(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static TileVariant of(int value) {
        return IntEnum.of(TileVariant.class, value);
    }
}
