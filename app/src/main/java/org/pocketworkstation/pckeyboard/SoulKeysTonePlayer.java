package org.pocketworkstation.pckeyboard;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Process;
import android.util.Log;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Low-latency synthesized key sounds, rendered off the IME input thread. */
final class SoulKeysTonePlayer {
    private static final int SAMPLE_RATE = 22050;
    private static final int DURATION_MS = 48;
    private static final int SAMPLE_COUNT = SAMPLE_RATE * DURATION_MS / 1000;
    private static final int QUEUE_CAPACITY = 4;
    private static final String TAG = "SoulKeysTone";

    private final ArrayBlockingQueue<ToneRequest> queue =
            new ArrayBlockingQueue<ToneRequest>(QUEUE_CAPACITY);
    private Thread worker;
    private volatile boolean released;

    SoulKeysTonePlayer() {
    }

    synchronized void play(String mode, int primaryCode, float volume) {
        if (released || volume <= 0.0f) return;
        ToneRequest request = new ToneRequest(mode, primaryCode, volume);
        if (!queue.offer(request)) {
            queue.poll();
            queue.offer(request);
        }
        if (worker == null) {
            worker = new Thread(this::runAudioLoop, "SoulKeys-Tone-Output");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private void runAudioLoop() {
        AudioTrack track = null;
        try {
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            } catch (RuntimeException ignored) {
                // Audio thread priority is an optimization, not a playback requirement.
            }
            int minimum = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            if (minimum <= 0) {
                throw new IllegalStateException("AudioTrack returned an invalid buffer size");
            }
            int bufferBytes = Math.max(SAMPLE_COUNT * 4, minimum);
            track = new AudioTrack(AudioManager.STREAM_SYSTEM, SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes, AudioTrack.MODE_STREAM);
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                throw new IllegalStateException("AudioTrack initialization failed");
            }
            track.play();

            while (!released && !Thread.currentThread().isInterrupted()) {
                ToneRequest request;
                try {
                    request = queue.poll(200, TimeUnit.MILLISECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (request == null) continue;

                short[] pcm = SoulKeysToneGenerator.synthesize(
                        request.mode, request.primaryCode, request.volume,
                        SAMPLE_RATE, SAMPLE_COUNT);
                int offset = 0;
                while (offset < pcm.length && !released) {
                    int written = track.write(pcm, offset, pcm.length - offset);
                    if (written < 0) {
                        throw new IllegalStateException("AudioTrack write failed: " + written);
                    }
                    if (written == 0) {
                        try {
                            Thread.sleep(1L);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        continue;
                    }
                    offset += written;
                }
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "Synthesized key audio could not be played", error);
        } finally {
            if (track != null) {
                try {
                    if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop();
                    }
                } catch (RuntimeException ignored) {
                    // The audio service may already have stopped this track.
                }
                try {
                    track.release();
                } catch (RuntimeException ignored) {
                    // Teardown is best-effort.
                }
            }
            synchronized (this) {
                if (worker == Thread.currentThread()) {
                    worker = null;
                    if (!released) queue.clear();
                }
            }
        }
    }

    synchronized void release() {
        if (released) return;
        released = true;
        queue.clear();
        if (worker != null) worker.interrupt();
    }

    private static final class ToneRequest {
        final String mode;
        final int primaryCode;
        final float volume;

        ToneRequest(String mode, int primaryCode, float volume) {
            this.mode = mode;
            this.primaryCode = primaryCode;
            this.volume = Math.max(0.0f, Math.min(1.0f, volume));
        }
    }
}
