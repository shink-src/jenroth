package org.jenroth.arcomage;

import static org.jenroth.arcomage.ArcomageCards.pCards;
import static org.jenroth.arcomage.ArcomageGame.playSound;
import static org.jenroth.engine.GoldReceivePolicy.GOLD_RECEIVE_SHARE;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.LSTR_DISCARD_A_CARD;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.QuestBit.QBIT_ARCOMAGE_CHAMPION;
import static org.jenroth.engine.data.AwardId.AWARD_ARCOMAGE_LOSES;
import static org.jenroth.engine.data.AwardId.AWARD_ARCOMAGE_WINS;
import static org.jenroth.engine.data.AwardId.AWARD_FINE;
import static org.jenroth.engine.data.HouseEnumFunctions.allArcomageTaverns;
import static org.jenroth.engine.data.HouseEnumFunctions.isArcomageTavern;
import static org.jenroth.engine.data.HouseId.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.Arrays;
import java.util.function.Supplier;

import org.jenroth.arcomage.ArcomageGame.ArcomageGameInputMsg;
import org.jenroth.arcomage.ArcomageGame.ArcomageMessageType;
import org.jenroth.arcomage.ExplosionEffectStruct.EffectParamsStruct;
import org.jenroth.arcomage.ExplosionEffectStruct.SparkPointStruct;
import org.jenroth.engine.data.HouseId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.IndexedArray;

/**
 * State and rules of the Arcomage card game.
 */
public final class Arcomage {
    static final int DECK_SIZE = 108;

    static final class AcromageCardOnTable {
        int uCardId = 0;
        int discarded = 0;
        Vec2i table_pos = new Vec2i();
        Vec2i hide_anim_spd = new Vec2i();
        Vec2i hide_anim_pos = new Vec2i();
    }

    static final class ArcomagePlayer {
        String pPlayerName = "";
        int IsHisTurn = 0; // Doesn't appear to be used correctly, it's always player 0's turn.
        int tower_height = 0;
        int wall_height = 0;
        int quarry_level = 0;
        int magic_level = 0;
        int zoo_level = 0;
        int resource_bricks = 0;
        int resource_gems = 0;
        int resource_beasts = 0;
        final int[] cards_at_hand = new int[10]; // TODO(pskelton): make vector ?
        final Vec2i[] card_shift = filled(new Vec2i[10], Vec2i::new);
    }

    static final class ArcomageDeck {
        String name = "";
        final boolean[] cardsInUse = new boolean[DECK_SIZE];
        final int[] cards_IDs = new int[DECK_SIZE];
    }

    static final class AmEffectsStruct {
        boolean have_effect = false;
        boolean effect_sign = false;
        final EffectParamsStruct eff_params = new EffectParamsStruct();
        ExplosionEffectStruct explosion_eff = null;
        final SparkPointStruct[] effect_sparks = new SparkPointStruct[150];

        AmEffectsStruct() {
            for (int i = 0; i < effect_sparks.length; i++)
                effect_sparks[i] = new SparkPointStruct();
        }
    }

    static final class AmAiCardPowerStruct {
        int slot_index;
        int card_power;
    }

    record ArcomageStartConditions(int max_tower, int max_resources, int tower_height, int wall_height,
                                   int quarry_level, int magic_level, int zoo_level, int bricks_amount,
                                   int gems_amount, int beasts_amount, int mastery_lvl) {}

    private enum Stat {
        QUARRY_LEVEL,
        MAGIC_LEVEL,
        ZOO_LEVEL,
        BRICKS,
        GEMS,
        BEASTS,
        WALL_HEIGHT,
        TOWER_HEIGHT;

        int get(ArcomagePlayer player) {
            return switch (this) {
                case QUARRY_LEVEL -> player.quarry_level;
                case MAGIC_LEVEL -> player.magic_level;
                case ZOO_LEVEL -> player.zoo_level;
                case BRICKS -> player.resource_bricks;
                case GEMS -> player.resource_gems;
                case BEASTS -> player.resource_beasts;
                case WALL_HEIGHT -> player.wall_height;
                case TOWER_HEIGHT -> player.tower_height;
            };
        }

        void set(ArcomagePlayer player, int value) {
            switch (this) {
                case QUARRY_LEVEL -> player.quarry_level = value;
                case MAGIC_LEVEL -> player.magic_level = value;
                case ZOO_LEVEL -> player.zoo_level = value;
                case BRICKS -> player.resource_bricks = value;
                case GEMS -> player.resource_gems = value;
                case BEASTS -> player.resource_beasts = value;
                case WALL_HEIGHT -> player.wall_height = value;
                case TOWER_HEIGHT -> player.tower_height = value;
            }
        }
    }

    static final IndexedArray<HouseId, ArcomageStartConditions> start_conditions =
            IndexedArray.<HouseId, ArcomageStartConditions>builder(allArcomageTaverns())
                    .put(HOUSE_TAVERN_HARMONDALE, new ArcomageStartConditions(30, 100, 15, 5, 2, 2, 2, 10, 10, 10, 0))
                    .put(HOUSE_TAVERN_ERATHIA, new ArcomageStartConditions(50, 150, 20, 5, 2, 2, 2, 5, 5, 5, 1))
                    .put(HOUSE_TAVERN_TULAREAN_FOREST,
                            new ArcomageStartConditions(50, 150, 20, 5, 2, 2, 2, 5, 5, 5, 2))
                    .put(HOUSE_TAVERN_DEYJA, new ArcomageStartConditions(75, 200, 25, 10, 3, 3, 3, 5, 5, 5, 2))
                    .put(HOUSE_TAVERN_BRACADA_DESERT,
                            new ArcomageStartConditions(75, 200, 20, 10, 3, 3, 3, 5, 5, 5, 1))
                    .put(HOUSE_TAVERN_CELESTE, new ArcomageStartConditions(100, 300, 30, 15, 4, 4, 4, 10, 10, 10, 1))
                    .put(HOUSE_TAVERN_PIT, new ArcomageStartConditions(100, 300, 30, 15, 4, 4, 4, 10, 10, 10, 2))
                    .put(HOUSE_TAVERN_EVENMORN_ISLAND,
                            new ArcomageStartConditions(150, 400, 20, 10, 5, 5, 5, 25, 25, 25, 0))
                    .put(HOUSE_TAVERN_MOUNT_NIGHON,
                            new ArcomageStartConditions(200, 500, 20, 10, 1, 1, 1, 15, 15, 15, 2))
                    .put(HOUSE_TAVERN_BARROW_DOWNS,
                            new ArcomageStartConditions(100, 300, 20, 50, 1, 1, 5, 5, 5, 25, 0))
                    .put(HOUSE_TAVERN_TATALIA, new ArcomageStartConditions(125, 350, 10, 20, 3, 1, 2, 15, 5, 10, 2))
                    .put(HOUSE_TAVERN_AVLEE, new ArcomageStartConditions(125, 350, 10, 20, 3, 1, 2, 15, 5, 10, 1))
                    .put(HOUSE_TAVERN_STONE_CITY,
                            new ArcomageStartConditions(100, 300, 50, 50, 5, 3, 5, 20, 10, 20, 0))
                    .build();

    public static ArcomageGame pArcomageGame = new ArcomageGame();
    static ArcomageDeps deps = new ArcomageDeps() {};

    static final ArcomagePlayer[] am_Players = {new ArcomagePlayer(), new ArcomagePlayer()};
    static final AcromageCardOnTable[] shown_cards = filled(new AcromageCardOnTable[10], AcromageCardOnTable::new);
    static final AmEffectsStruct[] am_effects_array = filled(new AmEffectsStruct[10], AmEffectsStruct::new);

    static final ArcomageDeck playDeck = new ArcomageDeck();
    static final ArcomageDeck deckMaster = new ArcomageDeck();

    static final AmAiCardPowerStruct[] cards_power =
            filled(new AmAiCardPowerStruct[10], AmAiCardPowerStruct::new);

    static boolean Player_Gets_First_Turn = true; // Who starts the game.
    // Shifts the cards round at the bottom of the screen so they aren't all level.
    static boolean Player_Cards_Shift = true;
    static boolean use_start_bonus = true;

    static int start_tower_height;
    static int start_wall_height;
    static int start_quarry_level;
    static int start_magic_level;
    static int start_zoo_level;

    static int start_bricks_amount;
    static int start_gems_amount;
    static int start_beasts_amount;

    static int minimum_cards_at_hand = 5;
    static int quarry_bonus = 1; // Acts as effective min level.
    static int magic_bonus = 1;
    static int zoo_bonus = 1;

    static int max_tower_height = 50;
    static int max_resources_amount = 100;

    static int opponent_mastery = 1;
    static boolean opponents_turn;
    static boolean See_Opponents_Cards = false;
    static int current_player_num; // 0 is human, 1 is AI.

    static boolean need_to_discard_card;

    static boolean mouseControl = true;
    static int current_card_slot_index; // Card hovered or selected by the human player, -1 if none.
    static int played_card_id;
    static int discarded_card_id;

    static int deck_walk_index;

    static int Card_Hover_Index;
    static int num_cards_to_discard;
    static int num_actions_left;

    static Vec2i anim_card_spd_drawncard = new Vec2i(); // Speed of the card drawn from the deck.
    static Vec2i anim_card_pos_drawncard = new Vec2i(); // Position of the card drawn from the deck.
    static Vec2i anim_card_spd_playdiscard = new Vec2i(); // Speed of the played or discarded card.
    static Vec2i anim_card_pos_playdiscard = new Vec2i(); // Position of the played or discarded card.

    static boolean drawn_card_anim_start;
    static int drawn_card_anim_cnt;
    static int drawn_card_slot_index;
    static boolean playdiscard_anim_start;
    static boolean hide_card_anim_start;
    static boolean hide_card_anim_runnning;
    static int hide_card_anim_count;

    private Arcomage() {}

    private static <T> T[] filled(T[] array, Supplier<T> factory) {
        Arrays.setAll(array, i -> factory.get());
        return array;
    }

