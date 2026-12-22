package org.jenroth.arcomage;

import static org.jenroth.arcomage.Arcomage.*;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.data.SoundId.*;
import static org.jenroth.engine.data.SoundPlaybackMode.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.io.InputAction.*;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;

public class ArcomageGame {
    public enum ArcomageMessageType {
        ARCO_MSG_NULL,

        ARCO_MSG_ESCAPE,
        ARCO_MSG_PLAYCARD,
        ARCO_MSG_DISCARD,
        ARCO_MSG_LEFT,
        ARCO_MSG_RIGHT,
    }

    public static final class ArcomageGame_InputMSG {
        public ArcomageMessageType am_input_type = ArcomageMessageType.ARCO_MSG_NULL;
        public PlatformKey am_input_key = PlatformKey.KEY_NONE;
    }

    // TODO(captainurist): advance the Arcomage animations with time, they advance once per frame now, so the
    //                     frame rate decides how fast the game plays.
    // TODO(captainurist): drop this, fps_limit in config should be the only target fps.
    public int _targetFPS = 32;

    public final ArcomageGame_InputMSG _amMsg = new ArcomageGame_InputMSG();
    public Vec2i _mousePos = new Vec2i();

    public GraphicsImage pGameBackground = null;
    public GraphicsImage pSprites = null;

    public int _gameWinner = 0; // 0 = none, 1 = player, 2 = enemy
    public int _victoryType = 0;
    public String _player1Name = "Player";
    public String _player2Name = "Enemy";

    public boolean _forceExit = false;
    public boolean _gameOver = false;
    public boolean _checkExit = false;
    public boolean _gameInProgress = false;

    public static boolean LoadSprites() {
        // load layout sprite
        pArcomageGame.pSprites = assets.getIcon("sprites.pcx");
        return true;
    }

    /**
     * Processes window messages and reads the input they produced.
     *
     * @param a1                            Unused.
     * @param a2                            Receives the input message.
     * @return                              Whether there was any input.
     */
    public static boolean MsgLoop(int a1, ArcomageGame_InputMSG a2) {
        // blank message input
        pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_NULL;
        pArcomageGame._amMsg.am_input_key = PlatformKey.KEY_NONE;

        deps.processMessages();

        a2.am_input_type = pArcomageGame._amMsg.am_input_type;
        a2.am_input_key = pArcomageGame._amMsg.am_input_key;
        return pArcomageGame._amMsg.am_input_type != ArcomageMessageType.ARCO_MSG_NULL;
    }

    public static void playSound(int event_id) {
        SoundId play_sound_id;

        switch (event_id) {
            case 40, 43, 46 -> play_sound_id = SOUND_bricks_down;
            case 39, 41, 42, 44, 45, 47 -> play_sound_id = SOUND_bricks_up;
            case 0, 12, 14, 15, 16, 48, 50, 53 -> play_sound_id = SOUND_damage;
            case 21, 22, 23 -> play_sound_id = SOUND_deal;
            case 56 -> play_sound_id = SOUND_defeat;
            case 31, 34, 37 -> play_sound_id = SOUND_querry_up;
            case 1, 30, 32, 33, 35, 36, 38 -> play_sound_id = SOUND_querry_down;
            case 20 -> play_sound_id = SOUND_shuffle;
            case 3 -> play_sound_id = SOUND_title;
            case 52, 54 -> play_sound_id = SOUND_tower_up;
            case 10, 11, 13 -> play_sound_id = SOUND_typing;
            case 55 -> play_sound_id = SOUND_victory;
            case 49, 51 -> play_sound_id = SOUND_wall_up;
            default -> {
                return;
            }
        }
        pAudioPlayer.playSound(play_sound_id, SOUND_MODE_UI);
    }

