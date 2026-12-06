package com.Ruinfall.frontend.systems;

import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.badlogic.gdx.Application;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton pattern for managing audio, textures, procedural fallback textures,
 * and sprite-sheet animations for player1/, boss/, boss tutorial/, and sprites/ assets.
 */
public class AssetManager {
    public static final int PLAYER_IDLE_START_FRAME = 8;
    public static final int PLAYER_IDLE_END_FRAME = 15;
    public static final float BOSS_FIRE_OPEN_DURATION = 0.24f;
    public static final float BOSS_FIRE_CLOSE_DURATION = 0.28f;

    public static final int TILESET_POOL_EDGES_X = 104;
    public static final int TILESET_POOL_EDGES_Y = 160;
    public static final int TILESET_WOOD_STONE_EDGES_X = 400;
    public static final int TILESET_WOOD_STONE_EDGES_Y = 504;
    public static final int TILESET_VOLCANIC_X = 248;
    public static final int TILESET_VOLCANIC_Y = 304;
    public static final int TILESET_COLS = 6;
    public static final int TILESET_ROWS = 15;
    public static final int TILESET_CENTER_COL = 5;
    public static final int TILESET_CENTER_START_ROW = 12;
    public static final int TILESET_CENTER_ROW_COUNT = 3;
    public static final int SWORD_SWING_FRAME_WIDTH = 64;
    public static final int SWORD_SWING_START_FRAME = 4;
    public static final int SWORD_SWING_END_FRAME = 11;
    public static final int BARREL_CELL_SIZE = 64;
    public static final int ROCK_VARIANT_COUNT = 6;
    public static final int STALACTITE_STRIDE = 36;
    public static final int STALACTITE_CELL_SIZE = 32;
    public static final int PURPLE_GEM_FRAME_COUNT = 7;
    public static final int PURPLE_GEM_FRAME_SIZE = 32;
    public static final int ACID1_FRAME_SIZE = 32;
    public static final int ACID2_FRAME_WIDTH = 56;
    public static final int ACID2_FRAME_HEIGHT = 32;

    /**
     * Pre-sliced 8x8 Celeste foreground autotile regions (excluding sheet labels/portraits).
     */
    public static final class TileSetSlice {
        public final TextureRegion[][] grid;
        public final TextureRegion[] topLeft;
        public final TextureRegion[] top;
        public final TextureRegion[] topRight;
        public final TextureRegion[] left;
        public final TextureRegion[] center;
        public final TextureRegion[] right;
        public final TextureRegion[] bottomLeft;
        public final TextureRegion[] bottom;
        public final TextureRegion[] bottomRight;
        public final TextureRegion[] thinHLeft;
        public final TextureRegion[] thinHMid;
        public final TextureRegion[] thinHRight;
        public final TextureRegion[] thinVTop;
        public final TextureRegion[] thinVMid;
        public final TextureRegion[] thinVBottom;
        public final TextureRegion[] single;
        public final TextureRegion[] innerCorners;
        public final TextureRegion[] padding;

        public TileSetSlice(Texture sheet, int originX, int originY) {
            this.grid = new TextureRegion[TILESET_COLS][TILESET_ROWS];
            for (int c = 0; c < TILESET_COLS; c++) {
                for (int r = 0; r < TILESET_ROWS; r++) {
                    this.grid[c][r] = new TextureRegion(sheet, originX + c * 8, originY + r * 8, 8, 8);
                }
            }
            this.top = sliceRow(this.grid, 0, 4);
            this.bottom = sliceRow(this.grid, 1, 4);
            this.left = sliceRow(this.grid, 2, 4);
            this.right = sliceRow(this.grid, 3, 4);
            this.thinHMid = sliceRow(this.grid, 4, 4);
            this.thinVMid = sliceRow(this.grid, 5, 4);
            this.thinVTop = sliceRow(this.grid, 6, 4);
            this.thinVBottom = sliceRow(this.grid, 7, 4);
            this.thinHLeft = sliceRow(this.grid, 8, 4);
            this.thinHRight = sliceRow(this.grid, 9, 4);
            this.single = sliceRow(this.grid, 10, 4);
            this.topLeft = sliceRow(this.grid, 11, 4);
            this.topRight = sliceRow(this.grid, 12, 4);
            this.bottomLeft = sliceRow(this.grid, 13, 4);
            this.bottomRight = sliceRow(this.grid, 14, 4);
            this.innerCorners = sliceCol(this.grid, 4, 0, TILESET_ROWS);
            this.padding = sliceCol(this.grid, 5, 0, TILESET_CENTER_START_ROW);
            this.center = sliceCol(this.grid, TILESET_CENTER_COL, TILESET_CENTER_START_ROW, TILESET_CENTER_ROW_COUNT);
        }

        public TextureRegion getTile(int col, int row) {
            int safeCol = Math.max(0, Math.min(TILESET_COLS - 1, col));
            int safeRow = Math.max(0, Math.min(TILESET_ROWS - 1, row));
            return grid[safeCol][safeRow];
        }

        private static TextureRegion[] sliceRow(TextureRegion[][] grid, int row, int cols) {
            TextureRegion[] out = new TextureRegion[cols];
            for (int c = 0; c < cols; c++) {
                out[c] = grid[c][row];
            }
            return out;
        }

        private static TextureRegion[] sliceCol(TextureRegion[][] grid, int col, int startRow, int rows) {
            TextureRegion[] out = new TextureRegion[rows];
            for (int r = 0; r < rows; r++) {
                out[r] = grid[col][startRow + r];
            }
            return out;
        }
    }

    private static volatile AssetManager instance;

    private final Map<String, Object> soundMap = new HashMap<>();
    private final Map<String, Music> musicMap = new HashMap<>();
    private String activeMusicKey;
    private Music activeMusic;
    private boolean audioLoaded = false;
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> bossAnimations = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> itemAnimations = new HashMap<>();
    private final Map<String, TextureRegion> itemRegions = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> bulletAnimations = new HashMap<>();
    private final Map<SpikeHazard.Orientation, TextureRegion[]> crystalSpikeRegions = new HashMap<>();
    private final Map<SpikeHazard.Orientation, TextureRegion[]> cliffSpikeRegions = new HashMap<>();
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, TextureRegion> textureRegions = new HashMap<>();
    private final Map<String, Animation<TextureRegion>> animations = new HashMap<>();

    private Texture playerSheet;
    private Texture proceduralPlayerFallback;
    private Texture blockTexture;
    private Texture whitePixelTexture;
    private TileSetSlice crystalTileSet;
    private TileSetSlice poolEdgesTileSet;
    private TileSetSlice woodStoneEdgesTileSet;
    private TileSetSlice volcanicTileSet;
    private TileSetSlice lushTileSet;
    private TextureRegion[] barrelDamageRegions;
    private Animation<TextureRegion> barrelBreakAnimation;
    private TextureRegion[] rockRegions;
    private TextureRegion[] stoneStalactiteRegions;
    private TextureRegion[] volcanicStalactiteRegions;
    private TextureRegion[] crystalStalactiteRegions;
    private Animation<TextureRegion> acidBlobAnimation;
    private Animation<TextureRegion> acidSplashAnimation;
    private Animation<TextureRegion> acidPuddleAnimation;
    private Animation<TextureRegion> acidPuddleEndAnimation;
    private Animation<TextureRegion> purpleGemAnimation;
    private Animation<TextureRegion> mantisBodyWalkAnimation;
    private Animation<TextureRegion> mantisHeadAnimation;
    private Animation<TextureRegion> mantisTailAttackAnimation;
    private TextureRegion mantisTailSilentRegion;
    private boolean spritesLoaded = false;
    private boolean bossSpritesLoaded = false;
    private boolean mantisSpritesLoaded = false;
    private boolean environmentLoaded = false;
    private boolean itemSpritesLoaded = false;
    private boolean bulletSpritesLoaded = false;
    private boolean interactablesLoaded = false;
    private boolean initialized = false;
    private float effectiveSfxVolume = 1.0f;
    private float effectiveMusicVolume = 0.8f;

    private AssetManager() {}

    public static AssetManager getInstance() {
        AssetManager current = instance;
        if (current == null) {
            synchronized (AssetManager.class) {
                current = instance;
                if (current == null) {
                    current = new AssetManager();
                    instance = current;
                }
            }
        }
        return current;
    }

    private static boolean canLoadTextures() {
        return Gdx.files != null && Gdx.gl != null && Gdx.graphics != null;
    }

    /**
     * Natural filename comparator so numeric runs sort numerically (e.g., "2.png" < "10.png").
     */
    public static int compareNatural(String a, String b) {
        if (a == b) return 0;
        if (a == null) return -1;
        if (b == null) return 1;

        int ia = 0;
        int ib = 0;
        int lenA = a.length();
        int lenB = b.length();

        while (ia < lenA && ib < lenB) {
            char ca = a.charAt(ia);
            char cb = b.charAt(ib);

            if (Character.isDigit(ca) && Character.isDigit(cb)) {
                int startA = ia;
                int startB = ib;
                while (ia < lenA && Character.isDigit(a.charAt(ia))) ia++;
                while (ib < lenB && Character.isDigit(b.charAt(ib))) ib++;

                int nzA = startA;
                while (nzA < ia && a.charAt(nzA) == '0') nzA++;
                int nzB = startB;
                while (nzB < ib && b.charAt(nzB) == '0') nzB++;

                int sigLenA = ia - nzA;
                int sigLenB = ib - nzB;
                if (sigLenA != sigLenB) {
                    return Integer.compare(sigLenA, sigLenB);
                }
                for (int k = 0; k < sigLenA; k++) {
                    char da = a.charAt(nzA + k);
                    char db = b.charAt(nzB + k);
                    if (da != db) {
                        return Character.compare(da, db);
                    }
                }
                int rawLenDiff = Integer.compare(ia - startA, ib - startB);
                if (rawLenDiff != 0) {
                    return rawLenDiff;
                }
            } else {
                char la = Character.toLowerCase(ca);
                char lb = Character.toLowerCase(cb);
                if (la != lb) {
                    return Character.compare(la, lb);
                }
                ia++;
                ib++;
            }
        }
        return Integer.compare(lenA - ia, lenB - ib);
    }

    public void init() {
        if (initialized || !canLoadTextures()) return;

        loadPlayerSprites();
        loadBossSprites();
        loadMantisBossSprites();
        loadEnvironmentAssets();
        loadItemSprites();
        loadBulletSprites();
        loadInteractableSprites();
        loadAudio();

        initialized = true;
    }

    public void loadTextureRegion(String key, String filePath) {
        if (canLoadTextures() && filePath != null && Gdx.files.internal(filePath).exists()) {
            Texture texture = new Texture(Gdx.files.internal(filePath));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(key, texture);
            textureRegions.put(key, new TextureRegion(texture));
        } else if (canLoadTextures()) {
            System.out.println("[AssetManager] Warning: Texture tidak ditemukan -> " + filePath);
        }
    }

