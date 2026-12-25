package org.pocketworkstation.pckeyboard;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Low-latency synthesized key sounds, rendered off the IME input thread. */
final class SoulKeysTonePlayer {
    private static final int SAMPLE_RATE = 22050;
    private static final int DURATION_MS = 54;
    private static final int SAMPLE_COUNT = SAMPLE_RATE * DURATION_MS / 1000;
    private static final int QUEUE_CAPACITY = 4;

    private final ArrayBlockingQueue<short[]> queue =
            new ArrayBlockingQueue<short[]>(QUEUE_CAPACITY);
    private final Thread worker;
    private volatile boolean released;

    SoulKeysTonePlayer() {
        worker = new Thread(this::runAudioLoop, "SoulKeys-Tone-Output");
        worker.setDaemon(true);
        worker.start();
    }

    void play(String mode, int primaryCode, float volume) {
        if (released || volume <= 0.0f) return;
        short[] pcm = synthesize(mode, primaryCode, volume);
        if (!queue.offer(pcm)) {
            queue.poll();
            queue.offer(pcm);
        }
    }

    private static short[] synthesize(String mode, int primaryCode, float volume) {
        short[] pcm = new short[SAMPLE_COUNT];
        double frequency = frequency(mode, primaryCode);
        double phaseStep = 2.0 * Math.PI * frequency / SAMPLE_RATE;
        double phase = 0.0;
        double gain = Math.max(0.0, Math.min(1.0, volume));
        for (int i = 0; i < pcm.length; i++) {
            double cycle = phase / (2.0 * Math.PI);
            cycle -= Math.floor(cycle);
            double wave;
            if ("sawtooth".equals(mode)) {
                wave = 2.0 * cycle - 1.0;
            } else if ("square".equals(mode)) {
                wave = cycle < 0.5 ? 1.0 : -1.0;
            } else if ("triangle".equals(mode)) {
                wave = 1.0 - 4.0 * Math.abs(cycle - 0.5);
            } else {
                wave = Math.sin(phase);
            }

            double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.0035));
            double release = Math.max(0.0, 1.0 - (double) i / pcm.length);
            double envelope = attack * release * release;
            double amplitude = wave * envelope * gain * 0.18;
            pcm[i] = (short) Math.round(amplitude * Short.MAX_VALUE);
            phase += phaseStep;
            if (phase >= Math.PI * 2.0) phase -= Math.PI * 2.0;
        }
        return pcm;
    }

    private void runAudioLoop() {
        AudioTrack track = null;
        try {
            int minimum = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            int bufferBytes = Math.max(SAMPLE_COUNT * 4,
                    minimum > 0 ? minimum : SAMPLE_COUNT * 2);
            track = new AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes, AudioTrack.MODE_STREAM);
            if (track.getState() != AudioTrack.STATE_INITIALIZED) return;
            track.play();

            while (!released && !Thread.currentThread().isInterrupted()) {
                short[] pcm;
                try {
                    pcm = queue.poll(200, TimeUnit.MILLISECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (pcm == null) continue;

                int offset = 0;
                while (offset < pcm.length && !released) {
                    int written = track.write(pcm, offset, pcm.length - offset);
                    if (written <= 0) break;
                    offset += written;
                }
            }
        } catch (RuntimeException ignored) {
            // Audio output must never interrupt a keypress or settings preview.
        } finally {
            if (track != null) {
                try {
                    if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop();
                    }
                } catch (RuntimeException ignored) {
                    // Track may already have been stopped by the audio service.
                }
                try {
                    track.release();
                } catch (RuntimeException ignored) {
                    // Teardown is best-effort.
                }
            }
        }
    }

    private static double frequency(String mode, int primaryCode) {
        final int[] pentatonic = {0, 2, 4, 7, 9};
        final int[] wholeTone = {0, 2, 4, 6, 8, 10};
        int offset;
        if ("pentatonic".equals(mode)) {
            offset = pentatonic[positiveMod(primaryCode, pentatonic.length)];
        } else if ("wholetone".equals(mode)) {
            offset = wholeTone[positiveMod(primaryCode, wholeTone.length)];
        } else {
            offset = positiveMod(primaryCode, 24);
        }
        return 261.63 * Math.pow(2.0, offset / 12.0);
    }

    private static int positiveMod(int value, int divisor) {
        int result = value % divisor;
        return result < 0 ? result + divisor : result;
    }

    void release() {
        if (released) return;
        released = true;
        queue.clear();
        worker.interrupt();
    }
}