    /**
     * Starts a spark burst.
     *
     * @param startXY                       Center of the burst.
     * @param effect_value                  Positive for green sparks, otherwise red. Its size sets the spark count.
     * @return                              0 on success, 2 if there's no free slot.
     */
    static int newExplosionEffect(Vec2i startXY, int effect_value) {
        // find first empty effect slot
        int arr_slot;
        for (arr_slot = 0; arr_slot < am_effects_array.length; arr_slot++) {
            if (am_effects_array[arr_slot].have_effect) {
                if (am_effects_array[arr_slot].explosion_eff.isEffectActive() == 0) {
                    am_effects_array[arr_slot].have_effect = false;
                    break;
                }
            } else {
                break;
            }
            if (arr_slot == am_effects_array.length - 1)
                return 2;
        }

        // set slot active and effect colour
        AmEffectsStruct effect = am_effects_array[arr_slot];
        effect.have_effect = true;
        if (effect_value <= 0) {
            effect.effect_sign = false;
            effect_value = -effect_value;
        } else {
            effect.effect_sign = true;
        }

        // fill effect params
        effect.eff_params.effect_area = new Recti(startXY.x() - 20, startXY.y() - 20, 40, 40);
        effect.eff_params.unused_param_1 = -60;
        effect.eff_params.unused_param_2 = 60;
        effect.eff_params.unused_param_3 = 180;
        effect.eff_params.gravity_acc = 0.5f;
        effect.eff_params.spark_array_size = 150;
        effect.eff_params.create_per_frame = 50;
        effect.eff_params.unused_acc_1 = 8.0f;
        effect.eff_params.min_lifespan = 5;
        effect.eff_params.max_lifespan = 15;
        effect.eff_params.sparks_array = effect.effect_sparks;

        // fill explosion struct
        ExplosionEffectStruct explos = effect.explosion_eff;
        if (explos.startFill(effect.eff_params) == 2)
            return 2;
        if (!explos.params_filled)
            return 3;
        if (10 * effect_value > 150)
            effect_value = 15;
        explos.remaining_sparks_to_init = 10 * effect_value;
        explos.prev_init_overflow = 0;
        explos.effect_active = false;

        // unused parameters
        explos.unused_param_4 = 0;
        explos.unused_param_6 = 0;
        explos.unused_param_5 = 0;
        explos.unused_param_7 = 0;

        // wipe spark array
        for (int i = 0; i < explos.spark_array_size; ++i)
            explos.spark_array_ptr[i].spark_remaining_life = 0;

        return 0;
    }

    static void drawSparks() {
        Recti screen = new Recti(new Vec2i(), render.getClassicDimensions());

        for (AmEffectsStruct effect : am_effects_array) {
            if (effect.have_effect && effect.explosion_eff.isEffectActive() == 2) {
                // set the pixel color
                Color rgb_pixel_color = colorTable.Green;
                if (!effect.effect_sign)
                    rgb_pixel_color = colorTable.Red;

                // draw sparks
                for (int j = 0; j < effect.effect_sparks.length; ++j) {
                    SparkPointStruct spark = effect.effect_sparks[j];
                    if (spark.spark_remaining_life > 0 && screen.contains(spark.spark_position)) {
                        int size = j % 2 != 0 ? 1 : 2;
                        render.fillRect(new Recti(spark.spark_position.x(), spark.spark_position.y(), size, size),
                                rgb_pixel_color);
                    }
                }
            }
        }
    }

    /**
     * @param player                        Player who would play the card.
     * @param enemy                         Their opponent.
     * @param pCard                         Card to evaluate.
     * @param mastery                       0 favours own walls and tower, 1 favours resource production.
     * @return                              How good the card is for the AI, higher is better.
     */
    static int calculateCardPower(ArcomagePlayer player, ArcomagePlayer enemy, ArcomageCard pCard, int mastery) {
        final int P_TOWER_M10 = 0;
        final int P_WALL_M10 = 1;
        final int E_TOWER = 2;
        final int E_WALL = 3;
        final int E_BUILDINGS = 4;
        final int E_QUARRY = 5;
        final int E_MAGIC = 6;
        final int E_ZOO = 7;
        final int E_RES = 8;

        // mastery coeffs
        // base mastery focus on growing walls + tower
        // second level high priority on resource gen
        final int[][] mastery_coeff = {
            {10, 5}, // P_TOWER_M10
            {2, 1}, // P_WALL_M10
            {1, 10}, // E_TOWER
            {1, 3}, // E_WALL
            {1, 7}, // E_BUILDINGS
            {1, 5}, // E_QUARRY
            {1, 40}, // E_MAGIC
            {1, 40}, // E_ZOO
            {1, 2} // E_RES
        };

        int card_power = 0;
        int element_power = 0;

        if (pCard.to_player_tower == 99 || pCard.to_pl_enm_tower == 99
                || pCard.to_player_tower2 == 99 || pCard.to_pl_enm_tower2 == 99) {
            element_power = enemy.tower_height - player.tower_height;
        } else {
            element_power = pCard.to_player_tower + pCard.to_pl_enm_tower
                    + pCard.to_player_tower2 + pCard.to_pl_enm_tower2;
        }

        if (player.tower_height >= 10) {
            card_power += mastery_coeff[P_TOWER_M10][mastery] * element_power;
        } else {
            card_power += 20 * element_power;
        }

        if (pCard.to_player_wall == 99 || pCard.to_pl_enm_wall == 99
                || pCard.to_player_wall2 == 99 || pCard.to_pl_enm_wall2 == 99) {
            element_power = enemy.wall_height - player.wall_height;
        } else {
            element_power = pCard.to_player_wall + pCard.to_pl_enm_wall
                    + pCard.to_player_wall2 + pCard.to_pl_enm_wall2;
        }

        if (player.wall_height >= 10) {
            card_power += mastery_coeff[P_WALL_M10][mastery] * element_power; // 1
        } else {
            card_power += 5 * element_power;
        }

        card_power += 7 * (pCard.to_player_buildings + pCard.to_pl_enm_buildings
                + pCard.to_player_buildings2 + pCard.to_pl_enm_buildings2);

        if (pCard.to_player_quarry_lvl == 99 || pCard.to_pl_enm_quarry_lvl == 99
                || pCard.to_player_quarry_lvl2 == 99 || pCard.to_pl_enm_quarry_lvl2 == 99) {
            element_power = enemy.quarry_level - player.quarry_level;
        } else {
            element_power = pCard.to_player_quarry_lvl + pCard.to_pl_enm_quarry_lvl
                    + pCard.to_player_quarry_lvl2 + pCard.to_pl_enm_quarry_lvl; // to_pl_enm_quarry_lvl2 isn't counted.
        }

        card_power += 40 * element_power;

        if (pCard.to_player_magic_lvl == 99 || pCard.to_pl_enm_magic_lvl == 99
                || pCard.to_player_magic_lvl2 == 99 || pCard.to_pl_enm_magic_lvl2 == 99) {
            element_power = enemy.magic_level - player.magic_level;
        } else {
            element_power = pCard.to_player_magic_lvl + pCard.to_pl_enm_magic_lvl
                    + pCard.to_player_magic_lvl2 + pCard.to_pl_enm_magic_lvl2;
        }
        card_power += 40 * element_power;

        if (pCard.to_player_zoo_lvl == 99 || pCard.to_pl_enm_zoo_lvl == 99
                || pCard.to_player_zoo_lvl2 == 99 || pCard.to_pl_enm_zoo_lvl2 == 99) {
            element_power = enemy.zoo_level - player.zoo_level;
        } else {
            element_power = pCard.to_player_zoo_lvl + pCard.to_pl_enm_zoo_lvl
                    + pCard.to_player_zoo_lvl2 + pCard.to_pl_enm_zoo_lvl2;
        }
        card_power += 40 * element_power;

        if (pCard.to_player_bricks == 99 || pCard.to_pl_enm_bricks == 99
                || pCard.to_player_bricks2 == 99 || pCard.to_pl_enm_bricks2 == 99) {
            element_power = enemy.resource_bricks - player.resource_bricks;
        } else {
            element_power = pCard.to_player_bricks + pCard.to_pl_enm_bricks
                    + pCard.to_player_bricks2 + pCard.to_pl_enm_bricks2;
        }
        card_power += 2 * element_power;

        if (pCard.to_player_gems == 99 || pCard.to_pl_enm_gems == 99
                || pCard.to_player_gems2 == 99 || pCard.to_pl_enm_gems2 == 99) {
            element_power = enemy.resource_gems - player.resource_gems;
        } else {
            element_power = pCard.to_player_gems + pCard.to_pl_enm_gems
                    + pCard.to_player_gems2 + pCard.to_pl_enm_gems2;
        }
        card_power += 2 * element_power;

        if (pCard.to_player_beasts == 99 || pCard.to_pl_enm_beasts == 99
                || pCard.to_player_beasts2 == 99 || pCard.to_pl_enm_beasts2 == 99) {
            element_power = enemy.resource_beasts - player.resource_beasts;
        } else {
            element_power = pCard.to_player_beasts + pCard.to_pl_enm_beasts
                    + pCard.to_player_beasts2 + pCard.to_pl_enm_beasts2;
        }
        card_power += 2 * element_power;

        if (pCard.to_enemy_tower == 99 || pCard.to_enemy_tower2 == 99) {
            element_power = player.tower_height - enemy.tower_height;
        } else {
            element_power = -(pCard.to_enemy_tower + pCard.to_enemy_tower2);
        }
        card_power += mastery_coeff[E_TOWER][mastery] * element_power;

        if (pCard.to_enemy_wall == 99 || pCard.to_enemy_wall2 == 99) {
            element_power = player.wall_height - enemy.wall_height;
        } else {
            element_power = -(pCard.to_enemy_wall + pCard.to_enemy_wall2);
        }
        card_power += mastery_coeff[E_WALL][mastery] * element_power;

        card_power -= mastery_coeff[E_BUILDINGS][mastery] * (pCard.to_enemy_buildings + pCard.to_enemy_buildings2);

        if (pCard.to_enemy_quarry_lvl == 99 || pCard.to_enemy_quarry_lvl2 == 99) {
            element_power = player.quarry_level - enemy.quarry_level; // 5
        } else {
            element_power = -(pCard.to_enemy_quarry_lvl + pCard.to_enemy_quarry_lvl2); // 5
        }
        card_power += mastery_coeff[E_QUARRY][mastery] * element_power;

        if (pCard.to_enemy_magic_lvl == 99 || pCard.to_enemy_magic_lvl2 == 99) {
            element_power = player.magic_level - enemy.magic_level; // 40
        } else {
            element_power = -(pCard.to_enemy_magic_lvl + pCard.to_enemy_magic_lvl2);
        }
        card_power += mastery_coeff[E_MAGIC][mastery] * element_power;

        if (pCard.to_enemy_zoo_lvl == 99 || pCard.to_enemy_zoo_lvl2 == 99) {
            element_power = player.zoo_level - enemy.zoo_level; // 40
        } else {
            element_power = -(pCard.to_enemy_zoo_lvl + pCard.to_enemy_zoo_lvl2);
        }
        card_power += mastery_coeff[E_ZOO][mastery] * element_power;

        if (pCard.to_enemy_bricks == 99 || pCard.to_enemy_bricks2 == 99) {
            element_power = player.resource_bricks - enemy.resource_bricks; // 2
        } else {
            element_power = -(pCard.to_enemy_bricks + pCard.to_enemy_bricks2);
        }
        card_power += mastery_coeff[E_RES][mastery] * element_power;

        if (pCard.to_enemy_gems == 99 || pCard.to_enemy_gems2 == 99) {
            element_power = player.resource_gems - enemy.resource_gems; // 2
        } else {
            element_power = -(pCard.to_enemy_gems + pCard.to_enemy_gems2);
        }
        card_power += mastery_coeff[E_RES][mastery] * element_power;

        if (pCard.to_enemy_beasts == 99 || pCard.to_enemy_beasts2 == 99) {
            element_power = player.resource_beasts - enemy.resource_beasts; // 2
        } else {
            element_power = -(pCard.to_enemy_beasts + pCard.to_enemy_beasts2);
        }
        card_power += mastery_coeff[E_RES][mastery] * element_power;

        if (pCard.field_30 != 0 || pCard.field_4D != 0)
            card_power *= 10;

        if (pCard.card_resource_type == 1) {
            element_power = player.resource_bricks - pCard.needed_bricks;
        } else if (pCard.card_resource_type == 2) {
            element_power = player.resource_gems - pCard.needed_gems;
        } else if (pCard.card_resource_type == 3) {
            element_power = player.resource_beasts - pCard.needed_beasts;
        }
        if (element_power > 3)
            element_power = 3;
        card_power += 5 * element_power;

        // Damage is negative, so the two checks on the enemy only fire once there's nothing left to destroy.
        if (enemy.tower_height <= pCard.to_enemy_tower2 + pCard.to_enemy_tower)
            card_power += 9999;

        if (pCard.to_enemy_tower2 + pCard.to_enemy_tower + pCard.to_enemy_wall + pCard.to_enemy_wall2
                + pCard.to_enemy_buildings + pCard.to_enemy_buildings2 >= enemy.wall_height + enemy.tower_height) {
            card_power += 9999;
        }

        if ((pCard.to_player_tower2 + pCard.to_pl_enm_tower2 + pCard.to_player_tower + pCard.to_pl_enm_tower
                + player.tower_height) >= max_tower_height) {
            card_power += 9999;
        }

        return card_power;
    }

