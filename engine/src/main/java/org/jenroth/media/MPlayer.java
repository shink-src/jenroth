package org.jenroth.media;

import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.Mm7_data.GameOverNoSound;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.library.logger.Logger.MM_TRACE;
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
            provider.Initialize(deps.config().audio.DisableHRTF.value());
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

    public void Initialize() {
        might_list.open(dfs.read("anims/might7.vid"));
        magic_list.open(dfs.read("anims/magic7.vid"));
    }

    public void OpenHouseMovie(String pMovieName) {
        if (IsMoviePlaying())
            return;

        deps.notifyPlayMovie(pMovieName);

        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.MusicPause();
        if (deps.config().debug.NoVideo.value())
            return;

        Blob blob = LoadMovie(pMovieName);
        if (blob.isEmpty())
            return;

        Movie pMovie = new Movie();
        if (!pMovie.LoadFromLOD(blob)) {
            pMovie.close();
            return;
        }
        setMovieTrack(pMovie);
        sInHouseMovie = pMovieName;
    }

    public void HouseMovieLoop() {
        if (pMovie_Track == null || deps.config().debug.NoVideo.value())
            return;

        if (!pMovie_Track.IsPlaying())
            pMovie_Track.Play();

        render.BeginScene2D();

        Blob buffer = pMovie_Track.GetFrame();
        if (!pMovie_Track.IsPlaying()) {
            setMovieTrack(null);
            Blob blob = LoadMovie(sInHouseMovie);
            Movie pMovie = new Movie();
            if (blob.isEmpty() || !pMovie.LoadFromLOD(blob)) {
                pMovie.close();
                return;
            }
            setMovieTrack(pMovie);
            pMovie_Track.Play();
            buffer = pMovie_Track.GetFrame();
            if (!pMovie_Track.IsPlaying()) {
                setMovieTrack(null);
                return;
            }
        }

        if (!buffer.isEmpty()) {
            Sizei wsize = render.GetRenderDimensions();
            GameConfig.Graphics graphics = deps.config().graphics;
            Recti rect = new Recti(graphics.HouseMovieX1.value(), graphics.HouseMovieY1.value(),
                    wsize.w() - graphics.HouseMovieX2.value(), wsize.h() - graphics.HouseMovieY2.value());

            HouseMovieLoop_tex = Movie.replaceTexture(HouseMovieLoop_tex, buffer, pMovie_Track.GetWidth(),
                    pMovie_Track.GetHeight());
            render.DrawImage(HouseMovieLoop_tex, rect);
        }
    }

    /**
     * @param movieFileName                 Movie name without extension.
     * @return                              Movie ready for {@link IMovie#renderFrame}, to be closed by the caller.
     *                                      Null if it couldn't be loaded.
     */
    public IMovie loadFullScreenMovie(String movieFileName) {
        Blob blob = LoadMovie(movieFileName);
        if (blob.isEmpty())
            return null;

        Movie movie = new Movie();
        if (!movie.LoadFromLOD(blob) || !movie.prepare()) {
            movie.close();
            return null;
        }

        return movie;
    }

    // TODO(Gerark) Remove this method once we move all the Video to be played in the Fsm
    public void PlayFullscreenMovie(String pFilename) {
        deps.notifyPlayMovie(pFilename);

        if (deps.config().debug.NoVideo.value())
            return;

        Blob blob = LoadMovie(pFilename);
        if (blob.isEmpty())
            return;

        Movie pMovie = new Movie();
        if (!pMovie.LoadFromLOD(blob)) {
            pMovie.close();
            return;
        }
        setMovieTrack(pMovie);

        gameTimer.setPaused(true);
        pAudioPlayer.pauseLooping();
        pAudioPlayer.MusicPause();
        platform.setCursorShown(false);
        deps.setCurrentScreenType(ScreenType.SCREEN_VIDEO);

        pMovie.Play();

        if (pMovie.GetFormat().equals("bink")) {
            MM_TRACE("bink file");
            pMovie.PlayBink();
        } else {
            GraphicsImage tex = null;
            while (true) {
                if (deps.MessageLoopWithWait())
                    continue;

                render.ClearTarget();
                render.BeginScene2D();

                sleep(2);

                Blob buffer = pMovie.GetFrame();
                if (!pMovie.IsPlaying())
                    break;

                if (!buffer.isEmpty()) {
                    tex = Movie.replaceTexture(tex, buffer, pMovie.GetWidth(), pMovie.GetHeight());
                    render.DrawImage(tex, calculateVideoRectangle(pMovie));
                }

                render.Present();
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

    public boolean IsMoviePlaying() {
        if (pMovie_Track == null)
            return false;

        return pMovie_Track.IsPlaying();
    }

    public boolean StopMovie() {
        if (pMovie_Track != null)
            return pMovie_Track.Stop();
        return false;
    }

    public void Unload() {
        if (pMovie_Track != null)
            pMovie_Track.Stop();
        setMovieTrack(null);
        if (!GameOverNoSound) {
            pAudioPlayer.MusicResume();
            pAudioPlayer.resumeSounds();
        }
        gameTimer.setPaused(false);
    }

    protected Blob LoadMovie(String video_name) {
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
        if (!render.GetPresentDimensions().equals(render.GetRenderDimensions())) {
            scaleSize = render.GetRenderDimensions();
        } else {
            scaleSize = deps.windowSize();
        }
        float ratio_width = (float) scaleSize.w() / movie.GetWidth();
        float ratio_height = (float) scaleSize.h() / movie.GetHeight();
        float ratio = Math.min(ratio_width, ratio_height);

        float w = movie.GetWidth() * ratio;
        float h = movie.GetHeight() * ratio;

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
