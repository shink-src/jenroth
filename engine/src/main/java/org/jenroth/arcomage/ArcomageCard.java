package org.jenroth.arcomage;

/**
 * Card description. Fields without a suffix apply when the card's condition holds, fields with a {@code 2} suffix when
 * it doesn't. {@code to_pl_enm} applies to both players, and a value of 99 equalizes the two players' values.
 */
public final class ArcomageCard {
    public String pCardName;
    public int slot = 0; // Position of the card picture in the sprite sheet, encoded as 'YX'.
    public byte card_resource_type = 0; // 1 is brick, 2 is gems, 3 is beasts.
    public byte needed_quarry_level = 0;
    public byte needed_magic_level = 0;
    public byte needed_zoo_level = 0;
    public byte needed_bricks = 0;
    public byte needed_gems = 0;
    public byte needed_beasts = 0;
    public boolean can_be_discarded = true;
    public ArcomageCheck compare_param = ArcomageCheck.CHECK_ALWAYS_PRIMARY;
    public byte field_30 = 0; // Play again.
    public byte draw_extra_card_count = 0;
    public byte to_player_quarry_lvl = 0;
    public byte to_player_magic_lvl = 0;
    public byte to_player_zoo_lvl = 0;
    public byte to_player_bricks = 0;
    public byte to_player_gems = 0;
    public byte to_player_beasts = 0;
    public byte to_player_buildings = 0;
    public byte to_player_wall = 0;
    public byte to_player_tower = 0;
    public byte to_enemy_quarry_lvl = 0;
    public byte to_enemy_magic_lvl = 0;
    public byte to_enemy_zoo_lvl = 0;
    public byte to_enemy_bricks = 0;
    public byte to_enemy_gems = 0;
    public byte to_enemy_beasts = 0;
    public byte to_enemy_buildings = 0;
    public byte to_enemy_wall = 0;
    public byte to_enemy_tower = 0;
    public byte to_pl_enm_quarry_lvl = 0;
    public byte to_pl_enm_magic_lvl = 0;
    public byte to_pl_enm_zoo_lvl = 0;
    public byte to_pl_enm_bricks = 0;
    public byte to_pl_enm_gems = 0;
    public byte to_pl_enm_beasts = 0;
    public byte to_pl_enm_buildings = 0;
    public byte to_pl_enm_wall = 0;
    public byte to_pl_enm_tower = 0;
    public byte field_4D = 0; // Play again, when the condition doesn't hold.
    public byte can_draw_extra_card2 = 0;
    public byte to_player_quarry_lvl2 = 0;
    public byte to_player_magic_lvl2 = 0;
    public byte to_player_zoo_lvl2 = 0;
    public byte to_player_bricks2 = 0;
    public byte to_player_gems2 = 0;
    public byte to_player_beasts2 = 0;
    public byte to_player_buildings2 = 0;
    public byte to_player_wall2 = 0;
    public byte to_player_tower2 = 0;
    public byte to_enemy_quarry_lvl2 = 0;
    public byte to_enemy_magic_lvl2 = 0;
    public byte to_enemy_zoo_lvl2 = 0;
    public byte to_enemy_bricks2 = 0;
    public byte to_enemy_gems2 = 0;
    public byte to_enemy_beasts2 = 0;
    public byte to_enemy_buildings2 = 0;
    public byte to_enemy_wall2 = 0;
    public byte to_enemy_tower2 = 0;
    public byte to_pl_enm_quarry_lvl2 = 0;
    public byte to_pl_enm_magic_lvl2 = 0;
    public byte to_pl_enm_zoo_lvl2 = 0;
    public byte to_pl_enm_bricks2 = 0;
    public byte to_pl_enm_gems2 = 0;
    public byte to_pl_enm_beasts2 = 0;
    public byte to_pl_enm_buildings2 = 0;
    public byte to_pl_enm_wall2 = 0;
    public byte to_pl_enm_tower2 = 0;
    public byte field_6A = 0; // Unused.
    public byte field_6B = 0; // Unused.

    public ArcomageCard(String pCardName, int slot, int card_resource_type) {
        this.pCardName = pCardName;
        this.slot = slot;
        this.card_resource_type = (byte) card_resource_type;
    }
}
