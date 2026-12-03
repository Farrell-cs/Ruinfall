package com.Ruinfall.frontend.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;

import java.util.EnumMap;

/**
 * Centralized settings singleton shared across Title Screen, Main Menu, Options,
 * Pause Menu, and gameplay subsystems. Headless-safe (persists via LibGDX Preferences
 * only when Gdx.app is available).
 */
public class GameSettings {
    public enum VfxIntensity {
        FULL("Full", 1.0f, true, 1.0f, 1.0f),
        REDUCED("Reduced", 0.45f, true, 0.5f, 0.40f),
        OFF("Off", 0.0f, false, 0.0f, 0.0f);

        private final String label;
        private final float screenShakeScale;
        private final boolean hitstopEnabled;
        private final float hitstopScale;
        private final float ambientParticleScale;

        VfxIntensity(
            String label,
            float screenShakeScale,
            boolean hitstopEnabled,
            float hitstopScale,
            float ambientParticleScale
        ) {
            this.label = label;
            this.screenShakeScale = screenShakeScale;
            this.hitstopEnabled = hitstopEnabled;
            this.hitstopScale = hitstopScale;
            this.ambientParticleScale = ambientParticleScale;
        }

        public String getLabel() {
            return label;
        }

        public float getScreenShakeScale() {
            return screenShakeScale;
        }

        public boolean isHitstopEnabled() {
            return hitstopEnabled;
        }

        public float getHitstopScale() {
            return hitstopScale;
        }

        public float getAmbientParticleScale() {
            return ambientParticleScale;
        }

        public VfxIntensity next() {
            VfxIntensity[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    public enum Action {
        MOVE_LEFT("Move Left", Input.Keys.A),
        MOVE_RIGHT("Move Right", Input.Keys.D),
        JUMP("Jump", Input.Keys.SPACE),
        DASH("Dash", Input.Keys.SHIFT_LEFT),
        SWING("Swing", Input.Keys.F),
        GRAPPLE("Grapple", Input.Keys.E),
        DROP_BOMB("Drop Bomb", Input.Keys.Q),
        PAUSE("Pause", Input.Keys.ESCAPE);

        private final String displayLabel;
        private final int defaultKey;

        Action(String displayLabel, int defaultKey) {
            this.displayLabel = displayLabel;
            this.defaultKey = defaultKey;
        }

        public String getDisplayLabel() {
            return displayLabel;
        }

        public int getDefaultKey() {
            return defaultKey;
        }
    }

    private static final String PREFS_NAME = "ruinfall_settings";
    private static GameSettings instance;

    private float masterVolume = 1.0f;
    private float musicVolume = 0.8f;
    private float sfxVolume = 1.0f;
    private VfxIntensity vfxIntensity = VfxIntensity.FULL;
    private final EnumMap<Action, Integer> keybinds = new EnumMap<>(Action.class);

    private GameSettings() {
        for (Action a : Action.values()) {
            keybinds.put(a, a.getDefaultKey());
        }
        load();
    }

    public static GameSettings getInstance() {
        if (instance == null) {
            instance = new GameSettings();
        }
        return instance;
    }

    public float getMasterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(float volume) {
        this.masterVolume = clamp01(volume);
        syncAndSave();
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float volume) {
        this.musicVolume = clamp01(volume);
        syncAndSave();
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float volume) {
        this.sfxVolume = clamp01(volume);
        syncAndSave();
    }

    public float getEffectiveMusicVolume() {
        return masterVolume * musicVolume;
    }

    public float getEffectiveSfxVolume() {
        return masterVolume * sfxVolume;
    }

    public VfxIntensity getVfxIntensity() {
        return vfxIntensity;
    }

    public void setVfxIntensity(VfxIntensity intensity) {
        this.vfxIntensity = intensity != null ? intensity : VfxIntensity.FULL;
        save();
    }

    public VfxIntensity cycleVfxIntensity() {
        this.vfxIntensity = this.vfxIntensity.next();
        save();
        return this.vfxIntensity;
    }

    public int getKeybind(Action action) {
        if (action == null) return Input.Keys.UNKNOWN;
        return keybinds.getOrDefault(action, action.getDefaultKey());
    }

    /**
     * Rebinds an action to {@code keycode}. If another action already uses {@code keycode},
     * the two bindings are swapped cleanly so keys never silently collide.
     */
    public void setKeybind(Action action, int keycode) {
        if (action == null || keycode <= 0) {
            return;
        }
        int previous = getKeybind(action);
        for (Action other : Action.values()) {
            if (other != action && getKeybind(other) == keycode) {
                keybinds.put(other, previous);
                break;
            }
        }
        keybinds.put(action, keycode);
        save();
    }

    public String getKeybindName(Action action) {
        int code = getKeybind(action);
        String name = Input.Keys.toString(code);
        return (name != null && !name.isEmpty()) ? name.toUpperCase() : ("KEY " + code);
    }

    public void resetKeybindsToDefaults() {
        for (Action a : Action.values()) {
            keybinds.put(a, a.getDefaultKey());
        }
        save();
    }

    public void resetToDefaults() {
        this.masterVolume = 1.0f;
        this.musicVolume = 0.8f;
        this.sfxVolume = 1.0f;
        this.vfxIntensity = VfxIntensity.FULL;
        for (Action a : Action.values()) {
            keybinds.put(a, a.getDefaultKey());
        }
        syncAndSave();
    }

    private void syncAndSave() {
        AssetManager.getInstance().syncAudioVolumes();
        save();
    }

    private void load() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
        masterVolume = clamp01(prefs.getFloat("masterVolume", 1.0f));
        musicVolume = clamp01(prefs.getFloat("musicVolume", 0.8f));
        sfxVolume = clamp01(prefs.getFloat("sfxVolume", 1.0f));
        String vfxName = prefs.getString("vfxIntensity", VfxIntensity.FULL.name());
        try {
            vfxIntensity = VfxIntensity.valueOf(vfxName);
        } catch (IllegalArgumentException ignored) {
            vfxIntensity = VfxIntensity.FULL;
        }
        for (Action a : Action.values()) {
            int code = prefs.getInteger("key_" + a.name(), a.getDefaultKey());
            if (code > 0) {
                keybinds.put(a, code);
            }
        }
    }

    public void save() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
        prefs.putFloat("masterVolume", masterVolume);
        prefs.putFloat("musicVolume", musicVolume);
        prefs.putFloat("sfxVolume", sfxVolume);
        prefs.putString("vfxIntensity", vfxIntensity.name());
        for (Action a : Action.values()) {
            prefs.putInteger("key_" + a.name(), getKeybind(a));
        }
        prefs.flush();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
