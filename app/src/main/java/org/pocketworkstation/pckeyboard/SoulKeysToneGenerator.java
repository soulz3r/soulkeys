package org.pocketworkstation.pckeyboard;

/** Pure PCM synthesis for the six built-in tone sound modes. */
final class SoulKeysToneGenerator {
    private SoulKeysToneGenerator() {}

    static short[] synthesize(String mode, int primaryCode, float volume,
            int sampleRate, int sampleCount) {
        short[] pcm = new short[Math.max(0, sampleCount)];
        if (sampleRate <= 0 || pcm.length == 0) return pcm;
        double frequency = frequency(mode, primaryCode);
        double phaseStep = 2.0 * Math.PI * frequency / sampleRate;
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
            double attack = Math.min(1.0, i / (sampleRate * 0.0035));
            double release = Math.max(0.0, 1.0 - (double) i / pcm.length);
            double envelope = attack * release * release;
            pcm[i] = (short) Math.round(
                    wave * envelope * gain * 0.18 * Short.MAX_VALUE);
            phase += phaseStep;
            if (phase >= Math.PI * 2.0) phase -= Math.PI * 2.0;
        }
        return pcm;
    }

    private static double frequency(String mode, int primaryCode) {
        final int[] pentatonic = {0, 2, 4, 7, 9};
        final int[] wholeTone = {0, 2, 4, 6, 8, 10};
        int keyIndex = keyIndex(primaryCode);
        int offset;
        if ("pentatonic".equals(mode)) {
            offset = pentatonic[keyIndex % pentatonic.length];
        } else if ("wholetone".equals(mode)) {
            offset = wholeTone[keyIndex % wholeTone.length];
        } else {
            offset = keyIndex % 12;
        }
        return 261.63 * Math.pow(2.0, offset / 12.0);
    }

    private static int keyIndex(int primaryCode) {
        int value = Character.toLowerCase((char) primaryCode);
        if (value >= 'a' && value <= 'z') return value - 'a';
        if (value >= '0' && value <= '9') return 26 + value - '0';
        return primaryCode < 0 ? 0 : primaryCode % 12;
    }
}
