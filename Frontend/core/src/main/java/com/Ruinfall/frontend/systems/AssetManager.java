package com.Ruinfall.frontend.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import java.util.HashMap;
import java.util.Map;

/**
 * Singleton pattern for managing audio, textures, procedural fallback textures,
 * and sprite-sheet animations (supports both sprites/player_idle.png and player1/ assets).
 */
public class AssetManager {
    private static AssetManager instance;

    private final Map<String, Object> soundMap = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, TextureRegion> textureRegions = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> animations = new HashMap<>();

    private Texture playerSheet;
    private Texture blockTexture;
    private Texture whitePixelTexture;
    private boolean spritesLoaded = false;
    private boolean initialized = false;
    private float effectiveSfxVolume = 1.0f;
    private float effectiveMusicVolume = 0.8f;

    private AssetManager() {}

    public static AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    public void init() {
        if (initialized || Gdx.files == null || Gdx.graphics == null) return;

        // 1. Player Animations (player1/ folder)
        loadAnimation("player_idle", "player1/iddle main character/idleoopmaincharacter-sheet.png", 4, 1, 0.12f, Animation.PlayMode.LOOP);
        loadAnimation("player_walk", "player1/walkmain chara/walk+run main character.png", 6, 1, 0.08f, Animation.PlayMode.LOOP);
        loadAnimation("player_dash", "player1/dash/dashmaincharacter.png", 4, 1, 0.0375f, Animation.PlayMode.NORMAL);
        loadAnimation("player_climb", "player1/climb/climbmaincharacter.png", 4, 1, 0.10f, Animation.PlayMode.LOOP);
        loadAnimation("player_dangling", "player1/dangling/danglingmaincharacter.png", 4, 1, 0.14f, Animation.PlayMode.LOOP);
        loadAnimation("player_edge", "player1/edge/edgemaincharaxter.png", 4, 1, 0.10f, Animation.PlayMode.NORMAL);
        loadAnimation("player_roll", "player1/roll/rollmaimcharacteroop.png", 4, 1, 0.07f, Animation.PlayMode.LOOP);
        loadAnimation("player_dead", "player1/dead/deadmaincharacter.png", 5, 1, 0.10f, Animation.PlayMode.NORMAL);

        // 3 Fall variations inside bigfall/
        loadAnimation("player_fall", "player1/bigfall/fallmaincharacter.png", 3, 1, 0.10f, Animation.PlayMode.LOOP);
        loadAnimation("player_bigfall", "player1/bigfall/bigfallmaincharacter.png", 3, 1, 0.09f, Animation.PlayMode.LOOP);
        loadAnimation("player_fall_recover", "player1/bigfall/fallrecovermaincharacter.png", 3, 1, 0.08f, Animation.PlayMode.NORMAL);

        // 2. Environment, Solid Tiles & Hazards
        loadTextureRegion("tile_ground", "tiles/ground.png");
        loadTextureRegion("tile_platform", "tiles/platform.png");
        loadTextureRegion("hazard_spike", "tiles/spike.png");
        loadTextureRegion("dash_crystal", "sprites/dash_crystal.png");
        loadTextureRegion("bg_cave", "backgrounds/cave_bg.png");

        initialized = true;
    }

    public void loadTextureRegion(String key, String filePath) {
        if (Gdx.files != null && Gdx.graphics != null && Gdx.files.internal(filePath).exists()) {
            Texture texture = new Texture(Gdx.files.internal(filePath));
            textures.put(key, texture);
            textureRegions.put(key, new TextureRegion(texture));
        } else {
            System.out.println("[AssetManager] Warning: Texture tidak ditemukan -> " + filePath);
        }
    }

    public void loadAnimation(String key, String sheetPath, int frameCols, int frameRows, float frameDuration, Animation.PlayMode playMode) {
        if (Gdx.files != null && Gdx.graphics != null && Gdx.files.internal(sheetPath).exists()) {
            Texture sheet = new Texture(Gdx.files.internal(sheetPath));
            textures.put(key + "_sheet", sheet);

            int tileWidth = sheet.getWidth() / frameCols;
            int tileHeight = sheet.getHeight() / frameRows;
            TextureRegion[][] tmp = TextureRegion.split(sheet, tileWidth, tileHeight);

            TextureRegion[] frames = new TextureRegion[frameCols * frameRows];
            int index = 0;
            for (int i = 0; i < frameRows; i++) {
                for (int j = 0; j < frameCols; j++) {
                    frames[index++] = tmp[i][j];
                }
            }

            Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
            anim.setPlayMode(playMode);
            animations.put(key, anim);
        } else {
            System.out.println("[AssetManager] Warning: SpriteSheet tidak ditemukan -> " + sheetPath);
        }
    }

    public void loadAnimationFromFrames(String key, float frameDuration, Animation.PlayMode playMode, String... framePaths) {
        if (Gdx.files == null || Gdx.graphics == null || framePaths == null || framePaths.length == 0) return;

        TextureRegion[] frames = new TextureRegion[framePaths.length];
        for (int i = 0; i < framePaths.length; i++) {
            if (!Gdx.files.internal(framePaths[i]).exists()) {
                System.out.println("[AssetManager] Warning: Frame tidak ditemukan -> " + framePaths[i]);
                return;
            }
            Texture tex = new Texture(Gdx.files.internal(framePaths[i]));
            textures.put(key + "_frame_" + i, tex);
            frames[i] = new TextureRegion(tex);
        }

        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        animations.put(key, anim);
    }

    public TextureRegion getTextureRegion(String key) {
        return textureRegions.get(key);
    }

    public Animation<TextureRegion> getAnimation(String key) {
        return animations.get(key);
    }

