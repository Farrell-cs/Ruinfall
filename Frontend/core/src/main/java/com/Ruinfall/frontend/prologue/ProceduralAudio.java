package com.Ruinfall.frontend.prologue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/**
 * Headless-safe PCM16 mono 44.1 kHz procedural synthesizer with cave echo taps
 * (90 ms @ 0.35, 180 ms @ 0.15 + diffuse tail) for all Cave Prologue SFX
 * and 84 BPM 8-bar D-dorian adaptive music loops.
 */
public final class ProceduralAudio {
    public static final int SAMPLE_RATE = 44100;
    // 84 BPM, 8 bars of 4/4 = 32 beats = 32 * 60 / 84 = 22.8571428... s -> 1,008,000 samples exact
    public static final int MUSIC_SAMPLES = 1_008_000;

    private ProceduralAudio() {}

    public static byte[] encodeWav(float[] samples) {
        int n = samples.length;
        int dataBytes = n * 2;
        ByteBuffer buf = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);

        buf.put((byte) 'R').put((byte) 'I').put((byte) 'F').put((byte) 'F');
        buf.putInt(36 + dataBytes);
        buf.put((byte) 'W').put((byte) 'A').put((byte) 'V').put((byte) 'E');
        buf.put((byte) 'f').put((byte) 'm').put((byte) 't').put((byte) ' ');
        buf.putInt(16); // PCM chunk size
        buf.putShort((short) 1); // PCM format
        buf.putShort((short) 1); // mono
        buf.putInt(SAMPLE_RATE);
        buf.putInt(SAMPLE_RATE * 2); // byte rate
        buf.putShort((short) 2); // block align
        buf.putShort((short) 16); // bits per sample
        buf.put((byte) 'd').put((byte) 'a').put((byte) 't').put((byte) 'a');
        buf.putInt(dataBytes);

