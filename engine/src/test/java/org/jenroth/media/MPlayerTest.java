package org.jenroth.media;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.Timer;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.library.vid.VidEntry_MM6;
import org.jenroth.media.audio.AudioPlayer;
import org.jenroth.media.audio.OpenALSoundProvider;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class MPlayerTest {
    private static final int WIDTH = 16;
    private static final int HEIGHT = 8;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0x00FF00;
    private static final int BLUE = 0x0000FF;

    private static final class FakeProvider extends OpenALSoundProvider {
        final List<StreamingTrackBuffer> created = new ArrayList<>();
        final List<StreamingTrackBuffer> deleted = new ArrayList<>();
        final List<Integer> sampleCounts = new ArrayList<>();
        final List<byte[]> samples = new ArrayList<>();

        @Override
        public StreamingTrackBuffer CreateStreamingTrack16(int num_channels, int sample_rate, int bytes_per_sample) {
            StreamingTrackBuffer result = new StreamingTrackBuffer();
            result.sample_rate = sample_rate;
            created.add(result);
            return result;
        }

        @Override
        public void Stream16(StreamingTrackBuffer buffer, int num_samples, ByteBuffer data, boolean wait) {
            byte[] bytes = new byte[data.remaining()];
            data.duplicate().get(bytes);
            sampleCounts.add(num_samples);
            samples.add(bytes);
        }

        @Override
        public void DeleteStreamingTrack(StreamingTrackBuffer track) {
            deleted.add(track);
        }
    }

    private static final class FakeDeps implements MediaPlayerDeps {
        final GameConfig config = new GameConfig();
        final List<String> notified = new ArrayList<>();
        final List<ScreenType> screens = new ArrayList<>();
        int messageLoops = 0;
        int queueClears = 0;
        Runnable onMessageLoop = () -> {};

        @Override
        public GameConfig config() {
            return config;
        }

        @Override
        public void notifyPlayMovie(String movieName) {
            notified.add(movieName);
        }

        @Override
        public Sizei windowSize() {
            return new Sizei(1280, 960);
        }

        @Override
        public boolean MessageLoopWithWait() {
            assertTrue(++messageLoops < 1000, "the movie doesn't end");
            onMessageLoop.run();
            return false;
        }

        @Override
        public void setCurrentScreenType(ScreenType type) {
            screens.add(type);
        }

        @Override
        public void clearMessageQueue() {
            queueClears++;
        }
    }

    private final MediaPlayerDeps savedDeps = MPlayer.deps;
    private final Renderer savedRender = Renderer.render;
    private final Timer savedGameTimer = Timer.gameTimer;
    private final AudioPlayer savedAudioPlayer = AudioPlayer.pAudioPlayer;
    private final Platform savedPlatform = EngineGlobals.platform;
    private final FileSystem savedDfs = EngineFileSystem.dfs;

    private final FakeProvider provider = new FakeProvider();
    private final RecordingRenderer renderer = new RecordingRenderer();
    private MPlayer player;

    @BeforeEach
    void setUp() {
        MPlayer.provider = provider;
        Renderer.render = renderer;
        Timer.gameTimer = new Timer();
        AudioPlayer.pAudioPlayer = new AudioPlayer();
        EngineGlobals.platform = new NullPlatform(new NullPlatformOptions());
        player = new MPlayer();
    }

    @AfterEach
    void tearDown() {
        player.close();
        MPlayer.deps = savedDeps;
        Renderer.render = savedRender;
        Timer.gameTimer = savedGameTimer;
        AudioPlayer.pAudioPlayer = savedAudioPlayer;
        EngineGlobals.platform = savedPlatform;
        EngineFileSystem.dfs = savedDfs;
    }

    @Test
    void LoadMovie() {
        useDeps(Map.of("a.smk", ascii("might-smk")),
                Map.of("a.bik", ascii("magic-bik"), "b.smk", ascii("magic-b-smk"), "b.bik", ascii("magic-b-bik")));

        assertArrayEquals(ascii("might-smk"), player.LoadMovie("a").toByteArray());
        assertArrayEquals(ascii("magic-b-bik"), player.LoadMovie("b").toByteArray());
        assertTrue(player.LoadMovie("c").isEmpty());
    }

    @Test
    void HouseMovie() throws InterruptedException {
        byte[] audio = stereoRamp(800);
        FakeDeps deps = useDeps(Map.of("house.smk", avi(10, audio, RED, GREEN, BLUE)), Map.of("x.smk", ascii("x")));

        player.OpenHouseMovie("house");
        assertEquals(List.of("house"), deps.notified);
        assertTrue(Timer.gameTimer.isPaused());
        assertEquals(1, provider.created.size());
        assertEquals(8000, provider.created.get(0).sample_rate);
        assertFalse(player.IsMoviePlaying());

        IMovie first = MPlayer.pMovie_Track;
        player.HouseMovieLoop();
        assertTrue(player.IsMoviePlaying());
        assertArrayEquals(solid(GREEN), renderer.images.get(0)); // A frame is shown once the next one is due.
        assertEquals(List.of(new Recti(8, 8, 468, 352)), renderer.imageRects);
        assertEquals(List.of(1600), provider.sampleCounts);
        assertArrayEquals(audio, provider.samples.get(0));

        Thread.sleep(500);
        player.HouseMovieLoop(); // Runs past the end, so the movie starts over.
        assertNotSame(first, MPlayer.pMovie_Track);
        assertTrue(player.IsMoviePlaying());
        assertEquals(2, renderer.images.size());
        assertArrayEquals(solid(GREEN), renderer.images.get(1));
        assertEquals(List.of(1600, 1600), provider.sampleCounts);
        assertEquals(List.of(provider.created.get(0)), provider.deleted);
        assertEquals(1, renderer.textures - renderer.deletedTextures);

        player.Unload();
        assertNull(MPlayer.pMovie_Track);
        assertFalse(Timer.gameTimer.isPaused());
        assertEquals(provider.created, provider.deleted);
    }

    @Test
    void HouseMovieNoVideo() {
        FakeDeps deps = useDeps(Map.of("house.smk", avi(10, stereoRamp(800), RED)), Map.of("x.smk", ascii("x")));
        deps.config.debug.NoVideo.setValue(true);

        player.OpenHouseMovie("house");
        player.HouseMovieLoop();
        assertEquals(List.of("house"), deps.notified);
        assertTrue(Timer.gameTimer.isPaused());
        assertNull(MPlayer.pMovie_Track);
        assertTrue(renderer.images.isEmpty());
    }

    @Test
    void FullscreenMovie() {
        FakeDeps deps = useDeps(Map.of("intro.smk", avi(1, stereoRamp(800), RED, GREEN, BLUE)),
                Map.of("x.smk", ascii("x")));
        deps.onMessageLoop = () -> {
            assertFalse(EngineGlobals.platform.isCursorShown());
            if (deps.messageLoops == 3)
                player.StopMovie();
        };

        player.PlayFullscreenMovie("intro");
        assertEquals(List.of("intro"), deps.notified);
        assertEquals(List.of(ScreenType.SCREEN_VIDEO, ScreenType.SCREEN_GAME), deps.screens);
        assertEquals(2, renderer.images.size());
        assertArrayEquals(solid(GREEN), renderer.images.get(0));
        assertArrayEquals(solid(GREEN), renderer.images.get(1));
        assertEquals(new Recti(0, 160, 1280, 640), renderer.imageRects.get(0));
        assertEquals(1, deps.queueClears);
        assertTrue(EngineGlobals.platform.isCursorShown());
        assertTrue(Timer.gameTimer.isPaused()); // Unload() unpauses.
        assertNull(MPlayer.pMovie_Track);
        assertEquals(provider.created, provider.deleted);
        assertEquals(renderer.textures, renderer.deletedTextures);
    }

    @Test
    void FullScreenMovieByFrame() throws InterruptedException {
        useDeps(Map.of("intro.smk", avi(1000, stereoRamp(800), RED, GREEN, BLUE)), Map.of("x.smk", ascii("x")));

        assertNull(player.loadFullScreenMovie("missing"));
        IMovie movie = player.loadFullScreenMovie("intro");
        assertEquals(WIDTH, movie.GetWidth());
        assertEquals(HEIGHT, movie.GetHeight());
        assertEquals("avi", movie.GetFormat());

        movie.Play();
        Thread.sleep(20);
        assertTrue(movie.renderFrame()); // All three frames are overdue.
        assertFalse(movie.IsPlaying());

        movie.close();
        assertEquals(provider.created, provider.deleted);
        assertEquals(renderer.textures, renderer.deletedTextures);
    }

    private FakeDeps useDeps(Map<String, byte[]> might, Map<String, byte[]> magic) {
        MemoryFileSystem dfs = new MemoryFileSystem("data");
        dfs.write("anims/might7.vid", vid(might));
        dfs.write("anims/magic7.vid", vid(magic));
        EngineFileSystem.dfs = dfs;

        FakeDeps result = new FakeDeps();
        MPlayer.deps = result;
        player.Initialize();
        return result;
    }

    private static int[] solid(int rgb) {
        // RGBA bytes read as a little-endian int.
        int[] result = new int[WIDTH * HEIGHT];
        Arrays.fill(result, 0xFF000000 | Integer.reverseBytes(rgb) >>> 8);
        return result;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] stereoRamp(int frames) {
        return littleEndian(frames * 4, buffer -> {
            for (int i = 0; i < frames; i++)
                buffer.putShort((short) i).putShort((short) -i);
        });
    }

    private static byte[] littleEndian(int size, Consumer<ByteBuffer> content) {
        ByteBuffer result = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        content.accept(result);
        return result.array();
    }

    private static byte[] chunk(String id, byte[]... parts) {
        int size = 0;
        for (byte[] part : parts)
            size += part.length;

        ByteBuffer result = ByteBuffer.allocate(8 + size + (size & 1)).order(ByteOrder.LITTLE_ENDIAN);
        result.put(ascii(id)).putInt(size);
        for (byte[] part : parts)
            result.put(part);
        return result.array();
    }

    private static byte[] avi(int fps, byte[] audio, int... frameColors) {
        // Uncompressed video at the given frame rate, with all of the 8kHz stereo audio right after the first frame.
        int frameSize = WIDTH * HEIGHT * 3;

        byte[] avih = chunk("avih", littleEndian(56, b -> b.putInt(1_000_000 / fps).putInt(0).putInt(0).putInt(0)
                .putInt(frameColors.length).putInt(0).putInt(2).putInt(0).putInt(WIDTH).putInt(HEIGHT)));

        byte[] videoHeader = chunk("strh", littleEndian(56, b -> b.put(ascii("vids")).putInt(0).putInt(0).putInt(0)
                .putInt(0).putInt(1).putInt(fps).putInt(0).putInt(frameColors.length).putInt(frameSize).putInt(-1)
                .putInt(0)));
        byte[] videoFormat = chunk("strf", littleEndian(40, b -> b.putInt(40).putInt(WIDTH).putInt(HEIGHT)
                .putShort((short) 1).putShort((short) 24).putInt(0).putInt(frameSize)));

        byte[] audioHeader = chunk("strh", littleEndian(56, b -> b.put(ascii("auds")).putInt(0).putInt(0).putInt(0)
                .putInt(0).putInt(4).putInt(32000).putInt(0).putInt(audio.length / 4).putInt(audio.length).putInt(-1)
                .putInt(4)));
        byte[] audioFormat = chunk("strf", littleEndian(16, b -> b.putShort((short) 1).putShort((short) 2)
                .putInt(8000).putInt(32000).putShort((short) 4).putShort((short) 16)));

        byte[] header = chunk("LIST", ascii("hdrl"), avih,
                chunk("LIST", ascii("strl"), videoHeader, videoFormat),
                chunk("LIST", ascii("strl"), audioHeader, audioFormat));

        List<byte[]> movie = new ArrayList<>();
        movie.add(ascii("movi"));
        for (int i = 0; i < frameColors.length; i++) {
            int color = frameColors[i];
            movie.add(chunk("00db", littleEndian(frameSize, b -> {
                for (int pixel = 0; pixel < WIDTH * HEIGHT; pixel++)
                    b.put((byte) color).put((byte) (color >> 8)).put((byte) (color >> 16));
            })));
            if (i == 0)
                movie.add(chunk("01wb", audio));
        }

        return chunk("RIFF", ascii("AVI "), header, chunk("LIST", movie.toArray(byte[][]::new)));
    }

    private static Blob vid(Map<String, byte[]> files) {
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            BinaryWriter writer = new BinaryWriter(stream);
            writer.u32(files.size());

            long offset = 4 + (long) files.size() * VidEntry_MM6.SIZE;
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                VidEntry_MM6 entry = new VidEntry_MM6();
                CommonSnapshots.snapshot(file.getKey(), entry.name);
                entry.offset = offset;
                entry.write(writer);
                offset += file.getValue().length;
            }

            for (byte[] data : files.values())
                writer.bytes(data);
        }
        return result[0];
    }
}
