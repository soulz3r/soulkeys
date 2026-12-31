package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Plays Monkeytype recordings, tones and the Android system keyboard click. */
public final class SoulKeysSoundManager {
    private static final String[] PACK_IDS = {
            "click", "beep", "pop", "nk-creams", "typewriter", "osu",
            "hitmarker", "fist-fight", "rubber-keys", "fart",
            "akko-lavenders", "cherrymx-black-abs", "cherrymx-black-pbt",
            "cherrymx-blue-abs", "cherrymx-blue-pbt", "cherrymx-brown-pbt",
            "kailh-box-white", "razer-green", "tealios-v2", "trust-gxt-865"
    };
    private static final int[] VARIANT_COUNTS = {
            3, 3, 3, 6, 6, 3, 3, 8, 5, 8,
            10, 10, 10, 10, 10, 10, 10, 10, 10, 10
    };
    private static final int MAX_VARIANTS = 10;
    private static final int MAX_LOAD_RETRIES = 1;
    private static final String TAG = "SoulKeysSound";
    private static final String[] TONE_IDS = {
            "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone"
    };
    private static final String ASSET_ROOT = "soulkeys/monkeytype-sounds";
    private static final String CACHE_DIRECTORY = "soulkeys-monkeytype-gpl3-v2";
    private static final int NO_PENDING_PREVIEW = -1;

    private final Context context;
    private final AudioManager audioManager;
    private final SoulKeysTonePlayer tonePlayer = new SoulKeysTonePlayer();
    private final Random random = new Random();
    private final int[][] sampleIds = new int[PACK_IDS.length][MAX_VARIANTS];
    private final int[] lastVariant = new int[PACK_IDS.length];
    private final boolean[] loadingPacks = new boolean[PACK_IDS.length];
    private final boolean[] loadedPacks = new boolean[PACK_IDS.length];
    private final int[] pendingSamples = new int[PACK_IDS.length];
    private final int[] readySamples = new int[PACK_IDS.length];
    private final Map<Integer, SampleInfo> sampleInfo = new HashMap<Integer, SampleInfo>();

    private SoundPool soundPool;
    private String selectedSound = "akko-lavenders";
    private float volume = 0.65f;
    private boolean masterEnabled;
    private boolean soundCharacters = true;
    private boolean soundSpace = true;
    private boolean soundDelete = true;
    private boolean soundEnter = true;
    private boolean soundModifiers = true;
    private boolean soundFunction = true;
    private boolean released;
    private int pendingPreview = NO_PENDING_PREVIEW;