    /**
     * Returns the cached 16x16 procedural block texture managed by this Singleton,
     * creating it lazily once when an OpenGL context is active (headless-safe).
     */
    public Texture getBlockTexture() {
        if (blockTexture != null) {
            return blockTexture;
        }
        if (Gdx.graphics == null) {
            return null;
        }
        Pixmap pixmap = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();

        pixmap.setColor(0.85f, 0.85f, 0.88f, 1.0f);
        pixmap.drawRectangle(0, 0, 16, 16);

        blockTexture = new Texture(pixmap);
        blockTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
        return blockTexture;
    }

    /**
     * Returns the cached 1x1 white pixel texture managed by this Singleton
     * (headless-safe when Gdx.graphics is null).
     */
    public Texture getWhitePixel() {
        if (whitePixelTexture != null) {
            return whitePixelTexture;
        }
        if (Gdx.graphics == null) {
            return null;
        }
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();

        whitePixelTexture = new Texture(pixmap);
        pixmap.dispose();
        return whitePixelTexture;
    }

    /**
     * Loads the 656x16 (41 frames of 16x16) player pixel-art sprite sheet from
     * Frontend/assets/sprites/player_idle.png with crisp Nearest filtering.
     */
    public void loadPlayerSprites() {
        if (spritesLoaded || Gdx.files == null) return;
        spritesLoaded = true;

        FileHandle file = Gdx.files.internal("sprites/player_idle.png");
        if (!file.exists()) {
            System.out.println("[AssetManager] sprites/player_idle.png not found; using procedural fallback.");
            return;
        }

        playerSheet = new Texture(file);
        playerSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        int frameSize = playerSheet.getHeight();
        int totalFrames = playerSheet.getWidth() / frameSize;
        TextureRegion[][] split = TextureRegion.split(playerSheet, frameSize, frameSize);
        if (split.length == 0 || split[0].length == 0) return;

        TextureRegion[] frames = split[0];
        playerAnimations.put("climb", buildAnim(frames, 0, Math.min(5, totalFrames - 1), 0.10f, Animation.PlayMode.LOOP));
        playerAnimations.put("idle",  buildAnim(frames, 6, Math.min(11, totalFrames - 1), 0.14f, Animation.PlayMode.LOOP));
        playerAnimations.put("swing", buildAnim(frames, 16, Math.min(20, totalFrames - 1), 0.045f, Animation.PlayMode.NORMAL));
        playerAnimations.put("run",   buildAnim(frames, 21, Math.min(28, totalFrames - 1), 0.075f, Animation.PlayMode.LOOP));
        playerAnimations.put("jump",  buildAnim(frames, 29, Math.min(32, totalFrames - 1), 0.09f, Animation.PlayMode.NORMAL));
        playerAnimations.put("fall",  buildAnim(frames, 33, Math.min(36, totalFrames - 1), 0.09f, Animation.PlayMode.LOOP));
        playerAnimations.put("dash",  buildAnim(frames, 37, Math.min(40, totalFrames - 1), 0.05f, Animation.PlayMode.LOOP));
    }

    private Animation<TextureRegion> buildAnim(TextureRegion[] all, int start, int end, float frameDuration, Animation.PlayMode mode) {
        Array<TextureRegion> slice = new Array<>();
        int safeStart = Math.max(0, Math.min(start, all.length - 1));
        int safeEnd = Math.max(safeStart, Math.min(end, all.length - 1));
        for (int i = safeStart; i <= safeEnd; i++) {
            slice.add(all[i]);
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, slice);
        anim.setPlayMode(mode);
        return anim;
    }

    public Animation<TextureRegion> getPlayerAnimation(String key) {
        if (!spritesLoaded) {
            loadPlayerSprites();
        }
        return playerAnimations.get(key);
    }

    public boolean hasPlayerSprites() {
        if (!spritesLoaded) {
            loadPlayerSprites();
        }
        return !playerAnimations.isEmpty();
    }

    public void syncAudioVolumes() {
        GameSettings settings = GameSettings.getInstance();
        this.effectiveSfxVolume = settings.getEffectiveSfxVolume();
        this.effectiveMusicVolume = settings.getEffectiveMusicVolume();
        for (Object obj : soundMap.values()) {
            if (obj instanceof Music music) {
                music.setVolume(effectiveMusicVolume);
            }
        }
    }

    public float getEffectiveSfxVolume() {
        syncAudioVolumes();
        return effectiveSfxVolume;
    }

    public float getEffectiveMusicVolume() {
        syncAudioVolumes();
        return effectiveMusicVolume;
    }

    public void playSound(String soundKey) {
        float vol = getEffectiveSfxVolume();
        Object entry = soundMap.get(soundKey);
        if (entry instanceof Sound sound) {
            if (vol > 0.001f) {
                sound.play(vol);
            }
            return;
        }
        if (vol > 0.001f) {
            System.out.println("[AssetManager] Playing sound: " + soundKey + " (vol=" + String.format("%.2f", vol) + ")");
        }
    }

    public void dispose() {
        if (playerSheet != null) {
            playerSheet.dispose();
            playerSheet = null;
        }
        if (blockTexture != null) {
            blockTexture.dispose();
            blockTexture = null;
        }
        if (whitePixelTexture != null) {
            whitePixelTexture.dispose();
            whitePixelTexture = null;
        }
        for (Texture texture : textures.values()) {
            if (texture != null) {
                texture.dispose();
            }
        }
        textures.clear();
        textureRegions.clear();
        animations.clear();

        for (Object obj : soundMap.values()) {
            if (obj instanceof Sound s) {
                s.dispose();
            } else if (obj instanceof Music m) {
                m.dispose();
            }
        }
        playerAnimations.clear();
        soundMap.clear();
        spritesLoaded = false;
        initialized = false;
    }
}