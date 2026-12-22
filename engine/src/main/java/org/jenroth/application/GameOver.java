package org.jenroth.application;

import static org.jenroth.core.time.Time.gameStartingTime;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.GameOverNoSound;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.LongCivilDuration;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.RgbaImage;

public final class GameOver {
    private static final GameOverDeps ENGINE_DEPS = new GameOverDeps() {};

    private GameOver() {}

    //----- (004BF91E) --------------------------------------------------------
    public static void GameOver_Setup() {
        GameOver_Setup(ENGINE_DEPS);
    }

    static void GameOver_Setup(GameOverDeps deps) {
        engineFlags = engineFlags.without(EngineFlag.ENGINE_ESCAPE_ENABLED);
        GameOverNoSound = true;
        pAudioPlayer.stopSounds();

        // break out of house and dialogue
        deps.closeHouseAndDialogue();
    }

    /**
     * Draws the winner certificate and saves it to {@code MM7_Win.Pcx} in the user folder.
     *
     * @return                          Image of the certificate.
     */
    public static GraphicsImage CreateWinnerCertificate() {
        return CreateWinnerCertificate(ENGINE_DEPS);
    }

    static GraphicsImage CreateWinnerCertificate(GameOverDeps deps) {
        render.Present();
        render.BeginScene2D();
        GraphicsImage background = assets.getIcon("winbg.pcx");
        render.DrawQuad2D(background, new Vec2i(0, 0));

        try (GameOverDeps.Window tempwindow_SpeakInHouse =
                deps.openWinnerCertificateWindow(render.GetRenderDimensions())) {
            Recti frameRect = new Recti(75, 60, 469, 338);
            GameOverDeps.Font pFont = deps.loadFont("endgame.fnt");

            String pInString;
            if (pParty.isPartyGood()) {
                pInString = localization.str(LstrId.LSTR_GOOD_ENDING);
            } else if (pParty.isPartyEvil()) {
                pInString = localization.str(LstrId.LSTR_EVIL_ENDING);
            } else {
                throw new AssertionError("The party is neither good nor evil");
            }

            Duration play_time = pParty.GetPlayingTime().minus(gameStartingTime);

            int totalDays = play_time.days();
            if (totalDays == 0) totalDays = 1;

            LongCivilDuration duration = play_time.toLongCivilDuration();
            int years = duration.years();
            int months = duration.months();
            int days = duration.days();

            pFont.DrawTitleText(1, 0x23, colorTable.Black, localization.str(LstrId.LSTR_CONGRATULATIONS), 3,
                    frameRect);
            long v23 = 0;
            for (int i = 0; i < 4; i++) {
                pFont.DrawTitleText(
                        1,
                        i * (pFont.GetHeight() - 2) + pFont.GetHeight() + 46,
                        colorTable.Black,
                        localization.format(
                                LstrId.LSTR_S_THE_LEVEL_U_S,
                                pParty.pCharacters[i].name,
                                pParty.pCharacters[i].GetBaseLevel(),
                                localization.className(pParty.pCharacters[i].classType)),
                        3, frameRect);
                v23 += pParty.pCharacters[i].experience;
            }
            v23 = v23 / totalDays;
            String v6 = pFont.WrapText(pInString, frameRect.w(), 12);
            pFont.DrawTitleText(1, 5 * (pFont.GetHeight() + 11), colorTable.Black, v6, 0, frameRect);

            String v7 = localization.str(LstrId.LSTR_DAY_CAPITALIZED);
            if (days != 1) v7 = localization.str(LstrId.LSTR_DAYS);

            String v8 = localization.str(LstrId.LSTR_MONTH);
            if (months != 1) v8 = localization.str(LstrId.LSTR_MONTHS);

            String v9 = localization.str(LstrId.LSTR_YEAR);
            if (years != 1) v9 = localization.str(LstrId.LSTR_YEARS);

            pFont.DrawTitleText(
                    1, frameRect.h() - 2 * pFont.GetHeight() - 5, colorTable.Black,
                    localization.str(LstrId.LSTR_TOTAL_TIME) + " " + years + " " + v9 + ", " + months + " " + v8 + ", "
                            + days + " " + v7 + " ",
                    3, frameRect);

            pFont.DrawTitleText(1, frameRect.h(), colorTable.Black,
                    localization.format(LstrId.LSTR_YOUR_SCORE_LU, v23), 3, frameRect);
            engineFlags = engineFlags.with(EngineFlag.ENGINE_ESCAPE_ENABLED);

            // flush draw buffer so cert is drawn
            render.DrawTwodVerts();
            render.EndLines2D();
            render.EndTextNew();

            RgbaImage pixels = render.MakeFullScreenshot();
            ufs.write("MM7_Win.Pcx", Pcx.encode(pixels));
            GraphicsImage result = GraphicsImage.Create(pixels);

            assets.evict(background);

            return result;
        }
    }
}
