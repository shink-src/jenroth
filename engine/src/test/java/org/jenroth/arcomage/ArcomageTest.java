package org.jenroth.arcomage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.arcomage.ArcomageCards.pCards;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.arcomage.ArcomageGame.ArcomageMessageType;
import org.jenroth.engine.AssetsManager;
import org.jenroth.engine.Localization;
import org.jenroth.engine.Party;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.graphics.ImageLoader;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.random.EngineRandom;
import org.jenroth.io.InputAction;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.random.MersenneTwisterRandomEngine;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.media.audio.AudioPlayer;

class ArcomageTest {
    private static final Recti CARD_BACK = new Recti(192, 0, 96, 128);

    private static final class FakeDeps implements ArcomageDeps {
        PlatformKey[] script = {};
        int frames = 0;
        boolean backInTheHouse = false;

        @Override
        public int GetLineWidth(String text) {
            return 8 * text.length();
        }

        @Override
        public int GetHeight() {
            return 15;
        }

        @Override
        public void DrawText(Vec2i position, Color color, String text) {}

        @Override
        public void processMessages() {
            assertTrue(++frames < 100_000, "the game doesn't end");
            if (script.length > 0)
                ArcomageGame.onKeyPress(script[frames % script.length]);
        }

        @Override
        public boolean isBound(InputAction action, PlatformKey key) {
            return switch (action) {
                case INPUT_ACTION_ESCAPE -> key == PlatformKey.KEY_ESCAPE;
                case INPUT_ACTION_ARCOMAGE_PLAY_CARD -> key == PlatformKey.KEY_RETURN;
                case INPUT_ACTION_ARCOMAGE_DISCARD -> key == PlatformKey.KEY_BACKSPACE;
                case INPUT_ACTION_ARCOMAGE_LEFT -> key == PlatformKey.KEY_LEFT;
                case INPUT_ACTION_ARCOMAGE_RIGHT -> key == PlatformKey.KEY_RIGHT;
                default -> false;
            };
        }

        @Override
        public int FPSLimit() {
            return 0;
        }

        @Override
        public void frameLimiterReset() {}

        @Override
        public HouseId speakingHouse() {
            return HouseId.HOUSE_TAVERN_HARMONDALE;
        }

        @Override
        public void BackToHouseMenu() {
            backInTheHouse = true;
        }
    }

    private static final class FakeAssets extends AssetsManager {
        @Override
        protected ImageLoader createIconLoader(String filename) {
            return new ImageLoader(filename) {
                @Override
                public RgbaImage loadRgba() {
                    return RgbaImage.solid(colorTable.White, 1, 1);
                }

                @Override
                public Sizei loadSize() {
                    return new Sizei(1, 1);
                }
            };
        }
    }

    private FakeDeps deps;
    private RecordingRenderer renderer;
    private Renderer savedRenderer;
    private Party savedParty;
    private AssetsManager savedAssets;
    private Localization savedLocalization;

    @BeforeEach
    void setUp() {
        savedRenderer = Renderer.render;
        savedParty = Party.pParty;
        savedAssets = AssetsManager.assets;
        savedLocalization = Localization.localization;
        renderer = new RecordingRenderer();
        Renderer.render = renderer;
        AssetsManager.assets = new FakeAssets();
        Localization.localization = new Localization();
        Party.pParty = new Party();
        Party.pParty.pArcomageWins.set(HouseId.HOUSE_TAVERN_HARMONDALE, true); // Only a first win pays gold.
        deps = new FakeDeps();
        Arcomage.deps = deps;
        EngineRandom.grng = new MersenneTwisterRandomEngine();
        EngineRandom.grng.seed(1);
        EngineRandom.vrng = new MersenneTwisterRandomEngine();
        EngineRandom.vrng.seed(2);
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        Arcomage.pArcomageGame = new ArcomageGame();
        Arcomage.mouseControl = true;
        Arcomage.played_card_id = -1;
        Arcomage.discarded_card_id = -1;
        ArcomageGame.PrepareArcomage();
    }

