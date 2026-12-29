package org.jenroth.engine.graphics.renderer;

import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import io.github.jscyl.ImageUpscaler;
import io.github.jscyl.UpscaleOptions;
import org.jenroth.library.color.Color;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.memory.Blob;

/**
 * AI texture upscaler backed by {@code io.github.jscyl} (ncnn via Panama FFM) with
 * in-memory and on-disk caching under {@code ufs/cache/jscyl/}.
 */
public final class JscylTextureUpscaler implements AutoCloseable {
    static final String DEFAULT_MODEL_NAME = "realesr-animevideov3-x4";
    private static final String BUNDLED_MODEL_RESOURCE_DIR = "/models/jscyl/";
    private static final int CACHE_MAGIC = 0x4A53594C; // "JSYL"
    private static final int CACHE_VERSION = 2;
    private static final int MIN_UPSCALE_DIM = 4;
    private static final int MAX_UPSCALE_DIM = 1024;

    private final boolean useVulkan;
    private final String customModelBasePath;
    private final Map<String, SoftReference<RgbaImage>> memCache = new ConcurrentHashMap<>();
    private final Set<String> pendingKeys = ConcurrentHashMap.newKeySet();

    private ExecutorService asyncExecutor;
    private ImageUpscaler upscaler;
    private String modelTag = DEFAULT_MODEL_NAME;
    private int scaleFactor = 1;
    private boolean initialized = false;
    private boolean failed = false;
    private volatile boolean closed = false;

    public JscylTextureUpscaler(boolean useVulkan, String customModelBasePath) {
        this.useVulkan = useVulkan;
        this.customModelBasePath = customModelBasePath == null ? "" : customModelBasePath.trim();
    }

    public synchronized boolean isAvailable() {
        ensureInitialized();
        return !failed && upscaler != null;
    }

    public synchronized int scaleFactor() {
        ensureInitialized();
        return scaleFactor;
    }

    public String modelTag() {
        return modelTag;
    }

    /**
     * Returns {@code true} if {@code source} is already in memory or disk cache (or does not need upscaling).
     */
    public boolean isCached(RgbaImage source) {
        if (source == null || source.isEmpty())
            return true;
        int w = source.width();
        int h = source.height();
        if (w < MIN_UPSCALE_DIM || h < MIN_UPSCALE_DIM || w > MAX_UPSCALE_DIM || h > MAX_UPSCALE_DIM)
            return true;
        String key = contentHash(source);
        SoftReference<RgbaImage> memRef = memCache.get(key);
        if (memRef != null && memRef.get() != null)
            return true;
        return ufs != null && ufs.exists(cachePath(key));
    }

    /**
     * Looks up a previously upscaled texture from memory or disk cache without invoking ncnn.
     *
     * @return The cached upscaled image, or {@code null} on cache miss.
     */
    public RgbaImage getCached(RgbaImage source) {
        if (source == null || source.isEmpty())
            return null;
        int w = source.width();
        int h = source.height();
        if (w < MIN_UPSCALE_DIM || h < MIN_UPSCALE_DIM || w > MAX_UPSCALE_DIM || h > MAX_UPSCALE_DIM)
            return source;
        String key = contentHash(source);
        SoftReference<RgbaImage> memRef = memCache.get(key);
        RgbaImage cached = memRef != null ? memRef.get() : null;
        if (cached != null)
            return cached;
        RgbaImage diskCached = readDiskCache(key);
        if (diskCached != null) {
            memCache.put(key, new SoftReference<>(diskCached));
            return diskCached;
        }
        return null;
    }