    public void loadAnimation(String key, String sheetPath, int frameCols, int frameRows, float frameDuration, Animation.PlayMode playMode) {
        if (!canLoadTextures() || sheetPath == null) return;
        FileHandle file = Gdx.files.internal(sheetPath);
        if (!file.exists()) {
            System.out.println("[AssetManager] Warning: SpriteSheet tidak ditemukan -> " + sheetPath);
            return;
        }
        Texture sheet = new Texture(file);
        sheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.put(key + "_sheet", sheet);

        int safeCols = Math.max(1, frameCols);
        int safeRows = Math.max(1, frameRows);
        int tileWidth = Math.max(1, sheet.getWidth() / safeCols);
        int tileHeight = Math.max(1, sheet.getHeight() / safeRows);
        TextureRegion[][] tmp = TextureRegion.split(sheet, tileWidth, tileHeight);

        TextureRegion[] frames = new TextureRegion[safeCols * safeRows];
        int index = 0;
        for (int i = 0; i < safeRows; i++) {
            for (int j = 0; j < safeCols; j++) {
                frames[index++] = tmp[i][j];
            }
        }

        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        animations.put(key, anim);
    }

    public void loadAnimationFromFrames(String key, float frameDuration, Animation.PlayMode playMode, String... framePaths) {
        if (!canLoadTextures() || framePaths == null || framePaths.length == 0) return;

        TextureRegion[] frames = new TextureRegion[framePaths.length];
        for (int i = 0; i < framePaths.length; i++) {
            FileHandle fh = Gdx.files.internal(framePaths[i]);
            if (!fh.exists()) {
                System.out.println("[AssetManager] Warning: Frame tidak ditemukan -> " + framePaths[i]);
                return;
            }
            Texture tex = new Texture(fh);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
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
        if (!canLoadTextures()) {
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
     * (headless-safe when Gdx.gl / Gdx.graphics is null).
     */
    public Texture getWhitePixel() {
        if (whitePixelTexture != null) {
            return whitePixelTexture;
        }
        if (!canLoadTextures()) {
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
     * Loads all player1/ folder sprite animations (with natural filename sorting, Nearest filtering,
     * and headless-safe OpenGL guards), falling back to sprites/player_idle.png for any missing keys.
     */
    public void loadPlayerSprites() {
        if (spritesLoaded || !canLoadTextures()) return;
        spritesLoaded = true;

        FileHandle idleFile = Gdx.files.internal("player1/iddle main character/idleoopmaincharacter-sheet.png");
        if (idleFile.exists()) {
            Texture idleSheet = loadRefinedPlayerSheetTexture(idleFile, 16);
            textures.put("idle_sheet", idleSheet);
            // Frames 0..7 have left arm raised overhead and 16..19 lift right arm; 8..15 is neutral grounded idle
            Animation<TextureRegion> idleAnim = sliceHorizontalSheetRange(
                idleSheet, 16, PLAYER_IDLE_START_FRAME, PLAYER_IDLE_END_FRAME, 0.11f, Animation.PlayMode.LOOP
            );
            if (idleAnim != null) {
                registerSpriteAnimation(playerAnimations, "idle", "player_idle", idleAnim);
            }
        }
        loadPlayerSpriteAsset("walk", "player_walk",
            "player1/walkmain chara", "player1/walkmain chara/walk+run main character.png",
            16, 0, 0.055f, Animation.PlayMode.LOOP);
        if (playerAnimations.containsKey("walk")) {
            playerAnimations.put("run", playerAnimations.get("walk"));
        }
        loadPlayerSpriteAsset("dash", "player_dash",
            "player1/dash", "player1/dash/dashmaincharacter.png",
            16, 8, 0.025f, Animation.PlayMode.NORMAL);
        loadPlayerSpriteAsset("climb", "player_climb",
            "player1/climb", "player1/climb/climbmaincharacter.png",
            16, 0, 0.08f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("dangling", "player_dangling",
            "player1/dangling", "player1/dangling/danglingmaincharacter.png",
            16, 0, 0.09f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("bigfall", "player_bigfall",
            "player1/bigfall", "player1/bigfall/bigfallmaincharacter.png",
            16, 0, 0.075f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("fall", "player_fall",
            "player1/bigfall", "player1/bigfall/fallmaincharacter.png",
            16, 0, 0.10f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("fall_recover", "player_fall_recover",
            "player1/bigfall", "player1/bigfall/fallrecovermaincharacter.png",
            16, 0, 0.05f, Animation.PlayMode.NORMAL);
        loadPlayerSpriteAsset("roll", "player_roll",
            "player1/roll", "player1/roll/rollmaimcharacteroop.png",
            16, 0, 0.045f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("edge", "player_edge",
            "player1/edge", "player1/edge/edgemaincharaxter.png",
            16, 0, 0.085f, Animation.PlayMode.LOOP);
        loadPlayerSpriteAsset("dead", "player_dead",
            "player1/dead", "player1/dead/deadmaincharacter.png",
            16, 0, 0.065f, Animation.PlayMode.NORMAL);
        loadPlayerSwordSwingSprites();

        // Preserve sprites/player_idle.png fallback for any missing animation slots
        FileHandle legacyFile = Gdx.files.internal("sprites/player_idle.png");
        if (legacyFile.exists()) {
            playerSheet = loadRefinedPlayerSheetTexture(legacyFile, 0);

            int frameSize = Math.max(1, playerSheet.getHeight());
            int totalFrames = Math.max(1, playerSheet.getWidth() / frameSize);
            TextureRegion[][] split = TextureRegion.split(playerSheet, frameSize, frameSize);
            if (split.length > 0 && split[0].length > 0) {
                TextureRegion[] frames = split[0];
                playerAnimations.putIfAbsent("climb", buildAnim(frames, 0, Math.min(5, totalFrames - 1), 0.10f, Animation.PlayMode.LOOP));
                playerAnimations.putIfAbsent("idle", buildAnim(frames, 6, Math.min(11, totalFrames - 1), 0.14f, Animation.PlayMode.LOOP));
                playerAnimations.putIfAbsent("swing", buildAnim(frames, 16, Math.min(20, totalFrames - 1), 0.045f, Animation.PlayMode.NORMAL));
                playerAnimations.putIfAbsent("walk", buildAnim(frames, 21, Math.min(28, totalFrames - 1), 0.075f, Animation.PlayMode.LOOP));
                playerAnimations.putIfAbsent("run", playerAnimations.get("walk"));
                playerAnimations.putIfAbsent("jump", buildAnim(frames, 29, Math.min(32, totalFrames - 1), 0.09f, Animation.PlayMode.NORMAL));
                playerAnimations.putIfAbsent("fall", buildAnim(frames, 33, Math.min(36, totalFrames - 1), 0.09f, Animation.PlayMode.LOOP));
                playerAnimations.putIfAbsent("dash", buildAnim(frames, 37, Math.min(40, totalFrames - 1), 0.05f, Animation.PlayMode.LOOP));
            }
        }
    }

    /**
     * Loads all boss/head, boss/body, and boss tutorial/ sprite sheets (plus solid-white hit-flash silhouettes,
     * closed-mouth idle frames, and reversible fire-breath sequences) with Nearest filtering
     * and headless-safe OpenGL guards.
     */
    public void loadBossSprites() {
        if (bossSpritesLoaded || !canLoadTextures()) return;
        bossSpritesLoaded = true;

        // Side head turn/open mouth: frame 0 = strictly closed neutral idle; 0..4 = jaw opening for latch
        FileHandle sideHeadFile = Gdx.files.internal("boss/head/BossHeadTurnOpenMouth.png");
        if (sideHeadFile.exists()) {
            Texture tex = new Texture(sideHeadFile);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("boss_head_idle_sheet", tex);
            Texture whiteTex = createWhiteSilhouetteTexture(sideHeadFile);
            textures.put("boss_head_idle_white_sheet", whiteTex);

            registerBossSheetRange("boss_head_idle", "boss_head_side", "head", tex, whiteTex, 100, 0, 0, 0.12f, Animation.PlayMode.LOOP);
            registerBossSheetRange("boss_head_open", null, null, tex, whiteTex, 100, 0, 4, 0.055f, Animation.PlayMode.NORMAL);
        }

        // Fire-breathing sequence: 0..7 opening -> 5..7 sustain -> 7..0 REVERSED closing back to neutral
        FileHandle fireHeadFile = Gdx.files.internal("boss/head/bossfire.png");
        if (fireHeadFile.exists()) {
            Texture tex = new Texture(fireHeadFile);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("boss_head_fire_sheet", tex);
            Texture whiteTex = createWhiteSilhouetteTexture(fireHeadFile);
            textures.put("boss_head_fire_white_sheet", whiteTex);

            registerBossSheetRange("boss_head_fire", null, null, tex, whiteTex, 100, 0, 7, BOSS_FIRE_OPEN_DURATION / 8.0f, Animation.PlayMode.NORMAL);
            registerBossSheetRange("boss_head_fire_sustain", null, null, tex, whiteTex, 100, 5, 7, 0.065f, Animation.PlayMode.LOOP_PINGPONG);
            registerBossSheetRange("boss_head_fire_reverse", null, null, tex, whiteTex, 100, 0, 7, BOSS_FIRE_CLOSE_DURATION / 8.0f, Animation.PlayMode.REVERSED);
        }

        // Front-facing Stage 3 head: 0..1 = closed idle; 0..8 = roaring open; 4..8 = sustain; 8..0 = REVERSED close
        FileHandle frontHeadFile = Gdx.files.internal("boss/head/front open mouth.png");
        if (frontHeadFile.exists()) {
            Texture tex = new Texture(frontHeadFile);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("boss_head_front_sheet", tex);
            Texture whiteTex = createWhiteSilhouetteTexture(frontHeadFile);
            textures.put("boss_head_front_white_sheet", whiteTex);

            registerBossSheetRange("boss_head_front_idle", null, null, tex, whiteTex, 100, 0, 1, 0.22f, Animation.PlayMode.LOOP);
            registerBossSheetRange("boss_head_front_open", "boss_head_front", null, tex, whiteTex, 100, 0, 8, BOSS_FIRE_OPEN_DURATION / 9.0f, Animation.PlayMode.NORMAL);
            registerBossSheetRange("boss_head_front_sustain", null, null, tex, whiteTex, 100, 4, 8, 0.065f, Animation.PlayMode.LOOP_PINGPONG);
            registerBossSheetRange("boss_head_front_reverse", null, null, tex, whiteTex, 100, 0, 8, BOSS_FIRE_CLOSE_DURATION / 9.0f, Animation.PlayMode.REVERSED);
        }

        loadSpriteAsset(bossAnimations, "boss_body_side", "body",
            "boss/body", "boss/body/sidebody.png",
            150, 0, 0.085f, Animation.PlayMode.LOOP, true);
        loadSpriteAsset(bossAnimations, "boss_body_front", null,
            "boss/body", "boss/body/bossfronybody.png",
            150, 0, 0.10f, Animation.PlayMode.LOOP_PINGPONG, true);

        // Tutorial Boss Sprites (boss tutorial/ folder - terpisah dari Boss Utama)
        loadSpriteAsset(bossAnimations, "tutorial_boss_body", null,
            "boss tutorial", "boss tutorial/bodywalk.png",
            0, 0, 0.10f, Animation.PlayMode.LOOP, true);
        loadSpriteAsset(bossAnimations, "tutorial_boss_head", null,
            "boss tutorial", "boss tutorial/bosstutorhead.png",
            0, 0, 0.12f, Animation.PlayMode.LOOP, true);
        loadSpriteAsset(bossAnimations, "tutorial_boss_tail_idle", null,
            "boss tutorial", "boss tutorial/tailsilent.png",
            0, 0, 0.12f, Animation.PlayMode.LOOP, true);
        loadSpriteAsset(bossAnimations, "tutorial_boss_tail_attack", null,
            "boss tutorial", "boss tutorial/tailattack.png",
            0, 0, 0.08f, Animation.PlayMode.NORMAL, true);
    }

    private void registerBossSheetRange(
        String key,
        String aliasKey1,
        String aliasKey2,
        Texture tex,
        Texture whiteTex,
        int frameWidth,
        int startFrame,
        int endFrame,
        float frameDuration,
        Animation.PlayMode playMode
    ) {
        Animation<TextureRegion> anim = sliceHorizontalSheetRange(tex, frameWidth, startFrame, endFrame, frameDuration, playMode);
        if (anim != null) {
            bossAnimations.put(key, anim);
            animations.put(key, anim);
            if (aliasKey1 != null) {
                bossAnimations.put(aliasKey1, anim);
                animations.put(aliasKey1, anim);
            }
            if (aliasKey2 != null) {
                animations.put(aliasKey2, anim);
            }
        }
        Animation<TextureRegion> whiteAnim = sliceHorizontalSheetRange(whiteTex, frameWidth, startFrame, endFrame, frameDuration, playMode);
        if (whiteAnim != null) {
            bossAnimations.put(key + "_white", whiteAnim);
            if (aliasKey1 != null) {
                bossAnimations.put(aliasKey1 + "_white", whiteAnim);
            }
        }
    }

    /**
     * Loads cropped stage background textures, Celeste foreground autotile regions,
     * and directional teal-keyed spike strips.
     */
    public void loadEnvironmentAssets() {
        if (environmentLoaded || !canLoadTextures()) return;
        environmentLoaded = true;

        loadStageBackgroundRegion("bg_stage1", "background/crystal_cave_1.jpg");
        loadStageBackgroundRegion("bg_stage2", "background/stage_2.jpg");
        loadStageBackgroundRegion("bg_stage3", "background/stage_3.jpg");

        FileHandle tilesetFile = Gdx.files.internal("misc/PC _ Computer - Celeste - Tilesets - Foreground Tilesets.png");
        if (tilesetFile.exists()) {
            Texture tilesetTex = new Texture(tilesetFile);
            tilesetTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            tilesetTex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            textures.put("env_foreground_tilesets", tilesetTex);
            poolEdgesTileSet = new TileSetSlice(tilesetTex, TILESET_POOL_EDGES_X, TILESET_POOL_EDGES_Y);
            woodStoneEdgesTileSet = new TileSetSlice(tilesetTex, TILESET_WOOD_STONE_EDGES_X, TILESET_WOOD_STONE_EDGES_Y);
            crystalTileSet = poolEdgesTileSet;
            volcanicTileSet = new TileSetSlice(tilesetTex, TILESET_VOLCANIC_X, TILESET_VOLCANIC_Y);
            lushTileSet = new TileSetSlice(tilesetTex, 352, 160);
        }

        FileHandle spikesFile = Gdx.files.internal("misc/PC _ Computer - Celeste - Hazards - Spikes.png");
        if (spikesFile.exists()) {
            Texture spikesTex = loadTealKeyedTexture(spikesFile);
            textures.put("env_spikes_sheet", spikesTex);
            crystalSpikeRegions.put(SpikeHazard.Orientation.UP, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 396, 9, 10),
                new TextureRegion(spikesTex, 11, 396, 9, 10),
                new TextureRegion(spikesTex, 21, 396, 9, 10),
                new TextureRegion(spikesTex, 31, 396, 9, 10)
            });
            crystalSpikeRegions.put(SpikeHazard.Orientation.DOWN, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 317, 9, 10),
                new TextureRegion(spikesTex, 11, 317, 9, 10),
                new TextureRegion(spikesTex, 21, 317, 9, 10)
            });
            crystalSpikeRegions.put(SpikeHazard.Orientation.LEFT, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 344, 10, 9),
                new TextureRegion(spikesTex, 12, 344, 10, 9),
                new TextureRegion(spikesTex, 23, 344, 10, 9)
            });
            crystalSpikeRegions.put(SpikeHazard.Orientation.RIGHT, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 370, 10, 9),
                new TextureRegion(spikesTex, 12, 370, 10, 9),
                new TextureRegion(spikesTex, 23, 370, 10, 9)
            });

            cliffSpikeRegions.put(SpikeHazard.Orientation.UP, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 96, 9, 10),
                new TextureRegion(spikesTex, 11, 96, 9, 10),
                new TextureRegion(spikesTex, 21, 96, 9, 10),
                new TextureRegion(spikesTex, 31, 96, 9, 10)
            });
            cliffSpikeRegions.put(SpikeHazard.Orientation.DOWN, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 17, 9, 10),
                new TextureRegion(spikesTex, 11, 17, 9, 10),
                new TextureRegion(spikesTex, 21, 17, 9, 10)
            });
            cliffSpikeRegions.put(SpikeHazard.Orientation.LEFT, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 44, 10, 9),
                new TextureRegion(spikesTex, 12, 44, 10, 9),
                new TextureRegion(spikesTex, 23, 44, 10, 9)
            });
            cliffSpikeRegions.put(SpikeHazard.Orientation.RIGHT, new TextureRegion[] {
                new TextureRegion(spikesTex, 1, 70, 10, 9),
                new TextureRegion(spikesTex, 12, 70, 10, 9),
                new TextureRegion(spikesTex, 23, 70, 10, 9)
            });
        }
    }

    private void loadStageBackgroundRegion(String key, String path) {
        if (Gdx.files == null || key == null || path == null) return;
        try {
            FileHandle fh = Gdx.files.internal(path);
            boolean isWebGl = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL;
            if (!isWebGl && !fh.exists()) return;
            Texture tex = new Texture(fh);
            tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            tex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            textures.put(key, tex);
            if (tex.getWidth() >= 1762 && tex.getHeight() >= 1086) {
                // Crop inside the outer (51,58,68) frame around the 1800x1200 artwork
                textureRegions.put(key, new TextureRegion(tex, 38, 116, 1724, 968));
            } else {
                textureRegions.put(key, new TextureRegion(tex));
            }
        } catch (Exception ignored) {
            // Keep graceful procedural fallback if asset fails to decode
        }
    }

    /**
     * Loads collectible strawberry animations (LIFE natural red, SHIELD crystal-blue winged)
     * and chroma-keyed Bomb textures.
     */
    public void loadItemSprites() {
        if (itemSpritesLoaded || !canLoadTextures()) return;
        itemSpritesLoaded = true;

        // Natural red strawberry idle loop (normal00..normal06 only; normal07+ are collect flashes)
        TextureRegion[] lifeFrames = new TextureRegion[7];
        boolean lifeOk = true;
        for (int i = 0; i < 7; i++) {
            FileHandle fh = Gdx.files.internal("misc/strawberry/normal0" + i + ".png");
            if (!fh.exists()) {
                lifeOk = false;
                break;
            }
            Texture tex = new Texture(fh);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("item_strawberry_life_" + i, tex);
            lifeFrames[i] = new TextureRegion(tex);
        }
        if (lifeOk) {
            Animation<TextureRegion> lifeAnim = new Animation<>(0.11f, lifeFrames);
            lifeAnim.setPlayMode(Animation.PlayMode.LOOP);
            itemAnimations.put("item_strawberry_life", lifeAnim);
        }

        // Crystal-blue winged strawberry for SHIELD pickups (wings00..wings09 recolored cleanly)
        TextureRegion[] shieldFrames = new TextureRegion[10];
        boolean shieldOk = true;
        for (int i = 0; i < 10; i++) {
            FileHandle fh = Gdx.files.internal("misc/strawberry/wings0" + i + ".png");
            if (!fh.exists()) {
                shieldOk = false;
                break;
            }
            Texture tex = createCrystalBlueTexture(fh);
            textures.put("item_strawberry_shield_" + i, tex);
            shieldFrames[i] = new TextureRegion(tex);
        }
        if (shieldOk) {
            Animation<TextureRegion> shieldAnim = new Animation<>(0.09f, shieldFrames);
            shieldAnim.setPlayMode(Animation.PlayMode.LOOP);
            itemAnimations.put("item_strawberry_shield", shieldAnim);
        }

        // Bomb pickup & PlayerBomb fuse sprite (gray backdrop & outer dark border keyed to transparent)
        FileHandle bombFile = Gdx.files.internal("misc/Bomb.png");
        if (bombFile.exists()) {
            Texture[] bombPair = loadTransparentBombAndWhiteTextures(bombFile);
            textures.put("item_bomb_tex", bombPair[0]);
            textures.put("item_bomb_white_tex", bombPair[1]);
            itemRegions.put("item_bomb", new TextureRegion(bombPair[0]));
            itemRegions.put("item_bomb_white", new TextureRegion(bombPair[1]));
        }

        // Mantis Claw pickup sprite (emerald crescent blade from Green Effect and Bullet 16x16.png)
        Texture greenSheet = textures.get("bullet_sheet_green");
        if (greenSheet == null) {
            greenSheet = loadNearestTexture("bullet_sheet_green", "bullet/Green Effect and Bullet 16x16.png");
        }
        if (greenSheet != null) {
            Animation<TextureRegion> clawAnim = new Animation<>(0.09f,
                new TextureRegion(greenSheet, 10 * 16, 3 * 16, 16, 32),
                new TextureRegion(greenSheet, 11 * 16, 3 * 16, 16, 32),
                new TextureRegion(greenSheet, 12 * 16, 3 * 16, 16, 32)
            );
            clawAnim.setPlayMode(Animation.PlayMode.LOOP_PINGPONG);
            itemAnimations.put("item_mantis_claw", clawAnim);
        }
    }

    /**
     * Loads and slices all four 16x16 bullet & effect sheets into named Animations.
     */
    public void loadBulletSprites() {
        if (bulletSpritesLoaded || !canLoadTextures()) return;
        bulletSpritesLoaded = true;

        Texture fireSheet = loadNearestTexture("bullet_sheet_fire", "bullet/Fire Effect and Bullet 16x16.png");
        Texture greenSheet = textures.get("bullet_sheet_green");
        if (greenSheet == null) {
            greenSheet = loadNearestTexture("bullet_sheet_green", "bullet/Green Effect and Bullet 16x16.png");
        }
        Texture purpleSheet = loadNearestTexture("bullet_sheet_purple", "bullet/Purple Effect and Bullet 16x16.png");
        Texture waterSheet = loadNearestTexture("bullet_sheet_water", "bullet/Water Effect and Bullet 16x16.png");

        if (greenSheet != null) {
            // Wave Mantis: 16x32 right-facing crescent shockwaves + energy orbs & stars
            Animation<TextureRegion> crescent = new Animation<>(0.075f,
                new TextureRegion(greenSheet, 10 * 16, 3 * 16, 16, 32),
                new TextureRegion(greenSheet, 11 * 16, 3 * 16, 16, 32),
                new TextureRegion(greenSheet, 12 * 16, 3 * 16, 16, 32)
            );
            crescent.setPlayMode(Animation.PlayMode.LOOP_PINGPONG);
            bulletAnimations.put("bullet_green_crescent", crescent);
            bulletAnimations.put("bullet_green_orb", sliceBulletCells(greenSheet, 0.09f, Animation.PlayMode.LOOP_PINGPONG, 10, 7, 11, 7, 12, 7));
            bulletAnimations.put("bullet_green_star", sliceBulletCells(greenSheet, 0.07f, Animation.PlayMode.LOOP, 19, 7, 20, 7, 21, 7, 22, 7));
        }

        if (purpleSheet != null) {
            // Fake Dragon Stage 1 & 2 bolts, tracking stars & HomingOrb vortices/rings
            bulletAnimations.put("bullet_purple_shot", sliceBulletCells(purpleSheet, 0.06f, Animation.PlayMode.LOOP, 24, 0, 25, 0, 26, 0, 27, 0, 28, 0));
            bulletAnimations.put("bullet_purple_homing", sliceBulletCells(purpleSheet, 0.065f, Animation.PlayMode.LOOP, 19, 7, 20, 7, 21, 7, 22, 7));
            bulletAnimations.put("bullet_purple_orb", sliceBulletCells(purpleSheet, 0.085f, Animation.PlayMode.LOOP_PINGPONG, 10, 7, 11, 7, 12, 7));
            bulletAnimations.put("bullet_purple_vortex", sliceBulletCells(purpleSheet, 0.07f, Animation.PlayMode.LOOP, 30, 0, 31, 0, 32, 0, 33, 0, 34, 0, 35, 0));
            bulletAnimations.put("bullet_purple_ring", sliceBulletCells(purpleSheet, 0.09f, Animation.PlayMode.LOOP_PINGPONG, 15, 6, 16, 5, 24, 8));
        }

        if (waterSheet != null) {
            // BubbleBullet, CrystalStalactite refractions, and bright cyan player-converted bolts
            bulletAnimations.put("bullet_water_bubble", sliceBulletCells(waterSheet, 0.11f, Animation.PlayMode.LOOP_PINGPONG, 16, 7, 17, 7, 12, 7));
            bulletAnimations.put("bullet_water_refracted", sliceBulletCells(waterSheet, 0.08f, Animation.PlayMode.LOOP, 2, 4, 24, 0, 25, 0));
            bulletAnimations.put("bullet_water_bolt", sliceBulletCells(waterSheet, 0.055f, Animation.PlayMode.LOOP, 24, 0, 25, 0, 26, 0, 27, 0, 28, 0));
            bulletAnimations.put("bullet_water_ring", sliceBulletCells(waterSheet, 0.08f, Animation.PlayMode.LOOP_PINGPONG, 24, 8, 25, 8, 26, 8));
        }

        if (fireSheet != null) {
            // Fake Dragon Stage 3 Volcanic Sanctum danmaku & volcanic orbs
            bulletAnimations.put("bullet_fire_orb", sliceBulletCells(fireSheet, 0.075f, Animation.PlayMode.LOOP, 14, 12, 15, 12, 16, 12, 17, 12));
            bulletAnimations.put("bullet_fire_star", sliceBulletCells(fireSheet, 0.065f, Animation.PlayMode.LOOP, 19, 7, 20, 7, 21, 7, 22, 7));
            bulletAnimations.put("bullet_fire_streak", sliceBulletCells(fireSheet, 0.055f, Animation.PlayMode.LOOP, 24, 0, 25, 0, 26, 0, 27, 0, 28, 0));
            bulletAnimations.put("bullet_fire_ring", sliceBulletCells(fireSheet, 0.08f, Animation.PlayMode.LOOP_PINGPONG, 15, 6, 16, 5, 24, 8));
            bulletAnimations.put("bullet_fire_vortex", sliceBulletCells(fireSheet, 0.07f, Animation.PlayMode.LOOP, 30, 0, 31, 0, 32, 0, 33, 0, 34, 0, 35, 0));
        }
    }

    private Texture loadNearestTexture(String key, String path) {
        FileHandle fh = Gdx.files.internal(path);
        if (!fh.exists()) return null;
        Texture tex = new Texture(fh);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.put(key, tex);
        return tex;
    }

    private Animation<TextureRegion> sliceBulletCells(
        Texture sheet,
        float frameDuration,
        Animation.PlayMode playMode,
        int... colRowPairs
    ) {
        int count = colRowPairs.length / 2;
        TextureRegion[] frames = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            int col = colRowPairs[i * 2];
            int row = colRowPairs[i * 2 + 1];
            frames[i] = new TextureRegion(sheet, col * 16, row * 16, 16, 16);
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        return anim;
    }

    private void loadPlayerSpriteAsset(
        String key,
        String aliasKey,
        String folderPath,
        String preferredFilePath,
        int explicitFrameWidth,
        int maxFrames,
        float frameDuration,
        Animation.PlayMode playMode
    ) {
        if (!canLoadTextures()) return;

        FileHandle singleFile = (preferredFilePath != null) ? Gdx.files.internal(preferredFilePath) : null;
        if (singleFile != null && singleFile.exists()) {
            Texture sheet = loadRefinedPlayerSheetTexture(singleFile, explicitFrameWidth);
            textures.put(key + "_sheet", sheet);
            Animation<TextureRegion> anim = sliceHorizontalSheet(sheet, explicitFrameWidth, maxFrames, frameDuration, playMode);
            if (anim != null) {
                registerSpriteAnimation(playerAnimations, key, aliasKey, anim);
            }
            return;
        }
        loadSpriteAsset(playerAnimations, key, aliasKey, folderPath, preferredFilePath,
            explicitFrameWidth, maxFrames, frameDuration, playMode, false);
    }

    /**
     * Load-time programmatic Pixmap refinement for pixel-art player sprite sheets:
     * 1) Clean alpha cutoff (no hazy semi-transparent fringe pixels),
     * 2) Unified deep-ink outline tone (#12141e) + subtle contrast/highlight crispness
     *    so the character pops against warm amber/emerald cave backgrounds,
     * 3) Frame-bounded 1px cardinal outline around opaque non-outline silhouette edges
     *    (closes un-outlined head/hair/face tops without double-thickening existing borders),
     * 4) Strict Nearest-neighbor filtering.
     */
    private Texture loadRefinedPlayerSheetTexture(FileHandle file, int explicitFrameWidth) {
        Pixmap src = new Pixmap(file);
        int w = src.getWidth();
        int h = src.getHeight();
        int cellW = (explicitFrameWidth > 0 && w >= explicitFrameWidth && w % explicitFrameWidth == 0)
            ? explicitFrameWidth
            : (h > 0 && w > h && w % h == 0 ? h : Math.max(1, w));

        final int outlineInk = Color.rgba8888(Color.valueOf("12141e"));
        int[] pixels = new int[w * h];
        boolean[] isFillPixel = new boolean[w * h];

        Pixmap dst = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        try {
            dst.setBlending(Pixmap.Blending.None);
            dst.setColor(0, 0, 0, 0);
            dst.fill();

            // Pass 1: clean alpha cutoff + subtle crisp contrast lift + unified dark outline ink
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int a = rgba & 0xFF;
                    int idx = py * w + px;
                    if (a < 128) {
                        pixels[idx] = 0;
                        continue;
                    }
                    int r = (rgba >>> 24) & 0xFF;
                    int g = (rgba >>> 16) & 0xFF;
                    int b = (rgba >>> 8) & 0xFF;
                    int lum = (r * 77 + g * 150 + b * 29) >> 8;

                    if (r < 34 && g < 34 && b < 38) {
                        pixels[idx] = outlineInk;
                        isFillPixel[idx] = false;
                    } else {
                        // Gentle contrast & highlight crispness preserving the original pixel palette
                        int nr = clampByte(Math.round((r - 118) * 1.09f + 122));
                        int ng = clampByte(Math.round((g - 118) * 1.09f + 122));
                        int nb = clampByte(Math.round((b - 118) * 1.09f + 124));
                        pixels[idx] = (nr << 24) | (ng << 16) | (nb << 8) | 0xFF;
                        isFillPixel[idx] = lum > 36;
                    }
                }
            }

            // Pass 2: frame-bounded 4-connected cardinal 1px outline around un-outlined fill pixels
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int idx = py * w + px;
                    if (pixels[idx] != 0) {
                        dst.drawPixel(px, py, pixels[idx]);
                        continue;
                    }
                    int cellStart = (px / cellW) * cellW;
                    int cellEnd = Math.min(w - 1, cellStart + cellW - 1);
                    boolean touchesFill =
                        (px > cellStart && isFillPixel[py * w + (px - 1)])
                            || (px < cellEnd && isFillPixel[py * w + (px + 1)])
                            || (py > 0 && isFillPixel[(py - 1) * w + px])
                            || (py + 1 < h && isFillPixel[(py + 1) * w + px]);
                    if (touchesFill) {
                        dst.drawPixel(px, py, outlineInk);
                    }
                }
            }

            Texture tex = new Texture(dst);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        } finally {
            dst.dispose();
            src.dispose();
        }
    }

    private static int clampByte(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /**
     * Programmatic 16x16 pixel-art explorer fallback texture (Nearest-filtered, headless-safe)
     * used only if player1/ sprite sheets are unavailable.
     */
    public Texture getProceduralPlayerFallbackTexture() {
        if (proceduralPlayerFallback != null) {
            return proceduralPlayerFallback;
        }
        if (!canLoadTextures()) {
            return null;
        }
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        int ink = Color.rgba8888(Color.valueOf("12141e"));
        int hair = Color.rgba8888(Color.valueOf("d8e6f2"));
        int skin = Color.rgba8888(Color.valueOf("f0be8c"));
        int coat = Color.rgba8888(Color.valueOf("3b4c80"));
        int coatLight = Color.rgba8888(Color.valueOf("576ca8"));
        int pants = Color.rgba8888(Color.valueOf("663c28"));
        int boot = Color.rgba8888(Color.valueOf("382118"));

        String[] art = {
            "......OOOO......",
            ".....OHHHHO.....",
            ".....OSSSSO.....",
            ".....OSSOSO.....",
            ".....OSSSSO.....",
            "....OOCCCCOO....",
            "...OOCLLCCCOO...",
            "...OOCLLCCCOO...",
            "...OSCCCCCCSO...",
            "....OCCCCCCOO...",
            "....OPPPPPPO....",
            "....OPPOPPPO....",
            "....OPPOPPPO....",
            "....OBBOBBBO....",
            "....OBBOBBBO....",
            "....OOOOOOOO...."
        };
        for (int y = 0; y < 16; y++) {
            String row = art[y];
            for (int x = 0; x < 16; x++) {
                int col = switch (row.charAt(x)) {
                    case 'O' -> ink;
                    case 'H' -> hair;
                    case 'S' -> skin;
                    case 'C' -> coat;
                    case 'L' -> coatLight;
                    case 'P' -> pants;
                    case 'B' -> boot;
                    default -> 0;
                };
                if (col != 0) {
                    pm.drawPixel(x, y, col);
                }
            }
        }
        proceduralPlayerFallback = new Texture(pm);
        proceduralPlayerFallback.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return proceduralPlayerFallback;
    }

    private void loadSpriteAsset(
        Map<String, Animation<TextureRegion>> targetMap,
        String key,
        String aliasKey,
        String folderPath,
        String preferredFilePath,
        int explicitFrameWidth,
        int maxFrames,
        float frameDuration,
        Animation.PlayMode playMode,
        boolean generateWhiteSilhouette
    ) {
        if (!canLoadTextures()) return;

        FileHandle singleFile = (preferredFilePath != null) ? Gdx.files.internal(preferredFilePath) : null;
        if (singleFile != null && singleFile.exists()) {
            loadAnimationFromSingleFile(
                targetMap, key, aliasKey, singleFile, explicitFrameWidth, maxFrames,
                frameDuration, playMode, generateWhiteSilhouette
            );
            return;
        }

        if (folderPath == null) return;
        FileHandle dir = Gdx.files.internal(folderPath);
        if (!dir.exists() || !dir.isDirectory()) return;

        List<FileHandle> pngFiles = new ArrayList<>();
        for (FileHandle child : dir.list()) {
            if (!child.isDirectory() && child.name().toLowerCase().endsWith(".png")) {
                pngFiles.add(child);
            }
        }
        if (pngFiles.isEmpty()) return;
        pngFiles.sort((f1, f2) -> compareNatural(f1.name(), f2.name()));

        if (pngFiles.size() == 1) {
            loadAnimationFromSingleFile(
                targetMap, key, aliasKey, pngFiles.get(0), explicitFrameWidth, maxFrames,
                frameDuration, playMode, generateWhiteSilhouette
            );
            return;
        }

        TextureRegion[] frames = new TextureRegion[pngFiles.size()];
        TextureRegion[] whiteFrames = generateWhiteSilhouette ? new TextureRegion[pngFiles.size()] : null;
        for (int i = 0; i < pngFiles.size(); i++) {
            FileHandle fh = pngFiles.get(i);
            Texture tex = new Texture(fh);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(key + "_frame_" + i, tex);
            frames[i] = new TextureRegion(tex);
            if (generateWhiteSilhouette) {
                Texture wTex = createWhiteSilhouetteTexture(fh);
                textures.put(key + "_white_frame_" + i, wTex);
                whiteFrames[i] = new TextureRegion(wTex);
            }
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        registerSpriteAnimation(targetMap, key, aliasKey, anim);

        if (generateWhiteSilhouette && whiteFrames != null) {
            Animation<TextureRegion> whiteAnim = new Animation<>(frameDuration, whiteFrames);
            whiteAnim.setPlayMode(playMode);
            targetMap.put(key + "_white", whiteAnim);
        }
    }

    private void loadAnimationFromSingleFile(
        Map<String, Animation<TextureRegion>> targetMap,
        String key,
        String aliasKey,
        FileHandle file,
        int explicitFrameWidth,
        int maxFrames,
        float frameDuration,
        Animation.PlayMode playMode,
        boolean generateWhiteSilhouette
    ) {
        Texture sheet = new Texture(file);
        sheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.put(key + "_sheet", sheet);

        Animation<TextureRegion> anim = sliceHorizontalSheet(sheet, explicitFrameWidth, maxFrames, frameDuration, playMode);
        if (anim != null) {
            registerSpriteAnimation(targetMap, key, aliasKey, anim);
        }

        if (generateWhiteSilhouette) {
            Texture whiteSheet = createWhiteSilhouetteTexture(file);
            textures.put(key + "_white_sheet", whiteSheet);
            Animation<TextureRegion> whiteAnim = sliceHorizontalSheet(whiteSheet, explicitFrameWidth, maxFrames, frameDuration, playMode);
            if (whiteAnim != null) {
                targetMap.put(key + "_white", whiteAnim);
            }
        }
    }

    private void registerSpriteAnimation(
        Map<String, Animation<TextureRegion>> targetMap,
        String key,
        String aliasKey,
        Animation<TextureRegion> anim
    ) {
        targetMap.put(key, anim);
        animations.put(key, anim);
        if (aliasKey != null && !aliasKey.isEmpty()) {
            animations.put(aliasKey, anim);
        }
    }

    private Animation<TextureRegion> sliceHorizontalSheet(
        Texture sheet,
        int explicitFrameWidth,
        int maxFrames,
        float frameDuration,
        Animation.PlayMode playMode
    ) {
        int w = sheet.getWidth();
        int h = sheet.getHeight();
        int frameW;
        if (explicitFrameWidth > 0 && w >= explicitFrameWidth && w % explicitFrameWidth == 0) {
            frameW = explicitFrameWidth;
        } else if (h > 0 && w > h && w % h == 0) {
            frameW = h;
        } else {
            frameW = Math.max(1, w);
        }
        int cols = Math.max(1, w / frameW);
        int count = (maxFrames > 0) ? Math.min(cols, maxFrames) : cols;
        TextureRegion[][] split = TextureRegion.split(sheet, frameW, Math.max(1, h));
        if (split.length == 0 || split[0].length == 0) {
            return null;
        }
        TextureRegion[] frames = new TextureRegion[Math.min(count, split[0].length)];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = split[0][i];
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        return anim;
    }

    private Animation<TextureRegion> sliceHorizontalSheetRange(
        Texture sheet,
        int explicitFrameWidth,
        int startFrame,
        int endFrameInclusive,
        float frameDuration,
        Animation.PlayMode playMode
    ) {
        int w = sheet.getWidth();
        int h = sheet.getHeight();
        int frameW = (explicitFrameWidth > 0 && w >= explicitFrameWidth && w % explicitFrameWidth == 0)
            ? explicitFrameWidth
            : Math.max(1, h);
        TextureRegion[][] split = TextureRegion.split(sheet, frameW, Math.max(1, h));
        if (split.length == 0 || split[0].length == 0) {
            return null;
        }
        int total = split[0].length;
        int safeStart = Math.max(0, Math.min(startFrame, total - 1));
        int safeEnd = Math.max(safeStart, Math.min(endFrameInclusive, total - 1));
        TextureRegion[] frames = new TextureRegion[(safeEnd - safeStart) + 1];
        for (int i = safeStart; i <= safeEnd; i++) {
            frames[i - safeStart] = split[0][i];
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        return anim;
    }

    private Texture loadTealKeyedTexture(FileHandle file) {
        Pixmap src = new Pixmap(file);
        Pixmap clean = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        try {
            clean.setBlending(Pixmap.Blending.None);
            int w = src.getWidth();
            int h = src.getHeight();
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int r = (rgba >>> 24) & 0xFF;
                    int g = (rgba >>> 16) & 0xFF;
                    int b = (rgba >>> 8) & 0xFF;
                    int a = rgba & 0xFF;
                    if (a > 0 && !(r == 0 && g == 128 && b == 128)) {
                        clean.drawPixel(px, py, rgba);
                    }
                }
            }
            Texture tex = new Texture(clean);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        } finally {
            clean.dispose();
            src.dispose();
        }
    }

    private Texture createCrystalBlueTexture(FileHandle file) {
        Pixmap src = new Pixmap(file);
        Pixmap dst = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        try {
            dst.setBlending(Pixmap.Blending.None);
            int w = src.getWidth();
            int h = src.getHeight();
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int r = (rgba >>> 24) & 0xFF;
                    int g = (rgba >>> 16) & 0xFF;
                    int b = (rgba >>> 8) & 0xFF;
                    int a = rgba & 0xFF;
                    if (a == 0) continue;
                    // Shift warm red strawberry flesh to crystalline cyan-blue while preserving wings & leaf accents
                    if (r > g + 24 && r > b + 24) {
                        int nr = Math.min(255, b + 24);
                        int ng = Math.min(255, Math.round(r * 0.88f));
                        int nb = Math.min(255, Math.max(r, Math.round(r * 1.12f)));
                        dst.drawPixel(px, py, (nr << 24) | (ng << 16) | (nb << 8) | a);
                    } else {
                        dst.drawPixel(px, py, rgba);
                    }
                }
            }
            Texture tex = new Texture(dst);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        } finally {
            dst.dispose();
            src.dispose();
        }
    }

    private Texture[] loadTransparentBombAndWhiteTextures(FileHandle file) {
        Pixmap src = new Pixmap(file);
        Pixmap clean = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        Pixmap white = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        try {
            clean.setBlending(Pixmap.Blending.None);
            white.setBlending(Pixmap.Blending.None);
            int w = src.getWidth();
            int h = src.getHeight();
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int r = (rgba >>> 24) & 0xFF;
                    int g = (rgba >>> 16) & 0xFF;
                    int b = (rgba >>> 8) & 0xFF;
                    int a = rgba & 0xFF;
                    if (a == 0) continue;
                    boolean isGrayBackdrop = Math.abs(r - g) <= 12 && Math.abs(g - b) <= 12 && r >= 90 && r <= 170;
                    boolean isOuterDarkFrame = r <= 24 && g <= 24 && b <= 24;
                    if (!isGrayBackdrop && !isOuterDarkFrame) {
                        clean.drawPixel(px, py, rgba);
                        white.drawPixel(px, py, 0xFFFFFF00 | a);
                    }
                }
            }
            Texture colorTex = new Texture(clean);
            colorTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            Texture whiteTex = new Texture(white);
            whiteTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return new Texture[] { colorTex, whiteTex };
        } finally {
            white.dispose();
            clean.dispose();
            src.dispose();
        }
    }

    private Texture createWhiteSilhouetteTexture(FileHandle file) {
        Pixmap src = new Pixmap(file);
        Pixmap whitePix = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        try {
            whitePix.setBlending(Pixmap.Blending.None);
            int w = src.getWidth();
            int h = src.getHeight();
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int alpha = rgba & 0xFF;
                    if (alpha > 0) {
                        whitePix.drawPixel(px, py, 0xFFFFFF00 | alpha);
                    }
                }
            }
            Texture tex = new Texture(whitePix);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        } finally {
            whitePix.dispose();
            src.dispose();
        }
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

    public boolean hasSwordSwingSprites() {
        if (!spritesLoaded) {
            loadPlayerSprites();
        }
        return playerAnimations.containsKey("sword_swing_1") || playerAnimations.containsKey("sword_swing_2");
    }

    private void loadPlayerSwordSwingSprites() {
        if (!canLoadTextures()) return;

        FileHandle swing1 = Gdx.files.internal("player1/sword swing/weapons_new2_sword_swing1.png");
        FileHandle swing2 = Gdx.files.internal("player1/sword swing/weapons_new2_sword_swing2.png");
        if (swing1.exists() && swing2.exists()) {
            registerSwordSwingSheet("sword_swing_1", swing1);
            registerSwordSwingSheet("sword_swing_2", swing2);
            return;
        }

        FileHandle dir = Gdx.files.internal("player1/sword swing");
        if (!dir.exists() || !dir.isDirectory()) return;

        List<FileHandle> files = new ArrayList<>();
        for (FileHandle child : dir.list()) {
            if (!child.isDirectory() && child.name().toLowerCase().endsWith(".png")) {
                files.add(child);
            }
        }
        if (files.isEmpty()) return;
        files.sort((f1, f2) -> compareNatural(f1.name(), f2.name()));
        for (int i = 0; i < Math.min(2, files.size()); i++) {
            registerSwordSwingSheet("sword_swing_" + (i + 1), files.get(i));
        }
    }

    private void registerSwordSwingSheet(String key, FileHandle file) {
        Texture tex = new Texture(file);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.put(key + "_sheet", tex);
        Animation<TextureRegion> anim = sliceHorizontalSheetRange(
            tex,
            SWORD_SWING_FRAME_WIDTH,
            SWORD_SWING_START_FRAME,
            SWORD_SWING_END_FRAME,
            0.028f,
            Animation.PlayMode.NORMAL
        );
        if (anim != null) {
            registerSpriteAnimation(playerAnimations, key, null, anim);
        }
    }

    public Animation<TextureRegion> getBossAnimation(String key) {
        if (!bossSpritesLoaded) {
            loadBossSprites();
        }
        return bossAnimations.get(key);
    }

    public boolean hasBossSprites() {
        if (!bossSpritesLoaded) {
            loadBossSprites();
        }
        return !bossAnimations.isEmpty();
    }

    /**
     * Loads the Stage 1 Wave Mantis boss sprite sheets from {@code boss tutorial/}
     * and harmonizes the carapace palette to Stage 1's Lush Caves emerald-jade theme.
     * Strictly headless-safe when {@code Gdx.graphics == null || Gdx.files == null}.
     */
    public void loadMantisBossSprites() {
        if (mantisSpritesLoaded || !canLoadTextures()) return;

        FileHandle bodyFile = Gdx.files.internal("boss tutorial/bodywalk.png");
        if (bodyFile.exists()) {
            Texture bodyTex = loadLushMantisTexture(bodyFile);
            textures.put("mantis_bodywalk_sheet", bodyTex);
            mantisBodyWalkAnimation = sliceHorizontalSheet(bodyTex, 150, 3, 0.11f, Animation.PlayMode.LOOP);
        }

        FileHandle headFile = Gdx.files.internal("boss tutorial/bosstutorhead.png");
        if (headFile.exists()) {
            Texture headTex = loadLushMantisTexture(headFile);
            textures.put("mantis_head_sheet", headTex);
            mantisHeadAnimation = sliceHorizontalSheet(headTex, 150, 3, 0.14f, Animation.PlayMode.NORMAL);
        }

        FileHandle tailAttackFile = Gdx.files.internal("boss tutorial/tailattack.png");
        if (tailAttackFile.exists()) {
            Texture tailAttackTex = loadLushMantisTexture(tailAttackFile);
            textures.put("mantis_tailattack_sheet", tailAttackTex);
            mantisTailAttackAnimation = sliceHorizontalSheet(tailAttackTex, 150, 5, 0.08f, Animation.PlayMode.LOOP);
        }

        FileHandle tailSilentFile = Gdx.files.internal("boss tutorial/tailsilent.png");
        if (tailSilentFile.exists()) {
            Texture tailSilentTex = loadLushMantisTexture(tailSilentFile);
            textures.put("mantis_tailsilent", tailSilentTex);
            mantisTailSilentRegion = new TextureRegion(tailSilentTex);
        }

        mantisSpritesLoaded = true;
    }

    /**
     * Remaps warm crimson carapace pixels of {@code boss tutorial/} sheets into a
     * Stage 1 Lush Caves emerald-jade-teal palette while preserving dark outlines,
     * black facial shadow, and white eyes/teeth.
     */
    private Texture loadLushMantisTexture(FileHandle file) {
        Pixmap src = new Pixmap(file);
        Pixmap dst = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
        try {
            dst.setBlending(Pixmap.Blending.None);
            int w = src.getWidth();
            int h = src.getHeight();
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int rgba = src.getPixel(px, py);
                    int r = (rgba >>> 24) & 0xFF;
                    int g = (rgba >>> 16) & 0xFF;
                    int b = (rgba >>> 8) & 0xFF;
                    int a = rgba & 0xFF;
                    if (a < 24) continue;
                    if (r > g + 20 && r > b + 20) {
                        int nr = clampByte(Math.round(b * 0.72f + r * 0.14f));
                        int ng = clampByte(Math.round(r * 0.88f + g * 0.18f));
                        int nb = clampByte(Math.round(r * 0.62f + b * 0.35f));
                        dst.drawPixel(px, py, (nr << 24) | (ng << 16) | (nb << 8) | 0xFF);
                    } else {
                        dst.drawPixel(px, py, (r << 24) | (g << 16) | (b << 8) | 0xFF);
                    }
                }
            }
            Texture tex = new Texture(dst);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        } finally {
            dst.dispose();
            src.dispose();
        }
    }

    public Animation<TextureRegion> getMantisBodyWalkAnim() {
        if (!mantisSpritesLoaded) {
            loadMantisBossSprites();
        }
        return mantisBodyWalkAnimation;
    }

    public Animation<TextureRegion> getMantisHeadAnim() {
        if (!mantisSpritesLoaded) {
            loadMantisBossSprites();
        }
        return mantisHeadAnimation;
    }

    public TextureRegion getMantisHeadRegion() {
        Animation<TextureRegion> anim = getMantisHeadAnim();
        return (anim != null) ? anim.getKeyFrame(0f, false) : null;
    }

    public Animation<TextureRegion> getMantisTailAttackAnim() {
        if (!mantisSpritesLoaded) {
            loadMantisBossSprites();
        }
        return mantisTailAttackAnimation;
    }

    public TextureRegion getMantisTailSilentRegion() {
        if (!mantisSpritesLoaded) {
            loadMantisBossSprites();
        }
        return mantisTailSilentRegion;
    }

    public TextureRegion getStageBackground(int stageNumber) {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        if (stageNumber >= 3) return textureRegions.get("bg_stage3");
        if (stageNumber == 2) return textureRegions.get("bg_stage2");
        return textureRegions.get("bg_stage1");
    }

    public TileSetSlice getCrystalTileSet() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return crystalTileSet;
    }

    public TileSetSlice getPoolEdgesTileSet() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return poolEdgesTileSet;
    }

    public TileSetSlice getWoodStoneEdgesTileSet() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return woodStoneEdgesTileSet;
    }

    public TileSetSlice getVolcanicTileSet() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return volcanicTileSet;
    }

    public TileSetSlice getLushTileSet() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return lushTileSet;
    }

    public boolean hasEnvironmentTiles() {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        return crystalTileSet != null;
    }

    public TextureRegion[] getSpikeRegions(SpikeHazard.Orientation orientation) {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        SpikeHazard.Orientation resolved = orientation != null ? orientation : SpikeHazard.Orientation.UP;
        return crystalSpikeRegions.get(resolved);
    }

    public TextureRegion[] getLushSpikeRegions(SpikeHazard.Orientation orientation) {
        if (!environmentLoaded) {
            loadEnvironmentAssets();
        }
        SpikeHazard.Orientation resolved = orientation != null ? orientation : SpikeHazard.Orientation.UP;
        return cliffSpikeRegions.get(resolved);
    }

    public Animation<TextureRegion> getItemAnimation(String key) {
        if (!itemSpritesLoaded) {
            loadItemSprites();
        }
        return itemAnimations.get(key);
    }

    public TextureRegion getItemRegion(String key) {
        if (!itemSpritesLoaded) {
            loadItemSprites();
        }
        return itemRegions.get(key);
    }

    public Animation<TextureRegion> getBulletAnimation(String key) {
        if (!bulletSpritesLoaded) {
            loadBulletSprites();
        }
        return bulletAnimations.get(key);
    }

    public boolean hasBulletSprites() {
        if (!bulletSpritesLoaded) {
            loadBulletSprites();
        }
        return !bulletAnimations.isEmpty();
    }

    private void loadInteractableSprites() {
        if (interactablesLoaded || !canLoadTextures()) {
            return;
        }
        interactablesLoaded = true;

        // 1. Destructible Objects Sprite Sheet.png -> barrel damage states & shatter frames (avoid (63,63) corner dot)
        FileHandle barrelFile = Gdx.files.internal("interactables/Destructible Objects Sprite Sheet.png");
        if (barrelFile.exists()) {
            Texture barrelTex = new Texture(barrelFile);
            barrelTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("interactables_destructibles", barrelTex);

            barrelDamageRegions = new TextureRegion[] {
                new TextureRegion(barrelTex, 24, 26, 19, 21),
                new TextureRegion(barrelTex, 64 + 23, 28, 21, 19),
                new TextureRegion(barrelTex, 128 + 24, 24, 19, 23)
            };

            TextureRegion[] breakFrames = new TextureRegion[4];
            for (int i = 0; i < 4; i++) {
                int cellX = (3 + i) * BARREL_CELL_SIZE;
                breakFrames[i] = new TextureRegion(barrelTex, cellX + 4, BARREL_CELL_SIZE + 6, 59, 50);
            }
            barrelBreakAnimation = new Animation<>(0.065f, breakFrames);
            barrelBreakAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        }

        // 2. rocks.png (72x48 -> 3x2 grid of 24x24 cells) -> 6 tight-bounded rock variants
        FileHandle rocksFile = Gdx.files.internal("interactables/rocks.png");
        if (rocksFile.exists()) {
            Texture rocksTex = new Texture(rocksFile);
            rocksTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("interactables_rocks", rocksTex);

            rockRegions = new TextureRegion[] {
                new TextureRegion(rocksTex, 3, 4, 18, 17),
                new TextureRegion(rocksTex, 27, 4, 21, 16),
                new TextureRegion(rocksTex, 53, 4, 15, 17),
                new TextureRegion(rocksTex, 2, 28, 22, 16),
                new TextureRegion(rocksTex, 26, 28, 21, 17),
                new TextureRegion(rocksTex, 50, 24, 22, 20)
            };
        }

        // 3. Stalactite.png -> stitch Row 0 (top 32x32) directly over Row 1 (tip 32x32) to bridge 4px row gap
        FileHandle stalFile = Gdx.files.internal("interactables/Stalactite.png");
        if (stalFile.exists()) {
            int[] stoneCols = {3, 4, 5, 27, 28, 29};
            int[] stoneHeights = {56, 64, 48, 56, 64, 48};
            int[] volcanicCols = {18, 19, 20};
            int[] volcanicHeights = {60, 60, 64};
            int[] crystalCols = {0, 1, 2, 33, 34, 35};
            int[] crystalHeights = {56, 64, 60, 56, 64, 60};
            int totalSlots = stoneCols.length + volcanicCols.length + crystalCols.length;

            Pixmap src = new Pixmap(stalFile);
            Pixmap stitched = new Pixmap(totalSlots * STALACTITE_CELL_SIZE, STALACTITE_CELL_SIZE * 2, Pixmap.Format.RGBA8888);
            stitched.setBlending(Pixmap.Blending.None);
            try {
                int slot = 0;
                for (int col : stoneCols) {
                    copyStalactiteColumn(src, stitched, col, slot++);
                }
                for (int col : volcanicCols) {
                    copyStalactiteColumn(src, stitched, col, slot++);
                }
                for (int col : crystalCols) {
                    copyStalactiteColumn(src, stitched, col, slot++);
                }

                Texture stitchedTex = new Texture(stitched);
                stitchedTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                textures.put("interactables_stalactites", stitchedTex);

                int idx = 0;
                stoneStalactiteRegions = new TextureRegion[stoneCols.length];
                for (int i = 0; i < stoneCols.length; i++) {
                    stoneStalactiteRegions[i] = new TextureRegion(
                        stitchedTex, idx * STALACTITE_CELL_SIZE, 0, STALACTITE_CELL_SIZE, stoneHeights[i]
                    );
                    idx++;
                }

                volcanicStalactiteRegions = new TextureRegion[volcanicCols.length];
                for (int i = 0; i < volcanicCols.length; i++) {
                    volcanicStalactiteRegions[i] = new TextureRegion(
                        stitchedTex, idx * STALACTITE_CELL_SIZE, 0, STALACTITE_CELL_SIZE, volcanicHeights[i]
                    );
                    idx++;
                }

                crystalStalactiteRegions = new TextureRegion[crystalCols.length];
                for (int i = 0; i < crystalCols.length; i++) {
                    crystalStalactiteRegions[i] = new TextureRegion(
                        stitchedTex, idx * STALACTITE_CELL_SIZE, 0, STALACTITE_CELL_SIZE, crystalHeights[i]
                    );
                    idx++;
                }
            } finally {
                src.dispose();
                stitched.dispose();
            }
        }

        // 4. Acid VFX 01 - 02 (falling blob + landing splash + looping bubbling acid puddle)
        loadAcidSprites();

        // 5. Pixel purple gem.png (224x32 = 7 horizontal 32x32 spinning crystal frames)
        FileHandle gemFile = Gdx.files.internal("misc/Pixel purple gem.png");
        if (gemFile.exists()) {
            Texture gemTex = loadNearestTexture("interactables_purple_gem", "misc/Pixel purple gem.png");
            if (gemTex != null && gemTex.getWidth() >= PURPLE_GEM_FRAME_SIZE && gemTex.getHeight() >= PURPLE_GEM_FRAME_SIZE) {
                int cols = Math.min(PURPLE_GEM_FRAME_COUNT, gemTex.getWidth() / PURPLE_GEM_FRAME_SIZE);
                TextureRegion[] gemFrames = new TextureRegion[cols];
                for (int i = 0; i < cols; i++) {
                    gemFrames[i] = new TextureRegion(gemTex, i * PURPLE_GEM_FRAME_SIZE, 0, PURPLE_GEM_FRAME_SIZE, PURPLE_GEM_FRAME_SIZE);
                }
                purpleGemAnimation = new Animation<>(0.095f, gemFrames);
                purpleGemAnimation.setPlayMode(Animation.PlayMode.LOOP);
            }
        }
    }

    private void loadAcidSprites() {
        // Acid VFX 1: packed horizontal strip (512x32 = 16 frames of 32x32: 0..9 falling blob, 10..14 splash, 15 empty)
        FileHandle acid1File = Gdx.files.internal("interactables/Acid VFX 01 - 02/Acid VFX 1/Acid VFX 01.png");
        if (acid1File.exists()) {
            Texture acid1Tex = new Texture(acid1File);
            acid1Tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("interactables_acid1", acid1Tex);

            int totalCols = acid1Tex.getWidth() / ACID1_FRAME_SIZE;
            if (totalCols >= 10) {
                TextureRegion[] blobFrames = new TextureRegion[10];
                for (int i = 0; i < 10; i++) {
                    // Tightly crop the 20x20 core blob inside the 32x32 cell
                    blobFrames[i] = new TextureRegion(acid1Tex, i * ACID1_FRAME_SIZE + 6, 6, 20, 20);
                }
                acidBlobAnimation = new Animation<>(0.075f, blobFrames);
                acidBlobAnimation.setPlayMode(Animation.PlayMode.LOOP);
            }
            if (totalCols >= 15) {
                TextureRegion[] splashFrames = new TextureRegion[5];
                for (int i = 0; i < 5; i++) {
                    splashFrames[i] = new TextureRegion(acid1Tex, (10 + i) * ACID1_FRAME_SIZE, 0, ACID1_FRAME_SIZE, ACID1_FRAME_SIZE);
                }
                acidSplashAnimation = new Animation<>(0.055f, splashFrames);
                acidSplashAnimation.setPlayMode(Animation.PlayMode.NORMAL);
            }
        } else {
            loadAcid1SeparatedFallback();
        }

        // Acid VFX 2: packed vertical strips (56x384 = 12 loop frames; 56x192 = 5 non-empty fade frames)
        FileHandle acid2LoopFile = Gdx.files.internal("interactables/Acid VFX 01 - 02/Acid VFX 2/Acid VFX 02Repeatable.png");
        if (acid2LoopFile.exists()) {
            Texture acid2LoopTex = new Texture(acid2LoopFile);
            acid2LoopTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("interactables_acid2_loop", acid2LoopTex);

            int rows = Math.max(1, acid2LoopTex.getHeight() / ACID2_FRAME_HEIGHT);
            TextureRegion[] loopFrames = new TextureRegion[rows];
            for (int r = 0; r < rows; r++) {
                // Crop vertical padding so the liquid base sits flush on the surface with zero gap
                loopFrames[r] = new TextureRegion(acid2LoopTex, 0, r * ACID2_FRAME_HEIGHT + 5, ACID2_FRAME_WIDTH, 20);
            }
            acidPuddleAnimation = new Animation<>(0.070f, loopFrames);
            acidPuddleAnimation.setPlayMode(Animation.PlayMode.LOOP);
        } else {
            acidPuddleAnimation = loadAcid2SeparatedFallback("Repeatable", "interactables_acid2_loop_sep", 0.070f, Animation.PlayMode.LOOP, 12);
        }

        FileHandle acid2EndFile = Gdx.files.internal("interactables/Acid VFX 01 - 02/Acid VFX 2/Acid VFX 02Ending.png");
        if (acid2EndFile.exists()) {
            Texture acid2EndTex = new Texture(acid2EndFile);
            acid2EndTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put("interactables_acid2_end", acid2EndTex);

            int rows = Math.min(5, Math.max(1, acid2EndTex.getHeight() / ACID2_FRAME_HEIGHT));
            TextureRegion[] endFrames = new TextureRegion[rows];
            for (int r = 0; r < rows; r++) {
                endFrames[r] = new TextureRegion(acid2EndTex, 0, r * ACID2_FRAME_HEIGHT + 5, ACID2_FRAME_WIDTH, 20);
            }
            acidPuddleEndAnimation = new Animation<>(0.065f, endFrames);
            acidPuddleEndAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        } else {
            acidPuddleEndAnimation = loadAcid2SeparatedFallback("Ending", "interactables_acid2_end_sep", 0.065f, Animation.PlayMode.NORMAL, 5);
        }
    }

    private void loadAcid1SeparatedFallback() {
        FileHandle sepDir = Gdx.files.internal("interactables/Acid VFX 01 - 02/Acid VFX 1/Separated Frames");
        if (!sepDir.exists() || !sepDir.isDirectory()) return;

        List<FileHandle> repFiles = new ArrayList<>();
        List<FileHandle> hitFiles = new ArrayList<>();
        for (FileHandle child : sepDir.list()) {
            String name = child.name();
            if (!child.isDirectory() && name.toLowerCase().endsWith(".png")) {
                if (name.contains("Repeatable")) {
                    repFiles.add(child);
                } else if (name.contains("Hit")) {
                    hitFiles.add(child);
                }
            }
        }
        repFiles.sort((a, b) -> compareNatural(a.name(), b.name()));
        hitFiles.sort((a, b) -> compareNatural(a.name(), b.name()));

        if (!repFiles.isEmpty()) {
            TextureRegion[] frames = new TextureRegion[repFiles.size()];
            for (int i = 0; i < repFiles.size(); i++) {
                Texture tex = new Texture(repFiles.get(i));
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                textures.put("interactables_acid1_rep_" + i, tex);
                frames[i] = new TextureRegion(tex, 6, 6, 20, 20);
            }
            acidBlobAnimation = new Animation<>(0.075f, frames);
            acidBlobAnimation.setPlayMode(Animation.PlayMode.LOOP);
        }
        if (!hitFiles.isEmpty()) {
            int count = Math.min(5, hitFiles.size());
            TextureRegion[] frames = new TextureRegion[count];
            for (int i = 0; i < count; i++) {
                Texture tex = new Texture(hitFiles.get(i));
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                textures.put("interactables_acid1_hit_" + i, tex);
                frames[i] = new TextureRegion(tex);
            }
            acidSplashAnimation = new Animation<>(0.055f, frames);
            acidSplashAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        }
    }

    private Animation<TextureRegion> loadAcid2SeparatedFallback(
        String token,
        String texKeyPrefix,
        float frameDuration,
        Animation.PlayMode playMode,
        int maxCount
    ) {
        FileHandle sepDir = Gdx.files.internal("interactables/Acid VFX 01 - 02/Acid VFX 2/Separated Frames");
        if (!sepDir.exists() || !sepDir.isDirectory()) return null;

        List<FileHandle> files = new ArrayList<>();
        for (FileHandle child : sepDir.list()) {
            String name = child.name();
            if (!child.isDirectory() && name.toLowerCase().endsWith(".png") && name.contains(token)) {
                files.add(child);
            }
        }
        if (files.isEmpty()) return null;
        files.sort((a, b) -> compareNatural(a.name(), b.name()));
        int count = Math.min(maxCount, files.size());
        TextureRegion[] frames = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            Texture tex = new Texture(files.get(i));
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(texKeyPrefix + "_" + i, tex);
            frames[i] = new TextureRegion(tex, 0, 5, Math.min(ACID2_FRAME_WIDTH, tex.getWidth()), Math.min(20, tex.getHeight() - 5));
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(playMode);
        return anim;
    }

    private static void copyStalactiteColumn(Pixmap src, Pixmap dst, int srcCol, int dstSlot) {
        int sx = srcCol * STALACTITE_STRIDE;
        int dx = dstSlot * STALACTITE_CELL_SIZE;
        dst.drawPixmap(src, dx, 0, sx, 0, STALACTITE_CELL_SIZE, STALACTITE_CELL_SIZE);
        dst.drawPixmap(src, dx, STALACTITE_CELL_SIZE, sx, STALACTITE_STRIDE, STALACTITE_CELL_SIZE, STALACTITE_CELL_SIZE);
    }

    public TextureRegion getBarrelRegion(int damageStage) {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        if (barrelDamageRegions == null || barrelDamageRegions.length == 0) {
            return null;
        }
        int idx = Math.max(0, Math.min(barrelDamageRegions.length - 1, damageStage));
        return barrelDamageRegions[idx];
    }

    public Animation<TextureRegion> getBarrelBreakAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return barrelBreakAnimation;
    }

    public TextureRegion[] getRockRegions() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return rockRegions;
    }

    public TextureRegion getRockRegion(int variantIndex) {
        TextureRegion[] regs = getRockRegions();
        if (regs == null || regs.length == 0) {
            return null;
        }
        return regs[Math.floorMod(variantIndex, regs.length)];
    }

    public TextureRegion getStoneStalactiteRegion(int variantIndex, boolean volcanic) {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        TextureRegion[] pool = (volcanic && volcanicStalactiteRegions != null && volcanicStalactiteRegions.length > 0)
            ? volcanicStalactiteRegions
            : stoneStalactiteRegions;
        if (pool == null || pool.length == 0) {
            return null;
        }
        return pool[Math.floorMod(variantIndex, pool.length)];
    }

    public TextureRegion getCrystalStalactiteRegion(int variantIndex) {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        if (crystalStalactiteRegions == null || crystalStalactiteRegions.length == 0) {
            return null;
        }
        return crystalStalactiteRegions[Math.floorMod(variantIndex, crystalStalactiteRegions.length)];
    }

    public boolean hasInteractableSprites() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return barrelDamageRegions != null && rockRegions != null && stoneStalactiteRegions != null;
    }

    public Animation<TextureRegion> getAcidBlobAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return acidBlobAnimation;
    }

    public Animation<TextureRegion> getAcidSplashAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return acidSplashAnimation;
    }

    public Animation<TextureRegion> getAcidPuddleAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return acidPuddleAnimation;
    }

    public Animation<TextureRegion> getAcidPuddleEndAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return acidPuddleEndAnimation;
    }

    public boolean hasAcidSprites() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return acidBlobAnimation != null && acidPuddleAnimation != null;
    }

    public Animation<TextureRegion> getPurpleGemAnimation() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return purpleGemAnimation;
    }

    public boolean hasPurpleGemSprites() {
        if (!interactablesLoaded) {
            loadInteractableSprites();
        }
        return purpleGemAnimation != null;
    }

    private static final String[] SFX_KEYS = {
        "sfx_jump",
        "sfx_dash",
        "sfx_land",
        "sfx_swing",
        "sfx_pogo",
        "sfx_grapple",
        "sfx_crystal",
        "sfx_pickaxe_pickup",
        "sfx_rock_break",
        "sfx_explosion",
        "sfx_hurt",
        "sfx_dead",
        "sfx_boss_roar",
        "sfx_menu_click",
        "sfx_text_blip"
    };

    private static final String[] BGM_KEYS = {
        "bgm_prologue",
        "bgm_lush_cave",
        "bgm_boss",
        "bgm_menu"
    };

    private static final String[] AUDIO_EXTENSIONS = { ".ogg", ".wav", ".mp3" };

    private static FileHandle resolveAudioFile(String key) {
        if (Gdx.files == null || key == null || key.isEmpty()) {
            return null;
        }
        for (String ext : AUDIO_EXTENSIONS) {
            FileHandle fh = Gdx.files.internal("audio/" + key + ext);
            if (fh.exists()) {
                return fh;
            }
        }
        return null;
    }

    /**
     * Loads all curated SFX and looping BGM assets (.ogg/.wav/.mp3) from assets/audio/.
     * Completely headless-safe (no-ops when Gdx.audio or Gdx.files is null).
     */
    public void loadAudio() {
        if (audioLoaded || Gdx.audio == null || Gdx.files == null) {
            return;
        }
        audioLoaded = true;

        for (String key : SFX_KEYS) {
            FileHandle fh = resolveAudioFile(key);
            if (fh != null) {
                try {
                    soundMap.put(key, Gdx.audio.newSound(fh));
                } catch (Exception ignored) {
                    // Ignore audio backend failures in restricted environments
                }
            }
        }

        for (String key : BGM_KEYS) {
            FileHandle fh = resolveAudioFile(key);
            if (fh != null) {
                try {
                    Music music = Gdx.audio.newMusic(fh);
                    music.setLooping(true);
                    musicMap.put(key, music);
                } catch (Exception ignored) {
                    // Ignore audio backend failures in restricted environments
                }
            }
        }

        syncAudioVolumes();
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
        for (Music music : musicMap.values()) {
            if (music != null) {
                music.setVolume(effectiveMusicVolume);
            }
        }
        if (activeMusic != null) {
            activeMusic.setVolume(effectiveMusicVolume);
        }
    }

    public void updateMusicVolume() {
        syncAudioVolumes();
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
        playSound(soundKey, 1.0f, 1.0f);
    }

    public void playSound(String soundKey, float volumeScale) {
        playSound(soundKey, volumeScale, 1.0f);
    }

    public void playSound(String soundKey, float volumeScale, float pitch) {
        if (Gdx.audio == null || soundKey == null || soundKey.isEmpty()) {
            return;
        }
        if (!audioLoaded) {
            loadAudio();
        }
        float vol = Math.max(0.0f, Math.min(1.0f, GameSettings.getInstance().getEffectiveSfxVolume() * volumeScale));
        if (vol <= 0.001f) {
            return;
        }
        Object entry = soundMap.get(soundKey);
        if (entry == null && !soundKey.startsWith("sfx_")) {
            entry = soundMap.get("sfx_" + soundKey);
        }
        if (entry instanceof Sound sound) {
            sound.play(vol, pitch, 0f);
        }
    }

    public void playMusic(String musicKey) {
        if (Gdx.audio == null || musicKey == null || musicKey.isEmpty()) {
            return;
        }
        if (!audioLoaded) {
            loadAudio();
        }
        if (musicKey.equals(activeMusicKey) && activeMusic != null && activeMusic.isPlaying()) {
            updateMusicVolume();
            return;
        }
        Music next = musicMap.get(musicKey);
        if (next == null) {
            return;
        }
        if (activeMusic != null && activeMusic != next) {
            activeMusic.stop();
        }
        activeMusic = next;
        activeMusicKey = musicKey;
        activeMusic.setLooping(true);
        activeMusic.setVolume(GameSettings.getInstance().getEffectiveMusicVolume());
        activeMusic.play();
    }

    public void stopMusic() {
        if (activeMusic != null) {
            activeMusic.stop();
            activeMusic = null;
        }
        activeMusicKey = null;
    }

    public void dispose() {
        if (playerSheet != null) {
            playerSheet.dispose();
            playerSheet = null;
        }
        if (proceduralPlayerFallback != null) {
            proceduralPlayerFallback.dispose();
            proceduralPlayerFallback = null;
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

        stopMusic();
        for (Object obj : soundMap.values()) {
            if (obj instanceof Sound s) {
                s.dispose();
            } else if (obj instanceof Music m) {
                m.dispose();
            }
        }
        for (Music m : musicMap.values()) {
            if (m != null) {
                m.dispose();
            }
        }
        musicMap.clear();
        audioLoaded = false;
        playerAnimations.clear();
        bossAnimations.clear();
        itemAnimations.clear();
        itemRegions.clear();
        bulletAnimations.clear();
        crystalSpikeRegions.clear();
        cliffSpikeRegions.clear();
        crystalTileSet = null;
        poolEdgesTileSet = null;
        woodStoneEdgesTileSet = null;
        volcanicTileSet = null;
        lushTileSet = null;
        barrelDamageRegions = null;
        barrelBreakAnimation = null;
        rockRegions = null;
        stoneStalactiteRegions = null;
        volcanicStalactiteRegions = null;
        crystalStalactiteRegions = null;
        acidBlobAnimation = null;
        acidSplashAnimation = null;
        acidPuddleAnimation = null;
        acidPuddleEndAnimation = null;
        purpleGemAnimation = null;
        mantisBodyWalkAnimation = null;
        mantisHeadAnimation = null;
        mantisTailAttackAnimation = null;
        mantisTailSilentRegion = null;
        soundMap.clear();
        spritesLoaded = false;
        bossSpritesLoaded = false;
        mantisSpritesLoaded = false;
        environmentLoaded = false;
        itemSpritesLoaded = false;
        bulletSpritesLoaded = false;
        interactablesLoaded = false;
        initialized = false;
    }
}