    public static void onKeyPress(PlatformKey key) {
        // only accept one message input
        if (pArcomageGame._amMsg.am_input_type == ArcomageMessageType.ARCO_MSG_NULL) {
            if (deps.isBound(INPUT_ACTION_ESCAPE, key)) {
                pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_ESCAPE;
                pArcomageGame._amMsg.am_input_key = PlatformKey.KEY_NONE;
            } else if (pArcomageGame._checkExit) {
                pArcomageGame._checkExit = false; // absorb the keypress and reset the check status
            } else if (deps.isBound(INPUT_ACTION_ARCOMAGE_PLAY_CARD, key)) {
                mouseControl = false;
                pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_PLAYCARD;
                pArcomageGame._amMsg.am_input_key = key;
            } else if (deps.isBound(INPUT_ACTION_ARCOMAGE_DISCARD, key)) {
                mouseControl = false;
                pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_DISCARD;
                pArcomageGame._amMsg.am_input_key = key;
            } else if (deps.isBound(INPUT_ACTION_ARCOMAGE_LEFT, key)) {
                mouseControl = false;
                pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_LEFT;
                pArcomageGame._amMsg.am_input_key = key;
            } else if (deps.isBound(INPUT_ACTION_ARCOMAGE_RIGHT, key)) {
                mouseControl = false;
                pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_RIGHT;
                pArcomageGame._amMsg.am_input_key = key;
            }
        }
    }

    /**
     * @param right_left                    0 for the left button, anything else for the right one.
     * @param bDown                         Whether the button went down.
     */
    public static void OnMouseClick(int right_left, boolean bDown) {
        mouseControl = true;
        // only accept one message input
        if (pArcomageGame._amMsg.am_input_type == ArcomageMessageType.ARCO_MSG_NULL) {
            if (bDown) {
                pArcomageGame._checkExit = false;
                if (right_left == 0) {
                    pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_PLAYCARD;
                } else {
                    pArcomageGame._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_DISCARD;
                }
            }
        }
    }

    public static void OnMouseMove(Vec2i pos) {
        mouseControl = true;
        pArcomageGame._mousePos = pos;
    }

    /**
     * @param uCardID                       Index into {@code ArcomageCards.pCards}.
     * @return                              Where the card's picture is in the sprite sheet.
     */
    public static Recti GetCardRect(int uCardID) {
        // slot encoded as 'YX' eg 76 = yslot 7 and xslot 6
        int xslot = ArcomageCards.pCards[uCardID].slot % 10;
        int yslot = ArcomageCards.pCards[uCardID].slot / 10;
        return new Recti(96 * xslot, 128 * yslot + 220, 96, 128);
    }

    public static void PrepareArcomage() {
        // TODO(pskelton): stop audio comment?
        // stop all audio

        // load in background pic and render
        render.BeginScene2D();
        pArcomageGame.pGameBackground = assets.getIcon("layout.pcx");
        render.DrawQuad2D(pArcomageGame.pGameBackground, new Vec2i(0, 0));
        render.Present();

        // load in layout pic containing all AM sprites
        LoadSprites();

        // calc and clear shown table card slots
        hide_card_anim_runnning = false;
        hide_card_anim_start = false;
        for (int i = 0; i < 10; ++i) {
            int xslot = (i + 1) % 4;
            int yslot = (i + 1) / 4;
            shown_cards[i].uCardId = -1;
            shown_cards[i].discarded = 0;
            shown_cards[i].table_pos = new Vec2i(100 * xslot + 120, 138 * yslot + 18);
            shown_cards[i].hide_anim_spd = new Vec2i(-100 * xslot / 5, -138 * yslot / 5);
            shown_cards[i].hide_anim_pos = shown_cards[i].table_pos;
        }

        // create new explosion effect struct array
        for (am_effects_struct effect : am_effects_array)
            effect.explosion_eff = explosion_effect_struct.New();

        // load in start condtions and create initial deck and deal
        SetStartGameData();
        InitalHandsFill();

        // set card params
        current_card_slot_index = -1;
        drawn_card_slot_index = -1;
        need_to_discard_card = false;

        // set exiting params
        pArcomageGame._forceExit = false;
        pArcomageGame._checkExit = false;
        pArcomageGame._gameOver = false;
    }

