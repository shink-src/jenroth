package org.jenroth.arcomage;

import static org.jenroth.engine.random.EngineRandom.vrng;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

/**
 * Spark burst drawn when a card changes a player's stats.
 */
public final class explosion_effect_struct {
    public static final class spark_point_struct {
        public int spark_remaining_life = 0;
        public Vec2i spark_position = new Vec2i();
        public float spark_x_pos = 0;
        public float spark_y_pos = 0;
        public float spark_x_speed = 0;
        public float spark_y_speed = 0;
    }

    public static final class effect_params_struct {
        public Recti effect_area = new Recti();
        public int unused_param_1 = 0;
        public int unused_param_2 = 0;
        public int unused_param_3 = 0;
        public float gravity_acc = 0;
        public int spark_array_size = 0;
        public int create_per_frame = 0;
        public float unused_acc_1 = 0;
        public float unused_acc_2 = 0;
        public int min_lifespan = 0;
        public int max_lifespan = 0;
        public spark_point_struct[] sparks_array = null;
    }

    private static final int SIG_MEMALOC = 0x67707274; // Memory allocated.
    private static final int SIG_MEMFREE = 0x78787878; // Memory freed.

    public int mem_signature = 0;
    public int spark_array_size = 0;
    public int remaining_sparks_to_init = 0;
    public int start_x_min = 0;
    public int start_y_max = 0;
    public int start_x_max = 0;
    public int start_y_min = 0;
    public int unused_param_1 = 0;
    public int unused_param_2 = 0;
    public int unused_param_3 = 0;
    public float gravity = 0;
    public int num_init_per_cycle = 0;
    public int prev_init_overflow = 0;
    public int unused_acc_1 = 0;
    public int unused_acc_2 = 0;
    public int min_lifespan = 0;
    public int max_lifespan = 0;
    public int unused_param_4 = 0;
    public int unused_param_5 = 0;
    public int unused_param_6 = 0;
    public int unused_param_7 = 0;
    public spark_point_struct[] spark_array_ptr = null;
    public boolean effect_active = false;
    public boolean params_filled = false;
    public int unused_param_8 = 0;
    public int unused_param_9 = 0;

    public static explosion_effect_struct New() {
        explosion_effect_struct result = new explosion_effect_struct();
        result.mem_signature = SIG_MEMALOC;
        return result;
    }

    /**
     * @return                              0 on success, 2 if already freed.
     */
    public int Free() {
        if (mem_signature == SIG_MEMALOC) {
            mem_signature = SIG_MEMFREE;
            return 0;
        }

        return 2;
    }

    /**
     * @param params                        Effect parameters, the effect keeps using {@code sparks_array}.
     * @return                              0 on success, 2 if already freed.
     */
    public int StartFill(effect_params_struct params) {
        if (mem_signature == SIG_MEMALOC) {
            spark_array_size = params.spark_array_size;
            start_x_min = params.effect_area.x();
            start_x_max = params.effect_area.x() + params.effect_area.w();
            start_y_min = params.effect_area.y();
            start_y_max = params.effect_area.y() + params.effect_area.h();
            unused_param_1 = params.unused_param_1;
            unused_param_2 = params.unused_param_2;
            unused_param_3 = params.unused_param_3;
            gravity = params.gravity_acc;
            num_init_per_cycle = params.create_per_frame;
            unused_acc_1 = (int) (params.unused_acc_1 * 65536.0);
            min_lifespan = params.min_lifespan;
            max_lifespan = params.max_lifespan;
            spark_array_ptr = params.sparks_array;
            params_filled = true;
            return 0;
        }

        return 2;
    }

    /**
     * @param stop_init                     Stop creating new sparks.
     * @param wipe                          Also remove the sparks that are still alive.
     * @return                              0 on success, 2 if already freed.
     */
    public int Clear(boolean stop_init, boolean wipe) {
        if (mem_signature == SIG_MEMALOC) {
            if (stop_init) {
                remaining_sparks_to_init = 0;
                prev_init_overflow = 0;
            }
            if (params_filled && wipe) {
                for (int i = 0; i < spark_array_size; ++i)
                    spark_array_ptr[i].spark_remaining_life = 0;
                effect_active = false;
            }
            return 0;
        }

        return 2;
    }

    /**
     * Moves the live sparks by one frame and creates new ones.
     *
     * @return                              0 on success, 2 if already freed.
     */
    public int UpdateEffect() {
        if (mem_signature != SIG_MEMALOC)
            return 2;

        int total_to_init = 0;
        if (remaining_sparks_to_init > 0) {
            total_to_init = prev_init_overflow + num_init_per_cycle;
            if (total_to_init > remaining_sparks_to_init)
                total_to_init = remaining_sparks_to_init;
        }

        if (total_to_init >= 1 || effect_active) {
            boolean active_check = false;
            for (int i = 0; i < spark_array_size; i++) {
                spark_point_struct spark_ptr = spark_array_ptr[i];
                if (spark_ptr.spark_remaining_life > 0) {
                    --spark_ptr.spark_remaining_life;
                    spark_ptr.spark_x_pos += spark_ptr.spark_x_speed;
                    spark_ptr.spark_y_speed += gravity;
                    spark_ptr.spark_y_pos += spark_ptr.spark_y_speed;
                    spark_ptr.spark_position = new Vec2i((int) spark_ptr.spark_x_pos, (int) spark_ptr.spark_y_pos);
                    active_check = true;
                } else if (total_to_init >= 1) {
                    spark_ptr.spark_remaining_life = vrng.randomInSegment(min_lifespan, max_lifespan);
                    spark_ptr.spark_x_speed = vrng.random(17) - 8;
                    spark_ptr.spark_y_speed = vrng.random(17) - 8;
                    spark_ptr.spark_x_pos = vrng.randomInSegment(start_x_min, start_x_max - 1);
                    spark_ptr.spark_y_pos = vrng.randomInSegment(start_y_min - 1, start_y_max);
                    spark_ptr.spark_position = new Vec2i((int) spark_ptr.spark_x_pos, (int) spark_ptr.spark_y_pos);
                    --remaining_sparks_to_init;
                    --total_to_init;
                    active_check = true;
                }
            }

            effect_active = active_check;
            prev_init_overflow = total_to_init;
        }
        return 0;
    }

    /**
     * @return                              0 if the effect is over, 1 if it still has sparks to create, 2 if its last
     *                                      sparks are still flying, 3 if already freed.
     */
    public int IsEffectActive() {
        if (mem_signature == SIG_MEMALOC) {
            if (remaining_sparks_to_init <= 0) {
                return effect_active ? 2 : 0;
            } else {
                return 1;
            }
        }

        return 3;
    }
}