    @AfterEach
    void tearDown() {
        Renderer.render = savedRenderer;
        Party.pParty = savedParty;
        AssetsManager.assets = savedAssets;
        Localization.localization = savedLocalization;
    }

    private static int card(String name) {
        for (int i = 0; i < pCards.length; i++)
            if (pCards[i].pCardName.equals(name))
                return i;
        throw new AssertionError("No card " + name);
    }

    private static void setHand(int player, String... names) {
        Arrays.fill(Arcomage.am_Players[player].cards_at_hand, -1);
        for (int i = 0; i < names.length; i++)
            Arcomage.am_Players[player].cards_at_hand[i] = card(names[i]);
    }

    private static boolean anyExplosion() {
        return Arrays.stream(Arcomage.am_effects_array).anyMatch(effect -> effect.have_effect);
    }

    @Test
    void theShuffledDeckHoldsEveryCard() {
        assertEquals(pCards.length, Arrays.stream(Arcomage.deckMaster.cards_IDs).distinct().count());

        int[] master = Arcomage.deckMaster.cards_IDs.clone();
        int[] shuffled = Arcomage.playDeck.cards_IDs.clone();
        Arrays.sort(master);
        Arrays.sort(shuffled);
        assertArrayEquals(master, shuffled);
    }

    @Test
    void theTavernSetsTheStartingPositionAndTheGoals() {
        assertEquals(15, Arcomage.am_Players[0].tower_height);
        assertEquals(5, Arcomage.am_Players[0].wall_height);
        assertEquals(1, Arcomage.am_Players[0].quarry_level);
        assertEquals(10, Arcomage.am_Players[0].resource_bricks);
        assertEquals(30, Arcomage.max_tower_height);
        assertEquals(100, Arcomage.max_resources_amount);
        assertEquals(0, Arcomage.opponent_mastery);
        assertEquals(0, Arcomage.GetPlayerHandCardCount(0)); // The human draws when the first turn starts.
        assertEquals(5, Arcomage.GetPlayerHandCardCount(1));
    }

    @Test
    void playingACardPaysForIt() {
        setHand(0, "Miners");

        Arcomage.am_Players[0].resource_bricks = 2;
        assertFalse(Arcomage.PlayCard(0, 0));
        assertEquals(1, Arcomage.GetPlayerHandCardCount(0));

        Arcomage.am_Players[0].resource_bricks = 3;
        assertTrue(Arcomage.PlayCard(0, 0));
        assertEquals(0, Arcomage.am_Players[0].resource_bricks);
        assertEquals(card("Miners"), Arcomage.played_card_id);
        assertEquals(0, Arcomage.GetPlayerHandCardCount(0));
    }

    @Test
    void lodestoneCantBeDiscarded() {
        setHand(0, "Lodestone", "Miners");

        assertFalse(Arcomage.DiscardCard(0, 0));
        assertTrue(Arcomage.DiscardCard(0, 1));
        assertEquals(card("Miners"), Arcomage.discarded_card_id);
        assertEquals(card("Lodestone"), Arcomage.am_Players[0].cards_at_hand[0]);
        assertEquals(1, Arcomage.GetPlayerHandCardCount(0));
    }

    @Test
    void foundationsBuildsMoreWithoutAWall() {
        for (int[] walls : new int[][] {{0, 6}, {5, 8}}) {
            Arcomage.am_Players[0].wall_height = walls[0];

            Arcomage.ApplyCardToPlayer(0, card("Foundations"));

            assertEquals(walls[1], Arcomage.am_Players[0].wall_height);
        }
        assertTrue(anyExplosion());
        assertTrue(Arcomage.am_effects_array[0].effect_sign);
    }

