package org.jenroth.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;
import org.jenroth.library.image.Png;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.audio.OpenALAudioDataSource;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class AudioDataSourceTest {
    private static final int DECODED_MONO_MP3_FRAME_SIZE = 1152 * 2; // 16-bit samples.
    private static final int DECODED_STEREO_MP3_FRAME_SIZE = 1152 * 2 * 2;

    // Channel mode bits in the last byte of an mp3 frame header.
    private static final int MP3_STEREO = 0x00;
    private static final int MP3_MONO = 0xC0;

    private static Blob id3TagWithCoverArt() {
        // ID3v2.3 tag holding one APIC frame with a 1x1 PNG.
        Blob picture = Png.encode(RgbaImage.solid(new Color(), 1, 1));
        byte[] pictureHeader = "\0image/png\0\u0003\0".getBytes(StandardCharsets.ISO_8859_1); // Text encoding, MIME type, front cover, empty description.
        int pictureSize = pictureHeader.length + picture.size();
        int tagSize = 10 + pictureSize; // The APIC frame with its 10-byte header.

        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            stream.write(new byte[]{'I', 'D', '3', 3, 0, 0}); // Version 2.3, no flags.
            for (int shift : new int[]{21, 14, 7, 0})
                stream.write(new byte[]{(byte) ((tagSize >> shift) & 0x7F)});
            stream.write("APIC");
            for (int shift : new int[]{24, 16, 8, 0})
                stream.write(new byte[]{(byte) (pictureSize >> shift)});
            stream.write(new byte[]{0, 0}); // Frame flags.
            stream.write(pictureHeader);
            stream.write(picture);
        }
        return result[0];
    }

    private static byte[] silentMp3Frame(int channelMode) {
        // MPEG-1 Layer III at 128 kbps and 44100 Hz, 1152 samples. The side info and main data of silence are all zeros.
        byte[] result = new byte[417];
        result[0] = (byte) 0xFF;
        result[1] = (byte) 0xFB;
        result[2] = (byte) 0x90;
        result[3] = (byte) channelMode;
        return result;
    }

    private static Blob silentMp3(int frames, int brokenFrame) {
        // Mono mp3, with the frame at `brokenFrame` corrupted.
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            for (int i = 0; i < frames; i++) {
                byte[] frame = silentMp3Frame(MP3_MONO);
                if (i == brokenFrame) {
                    // Sets the first granule's big_values to 511, the most a valid frame has is 288.
                    frame[7] = 0x03;
                    frame[8] = (byte) 0xFE;
                }
                stream.write(frame);
            }
        }
        return result[0];
    }

    private static Blob silentStereoMp3(int frames, int monoFrame) {
        // Stereo mp3, with a mono frame at `monoFrame`.
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob)) {
            for (int i = 0; i < frames; i++)
                stream.write(silentMp3Frame(i == monoFrame ? MP3_MONO : MP3_STEREO));
        }
        return result[0];
    }

    private static int decodedSize(Blob data) {
        // Total size of the decoded audio.
        try (IAudioDataSource source = AudioBufferDataSource.createAudioBufferDataSource(data)) {
            if (!source.open())
                return 0;
            int result = 0;
            for (Blob buffer = source.getNextBuffer(); !buffer.isEmpty(); buffer = source.getNextBuffer())
                result += buffer.size();
            return result;
        }
    }

    private static boolean opens(IAudioDataSource source) {
        // Whether the sound effect source built on `source` opens.
        try (IAudioDataSource effect = OpenALAudioDataSource.platformDataSourceInitialize(source)) {
            return effect.open();
        }
    }

    @Test
    void mp3WithCoverArt() {
        // An mp3 with a cover picture should play like the same mp3 without one.
        assertEquals(20 * DECODED_MONO_MP3_FRAME_SIZE, decodedSize(silentMp3(20, -1)));
        assertEquals(20 * DECODED_MONO_MP3_FRAME_SIZE,
                decodedSize(Blob.concat(id3TagWithCoverArt(), silentMp3(20, -1))));
    }

    @Test
    void brokenMp3Frame() {
        // A broken mp3 frame should be skipped, and the frames after it should still play.
        assertEquals(19 * DECODED_MONO_MP3_FRAME_SIZE, decodedSize(silentMp3(20, 10)));
    }

    @Test
    void channelCountChange() {
        // A mono frame in a stereo mp3 should be skipped, and the stereo frames around it should still play.
        assertEquals(20 * DECODED_STEREO_MP3_FRAME_SIZE, decodedSize(silentStereoMp3(20, -1)));
        assertEquals(19 * DECODED_STEREO_MP3_FRAME_SIZE, decodedSize(silentStereoMp3(20, 10)));
    }

    @Test
    void unopenable() {
        // A sound effect FFmpeg can't open should fail to open.
        assertFalse(opens(AudioBufferDataSource.createAudioBufferDataSource(Blob.fromString("not a sound"))));
    }

    @Test
    void noAudio() {
        // A sound effect that decodes to no audio should fail to open.
        Blob mp3 = Blob.concat(silentMp3(1, 0), silentMp3(1, 0)); // FFmpeg's mp3 demuxer won't open without a second frame to sync on.
        try (IAudioDataSource source = AudioBufferDataSource.createAudioBufferDataSource(Blob.share(mp3))) {
            assertTrue(source.open());
        }
        assertFalse(opens(AudioBufferDataSource.createAudioBufferDataSource(mp3)));
    }
}