    /**
     * Picks a card for the AI and plays or discards it.
     *
     * @return                              Whether a card was played or discarded.
     */
    static boolean opponentsAITurn(int player_num) {
        assert player_num != 0;

        int ai_player_cards_count = getPlayerHandCardCount(player_num);
        if (ai_player_cards_count == 0)
            return true;

        opponents_turn = true;
        if (opponent_mastery == 0) {
            // select card at random to play
            int random_card_slot;
            if (!need_to_discard_card) {
                for (int i = 0; i < 10; ++i) {
                    random_card_slot = grng.randomInSegment(0, ai_player_cards_count - 1);
                    if (canCardBePlayed(player_num, random_card_slot))
                        return playCard(player_num, random_card_slot);
                }
            }

            // if that fails discard card at random
            random_card_slot = grng.randomInSegment(0, ai_player_cards_count - 1);
            return discardCard(player_num, random_card_slot);
        } else if (opponent_mastery == 1 || opponent_mastery == 2) {
            // apply some cunning
            ArcomagePlayer player = am_Players[player_num];
            ArcomagePlayer enemy = am_Players[(player_num + 1) % 2];

            // wipe cards power array - set negative for unfilled card slots
            for (int i = 0; i < 10; ++i) {
                if (i >= ai_player_cards_count) {
                    cards_power[i].slot_index = -1;
                    cards_power[i].card_power = -9999;
                } else {
                    cards_power[i].slot_index = i;
                    cards_power[i].card_power = 0;
                }
            }

            // calculate how effective each card would be
            for (int i = 0; i < ai_player_cards_count; ++i) {
                ArcomageCard calc_card = pCards[am_Players[player_num].cards_at_hand[cards_power[i].slot_index]];
                cards_power[i].card_power = calculateCardPower(player, enemy, calc_card, opponent_mastery - 1);
            }

            // bubble sort the card powers in order
            for (int j = ai_player_cards_count - 1; j >= 0; --j) {
                for (int m = 0; m < j; ++m) {
                    if (cards_power[m].card_power < cards_power[m + 1].card_power) {
                        AmAiCardPowerStruct temp = cards_power[m];
                        cards_power[m] = cards_power[m + 1];
                        cards_power[m + 1] = temp;
                    }
                }
            }

            // Meant to chuck the least powerful card, but picks the most powerful discardable one below the top card.
            int discard_slot = 0;
            for (int i = ai_player_cards_count - 1; i != 0; --i) {
                if (pCards[am_Players[player_num].cards_at_hand[cards_power[i].slot_index]].can_be_discarded)
                    discard_slot = cards_power[i].slot_index;
            }

            if (!need_to_discard_card) {
                // try and play most powerful card
                for (int i = 0; i < ai_player_cards_count - 1; ++i)
                    if (canCardBePlayed(player_num, cards_power[i].slot_index) && cards_power[i].card_power != 0)
                        return playCard(player_num, cards_power[i].slot_index);
            }

            // fall back - have to discard
            return discardCard(player_num, discard_slot);
        }
        return true;
    }

    static void setStartGameData() {
        setStartConditions();

        current_player_num = Player_Gets_First_Turn ? 0 : 1;
        am_Players[1].pPlayerName = pArcomageGame._player2Name;
        am_Players[1].IsHisTurn = 0; // !Player_Gets_First_Turn;
        am_Players[0].pPlayerName = pArcomageGame._player1Name;
        am_Players[0].IsHisTurn = 1; // Player_Gets_First_Turn;

        for (int i = 0; i < 2; ++i) {
            am_Players[i].tower_height = start_tower_height;
            am_Players[i].wall_height = start_wall_height;
            am_Players[i].quarry_level = start_quarry_level;
            am_Players[i].magic_level = start_magic_level;
            am_Players[i].zoo_level = start_zoo_level;
            am_Players[i].resource_bricks = start_bricks_amount;
            am_Players[i].resource_gems = start_gems_amount;
            am_Players[i].resource_beasts = start_beasts_amount;

            for (int j = 0; j < 10; ++j) {
                am_Players[i].cards_at_hand[j] = -1;
                am_Players[i].card_shift[j] = Player_Cards_Shift ? new Vec2i(-1, -1) : new Vec2i(0, 0);
            }
        }
        deckMaster.name = "Master Deck";
        int card_dispenser_counter = -2;
        int card_id_counter = 0;
        for (int i = 0; i < DECK_SIZE; ++i, ++card_dispenser_counter) {
            deckMaster.cardsInUse[i] = false;
            deckMaster.cards_IDs[i] = card_id_counter;
            switch (card_dispenser_counter) {
                case 0, 2, 6, 9, 13, 18, 23, 33, 36, 38, 44, 46, 52, 57, 69, 71, 75, 79, 81, 84, 89 -> {}
                default -> ++card_id_counter;
            }
        }
        fillPlayerDeck();
    }

    static void fillPlayerDeck() {
        boolean[] card_taken_flags = new boolean[DECK_SIZE];

        playSound(20);
        Arrays.fill(deckMaster.cardsInUse, false);

        for (int i = 0; i < 2; ++i) {
            for (int j = 0; j < 10; ++j) {
                if (am_Players[i].cards_at_hand[j] > -1) {
                    for (int m = 0; m < DECK_SIZE; ++m) {
                        if (deckMaster.cards_IDs[m] == am_Players[i].cards_at_hand[j] && !deckMaster.cardsInUse[m]) {
                            // mark which cards are already in players hands
                            deckMaster.cardsInUse[m] = true;
                            break;
                        }
                    }
                }
            }
        }

        for (int i = 0; i < DECK_SIZE; ++i) {
            int rand_deck_pos;
            do {
                rand_deck_pos = grng.random(DECK_SIZE);
            } while (card_taken_flags[rand_deck_pos]);

            card_taken_flags[rand_deck_pos] = true;
            playDeck.cards_IDs[i] = deckMaster.cards_IDs[rand_deck_pos];
            playDeck.cardsInUse[i] = deckMaster.cardsInUse[rand_deck_pos];
        }

        deck_walk_index = 0;
    }

    static void initalHandsFill() {
        for (int i = 0; i < minimum_cards_at_hand; ++i)
            getNextCardFromDeck(Player_Gets_First_Turn ? 1 : 0);
    }

    static void getNextCardFromDeck(int player_num) {
        int deck_index = deck_walk_index;
        int new_card_id;
        while (true) {
            if (deck_index >= DECK_SIZE) {
                fillPlayerDeck();
                deck_index = deck_walk_index = 0;
            }
            if (!playDeck.cardsInUse[deck_index]) {
                new_card_id = playDeck.cards_IDs[deck_index];
                ++deck_index;
                deck_walk_index = deck_index;
                break;
            }
            ++deck_index;
            deck_walk_index = deck_index;
        }

        playSound(21);
        int card_slot_indx = getEmptyCardSlotIndex(player_num);
        if (card_slot_indx != -1) {
            drawn_card_slot_index = card_slot_indx;
            am_Players[player_num].cards_at_hand[card_slot_indx] = new_card_id;
            // Note that we're using grng here for a reason - we want recorded mouse clicks to work.
            int x = grng.randomInSegment(-4, 4);
            int y = grng.randomInSegment(-4, 4);
            am_Players[player_num].card_shift[card_slot_indx] = new Vec2i(x, y);
            drawn_card_anim_start = true;
        }
    }

    static int getEmptyCardSlotIndex(int player_num) {
        // find first empty card slot
        for (int i = 0; i < 10; ++i)
            if (am_Players[player_num].cards_at_hand[i] == -1)
                return i;
        return -1;
    }

    static void increaseResourcesInTurn(int player_num) {
        // increase player resources
        am_Players[player_num].resource_bricks += quarry_bonus + am_Players[player_num].quarry_level;
        am_Players[player_num].resource_gems += magic_bonus + am_Players[player_num].magic_level;
        am_Players[player_num].resource_beasts += zoo_bonus + am_Players[player_num].zoo_level;
    }