    @Test
    void parityRaisesTheLowerMagicWithoutSparks() {
        for (int[] magic : new int[][] {{1, 4}, {4, 1}}) {
            Arcomage.am_Players[0].magic_level = magic[0];
            Arcomage.am_Players[1].magic_level = magic[1];

            Arcomage.ApplyCardToPlayer(0, card("Parity"));

            assertEquals(4, Arcomage.am_Players[0].magic_level);
            assertEquals(4, Arcomage.am_Players[1].magic_level);
        }
        assertFalse(anyExplosion());
    }

    @Test
    void damageTheWallCantTakeGoesToTheTower() {
        Arcomage.am_Players[0].wall_height = 3;
        Arcomage.am_Players[0].tower_height = 20;
        assertEquals(-3, Arcomage.ApplyDamageToBuildings(0, -10));
        assertEquals(0, Arcomage.am_Players[0].wall_height);
        assertEquals(13, Arcomage.am_Players[0].tower_height);

        Arcomage.am_Players[0].wall_height = 15;
        assertEquals(-10, Arcomage.ApplyDamageToBuildings(0, -10));
        assertEquals(5, Arcomage.am_Players[0].wall_height);
        assertEquals(13, Arcomage.am_Players[0].tower_height);
    }

    @Test
    void theAiPlaysTheCardThatWinsTheGame() {
        Arcomage.opponent_mastery = 1;
        setHand(1, "Basic Wall", "Ruby");
        Arcomage.am_Players[1].tower_height = 27;

        assertTrue(Arcomage.OpponentsAITurn(1));

        assertEquals(card("Ruby"), Arcomage.played_card_id);
        assertEquals(card("Basic Wall"), Arcomage.am_Players[1].cards_at_hand[0]);
    }

    @Test
    void theAiDiscardsWithoutTouchingLodestone() {
        Arcomage.opponent_mastery = 1;
        Arcomage.need_to_discard_card = true;
        setHand(1, "Lodestone", "Ruby", "Basic Wall");

        assertTrue(Arcomage.OpponentsAITurn(1));

        assertEquals(card("Basic Wall"), Arcomage.discarded_card_id);
        assertEquals(-1, Arcomage.played_card_id);
        assertFalse(Arcomage.need_to_discard_card);
    }

    @Test
    void towersDecideTheWinnerBeforeResourcesDo() {
        // Tower 0, tower 1, bricks 0, bricks 1, winner, victory type.
        int[][] cases = {
            {30, 10, 0, 0, 1, 0},
            {10, 30, 100, 0, 2, 0},
            {5, 0, 0, 0, 1, 2},
            {10, 10, 100, 50, 1, 3},
            {30, 30, 50, 60, 2, 5},
            {30, 30, 50, 50, 0, 4},
        };

        for (int[] c : cases) {
            for (int i = 0; i < 2; i++) {
                Arcomage.am_Players[i].tower_height = c[i];
                Arcomage.am_Players[i].resource_bricks = c[2 + i];
                Arcomage.am_Players[i].resource_gems = 0;
                Arcomage.am_Players[i].resource_beasts = 0;
            }

            Arcomage.GameResultsApply();

            assertEquals(c[4], Arcomage.pArcomageGame._gameWinner, Arrays.toString(c));
            assertEquals(c[5], Arcomage.pArcomageGame._victoryType, Arrays.toString(c));
        }
        assertEquals(3, Party.pParty.uNumArcomageWins);
        assertEquals(3, Party.pParty.uNumArcomageLoses); // A draw counts as a loss.
    }

