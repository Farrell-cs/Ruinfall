package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates (and caches to local storage) procedural cave WAVs on first use,
 * plays SFX with pitch variance & GameSettings volume, handles animal dialogue
 * blips, and crossfades the adaptive D-dorian music pulse layer.
 */
public class PrologueAudio {
    private static final String CACHE_DIR = "generated_audio/v1/";
    private static boolean loggedTiming = false;

    private final Map<String, Sound> sounds = new HashMap<>();
    private Music ambientMusic;
    private Music pulseMusic;

    private float pulseMix = 0f;
    private float footstepTimer = 0f;
    private float crackThrottle = 0f;

    // Staggered animal dialogue blip queue
    private int blipsRemaining = 0;
    private float blipTimer = 0f;
    private float blipBasePitch = 1.0f;

    public PrologueAudio() {
        if (Gdx.audio == null || Gdx.files == null) return;
        long t0 = System.nanoTime();
        ensureAndLoad();
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
        if (!loggedTiming) {
            loggedTiming = true;
            System.out.println("[PrologueAudio] Procedural audio ready in " + elapsedMs + " ms");
        }
    }

    private void ensureAndLoad() {
        loadSound("step_0", "step_moss_0.wav", () -> ProceduralAudio.synthStepMoss(0));
        loadSound("step_1", "step_moss_1.wav", () -> ProceduralAudio.synthStepMoss(1));
        loadSound("step_2", "step_moss_2.wav", () -> ProceduralAudio.synthStepMoss(2));
        loadSound("jump", "jump.wav", ProceduralAudio::synthJump);
        loadSound("land", "land.wav", ProceduralAudio::synthLand);
        loadSound("grab", "grab.wav", ProceduralAudio::synthGrab);
        loadSound("dash", "dash.wav", ProceduralAudio::synthDash);
        loadSound("refill", "refill.wav", ProceduralAudio::synthRefill);
        loadSound("death", "death.wav", ProceduralAudio::synthDeath);
        loadSound("respawn", "respawn.wav", ProceduralAudio::synthRespawn);
        loadSound("crack", "crack.wav", ProceduralAudio::synthCrack);
        loadSound("drip", "drip.wav", ProceduralAudio::synthDrip);
        loadSound("berry", "berry.wav", ProceduralAudio::synthBerry);
        loadSound("slowmo", "slowmo.wav", ProceduralAudio::synthSlowmo);
        loadSound("frog_croak", "frog_croak.wav", ProceduralAudio::synthFrogCroak);
        loadSound("gecko_chirp", "gecko_chirp.wav", ProceduralAudio::synthGeckoChirp);
        loadSound("moth_trill", "moth_trill.wav", ProceduralAudio::synthMothTrill);
        loadSound("blip", "blip.wav", ProceduralAudio::synthDialogueBlip);

        FileHandle ambFile = ensureWav("music_ambient.wav", ProceduralAudio::synthMusicAmbient);
        FileHandle pulseFile = ensureWav("music_pulse.wav", ProceduralAudio::synthMusicPulse);
        try {
            ambientMusic = Gdx.audio.newMusic(ambFile);
            ambientMusic.setLooping(true);
            pulseMusic = Gdx.audio.newMusic(pulseFile);
            pulseMusic.setLooping(true);

            float musVol = AssetManager.getInstance().getEffectiveMusicVolume();
            ambientMusic.setVolume(musVol);
            pulseMusic.setVolume(0f);
            ambientMusic.play();
            pulseMusic.play();
        } catch (Throwable t) {
            System.out.println("[PrologueAudio] Warning starting music: " + t.getMessage());
        }
    }

    private interface WavSupplier {
        byte[] get();
    }

    private FileHandle ensureWav(String filename, WavSupplier supplier) {
        FileHandle fh = Gdx.files.local(CACHE_DIR + filename);
        if (!fh.exists() || fh.length() < 44) {
            fh.parent().mkdirs();
            fh.writeBytes(supplier.get(), false);
        }
        return fh;
    }

