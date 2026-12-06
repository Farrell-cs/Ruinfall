package com.Ruinfall.frontend;

import com.Ruinfall.frontend.network.BackendApiClient;
import com.Ruinfall.frontend.network.LevelIds;
import com.Ruinfall.frontend.network.PlayerSession;
import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PickaxePickup;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.bullets.BulletType;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.HomingOrb;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.BossArenaSession;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.systems.LevelTimer;
import com.Ruinfall.frontend.visuals.CameraFollow;
import com.Ruinfall.frontend.visuals.CaveAtmosphereRenderer;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.GameHUD;
import com.Ruinfall.frontend.visuals.LushCaveParallaxTextures;
import com.Ruinfall.frontend.visuals.CrystalOvergrowthTextures;
import com.Ruinfall.frontend.visuals.ObsidianDescentTextures;
import com.Ruinfall.frontend.visuals.MenuOverlayRenderer;
import com.Ruinfall.frontend.visuals.ParticleSystem;
import com.Ruinfall.frontend.visuals.PlayerVisuals;
import com.Ruinfall.frontend.visuals.ProceduralTextures;
import com.Ruinfall.frontend.visuals.PrologueCutsceneRenderer;
import com.Ruinfall.frontend.visuals.ReflectionTileSheets;
import com.Ruinfall.frontend.visuals.StageIntroSequencer;
import com.Ruinfall.frontend.visuals.StageTransitionRenderer;
import com.Ruinfall.frontend.visuals.TutorialFrogRenderer;
import com.Ruinfall.frontend.visuals.VfxManager;
import com.Ruinfall.frontend.visuals.WorldHintRenderer;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.Ruinfall.frontend.world.CrystalOvergrowthStage;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class Main extends ApplicationAdapter {
    public enum AppState {
        TITLE_SCREEN,
        MAIN_MENU,
        PROLOGUE_CUTSCENE,
        STAGE_TRANSITION,
        PLAYING
    }

    public enum StageId {
        STAGE_1_LUSH_CAVE,
        STAGE_2_CRYSTAL_OVERGROWTH,
        STAGE_3_FAKE_DRAGON
    }

    private static final float FIXED_DT = 1.0f / 60.0f;
    private static final boolean DEBUG_CHEATS_ENABLED = false;
    private static final float STAGE1_VIEW_W = 24.0f;
    private static final float STAGE1_VIEW_H = 14.0f;
    private static final float STAGE2_VIEW_W = 30.0f;
    private static final float STAGE2_VIEW_H = 17.5f;

    private SpriteBatch batch;
    private Texture blockTexture;

    private OrthographicCamera camera;
    private ExtendViewport viewport;

    private PlayerController player;
    private PlayerVisuals visuals;
    private CameraFollow cameraFollow;

    // Stage 1: Lush Mossy Caverns + Wave Mantis
    private LushCaveStage stage;
    private WaveMantis waveMantis;
    private VfxManager vfx;
    private ParticleSystem particles;
    private ParticleSystem bgParticles;
    private ParticleSystem fgParticles;
    private CaveAtmosphereRenderer atmosphere;
    private WorldHintRenderer hintRenderer;
    private TutorialFrogRenderer tutorialFrogs;
    private float visualTime = 0f;
    private GameHUD gameHud;
    private MenuOverlayRenderer menuRenderer;
    private PrologueCutsceneRenderer prologueCutscene;
    private StageTransitionRenderer stageTransition;
    private StageIntroSequencer stageIntro;
    private BackendApiClient apiClient;
    private final PlayerSession playerSession = new PlayerSession();
    private final LevelTimer levelTimer = new LevelTimer();
    private final GameHUD.TimerHudState timerHudPayload = new GameHUD.TimerHudState();
    private final GameHUD.BossHudState stage1BossHud = new GameHUD.BossHudState();
    private final Rectangle scratchSwingRect = new Rectangle();
    private final Vector2 scratchReleaseVec = new Vector2();

    private static final Color COLOR_ROCK_SHATTER = new Color(0.55f, 0.58f, 0.54f, 0.9f);
    private static final Color COLOR_CYAN_SPARK = new Color(0.35f, 0.96f, 0.92f, 1.0f);
    private static final Color COLOR_STALACTITE_TRIGGER = new Color(0.52f, 0.60f, 0.56f, 0.85f);
    private static final Color COLOR_STALACTITE_LAND = new Color(0.45f, 0.52f, 0.48f, 0.95f);
    private static final Color COLOR_ROCK_HIT = new Color(0.58f, 0.62f, 0.56f, 0.9f);
    private static final Color COLOR_ROCK_BREAK = new Color(0.54f, 0.58f, 0.52f, 0.95f);
    private static final Color COLOR_SWING_SPARK_START = new Color(1.0f, 0.95f, 0.45f, 0.95f);
    private static final Color COLOR_WHITE_TRANSPARENT = new Color(1.0f, 1.0f, 1.0f, 0.0f);
    private static final Color COLOR_POGO_START = new Color(1.0f, 0.92f, 0.42f, 1.0f);
    private static final Color COLOR_POGO_END = new Color(0.42f, 0.96f, 0.95f, 0.0f);
    private static final Color COLOR_SHOCKWAVE_RING = new Color(0.3f, 0.95f, 0.85f, 1.0f);
    private static final Color COLOR_SHOCKWAVE_SPARK = new Color(0.32f, 0.96f, 0.88f, 1.0f);
    private static final Color COLOR_DAZED_RING = new Color(0.85f, 0.65f, 1.0f, 1.0f);
    private static final Color COLOR_DAZED_DEBRIS = new Color(0.45f, 0.52f, 0.48f, 0.9f);
    private static final Color COLOR_DAZED_SPARK = new Color(0.85f, 0.68f, 1.0f, 1.0f);
    private static final Color COLOR_GOLD_TRANSPARENT = new Color(1.0f, 0.95f, 0.45f, 0.0f);
    private static final Color COLOR_MANTIS_WIN_FLASH = new Color(1.0f, 0.95f, 0.7f, 1.0f);
    private static final Color COLOR_MANTIS_WIN_END = new Color(0.38f, 0.96f, 0.72f, 0.0f);
    private static final Color COLOR_CLAW_GREEN = new Color(0.35f, 1.0f, 0.72f, 1.0f);
    private static final Color COLOR_LIFE_GREEN = new Color(0.32f, 0.96f, 0.48f, 1.0f);
    private static final Color COLOR_SHIELD_CYAN = new Color(0.32f, 0.88f, 1.0f, 1.0f);
    private static final Color COLOR_CLAW_FLASH = new Color(0.45f, 1.0f, 0.78f, 1.0f);
    private static final Color COLOR_STAGE2_ENTRY_FLASH = new Color(0.85f, 0.55f, 1.0f, 1.0f);
    private static final Color COLOR_DEATH_RED = new Color(1.0f, 0.38f, 0.42f, 1.0f);
    private static final Color COLOR_DEATH_CYAN_FADE = new Color(0.35f, 0.96f, 0.92f, 0.0f);
    private static final Color COLOR_MANTIS_BOSS_BAR = new Color(0.95f, 0.28f, 0.36f, 0.96f);
    private static final Color COLOR_GRAPPLE_SPARK = new Color(0.32f, 0.96f, 1.0f, 1.0f);
    private static final Color COLOR_GRAPPLE_SPARK_END = new Color(0.32f, 0.96f, 1.0f, 0.0f);
    private static final Color COLOR_GRAPPLE_RELEASE = new Color(0.55f, 1.0f, 0.85f, 1.0f);
    private static final Color COLOR_STALACTITE_DUST = new Color(0.55f, 0.62f, 0.58f, 0.78f);
    private static final Color COLOR_WINDUP_GOLD = new Color(1.0f, 0.85f, 0.28f, 0.95f);
    private static final Color COLOR_DASH_ORANGE = new Color(1.0f, 0.48f, 0.18f, 0.95f);
    private static final Color COLOR_DASH_END = new Color(1.0f, 0.90f, 0.35f, 0.0f);
    private static final Color COLOR_DAZED_ORB_START = new Color(1.0f, 0.94f, 0.38f, 0.95f);
    private static final Color COLOR_DAZED_ORB_END = new Color(0.78f, 0.55f, 1.0f, 0.0f);
    private static final Color COLOR_SHOCKWAVE_TEAL = new Color(0.32f, 0.96f, 0.88f, 0.95f);
    private static final Color COLOR_STALACTITE_DEBRIS = new Color(0.50f, 0.52f, 0.48f, 0.95f);
    private static final Color COLOR_PARRY_HIT_END = new Color(0.75f, 0.55f, 1.0f, 0.0f);
    private static final Color COLOR_HURT_FLASH = new Color(0.95f, 0.2f, 0.25f, 1.0f);
    private static final Color COLOR_HURT_SPARK = new Color(1.0f, 0.32f, 0.32f, 1.0f);
    private static final Color COLOR_TRACKING_BULLET = new Color(0.94f, 0.34f, 1.0f, 1.0f);
    private static final Color COLOR_CRYSTAL_SHATTER_MINT = new Color(0.32f, 0.98f, 0.72f, 0.98f);
    private static final Color COLOR_CRYSTAL_SHATTER_PALE = new Color(0.85f, 1.0f, 0.92f, 1.0f);
    private static final Color COLOR_CRYSTAL_SHATTER_END  = new Color(0.22f, 0.85f, 0.68f, 0.0f);
    private static final Color COLOR_CRYSTAL_SPORE = new Color(0.28f, 0.94f, 0.68f, 0.72f);
    private static final Color COLOR_CRYSTAL_MOTE_CYAN = new Color(0.32f, 0.92f, 1.0f, 0.88f);
    private static final Color COLOR_CRYSTAL_MOTE_VIOLET = new Color(0.72f, 0.45f, 1.0f, 0.85f);
    private static final Color LUSH_CLEAR = new Color(0.03f, 0.08f, 0.10f, 1.0f);
    private static final Color CRYSTAL_CLEAR = new Color(0.05f, 0.06f, 0.14f, 1.0f);
    private static final Color VOLCANIC_CLEAR = new Color(0.14f, 0.04f, 0.04f, 1.0f);
    private final Color scratchColor = new Color();
    private float crystalAmbientTimer = 0f;
    private final Map<Stalactite, Float> arenaStalactiteRespawnTimers = new HashMap<>();

    private AppState appState = AppState.TITLE_SCREEN;
    private boolean hasSeenPrologue = false;
    private boolean isPaused = false;
    private boolean isLevelComplete = false;
    private int leaderboardRequestSeq = 0;
    private float menuTime = 0f;

    // Stage 2: Crystal Overgrowth (6-room pure-parkour gauntlet)
    private StageId activeStage = StageId.STAGE_1_LUSH_CAVE;
    private CrystalOvergrowthStage crystalStage;

    // Stage 3: Crystal Cave + FakeDragon (Eocaecilia)
    private BoxRoom boxRoom;
    private FakeDragon fakeDragon;
    private BulletManager bulletManager;
    private final BossArenaSession bossSession = new BossArenaSession();
    private final List<GrapplePoint> stage2GrapplePoints = new ArrayList<>();
    private final List<Stalactite> stage2Stalactites = new ArrayList<>();
    private final List<Rock> stage2Breakables = new ArrayList<>();
    private final List<SpikeHazard> stage2SpikeHazards = new ArrayList<>();
    private final List<LavaHazard> stage2LavaHazards = new ArrayList<>();
    private final List<PlayerBomb> playerBombs = new ArrayList<>();
    private final Vector2 scratchSafeItemPos = new Vector2();
    private int stage2LayoutEpoch = 0;

    private final List<Item> activeItems = new ArrayList<>();

    private float accumulator;
    private float playerHurtCooldown = 0f;
    private float bossParticleTimer = 0f;
    private float stalactiteDustTimer = 0f;
    private boolean wasGrappling = false;
    private GrapplePoint lastEngagedGrapple = null;
    private boolean handlingControlledRespawn = false;

    // Banner state for boss defeat / reward pickup / stage transition
    private String bannerTitle = "";
    private String bannerSubtitle = "";
    private float bannerTimer = 0f;
    private float bannerDuration = 3.5f;

    @Override
    public void create() {
        batch = new SpriteBatch();
        AssetManager.getInstance().init();
        AssetManager.getInstance().loadAudio();
        blockTexture = AssetManager.getInstance().getBlockTexture();

        camera = new OrthographicCamera();
        viewport = new ExtendViewport(STAGE1_VIEW_W, STAGE1_VIEW_H, camera);

        LushCaveParallaxTextures.ensureLoaded();
        CrystalOvergrowthTextures.ensureLoaded();
        crystalAmbientTimer = 0f;
        stage = new LushCaveStage();
        player = EntityFactory.createPlayer();
        waveMantis = EntityFactory.createWaveMantis(stage.getBossSpawnX(), stage.getBossSpawnY());
        waveMantis.setArenaBounds(stage.getArenaMinX(), stage.getArenaMaxX());
        vfx = new VfxManager();
        particles = new ParticleSystem();
        bgParticles = new ParticleSystem();
        fgParticles = new ParticleSystem();
        atmosphere = new CaveAtmosphereRenderer();
        hintRenderer = new WorldHintRenderer();
        tutorialFrogs = new TutorialFrogRenderer(hintRenderer);
        gameHud = new GameHUD();
        menuRenderer = new MenuOverlayRenderer();
        prologueCutscene = new PrologueCutsceneRenderer();
        stageTransition = new StageTransitionRenderer();
        stageIntro = new StageIntroSequencer();
        apiClient = new BackendApiClient();
        menuRenderer.configureOnlineServices(apiClient, playerSession);
        if (Gdx.input != null) {
            Gdx.input.setCatchKey(Input.Keys.P, true);
            Gdx.input.setInputProcessor(new InputAdapter() {
                @Override
                public boolean keyTyped(char character) {
                    return menuRenderer != null && menuRenderer.onKeyTyped(character);
                }
            });
        }
        apiClient.checkHealth(online -> {
            if (online) {
                playerSession.markOnline();
            } else {
                playerSession.markOffline(BackendApiClient.OFFLINE_MESSAGE);
            }
        });
        GameSettings settings = GameSettings.getInstance();
        AssetManager.getInstance().syncAudioVolumes();
        if (settings.isFullscreen() || settings.getResolution() != GameSettings.Resolution.RES_1280_720) {
            settings.applyDisplayMode();
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        subscribeGameEvents();

        visuals = new PlayerVisuals(player);
        visuals.setParticles(particles);
        cameraFollow = new CameraFollow(camera, player);
        EffectManager.getInstance().bindRuntime(particles, vfx, cameraFollow);

        player.setEventListener(new PlayerController.PlayerEventListener() {
            @Override
            public void onJumped(PlayerController.JumpKind kind) {
                visuals.onJumped(kind);
                AssetManager.getInstance().playSound("sfx_jump");
            }

            @Override
            public void onDashed(Vector2 dir) {
                visuals.onDashed(dir);
                if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    AssetManager.getInstance().playSound("sfx_dash", 1.0f, MathUtils.random(0.93f, 1.07f));
                } else {
                    AssetManager.getInstance().playSound("sfx_dash");
                }
                cameraFollow.triggerShake(dir);
                float px = player.getMotor().getPosition().x;
                float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                vfx.triggerDashRipple(px, py);
            }

            @Override
            public void onLanded(float impactSpeed) {
                visuals.onLanded(impactSpeed);
                if (stageIntro == null || !stageIntro.isActive()) {
                    AssetManager.getInstance().playSound("sfx_land");
                }
            }

            @Override
            public void onRespawned() {
                if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                    visuals.onRespawned();
                    cameraFollow.snapToTarget();
                    if (!handlingControlledRespawn) {
                        resetInteractables();
                    }
                    return;
                }

                if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    if (!handlingControlledRespawn && crystalStage != null) {
                        float rpx = player.getMotor().getPosition().x;
                        float rpy = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                        LushCaveStage.Room room = crystalStage.findRoomAt(rpx, rpy);
                        crystalStage.resetRoomInteractables(room);
                        if (crystalStage.consumeSolidsDirty()) {
                            player.getMotor().setSolids(crystalStage.getBlocks());
                        }
                        if (room != null && room != cameraFollow.getCurrentRoom()) {
                            cameraFollow.setInitialRoom(room);
                        }
                    }
                    visuals.onRespawned();
                    cameraFollow.snapToTarget();
                    return;
                }

                if (!handlingControlledRespawn) {
                    float rpx = player.getMotor().getPosition().x;
                    float rpy = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                    LushCaveStage.Room room = stage.findRoomAt(rpx, rpy);
                    resetRoomState(room);
                    if (room == stage.getArenaRoom() && waveMantis.isAlive()
                            && waveMantis.getState() != WaveMantis.State.DEFEATED) {
                        waveMantis.reset();
                        stage.resetArena();
                        if (stage.consumeSolidsDirty()) {
                            player.getMotor().setSolids(stage.getBlocks());
                        }
                        player.resetHealth();
                        playerHurtCooldown = 0f;
                    }
                    if (room != null && room != cameraFollow.getCurrentRoom()) {
                        cameraFollow.setInitialRoom(room);
                    }
                }
                visuals.onRespawned();
                cameraFollow.snapToTarget();
            }
        });

        enterTitleScreen();
    }

    public void enterTitleScreen() {
        setupMenuBackdrop();
        appState = AppState.TITLE_SCREEN;
        isPaused = false;
        isLevelComplete = false;
        if (stageIntro != null) stageIntro.reset();
        if (player != null) player.setIntroLocked(false);
        if (visuals != null) visuals.setIntroAnimOverride(null);
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        menuRenderer.resetTitleState();
        AssetManager.getInstance().playMusic("bgm_menu");
    }

    public void enterMainMenu() {
        setupMenuBackdrop();
        appState = AppState.MAIN_MENU;
        isPaused = false;
        isLevelComplete = false;
        if (stageIntro != null) stageIntro.reset();
        if (player != null) player.setIntroLocked(false);
        if (visuals != null) visuals.setIntroAnimOverride(null);
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        menuRenderer.resetMainMenuState();
        AssetManager.getInstance().playMusic("bgm_menu");
    }

    public void enterPrologueCutscene() {
        appState = AppState.PROLOGUE_CUTSCENE;
        isPaused = false;
        isLevelComplete = false;
        if (stageIntro != null) stageIntro.reset();
        if (player != null) player.setIntroLocked(false);
        if (visuals != null) visuals.setIntroAnimOverride(null);
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        if (prologueCutscene != null) {
            prologueCutscene.reset();
        }
        AssetManager.getInstance().playMusic("bgm_prologue");
    }

    private boolean isStage3Boss() {
        return activeStage == StageId.STAGE_3_FAKE_DRAGON;
    }

    private void setupMenuBackdrop() {
        activeStage = StageId.STAGE_1_LUSH_CAVE;
        isPaused = false;
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(false);
        viewport.setWorldSize(STAGE1_VIEW_W, STAGE1_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        atmosphere.reset();
        EffectManager.getInstance().clearAll();

        LushCaveStage.Room previewRoom = stage.getStartRoom();
        float camX = previewRoom != null ? (previewRoom.spawnX + 10.0f) : 14.0f;
        float camY = previewRoom != null ? (previewRoom.spawnY + 2.0f) : 6.5f;
        cameraFollow.clearFocus();
        cameraFollow.setInitialRoom(previewRoom);
        camera.position.set(camX, camY, 0f);
        camera.update();
        float menuBlend = computeBiomeBlend();
        atmosphere.setBiomeBlend(menuBlend);
        bgParticles.setBiomeBlend(menuBlend);
        fgParticles.setBiomeBlend(menuBlend);
        for (int i = 0; i < 16; i++) {
            atmosphere.update(0.20f);
            bgParticles.updateAmbientBiomeParticles(0.20f, camera, menuBlend, true);
            atmosphere.updateParticles(0.20f, camera, stage, fgParticles);
            fgParticles.updateTorchParticles(0.20f, camera, stage.getTorches());
            bgParticles.update(0.20f);
            fgParticles.update(0.20f);
            particles.update(0.20f);
        }
    }

    private void subscribeGameEvents() {
        GameEventBus bus = GameEventBus.getInstance();
        bus.subscribe(GameEventBus.GameEvent.ROCK_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) {
                addSafeItem(item);
                emitShatterBurst(item.getX() + 0.3f, item.getY() + 0.3f, COLOR_ROCK_SHATTER, 12);
                if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    AssetManager.getInstance().playSound("sfx_rock_break", 1.0f, MathUtils.random(0.93f, 1.07f));
                } else {
                    AssetManager.getInstance().playSound("sfx_rock_break");
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) {
                addSafeItem(item);
                emitSparkBurst(item.getX() + 0.3f, item.getY() + 0.3f, COLOR_CYAN_SPARK, Color.WHITE, 16);
                AssetManager.getInstance().playSound("sfx_crystal");
            }
        });
        bus.subscribe(GameEventBus.GameEvent.STALACTITE_TRIGGERED, (event, payload) -> {
            if (payload instanceof Stalactite s) {
                emitShatterBurst(s.getX() + s.getWidth() * 0.5f, s.getY() + s.getHeight() * 0.8f,
                        COLOR_STALACTITE_TRIGGER, 6);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.STALACTITE_LANDED, (event, payload) -> {
            if (payload instanceof Stalactite s) {
                emitShatterBurst(s.getX() + s.getWidth() * 0.5f, Math.max(0.1f, s.getY()),
                        COLOR_STALACTITE_LAND, 14);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.ROCK_BROKEN, (event, payload) -> {
            if (payload instanceof String hitInfo && hitInfo.startsWith("hit:")) {
                String[] parts = hitInfo.substring(4).split(",");
                if (parts.length == 2) {
                    try {
                        float hx = Float.parseFloat(parts[0]) + 0.6f;
                        float hy = Float.parseFloat(parts[1]) + 0.6f;
                        emitShatterBurst(hx, hy, COLOR_ROCK_HIT, 6);
                    } catch (NumberFormatException ignored) {}
                }
            } else if (payload instanceof Rock rock) {
                for (Item drop : rock.getDrops()) {
                    addSafeItem(drop);
                }
                emitShatterBurst(rock.getX() + rock.getWidth() * 0.5f, rock.getY() + rock.getHeight() * 0.5f,
                        COLOR_ROCK_BREAK, 16);
                if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    AssetManager.getInstance().playSound("sfx_rock_break", 1.0f, MathUtils.random(0.93f, 1.07f));
                } else {
                    AssetManager.getInstance().playSound("sfx_rock_break");
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BARREL_EXPLODED, (event, payload) -> {
            if (payload instanceof Barrels.BarrelExplosionPayload p) {
                for (Item drop : p.items) {
                    addSafeItem(drop);
                }
                AssetManager.getInstance().playSound("sfx_explosion");
            }
        });
        bus.subscribe(GameEventBus.GameEvent.SWING_EXECUTED, (event, payload) -> {
            if (payload instanceof SwingState swing) {
                AssetManager.getInstance().playSound("sfx_swing");
                Vector2 pos = swing.getHitboxOffset();
                Vector2 dir = swing.getSwingVector();
                float baseAngle = MathUtils.atan2(dir.y, dir.x);
                for (int i = 0; i < 7; i++) {
                    float angle = baseAngle + MathUtils.random(-0.75f, 0.75f);
                    float spd = MathUtils.random(3.5f, 8.0f);
                    particles.emitSpark(
                            pos.x + MathUtils.random(-0.25f, 0.25f),
                            pos.y + MathUtils.random(-0.25f, 0.25f),
                            MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                            MathUtils.random(0.10f, 0.17f),
                            MathUtils.random(0.14f, 0.24f),
                            COLOR_SWING_SPARK_START,
                            COLOR_WHITE_TRANSPARENT,
                            true
                    );
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.POGO_BOUNCE, (event, payload) -> {
            float ppx = player.getMotor().getPosition().x;
            float ppy = player.getMotor().getPosition().y;
            emitSparkBurst(ppx, ppy, COLOR_POGO_START, COLOR_POGO_END, 12);
            if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                AssetManager.getInstance().playSound("sfx_pogo", 1.0f, MathUtils.random(0.93f, 1.07f));
            } else {
                AssetManager.getInstance().playSound("sfx_pogo");
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_SHOCKWAVE, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                float shockY = boss.getArenaFloorY() + 0.4f;
                cameraFollow.addTrauma(0.38f);
                vfx.triggerImpactRing(boss.getCenterX(), shockY, COLOR_SHOCKWAVE_RING, 4.2f, 0.35f);
                emitSparkBurst(boss.getCenterX(), shockY, COLOR_SHOCKWAVE_SPARK, Color.WHITE, 14);
                AssetManager.getInstance().playSound("sfx_boss_roar", 0.75f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_PARRIED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                vfx.triggerParryFlash(boss.getCenterX(), boss.getCenterY());
                cameraFollow.addTrauma(0.68f);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), COLOR_POGO_START, Color.WHITE, 26);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_DAZED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                cameraFollow.addTrauma(0.55f);
                vfx.triggerImpactRing(boss.getCenterX(), boss.getCenterY(), COLOR_DAZED_RING, 3.0f, 0.3f);
                emitShatterBurst(boss.getCenterX(), boss.getCenterY(), COLOR_DAZED_DEBRIS, 12);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), COLOR_DAZED_SPARK, COLOR_GOLD_TRANSPARENT, 14);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_DEATH_STARTED, (event, payload) -> {
            if (isStage3Boss()) {
                levelTimer.stopOnComplete();
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_DEFEATED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                levelTimer.stopOnComplete();
                vfx.triggerHitStop(0.18f);
                vfx.triggerScreenFlash(COLOR_MANTIS_WIN_FLASH, 0.65f, 0.35f);
                vfx.triggerImpactRing(boss.getCenterX(), boss.getCenterY(), Color.GOLD, 6.0f, 0.5f);
                cameraFollow.addTrauma(1.0f);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), Color.GOLD, COLOR_MANTIS_WIN_END, 38);

                activeItems.add(EntityFactory.createItem(boss.getCenterX() - 0.3f, boss.getArenaFloorY() + 1.4f, ItemType.MANTIS_CLAW));
                stage.unlockArenaAndOpenLavaShaft();
                if (stage.consumeSolidsDirty()) {
                    player.getMotor().setSolids(stage.getBlocks());
                }
                float sealX = stage.getArenaMaxX() + 1.0f;
                float sealY = boss.getArenaFloorY() + 5.0f;
                vfx.triggerImpactRing(sealX, sealY, COLOR_CYAN_SPARK, 5.0f, 0.45f);
                emitCrystalShatterBurst(sealX, sealY);
                emitCrystalShatterBurst(sealX, sealY - 2.2f);
                emitCrystalShatterBurst(sealX, sealY + 2.2f);
                boolean firstUltUnlock = GameSettings.getInstance().unlockShockwaveUltimate();
                String ultKey = GameSettings.getInstance().getKeybindName(GameSettings.Action.ULTIMATE);
                if (firstUltUnlock) {
                    showBanner("WAVE MANTIS DEFEATED", "CLAIM MANTIS CLAW  |  SHOCKWAVE ULT [" + ultKey + "] UNLOCKED!", 4.2f);
                } else {
                    showBanner("WAVE MANTIS DEFEATED", "CLAIM THE MANTIS CLAW", 3.5f);
                }
                AssetManager.getInstance().playSound("sfx_boss_roar");
                AssetManager.getInstance().playSound("sfx_crystal");
            } else if (isStage3Boss()) {
                levelTimer.stopOnComplete();
                bossSession.onBossDefeated();
                AssetManager.getInstance().playSound("sfx_boss_roar");
                showBanner("EOCAECILIA DEFEATED", "STAGE 3 COMPLETE", 4.5f);
                openLevelCompleteOverlay(LevelIds.STAGE_2_FAKE_DRAGON, "STAGE 3: CRYSTAL CAVE (EOCAECILIA)", false);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.ITEM_COLLECTED, (event, payload) -> {
            if (payload instanceof Item item) {
                AssetManager.getInstance().playSound("sfx_crystal");
                ItemType type = item.getItemTypeEnum();
                Color c = Color.GOLD;
                if (type == ItemType.MANTIS_CLAW) {
                    c = COLOR_CLAW_GREEN;
                } else if (type == ItemType.LIFE) {
                    c = COLOR_LIFE_GREEN;
                } else if (type == ItemType.SHIELD) {
                    c = COLOR_SHIELD_CYAN;
                }
                emitSparkBurst(item.getX() + 0.3f, item.getY() + 0.3f, c, Color.WHITE, 16);
                if (item.getItemTypeEnum() == ItemType.MANTIS_CLAW) {
                    vfx.triggerHitStop(0.08f);
                    vfx.triggerScreenFlash(COLOR_CLAW_FLASH, 0.45f, 0.3f);
                    cameraFollow.addTrauma(0.4f);
                    showBanner("MANTIS CLAW ACQUIRED", "LAVA SHAFT UNSEALED - DROP DOWN TO CONTINUE", 4.5f);
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_MOUTH_GRAB, (event, payload) -> {
            if (isStage3Boss()) {
                vfx.triggerHitStop(0.06f);
                showBanner("DRAGON GRAB!", "BRACE FOR IMPACT!", 1.8f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, (event, payload) -> {
            if (isStage3Boss() && boxRoom != null && fakeDragon != null && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                stage2LayoutEpoch++;
                for (int i = 0; i < stage2GrapplePoints.size(); i++) {
                    stage2GrapplePoints.get(i).destroy();
                }
                player.setGrappleNetwork(null);
                player.setNearbyGrapplePoint(null);
                stage2SpikeHazards.clear();
                stage2LavaHazards.clear();
                stage2Stalactites.clear();
                stage2Breakables.clear();
                stage2GrapplePoints.clear();
                playerBombs.clear();
                activeItems.clear();

                boxRoom.beginPhysicalTransition(targetLayout);
                Rectangle srcBounds = boxRoom.getTransitionSourceArenaBounds();
                Rectangle destBounds = boxRoom.getTransitionDestArenaBounds();
                float breachX;
                float breachY;
                if (targetLayout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
                    breachX = srcBounds.x + srcBounds.width;
                    breachY = MathUtils.clamp(fakeDragon.getHeadCenterY(), BoxRoom.WALL_BREACH_MIN_Y + 3.0f, BoxRoom.WALL_BREACH_MAX_Y - 3.0f);
                } else {
                    breachX = srcBounds.x + srcBounds.width * 0.5f;
                    breachY = srcBounds.y;
                }
                BoxRoom.getChamberReleasePoint(targetLayout, scratchReleaseVec);
                fakeDragon.configureChamberTransition(destBounds, breachX, breachY, scratchReleaseVec.x, scratchReleaseVec.y);
                player.getMotor().setSolids(boxRoom.getBlocks());
                fakeDragon.setArenaSolids(boxRoom.getBlocks());
                cameraFollow.updateWorldBounds(boxRoom.getTransitionOuterBounds(), viewport);
                cameraFollow.setBossCarryTracking(true);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, (event, payload) -> {
            if (isStage3Boss() && boxRoom != null && payload instanceof EffectManager.WallBreachPayload p) {
                if (!boxRoom.isTransitionOpen()) {
                    boxRoom.breachOuterWall(p.wallSide, p.y);
                    player.getMotor().setSolids(boxRoom.getBlocks());
                    if (fakeDragon != null) {
                        fakeDragon.setArenaSolids(boxRoom.getBlocks());
                    }
                    cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
                }
                vfx.triggerHitStop(0.08f);
                showBanner("WALL BREACHED!", "DRAGGED INTO THE CRYSTAL ABYSS", 2.8f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_FLOOR_BREACH, (event, payload) -> {
            if (isStage3Boss()) {
                vfx.triggerHitStop(0.08f);
                showBanner("FLOOR SHATTERED!", "PLUNGING INTO THE VOLCANIC CORE", 2.8f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE, (event, payload) -> {
            if (isStage3Boss() && boxRoom != null && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                stage2LayoutEpoch++;
                if (boxRoom.isTransitionOpen()) {
                    boxRoom.completePhysicalTransition();
                } else if (boxRoom.getCurrentLayout() != targetLayout) {
                    boxRoom.loadLayout(targetLayout);
                }
                boolean volcanic = (targetLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
                boxRoom.setVolcanicTheme(volcanic);
                atmosphere.setVolcanicTheme(volcanic);

                populateStage2ArenaEntities();
                player.getMotor().setSolids(boxRoom.getBlocks());
                if (fakeDragon != null) {
                    fakeDragon.setMapBounds(boxRoom.getArenaBounds());
                    fakeDragon.setArenaSolids(boxRoom.getBlocks());
                    fakeDragon.setArenaStalactites(stage2Stalactites);
                    fakeDragon.setArenaHazards(stage2SpikeHazards, stage2LavaHazards);
                    if (targetLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
                        fakeDragon.rebuildShieldPillars();
                        syncShieldPillars();
                    }
                }
                cameraFollow.setBossCarryTracking(false);
                cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
                if (targetLayout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
                    showBanner("STAGE 2: CRYSTAL CHAMBER", "EOCAECILIA UNLEASHES BLITZ FURY", 3.0f);
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_LAYOUT_SWAP, (event, payload) -> {
            if (isStage3Boss() && boxRoom != null && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                if (!boxRoom.isTransitionOpen() && boxRoom.getCurrentLayout() != targetLayout) {
                    applyBossArenaLayout(targetLayout, false);
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, (event, payload) -> {
            if (isStage3Boss() && boxRoom != null) {
                boxRoom.setVolcanicTheme(true);
                atmosphere.setVolcanicTheme(true);
                showBanner("VOLCANIC AWAKENING", "STAGE 3 — DESTROY THE SHIELD PILLARS!", 3.6f);
            }
        });
    }

    private void applyBossArenaLayout(BoxRoom.ArenaLayout layout, boolean repositionPlayer) {
        if (boxRoom == null || layout == null) return;
        stage2LayoutEpoch++;
        boxRoom.loadLayout(layout);
        boolean volcanic = (layout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        boxRoom.setVolcanicTheme(volcanic);
        atmosphere.setVolcanicTheme(volcanic);

        populateStage2ArenaEntities();
        player.getMotor().setSolids(boxRoom.getBlocks());

        if (repositionPlayer) {
            player.setGrabbedByBoss(false);
            handlingControlledRespawn = true;
            player.respawnAt(boxRoom.getPlayerSpawnX(), boxRoom.getPlayerSpawnY());
            handlingControlledRespawn = false;
            player.triggerInvulnerability(1.1f);
        }

        if (fakeDragon != null) {
            fakeDragon.setMapBounds(boxRoom.getArenaBounds());
            fakeDragon.setArenaSolids(boxRoom.getBlocks());
            fakeDragon.setArenaStalactites(stage2Stalactites);
            fakeDragon.setArenaHazards(stage2SpikeHazards, stage2LavaHazards);
            if (layout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
                fakeDragon.rebuildShieldPillars();
                syncShieldPillars();
            }
        }

        cameraFollow.setBossCarryTracking(false);
        cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
        if (repositionPlayer) {
            cameraFollow.snapToTarget();
        }
    }

    public void enterStage1LushCave() {
        appState = AppState.PLAYING;
        isPaused = false;
        isLevelComplete = false;
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        activeStage = StageId.STAGE_1_LUSH_CAVE;
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(false);
        viewport.setWorldSize(STAGE1_VIEW_W, STAGE1_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        LushCaveParallaxTextures.ensureLoaded();
        CrystalOvergrowthTextures.ensureLoaded();
        crystalAmbientTimer = 0f;
        stage = new LushCaveStage();
        waveMantis = EntityFactory.createWaveMantis(stage.getBossSpawnX(), stage.getBossSpawnY());
        waveMantis.setArenaBounds(stage.getArenaMinX(), stage.getArenaMaxX());
        arenaStalactiteRespawnTimers.clear();
        activeItems.clear();
        playerBombs.clear();
        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        atmosphere.reset();
        if (tutorialFrogs != null) {
            tutorialFrogs.reset();
        }
        EffectManager.getInstance().clearAll();

        LushCaveStage.Room startRoom = stage.getStartRoom();
        List<GrapplePoint> stage1Grapples = stage.getGrapplePoints();
        for (int i = 0, n = stage1Grapples.size(); i < n; i++) {
            stage1Grapples.get(i).resetCooldown();
        }
        player.setGrappleNetwork(stage1Grapples);
        player.getMotor().setSolids(stage.getBlocks());
        player.setHasPickaxe(false);
        player.setBombsEnabled(false);
        player.resetHealth();
        playerHurtCooldown = 0f;
        float spawnX = stage.getStartSpawnX();
        float spawnY = stage.getStartSpawnY();
        handlingControlledRespawn = true;
        player.respawnAt(spawnX, spawnY + StageIntroSequencer.ROOF_DROP_HEIGHT_OFFSET);
        handlingControlledRespawn = false;
        player.setSpawnPosition(spawnX, spawnY);
        player.getVelocity().set(0f, -18f);
        player.setIntroLocked(true);

        visuals.setParticles(particles);
        visuals.setIntroAnimOverride("bigfall");
        accumulator = 0f;
        cameraFollow.clearFocus();
        cameraFollow.setInitialRoom(startRoom);
        AssetManager.getInstance().playMusic("bgm_lush_cave");

        stageIntro.startStageIntro(
                spawnX, spawnY,
                false, 0f, 0f, 1f, 0f,
                null, null,
                () -> {
                    stage.sealRoom1RoofCap();
                    if (stage.consumeSolidsDirty()) {
                        player.getMotor().setSolids(stage.getBlocks());
                    }
                    AssetManager.getInstance().playSound("sfx_land");
                    cameraFollow.addTrauma(0.45f);
                    emitShatterBurst(
                            player.getMotor().getPosition().x,
                            player.getMotor().getPosition().y + 0.1f,
                            COLOR_STALACTITE_LAND, 14
                    );
                },
                null,
                () -> {
                    stage.sealRoom1RoofCap();
                    if (stage.consumeSolidsDirty()) {
                        player.getMotor().setSolids(stage.getBlocks());
                    }
                    player.setIntroLocked(false);
                    visuals.setIntroAnimOverride(null);
                    levelTimer.resetAndStart();
                }
        );
        showBanner("STAGE 1: LUSH CAVERNS", "REACH THE WAVE MANTIS ARENA", 3.0f);
    }

    public void enterStage2CrystalOvergrowth() {
        appState = AppState.PLAYING;
        isPaused = false;
        isLevelComplete = false;
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        activeStage = StageId.STAGE_2_CRYSTAL_OVERGROWTH;
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(false);
        viewport.setWorldSize(STAGE1_VIEW_W, STAGE1_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        LushCaveParallaxTextures.ensureLoaded();
        CrystalOvergrowthTextures.ensureLoaded();
        crystalAmbientTimer = 0f;
        crystalStage = new CrystalOvergrowthStage();
        arenaStalactiteRespawnTimers.clear();
        activeItems.clear();
        playerBombs.clear();
        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        atmosphere.reset();
        EffectManager.getInstance().clearAll();

        LushCaveStage.Room startRoom = crystalStage.getStartRoom();
        List<GrapplePoint> grapples = crystalStage.getGrapplePoints();
        for (int i = 0, n = grapples.size(); i < n; i++) {
            grapples.get(i).resetCooldown();
        }
        player.setGrappleNetwork(grapples);
        player.getMotor().setSolids(crystalStage.getBlocks());
        player.setHasPickaxe(true);
        player.setBombsEnabled(false);
        player.resetHealth();
        playerHurtCooldown = 0f;

        float spawnX = crystalStage.getStartSpawnX();
        float spawnY = crystalStage.getStartSpawnY();
        handlingControlledRespawn = true;
        player.respawnAt(spawnX, spawnY + StageIntroSequencer.ROOF_DROP_HEIGHT_OFFSET);
        handlingControlledRespawn = false;
        player.setSpawnPosition(spawnX, spawnY);
        player.getVelocity().set(0f, -18f);
        player.setIntroLocked(true);

        visuals.setParticles(particles);
        visuals.setIntroAnimOverride("bigfall");
        accumulator = 0f;
        cameraFollow.clearFocus();
        cameraFollow.setInitialRoom(startRoom);
        AssetManager.getInstance().playMusic("bgm_lush_cave");

        stageIntro.startStageIntro(
                spawnX, spawnY,
                false, 0f, 0f, 1f, 0f,
                null, null,
                () -> {
                    crystalStage.sealRoom1RoofCap();
                    if (crystalStage.consumeSolidsDirty()) {
                        player.getMotor().setSolids(crystalStage.getBlocks());
                    }
                    AssetManager.getInstance().playSound("sfx_land");
                    cameraFollow.addTrauma(0.45f);
                    emitShatterBurst(
                            player.getMotor().getPosition().x,
                            player.getMotor().getPosition().y + 0.1f,
                            COLOR_STALACTITE_LAND, 14
                    );
                },
                null,
                () -> {
                    crystalStage.sealRoom1RoofCap();
                    if (crystalStage.consumeSolidsDirty()) {
                        player.getMotor().setSolids(crystalStage.getBlocks());
                    }
                    player.setIntroLocked(false);
                    visuals.setIntroAnimOverride(null);
                    levelTimer.resetAndStart();
                }
        );
        showBanner("STAGE 2: CRYSTAL OVERGROWTH", "DESCEND TO THE CRYSTAL CAVERN", 3.0f);
    }

    public void enterStage1To2Transition() {
        isLevelComplete = false;
        isPaused = false;
        appState = AppState.STAGE_TRANSITION;
        stageTransition.start(() -> {
            enterStage2FakeDragon(false);
            appState = AppState.STAGE_TRANSITION;
        });
    }

    public void enterStage2FakeDragon() {
        enterStage2FakeDragon(true);
    }

    private void enterStage2FakeDragon(boolean startIntroNow) {
        stage2LayoutEpoch++;
        appState = AppState.PLAYING;
        isPaused = false;
        isLevelComplete = false;
        leaderboardRequestSeq++;
        levelTimer.resetStopped();
        activeStage = StageId.STAGE_3_FAKE_DRAGON;
        viewport.setWorldSize(STAGE2_VIEW_W, STAGE2_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        boxRoom = new BoxRoom();
        boxRoom.loadLayout(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN);
        boxRoom.setVolcanicTheme(false);
        bulletManager = new BulletManager();

        // Fresh boss-level entry: checkpoint always begins at Stage 1
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(true);
        player.setGrabbedByBoss(false);
        player.setHasPickaxe(true);
        player.setBombsEnabled(true);

        populateStage2ArenaEntities();
        fakeDragon = spawnBossForStage(1);
        syncShieldPillars();

        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        atmosphere.reset();
        atmosphere.setVolcanicTheme(false);
        EffectManager.getInstance().clearAll();
        visuals.setParticles(particles);

        player.getMotor().setSolids(boxRoom.getBlocks());
        player.resetHealth();
        playerHurtCooldown = 0.6f;
        float spawnX = boxRoom.getPlayerSpawnX();
        float spawnY = boxRoom.getPlayerSpawnY();
        float ceilingY = boxRoom.getActiveArenaMinY() + boxRoom.getActiveArenaHeight();
        float maxDropY = ceilingY - player.getStats().normalColliderSize.y - 0.5f;
        float dropStartY = Math.min(spawnY + StageIntroSequencer.ROOF_DROP_HEIGHT_OFFSET, maxDropY);
        handlingControlledRespawn = true;
        player.respawnAt(spawnX, dropStartY);
        handlingControlledRespawn = false;
        player.setSpawnPosition(spawnX, spawnY);
        player.getVelocity().set(0f, -18f);
        player.setIntroLocked(true);
        visuals.setIntroAnimOverride("bigfall");
        accumulator = 0f;

        cameraFollow.clearFocus();
        cameraFollow.setBossCarryTracking(false);
        cameraFollow.setWorldBounds(boxRoom.getOuterBounds(), viewport);
        cameraFollow.snapToTarget();
        for (int i = 0; i < 12; i++) {
            atmosphere.update(0.20f);
            atmosphere.updateBossCavernParticles(0.20f, camera, boxRoom.getArenaBounds(), bgParticles, fgParticles);
            fgParticles.updateTorchParticles(0.20f, camera, boxRoom.getTorches());
            bgParticles.update(0.20f);
            fgParticles.update(0.20f);
        }
        AssetManager.getInstance().stopMusic();
        stageIntro.reset();

        if (startIntroNow) {
            startStage2Intro();
        }
    }

    private void startStage2Intro() {
        float spawnX = boxRoom.getPlayerSpawnX();
        float spawnY = boxRoom.getPlayerSpawnY();
        vfx.triggerScreenFlash(COLOR_STAGE2_ENTRY_FLASH, 0.45f, 0.30f);

        stageIntro.startStageIntro(
                spawnX, spawnY,
                true, fakeDragon.getHeadCenterX(), fakeDragon.getHeadCenterY() - 1.0f, 0.85f, 2.2f,
                "EOCAECILIA", "SUBTERRANEAN GUARDIAN",
                () -> {
                    AssetManager.getInstance().playSound("sfx_land");
                    cameraFollow.addTrauma(0.45f);
                    emitShatterBurst(
                            player.getMotor().getPosition().x,
                            player.getMotor().getPosition().y + 0.1f,
                            COLOR_STALACTITE_LAND, 14
                    );
                },
                () -> {
                    if (fakeDragon != null) {
                        fakeDragon.triggerHeadFireBreath(1.35f);
                    }
                    cameraFollow.addTrauma(0.45f);
                    AssetManager.getInstance().playSound("sfx_boss_roar");
                    AssetManager.getInstance().playMusic("bgm_boss");
                },
                () -> {
                    if (fakeDragon != null) {
                        fakeDragon.resetIntroRoar();
                    }
                    player.setIntroLocked(false);
                    visuals.setIntroAnimOverride(null);
                    levelTimer.resetAndStart();
                }
        );
    }

    private void showBanner(String title, String subtitle, float duration) {
        this.bannerTitle = title;
        this.bannerSubtitle = subtitle;
        this.bannerDuration = duration;
        this.bannerTimer = duration;
    }

    /**
     * Builds a fresh FakeDragon wired to the current arena, initialized at the start of the given
     * stage (1 = full HP; 2/3 = that stage's starting HP threshold, movement pattern and hazards).
     */
    private FakeDragon spawnBossForStage(int stageNumber) {
        Rectangle bounds = boxRoom.getArenaBounds();
        FakeDragon dragon = EntityFactory.createFakeDragon(
                bounds.x + 14.0f,
                bounds.y + bounds.height * 0.5f,
                "Eocaecilia",
                FakeDragon.DEFAULT_MAX_HP,
                bounds
        );
        dragon.setArenaStalactites(stage2Stalactites);
        dragon.setArenaSolids(boxRoom.getBlocks());
        dragon.setArenaHazards(stage2SpikeHazards, stage2LavaHazards);
        dragon.setShieldPillarSupplier(boxRoom::createShieldPillars);
        if (stageNumber > 1) {
            dragon.startAtStage(stageNumber);
        }
        bossSession.recordStage(dragon.getCurrentStage());
        return dragon;
    }

    /**
     * Registers newly spawned Stage 3 shield pillars with the arena breakables so swings, bombs
     * and barrel explosions can break them.
     */
    private void syncShieldPillars() {
        if (fakeDragon == null) return;
        for (ShieldPillar pillar : fakeDragon.getShieldPillars()) {
            if (pillar.isActive() && !stage2Breakables.contains(pillar)) {
                stage2Breakables.add(pillar);
            }
        }
    }

    /**
     * Player reached 0 HP during the boss fight: trigger the death burst/wipe, halt boss combat,
     * and auto-retry from the highest reached boss stage after a brief delay.
     */
    private void handleBossPlayerDeath() {
        bossSession.onPlayerDeath();
        int retryStage = bossSession.getHighestReachedBossStage();

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        cameraFollow.addTrauma(0.55f);
        AssetManager.getInstance().playSound("sfx_dead");
        emitSparkBurst(px, py, COLOR_DEATH_RED, COLOR_DEATH_CYAN_FADE, 26);
        showBanner("DEFEATED", "RETRYING FROM STAGE " + retryStage, 1.5f);
        vfx.triggerDeathBurst(px, py, 1.0f, this::executeBossRetry);
    }

    /**
     * Retry: full-HP respawn, boss restarts at the start of {@code highestReachedBossStage}
     * (never regressing to Stage 1), with fresh arena layout, hazards, breakables and Stage 3 pillars.
     */
    private void executeBossRetry() {
        stageIntro.reset();
        player.setIntroLocked(false);
        visuals.setIntroAnimOverride(null);
        stage2LayoutEpoch++;
        int stageNumber = bossSession.getHighestReachedBossStage();
        BoxRoom.ArenaLayout targetLayout = BoxRoom.ArenaLayout.forBossStage(stageNumber);

        bulletManager = new BulletManager();
        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        boxRoom.loadLayout(targetLayout);
        boolean volcanic = (targetLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        boxRoom.setVolcanicTheme(volcanic);
        atmosphere.setVolcanicTheme(volcanic);

        populateStage2ArenaEntities();
        fakeDragon = spawnBossForStage(stageNumber);
        syncShieldPillars();

        player.getMotor().setSolids(boxRoom.getBlocks());
        player.resetHealth();
        player.setGrabbedByBoss(false);
        playerHurtCooldown = 0.6f;
        handlingControlledRespawn = true;
        player.respawnAt(boxRoom.getPlayerSpawnX(), boxRoom.getPlayerSpawnY());
        handlingControlledRespawn = false;
        player.triggerInvulnerability(1.5f);

        accumulator = 0f;
        cameraFollow.clearFocus();
        cameraFollow.setBossCarryTracking(false);
        cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
        cameraFollow.snapToTarget();
        bossSession.onRetry();
        showBanner("CHECKPOINT: STAGE " + stageNumber, "EOCAECILIA RETURNS", 2.2f);
    }

    @Override
    public void render() {
        float dt = Gdx.graphics.getDeltaTime();

        if (appState == AppState.TITLE_SCREEN || appState == AppState.MAIN_MENU) {
            renderMenuState(dt);
            return;
        }
        if (appState == AppState.PROLOGUE_CUTSCENE) {
            renderPrologueCutscene(dt);
            return;
        }
        if (appState == AppState.STAGE_TRANSITION) {
            renderStageTransition(dt);
            return;
        }

        // Quick stage-selection hotkeys for testing all stages seamlessly
        if (DEBUG_CHEATS_ENABLED && !isLevelComplete && !menuRenderer.isAwaitingKeybind()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
                enterStage1LushCave();
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
                enterStage2CrystalOvergrowth();
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
                enterStage2FakeDragon();
            }
        }

        if (!isLevelComplete && !menuRenderer.isAwaitingKeybind() && !vfx.isDeathActive()
                && !stageIntro.isActive() && player.getInput().isPauseJustPressed()) {
            if (menuRenderer != null) {
                menuRenderer.suppressBackKeyThisFrame();
            }
            if (!isPaused) {
                isPaused = true;
                menuRenderer.resetPauseState();
            } else if (menuRenderer.isInControlsSubwindow()) {
                menuRenderer.closeControlsSubwindow();
            } else if (menuRenderer.isInPauseSubmenu()) {
                menuRenderer.backToPauseRoot();
            } else {
                isPaused = false;
            }
        }

        if (!isPaused && !isLevelComplete && !stageIntro.isActive()) {
            levelTimer.tick(dt);
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        if (!isPaused && !isLevelComplete) {
            if (!vfx.isDeathActive()) {
                player.updateInput(dt);
            }

            if (stageIntro.isActive()) {
                boolean skipPressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                        || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                        || Gdx.input.isKeyJustPressed(GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE));
                stageIntro.update(dt, player.isGrounded(), skipPressed, cameraFollow);
                if (stageIntro.consumeSnapToSpawn()) {
                    player.getMotor().getPosition().set(stageIntro.getSpawnX(), stageIntro.getSpawnY());
                    player.getVelocity().set(0f, 0f);
                }
                StageIntroSequencer.Phase introPhase = stageIntro.getPhase();
                if (introPhase == StageIntroSequencer.Phase.ROOF_DROP) {
                    visuals.setIntroAnimOverride("bigfall");
                } else if (introPhase == StageIntroSequencer.Phase.IMPACT_RECOVER) {
                    visuals.setIntroAnimOverride("fall_recover");
                } else {
                    visuals.setIntroAnimOverride(null);
                }
            } else {
                visuals.setIntroAnimOverride(null);
            }

            if (bannerTimer > 0f) {
                bannerTimer = Math.max(0f, bannerTimer - dt);
            }
            if (playerHurtCooldown > 0f) {
                playerHurtCooldown = Math.max(0f, playerHurtCooldown - dt);
            }

            // Single unified fixed-timestep simulation loop gated by VfxManager hit-stop, room pan, and death burst
            if (!vfx.updateHitStop(dt) && !cameraFollow.isTransitioning() && !vfx.isDeathActive()) {
                accumulator += Math.min(dt, 0.25f);
                while (accumulator >= FIXED_DT) {
                    StageId prevStage = activeStage;
                    if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                        stepStage2Simulation(FIXED_DT);
                    } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                        stepStage2CrystalSimulation(FIXED_DT);
                    } else {
                        stepStage1Simulation(FIXED_DT);
                    }
                    accumulator -= FIXED_DT;
                    if (prevStage != activeStage || isLevelComplete) {
                        accumulator = 0f;
                        break;
                    }
                }
            }

            px = player.getMotor().getPosition().x;
            py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

            // Single unified visual & camera update
            visualTime += dt;
            vfx.update(dt);
            EffectManager.getInstance().update(dt);
            float biomeBlend = computeBiomeBlend();
            atmosphere.setBiomeBlend(biomeBlend);
            bgParticles.setBiomeBlend(biomeBlend);
            fgParticles.setBiomeBlend(biomeBlend);
            particles.setBiomeBlend(biomeBlend);
            atmosphere.update(dt);
            float ambientScale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
            if (ambientScale > 0f) {
                if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                    if (boxRoom != null) {
                        Rectangle particleBounds = boxRoom.isTransitionOpen()
                                ? boxRoom.getTransitionArenaBounds()
                                : boxRoom.getArenaBounds();
                        atmosphere.updateBossCavernParticles(dt * ambientScale, camera, particleBounds, bgParticles, fgParticles);
                        fgParticles.updateTorchParticles(dt, camera, boxRoom.getTorches());
                    }
                } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    bgParticles.updateAmbientBiomeParticles(dt, camera, biomeBlend, true);
                    fgParticles.updateAmbientBiomeParticles(dt, camera, biomeBlend, false);
                    if (crystalStage != null) {
                        fgParticles.updateTorchParticles(dt, camera, crystalStage.getTorches());
                    }
                } else {
                    bgParticles.updateAmbientBiomeParticles(dt, camera, biomeBlend, true);
                    atmosphere.updateParticles(dt * ambientScale, camera, stage, fgParticles);
                    fgParticles.updateTorchParticles(dt, camera, stage.getTorches());
                    float rayVis = MathUtils.clamp(
                            (1f - stage.getBossAtmosphereBlend(camera.position.x, camera.position.y))
                                    * (1f - stage.getPlungeAtmosphereBlend(camera.position.x, camera.position.y)),
                            0f, 1f
                    );
                    fgParticles.updateSkylightMotes(dt, camera, stage.getSkylights(), rayVis);
                    if (tutorialFrogs != null) {
                        tutorialFrogs.update(dt, px, py, stage.getHints(), particles);
                    }
                }
                bgParticles.update(dt);
                fgParticles.update(dt);
            } else {
                bgParticles.clear();
                fgParticles.clear();
                if (activeStage == StageId.STAGE_1_LUSH_CAVE && tutorialFrogs != null) {
                    tutorialFrogs.update(dt, px, py, stage.getHints(), particles);
                }
            }
            particles.update(dt);
            hintRenderer.update(dt);
            gameHud.update(dt);
            visuals.setDyingOverride(vfx.isDeathActive());
            visuals.update(dt);
            if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                if (fakeDragon != null && stageIntro.isActive()
                        && (stageIntro.getPhase() == StageIntroSequencer.Phase.BOSS_REVEAL
                                || stageIntro.getPhase() == StageIntroSequencer.Phase.HAND_OFF)) {
                    fakeDragon.updateIntroVisuals(dt);
                }
                if (fakeDragon != null && fakeDragon.isDying()) {
                    cameraFollow.focusOnPoint(fakeDragon.getHeadCenterX(), fakeDragon.getHeadCenterY(), 0.78f);
                } else if (cameraFollow.isFocusOverrideActive() && !stageIntro.isActive()) {
                    cameraFollow.clearFocus();
                }
            }
            cameraFollow.update(dt);
        }

        // Smooth continuous stage backdrop clear color interpolation (zero per-frame allocations)
        float renderBiomeBlend = computeBiomeBlend();
        atmosphere.setBiomeBlend(renderBiomeBlend);
        if (activeStage == StageId.STAGE_3_FAKE_DRAGON && atmosphere != null && atmosphere.isVolcanicTheme()) {
            scratchColor.set(VOLCANIC_CLEAR);
        } else {
            scratchColor.set(LUSH_CLEAR).lerp(CRYSTAL_CLEAR, renderBiomeBlend);
        }
        ScreenUtils.clear(scratchColor.r, scratchColor.g, scratchColor.b, 1.0f);

        px = player.getMotor().getPosition().x;
        py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
            renderStage2World(px, py);
        } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
            renderStage2Crystal(px, py);
        } else {
            renderStage1World(px, py);
        }

        visuals.render(batch, blockTexture);

        if (activeStage != StageId.STAGE_3_FAKE_DRAGON) {
            fgParticles.render(batch, camera);
        }
        particles.render(batch, camera);
        EffectManager.getInstance().renderWorldSprites(batch);
        if (activeStage == StageId.STAGE_1_LUSH_CAVE) {
            atmosphere.renderTorchLights(batch, camera, stage.getTorches());
            atmosphere.renderForeground(batch, camera, stage);
        } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH && crystalStage != null) {
            atmosphere.renderTorchLights(batch, camera, crystalStage.getTorches());
            CrystalOvergrowthTextures.renderForeground(
                    batch, camera,
                    renderBiomeBlend,
                    visualTime
            );
        } else if (activeStage == StageId.STAGE_3_FAKE_DRAGON && boxRoom != null) {
            atmosphere.renderTorchLights(batch, camera, boxRoom.getTorches());
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
        batch.end();

        vfx.renderWorld(camera);

        if (activeStage == StageId.STAGE_1_LUSH_CAVE && !isPaused && !isLevelComplete) {
            if (tutorialFrogs != null) {
                tutorialFrogs.renderPrompts(batch, camera, stage.getHints());
            }
            hintRenderer.render(batch, camera, stage.getHints(), px, py, true);
        }

        // Single unified screen-space HUD (stage 1 authoritative HUD)
        if (!stageIntro.isActive()) {
            renderUnifiedHud();

            if (bannerTimer > 0f && !isPaused && !isLevelComplete) {
                float alpha = Math.min(1.0f, bannerTimer / Math.min(0.6f, bannerDuration));
                hintRenderer.renderBanner(batch, bannerTitle, bannerSubtitle, alpha);
            }
        }

        vfx.renderScreenOverlay();
        stageIntro.render(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        if (isLevelComplete) {
            menuRenderer.update(dt);
            MenuOverlayRenderer.MenuAction action = menuRenderer.updateAndRenderLevelComplete(batch);
            handleMenuAction(action);
        } else if (isPaused) {
            menuRenderer.update(dt);
            MenuOverlayRenderer.MenuAction action = menuRenderer.updateAndRenderPauseMenu(batch);
            handleMenuAction(action);
        }
    }

    private float computeBiomeBlend() {
        if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
            return 1.0f;
        }
        if (camera == null || !Float.isFinite(camera.position.x) || !Float.isFinite(camera.position.y)) {
            return 0f;
        }
        if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH && crystalStage != null) {
            float blend = crystalStage.getCrystalBlend(camera.position.x, camera.position.y);
            return Float.isFinite(blend) ? MathUtils.clamp(blend, 0f, 1f) : 0f;
        }
        if (stage != null) {
            List<LushCaveStage.Room> rooms = stage.getRooms();
            if (rooms != null && !rooms.isEmpty()) {
                float minX = Float.POSITIVE_INFINITY;
                float maxX = Float.NEGATIVE_INFINITY;
                for (int i = 0, n = rooms.size(); i < n; i++) {
                    LushCaveStage.Room r = rooms.get(i);
                    if (r == null) continue;
                    if (r.minX < minX) minX = r.minX;
                    if (r.maxX > maxX) maxX = r.maxX;
                }
                if (Float.isFinite(minX) && Float.isFinite(maxX)) {
                    float spanX = Math.max(1.0f, maxX - minX);
                    return MathUtils.clamp((camera.position.x - minX) / spanX, 0f, 0.65f);
                }
            }
        }
        return 0f;
    }

    private void renderMenuState(float dt) {
        menuTime += dt;
        menuRenderer.update(dt);
        float menuBlend = computeBiomeBlend();
        atmosphere.setBiomeBlend(menuBlend);
        bgParticles.setBiomeBlend(menuBlend);
        fgParticles.setBiomeBlend(menuBlend);
        atmosphere.update(dt);
        stage.update(dt);
        float ambientScale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
        if (ambientScale > 0f) {
            bgParticles.updateAmbientBiomeParticles(dt, camera, menuBlend, true);
            atmosphere.updateParticles(dt * ambientScale, camera, stage, fgParticles);
            fgParticles.updateTorchParticles(dt, camera, stage.getTorches());
            bgParticles.update(dt);
            fgParticles.update(dt);
            particles.update(dt);
        } else {
            bgParticles.clear();
            fgParticles.clear();
            particles.clear();
        }

        scratchColor.set(LUSH_CLEAR).lerp(CRYSTAL_CLEAR, menuBlend);
        ScreenUtils.clear(scratchColor.r, scratchColor.g, scratchColor.b, 1.0f);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        atmosphere.renderBackground(batch, camera, stage);
        bgParticles.render(batch, camera);
        stage.render(batch, blockTexture);
        fgParticles.render(batch, camera);
        particles.render(batch, camera);
        atmosphere.renderTorchLights(batch, camera, stage.getTorches());
        atmosphere.renderForeground(batch, camera, stage);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
        batch.end();

        MenuOverlayRenderer.MenuAction action;
        if (appState == AppState.TITLE_SCREEN) {
            menuRenderer.renderTitleScreen(batch, menuTime);
            action = menuRenderer.pollTitleInput();
        } else {
            action = menuRenderer.updateAndRenderMainMenu(batch);
        }
        handleMenuAction(action);
    }

    private void renderPrologueCutscene(float dt) {
        boolean advancePressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.Z);
        boolean skipPressed = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE));

        boolean finished = prologueCutscene.update(dt, advancePressed, skipPressed,
                () -> AssetManager.getInstance().playSound("sfx_text_blip", 0.55f));

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        prologueCutscene.render(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        if (finished) {
            enterStage1LushCave();
        }
    }

    private void renderStageTransition(float dt) {
        boolean skipPressed = Gdx.input != null && (
                Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                        || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                        || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                        || Gdx.input.isKeyJustPressed(GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE))
        );

        boolean finished = stageTransition.update(dt, skipPressed);

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        ScreenUtils.clear(0.03f, 0.06f, 0.08f, 1f);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        if (stageTransition.hasSwapped()) {
            renderStage2World(px, py);
        } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH && crystalStage != null) {
            renderStage2Crystal(px, py);
        } else {
            renderStage1World(px, py);
        }
        visuals.render(batch, blockTexture);
        batch.end();

        stageTransition.render(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        if (finished) {
            appState = AppState.PLAYING;
            startStage2Intro();
        }
    }

    private void openLevelCompleteOverlay(String levelId, String levelTitle, boolean hasNextLevel) {
        if (isLevelComplete) {
            return;
        }
        isLevelComplete = true;
        isPaused = false;
        final long finalTimeMs = levelTimer.getElapsedMs();
        final int seq = ++leaderboardRequestSeq;
        menuRenderer.openLevelComplete(levelId, levelTitle, finalTimeMs, hasNextLevel);

        if (apiClient == null) {
            menuRenderer.applyLeaderboardError(BackendApiClient.OFFLINE_MESSAGE, true);
            return;
        }

        if (playerSession.isLoggedIn()) {
            final String activePlayerId = playerSession.getPlayerId();
            apiClient.submitTime(activePlayerId, levelId, finalTimeMs, submitResult -> {
                if (seq != leaderboardRequestSeq) return;
                playerSession.markOnline();
                menuRenderer.applySubmitTimeResult(submitResult);
                apiClient.fetchLeaderboard(levelId, 10, activePlayerId, lbResult -> {
                    if (seq != leaderboardRequestSeq) return;
                    menuRenderer.applyLeaderboardLoaded(lbResult);
                }, (err, offline) -> {
                    if (seq != leaderboardRequestSeq) return;
                    if (offline) playerSession.markOffline(err);
                    menuRenderer.applyLeaderboardError(err, offline);
                });
            }, (err, offline) -> {
                if (seq != leaderboardRequestSeq) return;
                if (offline) {
                    playerSession.markOffline(err);
                    menuRenderer.applyLeaderboardError(err, true);
                } else {
                    apiClient.fetchLeaderboard(levelId, 10, activePlayerId, lbResult -> {
                        if (seq != leaderboardRequestSeq) return;
                        menuRenderer.applyLeaderboardLoaded(lbResult);
                    }, (lbErr, lbOffline) -> {
                        if (seq != leaderboardRequestSeq) return;
                        menuRenderer.applyLeaderboardError(lbErr, lbOffline);
                    });
                }
            });
        } else {
            apiClient.fetchLeaderboard(levelId, 10, null, lbResult -> {
                if (seq != leaderboardRequestSeq) return;
                playerSession.markOnline();
                menuRenderer.applyLeaderboardLoaded(lbResult);
            }, (err, offline) -> {
                if (seq != leaderboardRequestSeq) return;
                if (offline) playerSession.markOffline(err);
                menuRenderer.applyLeaderboardError(err, offline);
            });
        }
    }

    private void handleMenuAction(MenuOverlayRenderer.MenuAction action) {
        if (action == null || action == MenuOverlayRenderer.MenuAction.NONE) {
            return;
        }
        AssetManager.getInstance().playSound("sfx_menu_click");
        AssetManager.getInstance().updateMusicVolume();
        switch (action) {
            case OPEN_MAIN_MENU:
                appState = AppState.MAIN_MENU;
                menuRenderer.resetMainMenuState();
                break;
            case START_STAGE_1:
                if (!hasSeenPrologue) {
                    hasSeenPrologue = true;
                    enterPrologueCutscene();
                } else {
                    enterStage1LushCave();
                }
                break;
            case START_STAGE_2:
                isLevelComplete = false;
                enterStage2CrystalOvergrowth();
                break;
            case START_STAGE_3:
                isLevelComplete = false;
                enterStage2FakeDragon();
                break;
            case NEXT_LEVEL:
                isLevelComplete = false;
                if (activeStage == StageId.STAGE_1_LUSH_CAVE) {
                    enterStage2CrystalOvergrowth();
                } else {
                    enterStage1To2Transition();
                }
                break;
            case PLAY_AGAIN:
                isLevelComplete = false;
                if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                    enterStage2FakeDragon();
                } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    enterStage2CrystalOvergrowth();
                } else {
                    enterStage1LushCave();
                }
                break;
            case RESUME:
                isPaused = false;
                break;
            case RESTART_LEVEL:
                isPaused = false;
                if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
                    enterStage2FakeDragon();
                } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
                    enterStage2CrystalOvergrowth();
                } else {
                    enterStage1LushCave();
                }
                break;
            case DISPLAY_MODE_CHANGED:
                if (Gdx.graphics != null) {
                    resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
                }
                break;
            case QUIT_TO_MENU:
                enterMainMenu();
                break;
            case QUIT_APP:
                Gdx.app.exit();
                break;
            default:
                break;
        }
    }

    private void renderUnifiedHud() {
        boolean showUlt = isStage3Boss() || GameSettings.getInstance().hasShockwaveUltimate();
        String ultKey = GameSettings.getInstance().getKeybindName(GameSettings.Action.ULTIMATE);
        player.publishHudState(isStage3Boss(), showUlt, ultKey);

        if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
            if (fakeDragon != null) {
                fakeDragon.publishBossHudState();
            } else {
                stage1BossHud.bossAwake = false;
                stage1BossHud.bossHp = 0;
                stage1BossHud.bossMaxHp = 1;
                stage1BossHud.bossName = "Eocaecilia";
                stage1BossHud.bossBarColor.set(Color.SCARLET);
                stage1BossHud.bossFinisherLocked = false;
                stage1BossHud.bossShielded = false;
                stage1BossHud.remainingPillars = 0;
                GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_BOSS_UPDATED, stage1BossHud);
            }
        } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
            stage1BossHud.bossAwake = false;
            stage1BossHud.bossHp = 0;
            stage1BossHud.bossMaxHp = 1;
            stage1BossHud.bossName = "";
            stage1BossHud.bossFinisherLocked = false;
            stage1BossHud.bossShielded = false;
            stage1BossHud.remainingPillars = 0;
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_BOSS_UPDATED, stage1BossHud);
        } else {
            boolean bossAwake = waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING;
            stage1BossHud.bossAwake = bossAwake;
            stage1BossHud.bossHp = waveMantis.getHp();
            stage1BossHud.bossMaxHp = waveMantis.getMaxHP();
            stage1BossHud.bossName = waveMantis.getName();
            stage1BossHud.bossBarColor.set(COLOR_MANTIS_BOSS_BAR);
            stage1BossHud.bossFinisherLocked = false;
            stage1BossHud.bossShielded = false;
            stage1BossHud.remainingPillars = 0;
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_BOSS_UPDATED, stage1BossHud);
        }

        timerHudPayload.visible = (appState == AppState.PLAYING);
        timerHudPayload.elapsedMs = levelTimer.getElapsedMs();
        timerHudPayload.running = levelTimer.isRunning() && !isPaused && !isLevelComplete;
        timerHudPayload.completed = levelTimer.isCompleted();
        if (activeStage == StageId.STAGE_3_FAKE_DRAGON) {
            timerHudPayload.levelLabel = "STAGE 3";
        } else if (activeStage == StageId.STAGE_2_CRYSTAL_OVERGROWTH) {
            timerHudPayload.levelLabel = "STAGE 2";
        } else {
            timerHudPayload.levelLabel = "STAGE 1";
        }
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_TIMER_UPDATED, timerHudPayload);

        gameHud.render(batch);
    }

    private void renderStage1World(float px, float py) {
        // Ch. 6 Lush Caves background styleground stack & terrain
        atmosphere.renderBackground(batch, camera, stage);
        bgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);
        stage.render(batch, blockTexture);

        List<GrapplePoint> stage1Grapples = stage.getGrapplePoints();
        for (int i = 0, n = stage1Grapples.size(); i < n; i++) {
            GrapplePoint gp = stage1Grapples.get(i);
            gp.render(batch, blockTexture);
            gp.renderTether(batch, blockTexture, px, py);
        }

        LushCaveParallaxTextures.ensureLoaded();
        for (DashCrystal dc : stage.getDashCrystals()) {
            float cx = dc.getX();
            float cy = dc.getY() + dc.getBobOffset();
            float size = 1.0f;
            if (dc.isAvailable()) {
                float pulse = 0.78f + 0.22f * MathUtils.sin(visualTime * 4.5f + cx);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.35f, 1.0f, 0.76f, 0.28f * pulse);
                float glowSize = size * (1.32f + 0.08f * pulse);
                batch.draw(LushCaveParallaxTextures.dashCrystalFull,
                        cx - glowSize * 0.5f, cy - glowSize * 0.5f, glowSize, glowSize);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                batch.setColor(Color.WHITE);
                batch.draw(LushCaveParallaxTextures.dashCrystalFull,
                        cx - size * 0.5f, cy - size * 0.5f, size, size);
            } else {
                float progress = dc.getRespawnProgress();
                batch.setColor(0.55f, 0.96f, 0.84f, 0.32f + 0.38f * progress);
                batch.draw(LushCaveParallaxTextures.dashCrystalOutline,
                        cx - size * 0.5f, cy - size * 0.5f, size, size);
            }
        }
        PickaxePickup pickaxe = stage.getPickaxePickup();
        if (pickaxe != null && !pickaxe.isCollected() && LushCaveParallaxTextures.pickaxeItem != null) {
            float pxPick = pickaxe.getX();
            float pyPick = pickaxe.getY() + pickaxe.getBobOffset();
            float pulse = 0.78f + 0.22f * MathUtils.sin(visualTime * 4.2f);
            float size = 1.25f;
            float glowSize = size * (1.42f + 0.10f * pulse);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(0.98f, 0.84f, 0.36f, 0.32f * pulse);
            batch.draw(LushCaveParallaxTextures.pickaxeItem,
                    pxPick - glowSize * 0.5f, pyPick - glowSize * 0.5f, glowSize, glowSize);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            batch.setColor(Color.WHITE);
            batch.draw(LushCaveParallaxTextures.pickaxeItem,
                    pxPick - size * 0.5f, pyPick - size * 0.5f, size, size);
        }
        batch.setColor(Color.WHITE);

        for (Stalactite s : stage.getStalactites()) {
            if (s.isActive()) {
                s.render(batch, blockTexture);
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (r instanceof Barrels barrel) {
                if (barrel.isActive() || barrel.isPlayingBreakAnim()) {
                    barrel.render(batch, blockTexture);
                }
            } else if (r.isActive()) {
                r.render(batch, blockTexture);
            }
        }

        if (tutorialFrogs != null) {
            tutorialFrogs.renderFrogs(batch, camera, stage.getHints());
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                item.render(batch, blockTexture);
            }
        }
        batch.setColor(Color.WHITE);

        waveMantis.render(batch, blockTexture);
    }

    private void renderStage2Crystal(float px, float py) {
        if (crystalStage == null) return;
        CrystalOvergrowthTextures.ensureLoaded();
        CrystalOvergrowthTextures.renderBackground(
                batch, camera,
                crystalStage.getCrystalBlend(camera.position.x, camera.position.y),
                visualTime
        );
        bgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);
        crystalStage.render(batch, blockTexture);

        List<GrapplePoint> grapples = crystalStage.getGrapplePoints();
        for (int i = 0, n = grapples.size(); i < n; i++) {
            GrapplePoint gp = grapples.get(i);
            gp.render(batch, blockTexture);
            gp.renderTether(batch, blockTexture, px, py);
        }

        LushCaveParallaxTextures.ensureLoaded();
        for (DashCrystal dc : crystalStage.getDashCrystals()) {
            float cx = dc.getX();
            float cy = dc.getY() + dc.getBobOffset();
            float size = 1.0f;
            if (dc.isAvailable()) {
                float pulse = 0.78f + 0.22f * MathUtils.sin(visualTime * 4.5f + cx);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.35f, 1.0f, 0.76f, 0.28f * pulse);
                float glowSize = size * (1.32f + 0.08f * pulse);
                batch.draw(LushCaveParallaxTextures.dashCrystalFull,
                        cx - glowSize * 0.5f, cy - glowSize * 0.5f, glowSize, glowSize);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                batch.setColor(Color.WHITE);
                batch.draw(LushCaveParallaxTextures.dashCrystalFull,
                        cx - size * 0.5f, cy - size * 0.5f, size, size);
            } else {
                float progress = dc.getRespawnProgress();
                batch.setColor(0.55f, 0.96f, 0.84f, 0.32f + 0.38f * progress);
                batch.draw(LushCaveParallaxTextures.dashCrystalOutline,
                        cx - size * 0.5f, cy - size * 0.5f, size, size);
            }
        }
        batch.setColor(Color.WHITE);

        for (Stalactite s : crystalStage.getStalactites()) {
            if (s.isActive()) {
                s.render(batch, blockTexture);
            }
        }

        for (Rock r : crystalStage.getBreakables()) {
            if (r instanceof Barrels barrel) {
                if (barrel.isActive() || barrel.isPlayingBreakAnim()) {
                    barrel.render(batch, blockTexture);
                }
            } else if (r.isActive()) {
                r.render(batch, blockTexture);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderStage2World(float playerCenterX, float playerCenterY) {
        // Stage background artwork + cavern atmosphere behind terrain, particles & entities
        if (boxRoom.isTransitionOpen()) {
            atmosphere.renderBossTransitionBackdrop(batch, blockTexture, camera, boxRoom);
        } else {
            atmosphere.renderBossCavernBackdrop(
                batch, blockTexture, camera, boxRoom.getArenaBounds(), boxRoom.getCurrentLayout()
            );
        }
        bgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);

        boxRoom.render(batch, blockTexture);

        // Stage 1 foreground environmental particle layer (in front of terrain, strictly behind entities & UI)
        fgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);

        for (int i = 0, n = stage2GrapplePoints.size(); i < n; i++) {
            stage2GrapplePoints.get(i).render(batch, blockTexture);
        }
        for (int i = 0, n = stage2GrapplePoints.size(); i < n; i++) {
            stage2GrapplePoints.get(i).renderTether(batch, blockTexture, playerCenterX, playerCenterY);
        }

        for (Stalactite s : stage2Stalactites) {
            if (s.isActive()) {
                s.render(batch, blockTexture);
            }
        }

        for (Rock r : stage2Breakables) {
            if (r instanceof Barrels barrel) {
                if (barrel.isActive() || barrel.isPlayingBreakAnim()) {
                    barrel.render(batch, blockTexture);
                }
            } else if (r.isActive()) {
                r.render(batch, blockTexture);
            }
        }

        for (SpikeHazard spike : stage2SpikeHazards) {
            if (spike.isActive()) {
                spike.render(batch, blockTexture);
            }
        }

        for (LavaHazard lava : stage2LavaHazards) {
            if (lava.isActive()) {
                lava.render(batch, blockTexture);
            }
        }

        for (PlayerBomb bomb : playerBombs) {
            if (bomb.isActive()) {
                bomb.render(batch, blockTexture);
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                item.render(batch, blockTexture);
            }
        }

        renderFakeDragonAndProjectiles();
        batch.setColor(Color.WHITE);
    }

    // ------------------------------------------------------------------ //
    //  Stage 1 Simulation & Collisions (LushCaveStage + WaveMantis)
    // ------------------------------------------------------------------ //

    private void stepStage1Simulation(float dt) {
        if (stage.consumeSolidsDirty()) {
            player.getMotor().setSolids(stage.getBlocks());
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        LushCaveStage.Room currentRoom = stage.findRoomAt(px, py);
        if (currentRoom != null && !stageIntro.isActive()) {
            player.setSpawnPosition(currentRoom.spawnX, currentRoom.spawnY);
            if (currentRoom != cameraFollow.getCurrentRoom()) {
                cameraFollow.transitionToRoom(currentRoom);
            }
        }

        if (!stage.isArenaLocked()
                && waveMantis.getState() == WaveMantis.State.SLEEPING
                && stage.isInArena(px, py)
                && px >= stage.getArenaTriggerX()
                && !stageIntro.isActive()) {
            stage.lockArena();
            if (stage.consumeSolidsDirty()) {
                player.getMotor().setSolids(stage.getBlocks());
            }
            player.setIntroLocked(true);
            levelTimer.pause();
            stageIntro.startBossReveal(
                    waveMantis.getCenterX(), waveMantis.getCenterY(),
                    0.85f, 1.5f,
                    "WAVE MANTIS", "GUARDIAN OF THE LUSH CAVE",
                    () -> {
                        AssetManager.getInstance().playSound("sfx_boss_roar");
                        AssetManager.getInstance().playMusic("bgm_boss");
                        cameraFollow.addTrauma(0.35f);
                    },
                    () -> {
                        player.setIntroLocked(false);
                        visuals.setIntroAnimOverride(null);
                        waveMantis.activate();
                        levelTimer.resume();
                    }
            );
        }

        updateGrappleNetwork(stage.getGrapplePoints(), dt, px, py);

        boolean isGrappling = player.getStateMachine().getCurrentState() == player.getGrappleState();
        if (isGrappling && !wasGrappling) {
            lastEngagedGrapple = player.getGrappleState().getActiveTarget();
            AssetManager.getInstance().playSound("sfx_grapple");
            emitSparkBurst(px, py, COLOR_GRAPPLE_SPARK, Color.WHITE, 12);
            if (lastEngagedGrapple != null) {
                emitSparkBurst(lastEngagedGrapple.getCenter().x, lastEngagedGrapple.getCenter().y,
                        COLOR_POGO_START, COLOR_GRAPPLE_SPARK_END, 10);
            }
        } else if (!isGrappling && wasGrappling) {
            emitSparkBurst(px, py, COLOR_GRAPPLE_RELEASE, Color.WHITE, 10);
            lastEngagedGrapple = null;
        }
        wasGrappling = isGrappling;

        stalactiteDustTimer -= dt;
        boolean emitStalactiteDust = stalactiteDustTimer <= 0f;
        if (emitStalactiteDust) stalactiteDustTimer = 0.055f;

        for (Stalactite s : stage.getStalactites()) {
            if (!s.isActive()) {
                if (stage.isInArena(s.getInitialX(), s.getInitialY()) && waveMantis.isAlive()) {
                    float timer = arenaStalactiteRespawnTimers.getOrDefault(s, 6.5f) - dt;
                    if (timer <= 0f) {
                        s.reset();
                        arenaStalactiteRespawnTimers.remove(s);
                    } else {
                        arenaStalactiteRespawnTimers.put(s, timer);
                    }
                }
                continue;
            }
            if (!stageIntro.isActive()
                    && !s.isTriggered()
                    && !stage.isInArena(s.getInitialX(), s.getInitialY())
                    && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.8f
                    && py < s.getY()
                    && (s.getY() - py) < 15.0f
                    && stage.findRoomAt(s.getInitialX(), s.getInitialY()) == currentRoom) {
                s.trigger();
            }
            s.update(dt, stage.getBlocks());
            if (emitStalactiteDust && s.isTriggered() && !s.isFalling()) {
                particles.emitDust(
                        s.getX() + MathUtils.random(0.05f, s.getWidth() - 0.05f),
                        s.getY(),
                        MathUtils.random(-0.5f, 0.5f), MathUtils.random(-2.2f, -0.8f),
                        MathUtils.random(0.10f, 0.16f), MathUtils.random(0.25f, 0.42f),
                        COLOR_STALACTITE_DUST
                );
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (r.isActive()) {
                r.update(dt);
            } else if (r instanceof Barrels barrel) {
                barrel.tickBreakAnim(dt);
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                item.update(dt);
            }
        }

        waveMantis.updateBoss(dt, px, py);
        if (waveMantis.consumePhase2RoarEvent()) {
            AssetManager.getInstance().playSound("sfx_boss_roar");
            cameraFollow.addTrauma(0.55f);
            vfx.triggerImpactRing(waveMantis.getCenterX(), waveMantis.getCenterY(),
                    COLOR_MANTIS_BOSS_BAR, 5.2f, 0.42f);
            emitSparkBurst(waveMantis.getCenterX(), waveMantis.getCenterY(),
                    COLOR_MANTIS_BOSS_BAR, COLOR_CYAN_SPARK, 22);
        }
        float tremorX = waveMantis.consumeArenaTremorX();
        if (!Float.isNaN(tremorX)) {
            cameraFollow.addTrauma(0.30f);
            for (Stalactite s : stage.getStalactites()) {
                if (s.isActive() && !s.isTriggered()
                        && stage.isInArena(s.getInitialX(), s.getInitialY())
                        && Math.abs((s.getX() + s.getWidth() * 0.5f) - tremorX) <= 8.5f) {
                    s.trigger();
                }
            }
        }
        emitWaveMantisParticles(dt);

        player.stepPhysics(dt);
        tryActivateShockwaveUltimate();
        // Drain any bombs dropped in Stage 1 so they don't accumulate across stages
        player.drainDroppedBombs();

        // Check Abyssal Chasm plunge trigger -> open Stage 1 Level Complete + Leaderboard overlay
        if (!isLevelComplete
                && stage.isInStage2Trigger(player.getMotor().getPosition().x, player.getMotor().getPosition().y)) {
            levelTimer.stopOnComplete();
            openLevelCompleteOverlay(LevelIds.STAGE_1_TUTORIAL, "STAGE 1: LUSH CAVERNS (TUTORIAL)", true);
            return;
        }

        if (!stageIntro.isActive()) {
            checkStage1Collisions();
        }

        PickaxePickup pickaxe = stage.getPickaxePickup();
        if (pickaxe != null && pickaxe.tryCollect(player)) {
            AssetManager.getInstance().playSound("sfx_pickaxe_pickup");
            vfx.triggerHitStop(0.10f);
            cameraFollow.addTrauma(0.30f);
            particles.emitRing(pickaxe.getX(), pickaxe.getY(), 0.25f, 2.6f, 0.16f, 0.36f, COLOR_CYAN_SPARK);
            for (int i = 0; i < 16; i++) {
                float ang = MathUtils.random(0f, MathUtils.PI2);
                float spd = MathUtils.random(2.5f, 7.5f);
                particles.emitSpark(
                        pickaxe.getX(), pickaxe.getY(),
                        MathUtils.cos(ang) * spd, MathUtils.sin(ang) * spd + 1.5f,
                        MathUtils.random(0.10f, 0.18f), 0.45f,
                        COLOR_SWING_SPARK_START, COLOR_CYAN_SPARK, true
                );
            }
            showBanner("ANCIENT PICKAXE", "PRESS [F] TO SWING & MINE", 3.2f);
        }

        stage.update(dt);
        if (stage.consumeSolidsDirty()) {
            player.getMotor().setSolids(stage.getBlocks());
        }
    }

    // ------------------------------------------------------------------ //
    //  Stage 2 Simulation & Collisions (CrystalOvergrowthStage)
    // ------------------------------------------------------------------ //

    private void stepStage2CrystalSimulation(float dt) {
        if (crystalStage == null) return;
        if (crystalStage.consumeSolidsDirty()) {
            player.getMotor().setSolids(crystalStage.getBlocks());
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        LushCaveStage.Room currentRoom = crystalStage.findRoomAt(px, py);
        if (currentRoom != null && !stageIntro.isActive()) {
            player.setSpawnPosition(currentRoom.spawnX, currentRoom.spawnY);
            if (currentRoom != cameraFollow.getCurrentRoom()) {
                cameraFollow.transitionToRoom(currentRoom);
            }
        }

        updateGrappleNetwork(crystalStage.getGrapplePoints(), dt, px, py);

        boolean isGrappling = player.getStateMachine().getCurrentState() == player.getGrappleState();
        if (isGrappling && !wasGrappling) {
            lastEngagedGrapple = player.getGrappleState().getActiveTarget();
            AssetManager.getInstance().playSound("sfx_grapple", 1.0f, MathUtils.random(0.93f, 1.07f));
            emitSparkBurst(px, py, COLOR_GRAPPLE_SPARK, Color.WHITE, 12);
            if (lastEngagedGrapple != null) {
                emitSparkBurst(lastEngagedGrapple.getCenter().x, lastEngagedGrapple.getCenter().y,
                        COLOR_POGO_START, COLOR_GRAPPLE_SPARK_END, 10);
            }
        } else if (!isGrappling && wasGrappling) {
            emitSparkBurst(px, py, COLOR_GRAPPLE_RELEASE, Color.WHITE, 10);
            lastEngagedGrapple = null;
        }
        wasGrappling = isGrappling;

        stalactiteDustTimer -= dt;
        boolean emitStalactiteDust = stalactiteDustTimer <= 0f;
        if (emitStalactiteDust) stalactiteDustTimer = 0.055f;

        for (Stalactite s : crystalStage.getStalactites()) {
            if (!s.isActive()) continue;
            if (!stageIntro.isActive()
                    && !s.isTriggered()
                    && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.8f
                    && py < s.getY()
                    && (s.getY() - py) < 15.0f
                    && crystalStage.findRoomAt(s.getInitialX(), s.getInitialY()) == currentRoom) {
                s.trigger();
            }
            s.update(dt, crystalStage.getBlocks());
            if (emitStalactiteDust && s.isTriggered() && !s.isFalling()) {
                particles.emitDust(
                        s.getX() + MathUtils.random(0.05f, s.getWidth() - 0.05f),
                        s.getY(),
                        MathUtils.random(-0.5f, 0.5f), MathUtils.random(-2.2f, -0.8f),
                        MathUtils.random(0.10f, 0.16f), MathUtils.random(0.25f, 0.42f),
                        COLOR_STALACTITE_DUST
                );
            }
        }

        for (Rock r : crystalStage.getBreakables()) {
            if (r.isActive()) {
                r.update(dt);
            } else if (r instanceof Barrels barrel) {
                barrel.tickBreakAnim(dt);
            }
        }

        player.stepPhysics(dt);
        tryActivateShockwaveUltimate();
        player.drainDroppedBombs();

        if (!isLevelComplete
                && crystalStage.isInStage3Trigger(player.getMotor().getPosition().x, player.getMotor().getPosition().y)) {
            levelTimer.stopOnComplete();
            openLevelCompleteOverlay(LevelIds.STAGE_2_CRYSTAL_OVERGROWTH, "STAGE 2: CRYSTAL OVERGROWTH", true);
            return;
        }

        if (!stageIntro.isActive()) {
            checkStage2CrystalCollisions(dt);
        }

        crystalStage.update(dt);
        if (crystalStage.consumeSolidsDirty()) {
            player.getMotor().setSolids(crystalStage.getBlocks());
        }
    }

    private void triggerCrystalInstantDeath() {
        AssetManager.getInstance().playSound("sfx_dead");
        cameraFollow.addTrauma(0.55f);
        float deathX = player.getMotor().getPosition().x;
        float deathY = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        LushCaveStage.Room room = crystalStage.findRoomAt(deathX, deathY);
        float spawnX = (room != null) ? room.spawnX : crystalStage.getStartSpawnX();
        float spawnY = (room != null) ? room.spawnY : crystalStage.getStartSpawnY();
        emitSparkBurst(deathX, deathY, COLOR_CYAN_SPARK, Color.WHITE, 18);
        vfx.triggerDeathBurst(deathX, deathY, () -> {
            crystalStage.resetRoomInteractables(room);
            if (crystalStage.consumeSolidsDirty()) {
                player.getMotor().setSolids(crystalStage.getBlocks());
            }
            handlingControlledRespawn = true;
            player.respawnAt(spawnX, spawnY);
            handlingControlledRespawn = false;
        });
    }

    private void checkStage2CrystalCollisions(float dt) {
        Rectangle playerCore = player.getCoreHitbox();
        Rectangle swingRect = player.getActiveSwingHitbox(scratchSwingRect);
        boolean inHazard = false;

        if (crystalStage.isPlayerHittingSpike(playerCore)) {
            inHazard = true;
            triggerCrystalInstantDeath();
            return;
        }

        for (DashCrystal crystal : crystalStage.getDashCrystals()) {
            if (crystal.tryCollect(player)) {
                AssetManager.getInstance().playSound("sfx_crystal", 1.0f, MathUtils.random(0.93f, 1.07f));
                vfx.triggerHitStop(0.045f);
                cameraFollow.addTrauma(0.22f);
                vfx.triggerImpactRing(crystal.getX(), crystal.getY() + crystal.getBobOffset(),
                        COLOR_CLAW_GREEN, 1.65f, 0.22f);
                emitCrystalShatterBurst(crystal.getX(), crystal.getY() + crystal.getBobOffset());
            }
        }

        for (Stalactite s : crystalStage.getStalactites()) {
            if (!s.isActive()) continue;
            Rectangle sBounds = s.getCoreHitbox();

            if (s.isFalling()) {
                boolean hitBreakable = false;
                for (Rock r : crystalStage.getBreakables()) {
                    if (!r.isActive()) continue;
                    if (sBounds.overlaps(r.getCoreHitbox())) {
                        float rx = r.getX() + r.getWidth() * 0.5f;
                        float ry = r.getY() + r.getHeight() * 0.5f;
                        if (r instanceof Barrels barrel) {
                            barrel.onHeavyImpact();
                        } else {
                            r.takeHit(Math.max(1, r.getHealth()));
                        }
                        vfx.triggerHitStop(0.055f);
                        cameraFollow.addTrauma(0.42f);
                        vfx.triggerImpactRing(rx, ry, Color.CYAN, 2.4f, 0.26f);
                        emitShatterBurst(rx, ry, COLOR_ROCK_BREAK, 14);
                        s.onGroundHit();
                        hitBreakable = true;
                        break;
                    }
                }
                if (hitBreakable) {
                    continue;
                }
            }

            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(sBounds)) {
                if (!s.isTriggered()) {
                    s.trigger();
                } else if (s.isPogoable()) {
                    player.getSwingState().onSwingHit(true);
                }
            } else if (s.isFalling() && playerCore.overlaps(sBounds)) {
                s.onGroundHit();
                triggerCrystalInstantDeath();
                return;
            }
        }

        for (Rock r : crystalStage.getBreakables()) {
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                vfx.triggerHitStop(0.03f);
                cameraFollow.addTrauma(0.2f);
            } else if (playerCore.overlaps(rBounds)) {
                r.onCollision(player);
            }
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        for (CrystalOvergrowthStage.Strawberry sb : crystalStage.getStrawberries()) {
            if (sb.tryCollect(dt, px, py, player.isGrounded(), inHazard)) {
                AssetManager.getInstance().playSound("sfx_crystal", 1.0f, MathUtils.random(0.93f, 1.07f));
                vfx.triggerImpactRing(sb.getX(), sb.getY(), COLOR_MANTIS_BOSS_BAR, 2.2f, 0.28f);
                emitSparkBurst(sb.getX(), sb.getY(), COLOR_MANTIS_BOSS_BAR, Color.GOLD, 18);
            }
        }
    }

    private void emitWaveMantisParticles(float dt) {
        if (!waveMantis.isAlive() || waveMantis.getState() == WaveMantis.State.SLEEPING) return;

        bossParticleTimer -= dt;
        boolean tick = bossParticleTimer <= 0f;
        if (tick) bossParticleTimer = 0.045f;

        WaveMantis.State st = waveMantis.getState();
        if (tick) {
            if (st == WaveMantis.State.DASH_WINDUP) {
                float angle = MathUtils.random(0f, MathUtils.PI2);
                float dist = MathUtils.random(1.2f, 2.4f);
                float sx = waveMantis.getCenterX() + MathUtils.cos(angle) * dist;
                float sy = waveMantis.getCenterY() + MathUtils.sin(angle) * dist;
                particles.emitSpark(
                        sx, sy,
                        (waveMantis.getCenterX() - sx) * 3.5f, (waveMantis.getCenterY() - sy) * 3.5f,
                        MathUtils.random(0.11f, 0.18f), 0.25f,
                        COLOR_WINDUP_GOLD, Color.WHITE, true
                );
            } else if (st == WaveMantis.State.DASH_ATTACK) {
                for (int i = 0; i < 2; i++) {
                    particles.emitSpark(
                            waveMantis.getCenterX() + MathUtils.random(-0.5f, 0.5f),
                            waveMantis.getY() + MathUtils.random(0.2f, waveMantis.getHeight() - 0.2f),
                            MathUtils.random(-3.5f, 3.5f), MathUtils.random(0.5f, 2.5f),
                            MathUtils.random(0.13f, 0.22f), 0.24f,
                            COLOR_DASH_ORANGE, COLOR_DASH_END,
                            true
                    );
                }
            } else if (st == WaveMantis.State.DAZED) {
                float orbitAngle = visualTime * 6.5f;
                float ox = waveMantis.getCenterX() + MathUtils.cos(orbitAngle) * 0.85f;
                float oy = waveMantis.getY() + waveMantis.getHeight() + 0.45f + MathUtils.sin(orbitAngle) * 0.18f;
                particles.emitSpark(
                        ox, oy,
                        MathUtils.random(-0.4f, 0.4f), MathUtils.random(0.4f, 1.0f),
                        MathUtils.random(0.10f, 0.16f), 0.26f,
                        COLOR_DAZED_ORB_START, COLOR_DAZED_ORB_END,
                        false
                );
            }

            for (WaveMantis.Shockwave sw : waveMantis.getShockwaves()) {
                if (!sw.active) continue;
                particles.emitSpark(
                        sw.x + sw.width * 0.5f, sw.y + 0.18f,
                        -Math.signum(sw.vx) * MathUtils.random(1.0f, 3.0f), MathUtils.random(1.2f, 3.4f),
                        MathUtils.random(0.10f, 0.17f), 0.25f,
                        COLOR_SHOCKWAVE_TEAL, Color.WHITE, true
                );
            }
        }
    }

    private void checkStage1Collisions() {
        Rectangle playerCore = player.getCoreHitbox();
        Rectangle swingRect = player.getActiveSwingHitbox(scratchSwingRect);

        for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
            if (playerCore.overlaps(spike.bounds)) {
                AssetManager.getInstance().playSound("sfx_dead");
                cameraFollow.addTrauma(0.55f);
                float deathX = player.getMotor().getPosition().x;
                float deathY = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                LushCaveStage.Room room = stage.findRoomAt(deathX, deathY);
                float spawnX = (room != null) ? room.spawnX : stage.getStartSpawnX();
                float spawnY = (room != null) ? room.spawnY : stage.getStartSpawnY();
                emitSparkBurst(deathX, deathY, COLOR_CYAN_SPARK, Color.WHITE, 18);
                vfx.triggerDeathBurst(deathX, deathY, () -> {
                    resetRoomState(room);
                    handlingControlledRespawn = true;
                    player.respawnAt(spawnX, spawnY);
                    handlingControlledRespawn = false;
                });
                return;
            }
        }

        // Player vs DashCrystals (Celeste Ch. 6 dash + stamina refill)
        for (DashCrystal crystal : stage.getDashCrystals()) {
            if (crystal.tryCollect(player)) {
                AssetManager.getInstance().playSound("sfx_crystal");
                vfx.triggerHitStop(0.045f);
                cameraFollow.addTrauma(0.22f);
                vfx.triggerImpactRing(crystal.getX(), crystal.getY() + crystal.getBobOffset(),
                        COLOR_CLAW_GREEN, 1.65f, 0.22f);
                emitCrystalShatterBurst(crystal.getX(), crystal.getY() + crystal.getBobOffset());
            }
        }

        for (Stalactite s : stage.getStalactites()) {
            if (!s.isActive()) continue;
            Rectangle sBounds = s.getCoreHitbox();

            if (s.isFalling() && waveMantis.isAlive() && sBounds.overlaps(waveMantis.getCoreHitbox())) {
                if (waveMantis.onStalactiteHit()) {
                    vfx.triggerHitStop(0.12f);
                    cameraFollow.addTrauma(0.85f);
                    vfx.triggerImpactRing(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.ORANGE, 3.8f, 0.32f);
                    emitShatterBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), COLOR_STALACTITE_DEBRIS, 14);
                    emitSparkBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.ORANGE, Color.YELLOW, 18);
                }
                s.onGroundHit();
                continue;
            }

            // Falling stalactite shatters Barrels / Rock underneath (e.g. R7 tutorial stalactite over Barrel)
            if (s.isFalling()) {
                boolean hitBreakable = false;
                for (Rock r : stage.getBreakables()) {
                    if (!r.isActive()) continue;
                    if (sBounds.overlaps(r.getCoreHitbox())) {
                        float rx = r.getX() + r.getWidth() * 0.5f;
                        float ry = r.getY() + r.getHeight() * 0.5f;
                        if (r instanceof Barrels barrel) {
                            barrel.onHeavyImpact();
                        } else {
                            r.takeHit(Math.max(1, r.getHealth()));
                        }
                        vfx.triggerHitStop(0.055f);
                        cameraFollow.addTrauma(0.42f);
                        vfx.triggerImpactRing(rx, ry, Color.ORANGE, 2.4f, 0.26f);
                        emitShatterBurst(rx, ry, COLOR_ROCK_BREAK, 14);
                        s.onGroundHit();
                        hitBreakable = true;
                        break;
                    }
                }
                if (hitBreakable) {
                    continue;
                }
            }

            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(sBounds)) {
                if (!s.isTriggered()) {
                    s.trigger();
                } else if (s.isPogoable()) {
                    player.getSwingState().onSwingHit(true);
                }
            } else if (s.isFalling() && playerCore.overlaps(sBounds)) {
                s.onCollision(player);
                if (playerHurtCooldown <= 0f) {
                    onStage1PlayerHit(s.getX() + s.getWidth() * 0.5f);
                }
            }
        }

        if (waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING) {
            if (swingRect != null) {
                if (waveMantis.tryParry(swingRect)) {
                    player.getSwingState().onSwingHit(false);
                } else if (swingRect.overlaps(waveMantis.getCoreHitbox()) && waveMantis.onPlayerSwingHit()) {
                    vfx.triggerHitStop(0.045f);
                    cameraFollow.addTrauma(0.28f);
                    emitSparkBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.WHITE, COLOR_PARRY_HIT_END, 10);
                    player.getSwingState().onSwingHit(false);
                }
            }

            if (playerHurtCooldown <= 0f) {
                for (WaveMantis.Shockwave sw : waveMantis.getShockwaves()) {
                    if (playerCore.overlaps(sw.getBounds())) {
                        onStage1PlayerHit(sw.x + sw.width * 0.5f);
                        break;
                    }
                }
                if (playerHurtCooldown <= 0f && waveMantis.getState() != WaveMantis.State.DAZED
                        && playerCore.overlaps(waveMantis.getCoreHitbox())) {
                    onStage1PlayerHit(waveMantis.getCenterX());
                }
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                vfx.triggerHitStop(0.03f);
                cameraFollow.addTrauma(0.2f);
            } else if (playerCore.overlaps(rBounds)) {
                r.onCollision(player);
            }
        }

        for (Item item : activeItems) {
            if (!item.isActive()) continue;
            if (playerCore.overlaps(item.getCoreHitbox())) {
                item.onCollision(player);
            }
        }
    }

    private void resetRoomState(LushCaveStage.Room room) {
        if (room != null) {
            stage.resetRoomInteractables(room);
            if (stage.consumeSolidsDirty()) {
                player.getMotor().setSolids(stage.getBlocks());
            }
            if (tutorialFrogs != null) {
                tutorialFrogs.resetRoom(room);
            }
            List<GrapplePoint> stage1Grapples = stage.getGrapplePoints();
            for (int i = 0, n = stage1Grapples.size(); i < n; i++) {
                stage1Grapples.get(i).resetCooldown();
            }

            Iterator<Map.Entry<Stalactite, Float>> timerIt = arenaStalactiteRespawnTimers.entrySet().iterator();
            while (timerIt.hasNext()) {
                Stalactite s = timerIt.next().getKey();
                if (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX) {
                    timerIt.remove();
                }
            }

            Iterator<Item> itemIt = activeItems.iterator();
            while (itemIt.hasNext()) {
                Item item = itemIt.next();
                if (item.getItemTypeEnum() != ItemType.MANTIS_CLAW
                        && item.getX() >= room.minX && item.getX() < room.maxX) {
                    itemIt.remove();
                }
            }
        }
        // Reset all DashCrystals cleanly on any player respawn
        for (DashCrystal crystal : stage.getDashCrystals()) {
            crystal.reset();
        }
    }

    private void onStage1PlayerHit(float sourceX) {
        if (!player.tryTakeDamage(1)) {
            return;
        }
        playerHurtCooldown = 0.85f;
        AssetManager.getInstance().playSound("sfx_hurt");
        vfx.triggerHitStop(0.07f);
        vfx.triggerScreenFlash(COLOR_HURT_FLASH, 0.35f, 0.2f);
        cameraFollow.addTrauma(0.42f);

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        emitSparkBurst(px, py, COLOR_HURT_SPARK, Color.WHITE, 14);

        float pushDir = (px < sourceX) ? -1.0f : 1.0f;
        player.getVelocity().set(pushDir * 9.0f, 7.5f);

        if (player.getHp() <= 0) {
            AssetManager.getInstance().playSound("sfx_dead");
            cameraFollow.addTrauma(0.55f);
            emitSparkBurst(px, py, COLOR_DEATH_RED, COLOR_DEATH_CYAN_FADE, 26);
            LushCaveStage.Room currentRoom = stage.findRoomAt(px, py);
            boolean inBossArena = stage.isArenaLocked()
                    || currentRoom == stage.getArenaRoom()
                    || stage.isInArena(px, py);
            if (inBossArena) {
                showBanner("DEFEATED", "RETRYING WAVE MANTIS ARENA", 1.15f);
                vfx.triggerDeathBurst(px, py, 0.85f, this::executeArenaRetry);
            } else {
                LushCaveStage.Room respawnRoom = (currentRoom != null) ? currentRoom : stage.getStartRoom();
                showBanner("DEFEATED", "RESPAWNING IN " + respawnRoom.name.toUpperCase(), 1.15f);
                vfx.triggerDeathBurst(px, py, 0.85f, () -> executeRoomHealthRespawn(respawnRoom));
            }
        }
    }

    private void executeRoomHealthRespawn(LushCaveStage.Room room) {
        LushCaveStage.Room targetRoom = (room != null) ? room : stage.getStartRoom();
        resetRoomState(targetRoom);
        player.resetHealth();
        playerHurtCooldown = 0f;
        handlingControlledRespawn = true;
        player.respawnAt(targetRoom.spawnX, targetRoom.spawnY);
        handlingControlledRespawn = false;
        if (targetRoom != cameraFollow.getCurrentRoom()) {
            cameraFollow.setInitialRoom(targetRoom);
        } else {
            cameraFollow.snapToTarget();
        }
    }

    private void executeArenaRetry() {
        stageIntro.reset();
        player.setIntroLocked(false);
        visuals.setIntroAnimOverride(null);
        particles.clear();
        bgParticles.clear();
        fgParticles.clear();
        LushCaveStage.Room arenaRoom = stage.getArenaRoom();
        resetRoomState(arenaRoom);
        if (waveMantis.isAlive() || waveMantis.getState() != WaveMantis.State.DEFEATED) {
            waveMantis.reset();
            stage.resetArena();
            if (stage.consumeSolidsDirty()) {
                player.getMotor().setSolids(stage.getBlocks());
            }
        }
        player.resetHealth();
        playerHurtCooldown = 0f;
        handlingControlledRespawn = true;
        player.respawnAt(arenaRoom.spawnX, arenaRoom.spawnY);
        handlingControlledRespawn = false;
        cameraFollow.setInitialRoom(arenaRoom);
        AssetManager.getInstance().playMusic("bgm_lush_cave");
    }

    private void emitCrystalShatterBurst(float x, float y) {
        if (particles == null) return;
        for (int i = 0; i < 14; i++) {
            float angle = (i / 14.0f) * MathUtils.PI2 + MathUtils.random(-0.18f, 0.18f);
            float spd = MathUtils.random(3.4f, 8.8f);
            boolean mint = (i % 3 != 0);
            Color startCol = mint ? COLOR_CRYSTAL_SHATTER_MINT : COLOR_CRYSTAL_SHATTER_PALE;
            Color endCol = COLOR_CRYSTAL_SHATTER_END;
            particles.spawnFull(
                    x + MathUtils.random(-0.15f, 0.15f),
                    y + MathUtils.random(-0.15f, 0.15f),
                    MathUtils.cos(angle) * spd,
                    MathUtils.sin(angle) * spd,
                    0f, -9.0f, 2.4f,
                    MathUtils.random(0.24f, 0.44f),
                    MathUtils.random(0.13f, 0.22f), 0.03f,
                    1.0f, 45f, MathUtils.random(-180f, 180f),
                    startCol, endCol,
                    0f, 0f, true, ParticleSystem.Shape.DIAMOND
            );
        }
    }

    // ------------------------------------------------------------------ //
    //  Stage 2 Simulation & Collisions (BoxRoom + FakeDragon)
    // ------------------------------------------------------------------ //

    private void syncBossPlayerViewBounds() {
        if (fakeDragon != null && camera != null) {
            float viewW = camera.viewportWidth * camera.zoom;
            float viewH = camera.viewportHeight * camera.zoom;
            fakeDragon.setPlayerViewBounds(
                camera.position.x - viewW * 0.5f,
                camera.position.y - viewH * 0.5f,
                viewW,
                viewH
            );
        }
    }

    private void stepStage2Simulation(float dt) {
        // Boss combat is halted while the player death state is playing out
        if (bossSession.isPlayerDead()) {
            return;
        }
        int epoch = stage2LayoutEpoch;
        syncBossPlayerViewBounds();

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        updateGrappleNetwork(stage2GrapplePoints, dt, px, py);

        for (int i = 0; i < stage2Stalactites.size(); i++) {
            Stalactite s = stage2Stalactites.get(i);
            if (!s.isActive()) continue;
            if (s instanceof RegeneratingStalactite rs) {
                if (!stageIntro.isActive()) {
                    rs.checkProximityTrigger(px, py);
                }
                rs.update(dt);
            } else {
                if (!stageIntro.isActive()
                        && !s.isTriggered()
                        && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.5f
                        && py < s.getY()) {
                    s.trigger();
                }
                s.update(dt, boxRoom.getBlocks());
            }
            if (stage2LayoutEpoch != epoch) {
                return;
            }
        }

        for (int i = 0; i < stage2Breakables.size(); i++) {
            Rock r = stage2Breakables.get(i);
            if (r.isActive()) {
                r.update(dt);
                if (stage2LayoutEpoch != epoch) {
                    return;
                }
            } else if (r instanceof Barrels barrel) {
                if (!barrel.hasDetonated()) {
                    barrel.detonate(fakeDragon, bulletManager);
                    if (stage2LayoutEpoch != epoch) {
                        return;
                    }
                } else if (barrel.tickRespawn(dt)) {
                    Vector2 spawnPos = boxRoom.findValidBarrelSpawn(player, stage2SpikeHazards, stage2Breakables);
                    barrel.respawnAt(spawnPos.x, spawnPos.y);
                }
            }
        }

        for (int i = 0; i < activeItems.size(); i++) {
            Item item = activeItems.get(i);
            if (item.isActive()) {
                item.update(dt);
            }
        }

        for (int i = 0; i < stage2LavaHazards.size(); i++) {
            LavaHazard lava = stage2LavaHazards.get(i);
            if (lava.isActive()) {
                lava.update(dt);
            }
        }

        player.stepPhysics(dt);
        tryActivateShockwaveUltimate();

        List<PlayerBomb> droppedBombs = player.drainDroppedBombs();
        for (int i = 0; i < droppedBombs.size(); i++) {
            PlayerBomb dropped = droppedBombs.get(i);
            dropped.setSolids(boxRoom.getBlocks());
            playerBombs.add(dropped);
        }

        for (int i = playerBombs.size() - 1; i >= 0; i--) {
            if (i >= playerBombs.size()) {
                i = playerBombs.size();
                continue;
            }
            PlayerBomb bomb = playerBombs.get(i);
            bomb.update(dt);
            if (bomb.isReadyToDetonate()) {
                AssetManager.getInstance().playSound("sfx_explosion");
                bomb.detonate(fakeDragon, stage2Breakables, bulletManager);
                if (stage2LayoutEpoch != epoch) {
                    return;
                }
            }
            if (!bomb.isActive() || bomb.hasDetonated()) {
                if (i < playerBombs.size() && playerBombs.get(i) == bomb) {
                    playerBombs.remove(i);
                } else {
                    playerBombs.remove(bomb);
                }
            }
        }

        if (fakeDragon != null && fakeDragon.isActive() && (stageIntro == null || !stageIntro.isActive())) {
            syncBossPlayerViewBounds();
            fakeDragon.updateBoss(dt, player, bulletManager);
            if (boxRoom != null && boxRoom.isTransitionOpen()
                    && fakeDragon.getTransitionState() == FakeDragon.BossTransitionState.TRAVERSE_AND_SMASH) {
                int shattered = boxRoom.shatterBarrierTilesNear(
                        fakeDragon.getHeadCenterX(), fakeDragon.getHeadCenterY(), 5.0f
                );
                if (shattered > 0) {
                    player.getMotor().setSolids(boxRoom.getBlocks());
                    fakeDragon.setArenaSolids(boxRoom.getBlocks());
                }
            }
            bossSession.recordStage(fakeDragon.getCurrentStage());
            syncShieldPillars();
        }
        bulletManager.update(dt);

        if (!stageIntro.isActive()) {
            checkStage2Collisions();
        }

        // Checkpoint tracking (stage may also advance from this frame's damage) & player death
        if (fakeDragon != null) {
            bossSession.recordStage(fakeDragon.getCurrentStage());
        }
        if (!player.isAlive() && bossSession.getState() == BossArenaSession.State.FIGHTING) {
            handleBossPlayerDeath();
        }
    }

    private void checkStage2Collisions() {
        int epoch = stage2LayoutEpoch;
        Rectangle playerCore = player.getCoreHitbox();
        boolean transitionProtected = player.isGrabbedByBoss()
                || (fakeDragon != null && fakeDragon.isTransitionInvulnerable());
        Rectangle swingRect = player.getActiveSwingHitbox(scratchSwingRect);
        if (swingRect != null && bulletManager != null) {
            bulletManager.clearEnemyBulletsInRect(swingRect);
        }

        for (int i = 0; i < stage2Stalactites.size(); i++) {
            Stalactite s = stage2Stalactites.get(i);
            if (!s.isActive()) continue;
            if (s instanceof RegeneratingStalactite rs) {
                if (rs.getState() != RegeneratingStalactite.State.FALLING) continue;
            } else if (!s.isFalling()) {
                continue;
            }
            Rectangle sBounds = s.getCoreHitbox();
            boolean stalactiteConsumed = false;

            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(sBounds)) {
                if (s.isPogoable()) {
                    player.getSwingState().onSwingHit(true);
                }
            } else if (!transitionProtected && playerCore.overlaps(sBounds)) {
                s.onCollision(player);
                stalactiteConsumed = true;
                if (stage2LayoutEpoch != epoch) return;
            } else if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()
                    && fakeDragon.overlapsBroadPhase(sBounds)) {
                List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
                for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                    if (sBounds.overlaps(bossBoxes.get(bIdx))) {
                        s.onCollision(fakeDragon);
                        stalactiteConsumed = true;
                        break;
                    }
                }
                if (stage2LayoutEpoch != epoch) return;
            }

            if (!stalactiteConsumed) {
                for (int rIdx = 0; rIdx < stage2Breakables.size(); rIdx++) {
                    Rock r = stage2Breakables.get(rIdx);
                    if (r.isActive() && r instanceof Barrels && sBounds.overlaps(r.getCoreHitbox())) {
                        s.onCollision(r);
                        if (stage2LayoutEpoch != epoch) return;
                        break;
                    }
                }
            }
        }

        for (int i = 0; i < stage2Breakables.size(); i++) {
            Rock r = stage2Breakables.get(i);
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                if (!r.isActive() && fakeDragon != null && !(r instanceof ShieldPillar)) {
                    fakeDragon.accelerateStage3Phase(0.75f);
                }
                if (stage2LayoutEpoch != epoch) return;
            } else if (!(r instanceof ShieldPillar) && fakeDragon != null && fakeDragon.isActive()
                    && fakeDragon.isAlive() && fakeDragon.overlapsBroadPhase(rBounds)) {
                List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
                for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                    if (rBounds.overlaps(bossBoxes.get(bIdx))) {
                        r.onCollision(fakeDragon);
                        break;
                    }
                }
                if (stage2LayoutEpoch != epoch) return;
            }
        }

        for (int i = 0; i < activeItems.size(); i++) {
            Item item = activeItems.get(i);
            if (!item.isActive()) continue;
            if (playerCore.overlaps(item.getCoreHitbox())) {
                item.onCollision(player);
            }
        }

        if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            List<HomingOrb> orbs = fakeDragon.getHomingOrbs();
            for (int i = 0; i < orbs.size(); i++) {
                HomingOrb orb = orbs.get(i);
                if (!orb.isActive()) continue;
                if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(orb.getCoreHitbox())) {
                    orb.takeDamage(1);
                    player.getSwingState().onSwingHit(true);
                    break;
                }
            }
        }

        if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            boolean swingConnected = false;
            boolean swingOverlapsBoss = swingRect != null && player.getSwingState().canHitEnemy(fakeDragon)
                    && fakeDragon.overlapsBroadPhase(swingRect);
            boolean playerOverlapsBoss = !transitionProtected && fakeDragon.overlapsBroadPhase(playerCore);

            if (swingOverlapsBoss || playerOverlapsBoss) {
                List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
                if (swingOverlapsBoss) {
                    for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                        Rectangle box = bossBoxes.get(bIdx);
                        if (swingRect.overlaps(box)) {
                            float hitX = box.x + box.width * 0.5f;
                            float hitY = box.y + box.height * 0.5f;
                            Vector2 swingDir = player.getSwingState().getSwingVector();
                            fakeDragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, hitX, hitY, swingDir.x, swingDir.y);
                            player.getSwingState().registerEnemyHit(fakeDragon, true);
                            swingConnected = true;
                            if (stage2LayoutEpoch != epoch) return;
                            break;
                        }
                    }
                }
                if (!swingConnected && playerOverlapsBoss) {
                    for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                        if (playerCore.overlaps(bossBoxes.get(bIdx))) {
                            fakeDragon.onCollision(player);
                            break;
                        }
                    }
                }
            }
        }

        for (int i = 0; i < stage2Stalactites.size(); i++) {
            Stalactite s = stage2Stalactites.get(i);
            if (!s.isActive() || !(s instanceof CrystalStalactite crystal)) continue;
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(crystal.getCoreHitbox())) {
                crystal.trigger();
                player.getSwingState().onSwingHit(crystal.isPogoable());
                break;
            }
        }

        for (int i = 0; i < stage2SpikeHazards.size(); i++) {
            SpikeHazard spike = stage2SpikeHazards.get(i);
            if (!spike.isActive()) continue;
            Rectangle spikeBox = spike.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(spikeBox)) {
                player.getSwingState().onSwingHit(spike.isPogoable());
                break;
            }
            if (!transitionProtected && spike.overlaps(player)) {
                spike.applyTo(player);
                break;
            }
        }

        if (!transitionProtected) {
            for (int i = 0; i < stage2LavaHazards.size(); i++) {
                LavaHazard lava = stage2LavaHazards.get(i);
                if (lava.isActive() && lava.overlaps(player)) {
                    lava.applyTo(player);
                    return;
                }
            }
        }

        for (int i = playerBombs.size() - 1; i >= 0; i--) {
            if (i >= playerBombs.size()) {
                i = playerBombs.size();
                continue;
            }
            PlayerBomb bomb = playerBombs.get(i);
            if (!bomb.isActive() || bomb.hasDetonated()) continue;
            if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                Rectangle bombBox = bomb.getCoreHitbox();
                if (!fakeDragon.overlapsBroadPhase(bombBox)) continue;
                List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
                for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                    if (bombBox.overlaps(bossBoxes.get(bIdx))) {
                        bomb.onCollision(fakeDragon);
                        bomb.detonate(fakeDragon, stage2Breakables, bulletManager);
                        if (stage2LayoutEpoch != epoch) {
                            return;
                        }
                        if (i < playerBombs.size() && playerBombs.get(i) == bomb) {
                            playerBombs.remove(i);
                        } else {
                            playerBombs.remove(bomb);
                        }
                        break;
                    }
                }
            }
        }

        List<Bullet> bullets = bulletManager.getActiveBullets();
        for (int i = bullets.size() - 1; i >= 0; i--) {
            if (i >= bullets.size()) {
                i = bullets.size();
                continue;
            }
            Bullet b = bullets.get(i);
            if (b.isDestroyed()) continue;
            Rectangle bBox = b.getCoreHitbox();

            boolean reflected = false;
            if (!b.getIsPlayerBullet()) {
                for (int sIdx = 0; sIdx < stage2Stalactites.size(); sIdx++) {
                    Stalactite s = stage2Stalactites.get(sIdx);
                    if (s.isActive() && s instanceof CrystalStalactite crystal && bBox.overlaps(crystal.getCoreHitbox())) {
                        crystal.onCollision(b);
                        reflected = true;
                        break;
                    }
                }
            }
            if (reflected) continue;

            if (!b.getIsPlayerBullet() && !transitionProtected && playerCore.overlaps(bBox)) {
                b.onCollision(player);
            } else if (b.getIsPlayerBullet()) {
                boolean hitTarget = false;
                for (int rIdx = 0; rIdx < stage2Breakables.size(); rIdx++) {
                    Rock r = stage2Breakables.get(rIdx);
                    if (r.isActive() && r instanceof Barrels barrel && bBox.overlaps(barrel.getCoreHitbox())) {
                        barrel.takeHit(b.getDamage());
                        b.destroy();
                        hitTarget = true;
                        break;
                    }
                }
                if (hitTarget) continue;

                if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                    List<HomingOrb> orbs = fakeDragon.getHomingOrbs();
                    for (int oIdx = 0; oIdx < orbs.size(); oIdx++) {
                        HomingOrb orb = orbs.get(oIdx);
                        if (orb.isActive() && bBox.overlaps(orb.getCoreHitbox())) {
                            orb.takeDamage(b.getDamage());
                            b.destroy();
                            hitTarget = true;
                            break;
                        }
                    }
                    if (hitTarget) continue;

                    List<ShieldPillar> pillars = fakeDragon.getShieldPillars();
                    for (int pIdx = 0; pIdx < pillars.size(); pIdx++) {
                        ShieldPillar pillar = pillars.get(pIdx);
                        if (pillar.isActive() && bBox.overlaps(pillar.getCoreHitbox())) {
                            pillar.takeHit(b.getDamage());
                            b.destroy();
                            hitTarget = true;
                            break;
                        }
                    }
                    if (hitTarget) continue;

                    if (fakeDragon.overlapsBroadPhase(bBox)) {
                        List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
                        for (int bIdx = 0; bIdx < bossBoxes.size(); bIdx++) {
                            Rectangle box = bossBoxes.get(bIdx);
                            if (bBox.overlaps(box)) {
                                float hitX = b.getX() + b.getWidth() * 0.5f;
                                float hitY = b.getY() + b.getHeight() * 0.5f;
                                fakeDragon.takeDamage(b.getDamage(), FakeDragon.DamageSource.PROJECTILE, hitX, hitY, b.getVx(), b.getVy());
                                b.destroy();
                                if (stage2LayoutEpoch != epoch) return;
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private void tryActivateShockwaveUltimate() {
        boolean unlocked = isStage3Boss() || GameSettings.getInstance().hasShockwaveUltimate();
        if (!player.getInput().consumeUltimatePressed()) {
            return;
        }
        if (!player.tryTriggerShockwaveUltimate(unlocked)) {
            return;
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        float tx = px;
        float ty = py;
        boolean hasTarget = false;

        if (isStage3Boss() && fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            if (fakeDragon.isShieldActive()) {
                float bestDist = Float.MAX_VALUE;
                for (ShieldPillar pillar : fakeDragon.getShieldPillars()) {
                    if (!pillar.isActive()) continue;
                    float cx = pillar.getCenterX();
                    float cy = pillar.getCenterY();
                    float dSq = (cx - px) * (cx - px) + (cy - py) * (cy - py);
                    if (dSq < bestDist) {
                        bestDist = dSq;
                        tx = cx;
                        ty = cy;
                        hasTarget = true;
                    }
                }
            }
            if (!hasTarget) {
                if (fakeDragon.getCurrentStage() == FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE
                        && !fakeDragon.isUsingSegmentedHitboxes()) {
                    Rectangle core = fakeDragon.getCoreHitbox();
                    tx = core.x + core.width * 0.5f;
                    ty = core.y + core.height * 0.5f;
                } else {
                    tx = fakeDragon.getHeadCenterX();
                    ty = fakeDragon.getHeadCenterY();
                }
                hasTarget = true;
            }
        } else if (isStage3Boss() && fakeDragon != null) {
            float bestDist = Float.MAX_VALUE;
            for (HomingOrb orb : fakeDragon.getHomingOrbs()) {
                if (!orb.isActive()) continue;
                float dSq = (orb.getCenterX() - px) * (orb.getCenterX() - px) + (orb.getCenterY() - py) * (orb.getCenterY() - py);
                if (dSq < bestDist) {
                    bestDist = dSq;
                    tx = orb.getCenterX();
                    ty = orb.getCenterY();
                    hasTarget = true;
                }
            }
        } else if (activeStage == StageId.STAGE_1_LUSH_CAVE && waveMantis != null && waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING) {
            tx = waveMantis.getCenterX();
            ty = waveMantis.getCenterY();
            hasTarget = true;
        }

        Rectangle bounds = (isStage3Boss() && boxRoom != null) ? boxRoom.getArenaBounds() : null;
        int converted = (bulletManager != null)
            ? bulletManager.applyShockwaveConversion(px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS, tx, ty, hasTarget, bounds)
            : 0;
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE,
            new EffectManager.ShockwaveUltimatePayload(px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS, converted)
        );
    }

    private void renderFakeDragonAndProjectiles() {
        boolean showBoss = stageIntro == null
                || !stageIntro.isActive()
                || stageIntro.getPhase() == StageIntroSequencer.Phase.BOSS_REVEAL
                || stageIntro.getPhase() == StageIntroSequencer.Phase.HAND_OFF;
        if (fakeDragon != null && fakeDragon.isActive() && showBoss) {
            fakeDragon.render(batch, blockTexture);
        }

        AssetManager assets = AssetManager.getInstance();
        boolean useBulletSprites = assets.hasBulletSprites();
        boolean bossVolcanic = fakeDragon != null && fakeDragon.isVolcanicForm();

        for (Bullet b : bulletManager.getActiveBullets()) {
            if (b.isDestroyed()) continue;
            float bw = b.getWidth() * b.getScale();
            float bh = b.getHeight() * b.getScale();
            float bx = b.getX() + (b.getWidth() - bw) * 0.5f;
            float by = b.getY() + (b.getHeight() - bh) * 0.5f;
            float cx = bx + bw * 0.5f;
            float cy = by + bh * 0.5f;

            if (useBulletSprites && renderSpriteBullet(assets, b, bw, bh, cx, cy, bossVolcanic)) {
                continue;
            }

            if (b.getBehavior() instanceof BubbleBullet) {
                float wobble = 1.0f + 0.14f * MathUtils.sin(b.getStateTime() * 10.0f);
                float w = bw * wobble;
                float h = bh * (2.0f - wobble);
                batch.setColor(0.45f, 0.88f, 1.0f, 0.85f);
                batch.draw(blockTexture, bx + (bw - w) * 0.5f, by + (bh - h) * 0.5f, w, h);
            } else if (b.isConvertedByUltimate()) {
                // Converted shockwave bullets radiate cyan/gold energy with a crisp streak trail
                batch.setColor(0.28f, 0.96f, 1.0f, 0.42f);
                batch.draw(
                    blockTexture,
                    bx - bw * 0.35f,
                    by - bh * 0.35f,
                    bw * 1.70f,
                    bh * 1.70f
                );
                batch.setColor(0.32f, 0.96f, 1.0f, 0.55f);
                batch.draw(
                    blockTexture,
                    bx - b.getVx() * 0.025f,
                    by - b.getVy() * 0.025f,
                    bw * 0.9f,
                    bh * 0.9f
                );
                batch.setColor(1.0f, 0.95f, 0.56f, 1.0f);
                batch.draw(blockTexture, bx, by, bw, bh);
            } else {
                Color base = b.getIsPlayerBullet()
                    ? Color.CYAN
                    : (b.getBulletType() == BulletType.TRACKING ? COLOR_TRACKING_BULLET : Color.ORANGE);
                batch.setColor(base.r, base.g, base.b, 0.42f);
                batch.draw(
                    blockTexture,
                    bx - b.getVx() * 0.025f,
                    by - b.getVy() * 0.025f,
                    bw * 0.8f,
                    bh * 0.8f
                );
                batch.setColor(base);
                batch.draw(blockTexture, bx, by, bw, bh);
            }
        }
    }

    private boolean renderSpriteBullet(
        AssetManager assets,
        Bullet b,
        float bw,
        float bh,
        float cx,
        float cy,
        boolean bossVolcanic
    ) {
        float t = b.getStateTime();
        float velDeg = Bullet.computeVelocityAngleDeg(b.getVx(), b.getVy(), b.getAngle() - 90f);
        Bullet.VisualStyle style = b.getVisualStyle();

        if (b.getIsPlayerBullet() || b.isConvertedByUltimate() || style == Bullet.VisualStyle.PLAYER_CYAN_BOLT) {
            Animation<TextureRegion> ringAnim = assets.getBulletAnimation("bullet_water_ring");
            Animation<TextureRegion> boltAnim = assets.getBulletAnimation("bullet_water_bolt");
            if (ringAnim != null) {
                TextureRegion ring = ringAnim.getKeyFrame(t, true);
                float ringW = bw * 2.10f;
                float ringH = bh * 2.10f;
                batch.setColor(0.55f, 0.98f, 1.0f, 0.72f);
                batch.draw(ring, cx - ringW * 0.5f, cy - ringH * 0.5f, ringW, ringH);
            }
            if (boltAnim != null) {
                TextureRegion bolt = boltAnim.getKeyFrame(t, true);
                float visW = bw * 1.95f;
                float visH = bh * 1.95f;
                batch.setColor(0.85f, 1.0f, 1.0f, 1.0f);
                batch.draw(
                    bolt,
                    cx - visW * 0.5f, cy - visH * 0.5f,
                    visW * 0.5f, visH * 0.5f,
                    visW, visH,
                    1f, 1f, velDeg
                );
                return true;
            }
            return false;
        }

        if (b.getBehavior() instanceof BubbleBullet || style == Bullet.VisualStyle.WATER_BUBBLE) {
            Animation<TextureRegion> bubbleAnim = assets.getBulletAnimation("bullet_water_bubble");
            if (bubbleAnim == null) return false;
            TextureRegion frame = bubbleAnim.getKeyFrame(t, true);
            float wobble = 1.0f + 0.14f * MathUtils.sin(t * 10.0f);
            float visW = bw * 1.65f * wobble;
            float visH = bh * 1.65f * (2.0f - wobble);
            batch.setColor(Color.WHITE);
            batch.draw(frame, cx - visW * 0.5f, cy - visH * 0.5f, visW, visH);
            return true;
        }

        String animKey;
        float rotationDeg = 0f;
        switch (style) {
            case WATER_REFRACTED -> {
                animKey = "bullet_water_refracted";
                rotationDeg = velDeg;
            }
            case PURPLE_HOMING -> {
                animKey = "bullet_purple_homing";
                rotationDeg = t * 240f;
            }
            case PURPLE_SHOT -> {
                animKey = "bullet_purple_shot";
                rotationDeg = velDeg;
            }
            case FIRE_STREAK -> {
                animKey = "bullet_fire_streak";
                rotationDeg = velDeg;
            }
            case FIRE_STAR -> {
                animKey = "bullet_fire_star";
                rotationDeg = t * 220f;
            }
            case FIRE_RING -> animKey = "bullet_fire_ring";
            case FIRE_ORB -> animKey = "bullet_fire_orb";
            case GREEN_CRESCENT -> {
                animKey = "bullet_green_crescent";
                rotationDeg = velDeg;
            }
            case GREEN_ORB -> animKey = "bullet_green_orb";
            case DEFAULT -> {
                if (b.getBulletType() == BulletType.TRACKING) {
                    animKey = "bullet_purple_homing";
                    rotationDeg = t * 240f;
                } else if (bossVolcanic) {
                    animKey = "bullet_fire_orb";
                } else {
                    animKey = "bullet_purple_shot";
                    rotationDeg = velDeg;
                }
            }
            default -> {
                animKey = "bullet_purple_shot";
                rotationDeg = velDeg;
            }
        }

        Animation<TextureRegion> anim = assets.getBulletAnimation(animKey);
        if (anim == null) return false;
        TextureRegion frame = anim.getKeyFrame(t, true);
        float visW = bw * 1.85f;
        float visH = bh * 1.85f;
        batch.setColor(Color.WHITE);
        batch.draw(
            frame,
            cx - visW * 0.5f, cy - visH * 0.5f,
            visW * 0.5f, visH * 0.5f,
            visW, visH,
            1f, 1f, rotationDeg
        );
        return true;
    }

    private void populateStage2ArenaEntities() {
        stage2GrapplePoints.clear();
        stage2GrapplePoints.addAll(boxRoom.createGrappleNetwork());
        player.setGrappleNetwork(stage2GrapplePoints);
        player.setNearbyGrapplePoint(null);

        stage2Stalactites.clear();
        BoxRoom.ArenaLayout layout = boxRoom.getCurrentLayout();
        boolean isVolcanic = (layout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        float arenaMinY = boxRoom.getActiveArenaMinY();
        float centerX = boxRoom.getActiveArenaMinX() + boxRoom.getActiveArenaWidth() * 0.5f;
        float[] stalactiteLaneXs = {centerX - 28.0f, centerX, centerX + 28.0f};
        float stalactiteY = arenaMinY + boxRoom.getActiveArenaHeight() - 1.6f;
        for (float sx : stalactiteLaneXs) {
            RegeneratingStalactite rs = EntityFactory.createRegeneratingStalactite(sx, stalactiteY);
            rs.configureRandomization(1.6f, 0.35f, 1.0f, 4.5f, 8.5f, 2.0f);
            rs.setSolids(boxRoom.getBlocks());
            rs.setMinFloorY(arenaMinY);
            rs.setVolcanicTint(isVolcanic);
            stage2Stalactites.add(rs);
        }
        List<CrystalStalactite> crystals = boxRoom.createCrystalStalactites();
        for (int i = 0; i < crystals.size(); i++) {
            crystals.get(i).setMinFloorY(arenaMinY);
            crystals.get(i).setVolcanicTint(isVolcanic);
        }
        stage2Stalactites.addAll(crystals);

        stage2Breakables.clear();
        List<Barrels> generatedBarrels = boxRoom.createBarrels();
        stage2Breakables.addAll(generatedBarrels);
        stage2Breakables.addAll(boxRoom.createSupportRocks());

        stage2SpikeHazards.clear();
        stage2LavaHazards.clear();
        if (isVolcanic) {
            stage2LavaHazards.addAll(boxRoom.createLavaHazards());
        } else {
            stage2SpikeHazards.addAll(boxRoom.createSpikeHazards(generatedBarrels, stage2GrapplePoints));
        }

        for (int i = 0; i < stage2Stalactites.size(); i++) {
            stage2Stalactites.get(i).setDropRoomContext(boxRoom, stage2SpikeHazards, stage2LavaHazards);
        }
        for (int i = 0; i < stage2Breakables.size(); i++) {
            Rock r = stage2Breakables.get(i);
            r.setSolids(boxRoom.getBlocks());
            r.setDropRoomContext(boxRoom, stage2SpikeHazards, stage2LavaHazards);
        }

        playerBombs.clear();
        activeItems.clear();
    }

    private void addSafeItem(Item item) {
        if (item == null) return;
        if (isStage3Boss() && boxRoom != null) {
            boxRoom.findSafeItemSpawn(
                item.getX(), item.getY(),
                item.getWidth(), item.getHeight(),
                stage2SpikeHazards, stage2LavaHazards,
                scratchSafeItemPos
            );
            item.setSpawnPosition(scratchSafeItemPos.x, scratchSafeItemPos.y);
        }
        activeItems.add(item);
    }

    private void updateGrappleNetwork(List<GrapplePoint> grapples, float dt, float px, float py) {
        player.setGrappleNetwork(grapples);
        GrapplePoint activeTarget = player.getGrappleState().getActiveTarget();
        GrapplePoint bestCandidate = null;
        float bestDistSq = Float.MAX_VALUE;

        for (int i = 0, n = grapples.size(); i < n; i++) {
            GrapplePoint gp = grapples.get(i);
            gp.update(dt);
            gp.checkPlayerRange(px, py);
            gp.setTargeted(false);

            if (gp.getState() != GrapplePoint.GrappleState.ACTIVE
                && gp.canGrapple()
                && !gp.isRecentlyUsed()) {
                float distSq = gp.distanceSquaredTo(px, py);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestCandidate = gp;
                }
            }
        }

        if (activeTarget != null && activeTarget.getState() == GrapplePoint.GrappleState.ACTIVE) {
            activeTarget.setTargeted(true);
            player.setNearbyGrapplePoint(activeTarget);
        } else if (bestCandidate != null) {
            bestCandidate.setTargeted(true);
            player.setNearbyGrapplePoint(bestCandidate);
        } else {
            player.setNearbyGrapplePoint(null);
        }
    }

    public void resetInteractables() {
        if (!isStage3Boss() || boxRoom == null) return;
        stage2LayoutEpoch++;
        boxRoom.regenerateLayout();
        player.getMotor().setSolids(boxRoom.getBlocks());
        populateStage2ArenaEntities();
        if (fakeDragon != null) {
            fakeDragon.setArenaStalactites(stage2Stalactites);
            fakeDragon.setArenaSolids(boxRoom.getBlocks());
            fakeDragon.setArenaHazards(stage2SpikeHazards, stage2LavaHazards);
            fakeDragon.rebuildShieldPillars();
            syncShieldPillars();
        }
    }

    private void emitSparkBurst(float x, float y, Color startCol, Color endCol, int count) {
        if (particles == null) return;
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float spd = MathUtils.random(3.2f, 10.5f);
            particles.emitSpark(
                    x, y,
                    MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                    MathUtils.random(0.11f, 0.21f),
                    MathUtils.random(0.22f, 0.42f),
                    startCol, endCol, i % 2 == 0
            );
        }
    }

    private void emitShatterBurst(float x, float y, Color chunkColor, int count) {
        if (particles == null) return;
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0.15f, MathUtils.PI - 0.15f);
            float spd = MathUtils.random(2.8f, 8.5f);
            particles.emitDebris(
                    x + MathUtils.random(-0.25f, 0.25f),
                    y + MathUtils.random(-0.20f, 0.20f),
                    MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                    MathUtils.random(0.12f, 0.24f),
                    MathUtils.random(0.32f, 0.62f),
                    chunkColor
            );
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        viewport.update(width, height);
        if (cameraFollow != null && isStage3Boss() && boxRoom != null) {
            cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        vfx.dispose();
        atmosphere.dispose();
        if (tutorialFrogs != null) {
            tutorialFrogs.dispose();
        }
        ReflectionTileSheets.dispose();
        LushCaveParallaxTextures.dispose();
        CrystalOvergrowthTextures.dispose();
        ObsidianDescentTextures.dispose();
        hintRenderer.dispose();
        if (gameHud != null) {
            gameHud.dispose();
        }
        if (menuRenderer != null) {
            menuRenderer.dispose();
        }
        if (prologueCutscene != null) {
            prologueCutscene.dispose();
        }
        if (stageTransition != null) {
            stageTransition.dispose();
        }
        if (stageIntro != null) {
            stageIntro.dispose();
        }
        AssetManager.getInstance().dispose();
        ProceduralTextures.dispose();
    }
}
