package org.jenroth.media;

import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Mm7Data.GameOverNoSound;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.library.logger.Logger.mmTrace;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.vid.VidReader;
import org.jenroth.media.audio.OpenALSoundProvider;
import org.jenroth.utility.memory.Blob;

/**
 * Plays the videos of the {@code might7.vid} and {@code magic7.vid} archives, full screen or inside houses.
 */
public class MPlayer implements AutoCloseable {
    public static MPlayer pMediaPlayer;
    public static IMovie pMovie_Track;
    public static OpenALSoundProvider provider;

    static MediaPlayerDeps deps = new MediaPlayerDeps() {};

    private static GraphicsImage HouseMovieLoop_tex;

    private final FFmpegLogProxy logProxy;
    private final VidReader might_list = new VidReader();
    private final VidReader magic_list = new VidReader();
    private String sInHouseMovie = "";

    public MPlayer() {
        logProxy = new FFmpegLogProxy();
        setMovieTrack(null);

        if (provider == null) {
            provider = new OpenALSoundProvider();
            provider.initialize(deps.config().audio.DisableHRTF.value());
        }
    }

    @Override
    public void close() {
        setMovieTrack(null);
        if (provider != null) {
            provider.close();
            provider = null;
        }
        logProxy.close();
    }

    public void initialize() {
        might_list.open(dfs.read("anims/might7.vid"));
        magic_list.open(dfs.read("anims/magic7.vid"));
    }

    public void openHouseMovie(String pMovieName) {
        if (isMoviePlaying())
            return;

        deps.notifyPlayMovie(pMovieName);

        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.musicPause();
        if (deps.config().debug.NoVideo.value())
            return;

        Blob blob = loadMovie(pMovieName);
        if (blob.isEmpty())
            return;

        Movie pMovie = new Movie();
        if (!pMovie.loadFromLOD(blob)) {
            pMovie.close();
            return;
        }
        setMovieTrack(pMovie);
        sInHouseMovie = pMovieName;
    }

    public void houseMovieLoop() {
        if (pMovie_Track == null || deps.config().debug.NoVideo.value())
            return;

        if (!pMovie_Track.isPlaying())
            pMovie_Track.play();

        render.beginScene2D();

        Blob buffer = pMovie_Track.getFrame();
        if (!pMovie_Track.isPlaying()) {
            setMovieTrack(null);
            Blob blob = loadMovie(sInHouseMovie);
            Movie pMovie = new Movie();
            if (blob.isEmpty() || !pMovie.loadFromLOD(blob)) {
                pMovie.close();
                return;
            }
            setMovieTrack(pMovie);
            pMovie_Track.play();
            buffer = pMovie_Track.getFrame();
            if (!pMovie_Track.isPlaying()) {
                setMovieTrack(null);
                return;
            }
        }

        if (!buffer.isEmpty()) {
            Sizei wsize = render.getRenderDimensions();
            GameConfig.Graphics graphics = deps.config().graphics;
            Recti rect = new Recti(graphics.HouseMovieX1.value(), graphics.HouseMovieY1.value(),
                    wsize.w() - graphics.HouseMovieX2.value(), wsize.h() - graphics.HouseMovieY2.value());

            HouseMovieLoop_tex = Movie.replaceTexture(HouseMovieLoop_tex, buffer, pMovie_Track.getWidth(),
                    pMovie_Track.getHeight());
            render.drawImage(HouseMovieLoop_tex, rect);
        }
    }

    /**
     * @param movieFileName                 Movie name without extension.
     * @return                              Movie ready for {@link IMovie#renderFrame}, to be closed by the caller.
     *                                      Null if it couldn't be loaded.
     */
    public IMovie loadFullScreenMovie(String movieFileName) {
        Blob blob = loadMovie(movieFileName);
        if (blob.isEmpty())
            return null;

        Movie movie = new Movie();
        if (!movie.loadFromLOD(blob) || !movie.prepare()) {
            movie.close();
            return null;
        }

        return movie;
    }