    static void turnChange() {
        if (!pArcomageGame._forceExit) {
            if (am_Players[0].IsHisTurn != 1 || am_Players[1].IsHisTurn != 1) {
                ++current_player_num;
                hide_card_anim_start = true;
                if (current_player_num >= 2)
                    current_player_num = 0;
            } else {
                // this is never called - pause when switching turns
                assert false;
            }
        }
    }

    static boolean isGameOver() {
        // check if victory conditions have been met
        boolean result = false;
        for (int i = 0; i < 2; ++i) {
            if (am_Players[i].tower_height <= 0)
                result = true;
            if (am_Players[i].tower_height >= max_tower_height)
                result = true;
            if (am_Players[i].resource_bricks >= max_resources_amount
                    || am_Players[i].resource_gems >= max_resources_amount
                    || am_Players[i].resource_beasts >= max_resources_amount)
                result = true;
        }

        return result;
    }

    /**
     * Runs one action of the current player, from input to the end of its animation.
     *
     * @return                              Whether the player gets another action.
     */
    static boolean playerTurn(int player_num) {
        ArcomageGameInputMsg get_message = new ArcomageGameInputMsg();

        // reset player turn
        opponents_turn = false;
        num_actions_left = 0;

        // reset animations
        int animation_stage = 20;
        drawn_card_anim_cnt = 10;
        hide_card_anim_count = 5;
        discarded_card_id = -1;
        if (drawn_card_slot_index != -1)
            drawn_card_anim_start = true;

        // timing and loop
        boolean break_loop = false;
        do {
            if (deps.fpsLimit() > 0)
                deps.frameLimiterTick(pArcomageGame._targetFPS);

            // get input message
            if (pArcomageGame._forceExit)
                break_loop = true;
            ArcomageGame.msgLoop(0, get_message);
            switch (get_message.am_input_type) {
                case ARCO_MSG_ESCAPE -> {
                    if (pArcomageGame._checkExit) {
                        pArcomageGame._gameOver = true;
                        pArcomageGame._gameWinner = 2;
                        pArcomageGame._victoryType = -2;
                        break_loop = true;
                        pArcomageGame._forceExit = true;
                    } else {
                        pArcomageGame._checkExit = true;
                    }
                }
                case ARCO_MSG_LEFT -> {
                    int maxIndex = getPlayerHandCardCount(0) - 1;
                    if (current_card_slot_index <= 0) {
                        current_card_slot_index = maxIndex;
                    } else {
                        current_card_slot_index--;
                    }
                }
                case ARCO_MSG_RIGHT -> {
                    int maxIndex = getPlayerHandCardCount(0) - 1;
                    if (current_card_slot_index == -1 || current_card_slot_index >= maxIndex) {
                        current_card_slot_index = 0;
                    } else {
                        current_card_slot_index++;
                    }
                }
                default -> {}
            }

            // time to start the AIs turn
            if (am_Players[current_player_num].IsHisTurn != 1 && !opponents_turn && !playdiscard_anim_start
                    && !drawn_card_anim_start) {
                if (hide_card_anim_start)
                    hide_card_anim_runnning = true;
                opponentsAITurn(current_player_num);
                playdiscard_anim_start = true;
            }

            if (drawn_card_slot_index != -1 && drawn_card_anim_cnt > 10)
                drawn_card_anim_cnt = 10;

            if (playdiscard_anim_start || drawn_card_anim_start || am_Players[current_player_num].IsHisTurn != 1) {
                // player cant act
                // card drawing animation
                if (drawn_card_anim_start) {
                    --drawn_card_anim_cnt;
                    if (drawn_card_anim_cnt < 0) {
                        drawn_card_anim_start = false;
                        drawn_card_anim_cnt = 10;
                        break_loop = false;
                        if (getPlayerHandCardCount(current_player_num) <= minimum_cards_at_hand)
                            getNextCardFromDeck(current_player_num);
                    }
                }

                // card played/ discarded animation
                if (playdiscard_anim_start) {
                    --animation_stage;
                    if (animation_stage < 0) {
                        if (num_actions_left > 1) {
                            --num_actions_left;
                            opponents_turn = false;
                        } else {
                            break_loop = true;
                        }
                        playdiscard_anim_start = false;
                        animation_stage = 20;
                    }
                }
            } else {
                // can play cards
                if (need_to_discard_card) {
                    // any mouse - try and discard
                    if ((get_message.am_input_type == ArcomageMessageType.ARCO_MSG_PLAYCARD
                            || get_message.am_input_type == ArcomageMessageType.ARCO_MSG_DISCARD)
                            && discardCard(player_num, current_card_slot_index)) {
                        if (hide_card_anim_start)
                            hide_card_anim_runnning = true;
                        if (num_cards_to_discard > 0) {
                            --num_cards_to_discard;
                            need_to_discard_card = getPlayerHandCardCount(player_num) > minimum_cards_at_hand;
                        }
                        playdiscard_anim_start = true;
                    }
                } else {
                    if (get_message.am_input_type == ArcomageMessageType.ARCO_MSG_PLAYCARD) {
                        // try and play card
                        if (playCard(player_num, current_card_slot_index)) {
                            playdiscard_anim_start = true;
                            if (hide_card_anim_start)
                                hide_card_anim_runnning = true;
                        }
                    }
                    if (get_message.am_input_type == ArcomageMessageType.ARCO_MSG_DISCARD) {
                        // try and discard card
                        if (discardCard(player_num, current_card_slot_index)) {
                            playdiscard_anim_start = true;
                            if (hide_card_anim_start)
                                hide_card_anim_runnning = true;
                        }
                    }
                }
            }

            // if the hover rectangle has moved redraw
            if (Card_Hover_Index != drawCardsRectangles(player_num))
                Card_Hover_Index = drawCardsRectangles(player_num);

            // always redraw
            drawGameUI(animation_stage);
        } while (!break_loop);

        return num_actions_left > 0;
    }

    static void drawGameUI(int animation_stage) {
        render.beginScene2D();
        // draw background
        render.drawQuad2D(pArcomageGame.pGameBackground, new Vec2i(0, 0));

        // draw gui items
        drawRectanglesForText();
        drawCards();
        drawPlayersTowers();
        drawPlayersWall();
        drawPlayersText();

        drawCardAnimation(animation_stage);

        if (current_player_num == 0)
            current_card_slot_index = drawCardsRectangles(current_player_num);

        // update explosion effects
        for (AmEffectsStruct effect : am_effects_array)
            if (effect.have_effect)
                effect.explosion_eff.updateEffect();
        drawSparks();

        // draw texts
        if (pArcomageGame._checkExit)
            amDrawText("Are you sure you want to resign?\n    Press ESC again to confirm", new Vec2i(200, 200));
        if (pArcomageGame._gameOver)
            amDrawText("Game Over!", new Vec2i(270, 200));

        render.present();
    }

    private static void drawSprite(Recti srcRect, Vec2i position) {
        render.drawQuad2D(pArcomageGame.pSprites, srcRect, position, colorTable.White);
    }

    private static void drawSprite(Recti srcRect, Vec2i position, Color colourMask) {
        render.drawQuad2D(pArcomageGame.pSprites, srcRect, position, colourMask);
    }

    static void drawRectanglesForText() {
        // resources rectangles
        Recti pSrcRect = new Recti(765, 0, 78, 216);
        drawSprite(pSrcRect, new Vec2i(8, 56));
        drawSprite(pSrcRect, new Vec2i(555, 56));

        // players name rectangle
        pSrcRect = new Recti(283, 166, 78, 24);
        drawSprite(pSrcRect, new Vec2i(8, 13));
        drawSprite(pSrcRect, new Vec2i(555, 13));

        // tower height rectangle
        pSrcRect = new Recti(234, 166, 49, 24);
        drawSprite(pSrcRect, new Vec2i(100, 296));
        drawSprite(pSrcRect, new Vec2i(492, 296));

        // wall height rectangle
        pSrcRect = new Recti(192, 166, 42, 24);
        drawSprite(pSrcRect, new Vec2i(168, 296));
        drawSprite(pSrcRect, new Vec2i(430, 296));
    }

    private static void drawCenteredText(String text, int center, int y) {
        amDrawText(text, new Vec2i(center - deps.getLineWidth(text) / 2, y));
    }

    static void drawPlayersText() {
        if (need_to_discard_card)
            drawCenteredText(localization.str(LSTR_DISCARD_A_CARD), 320, 306);

        // player names
        String text_buff = am_Players[0].pPlayerName;
        if (current_player_num == 0)
            text_buff += "***";
        drawCenteredText(text_buff, 47, 21);

        text_buff = am_Players[1].pPlayerName;
        if (current_player_num == 1)
            text_buff += "***";
        drawCenteredText(text_buff, 595, 21);

        // tower heights
        drawCenteredText(Integer.toString(am_Players[0].tower_height), 123, 305);
        drawCenteredText(Integer.toString(am_Players[1].tower_height), 515, 305);

        // wall heights
        drawCenteredText(Integer.toString(am_Players[0].wall_height), 188, 305);
        drawCenteredText(Integer.toString(am_Players[1].wall_height), 451, 305);

        // quarry levels
        int res_value = am_Players[0].quarry_level;
        if (use_start_bonus)
            res_value = am_Players[0].quarry_level + quarry_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(14, 92));