    public static void Loop() {
        // reset timer
        deps.frameLimiterReset();

        boolean am_turn_not_finished = false;
        while (!pArcomageGame._gameOver) {
            am_turn_not_finished = true;
            IncreaseResourcesInTurn(current_player_num);
            // LABEL_8:
            while (am_turn_not_finished) {
                played_card_id = -1;
                GetNextCardFromDeck(current_player_num);
                while (true) {
                    am_turn_not_finished = PlayerTurn(current_player_num);
                    if (GetPlayerHandCardCount(current_player_num) <= minimum_cards_at_hand) {
                        need_to_discard_card = false;
                        break;
                    }
                    need_to_discard_card = true;
                    if (pArcomageGame._forceExit)
                        break;
                }
            }
            pArcomageGame._gameOver = IsGameOver();
            if (!pArcomageGame._gameOver)
                TurnChange();
            if (pArcomageGame._forceExit)
                pArcomageGame._gameOver = true;
        }

        GameResultsApply();

        if (!pArcomageGame._checkExit) {
            // add in pause till keypress here
            ArcomageGame_InputMSG v10 = new ArcomageGame_InputMSG();
            int cnt = 0;
            while (true) {
                if (deps.FPSLimit() > 0)
                    deps.frameLimiterTick(pArcomageGame._targetFPS);

                MsgLoop(20, v10);
                if (v10.am_input_type == ArcomageMessageType.ARCO_MSG_PLAYCARD
                        || v10.am_input_type == ArcomageMessageType.ARCO_MSG_DISCARD)
                    break;
                if (v10.am_input_type == ArcomageMessageType.ARCO_MSG_ESCAPE)
                    break;

                cnt++;
                if (cnt >= 8) {
                    cnt = 0;
                    if (pArcomageGame._gameWinner == 1) {
                        if (am_Players[1].tower_height > 0) {
                            int div = am_Players[1].tower_height / 10;
                            if (div == 0)
                                div = 1;
                            am_Players[1].tower_height -= div;
                            new_explosion_effect(new Vec2i(514, 296), -div);
                        }
                        if (am_Players[1].wall_height > 0) {
                            int div = am_Players[1].wall_height / 10;
                            if (div == 0)
                                div = 1;
                            am_Players[1].wall_height -= div;
                            new_explosion_effect(new Vec2i(442, 296), -div);
                        }
                    } else {
                        if (am_Players[0].tower_height > 0) {
                            int div = am_Players[0].tower_height / 10;
                            if (div == 0)
                                div = 1;
                            am_Players[0].tower_height -= div;
                            new_explosion_effect(new Vec2i(122, 296), -div);
                        }
                        if (am_Players[0].wall_height > 0) {
                            int div = am_Players[0].wall_height / 10;
                            if (div == 0)
                                div = 1;
                            am_Players[0].wall_height -= div;
                            new_explosion_effect(new Vec2i(180, 296), -div);
                        }
                    }
                }

                // draw you lost/ you won + fireworks
                int rand = vrng.randomInSegment(0, 38);
                if (rand == 38) {
                    if (pArcomageGame._gameWinner == 1) {
                        int x = vrng.randomInSegment(75, 175);
                        int y = vrng.randomInSegment(50, 150);
                        new_explosion_effect(new Vec2i(x, y), 5);
                    } else {
                        int x = vrng.randomInSegment(465, 565);
                        int y = vrng.randomInSegment(50, 150);
                        new_explosion_effect(new Vec2i(x, y), 5);
                    }
                }

                DrawGameUI(0);
            }
        }

        for (am_effects_struct effect : am_effects_array) {
            effect.explosion_eff.Clear(true, true);
            effect.explosion_eff.Free();
        }

        assets.evict(pArcomageGame.pGameBackground);
        assets.evict(pArcomageGame.pSprites);
        pArcomageGame.pGameBackground = null;
        pArcomageGame.pSprites = null;

        pArcomageGame._gameInProgress = false;

        deps.BackToHouseMenu();
    }
}
