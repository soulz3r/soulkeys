package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Plays the original Monkeytype mechanical-switch WAV recordings.
 *
 * Samples are copied from packaged assets into the app cache and preloaded by
 * SoundPool on a background thread. No file I/O, decoding or preference reads
 * occur on the keypress path.
 *
 * The bundled recordings and their separate GPL-3.0 notice are documented in
 * assets/third-party/MONKEYTYPE-SOUNDS-NOTICE.txt.
 */
public final class SoulKeysSoundManager {
    private static final String[] PACK_IDS = {
            "akko-lavenders",
            "cherrymx-black-abs",
            "cherrymx-black-pbt",
            "cherrymx-blue-abs",
            "cherrymx-blue-pbt",
            "cherrymx-brown-pbt",
            "kailh-box-white",
            "razer-green",
            "tealios-v2",
            "trust-gxt-865"
    };
    private static final String[] UPSTREAM_DIRECTORIES = {
            "click17", "click18", "click19", "click20", "click21",
            "click22", "click23", "click24", "click25", "click26"
    };
    private static final int VARIANTS = 10;
    private static final String ASSET_ROOT = "soulkeys/monkeytype-sounds";
    private static final String CACHE_DIRECTORY = "soulkeys-monkeytype-gpl3-v1";
    private static final int NO_PENDING_PREVIEW = -1;

    private final Context context;
    private final Random random = new Random();
    private final int[][] sampleIds = new int[PACK_IDS.length][VARIANTS];
    private final int[] lastVariant = new int[PACK_IDS.length];
    private final Map<Integer, SampleInfo> sampleInfo = new HashMap<Integer, SampleInfo>();

    private SoundPool soundPool;
    private String selectedPack = PACK_IDS[0];
    private float volume = 0.65f;
    private boolean released;
    private boolean loadingStarted;
    private Thread loaderThread;
    private int pendingPreview = NO_PENDING_PREVIEW;

    public SoulKeysSoundManager(Context sourceContext) {
        context = sourceContext.getApplicationContext();
        for (int pack = 0; pack < PACK_IDS.length; pack++) {
            lastVariant[pack] = -1;
            for (int variant = 0; variant < VARIANTS; variant++) {
                sampleIds[pack][variant] = 0;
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
            // A broken vendor audio stack must not make the keyboard unusable.
            // We stay silent rather than substitute unrelated Android click FX.
            soundPool = null;
        }
    }

    public synchronized void configure(SharedPreferences preferences) {
        if (preferences == null || released) return;
        selectedPack = normalizePack(
                preferences.getString("soulkeys_sound_pack", PACK_IDS[0]));
        int percent = preferences.getInt("soulkeys_sound_volume", 65);
        volume = Math.max(0, Math.min(100, percent)) / 100.0f;
        if (preferences.getBoolean("sound_on", false)) {
            ensureSamplesLoading();
        }
    }

    public synchronized void play(int primaryCode) {
        if (released || volume <= 0.0f || soundPool == null) return;
        int pack = indexOfPack(selectedPack);
        int sampleId = pickReadySample(pack);
        if (sampleId == 0) return;
        soundPool.play(sampleId, volume, volume, 1, 0, 1.0f);
    }

    /** Preview a selected mechanical-switch pack from the settings screen. */
    public synchronized void preview(String pack, int ignoredPrimaryCode) {
        if (released) return;
        pendingPreview = indexOfPack(normalizePack(pack));
        ensureSamplesLoading();
        tryPendingPreview();
    }

    public synchronized void release() {
        if (released) return;
        released = true;
        pendingPreview = NO_PENDING_PREVIEW;
        if (loaderThread != null) {
            loaderThread.interrupt();
            loaderThread = null;
        }
        sampleInfo.clear();
        if (soundPool != null) {
            try {
                soundPool.setOnLoadCompleteListener(null);
                soundPool.release();
            } catch (RuntimeException ignored) {
                // Audio teardown must never interrupt IME teardown.
            }
            soundPool = null;
        }
    }

    private synchronized void ensureSamplesLoading() {
        if (released || soundPool == null || loadingStarted) return;
        loadingStarted = true;
        loaderThread = new Thread(this::loadSamples, "SoulKeys-MonkeytypeLoader");
        loaderThread.setDaemon(true);
        loaderThread.start();
    }

    private void loadSamples() {
        File cache = new File(context.getCacheDir(), CACHE_DIRECTORY);
        if (!cache.isDirectory() && !cache.mkdirs()) return;

        for (int pack = 0; pack < PACK_IDS.length; pack++) {
            for (int variant = 0; variant < VARIANTS; variant++) {
                synchronized (this) {
                    if (released || soundPool == null
                            || Thread.currentThread().isInterrupted()) return;
                }

                File wave;
                try {
                    wave = cachePackAsset(cache, pack, variant);
                } catch (IOException error) {
                    continue;
                }

                synchronized (this) {
                    if (released || soundPool == null
                            || Thread.currentThread().isInterrupted()) return;
                    try {
                        int sampleId = soundPool.load(wave.getAbsolutePath(), 1);
                        if (sampleId > 0) {
                            sampleIds[pack][variant] = sampleId;
                            sampleInfo.put(sampleId, new SampleInfo());
                        }
                    } catch (RuntimeException ignored) {
                        // A failed recording is skipped; other variants remain usable.
                    }
                }
            }
        }
    }

    private File cachePackAsset(File cache, int pack, int variant) throws IOException {
        File destination = new File(cache, PACK_IDS[pack] + "-" + (variant + 1) + ".wav");
        if (isValidWave(destination)) return destination;

        File temporary = File.createTempFile("soulkeys-", ".tmp", cache);
        String assetPath = ASSET_ROOT + "/" + PACK_IDS[pack]
                + "/" + (variant + 1) + ".wav";
        try {
            InputStream input = context.getAssets().open(assetPath, AssetManager.ACCESS_STREAMING);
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
        for (int variant = 0; variant < VARIANTS; variant++) {
            int id = sampleIds[pack][variant];
            SampleInfo info = sampleInfo.get(id);
            if (id > 0 && info != null && info.ready) readyCount++;
        }
        if (readyCount == 0) return 0;

        int previous = lastVariant[pack];
        int candidate = random.nextInt(VARIANTS);
        for (int attempt = 0; attempt < VARIANTS * 2; attempt++) {
            int variant = (candidate + attempt) % VARIANTS;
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
        if (volume > 0.0f) {
            soundPool.play(sampleId, volume, volume, 1, 0, 1.0f);
        }
    }

    private static int indexOfPack(String pack) {
        for (int i = 0; i < PACK_IDS.length; i++) {
            if (PACK_IDS[i].equals(pack)) return i;
        }
        return 0;
    }

    private static String normalizePack(String pack) {
        for (String id : PACK_IDS) {
            if (id.equals(pack)) return id;
        }
        return PACK_IDS[0];
    }

    private static final class SampleInfo {
        boolean ready;
    }
}