        res_value = am_Players[1].quarry_level;
        if (use_start_bonus)
            res_value = am_Players[1].quarry_level + quarry_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(561, 92));

        // magic levels
        res_value = am_Players[0].magic_level;
        if (use_start_bonus)
            res_value = am_Players[0].magic_level + magic_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(14, 164));

        res_value = am_Players[1].magic_level;
        if (use_start_bonus)
            res_value = am_Players[1].magic_level + magic_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(561, 164));

        // zoo levels
        res_value = am_Players[0].zoo_level;
        if (use_start_bonus)
            res_value = am_Players[0].zoo_level + zoo_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(14, 236));

        res_value = am_Players[1].zoo_level;
        if (use_start_bonus)
            res_value = am_Players[1].zoo_level + zoo_bonus;
        drawPlayerLevels(Integer.toString(res_value), new Vec2i(561, 236));

        // bricks
        drawBricksCount(Integer.toString(am_Players[0].resource_bricks), new Vec2i(10, 114));
        drawBricksCount(Integer.toString(am_Players[1].resource_bricks), new Vec2i(557, 114));

        // gems
        drawGemsCount(Integer.toString(am_Players[0].resource_gems), new Vec2i(10, 186));
        drawGemsCount(Integer.toString(am_Players[1].resource_gems), new Vec2i(557, 186));

        // beasts
        drawBeastsCount(Integer.toString(am_Players[0].resource_beasts), new Vec2i(10, 258));
        drawBeastsCount(Integer.toString(am_Players[1].resource_beasts), new Vec2i(557, 258));
    }

    static void drawPlayerLevels(String str, Vec2i pXY) {
        int x = pXY.x();
        for (char c : str.toCharArray()) {
            // calc position in sprite layout
            int v7 = 22 * c;
            // TODO(captainurist): this was drawn with blendMode = 1 in original binary, did it have special meaning?
            drawSprite(new Recti(v7 - 864, 190, 22, 17), new Vec2i(x, pXY.y()));
            x += 22;
        }
    }

    private static void drawResourceCount(String str, Vec2i pXY, int sprite_y) {
        int x = pXY.x();
        for (char c : str.toCharArray()) {
            // calc position in sprite layout
            int v7 = 13 * c;
            drawSprite(new Recti(v7 - 370, sprite_y, 13, 10), new Vec2i(x, pXY.y()));
            x += 13;
        }
    }

    static void drawBricksCount(String str, Vec2i pXY) {
        drawResourceCount(str, pXY, 128);
    }

    static void drawGemsCount(String str, Vec2i pXY) {
        drawResourceCount(str, pXY, 138);
    }

    static void drawBeastsCount(String str, Vec2i pXY) {
        drawResourceCount(str, pXY, 148);
    }

    static void drawPlayersTowers() {
        // draw player 0 tower
        int tower_height = am_Players[0].tower_height;
        // check limits
        if (tower_height > max_tower_height)
            tower_height = max_tower_height;
        // calc height ratio
        int tower_top = 200 * tower_height / max_tower_height;
        if (tower_height > 0)
            drawSprite(new Recti(892, 0, 45, tower_top), new Vec2i(102, 297 - tower_top)); // tower body

        // draw player 0 top
        drawSprite(new Recti(384, 0, 68, 94), new Vec2i(91, 203 - tower_top));

        // draw player 1 tower
        tower_height = am_Players[1].tower_height;
        // set limits
        if (tower_height > max_tower_height)
            tower_height = max_tower_height;
        // calc tower height ratio
        tower_top = 200 * tower_height / max_tower_height;
        if (tower_height > 0)
            drawSprite(new Recti(892, 0, 45, tower_top), new Vec2i(494, 297 - tower_top));

        // draw tower 1 top
        drawSprite(new Recti(384, 94, 68, 94), new Vec2i(483, 203 - tower_top));
    }

    static void drawPlayersWall() {
        // draw player 0 wall
        int player_0_h = am_Players[0].wall_height;
        // fix limit
        if (player_0_h > 100)
            player_0_h = 100;

        // is there any wall the draw
        if (player_0_h > 0) {
            // calc ratio of wall to draw
            int player_0_pixh = 200 * player_0_h / 100;
            drawSprite(new Recti(843, 0, 24, player_0_pixh), new Vec2i(177, 297 - player_0_pixh));
        }

        // draw player 1 wall
        int player_1_h = am_Players[1].wall_height;
        if (player_1_h > 100)
            player_1_h = 100;
        if (player_1_h > 0) {
            int player_1_pixh = 200 * player_1_h / 100;
            drawSprite(new Recti(843, 0, 24, player_1_pixh), new Vec2i(439, 297 - player_1_pixh));
        }
    }

    private static final Recti CARD_BACK = new Recti(192, 0, 96, 128);

    static void drawCards() {
        // draw player hand
        int card_count = getPlayerHandCardCount(current_player_num);
        int card_spacing = (render.getClassicDimensions().w() - 96 * card_count) / (card_count + 1);
        int x = card_spacing;

        for (int card_slot = 0; card_slot < card_count; ++card_slot) {
            // shift card pos
            Vec2i position = new Vec2i(x, 327);
            if (Player_Cards_Shift)
                position = position.plus(am_Players[current_player_num].card_shift[card_slot]);

            if (am_Players[current_player_num].cards_at_hand[card_slot] == -1) {
                // need to acess another slot if card sent for animatoin
                ++card_count;
            } else if (card_slot != drawn_card_slot_index) {
                // draw back of card for opponents turn
                if (am_Players[current_player_num].IsHisTurn == 0 && !See_Opponents_Cards) {
                    drawSprite(CARD_BACK, position); // backs of the opponent's cards
                } else {
                    Recti src = ArcomageGame.getCardRect(am_Players[current_player_num].cards_at_hand[card_slot]);
                    if (!canCardBePlayed(current_player_num, card_slot)) {
                        // inactive cards are drawn greyed out
                        drawSprite(src, position, colorTable.Gray);
                    } else {
                        drawSprite(src, position); // active cards
                    }
                }
            }

            // shift draw postion along
            x += card_spacing + 96;
        }

        //  draw shown cards on table
        for (int table_cards = 0; table_cards < 10; ++table_cards) {
            AcromageCardOnTable card = shown_cards[table_cards];
            if (!hide_card_anim_runnning) {
                // cards stationary
                if (card.uCardId != -1) {
                    // draw card - greyed out
                    drawSprite(ArcomageGame.getCardRect(card.uCardId), card.hide_anim_pos, colorTable.Gray);
                }
                if (card.discarded != 0) {
                    // draw discarded text
                    drawSprite(new Recti(843, 200, 73, 16), card.hide_anim_pos.plus(new Vec2i(12, 40)));
                }
            } else if (hide_card_anim_count <= 0) {
                // animation finished
                if (table_cards == 9) {
                    // reset anim at last card
                    hide_card_anim_runnning = false;
                    hide_card_anim_start = false;
                    hide_card_anim_count = 5;
                }

                // reset table slot
                card.uCardId = -1;
                card.hide_anim_pos = card.table_pos;
                card.discarded = 0;
            } else {
                // animation
                if (card.uCardId != -1) {
                    // update position and draw
                    card.hide_anim_pos = card.hide_anim_pos.plus(card.hide_anim_spd);
                    drawSprite(ArcomageGame.getCardRect(card.uCardId), card.hide_anim_pos, colorTable.Gray);
                }
            }
        }

        // update hide card anim
        if (hide_card_anim_runnning)
            --hide_card_anim_count;

        // blank deck card
        drawSprite(CARD_BACK, new Vec2i(120, 18), colorTable.Gray);
    }

    static void drawCardAnimation(int animation_stage) {
        // draws any card currently in animation stage
        // draw - discard - play

        // drawing card anim
        if (drawn_card_slot_index != -1) {
            if (drawn_card_anim_cnt >= 9) {
                // animation start so calcualte posiotn and speeds
                anim_card_pos_drawncard = new Vec2i(120, 18);
                int card_count = getPlayerHandCardCount(current_player_num);
                int card_spacing = (render.getClassicDimensions().w() - 96 * card_count) / (card_count + 1);

                int targetx = drawn_card_slot_index * (card_spacing + 96) + card_spacing;
                int targety = 327;

                if (Player_Cards_Shift) {
                    targetx += am_Players[current_player_num].card_shift[drawn_card_slot_index].x();
                    targety += am_Players[current_player_num].card_shift[drawn_card_slot_index].y();
                }

                anim_card_spd_drawncard = new Vec2i((targetx - anim_card_pos_drawncard.x()) / 10,
                        (targety - anim_card_pos_drawncard.y()) / 10);

                // move the card
                anim_card_pos_drawncard = anim_card_pos_drawncard.plus(anim_card_spd_drawncard);

                // draw the blank card at animation position
                drawSprite(CARD_BACK, anim_card_pos_drawncard);
            } else {
                // animation is running - update position and draw
                anim_card_pos_drawncard = anim_card_pos_drawncard.plus(anim_card_spd_drawncard);
                drawSprite(CARD_BACK, anim_card_pos_drawncard);

                // reset if animation is finished
                if (drawn_card_anim_cnt == 0)
                    drawn_card_slot_index = -1;
            }
        }
        // end drawing card from deck anim

        // discard card anim
        if (discarded_card_id != -1) {
            // anim runs 20 -> 10
            if (animation_stage <= 10) {
                if (animation_stage == 10) {
                    // card has reached its destination - find first table slot
                    int card_slot;
                    for (card_slot = 0; card_slot < 10; ++card_slot) {
                        if (shown_cards[card_slot].uCardId == -1) {
                            // set card to slot
                            shown_cards[card_slot].uCardId = discarded_card_id;
                            shown_cards[card_slot].discarded = 1;
                            break;
                        }
                    }

                    // update positiona and draw
                    drawSprite(ArcomageGame.getCardRect(discarded_card_id), shown_cards[card_slot].table_pos,
                            colorTable.Gray);

                    // reset discard anim
                    discarded_card_id = -1;
                }
            } else {
                // update pos and draw
                anim_card_pos_playdiscard = anim_card_pos_playdiscard.plus(anim_card_spd_playdiscard);
                drawSprite(ArcomageGame.getCardRect(discarded_card_id), anim_card_pos_playdiscard, colorTable.Gray);
            }
        }
        // end discard card anim

        // play card anim
        if (played_card_id != -1) {
            // 20 -> 16 move to play position
            if (animation_stage > 15) {
                // update positiona and draw
                anim_card_pos_playdiscard = anim_card_pos_playdiscard.plus(anim_card_spd_playdiscard);
                drawSprite(ArcomageGame.getCardRect(played_card_id), anim_card_pos_playdiscard);
                return;
            }

            // 15 -> 6 hold and play card
            if (animation_stage > 5) {
                if (animation_stage == 15) // Card arrived at center, execute effects.
                    applyCardToPlayer(current_player_num, played_card_id);

                // draw in centre
                drawSprite(ArcomageGame.getCardRect(played_card_id), new Vec2i(272, 173));
                return;
            }

            // 5 set up move to table positon
            if (animation_stage == 5) {
                // find slots and update speeds
                anim_card_pos_playdiscard = new Vec2i(272, 173);
                int v17;
                for (v17 = 0; v17 < 10; ++v17)
                    if (shown_cards[v17].uCardId == -1)
                        break;
                anim_card_spd_playdiscard = new Vec2i((shown_cards[v17].table_pos.x() - 272) / 5,
                        (shown_cards[v17].table_pos.y() - 173) / 5);

                // draw card in position
                drawSprite(ArcomageGame.getCardRect(played_card_id), new Vec2i(272, 173));
                return;
            }

            // 4-> 1  move to table slot
            if (animation_stage > 0) {
                // update position and draw
                anim_card_pos_playdiscard = anim_card_pos_playdiscard.plus(anim_card_spd_playdiscard);
                drawSprite(ArcomageGame.getCardRect(played_card_id), anim_card_pos_playdiscard, colorTable.Gray);
                return;
            }

            // 0 draw in table pos and reset
            if (animation_stage == 0) {
                // find free table slot
                int v19;
                for (v19 = 0; v19 < 10; ++v19) {
                    if (shown_cards[v19].uCardId == -1) {
                        shown_cards[v19].uCardId = played_card_id;
                        break;
                    }
                }

                // update position and draw
                drawSprite(ArcomageGame.getCardRect(played_card_id), shown_cards[v19].table_pos, colorTable.Gray);

                // reset anim
                played_card_id = -1;
            }
        }
        // end play card anim
    }

    static int getPlayerHandCardCount(int player_num) {
        int card_count = 0;
        for (int i = 0; i < 10; ++i)
            if (am_Players[player_num].cards_at_hand[i] != -1)
                ++card_count;

        return card_count;
    }

    /**
     * Frames the cards in the human player's hand, highlighting the hovered one.
     *
     * @return                              Slot of the hovered card. With the mouse in control it's -1 if there's none.
     */
    static int drawCardsRectangles(int player_num) {
        // only do for the human player
        if (am_Players[player_num].IsHisTurn != 0) {
            // calc spacings and first card position
            int card_count = getPlayerHandCardCount(player_num);
            int card_spacing = (render.getClassicDimensions().w() - 96 * card_count) / (card_count + 1);
            int x = card_spacing;
            int card_offset = card_spacing + 96;

            // loop through hand of cards
            for (int hand_index = 0; hand_index < card_count; hand_index++) {
                // if there is a card
                if (am_Players[player_num].cards_at_hand[hand_index] != -1) {
                    // shift rectangle co ords
                    Vec2i position = new Vec2i(x, 327);
                    if (Player_Cards_Shift)
                        position = position.plus(am_Players[player_num].card_shift[hand_index]);
                    Recti pRect = new Recti(position.x(), position.y(), 96, 128);

                    // see if mouse is hovering
                    if (mouseControl && pRect.contains(pArcomageGame._mousePos)
                            || !mouseControl && current_card_slot_index == hand_index) {
                        Color color = canCardBePlayed(player_num, hand_index) ? colorTable.White : colorTable.Red;

                        // draw outline and return
                        drawRect(pRect, color, false);
                        return hand_index;
                    }

                    drawRect(pRect, colorTable.Black, false);

                    // shift offsets along a card width
                    x += card_offset;
                }
            }
        }

        if (!mouseControl)
            return Math.max(current_card_slot_index - 1, 0);
        // no card hovered
        return -1;
    }

    /**
     * @return                              Whether the card could be discarded and was.
     */
    static boolean discardCard(int player_num, int card_slot_index) {
        // check for valid card slot
        if (card_slot_index <= -1)
            return false;

        // can the card be discarded
        if (!pCards[am_Players[player_num].cards_at_hand[card_slot_index]].can_be_discarded)
            return false;

        // calc animation position and move speed
        anim_card_pos_playdiscard = handCardPosition(player_num, card_slot_index);

        // find first free table slot
        int table_slot = 0;
        if (!hide_card_anim_start) {
            for (table_slot = 0; table_slot < 10; ++table_slot)
                if (shown_cards[table_slot].uCardId == -1)
                    break;
        }

        anim_card_spd_playdiscard = new Vec2i(
                (shown_cards[table_slot].table_pos.x() - anim_card_pos_playdiscard.x()) / 10,
                (shown_cards[table_slot].table_pos.y() - anim_card_pos_playdiscard.y()) / 10);

        // play sound - set anim card and remove from player
        playSound(22);
        discarded_card_id = am_Players[player_num].cards_at_hand[card_slot_index];
        am_Players[player_num].cards_at_hand[card_slot_index] = -1;
        need_to_discard_card = false;

        return true;
    }

    /**
     * @return                              Whether the player could pay for the card and played it.
     */
    static boolean playCard(int player_num, int card_slot_num) {
        // check for valid card slot
        if (card_slot_num <= -1)
            return false;

        // can the card be played
        if (!canCardBePlayed(player_num, card_slot_num))
            return false;

        // calc animation position and move speed
        anim_card_pos_playdiscard = handCardPosition(player_num, card_slot_num);
        anim_card_spd_playdiscard = new Vec2i((272 - anim_card_pos_playdiscard.x()) / 5, -30); // -150 / 5

        // play sound and take resource cost
        ArcomageCard pCard = pCards[am_Players[player_num].cards_at_hand[card_slot_num]];
        playSound(23);
        am_Players[player_num].resource_bricks -= pCard.needed_bricks;
        am_Players[player_num].resource_beasts -= pCard.needed_beasts;
        am_Players[player_num].resource_gems -= pCard.needed_gems;

        // set anim card and remove from player
        played_card_id = am_Players[player_num].cards_at_hand[card_slot_num];
        am_Players[player_num].cards_at_hand[card_slot_num] = -1;

        return true;
    }

    private static Vec2i handCardPosition(int player_num, int card_slot) {
        int card_count = getPlayerHandCardCount(current_player_num);
        int card_spacing = (render.getClassicDimensions().w() - 96 * card_count) / (card_count + 1);
        Vec2i shift = am_Players[player_num].card_shift[card_slot];
        return new Vec2i(shift.x() + card_slot * (card_spacing + 96) + card_spacing, shift.y() + 327);
    }

    static boolean canCardBePlayed(int player_num, int hand_card_indx) {
        boolean result = true;
        ArcomagePlayer pPlayer = am_Players[player_num];
        ArcomageCard test_card = pCards[pPlayer.cards_at_hand[hand_card_indx]];

        // test card conditions
        if (test_card.needed_quarry_level > pPlayer.quarry_level)
            result = false;
        if (test_card.needed_magic_level > pPlayer.magic_level)
            result = false;
        if (test_card.needed_zoo_level > pPlayer.zoo_level)
            result = false;
        if (test_card.needed_bricks > pPlayer.resource_bricks)
            result = false;
        if (test_card.needed_gems > pPlayer.resource_gems)
            result = false;
        if (test_card.needed_beasts > pPlayer.resource_beasts)
            result = false;

        return result;
    }

    /**
     * Adds {@code VAL} to a player's stat, or raises it to the enemy's when {@code VAL} is 99. The change is stored
     * into {@code RES}.
     */
    private static void applyToPlayer(ArcomagePlayer player, ArcomagePlayer enemy, Stat field, int VAL,
                                        int[] RES) {
        if (VAL == 0)
            return;
        if (VAL == 99) {
            if (field.get(player) < field.get(enemy)) {
                field.set(player, field.get(enemy));
                RES[field.ordinal()] = field.get(enemy) - field.get(player); // Always 0, equalizing makes no sparks.
            }
        } else {
            field.set(player, Math.max(field.get(player) + VAL, 0));
            RES[field.ordinal()] = VAL;
        }
    }

    private static void applyToEnemy(ArcomagePlayer player, ArcomagePlayer enemy, Stat field, int VAL, int[] RES) {
        applyToPlayer(enemy, player, field, VAL, RES);
    }

    private static void applyToBoth(ArcomagePlayer player, ArcomagePlayer enemy, Stat field, int VAL, int[] RES_P,
                                      int[] RES_E) {
        if (VAL == 0)
            return;
        if (VAL == 99) {
            if (field.get(player) != field.get(enemy)) {
                if (field.get(player) <= field.get(enemy)) {
                    field.set(player, field.get(enemy));
                    RES_P[field.ordinal()] = field.get(enemy) - field.get(player);
                } else {
                    field.set(enemy, field.get(player));
                    RES_E[field.ordinal()] = field.get(player) - field.get(enemy);
                }
            }
        } else {
            field.set(player, Math.max(field.get(player) + VAL, 0));
            field.set(enemy, Math.max(field.get(enemy) + VAL, 0));
            RES_P[field.ordinal()] = VAL;
            RES_E[field.ordinal()] = VAL;
        }
    }

    static void applyCardToPlayer(int player_num, int uCardID) {
        ArcomagePlayer player = am_Players[player_num];
        int enemy_num = (player_num + 1) % 2;
        ArcomagePlayer enemy = am_Players[enemy_num];
        ArcomageCard pCard = pCards[uCardID];

        int buildings_e = 0;
        int buildings_p = 0;
        int dmg_e = 0;
        int dmg_p = 0;
        int[] res_p = new int[Stat.values().length];
        int[] res_e = new int[Stat.values().length];

        boolean desired_effects = switch (pCard.compare_param) {
            case CHECK_LESSER_QUARRY -> player.quarry_level < enemy.quarry_level; // Mother Lode & Copping the Tech
            case CHECK_LESSER_MAGIC -> player.magic_level < enemy.magic_level; // Parity
            case CHECK_LESSER_ZOO -> player.zoo_level < enemy.zoo_level;
            case CHECK_EQUAL_QUARRY -> player.quarry_level == enemy.quarry_level;
            case CHECK_EQUAL_MAGIC -> player.magic_level == enemy.magic_level;
            case CHECK_EQUAL_ZOO -> player.zoo_level == enemy.zoo_level;
            case CHECK_GREATER_QUARRY -> player.quarry_level > enemy.quarry_level;
            case CHECK_GREATER_MAGIC -> player.magic_level > enemy.magic_level; // Unicorn
            case CHECK_GREATER_ZOO -> player.zoo_level > enemy.zoo_level;
            case CHECK_NO_WALL -> player.wall_height == 0; // Foundations
            case CHECK_HAVE_WALL -> player.wall_height != 0;
            case CHECK_ENEMY_HAS_NO_WALL -> enemy.wall_height == 0; // Spizzer
            case CHECK_ENEMY_HAS_WALL -> enemy.wall_height != 0; // Corrosion Cloud
            case CHECK_LESSER_WALL -> player.wall_height < enemy.wall_height;
            case CHECK_LESSER_TOWER -> player.tower_height < enemy.tower_height;
            case CHECK_EQUAL_WALL -> player.wall_height == enemy.wall_height;
            case CHECK_EQUAL_TOWER -> player.tower_height == enemy.tower_height;
            case CHECK_GREATER_WALL -> player.wall_height > enemy.wall_height; // Elven Archers
            case CHECK_GREATER_TOWER -> player.tower_height > enemy.tower_height;
            case CHECK_ALWAYS_PRIMARY -> true;
            case CHECK_ALWAYS_SECONDARY -> false;
        };

        if (desired_effects) {
            num_actions_left = pCard.draw_extra_card_count + (pCard.field_30 == 1 ? 1 : 0);
            num_cards_to_discard = pCard.draw_extra_card_count;
            for (int i = 0; i < pCard.draw_extra_card_count; i++)
                getNextCardFromDeck(player_num);

            need_to_discard_card = getPlayerHandCardCount(player_num) > minimum_cards_at_hand;

            applyToPlayer(player, enemy, Stat.QUARRY_LEVEL, pCard.to_player_quarry_lvl, res_p);
            applyToPlayer(player, enemy, Stat.MAGIC_LEVEL, pCard.to_player_magic_lvl, res_p);
            applyToPlayer(player, enemy, Stat.ZOO_LEVEL, pCard.to_player_zoo_lvl, res_p);
            applyToPlayer(player, enemy, Stat.BRICKS, pCard.to_player_bricks, res_p);
            applyToPlayer(player, enemy, Stat.GEMS, pCard.to_player_gems, res_p);
            applyToPlayer(player, enemy, Stat.BEASTS, pCard.to_player_beasts, res_p);
            if (pCard.to_player_buildings != 0) {
                dmg_p = applyDamageToBuildings(player_num, pCard.to_player_buildings);
                buildings_p = pCard.to_player_buildings - dmg_p;
            }
            applyToPlayer(player, enemy, Stat.WALL_HEIGHT, pCard.to_player_wall, res_p);
            applyToPlayer(player, enemy, Stat.TOWER_HEIGHT, pCard.to_player_tower, res_p);

            applyToEnemy(player, enemy, Stat.QUARRY_LEVEL, pCard.to_enemy_quarry_lvl, res_e);
            applyToEnemy(player, enemy, Stat.MAGIC_LEVEL, pCard.to_enemy_magic_lvl, res_e);
            applyToEnemy(player, enemy, Stat.ZOO_LEVEL, pCard.to_enemy_zoo_lvl, res_e);
            applyToEnemy(player, enemy, Stat.BRICKS, pCard.to_enemy_bricks, res_e);
            applyToEnemy(player, enemy, Stat.GEMS, pCard.to_enemy_gems, res_e);
            applyToEnemy(player, enemy, Stat.BEASTS, pCard.to_enemy_beasts, res_e);
            if (pCard.to_enemy_buildings != 0) {
                dmg_e = applyDamageToBuildings(enemy_num, pCard.to_enemy_buildings);
                buildings_e = pCard.to_enemy_buildings - dmg_e;
            }
            applyToEnemy(player, enemy, Stat.WALL_HEIGHT, pCard.to_enemy_wall, res_e);
            applyToEnemy(player, enemy, Stat.TOWER_HEIGHT, pCard.to_enemy_tower, res_e);

            applyToBoth(player, enemy, Stat.QUARRY_LEVEL, pCard.to_pl_enm_quarry_lvl, res_p, res_e);
            applyToBoth(player, enemy, Stat.MAGIC_LEVEL, pCard.to_pl_enm_magic_lvl, res_p, res_e);
            applyToBoth(player, enemy, Stat.ZOO_LEVEL, pCard.to_pl_enm_zoo_lvl, res_p, res_e);
            applyToBoth(player, enemy, Stat.BRICKS, pCard.to_pl_enm_bricks, res_p, res_e);
            applyToBoth(player, enemy, Stat.GEMS, pCard.to_pl_enm_gems, res_p, res_e);
            applyToBoth(player, enemy, Stat.BEASTS, pCard.to_pl_enm_beasts, res_p, res_e);
            if (pCard.to_pl_enm_buildings != 0) {
                dmg_p = applyDamageToBuildings(player_num, pCard.to_pl_enm_buildings);
                dmg_e = applyDamageToBuildings(enemy_num, pCard.to_pl_enm_buildings);
                buildings_p = pCard.to_pl_enm_buildings - dmg_p;
                buildings_e = pCard.to_pl_enm_buildings - dmg_e;
            }
            applyToBoth(player, enemy, Stat.WALL_HEIGHT, pCard.to_pl_enm_wall, res_p, res_e);
            applyToBoth(player, enemy, Stat.TOWER_HEIGHT, pCard.to_pl_enm_tower, res_p, res_e);
        } else {
            num_actions_left = pCard.can_draw_extra_card2 + (pCard.field_4D == 1 ? 1 : 0);
            num_cards_to_discard = pCard.can_draw_extra_card2;
            for (int i = 0; i < pCard.can_draw_extra_card2; i++)
                getNextCardFromDeck(player_num);

            need_to_discard_card = getPlayerHandCardCount(player_num) > minimum_cards_at_hand;

            applyToPlayer(player, enemy, Stat.QUARRY_LEVEL, pCard.to_player_quarry_lvl2, res_p);
            applyToPlayer(player, enemy, Stat.MAGIC_LEVEL, pCard.to_player_magic_lvl2, res_p);
            applyToPlayer(player, enemy, Stat.ZOO_LEVEL, pCard.to_player_zoo_lvl2, res_p);
            applyToPlayer(player, enemy, Stat.BRICKS, pCard.to_player_bricks2, res_p);
            applyToPlayer(player, enemy, Stat.GEMS, pCard.to_player_gems2, res_p);
            applyToPlayer(player, enemy, Stat.BEASTS, pCard.to_player_beasts2, res_p);
            if (pCard.to_player_buildings2 != 0) {
                dmg_p = applyDamageToBuildings(player_num, pCard.to_player_buildings2);
                buildings_p = pCard.to_player_buildings2 - dmg_p;
            }
            applyToPlayer(player, enemy, Stat.WALL_HEIGHT, pCard.to_player_wall2, res_p);
            applyToPlayer(player, enemy, Stat.TOWER_HEIGHT, pCard.to_player_tower2, res_p);

            applyToEnemy(player, enemy, Stat.QUARRY_LEVEL, pCard.to_enemy_quarry_lvl2, res_e);
            applyToEnemy(player, enemy, Stat.MAGIC_LEVEL, pCard.to_enemy_magic_lvl2, res_e);
            applyToEnemy(player, enemy, Stat.ZOO_LEVEL, pCard.to_enemy_zoo_lvl2, res_e);
            applyToEnemy(player, enemy, Stat.BRICKS, pCard.to_enemy_bricks2, res_e);
            applyToEnemy(player, enemy, Stat.GEMS, pCard.to_enemy_gems2, res_e);
            applyToEnemy(player, enemy, Stat.BEASTS, pCard.to_enemy_beasts2, res_e);
            if (pCard.to_enemy_buildings2 != 0) {
                dmg_e = applyDamageToBuildings(enemy_num, pCard.to_enemy_buildings2);
                buildings_e = pCard.to_enemy_buildings2 - dmg_e;
            }
            applyToEnemy(player, enemy, Stat.WALL_HEIGHT, pCard.to_enemy_wall2, res_e);
            applyToEnemy(player, enemy, Stat.TOWER_HEIGHT, pCard.to_enemy_tower2, res_e);

            applyToBoth(player, enemy, Stat.QUARRY_LEVEL, pCard.to_pl_enm_quarry_lvl2, res_p, res_e);
            applyToBoth(player, enemy, Stat.MAGIC_LEVEL, pCard.to_pl_enm_magic_lvl2, res_p, res_e);
            applyToBoth(player, enemy, Stat.ZOO_LEVEL, pCard.to_pl_enm_zoo_lvl2, res_p, res_e);
            applyToBoth(player, enemy, Stat.BRICKS, pCard.to_pl_enm_bricks2, res_p, res_e);
            applyToBoth(player, enemy, Stat.GEMS, pCard.to_pl_enm_gems2, res_p, res_e);
            applyToBoth(player, enemy, Stat.BEASTS, pCard.to_pl_enm_beasts2, res_p, res_e);
            if (pCard.to_pl_enm_buildings2 != 0) {
                dmg_p = applyDamageToBuildings(player_num, pCard.to_pl_enm_buildings2);
                dmg_e = applyDamageToBuildings(enemy_num, pCard.to_pl_enm_buildings2);
                buildings_p = pCard.to_pl_enm_buildings2 - dmg_p;
                buildings_e = pCard.to_pl_enm_buildings2 - dmg_e;
            }
            applyToBoth(player, enemy, Stat.WALL_HEIGHT, pCard.to_pl_enm_wall2, res_p, res_e);
            applyToBoth(player, enemy, Stat.TOWER_HEIGHT, pCard.to_pl_enm_tower2, res_p, res_e);
        }

        int quarry_p = res_p[Stat.QUARRY_LEVEL.ordinal()];
        int quarry_e = res_e[Stat.QUARRY_LEVEL.ordinal()];
        int magic_p = res_p[Stat.MAGIC_LEVEL.ordinal()];
        int magic_e = res_e[Stat.MAGIC_LEVEL.ordinal()];
        int zoo_p = res_p[Stat.ZOO_LEVEL.ordinal()];
        int zoo_e = res_e[Stat.ZOO_LEVEL.ordinal()];
        int bricks_p = res_p[Stat.BRICKS.ordinal()];
        int bricks_e = res_e[Stat.BRICKS.ordinal()];
        int gems_p = res_p[Stat.GEMS.ordinal()];
        int gems_e = res_e[Stat.GEMS.ordinal()];
        int beasts_p = res_p[Stat.BEASTS.ordinal()];
        int beasts_e = res_e[Stat.BEASTS.ordinal()];
        int wall_p = res_p[Stat.WALL_HEIGHT.ordinal()];
        int wall_e = res_e[Stat.WALL_HEIGHT.ordinal()];
        int tower_p = res_p[Stat.TOWER_HEIGHT.ordinal()];
        int tower_e = res_e[Stat.TOWER_HEIGHT.ordinal()];

        // call sound if required
        if (quarry_p > 0 || quarry_e > 0) playSound(30);
        if (quarry_p < 0 || quarry_e < 0) playSound(31);
        if (magic_p > 0 || magic_e > 0) playSound(33);
        if (magic_p < 0 || magic_e < 0) playSound(34);
        if (zoo_p > 0 || zoo_e > 0) playSound(36);
        if (zoo_p < 0 || zoo_e < 0) playSound(37);
        if (bricks_p > 0 || bricks_e > 0) playSound(39);
        if (bricks_p < 0 || bricks_e < 0) playSound(40);
        if (gems_p > 0 || gems_e > 0) playSound(42);
        if (gems_p < 0 || gems_e < 0) playSound(43);
        if (beasts_p > 0 || beasts_e > 0) playSound(45);
        if (beasts_p < 0 || beasts_e < 0) playSound(46);
        if (buildings_p != 0 || buildings_e != 0 || dmg_p != 0 || dmg_e != 0) playSound(48);
        if (wall_p > 0 || wall_e > 0) playSound(49);
        if (wall_p < 0 || wall_e < 0) playSound(50);
        if (tower_p > 0 || tower_e > 0) playSound(52);
        if (tower_p < 0 || tower_e < 0) playSound(53);

        // call spark effect if required
        int[] values = {
            quarry_p, quarry_e, magic_p, magic_e, zoo_p, zoo_e, bricks_p, bricks_e, gems_p, gems_e, beasts_p,
            beasts_e, wall_p, wall_e, tower_p, tower_e, dmg_p, buildings_p, dmg_e, buildings_e
        };
        Vec2i[] explos_coords = player_num != 0 ? EXPLOSION_COORDS_PLAYER_1 : EXPLOSION_COORDS_PLAYER_0;
        for (int i = 0; i < values.length; i++)
            if (values[i] != 0)
                newExplosionEffect(explos_coords[i], values[i]);
    }

    private static final Vec2i[] EXPLOSION_COORDS_PLAYER_1 = {
        new Vec2i(573, 92), new Vec2i(26, 92), new Vec2i(573, 164), new Vec2i(26, 164), new Vec2i(573, 236),
        new Vec2i(26, 236), new Vec2i(563, 114), new Vec2i(16, 114), new Vec2i(563, 186), new Vec2i(16, 186),
        new Vec2i(563, 258), new Vec2i(16, 258), new Vec2i(442, 296), new Vec2i(180, 296), new Vec2i(514, 296),
        new Vec2i(122, 296), new Vec2i(442, 296), new Vec2i(514, 296), new Vec2i(180, 296), new Vec2i(122, 296)
    };

    private static final Vec2i[] EXPLOSION_COORDS_PLAYER_0 = {
        new Vec2i(26, 92), new Vec2i(573, 92), new Vec2i(26, 164), new Vec2i(573, 164), new Vec2i(26, 236),
        new Vec2i(573, 236), new Vec2i(16, 114), new Vec2i(563, 114), new Vec2i(16, 186), new Vec2i(563, 186),
        new Vec2i(16, 258), new Vec2i(563, 258), new Vec2i(180, 296), new Vec2i(442, 296), new Vec2i(122, 296),
        new Vec2i(514, 296), new Vec2i(180, 296), new Vec2i(122, 296), new Vec2i(442, 296), new Vec2i(514, 296)
    };

    /**
     * @param damage                        Negative change to the wall, the part the wall can't take goes to the tower.
     * @return                              Change that the wall took.
     */
    static int applyDamageToBuildings(int player_num, int damage) {
        int wall = am_Players[player_num].wall_height;
        int result;

        if (wall >= -damage) { // wall absorbs all damage
            result = damage;
            am_Players[player_num].wall_height += damage;
        } else {
            damage += wall; // reduce damage by size of wall
            am_Players[player_num].wall_height = 0;
            result = -wall;
            am_Players[player_num].tower_height += damage; // apply remaining to tower
        }

        if (am_Players[player_num].tower_height < 0)
            am_Players[player_num].tower_height = 0;

        return result;
    }

    private static int mostPlentifulResource(ArcomagePlayer player) {
        int result = player.resource_bricks; // bricks are the most plentiful
        if (player.resource_gems > player.resource_bricks && player.resource_gems > player.resource_beasts) {
            result = player.resource_gems;
        } else if (player.resource_beasts > player.resource_gems && player.resource_beasts > player.resource_bricks) {
            result = player.resource_beasts;
        }
        return result;
    }

    /**
     * Decides who won and how, and records the result for the party.
     */
    static void gameResultsApply() {
        int winner = -1;
        int victory_type = -1;

        int tower0 = am_Players[0].tower_height;
        int tower1 = am_Players[1].tower_height;

        // Check if a tower was built.
        if (tower0 < max_tower_height && tower1 >= max_tower_height) { // ours is not built, the enemy's is
            winner = 2; // player 2 (the enemy) wins
            victory_type = 0;
        } else if (tower0 >= max_tower_height && tower1 < max_tower_height) { // ours is built, the enemy's is not
            winner = 1; // player 1 (us) wins
            victory_type = 0;
        } else if (tower0 >= max_tower_height && tower1 >= max_tower_height) { // both are built
            if (tower0 == tower1) { // equal height
                winner = 0; // nobody wins
                victory_type = 4; // draw
            } else { // heights differ
                winner = (tower0 <= tower1 ? 1 : 0) + 1; // taller tower wins
                victory_type = 0;
            }
        }

        // Check if a tower was destroyed.
        if (tower0 <= 0 && tower1 > 0) { // ours is destroyed, the enemy's is not
            winner = 2;
            victory_type = 2; // won by tower destruction
        } else if (tower0 > 0 && tower1 <= 0) { // the enemy's is destroyed, ours is not
            winner = 1;
            victory_type = 2;
        } else if (tower0 <= 0 && tower1 <= 0) { // both are destroyed
            if (tower0 == tower1) { // equal tower height
                if (am_Players[0].wall_height == am_Players[1].wall_height) { // equal wall height
                    winner = 0;
                    victory_type = 4;
                } else { // wall heights differ
                    winner = (am_Players[0].wall_height <= am_Players[1].wall_height ? 1 : 0) + 1; // taller wall wins
                    victory_type = 1; // won on wall height tiebreak
                }
            } else { // tower heights differ
                winner = (tower0 <= tower1 ? 1 : 0) + 1; // taller tower wins
                victory_type = 2; // won by tower destruction
            }
        }

        // Check if the resource goal was reached.
        int pl_resource = mostPlentifulResource(am_Players[0]);
        int en_resource = mostPlentifulResource(am_Players[1]);

        // Compare the players' resources.
        if (winner == -1 && victory_type == -1) { // no winner on towers
            if (pl_resource < max_resources_amount && en_resource >= max_resources_amount) { // the enemy reached it
                winner = 2;
                victory_type = 3; // won by resource goal
            } else if (pl_resource >= max_resources_amount && en_resource < max_resources_amount) { // we reached it
                winner = 1;
                victory_type = 3;
            } else if (pl_resource >= max_resources_amount && en_resource >= max_resources_amount) { // both did
                if (pl_resource == en_resource) { // equal resources
                    winner = 0; // nobody wins
                    victory_type = 4; // draw
                } else {
                    winner = (pl_resource <= en_resource ? 1 : 0) + 1; // whoever has more wins
                    victory_type = 3;
                }
            }
        } else if (winner == 0 && victory_type == 4) { // draw so far
            if (pl_resource != en_resource) { // resources differ
                winner = (pl_resource <= en_resource ? 1 : 0) + 1; // whoever has more wins
                victory_type = 5; // won on resource tiebreak
            } else { // equal resources
                winner = 0; // nobody wins
                victory_type = 4; // draw
            }
        }

        pArcomageGame._victoryType = victory_type;
        pArcomageGame._gameWinner = winner;
        if (winner == 1) {
            HouseId houseId = deps.speakingHouse();
            if (isArcomageTavern(houseId)) {
                if (!pParty.pArcomageWins.get(houseId)) {
                    pParty.pArcomageWins.set(houseId, true);
                    pParty.partyFindsGold((int) (houseTable.get(houseId).fPriceMultiplier * 100), GOLD_RECEIVE_SHARE);
                }
            }

            // arcomage quest test
            int tavern_num = 0;
            for (HouseId i : allArcomageTaverns()) {
                if (!pParty.pArcomageWins.get(i))
                    break;
                tavern_num++;
            }
            if (tavern_num == allArcomageTaverns().size())
                pParty._questBits.set(QBIT_ARCOMAGE_CHAMPION);

            for (int i = 0; i < 4; ++i)
                if (!pParty.pCharacters[i]._achievedAwardsBits.test(AWARD_FINE))
                    pParty.pCharacters[i]._achievedAwardsBits.set(AWARD_ARCOMAGE_WINS);
            ++pParty.uNumArcomageWins;
            if (pParty.uNumArcomageWins > 1000000)
                pParty.uNumArcomageWins = 1000000;
        } else { // loss or draw
            for (int i = 0; i < 4; ++i)
                if (!pParty.pCharacters[i]._achievedAwardsBits.test(AWARD_FINE))
                    pParty.pCharacters[i]._achievedAwardsBits.set(AWARD_ARCOMAGE_LOSES);
            ++pParty.uNumArcomageLoses;
            if (pParty.uNumArcomageLoses > 1000000)
                pParty.uNumArcomageLoses = 1000000;
        }
    }

    static void setStartConditions() {
        ArcomageStartConditions st_cond = start_conditions.get(deps.speakingHouse());

        // set start conditions
        start_tower_height = st_cond.tower_height();
        start_wall_height = st_cond.wall_height();
        start_quarry_level = st_cond.quarry_level() - 1;
        start_magic_level = st_cond.magic_level() - 1;
        start_zoo_level = st_cond.zoo_level() - 1;
        start_bricks_amount = st_cond.bricks_amount();
        start_gems_amount = st_cond.gems_amount();
        start_beasts_amount = st_cond.beasts_amount();
        // win conditions
        max_tower_height = st_cond.max_tower();
        max_resources_amount = st_cond.max_resources();
        // opponent skill level
        opponent_mastery = st_cond.mastery_lvl();

        // bonus acts as min level
        minimum_cards_at_hand = 5;
        quarry_bonus = 1;
        magic_bonus = 1;
        zoo_bonus = 1;
    }

    static void amDrawText(String str, Vec2i pXY) {
        deps.drawText(new Vec2i(pXY.x(), pXY.y() - (deps.getHeight() - 3) / 2 + 3), colorTable.White, str);
    }

    static void drawRect(Recti pRect, Color uColor, boolean bSolidFill) {
        if (bSolidFill) {
            render.fillRect(pRect, uColor);
        } else {
            render.beginLines2D();
            render.rasterLine2D(pRect.topLeft(), pRect.topRight(), uColor);
            render.rasterLine2D(pRect.topRight(), pRect.bottomRight(), uColor);
            render.rasterLine2D(pRect.bottomRight(), pRect.bottomLeft(), uColor);
            render.rasterLine2D(pRect.bottomLeft(), pRect.topLeft(), uColor);
            render.endLines2D();
        }
    }
}