    @Test
    void theResultGoesOnTheRecordOfTheUnfinedCharacters() {
        Party.pParty.pCharacters[1]._achievedAwardsBits.set(AwardId.AWARD_FINE);

        for (int[] towers : new int[][] {{30, 10}, {10, 30}}) {
            Arcomage.am_Players[0].tower_height = towers[0];
            Arcomage.am_Players[1].tower_height = towers[1];
            Arcomage.GameResultsApply();
        }

        for (int i = 0; i < 4; i++) {
            assertEquals(i != 1, Party.pParty.pCharacters[i]._achievedAwardsBits.test(AwardId.AWARD_ARCOMAGE_WINS));
            assertEquals(i != 1, Party.pParty.pCharacters[i]._achievedAwardsBits.test(AwardId.AWARD_ARCOMAGE_LOSES));
        }
        assertEquals(1, Party.pParty.uNumArcomageWins);
        assertEquals(1, Party.pParty.uNumArcomageLoses);
    }

    @Test
    void beatingEveryTavernMakesAChampion() {
        for (boolean lastBeaten : new boolean[] {false, true}) {
            Party.pParty.pArcomageWins.fill(true);
            Party.pParty.pArcomageWins.set(HouseId.HOUSE_LAST_ARCOMAGE_TAVERN, lastBeaten);
            Arcomage.am_Players[0].tower_height = 30;

            Arcomage.GameResultsApply();

            assertEquals(lastBeaten, Party.pParty._questBits.test(QuestBit.QBIT_ARCOMAGE_CHAMPION));
        }
    }

    @Test
    void onlyOneInputIsQueuedPerFrame() {
        ArcomageGame game = Arcomage.pArcomageGame;

        ArcomageGame.onKeyPress(PlatformKey.KEY_RETURN);
        ArcomageGame.onKeyPress(PlatformKey.KEY_BACKSPACE);
        assertEquals(ArcomageMessageType.ARCO_MSG_PLAYCARD, game._amMsg.am_input_type);
        assertFalse(Arcomage.mouseControl);

        game._amMsg.am_input_type = ArcomageMessageType.ARCO_MSG_NULL;
        game._checkExit = true; // The resignation prompt is up, so the next key only dismisses it.
        ArcomageGame.onKeyPress(PlatformKey.KEY_RETURN);
        assertEquals(ArcomageMessageType.ARCO_MSG_NULL, game._amMsg.am_input_type);
        assertFalse(game._checkExit);

        ArcomageGame.OnMouseClick(1, true);
        assertEquals(ArcomageMessageType.ARCO_MSG_DISCARD, game._amMsg.am_input_type);
        assertTrue(Arcomage.mouseControl);
    }

    @Test
    void sparksFlyAndDieOut() {
        assertEquals(0, Arcomage.new_explosion_effect(new Vec2i(100, 100), 3));
        explosion_effect_struct effect = Arcomage.am_effects_array[0].explosion_eff;

        effect.UpdateEffect();
        Arcomage.DrawSparks();
        assertEquals(30, renderer.fills.size());
        assertTrue(renderer.fills.stream().allMatch(colorTable.Green::equals));

        for (int i = 0; i < 20; i++)
            effect.UpdateEffect();
        assertEquals(0, effect.IsEffectActive());
    }

    @Test
    void theOpponentsHandIsDealtFaceDown() {
        Arcomage.current_player_num = 1;
        Arcomage.drawn_card_slot_index = -1;

        Arcomage.DrawCards();

        assertEquals(6, renderer.quads.stream().filter(CARD_BACK::equals).count()); // Five cards and the deck.
    }

    @Test
    void aWholeGameEndsWithAResultAndReturnsToTheTavern() {
        deps.script = new PlatformKey[] {PlatformKey.KEY_RIGHT, PlatformKey.KEY_RETURN, PlatformKey.KEY_BACKSPACE};

        ArcomageGame.Loop();

        assertTrue(Arcomage.pArcomageGame._gameOver);
        assertEquals(1, Party.pParty.uNumArcomageWins + Party.pParty.uNumArcomageLoses);
        assertTrue(Arcomage.pArcomageGame._gameWinner >= 0);
        assertTrue(deps.backInTheHouse);
        assertNull(Arcomage.pArcomageGame.pSprites);
    }
}
