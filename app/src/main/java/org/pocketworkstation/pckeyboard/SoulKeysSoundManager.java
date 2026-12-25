package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Low-latency, app-owned keyboard sound packs.
 *
 * The short PCM samples are synthesized locally and cached as tiny WAV files,
 * then preloaded by SoundPool. No network access, media decoding or file I/O
 * occurs on the keypress path.
 */
public final class SoulKeysSoundManager {
    private static final String[] PACK_IDS = {
            "soft", "mechanical", "thock", "typewriter"
    };
    private static final int SAMPLE_RATE = 22050;
    private static final int VARIANTS = 4;
    private static final int CATEGORY_KEY = 0;
    private static final int CATEGORY_SPACE = 1;
    private static final int CATEGORY_ENTER = 2;
    private static final int CATEGORY_BACKSPACE = 3;
    private static final int CATEGORY_COUNT = 4;
    private static final int NO_PENDING_PREVIEW = Integer.MIN_VALUE;

    private static final float[] BASE_FREQUENCIES = { 1180.0f, 2480.0f, 520.0f, 1640.0f };
    private static final float[] NOISE_LEVELS = { 0.34f, 0.72f, 0.27f, 0.68f };
    private static final float[] BODY_LEVELS = { 0.54f, 0.38f, 0.80f, 0.46f };
    private static final float[] DECAY_RATES = { 76.0f, 98.0f, 48.0f, 88.0f };
    private static final float[] PACK_GAINS = { 0.92f, 0.88f, 0.96f, 0.84f };

    private final Context context;
    private final Random random = new Random();
    private final int[][][] sampleIds =
            new int[PACK_IDS.length][CATEGORY_COUNT][VARIANTS];
    private final int[][] lastVariant = new int[PACK_IDS.length][CATEGORY_COUNT];
    private final Map<Integer, SampleInfo> sampleInfo = new HashMap<Integer, SampleInfo>();

    private SoundPool soundPool;
    private AudioManager audioManager;
    private String selectedPack = "soft";
    private float volume = 0.65f;
    private boolean separateSpace = true;
    private boolean separateEnter = true;
    private boolean separateBackspace = true;
    private boolean released;
    private boolean loadingStarted;
    private String pendingPreviewPack;
    private int pendingPreviewCode = NO_PENDING_PREVIEW;

