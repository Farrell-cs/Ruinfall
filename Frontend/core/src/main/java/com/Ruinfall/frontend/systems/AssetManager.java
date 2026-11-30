package com.Ruinfall.frontend.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.HashMap;
import java.util.Map;

public class AssetManager {
    private static AssetManager instance;

    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, TextureRegion> textureRegions = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> animations = new HashMap<>();

    private boolean initialized = false;

    private AssetManager() {
    }

    public static AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    public void init() {
        if (initialized) return;

        // 1. Player Animations (Sesuai struktur folder assets/player1/)
        loadAnimation("player_idle", "player1/iddle main character/idleoopmaincharacter-sheet.png", 4, 1, 0.12f, Animation.PlayMode.LOOP);
        loadAnimation("player_walk", "player1/walkmain chara/walk+run main character.png", 6, 1, 0.08f, Animation.PlayMode.LOOP);
        loadAnimation("player_dash", "player1/dash/dashmaincharacter.png", 4, 1, 0.0375f, Animation.PlayMode.NORMAL);
        loadAnimation("player_climb", "player1/climb/climbmaincharacter.png", 4, 1, 0.10f, Animation.PlayMode.LOOP);
        loadAnimation("player_dangling", "player1/dangling/danglingmaincharacter.png", 4, 1, 0.14f, Animation.PlayMode.LOOP);
        loadAnimation("player_edge", "player1/edge/edgemaincharaxcter.png", 4, 1, 0.10f, Animation.PlayMode.NORMAL);
        loadAnimation("player_roll", "player1/roll/rollmaimcharacteroop.png", 4, 1, 0.07f, Animation.PlayMode.LOOP);
        loadAnimation("player_dead", "player1/dead/deadmaincharacter.png", 5, 1, 0.10f, Animation.PlayMode.NORMAL);

        // 3 Variasi Fall di dalam folder bigfall/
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


    // Helper Loaders (Aman dari crash jika file belum lengkap)

    public void loadTextureRegion(String key, String filePath) {
        if (Gdx.files != null && Gdx.files.internal(filePath).exists()) {
            Texture texture = new Texture(Gdx.files.internal(filePath));
            textures.put(key, texture);
            textureRegions.put(key, new TextureRegion(texture));
        } else {
            System.out.println("[AssetManager] Warning: Texture tidak ditemukan -> " + filePath);
        }
    }

    public void loadAnimation(String key, String sheetPath, int frameCols, int frameRows, float frameDuration, Animation.PlayMode playMode) {
        if (Gdx.files != null && Gdx.files.internal(sheetPath).exists()) {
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
        if (Gdx.files == null || framePaths == null || framePaths.length == 0) return;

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


    // Getters
    public TextureRegion getTextureRegion(String key) {
        return textureRegions.get(key);
    }

    public Animation<TextureRegion> getAnimation(String key) {
        return animations.get(key);
    }

    // Resource Cleanup
    public void dispose() {
        for (Texture texture : textures.values()) {
            if (texture != null) texture.dispose();
        }
        textures.clear();
        textureRegions.clear();
        animations.clear();

        initialized = false;
    }
}