    /**
     * Schedules an asynchronous upscale for {@code source} and invokes {@code onComplete} with the
     * upscaled image (or {@code null} if skipped/unavailable).
     */
    public void submitAsync(RgbaImage source, java.util.function.Consumer<RgbaImage> onComplete) {
        if (source == null || source.isEmpty() || closed) {
            onComplete.accept(null);
            return;
        }
        int w = source.width();
        int h = source.height();
        if (w < MIN_UPSCALE_DIM || h < MIN_UPSCALE_DIM || w > MAX_UPSCALE_DIM || h > MAX_UPSCALE_DIM) {
            onComplete.accept(null);
            return;
        }
        String key = contentHash(source);
        if (!pendingKeys.add(key)) {
            onComplete.accept(null);
            return;
        }
        ExecutorService exec = ensureAsyncExecutor();
        if (exec == null) {
            pendingKeys.remove(key);
            onComplete.accept(null);
            return;
        }
        RgbaImage copy = RgbaImage.copy(source.pixels(), w, h);
        exec.execute(() -> {
            RgbaImage result = null;
            try {
                if (!closed && isAvailable()) {
                    RgbaImage out = runUpscale(copy);
                    if (out != copy) {
                        memCache.put(key, new SoftReference<>(out));
                        writeDiskCache(key, out);
                        result = out;
                    }
                }
            } finally {
                pendingKeys.remove(key);
                onComplete.accept(result);
            }
        });
    }

    /**
     * Non-blocking upscale for real-time 3D rendering: returns the cached upscaled image immediately if
     * available, otherwise schedules background upscaling and returns {@code null} so the render thread
     * never stalls.
     */
    public RgbaImage upscaleAsync(RgbaImage source) {
        if (source == null || source.isEmpty() || closed)
            return null;
        int w = source.width();
        int h = source.height();
        if (w < MIN_UPSCALE_DIM || h < MIN_UPSCALE_DIM || w > MAX_UPSCALE_DIM || h > MAX_UPSCALE_DIM)
            return source;

        String key = contentHash(source);
        SoftReference<RgbaImage> memRef = memCache.get(key);
        RgbaImage cached = memRef != null ? memRef.get() : null;
        if (cached != null)
            return cached;

        RgbaImage diskCached = readDiskCache(key);
        if (diskCached != null) {
            memCache.put(key, new SoftReference<>(diskCached));
            return diskCached;
        }

        if (pendingKeys.add(key)) {
            ExecutorService exec = ensureAsyncExecutor();
            if (exec != null) {
                RgbaImage copy = RgbaImage.copy(source.pixels(), w, h);
                exec.execute(() -> {
                    try {
                        if (closed || !isAvailable())
                            return;
                        RgbaImage result = runUpscale(copy);
                        if (result != copy) {
                            memCache.put(key, new SoftReference<>(result));
                            writeDiskCache(key, result);
                        }
                    } finally {
                        pendingKeys.remove(key);
                    }
                });
            } else {
                pendingKeys.remove(key);
            }
        }
        return null;
    }

    /**
     * Non-blocking paletted sprite upscale for 3D billboards/sprites.
     */
    public RgbaImage upscalePalettedSpriteAsync(RgbaImage indexedSprite, Color[] palette) {
        if (indexedSprite == null || indexedSprite.isEmpty() || palette == null)
            return null;
        return upscaleAsync(decodePalettedSprite(indexedSprite, palette));
    }