    public SoulKeysSoundManager(Context sourceContext) {
        context = sourceContext.getApplicationContext();
        for (int pack = 0; pack < PACK_IDS.length; pack++) {
            for (int category = 0; category < CATEGORY_COUNT; category++) {
                lastVariant[pack][category] = -1;
                for (int variant = 0; variant < VARIANTS; variant++) {
                    sampleIds[pack][category][variant] = 0;
                }
            }
        }

        try {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(12)
                    .setAudioAttributes(attributes)
                    .build();
            soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
                synchronized (SoulKeysSoundManager.this) {
                    SampleInfo info = sampleInfo.get(sampleId);
                    if (info != null) {
                        info.ready = status == 0;
                    }
                    tryPendingPreview();
                }
            });
        } catch (RuntimeException error) {
            // Older vendor audio stacks occasionally reject SoundPool creation.
            // The IME remains usable and falls back to Android key effects.
            soundPool = null;
        }

        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    }

    public synchronized void configure(SharedPreferences preferences) {
        if (preferences == null || released) return;
        selectedPack = normalizePack(preferences.getString("soulkeys_sound_pack", "soft"));
        int percent = preferences.getInt("soulkeys_sound_volume", 65);
        volume = Math.max(0, Math.min(100, percent)) / 100.0f;
        separateSpace = preferences.getBoolean("soulkeys_sound_space", true);
        separateEnter = preferences.getBoolean("soulkeys_sound_enter", true);
        separateBackspace = preferences.getBoolean("soulkeys_sound_backspace", true);
        if (preferences.getBoolean("sound_on", false)) {
            ensureSamplesLoading();
        }
    }

    public synchronized void play(int primaryCode) {
        if (released || volume <= 0.0f) return;

        int category = categoryForCode(primaryCode);
        if ((category == CATEGORY_SPACE && !separateSpace)
                || (category == CATEGORY_ENTER && !separateEnter)
                || (category == CATEGORY_BACKSPACE && !separateBackspace)) {
            category = CATEGORY_KEY;
        }

        int packIndex = indexOfPack(selectedPack);
        if (soundPool == null) {
            playSystemFallback(category);
            return;
        }
        int soundId = pickReadySample(packIndex, category);
        if (soundId == 0) {
            playSystemFallback(category);
            return;
        }

        float gain = Math.max(0.0f, Math.min(1.0f,
                volume * PACK_GAINS[packIndex]));
        if (gain > 0.0f && soundPool != null) {
            soundPool.play(soundId, gain, gain, 1, 0, 1.0f);
        }
    }

    /** Preview one pack from the settings screen; pending previews wait for preload. */
    public synchronized void preview(String pack, int primaryCode) {
        if (released) return;
        pendingPreviewPack = normalizePack(pack);
        pendingPreviewCode = primaryCode;
        ensureSamplesLoading();
        tryPendingPreview();
    }

    public synchronized void release() {
        if (released) return;
        released = true;
        pendingPreviewCode = NO_PENDING_PREVIEW;
        pendingPreviewPack = null;
        sampleInfo.clear();
        if (soundPool != null) {
            try {
                soundPool.setOnLoadCompleteListener(null);
                soundPool.release();
            } catch (RuntimeException ignored) {
                // Audio service teardown must never interrupt IME teardown.
            }
            soundPool = null;
        }
    }

    private synchronized void ensureSamplesLoading() {
        if (released || soundPool == null || loadingStarted) return;
        loadingStarted = true;
        Thread loader = new Thread(this::loadSamples, "SoulKeys-SoundLoader");
        loader.setDaemon(true);
        loader.start();
    }

    private void loadSamples() {
        File cache = new File(context.getCacheDir(), "soulkeys-sound-v1");
        if (!cache.isDirectory() && !cache.mkdirs()) return;

        for (int pack = 0; pack < PACK_IDS.length; pack++) {
            for (int category = 0; category < CATEGORY_COUNT; category++) {
                for (int variant = 0; variant < VARIANTS; variant++) {
                    synchronized (this) {
                        if (released || soundPool == null) return;
                    }

                    File wave = new File(cache, PACK_IDS[pack] + "-"
                            + category + "-" + variant + ".wav");
                    try {
                        ensureWaveFile(wave, pack, category, variant);
                    } catch (IOException error) {
                        continue;
                    }

                    synchronized (this) {
                        if (released || soundPool == null) return;
                        int soundId;
                        try {
                            soundId = soundPool.load(wave.getAbsolutePath(), 1);
                        } catch (RuntimeException error) {
                            continue;
                        }
                        if (soundId > 0) {
                            sampleIds[pack][category][variant] = soundId;
                            sampleInfo.put(soundId, new SampleInfo());
                        }
                    }
                }
            }
        }
    }

    private int pickReadySample(int pack, int category) {
        if (soundPool == null || pack < 0 || pack >= PACK_IDS.length) return 0;

        int readyCount = 0;
        for (int variant = 0; variant < VARIANTS; variant++) {
            int id = sampleIds[pack][category][variant];
            SampleInfo info = sampleInfo.get(id);
            if (id > 0 && info != null && info.ready) readyCount++;
        }
        if (readyCount == 0) return 0;

        int previous = lastVariant[pack][category];
        int candidate = random.nextInt(VARIANTS);
        for (int attempt = 0; attempt < VARIANTS * 2; attempt++) {
            int variant = (candidate + attempt) % VARIANTS;
            int id = sampleIds[pack][category][variant];
            SampleInfo info = sampleInfo.get(id);
            if (id > 0 && info != null && info.ready
                    && (variant != previous || readyCount == 1)) {
                lastVariant[pack][category] = variant;
                return id;
            }
        }
        return 0;
    }

    private void tryPendingPreview() {
        if (released || pendingPreviewCode == NO_PENDING_PREVIEW) return;
        int category = categoryForCode(pendingPreviewCode);
        if (soundPool == null) {
            pendingPreviewCode = NO_PENDING_PREVIEW;
            pendingPreviewPack = null;
            playSystemFallback(category);
            return;
        }
        int pack = indexOfPack(pendingPreviewPack);
        int soundId = pickReadySample(pack, category);
        if (soundId == 0) return;

        pendingPreviewCode = NO_PENDING_PREVIEW;
        pendingPreviewPack = null;
        float gain = Math.max(0.0f, Math.min(1.0f,
                volume * PACK_GAINS[pack]));
        if (gain > 0.0f) soundPool.play(soundId, gain, gain, 1, 0, 1.0f);
    }

    private void playSystemFallback(int category) {
        if (audioManager == null) return;
        int effect = AudioManager.FX_KEYPRESS_STANDARD;
        if (category == CATEGORY_BACKSPACE) {
            effect = AudioManager.FX_KEYPRESS_DELETE;
        } else if (category == CATEGORY_ENTER) {
            effect = AudioManager.FX_KEYPRESS_RETURN;
        } else if (category == CATEGORY_SPACE) {
            effect = AudioManager.FX_KEYPRESS_SPACEBAR;
        }
        try {
            audioManager.playSoundEffect(effect, volume);
        } catch (RuntimeException ignored) {
            // Device audio failures must not break text input or key repeat.
        }
    }

    private static int categoryForCode(int code) {
        if (code == Keyboard.KEYCODE_DELETE) return CATEGORY_BACKSPACE;
        if (code == '\n') return CATEGORY_ENTER;
        if (code == ' ') return CATEGORY_SPACE;
        return CATEGORY_KEY;
    }

    private static int indexOfPack(String pack) {
        for (int i = 0; i < PACK_IDS.length; i++) {
            if (PACK_IDS[i].equals(pack)) return i;
        }
        return 0;
    }

    private static String normalizePack(String pack) {
        if (pack != null) {
            for (String id : PACK_IDS) {
                if (id.equals(pack)) return id;
            }
        }
        return "soft";
    }

    private static short[] synthesize(int pack, int category, int variant) {
        int durationMs = category == CATEGORY_ENTER ? 88
                : (category == CATEGORY_SPACE ? 72
                : (category == CATEGORY_BACKSPACE ? 58 : 48));
        int frames = SAMPLE_RATE * durationMs / 1000;
        short[] pcm = new short[frames];

        float frequency = BASE_FREQUENCIES[pack];
        if (category == CATEGORY_SPACE) frequency *= 0.72f;
        else if (category == CATEGORY_ENTER) frequency *= 0.58f;
        else if (category == CATEGORY_BACKSPACE) frequency *= 1.16f;
        frequency *= 1.0f + (variant - 1.5f) * 0.035f;

        float noiseLevel = NOISE_LEVELS[pack]
                * (category == CATEGORY_SPACE ? 0.72f : 1.0f);
        float bodyLevel = BODY_LEVELS[pack]
                * (category == CATEGORY_ENTER ? 1.18f : 1.0f);
        float decay = DECAY_RATES[pack]
                * (category == CATEGORY_SPACE ? 0.78f : 1.0f);
        long state = 0x6a09e667f3bcc909L
                ^ ((long) pack << 32) ^ ((long) category << 20) ^ variant;

        for (int i = 0; i < frames; i++) {
            state ^= state << 13;
            state ^= state >>> 7;
            state ^= state << 17;
            float noise = ((state & 0xffffL) / 32767.5f) - 1.0f;
            float time = (float) i / SAMPLE_RATE;
            float attack = (float) Math.exp(-time * 185.0f);
            float envelope = (float) Math.exp(-time * decay);
            float body = (float) Math.sin(2.0 * Math.PI * frequency * time)
                    * envelope * bodyLevel * 0.64f;
            float overtone = (float) Math.sin(
                    2.0 * Math.PI * frequency * 2.37f * time)
                    * envelope * bodyLevel * 0.13f;
            float transientNoise = noise * attack * noiseLevel * 0.74f;
            float secondary = 0.0f;

            if (category == CATEGORY_ENTER || pack == 3) {
                float delay = category == CATEGORY_ENTER ? 0.012f : 0.016f;
                float elapsed = time - delay;
                if (elapsed >= 0.0f) {
                    secondary = (float) Math.sin(
                            2.0 * Math.PI * frequency * 1.31f * elapsed)
                            * (float) Math.exp(-elapsed * 145.0f) * 0.17f;
                }
            }

            float mixed = body + overtone + transientNoise + secondary;
            mixed = mixed / (1.0f + Math.abs(mixed) * 0.42f);
            mixed = Math.max(-1.0f, Math.min(1.0f, mixed));
            pcm[i] = (short) (mixed * 32767.0f);
        }
        return pcm;
    }

    private static long expectedWaveLength(int category) {
        int durationMs = category == CATEGORY_ENTER ? 88
                : (category == CATEGORY_SPACE ? 72
                : (category == CATEGORY_BACKSPACE ? 58 : 48));
        return 44L + (SAMPLE_RATE * durationMs / 1000) * 2L;
    }

    /**
     * Write to a unique temporary file and rename it into place. The IME and
     * settings preview can own separate managers at the same time, so writing
     * directly to a shared cache filename could expose a partially written WAV.
     */
    private static void ensureWaveFile(File wave, int pack, int category, int variant)
            throws IOException {
        long expectedLength = expectedWaveLength(category);
        if (wave.isFile() && wave.length() == expectedLength) return;

        File parent = wave.getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
            throw new IOException("Cannot create sound cache directory");
        }

        File temporary = File.createTempFile("soulkeys-", ".tmp", parent);
        try {
            writeWave(temporary, synthesize(pack, category, variant));
            if (temporary.length() != expectedLength) {
                throw new IOException("Generated WAV has an unexpected length");
            }
            if (!temporary.renameTo(wave)
                    && (!wave.isFile() || wave.length() != expectedLength)) {
                if (wave.exists() && !wave.delete()) {
                    throw new IOException("Cannot replace invalid cached WAV");
                }
                if (!temporary.renameTo(wave)
                        && (!wave.isFile() || wave.length() != expectedLength)) {
                    throw new IOException("Cannot publish generated WAV");
                }
            }
        } finally {
            if (temporary.exists()) temporary.delete();
        }
    }

    private static void writeWave(File file, short[] pcm) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create sound cache directory");
        }
        FileOutputStream output = new FileOutputStream(file, false);
        try {
            int dataLength = pcm.length * 2;
            writeAscii(output, "RIFF");
            writeLe32(output, 36 + dataLength);
            writeAscii(output, "WAVE");
            writeAscii(output, "fmt ");
            writeLe32(output, 16);
            writeLe16(output, 1);
            writeLe16(output, 1);
            writeLe32(output, SAMPLE_RATE);
            writeLe32(output, SAMPLE_RATE * 2);
            writeLe16(output, 2);
            writeLe16(output, 16);
            writeAscii(output, "data");
            writeLe32(output, dataLength);
            for (short sample : pcm) writeLe16(output, sample & 0xffff);
            output.flush();
        } finally {
            output.close();
        }
    }

    private static void writeAscii(FileOutputStream output, String value)
            throws IOException {
        output.write(value.getBytes("US-ASCII"));
    }

    private static void writeLe16(FileOutputStream output, int value)
            throws IOException {
        output.write(value & 0xff);
        output.write((value >>> 8) & 0xff);
    }

    private static void writeLe32(FileOutputStream output, int value)
            throws IOException {
        output.write(value & 0xff);
        output.write((value >>> 8) & 0xff);
        output.write((value >>> 16) & 0xff);
        output.write((value >>> 24) & 0xff);
    }

    private static final class SampleInfo {
        boolean ready;

        SampleInfo() { }
    }
}