        for (int i = 0; i < n; i++) {
            float s = Math.max(-1.0f, Math.min(1.0f, samples[i]));
            short pcm = (short) Math.round(s * 32767.0f);
            buf.putShort(pcm);
        }
        return buf.array();
    }

    private static float[] applyCaveEcho(float[] dry, float wetScale) {
        int tail = (int) (0.28f * SAMPLE_RATE);
        float[] out = new float[dry.length + tail];
        int tap1 = (int) (0.090f * SAMPLE_RATE);
        int tap2 = (int) (0.180f * SAMPLE_RATE);
        int tap3 = (int) (0.055f * SAMPLE_RATE);
        int tap4 = (int) (0.130f * SAMPLE_RATE);

        for (int i = 0; i < out.length; i++) {
            float v = (i < dry.length) ? dry[i] : 0f;
            if (i >= tap1 && i - tap1 < dry.length) v += dry[i - tap1] * 0.35f * wetScale;
            if (i >= tap2 && i - tap2 < dry.length) v += dry[i - tap2] * 0.15f * wetScale;
            if (i >= tap3 && i - tap3 < dry.length) v += dry[i - tap3] * 0.10f * wetScale;
            if (i >= tap4 && i - tap4 < dry.length) v += dry[i - tap4] * 0.08f * wetScale;
            out[i] = softClip(v);
        }
        return out;
    }

    private static float softClip(float x) {
        return (float) Math.tanh(x);
    }

    private static float adsr(float t, float a, float d, float s, float r, float dur) {
        if (t < 0f || t > dur) return 0f;
        if (t < a) return a > 0f ? (t / a) : 1f;
        float relStart = Math.max(a + d, dur - r);
        if (t < a + d) {
            float frac = d > 0f ? (t - a) / d : 1f;
            return 1f - frac * (1f - s);
        }
        if (t < relStart) return s;
        float rFrac = r > 0f ? (t - relStart) / r : 1f;
        return Math.max(0f, s * (1f - rFrac));
    }

    public static byte[] synthStepMoss(int variant) {
        int n = (int) (0.045f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(100L + variant);
        float lp = 0f;
        float cutoff = 0.14f + variant * 0.02f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float noise = rng.nextFloat() * 2f - 1f;
            lp += cutoff * (noise - lp);
            float env = adsr(t, 0.004f, 0.015f, 0.3f, 0.02f, 0.045f);
            dry[i] = lp * env * 0.85f;
        }
        return encodeWav(applyCaveEcho(dry, 0.5f));
    }

    public static byte[] synthJump() {
        int n = (int) (0.16f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(201L);
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float frac = t / 0.16f;
            float freq = 300f + 400f * (float) Math.sqrt(frac);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            float tone = (float) Math.sin(phase) * 0.48f;
            float noise = rng.nextFloat() * 2f - 1f;
            lp += 0.22f * (noise - lp);
            float env = adsr(t, 0.006f, 0.04f, 0.45f, 0.08f, 0.16f);
            dry[i] = (tone + lp * 0.28f) * env;
        }
        return encodeWav(applyCaveEcho(dry, 0.85f));
    }

    public static byte[] synthLand() {
        int n = (int) (0.12f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(301L);
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float freq = 95f - 35f * (t / 0.12f);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            float thud = (float) Math.sin(phase) * 0.65f;
            lp += 0.15f * ((rng.nextFloat() * 2f - 1f) - lp);
            float env = (float) Math.exp(-t * 28.0);
            dry[i] = (thud + lp * 0.35f) * env;
        }
        return encodeWav(applyCaveEcho(dry, 0.7f));
    }

    public static byte[] synthGrab() {
        int n = (int) (0.09f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(401L);
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            phase += (2f * (float) Math.PI * 80f) / SAMPLE_RATE;
            lp += 0.25f * ((rng.nextFloat() * 2f - 1f) - lp);
            float env = (float) Math.exp(-t * 36.0);
            dry[i] = ((float) Math.sin(phase) * 0.55f + lp * 0.45f) * env;
        }
        return encodeWav(applyCaveEcho(dry, 0.65f));
    }

    public static byte[] synthDash() {
        int n = (int) (0.30f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(501L);
        float bassPhase = 0f;
        float chime1 = 0f;
        float chime2 = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float bassFreq = 70f - 30f * Math.min(1f, t / 0.15f);
            bassPhase += (2f * (float) Math.PI * bassFreq) / SAMPLE_RATE;
            chime1 += (2f * (float) Math.PI * 1760f) / SAMPLE_RATE;
            chime2 += (2f * (float) Math.PI * 2637f) / SAMPLE_RATE;

            float bass = (float) Math.sin(bassPhase) * (float) Math.exp(-t * 16.0) * 0.75f;
            float chime = ((float) Math.sin(chime1) * 0.28f + (float) Math.sin(chime2) * 0.22f)
                * (float) Math.exp(-t * 11.0);
            lp += 0.30f * ((rng.nextFloat() * 2f - 1f) - lp);
            float whoosh = lp * (float) Math.exp(-t * 14.0) * 0.35f;
            dry[i] = bass + chime + whoosh;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthRefill() {
        int n = (int) (0.28f * SAMPLE_RATE);
        float[] dry = new float[n];
        float p1 = 0f, p2 = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            p1 += (2f * (float) Math.PI * 1174.66f) / SAMPLE_RATE; // D6
            p2 += (2f * (float) Math.PI * 1760.0f) / SAMPLE_RATE;  // A6
            float n1 = (float) Math.sin(p1) * (float) Math.exp(-t * 12.0) * 0.45f;
            float t2 = Math.max(0f, t - 0.055f);
            float n2 = t >= 0.055f ? (float) Math.sin(p2) * (float) Math.exp(-t2 * 10.0) * 0.45f : 0f;
            dry[i] = n1 + n2;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthDeath() {
        int n = (int) (0.35f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(601L);
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float freq = 420f * (float) Math.exp(-t * 5.2);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            float saw = 2f * ((phase / (2f * (float) Math.PI)) % 1f) - 1f;
            lp += 0.18f * ((rng.nextFloat() * 2f - 1f) - lp);
            float env = adsr(t, 0.005f, 0.10f, 0.4f, 0.15f, 0.35f);
            dry[i] = (saw * 0.35f + lp * 0.45f) * env;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthRespawn() {
        int n = (int) (0.32f * SAMPLE_RATE);
        float[] dry = new float[n];
        float[] notes = { 440f, 587.33f, 783.99f, 1174.66f };
        float[] phases = new float[4];
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float sum = 0f;
            for (int k = 0; k < 4; k++) {
                float start = k * 0.045f;
                if (t >= start) {
                    phases[k] += (2f * (float) Math.PI * notes[k]) / SAMPLE_RATE;
                    sum += (float) Math.sin(phases[k]) * (float) Math.exp(-(t - start) * 12.0) * 0.28f;
                }
            }
            dry[i] = sum;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthCrack() {
        int n = (int) (0.30f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(701L);
        float rumblePhase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            rumblePhase += (2f * (float) Math.PI * 62f) / SAMPLE_RATE;
            float rawNoise = rng.nextFloat() * 2f - 1f;
            lp += 0.35f * (rawNoise - lp);
            float crackle = (Math.abs(rawNoise) > 0.72f ? rawNoise : 0f) * 0.55f;
            float env = adsr(t, 0.005f, 0.08f, 0.45f, 0.14f, 0.30f);
            dry[i] = ((float) Math.sin(rumblePhase) * 0.35f + lp * 0.30f + crackle) * env;
        }
        return encodeWav(applyCaveEcho(dry, 0.9f));
    }

    public static byte[] synthDrip() {
        int n = (int) (0.10f * SAMPLE_RATE);
        float[] dry = new float[n];
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float freq = 1200f - 400f * (t / 0.10f);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            dry[i] = (float) Math.sin(phase) * (float) Math.exp(-t * 34.0) * 0.45f;
        }
        return encodeWav(applyCaveEcho(dry, 1.2f));
    }

    public static byte[] synthBerry() {
        int n = (int) (0.50f * SAMPLE_RATE);
        float[] dry = new float[n];
        float[] notes = { 587.33f, 698.46f, 880.0f, 1174.66f }; // D5 F5 A5 D6
        float[] phases = new float[4];
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float sum = 0f;
            for (int k = 0; k < 4; k++) {
                float start = k * 0.07f;
                if (t >= start) {
                    phases[k] += (2f * (float) Math.PI * notes[k]) / SAMPLE_RATE;
                    sum += (float) Math.sin(phases[k]) * (float) Math.exp(-(t - start) * 7.5) * 0.30f;
                }
            }
            dry[i] = sum;
        }
        return encodeWav(applyCaveEcho(dry, 1.1f));
    }

    public static byte[] synthSlowmo() {
        int n = (int) (0.45f * SAMPLE_RATE);
        float[] dry = new float[n];
        Random rng = new Random(801L);
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float frac = t / 0.45f;
            float freq = 260f - 170f * frac;
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            lp += (0.04f + 0.18f * frac) * ((rng.nextFloat() * 2f - 1f) - lp);
            float env = (float) Math.sin(frac * Math.PI);
            dry[i] = ((float) Math.sin(phase) * 0.35f + lp * 0.50f) * env;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthFrogCroak() {
        int n = (int) (0.20f * SAMPLE_RATE);
        float[] dry = new float[n];
        float phase = 0f;
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float freq = 180f + 25f * (float) Math.sin(t * 55.0);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            float sq = Math.sin(phase) >= 0 ? 0.5f : -0.5f;
            lp += 0.12f * (sq - lp);
            float env = adsr(t, 0.01f, 0.04f, 0.6f, 0.06f, 0.20f);
            dry[i] = lp * env * 0.9f;
        }
        return encodeWav(applyCaveEcho(dry, 0.8f));
    }

    public static byte[] synthGeckoChirp() {
        int n = (int) (0.22f * SAMPLE_RATE);
        float[] dry = new float[n];
        float phase = 0f;
        float[] starts = { 0f, 0.065f, 0.13f };
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float env = 0f;
            for (float s : starts) {
                float lt = t - s;
                if (lt >= 0f && lt < 0.045f) {
                    env += (float) Math.sin((lt / 0.045f) * Math.PI);
                }
            }
            phase += (2f * (float) Math.PI * 1500f) / SAMPLE_RATE;
            dry[i] = (float) Math.sin(phase) * env * 0.42f;
        }
        return encodeWav(applyCaveEcho(dry, 0.9f));
    }

    public static byte[] synthMothTrill() {
        int n = (int) (0.26f * SAMPLE_RATE);
        float[] dry = new float[n];
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            float freq = 2200f + 160f * (float) Math.sin(t * 48.0);
            phase += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
            float env = adsr(t, 0.02f, 0.06f, 0.5f, 0.10f, 0.26f);
            dry[i] = (float) Math.sin(phase) * env * 0.35f;
        }
        return encodeWav(applyCaveEcho(dry, 1.0f));
    }

    public static byte[] synthDialogueBlip() {
        int n = (int) (0.045f * SAMPLE_RATE);
        float[] dry = new float[n];
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t = (float) i / SAMPLE_RATE;
            phase += (2f * (float) Math.PI * 660f) / SAMPLE_RATE;
            float env = (float) Math.sin((t / 0.045f) * Math.PI);
            dry[i] = (float) Math.sin(phase) * env * 0.38f;
        }
        return encodeWav(applyCaveEcho(dry, 0.4f));
    }

    /**
     * 84 BPM 8-bar D-dorian ambient layer: kalimba/marimba melody over a warm low-passed pad.
     */
    public static byte[] synthMusicAmbient() {
        float[] samples = new float[MUSIC_SAMPLES];
        // D dorian scale (Hz): D4, E4, F4, G4, A4, B4, C5, D5
        float[] scale = { 293.66f, 329.63f, 349.23f, 392.00f, 440.00f, 493.88f, 523.25f, 587.33f };
        // 32 beats * 2 = 64 eighth-note steps
        int[] melody = {
            0, -1, 2, 4,  5, -1, 4, 2,   0, -1, 3, -1,  4, 2, 0, -1,
            2, -1, 4, 6,  7, -1, 6, 4,   3, -1, 4, 2,   0, -1, -1, -1,
            0, 2, 4, -1,  6, -1, 5, 4,   3, -1, 2, 1,   0, -1, 2, -1,
            4, -1, 6, 7,  6, 4, 3, 2,    0, -1, -1, -1, -1, -1, -1, -1
        };

        // 4 chords (2 bars each): Dm9, G/D, Fmaj7, Dm
        float[][] chords = {
            { 146.83f, 220.00f, 261.63f },
            { 146.83f, 196.00f, 246.94f },
            { 174.61f, 220.00f, 261.63f },
            { 146.83f, 220.00f, 293.66f }
        };

        int stepSamples = MUSIC_SAMPLES / melody.length;
        int chordSamples = MUSIC_SAMPLES / chords.length;

        // Warm low-pass detuned saw pad
        float[] padPhaseA = new float[3];
        float[] padPhaseB = new float[3];
        float lp = 0f;
        for (int i = 0; i < MUSIC_SAMPLES; i++) {
            int cIdx = Math.min(chords.length - 1, i / chordSamples);
            float chordLocal = (float) (i % chordSamples) / chordSamples;
            float chordEnv = (float) Math.sin(chordLocal * Math.PI);
            float pad = 0f;
            for (int v = 0; v < 3; v++) {
                float f = chords[cIdx][v];
                padPhaseA[v] += f / SAMPLE_RATE;
                padPhaseB[v] += (f * 1.004f) / SAMPLE_RATE;
                if (padPhaseA[v] >= 1f) padPhaseA[v] -= 1f;
                if (padPhaseB[v] >= 1f) padPhaseB[v] -= 1f;
                pad += (padPhaseA[v] * 2f - 1f) + (padPhaseB[v] * 2f - 1f);
            }
            lp += 0.025f * (pad * 0.08f - lp);
            samples[i] = lp * (0.45f + 0.55f * chordEnv);
        }

        // Kalimba/marimba plucks (sine + 3rd harmonic)
        for (int s = 0; s < melody.length; s++) {
            int note = melody[s];
            if (note < 0) continue;
            float freq = scale[note];
            int start = s * stepSamples;
            int len = Math.min(MUSIC_SAMPLES - start, (int) (0.75f * SAMPLE_RATE));
            float p1 = 0f;
            float p3 = 0f;
            for (int k = 0; k < len; k++) {
                float t = (float) k / SAMPLE_RATE;
                p1 += (2f * (float) Math.PI * freq) / SAMPLE_RATE;
                p3 += (2f * (float) Math.PI * freq * 3f) / SAMPLE_RATE;
                float env = (float) Math.exp(-t * 5.8) * Math.min(1f, t / 0.005f);
                samples[start + k] += ((float) Math.sin(p1) * 0.24f + (float) Math.sin(p3) * 0.045f) * env;
            }
        }

        // Gentle echo & soft clip keeping exact MUSIC_SAMPLES length
        int tap = (int) (0.18f * SAMPLE_RATE);
        for (int i = tap; i < MUSIC_SAMPLES; i++) {
            samples[i] = softClip(samples[i] + samples[i - tap] * 0.22f);
        }
        return encodeWav(samples);
    }

    /**
     * 84 BPM 8-bar percussive pulse layer (soft 16th shaker + low tom on beats). Identical sample count!
     */
    public static byte[] synthMusicPulse() {
        float[] samples = new float[MUSIC_SAMPLES];
        Random rng = new Random(909L);
        int sixteenthSamples = MUSIC_SAMPLES / 128; // 8 bars * 16 sixteenths = 128
        float lp = 0f;

        for (int s = 0; s < 128; s++) {
            int start = s * sixteenthSamples;
            boolean isBeat = (s % 4 == 0);
            boolean isAccent = (s % 8 == 0);

            // Soft shaker on every 16th
            int shakeLen = Math.min(MUSIC_SAMPLES - start, (int) (0.04f * SAMPLE_RATE));
            float shakeGain = isAccent ? 0.14f : (isBeat ? 0.10f : 0.06f);
            for (int k = 0; k < shakeLen; k++) {
                float t = (float) k / SAMPLE_RATE;
                float n = rng.nextFloat() * 2f - 1f;
                lp += 0.35f * (n - lp);
                float hi = n - lp;
                samples[start + k] += hi * (float) Math.exp(-t * 65.0) * shakeGain;
            }

            // Low tom on beats (stronger on 1 and 3)
            if (isBeat) {
                int tomLen = Math.min(MUSIC_SAMPLES - start, (int) (0.16f * SAMPLE_RATE));
                float tomPhase = 0f;
                float gain = isAccent ? 0.36f : 0.22f;
                for (int k = 0; k < tomLen; k++) {
                    float t = (float) k / SAMPLE_RATE;
                    float f = (isAccent ? 95f : 115f) - 30f * Math.min(1f, t / 0.12f);
                    tomPhase += (2f * (float) Math.PI * f) / SAMPLE_RATE;
                    samples[start + k] += (float) Math.sin(tomPhase) * (float) Math.exp(-t * 22.0) * gain;
                }
            }
        }

        for (int i = 0; i < MUSIC_SAMPLES; i++) {
            samples[i] = softClip(samples[i]);
        }
        return encodeWav(samples);
    }
}
