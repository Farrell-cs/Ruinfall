package com.Ruinfall.frontend.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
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

    public enum Resolution {
        RES_1280_720(1280, 720, "1280x720"),
        RES_1600_900(1600, 900, "1600x900"),
        RES_1920_1080(1920, 1080, "1920x1080"),
        RES_2560_1440(2560, 1440, "2560x1440");

        private final int width;
        private final int height;
        private final String label;

        Resolution(int width, int height, String label) {
            this.width = width;
            this.height = height;
            this.label = label;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        public String getLabel() {
            return label;
        }

        public Resolution next() {
            Resolution[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Resolution prev() {
            Resolution[] all = values();
            return all[(ordinal() - 1 + all.length) % all.length];
        }
    }

    public enum Action {
        MOVE_LEFT("Move Left", Input.Keys.A),
        MOVE_RIGHT("Move Right", Input.Keys.D),
        JUMP("Jump", Input.Keys.SPACE),
        DASH("Dash", Input.Keys.X),
        CLIMB("Climb", Input.Keys.SHIFT_LEFT),
        SWING("Swing", Input.Keys.F),
        GRAPPLE("Grapple", Input.Keys.E),
        DROP_BOMB("Drop Bomb", Input.Keys.Q),
        ULTIMATE("Shockwave Ult", Input.Keys.R),
        PAUSE("Pause", Input.Keys.P);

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

    public static final String DEFAULT_BACKEND_BASE_URL = "https://ruinfall-production.up.railway.app";
    private static final String PREFS_NAME = "ruinfall_settings";
    private static final String PREF_HAS_SHOCKWAVE_ULTIMATE = "hasShockwaveUltimate";
    private static final String PREF_BACKEND_BASE_URL = "backendBaseUrl";
    private static final String PREF_KEYBIND_SCHEMA_VERSION = "keybindSchemaVersion";
    private static final int CURRENT_KEYBIND_SCHEMA_VERSION = 3;
    private static volatile GameSettings instance;

    private float masterVolume = 1.0f;
    private float musicVolume = 0.8f;
    private float sfxVolume = 1.0f;
    private VfxIntensity vfxIntensity = VfxIntensity.FULL;
    private Resolution resolution = Resolution.RES_1280_720;
    private boolean fullscreen = false;
    private boolean hasShockwaveUltimate = false;
    private String backendBaseUrl = DEFAULT_BACKEND_BASE_URL;
    private final EnumMap<Action, Integer> keybinds = new EnumMap<>(Action.class);

    private GameSettings() {
        for (Action a : Action.values()) {
            keybinds.put(a, a.getDefaultKey());
        }
        load();
    }

    public static GameSettings getInstance() {
        GameSettings current = instance;
        if (current == null) {
            synchronized (GameSettings.class) {
                current = instance;
                if (current == null) {
                    current = new GameSettings();
                    instance = current;
                }
            }
        }
        return current;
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

    public Resolution getResolution() {
        return resolution;
    }

    public void setResolution(Resolution resolution) {
        this.resolution = resolution != null ? resolution : Resolution.RES_1280_720;
        save();
    }

    public Resolution cycleResolution(int dir) {
        this.resolution = (dir < 0) ? this.resolution.prev() : this.resolution.next();
        save();
        return this.resolution;
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public void setFullscreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        save();
    }

    public boolean toggleFullscreen() {
        this.fullscreen = !this.fullscreen;
        save();
        return this.fullscreen;
    }

    /**
     * Applies the active Resolution / Fullscreen setting cleanly on a live LWJGL3 window
     * while remaining completely no-op safe in headless test runs.
     */
    public void applyDisplayMode() {
        if (Gdx.graphics == null) {
            return;
        }
        if (fullscreen) {
            Graphics.DisplayMode chosen = null;
            for (Graphics.DisplayMode mode : Gdx.graphics.getDisplayModes()) {
                if (mode.width == resolution.getWidth() && mode.height == resolution.getHeight()) {
                    if (chosen == null || mode.refreshRate > chosen.refreshRate) {
                        chosen = mode;
                    }
                }
            }
            if (chosen == null) {
                chosen = Gdx.graphics.getDisplayMode();
            }
            if (chosen != null) {
                Gdx.graphics.setFullscreenMode(chosen);
            }
        } else {
            Gdx.graphics.setWindowedMode(resolution.getWidth(), resolution.getHeight());
        }
    }

    public boolean hasShockwaveUltimate() {
        return hasShockwaveUltimate;
    }

    public void setHasShockwaveUltimate(boolean unlocked) {
        if (this.hasShockwaveUltimate != unlocked) {
            this.hasShockwaveUltimate = unlocked;
            save();
        }
    }

    public String getBackendBaseUrl() {
        return sanitizeBackendBaseUrl(backendBaseUrl);
    }

    public void setBackendBaseUrl(String url) {
        this.backendBaseUrl = sanitizeBackendBaseUrl(url);
        save();
    }

    private static String sanitizeBackendBaseUrl(String url) {
        if (url == null) {
            return DEFAULT_BACKEND_BASE_URL;
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.isEmpty() ? DEFAULT_BACKEND_BASE_URL : trimmed;
    }

    /**
     * Grants the post-tutorial Shockwave Ultimate ability. Returns {@code true} only on
     * the first unlock transition so callers can surface a celebration banner.
     */
    public boolean unlockShockwaveUltimate() {
        if (!hasShockwaveUltimate) {
            hasShockwaveUltimate = true;
            save();
            return true;
        }
        return false;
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
        if (code == Input.Keys.BACKSPACE) {
            return "BACKSPACE";
        }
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
        this.resolution = Resolution.RES_1280_720;
        this.fullscreen = false;
        this.backendBaseUrl = DEFAULT_BACKEND_BASE_URL;
        for (Action a : Action.values()) {
            keybinds.put(a, a.getDefaultKey());
        }
        syncAndSave();
        applyDisplayMode();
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
        String resName = prefs.getString("resolution", Resolution.RES_1280_720.name());
        try {
            resolution = Resolution.valueOf(resName);
        } catch (IllegalArgumentException ignored) {
            resolution = Resolution.RES_1280_720;
        }
        fullscreen = prefs.getBoolean("fullscreen", false);
        hasShockwaveUltimate = prefs.getBoolean(PREF_HAS_SHOCKWAVE_ULTIMATE, false);
        backendBaseUrl = sanitizeBackendBaseUrl(prefs.getString(PREF_BACKEND_BASE_URL, DEFAULT_BACKEND_BASE_URL));
        for (Action a : Action.values()) {
            int code = prefs.getInteger("key_" + a.name(), a.getDefaultKey());
            if (code > 0) {
                keybinds.put(a, code);
            }
        }
        int schemaVersion = prefs.getInteger(PREF_KEYBIND_SCHEMA_VERSION, 1);
        if (schemaVersion < CURRENT_KEYBIND_SCHEMA_VERSION) {
            int savedPause = getKeybind(Action.PAUSE);
            if (savedPause == Input.Keys.ESCAPE || savedPause == Input.Keys.BACKSPACE) {
                for (Action other : Action.values()) {
                    if (other != Action.PAUSE && getKeybind(other) == Input.Keys.P) {
                        keybinds.put(other, savedPause);
                        prefs.putInteger("key_" + other.name(), savedPause);
                        break;
                    }
                }
                keybinds.put(Action.PAUSE, Input.Keys.P);
            }
            prefs.putInteger("key_" + Action.PAUSE.name(), getKeybind(Action.PAUSE));
            prefs.putInteger("key_" + Action.CLIMB.name(), getKeybind(Action.CLIMB));
            prefs.putInteger(PREF_KEYBIND_SCHEMA_VERSION, CURRENT_KEYBIND_SCHEMA_VERSION);
            prefs.flush();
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
        prefs.putString("resolution", resolution.name());
        prefs.putBoolean("fullscreen", fullscreen);
        prefs.putBoolean(PREF_HAS_SHOCKWAVE_ULTIMATE, hasShockwaveUltimate);
        prefs.putString(PREF_BACKEND_BASE_URL, getBackendBaseUrl());
        prefs.putInteger(PREF_KEYBIND_SCHEMA_VERSION, CURRENT_KEYBIND_SCHEMA_VERSION);
        for (Action a : Action.values()) {
            prefs.putInteger("key_" + a.name(), getKeybind(a));
        }
        prefs.flush();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