    // TODO(Gerark) Remove this method once we move all the Video to be played in the Fsm
    public void playFullscreenMovie(String pFilename) {
        deps.notifyPlayMovie(pFilename);

        if (deps.config().debug.NoVideo.value())
            return;

        Blob blob = loadMovie(pFilename);
        if (blob.isEmpty())
            return;

        Movie pMovie = new Movie();
        if (!pMovie.loadFromLOD(blob)) {
            pMovie.close();
            return;
        }
        setMovieTrack(pMovie);

        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.musicPause();
        platform.setCursorShown(false);
        deps.setCurrentScreenType(ScreenType.SCREEN_VIDEO);

        pMovie.play();

        if (pMovie.getFormat().equals("bink")) {
            mmTrace("bink file");
            pMovie.playBink();
        } else {
            GraphicsImage tex = null;
            while (true) {
                if (deps.messageLoopWithWait())
                    continue;

                render.clearTarget();
                render.beginScene2D();

                sleep(2);

                Blob buffer = pMovie.getFrame();
                if (!pMovie.isPlaying())
                    break;

                if (!buffer.isEmpty()) {
                    tex = Movie.replaceTexture(tex, buffer, pMovie.getWidth(), pMovie.getHeight());
                    render.drawImage(tex, calculateVideoRectangle(pMovie));
                }

                render.present();
            }
            if (tex != null)
                tex.close();
        }

        deps.setCurrentScreenType(ScreenType.SCREEN_GAME);
        setMovieTrack(null);
        pMovie.close(); // The message loop may have taken it out of pMovie_Track already.

        // prevent passing UIMSG_Escape event if video stopped by ESC key
        deps.clearMessageQueue();

        platform.setCursorShown(true);
    }

    public boolean isMoviePlaying() {
        if (pMovie_Track == null)
            return false;

        return pMovie_Track.isPlaying();
    }

    public boolean stopMovie() {
        if (pMovie_Track != null)
            return pMovie_Track.stop();
        return false;
    }

    public void unload() {
        if (pMovie_Track != null)
            pMovie_Track.stop();
        setMovieTrack(null);
        if (!GameOverNoSound) {
            pAudioPlayer.musicResume();
            pAudioPlayer.resumeSounds();
        }
        gameTimer.setPaused(false);
    }

    protected Blob loadMovie(String video_name) {
        String pVideoNameBik = video_name + ".bik";
        String pVideoNameSmk = video_name + ".smk";

        if (might_list.isOpen()) {
            if (might_list.exists(pVideoNameBik))
                return might_list.read(pVideoNameBik);
            if (might_list.exists(pVideoNameSmk))
                return might_list.read(pVideoNameSmk);
        }

        if (magic_list.isOpen()) {
            if (magic_list.exists(pVideoNameBik))
                return magic_list.read(pVideoNameBik);
            if (magic_list.exists(pVideoNameSmk))
                return magic_list.read(pVideoNameSmk);
        }

        return new Blob();
    }

    static Recti calculateVideoRectangle(IMovie movie) {
        Sizei scaleSize;
        if (!render.getPresentDimensions().equals(render.getRenderDimensions())) {
            scaleSize = render.getRenderDimensions();
        } else {
            scaleSize = deps.windowSize();
        }
        float ratio_width = (float) scaleSize.w() / movie.getWidth();
        float ratio_height = (float) scaleSize.h() / movie.getHeight();
        float ratio = Math.min(ratio_width, ratio_height);

        float w = movie.getWidth() * ratio;
        float h = movie.getHeight() * ratio;

        return new Recti((int) ((float) scaleSize.w() / 2 - w / 2), (int) ((float) scaleSize.h() / 2 - h / 2),
                (int) w, (int) h);
    }

    static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void setMovieTrack(IMovie movie) {
        if (pMovie_Track != null && pMovie_Track != movie)
            pMovie_Track.close();
        pMovie_Track = movie;
    }
}