    private synchronized ExecutorService ensureAsyncExecutor() {
        if (closed)
            return null;
        if (asyncExecutor == null) {
            asyncExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "jscyl-upscaler");
                t.setDaemon(true);
                return t;
            });
        }
        return asyncExecutor;
    }

    /**
     * Upscales an RGBA image using jscyl, returning the original image if jscyl is unavailable
     * or if the image dimensions are outside the supported range.
     */
    public RgbaImage upscale(RgbaImage source) {
        if (source == null || source.isEmpty())
            return source;
        int w = source.width();
        int h = source.height();
        if (w < MIN_UPSCALE_DIM || h < MIN_UPSCALE_DIM || w > MAX_UPSCALE_DIM || h > MAX_UPSCALE_DIM)
            return source;

        String key = contentHash(source);
        SoftReference<RgbaImage> memRef = memCache.get(key);
        RgbaImage cached = memRef != null ? memRef.get() : null;
        if (cached != null)
            return cached;

        RgbaImage diskCached = readDiskCache(key);
        if (diskCached != null) {
            memCache.put(key, new SoftReference<>(diskCached));
            return diskCached;
        }

        if (!isAvailable())
            return source;

        RgbaImage result = runUpscale(source);
        if (result != source) {
            memCache.put(key, new SoftReference<>(result));
            writeDiskCache(key, result);
        }
        return result;
    }

    /**
     * Decodes a paletted sprite ({@code R = paletteIndex, A = index == 0 ? 0 : 255}) into direct RGBA
     * using {@code palette}, then upscales it with jscyl.
     */
    public RgbaImage upscalePalettedSprite(RgbaImage indexedSprite, Color[] palette) {
        if (indexedSprite == null || indexedSprite.isEmpty() || palette == null)
            return indexedSprite;
        RgbaImage decoded = decodePalettedSprite(indexedSprite, palette);
        return upscale(decoded);
    }

    static RgbaImage decodePalettedSprite(RgbaImage indexedSprite, Color[] palette) {
        int w = indexedSprite.width();
        int h = indexedSprite.height();
        int[] src = indexedSprite.pixels();
        RgbaImage out = RgbaImage.uninitialized(w, h);
        int[] dst = out.pixels();
        for (int i = 0; i < src.length; i++) {
            int p = src[i];
            int a = (p >>> 24) & 0xFF;
            int idx = p & 0xFF;
            if (a == 0 || idx == 0 || idx >= palette.length || palette[idx] == null) {
                dst[i] = 0;
            } else {
                Color c = palette[idx];
                dst[i] = new Color(c.r(), c.g(), c.b(), 255).c32();
            }
        }
        return out;
    }

    /**
     * Bleeds RGB from neighboring opaque pixels into transparent ({@code a == 0}) pixels
     * so neural upscaling does not introduce dark halos around sprite/cutout edges.
     */
    static RgbaImage bleedTransparentEdges(RgbaImage src) {
        int w = src.width();
        int h = src.height();
        int[] pixels = src.pixels();
        boolean hasTransparent = false;
        boolean hasOpaque = false;
        for (int p : pixels) {
            if ((p >>> 24) == 0)
                hasTransparent = true;
            else
                hasOpaque = true;
            if (hasTransparent && hasOpaque)
                break;
        }
        if (!hasTransparent || !hasOpaque)
            return src;

        int[] cur = pixels.clone();
        int[] next = cur.clone();
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int p = cur[row + x];
                    if ((p >>> 24) != 0)
                        continue;
                    int rSum = 0, gSum = 0, bSum = 0, count = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        int ny = y + dy;
                        if (ny < 0 || ny >= h)
                            continue;
                        int nrow = ny * w;
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0)
                                continue;
                            int nx = x + dx;
                            if (nx < 0 || nx >= w)
                                continue;
                            int np = cur[nrow + nx];
                            if ((np >>> 24) != 0) {
                                rSum += np & 0xFF;
                                gSum += (np >>> 8) & 0xFF;
                                bSum += (np >>> 16) & 0xFF;
                                count++;
                            }
                        }
                    }
                    if (count > 0) {
                        int avgRgb = (rSum / count) | ((gSum / count) << 8) | ((bSum / count) << 16);
                        // Keep alpha = 0 on final pass; mark temporarily opaque during pass 0 for 2-px bleed.
                        next[row + x] = pass == 0 ? (avgRgb | (1 << 24)) : avgRgb;
                    }
                }
            }
            int[] tmp = cur;
            cur = next;
            next = tmp;
            System.arraycopy(cur, 0, next, 0, cur.length);
        }
        // Restore original alpha channel exactly.
        for (int i = 0; i < cur.length; i++) {
            cur[i] = (cur[i] & 0x00FFFFFF) | (pixels[i] & 0xFF000000);
        }
        return RgbaImage.copy(cur, w, h);
    }

    static BufferedImage toBufferedImage(RgbaImage img) {
        int w = img.width();
        int h = img.height();
        int[] src = img.pixels();
        boolean hasAlpha = false;
        for (int p : src) {
            if (((p >>> 24) & 0xFF) < 255) {
                hasAlpha = true;
                break;
            }
        }
        BufferedImage bi = new BufferedImage(w, h, hasAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        int[] dst = new int[w * h];
        for (int i = 0; i < src.length; i++) {
            int p = src[i];
            int r = p & 0xFF;
            int g = (p >>> 8) & 0xFF;
            int b = (p >>> 16) & 0xFF;
            int a = (p >>> 24) & 0xFF;
            dst[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        bi.setRGB(0, 0, w, h, dst, 0, w);
        return bi;
    }

    static RgbaImage fromBufferedImage(BufferedImage bi) {
        int w = bi.getWidth();
        int h = bi.getHeight();
        int[] argb = new int[w * h];
        bi.getRGB(0, 0, w, h, argb, 0, w);
        boolean hasAlpha = bi.getColorModel().hasAlpha();
        RgbaImage out = RgbaImage.uninitialized(w, h);
        int[] dst = out.pixels();
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            int a = hasAlpha ? ((p >>> 24) & 0xFF) : 255;
            int r = (p >>> 16) & 0xFF;
            int g = (p >>> 8) & 0xFF;
            int b = p & 0xFF;
            dst[i] = r | (g << 8) | (b << 16) | (a << 24);
        }
        return out;
    }

    /**
     * Returns {@code true} when {@code src} uses binary cutout alpha (only {@code 0} and {@code 255},
     * with at least one pixel of each).
     */
    static boolean hasBinaryCutoutAlpha(RgbaImage src) {
        if (src == null || src.isEmpty())
            return false;
        boolean hasTransparent = false;
        boolean hasOpaque = false;
        for (int p : src.pixels()) {
            int a = (p >>> 24) & 0xFF;
            if (a == 0) {
                hasTransparent = true;
            } else if (a == 255) {
                hasOpaque = true;
            } else {
                return false;
            }
        }
        return hasTransparent && hasOpaque;
    }

    /**
     * Steepens intermediate alpha values produced by bicubic alpha resizing on binary cutout sprites
     * using {@code smoothstep(0.35, 0.65, a)}, preserving RGB so bled edge colors prevent dark halos.
     */
    static void sharpenCutoutAlpha(RgbaImage img) {
        int[] pixels = img.pixels();
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int a = (p >>> 24) & 0xFF;
            if (a == 0 || a == 255)
                continue;
            float t = Math.clamp((a / 255.0f - 0.35f) / 0.30f, 0.0f, 1.0f);
            float s = t * t * (3.0f - 2.0f * t);
            int newA = Math.round(s * 255.0f);
            pixels[i] = (p & 0x00FFFFFF) | (newA << 24);
        }
    }

    private synchronized RgbaImage runUpscale(RgbaImage source) {
        if (failed || upscaler == null)
            return source;
        try {
            boolean binaryCutout = hasBinaryCutoutAlpha(source);
            RgbaImage prepped = bleedTransparentEdges(source);
            BufferedImage out = upscaler.upscale(toBufferedImage(prepped));
            RgbaImage result = fromBufferedImage(out);
            if (binaryCutout)
                sharpenCutoutAlpha(result);
            return result;
        } catch (Throwable t) {
            mmWarning("jscyl texture upscale failed ({}x{}): {}", source.width(), source.height(), t.getMessage());
            return source;
        }
    }

    private void ensureInitialized() {
        if (initialized)
            return;
        initialized = true;

        try {
            Path[] modelFiles = resolveModelFiles();
            if (modelFiles == null) {
                failed = true;
                return;
            }
            Path paramPath = modelFiles[0];
            Path binPath = modelFiles[1];

            boolean activeVulkan = useVulkan;
            int probedScale = tryCreateAndProbe(paramPath, binPath, activeVulkan);
            if (probedScale <= 0 && activeVulkan) {
                mmWarning("jscyl Vulkan initialization/probe failed; falling back to CPU mode.");
                closeQuietly();
                activeVulkan = false;
                probedScale = tryCreateAndProbe(paramPath, binPath, false);
            }
            if (probedScale <= 0 || upscaler == null) {
                failed = true;
                closeQuietly();
                return;
            }

            scaleFactor = probedScale;
            mmInfo("jscyl texture upscaler initialized (model: {}, scale: {}x, vulkan: {}).",
                    modelTag, scaleFactor, activeVulkan);
        } catch (Throwable t) {
            mmWarning("Failed to initialize jscyl texture upscaler: {}", t.getMessage());
            failed = true;
            closeQuietly();
        }
    }

    private int tryCreateAndProbe(Path paramPath, Path binPath, boolean vulkan) {
        ImageUpscaler candidate = createUpscaler(paramPath, binPath, vulkan);
        if (candidate == null)
            return 0;
        try {
            BufferedImage probe = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
            BufferedImage probeOut = candidate.upscale(probe);
            upscaler = candidate;
            return Math.max(1, probeOut.getWidth() / 8);
        } catch (Throwable t) {
            mmWarning("jscyl probe(vulkan={}) failed: {}", vulkan, t.getMessage());
            try {
                candidate.close();
            } catch (Throwable ignored) {
            }
            return 0;
        }
    }

    private static ImageUpscaler createUpscaler(Path paramPath, Path binPath, boolean vulkan) {
        try {
            UpscaleOptions opts = UpscaleOptions.builder()
                    .useVulkan(vulkan)
                    .tileSize(256)
                    .tilePad(10)
                    .build();
            return ImageUpscaler.create(paramPath, binPath, opts);
        } catch (Throwable t) {
            mmWarning("jscyl create(vulkan={}) failed: {}", vulkan, t.getMessage());
            return null;
        }
    }

    private Path[] resolveModelFiles() throws IOException {
        String user = sanitizeTag(System.getProperty("user.name", "user"));
        Path extractDir = Path.of(System.getProperty("java.io.tmpdir"), "jenroth-jscyl-models-" + user);

        if (!customModelBasePath.isEmpty()) {
            Path base = Path.of(customModelBasePath);
            Path paramPath;
            Path binPath;
            String strippedName;
            if (Files.isDirectory(base)) {
                strippedName = DEFAULT_MODEL_NAME;
                paramPath = base.resolve(DEFAULT_MODEL_NAME + ".param");
                binPath = base.resolve(DEFAULT_MODEL_NAME + ".bin");
                modelTag = DEFAULT_MODEL_NAME;
            } else {
                String str = customModelBasePath;
                if (str.endsWith(".param"))
                    str = str.substring(0, str.length() - 6);
                else if (str.endsWith(".bin"))
                    str = str.substring(0, str.length() - 4);
                paramPath = Path.of(str + ".param");
                binPath = Path.of(str + ".bin");
                strippedName = paramPath.getFileName().toString().replaceFirst("\\.param$", "");
                modelTag = sanitizeTag(strippedName);
            }
            if (Files.isRegularFile(paramPath) && Files.isRegularFile(binPath))
                return new Path[] {paramPath, binPath};

            String bundledParamRes = BUNDLED_MODEL_RESOURCE_DIR + strippedName + ".param";
            String bundledBinRes = BUNDLED_MODEL_RESOURCE_DIR + strippedName + ".bin";
            if (JscylTextureUpscaler.class.getResource(bundledParamRes) != null
                    && JscylTextureUpscaler.class.getResource(bundledBinRes) != null) {
                Files.createDirectories(extractDir);
                modelTag = sanitizeTag(strippedName);
                Path paramOut = extractResource(bundledParamRes, extractDir.resolve(strippedName + ".param"));
                Path binOut = extractResource(bundledBinRes, extractDir.resolve(strippedName + ".bin"));
                if (paramOut != null && binOut != null)
                    return new Path[] {paramOut, binOut};
            }

            mmWarning("Custom jscyl model files not found: '{}' / '{}'; trying bundled model.", paramPath, binPath);
        }

        modelTag = DEFAULT_MODEL_NAME;
        String paramRes = BUNDLED_MODEL_RESOURCE_DIR + DEFAULT_MODEL_NAME + ".param";
        String binRes = BUNDLED_MODEL_RESOURCE_DIR + DEFAULT_MODEL_NAME + ".bin";
        Files.createDirectories(extractDir);
        Path paramOut = extractResource(paramRes, extractDir.resolve(DEFAULT_MODEL_NAME + ".param"));
        Path binOut = extractResource(binRes, extractDir.resolve(DEFAULT_MODEL_NAME + ".bin"));
        if (paramOut == null || binOut == null) {
            mmWarning("Bundled jscyl model resources not found in classpath: {}", paramRes);
            return null;
        }
        return new Path[] {paramOut, binOut};
    }

    private static Path extractResource(String resourcePath, Path target) throws IOException {
        try (InputStream in = JscylTextureUpscaler.class.getResourceAsStream(resourcePath)) {
            if (in == null)
                return null;
            if (Files.isRegularFile(target) && Files.size(target) > 0)
                return target;
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        }
    }

    private String cachePath(String key) {
        return "cache/jscyl/" + modelTag + "/" + key + ".jsyl";
    }

    private RgbaImage readDiskCache(String key) {
        if (ufs == null)
            return null;
        String path = cachePath(key);
        if (!ufs.exists(path))
            return null;
        try {
            Blob blob = ufs.read(path);
            return decodeCacheBlob(blob.toByteArray());
        } catch (Throwable t) {
            return null;
        }
    }

    private void writeDiskCache(String key, RgbaImage img) {
        if (ufs == null)
            return;
        try {
            byte[] encoded = encodeCacheBlob(img);
            ufs.write(cachePath(key), Blob.view(encoded));
        } catch (Throwable t) {
            mmWarning("Failed to write jscyl disk cache entry '{}': {}", key, t.getMessage());
        }
    }

    static byte[] encodeCacheBlob(RgbaImage img) throws IOException {
        int[] pixels = img.pixels();
        ByteBuffer raw = ByteBuffer.allocate(16 + pixels.length * Integer.BYTES).order(ByteOrder.BIG_ENDIAN);
        raw.putInt(CACHE_MAGIC);
        raw.putInt(CACHE_VERSION);
        raw.putInt(img.width());
        raw.putInt(img.height());
        raw.asIntBuffer().put(pixels);

        ByteArrayOutputStream baos = new ByteArrayOutputStream(raw.capacity() / 2);
        try (GZIPOutputStream gz = new GZIPOutputStream(baos)) {
            gz.write(raw.array());
        }
        return baos.toByteArray();
    }

    static RgbaImage decodeCacheBlob(byte[] data) throws IOException {
        byte[] rawBytes;
        try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data))) {
            rawBytes = gz.readAllBytes();
        }
        if (rawBytes.length < 16)
            return null;
        ByteBuffer buf = ByteBuffer.wrap(rawBytes).order(ByteOrder.BIG_ENDIAN);
        if (buf.getInt() != CACHE_MAGIC || buf.getInt() != CACHE_VERSION)
            return null;
        int w = buf.getInt();
        int h = buf.getInt();
        if (w <= 0 || h <= 0 || (long) w * h > 16_777_216L)
            return null;
        int expectedBytes = 16 + w * h * Integer.BYTES;
        if (rawBytes.length < expectedBytes)
            return null;
        RgbaImage img = RgbaImage.uninitialized(w, h);
        buf.asIntBuffer().get(img.pixels(), 0, w * h);
        return img;
    }

    static String contentHash(RgbaImage img) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            int w = img.width();
            int h = img.height();
            byte[] hdr = {
                (byte) (w >>> 24), (byte) (w >>> 16), (byte) (w >>> 8), (byte) w,
                (byte) (h >>> 24), (byte) (h >>> 16), (byte) (h >>> 8), (byte) h
            };
            md.update(hdr);
            int[] pixels = img.pixels();
            byte[] buf = new byte[Math.min(pixels.length, 4096) * 4];
            int idx = 0;
            while (idx < pixels.length) {
                int chunk = Math.min(pixels.length - idx, 4096);
                for (int i = 0; i < chunk; i++) {
                    int p = pixels[idx + i];
                    int off = i * 4;
                    buf[off] = (byte) p;
                    buf[off + 1] = (byte) (p >>> 8);
                    buf[off + 2] = (byte) (p >>> 16);
                    buf[off + 3] = (byte) (p >>> 24);
                }
                md.update(buf, 0, chunk * 4);
                idx += chunk;
            }
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(24);
            for (int i = 0; i < 12; i++) {
                int b = digest[i] & 0xFF;
                sb.append(Character.forDigit(b >>> 4, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sanitizeTag(String raw) {
        String s = raw.replaceAll("[^a-zA-Z0-9._-]", "_");
        return s.isEmpty() ? DEFAULT_MODEL_NAME : s;
    }

    private void closeQuietly() {
        if (upscaler != null) {
            try {
                upscaler.close();
            } catch (Throwable ignored) {
            }
            upscaler = null;
        }
    }

    @Override
    public void close() {
        closed = true;
        ExecutorService exec;
        synchronized (this) {
            exec = asyncExecutor;
            asyncExecutor = null;
        }
        if (exec != null) {
            exec.shutdownNow();
            try {
                exec.awaitTermination(2, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (this) {
            closeQuietly();
            memCache.clear();
            pendingKeys.clear();
        }
    }
}