    private void loadSound(String key, String filename, WavSupplier supplier) {
        try {
            FileHandle fh = ensureWav(filename, supplier);
            sounds.put(key, Gdx.audio.newSound(fh));
        } catch (Throwable t) {
            System.out.println("[PrologueAudio] Warning loading sound " + key + ": " + t.getMessage());
        }
    }

    public void update(float dt, boolean pulseDesired, boolean runningGrounded) {
        if (Gdx.audio == null) return;

        if (crackThrottle > 0f) {
            crackThrottle = Math.max(0f, crackThrottle - dt);
        }

        // Footsteps every 0.22s while running on ground
        if (runningGrounded) {
            footstepTimer -= dt;
            if (footstepTimer <= 0f) {
                footstepTimer = 0.22f;
                playSfx("step_" + MathUtils.random(0, 2), 0.55f);
            }
        } else {
            footstepTimer = 0.04f;
        }

        // Staggered animal dialogue blips
        if (blipsRemaining > 0) {
            blipTimer -= dt;
            if (blipTimer <= 0f) {
                blipsRemaining--;
                blipTimer = 0.055f;
                float pitch = blipBasePitch * MathUtils.random(0.90f, 1.15f);
                playRaw("blip", 0.45f, pitch);
            }
        }

        // Adaptive music crossfade at 1.5/s
        float target = pulseDesired ? 1.0f : 0.0f;
        if (pulseMix < target) {
            pulseMix = Math.min(target, pulseMix + 1.5f * dt);
        } else if (pulseMix > target) {
            pulseMix = Math.max(target, pulseMix - 1.5f * dt);
        }

        float musVol = AssetManager.getInstance().getEffectiveMusicVolume();
        if (ambientMusic != null) ambientMusic.setVolume(musVol);
        if (pulseMusic != null) pulseMusic.setVolume(musVol * pulseMix);
    }

    public void playSfx(String key, float gain) {
        playRaw(key, gain, MathUtils.random(0.94f, 1.06f));
    }

    public void playCrack() {
        if (crackThrottle > 0f) return;
        crackThrottle = 0.12f;
        playSfx("crack", 0.72f);
    }

    public void playAnimalPrompt(AnimalGuide guide) {
        if (guide instanceof GlowFrog) {
            playSfx("frog_croak", 0.75f);
            triggerBlips(4, 0.85f);
        } else if (guide instanceof CaveGecko) {
            playSfx("gecko_chirp", 0.75f);
            triggerBlips(4, 1.25f);
        } else if (guide instanceof CrystalMoth) {
            playSfx("moth_trill", 0.75f);
            triggerBlips(5, 1.45f);
        }
    }

    private void triggerBlips(int count, float basePitch) {
        blipsRemaining = count;
        blipTimer = 0.05f;
        blipBasePitch = basePitch;
    }

    private void playRaw(String key, float gain, float pitch) {
        if (Gdx.audio == null) return;
        Sound s = sounds.get(key);
        if (s == null) return;
        float vol = AssetManager.getInstance().getEffectiveSfxVolume() * gain;
        if (vol > 0.001f) {
            s.play(Math.min(1f, vol), pitch, 0f);
        }
    }

    public void dispose() {
        for (Sound s : sounds.values()) {
            if (s != null) {
                try {
                    s.dispose();
                } catch (Throwable ignored) {}
            }
        }
        sounds.clear();
        if (ambientMusic != null) {
            try {
                ambientMusic.stop();
                ambientMusic.dispose();
            } catch (Throwable ignored) {}
            ambientMusic = null;
        }
        if (pulseMusic != null) {
            try {
                pulseMusic.stop();
                pulseMusic.dispose();
            } catch (Throwable ignored) {}
            pulseMusic = null;
        }
    }
}