    public SoulKeysSoundManager(Context sourceContext) {
        context = sourceContext.getApplicationContext();
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        for (int pack = 0; pack < PACK_IDS.length; pack++) lastVariant[pack] = -1;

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
                        if (status == 0) {
                            info.ready = true;
                            readySamples[info.pack]++;
                            finishSampleLoad(info.pack);
                        } else {
                            Log.w(TAG, "SoundPool decode failed for "
                                    + PACK_IDS[info.pack] + "/" + (info.variant + 1)
                                    + ".wav (status " + status + ")");
                            sampleInfo.remove(sampleId);
                            sampleIds[info.pack][info.variant] = 0;
                            boolean retryQueued = false;
                            if (!released && info.attempt < MAX_LOAD_RETRIES
                                    && soundPool != null) {
                                try {
                                    int retryId = soundPool.load(info.path, 1);
                                    if (retryId > 0) {
                                        sampleIds[info.pack][info.variant] = retryId;
                                        sampleInfo.put(retryId, new SampleInfo(
                                                info.pack, info.variant, info.path,
                                                info.attempt + 1));
                                        retryQueued = true;
                                    } else {
                                        Log.w(TAG, "SoundPool retry could not queue "
                                                + PACK_IDS[info.pack] + "/" + (info.variant + 1));
                                    }
                                } catch (RuntimeException error) {
                                    Log.w(TAG, "SoundPool retry failed for "
                                            + PACK_IDS[info.pack] + "/" + (info.variant + 1),
                                            error);
                                }
                            }
                            if (!retryQueued) finishSampleLoad(info.pack);
                        }
                    }
                    tryPendingPreview();
                }
            });
        } catch (RuntimeException error) {
            soundPool = null;
        }
    }

    public synchronized void configure(SharedPreferences preferences) {
        if (preferences == null || released) return;
        String nextSound = normalizeSound(
                preferences.getString("soulkeys_sound_pack", "akko-lavenders"));
        if (!nextSound.equals(selectedSound)) {
            pendingPreview = NO_PENDING_PREVIEW;
        }
        selectedSound = nextSound;
        int percent = preferences.getInt("soulkeys_sound_volume", 65);
        volume = Math.max(0, Math.min(100, percent)) / 100.0f;
        masterEnabled = preferences.getBoolean("sound_on", false);
        soundCharacters = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_characters");
        soundSpace = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_space");
        soundDelete = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_delete");
        soundEnter = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_enter");
        soundModifiers = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_modifiers");
        soundFunction = SoulKeysKeyboardSettings.bool(preferences, "soulkeys_sound_function");
        if (masterEnabled && volume > 0.0f
                && !"gboard".equals(selectedSound) && !isTone(selectedSound)) {
            // Warm only when normal key sounds are enabled. Explicit Settings
            // previews still load on demand even while the master switch is off.
            ensureSamplesLoading(indexOfPack(selectedSound));
        }
    }

    public synchronized void play(int primaryCode) {
        if (released || !masterEnabled || volume <= 0.0f
                || !isSoundEventEnabled(primaryCode)) return;
        if ("gboard".equals(selectedSound)) {
            playSystemClick(primaryCode);
            return;
        }
        if (isTone(selectedSound)) {
            tonePlayer.play(selectedSound, primaryCode, volume);
            return;
        }
        int pack = indexOfPack(selectedSound);
        int sampleId = pickReadySample(pack);
        if (sampleId > 0 && soundPool != null) {
            soundPool.play(sampleId, volume, volume, 1, 0, 1.0f);
        } else {
            ensureSamplesLoading(pack);
        }
    }

    /** Preview a sound option from the settings screen. */
    public synchronized void preview(String sound, int primaryCode) {
        if (released) return;
        // A newer explicit preview supersedes any asynchronous sample still loading.
        pendingPreview = NO_PENDING_PREVIEW;
        String normalized = normalizeSound(sound);
        if ("gboard".equals(normalized)) {
            playSystemClick(primaryCode);
            return;
        }
        if (isTone(normalized)) {
            tonePlayer.play(normalized, primaryCode, volume);
            return;
        }
        pendingPreview = indexOfPack(normalized);
        ensureSamplesLoading(pendingPreview);
        tryPendingPreview();
    }

    public synchronized void release() {
        if (released) return;
        released = true;
        pendingPreview = NO_PENDING_PREVIEW;
        sampleInfo.clear();
        tonePlayer.release();
        if (soundPool != null) {
            try {
                soundPool.setOnLoadCompleteListener(null);
                soundPool.release();
            } catch (RuntimeException ignored) {
                // Audio teardown must not interrupt IME teardown.
            }
            soundPool = null;
        }
    }

    private boolean isSoundEventEnabled(int primaryCode) {
        if (primaryCode == 32) return soundSpace;
        if (primaryCode == 10 || primaryCode == 13) return soundEnter;
        if (primaryCode == Keyboard.KEYCODE_DELETE) return soundDelete;
        if (primaryCode == Keyboard.KEYCODE_SHIFT
                || primaryCode == Keyboard.KEYCODE_MODE_CHANGE
                || primaryCode == LatinKeyboardView.KEYCODE_CTRL_LEFT
                || primaryCode == LatinKeyboardView.KEYCODE_ALT_LEFT
                || primaryCode == LatinKeyboardView.KEYCODE_META_LEFT
                || primaryCode == LatinKeyboardView.KEYCODE_FN) {
            return soundModifiers;
        }
        if (primaryCode > 0 && Character.isValidCodePoint(primaryCode)
                && !Character.isISOControl(primaryCode)) {
            return soundCharacters;
        }
        return soundFunction;
    }

    private void playSystemClick(int primaryCode) {
        if (audioManager == null) return;
        int effect = AudioManager.FX_KEYPRESS_STANDARD;
        if (primaryCode == Keyboard.KEYCODE_DELETE) {
            effect = AudioManager.FX_KEYPRESS_DELETE;
        } else if (primaryCode == 10) {
            effect = AudioManager.FX_KEYPRESS_RETURN;
        } else if (primaryCode == 32) {
            effect = AudioManager.FX_KEYPRESS_SPACEBAR;
        }
        try {
            audioManager.playSoundEffect(effect, volume);
        } catch (RuntimeException ignored) {
            // Some vendor audio services reject sound effects during shutdown.
        }
    }

    private synchronized void ensureSamplesLoading(final int pack) {
        if (released || soundPool == null || pack < 0
                || pack >= PACK_IDS.length || loadedPacks[pack]
                || loadingPacks[pack] || pendingSamples[pack] > 0) return;
        loadingPacks[pack] = true;
        pendingSamples[pack] = 0;
        readySamples[pack] = 0;
        Thread loader = new Thread(() -> loadSamples(pack),
                "SoulKeys-Monkeytype-" + PACK_IDS[pack]);
        loader.setDaemon(true);
        loader.start();
    }

    private void loadSamples(int pack) {
        File cache = new File(context.getCacheDir(), CACHE_DIRECTORY);
        int queued = 0;
        try {
            if (!cache.isDirectory() && !cache.mkdirs()) {
                Log.w(TAG, "Cannot create sound cache directory: " + cache);
                return;
            }

            for (int variant = 0; variant < VARIANT_COUNTS[pack]; variant++) {
                synchronized (this) {
                    if (released || soundPool == null) return;
                }

                File wave;
                try {
                    wave = cachePackAsset(cache, pack, variant);
                } catch (IOException error) {
                    Log.w(TAG, "Cannot prepare " + PACK_IDS[pack] + "/"
                            + (variant + 1) + ".wav; continuing with other variants", error);
                    continue;
                }

                synchronized (this) {
                    if (released || soundPool == null) return;
                    try {
                        int sampleId = soundPool.load(wave.getAbsolutePath(), 1);
                        if (sampleId > 0) {
                            sampleIds[pack][variant] = sampleId;
                            sampleInfo.put(sampleId, new SampleInfo(
                                    pack, variant, wave.getAbsolutePath(), 0));
                            pendingSamples[pack]++;
                            queued++;
                        } else {
                            Log.w(TAG, "SoundPool could not queue " + PACK_IDS[pack]
                                    + "/" + (variant + 1) + ".wav");
                        }
                    } catch (RuntimeException error) {
                        Log.w(TAG, "SoundPool threw while queuing " + PACK_IDS[pack]
                                + "/" + (variant + 1) + ".wav", error);
                    }
                }
            }
        } finally {
            synchronized (this) {
                loadingPacks[pack] = false;
                if (pendingSamples[pack] == 0) {
                    loadedPacks[pack] = readySamples[pack] > 0;
                }
                if (queued == 0 && !released) {
                    Log.w(TAG, "No samples queued for sound pack " + PACK_IDS[pack]
                            + "; a later preview or settings change can retry it");
                }
                tryPendingPreview();
            }
        }
    }

    private synchronized void finishSampleLoad(int pack) {
        if (pendingSamples[pack] > 0) pendingSamples[pack]--;
        if (pendingSamples[pack] == 0 && !loadingPacks[pack]) {
            loadedPacks[pack] = readySamples[pack] > 0;
            if (!loadedPacks[pack] && !released) {
                Log.w(TAG, "Sound pack " + PACK_IDS[pack]
                        + " has no decoded samples; it will be retried on next use");
            }
        }
    }

    private File cachePackAsset(File cache, int pack, int variant) throws IOException {
        File destination = new File(cache,
                PACK_IDS[pack] + "-" + (variant + 1) + ".wav");
        if (isValidWave(destination)) return destination;

        File temporary = File.createTempFile("soulkeys-", ".tmp", cache);
        String assetPath = ASSET_ROOT + "/" + PACK_IDS[pack]
                + "/" + (variant + 1) + ".wav";
        try {
            InputStream input = context.getAssets().open(
                    assetPath, AssetManager.ACCESS_STREAMING);
            try {
                FileOutputStream output = new FileOutputStream(temporary, false);
                try {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        if (Thread.currentThread().isInterrupted()) {
                            throw new IOException("Sound loading was interrupted");
                        }
                        output.write(buffer, 0, count);
                    }
                    output.flush();
                } finally {
                    output.close();
                }
            } finally {
                input.close();
            }
            if (!isValidWave(temporary)) {
                throw new IOException("Invalid Monkeytype WAV asset: " + assetPath);
            }
            if (destination.exists() && !destination.delete()) {
                throw new IOException("Cannot replace invalid cached sound");
            }
            if (!temporary.renameTo(destination)) {
                throw new IOException("Cannot publish cached sound");
            }
            return destination;
        } finally {
            if (temporary.exists()) temporary.delete();
        }
    }

    private static boolean isValidWave(File file) {
        if (file == null || !file.isFile() || file.length() < 44) return false;
        byte[] header = new byte[12];
        try {
            FileInputStream input = new FileInputStream(file);
            try {
                int offset = 0;
                while (offset < header.length) {
                    int count = input.read(header, offset, header.length - offset);
                    if (count < 0) return false;
                    offset += count;
                }
            } finally {
                input.close();
            }
        } catch (IOException error) {
            return false;
        }
        return header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'A'
                && header[10] == 'V' && header[11] == 'E';
    }

    private int pickReadySample(int pack) {
        if (soundPool == null || pack < 0 || pack >= PACK_IDS.length) return 0;
        int readyCount = 0;
        for (int variant = 0; variant < VARIANT_COUNTS[pack]; variant++) {
            int id = sampleIds[pack][variant];
            SampleInfo info = sampleInfo.get(id);
            if (id > 0 && info != null && info.ready) readyCount++;
        }
        if (readyCount == 0) return 0;

        int previous = lastVariant[pack];
        int candidate = random.nextInt(VARIANT_COUNTS[pack]);
        for (int attempt = 0; attempt < VARIANT_COUNTS[pack] * 2; attempt++) {
            int variant = (candidate + attempt) % VARIANT_COUNTS[pack];
            int id = sampleIds[pack][variant];
            SampleInfo info = sampleInfo.get(id);
            if (id > 0 && info != null && info.ready
                    && (variant != previous || readyCount == 1)) {
                lastVariant[pack] = variant;
                return id;
            }
        }
        return 0;
    }

    private void tryPendingPreview() {
        if (released || pendingPreview == NO_PENDING_PREVIEW) return;
        if (soundPool == null) {
            pendingPreview = NO_PENDING_PREVIEW;
            return;
        }
        int sampleId = pickReadySample(pendingPreview);
        if (sampleId == 0) return;
        pendingPreview = NO_PENDING_PREVIEW;
        if (volume > 0.0f) soundPool.play(sampleId, volume, volume, 1, 0, 1.0f);
    }

    private static int indexOfPack(String pack) {
        for (int i = 0; i < PACK_IDS.length; i++) {
            if (PACK_IDS[i].equals(pack)) return i;
        }
        return -1;
    }

    private static boolean isTone(String sound) {
        for (String tone : TONE_IDS) if (tone.equals(sound)) return true;
        return false;
    }

    private static String normalizeSound(String sound) {
        if ("gboard".equals(sound) || isTone(sound)) return sound;
        for (String id : PACK_IDS) if (id.equals(sound)) return id;
        return "akko-lavenders";
    }

    private static final class SampleInfo {
        final int pack;
        final int variant;
        final String path;
        final int attempt;
        boolean ready;

        SampleInfo(int pack, int variant, String path, int attempt) {
            this.pack = pack;
            this.variant = variant;
            this.path = path;
            this.attempt = attempt;
        }
    }
}
