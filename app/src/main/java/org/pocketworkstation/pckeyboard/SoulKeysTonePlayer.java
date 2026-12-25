package org.pocketworkstation.pckeyboard;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;

final class SoulKeysTonePlayer {
    private static final int SAMPLE_RATE = 22050;
    private static final int DURATION_MS = 58;
    private final short[] samples = new short[SAMPLE_RATE * DURATION_MS / 1000];
    private AudioTrack track;

    SoulKeysTonePlayer() {
        try {
            int minimum = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            int bytes = Math.max(minimum, samples.length * 4);
            track = new AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    bytes, AudioTrack.MODE_STREAM);
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                track.release();
                track = null;
            } else {
                track.play();
            }
        } catch (RuntimeException error) {
            track = null;
        }
    }

    synchronized void play(String mode, int primaryCode, float volume) {
        if (track == null || volume <= 0.0f) return;
        double frequency = frequency(mode, primaryCode);
        double phaseStep = 2.0 * Math.PI * frequency / SAMPLE_RATE;
        for (int index = 0; index < samples.length; index++) {
            double phase = phaseStep * index;
            double cycle = phase / (2.0 * Math.PI);
            cycle -= Math.floor(cycle);
            double value;
            if ("sawtooth".equals(mode)) {
                value = cycle * 2.0 - 1.0;
            } else if ("square".equals(mode)) {
                value = cycle < 0.5 ? 1.0 : -1.0;
            } else if ("triangle".equals(mode)) {
                value = 1.0 - 4.0 * Math.abs(cycle - 0.5);
            } else {
                value = Math.sin(phase);
            }
            double attack = Math.min(1.0, index / (SAMPLE_RATE * 0.004));
            double release = Math.max(0.0, 1.0 - (double) index / samples.length);
            double envelope = attack * release * release;
            samples[index] = (short) Math.round(
                    value * envelope * volume * 0.20 * Short.MAX_VALUE);
        }
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                track.write(samples, 0, samples.length, AudioTrack.WRITE_NON_BLOCKING);
            } else {
                track.write(samples, 0, samples.length);
            }
        } catch (RuntimeException ignored) {
            // Audio output must never interrupt a keypress.
        }
    }

    private static double frequency(String mode, int primaryCode) {
        int offset;
        if ("pentatonic".equals(mode)) {
            int[] scale = {0, 2, 4, 7, 9};
            offset = scale[positiveMod(primaryCode, scale.length)];
        } else if ("wholetone".equals(mode)) {
            int[] scale = {0, 2, 4, 6, 8, 10};
            offset = scale[positiveMod(primaryCode, scale.length)];
        } else {
            offset = positiveMod(primaryCode, 24);
        }
        return 261.63 * Math.pow(2.0, offset / 12.0);
    }

    private static int positiveMod(int value, int divisor) {
        int result = value % divisor;
        return result < 0 ? result + divisor : result;
    }

    synchronized void release() {
        if (track == null) return;
        try {
            track.pause();
            track.flush();
            track.release();
        } catch (RuntimeException ignored) {
            // Audio teardown must not interrupt IME teardown.
        }
        track = null;
    }
}
